package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.db.SakuraDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class BudgetEntry(
    val id: Long,
    val categoryId: Long,
    val monthKey: String,
    val limitAmount: Long,
    val alertThresholdPct: Int,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColorToken: CategoryColorToken,
)

enum class BudgetHealthStatus {
    SAFE,
    WARNING,
    OVER_BUDGET,
}

data class BudgetCategoryProgress(
    val entry: BudgetEntry,
    val spentAmount: Long,
    val remainingAmount: Long,
    val percentage: Int,
    val status: BudgetHealthStatus,
    val subCategories: List<AnalyticsSubCategoryBreakdown>,
)

data class MonthlyBudgetSummary(
    val yearMonth: SimpleYearMonth,
    val totalSpent: Long,
    val totalLimit: Long,
    val remainingAmount: Long,
    val overallPercentage: Int,
    val overallStatus: BudgetHealthStatus,
    val remainingDaysInMonth: Int?, // null for non-current months
    val items: List<BudgetCategoryProgress>,
)

enum class BudgetValidationError {
    INVALID_LIMIT,
    INVALID_THRESHOLD,
    DATABASE_UNAVAILABLE,
}

sealed interface BudgetMutationResult {
    data object Success : BudgetMutationResult
    data class ValidationError(val reason: BudgetValidationError) : BudgetMutationResult
}

fun SimpleYearMonth.toMonthKey(): String {
    return "$year-${month.toString().padStart(2, '0')}"
}

fun parseMonthKey(monthKey: String): SimpleYearMonth? {
    val parts = monthKey.split("-")
    if (parts.size != 2) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    if (month !in 1..12) return null
    return SimpleYearMonth(year, month)
}

object BudgetAggregator {
    fun summarizeMonth(
        yearMonth: SimpleYearMonth,
        budgets: List<BudgetEntry>,
        monthTransactions: List<TransactionItem>,
        categories: List<CategoryItem>,
        primaryCurrency: SakuraCurrency,
        today: SimpleDate = SakuraDateTime.today(),
        cycleStartDay: Int = 1,
    ): MonthlyBudgetSummary {
        val primaryCode = primaryCurrency.code
        val categoryById = categories.associateBy { it.id }

        // Roll up EXPENSE transactions in primary currency into parent category IDs
        val parentSpent = linkedMapOf<Long, Long>()
        val subSpentByParent = linkedMapOf<Long, LinkedHashMap<Long, Long>>()

        monthTransactions.forEach { tx ->
            if (tx.type != TransactionType.EXPENSE) return@forEach
            if (tx.effectiveCurrencyCode(primaryCurrency) != primaryCode) return@forEach
            val txCat = tx.categoryId?.let { categoryById[it] } ?: return@forEach
            val parentId = txCat.parentId ?: txCat.id

            parentSpent[parentId] = (parentSpent[parentId] ?: 0L) + tx.amount
            if (txCat.parentId != null) {
                val subMap = subSpentByParent.getOrPut(parentId) { linkedMapOf() }
                subMap[txCat.id] = (subMap[txCat.id] ?: 0L) + tx.amount
            }
        }

        val items = budgets.map { entry ->
            val spent = parentSpent[entry.categoryId] ?: 0L
            val remaining = entry.limitAmount - spent
            val pct = if (entry.limitAmount > 0L) {
                ((spent.toDouble() / entry.limitAmount.toDouble()) * 100.0).roundToInt()
            } else {
                if (spent > 0L) 100 else 0
            }
            val status = when {
                pct >= 100 || (entry.limitAmount == 0L && spent > 0L) -> BudgetHealthStatus.OVER_BUDGET
                pct >= entry.alertThresholdPct -> BudgetHealthStatus.WARNING
                else -> BudgetHealthStatus.SAFE
            }

            val subMap = subSpentByParent[entry.categoryId].orEmpty()
            val subBreakdowns = subMap.entries
                .sortedByDescending { it.value }
                .map { (subId, subAmount) ->
                    val subPct = if (spent > 0L) {
                        ((subAmount.toDouble() / spent.toDouble()) * 100.0).roundToInt()
                    } else {
                        0
                    }
                    AnalyticsSubCategoryBreakdown(
                        categoryId = subId,
                        name = categoryById[subId]?.name ?: "",
                        amount = subAmount,
                        percentage = subPct,
                    )
                }

            BudgetCategoryProgress(
                entry = entry,
                spentAmount = spent,
                remainingAmount = remaining,
                percentage = pct,
                status = status,
                subCategories = subBreakdowns,
            )
        }

        val totalSpent = items.sumOf { it.spentAmount }
        val totalLimit = items.sumOf { it.entry.limitAmount }
        val remainingAmount = totalLimit - totalSpent
        val overallPct = if (totalLimit > 0L) {
            ((totalSpent.toDouble() / totalLimit.toDouble()) * 100.0).roundToInt()
        } else {
            0
        }
        val overallStatus = when {
            totalLimit > 0L && overallPct >= 100 -> BudgetHealthStatus.OVER_BUDGET
            totalLimit > 0L && overallPct >= 85 -> BudgetHealthStatus.WARNING
            else -> BudgetHealthStatus.SAFE
        }

        val range = cycleDateRange(yearMonth, cycleStartDay)
        val remainingDays = if (today >= range.startDate && today <= range.endDate) {
            daysBetweenSimpleDates(today, range.endDate).coerceAtLeast(0)
        } else {
            null
        }

        return MonthlyBudgetSummary(
            yearMonth = yearMonth,
            totalSpent = totalSpent,
            totalLimit = totalLimit,
            remainingAmount = remainingAmount,
            overallPercentage = overallPct,
            overallStatus = overallStatus,
            remainingDaysInMonth = remainingDays,
            items = items,
        )
    }
}

class BudgetRepository(
    private val database: SakuraDatabase?,
    private val nowProvider: () -> Long = { SakuraDateTime.currentTimeMillis() },
) {
    private val _mutationTick = MutableStateFlow(0L)
    val mutationTick: StateFlow<Long> = _mutationTick.asStateFlow()

    fun reload() {
        _mutationTick.value = _mutationTick.value + 1L
    }

    fun budgetsForMonth(yearMonth: SimpleYearMonth): List<BudgetEntry> {
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        return queries.selectBudgetsForMonth(yearMonth.toMonthKey()).executeAsList().map { row ->
            BudgetEntry(
                id = row.id,
                categoryId = row.category_id,
                monthKey = row.month_key,
                limitAmount = row.limit_amount,
                alertThresholdPct = row.alert_threshold_pct.toInt(),
                categoryName = row.category_name,
                categoryIcon = row.category_icon,
                categoryColorToken = CategoryColorToken.fromKey(row.color_token),
            )
        }
    }

    fun latestBudgetMonthBefore(yearMonth: SimpleYearMonth): SimpleYearMonth? {
        val queries = database?.sakuraDatabaseQueries ?: return null
        val key = queries.selectLatestBudgetMonthBefore(yearMonth.toMonthKey()).executeAsOneOrNull()
            ?: return null
        return parseMonthKey(key)
    }

    fun upsertBudget(
        categoryId: Long,
        yearMonth: SimpleYearMonth,
        limitAmount: Long,
        alertThresholdPct: Int = 85,
    ): BudgetMutationResult {
        if (limitAmount <= 0L) {
            return BudgetMutationResult.ValidationError(BudgetValidationError.INVALID_LIMIT)
        }
        if (alertThresholdPct !in 10..99) {
            return BudgetMutationResult.ValidationError(BudgetValidationError.INVALID_THRESHOLD)
        }
        val db = database ?: return BudgetMutationResult.ValidationError(BudgetValidationError.DATABASE_UNAVAILABLE)
        val queries = db.sakuraDatabaseQueries
        val now = nowProvider()
        val monthKey = yearMonth.toMonthKey()

        db.transaction {
            queries.insertBudgetOrIgnore(
                category_id = categoryId,
                month_key = monthKey,
                limit_amount = limitAmount,
                alert_threshold_pct = alertThresholdPct.toLong(),
                created_at = now,
                updated_at = now,
            )
            queries.updateBudget(
                limit_amount = limitAmount,
                alert_threshold_pct = alertThresholdPct.toLong(),
                updated_at = now,
                category_id = categoryId,
                month_key = monthKey,
            )
        }
        _mutationTick.value = _mutationTick.value + 1L
        return BudgetMutationResult.Success
    }

    fun deleteBudget(
        categoryId: Long,
        yearMonth: SimpleYearMonth,
    ): BudgetMutationResult {
        val db = database ?: return BudgetMutationResult.ValidationError(BudgetValidationError.DATABASE_UNAVAILABLE)
        db.sakuraDatabaseQueries.deleteBudget(
            category_id = categoryId,
            month_key = yearMonth.toMonthKey(),
        )
        _mutationTick.value = _mutationTick.value + 1L
        return BudgetMutationResult.Success
    }

    fun copyBudgetsFromMonth(
        sourceMonth: SimpleYearMonth,
        targetMonth: SimpleYearMonth,
    ): Int {
        val db = database ?: return 0
        val queries = db.sakuraDatabaseQueries
        val sourceItems = budgetsForMonth(sourceMonth)
        if (sourceItems.isEmpty()) return 0
        val now = nowProvider()
        val targetKey = targetMonth.toMonthKey()

        db.transaction {
            sourceItems.forEach { item ->
                queries.insertBudgetOrIgnore(
                    category_id = item.categoryId,
                    month_key = targetKey,
                    limit_amount = item.limitAmount,
                    alert_threshold_pct = item.alertThresholdPct.toLong(),
                    created_at = now,
                    updated_at = now,
                )
            }
        }
        _mutationTick.value = _mutationTick.value + 1L
        return sourceItems.size
    }
}
