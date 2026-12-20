package id.rflihmmm.sakura.data

import kotlin.math.roundToInt

data class AnalyticsSubCategoryBreakdown(
    val categoryId: Long,
    val name: String,
    val amount: Long,
    val percentage: Int,
)

data class AnalyticsCategoryBreakdown(
    val categoryId: Long?,
    val name: String,
    val iconKey: String,
    val colorToken: CategoryColorToken,
    val amount: Long,
    val percentage: Int,
    val subCategories: List<AnalyticsSubCategoryBreakdown>,
)

data class AnalyticsDonutSlice(
    val key: String,
    val categoryId: Long?,
    val label: String,
    val amount: Long,
    val percentage: Int,
    val colorToken: CategoryColorToken,
    val isOthers: Boolean = false,
)

data class ValasMonthSummary(
    val currencyCode: String,
    val income: Long,
    val expense: Long,
)

data class MonthlyAnalyticsSummary(
    val yearMonth: SimpleYearMonth,
    val primaryIncome: Long,
    val primaryExpense: Long,
    val incomeDeltaPct: Int,
    val expenseDeltaPct: Int,
    val expenseBreakdown: List<AnalyticsCategoryBreakdown>,
    val incomeBreakdown: List<AnalyticsCategoryBreakdown>,
    val expenseSlices: List<AnalyticsDonutSlice>,
    val incomeSlices: List<AnalyticsDonutSlice>,
    val valasSummaries: List<ValasMonthSummary>,
) {
    fun breakdownFor(type: TransactionType): List<AnalyticsCategoryBreakdown> {
        return if (type == TransactionType.INCOME) incomeBreakdown else expenseBreakdown
    }

    fun slicesFor(type: TransactionType): List<AnalyticsDonutSlice> {
        return if (type == TransactionType.INCOME) incomeSlices else expenseSlices
    }

    fun totalFor(type: TransactionType): Long {
        return if (type == TransactionType.INCOME) primaryIncome else primaryExpense
    }
}

object AnalyticsAggregator {

    fun summarizeMonth(
        yearMonth: SimpleYearMonth,
        currentMonthTransactions: List<TransactionItem>,
        previousMonthTransactions: List<TransactionItem>,
        categories: List<CategoryItem>,
        primaryCurrency: SakuraCurrency,
        uncategorizedLabel: String,
        othersLabel: String,
        today: SimpleDate = SakuraDateTime.today(),
        dayOfMonthProvider: (Long) -> Int = { SakuraDateTime.epochMillisToLocalDate(it).day },
        maxDonutSlices: Int = 4,
        cycleStartDay: Int = 1,
        dateProvider: (Long) -> SimpleDate = SakuraDateTime::epochMillisToLocalDate,
    ): MonthlyAnalyticsSummary {
        val primaryCode = primaryCurrency.code
        val categoryById = categories.associateBy { it.id }

        var primaryIncome = 0L
        var primaryExpense = 0L
        val valasTotals = linkedMapOf<String, Pair<Long, Long>>() // code -> (income, expense)

        currentMonthTransactions.forEach { tx ->
            if (tx.type == TransactionType.TRANSFER) return@forEach
            val code = tx.effectiveCurrencyCode(primaryCurrency)
            if (code == primaryCode) {
                when (tx.type) {
                    TransactionType.INCOME -> primaryIncome += tx.amount
                    TransactionType.EXPENSE -> primaryExpense += tx.amount
                    TransactionType.TRANSFER -> Unit
                }
            } else {
                val (curIn, curOut) = valasTotals[code] ?: (0L to 0L)
                val updated = when (tx.type) {
                    TransactionType.INCOME -> (curIn + tx.amount) to curOut
                    TransactionType.EXPENSE -> curIn to (curOut + tx.amount)
                    TransactionType.TRANSFER -> curIn to curOut
                }
                valasTotals[code] = updated
            }
        }

        val normalizedStartDay = normalizeCycleStartDay(cycleStartDay)
        var currentMtdIncome = 0L
        var currentMtdExpense = 0L
        var prevIncome = 0L
        var prevExpense = 0L

        if (normalizedStartDay == 1) {
            val isCurrentMonth = yearMonth.year == today.year && yearMonth.month == today.month
            val currentCutoffDay = if (isCurrentMonth) {
                today.day
            } else {
                daysInMonth(yearMonth.year, yearMonth.month)
            }
            val prevYearMonth = yearMonth.plusMonths(-1)
            val prevCutoffDay = if (isCurrentMonth) {
                minOf(today.day, daysInMonth(prevYearMonth.year, prevYearMonth.month))
            } else {
                daysInMonth(prevYearMonth.year, prevYearMonth.month)
            }

            currentMonthTransactions.forEach { tx ->
                if (tx.type == TransactionType.TRANSFER) return@forEach
                if (tx.effectiveCurrencyCode(primaryCurrency) != primaryCode) return@forEach
                if (dayOfMonthProvider(tx.occurredAt) > currentCutoffDay) return@forEach
                when (tx.type) {
                    TransactionType.INCOME -> currentMtdIncome += tx.amount
                    TransactionType.EXPENSE -> currentMtdExpense += tx.amount
                    TransactionType.TRANSFER -> Unit
                }
            }

            previousMonthTransactions.forEach { tx ->
                if (tx.type == TransactionType.TRANSFER) return@forEach
                if (tx.effectiveCurrencyCode(primaryCurrency) != primaryCode) return@forEach
                if (dayOfMonthProvider(tx.occurredAt) > prevCutoffDay) return@forEach
                when (tx.type) {
                    TransactionType.INCOME -> prevIncome += tx.amount
                    TransactionType.EXPENSE -> prevExpense += tx.amount
                    TransactionType.TRANSFER -> Unit
                }
            }
        } else {
            val currentRange = cycleDateRange(yearMonth, normalizedStartDay)
            val prevRange = cycleDateRange(yearMonth.plusMonths(-1), normalizedStartDay)
            val isCurrentCycle = today >= currentRange.startDate && today <= currentRange.endDate
            val currentCutoffDate = if (isCurrentCycle) today else currentRange.endDate
            val prevCutoffDate = if (isCurrentCycle) {
                val elapsedDays = daysBetweenSimpleDates(currentRange.startDate, today).coerceAtLeast(0)
                minOf(prevRange.endDate, addDaysToSimpleDate(prevRange.startDate, elapsedDays))
            } else {
                prevRange.endDate
            }

            currentMonthTransactions.forEach { tx ->
                if (tx.type == TransactionType.TRANSFER) return@forEach
                if (tx.effectiveCurrencyCode(primaryCurrency) != primaryCode) return@forEach
                if (dateProvider(tx.occurredAt) > currentCutoffDate) return@forEach
                when (tx.type) {
                    TransactionType.INCOME -> currentMtdIncome += tx.amount
                    TransactionType.EXPENSE -> currentMtdExpense += tx.amount
                    TransactionType.TRANSFER -> Unit
                }
            }

            previousMonthTransactions.forEach { tx ->
                if (tx.type == TransactionType.TRANSFER) return@forEach
                if (tx.effectiveCurrencyCode(primaryCurrency) != primaryCode) return@forEach
                if (dateProvider(tx.occurredAt) > prevCutoffDate) return@forEach
                when (tx.type) {
                    TransactionType.INCOME -> prevIncome += tx.amount
                    TransactionType.EXPENSE -> prevExpense += tx.amount
                    TransactionType.TRANSFER -> Unit
                }
            }
        }

        val expenseBreakdown = buildCategoryBreakdown(
            transactions = currentMonthTransactions.filter {
                it.type == TransactionType.EXPENSE && it.effectiveCurrencyCode(primaryCurrency) == primaryCode
            },
            totalAmount = primaryExpense,
            categoryById = categoryById,
            uncategorizedLabel = uncategorizedLabel,
        )

        val incomeBreakdown = buildCategoryBreakdown(
            transactions = currentMonthTransactions.filter {
                it.type == TransactionType.INCOME && it.effectiveCurrencyCode(primaryCurrency) == primaryCode
            },
            totalAmount = primaryIncome,
            categoryById = categoryById,
            uncategorizedLabel = uncategorizedLabel,
        )

        return MonthlyAnalyticsSummary(
            yearMonth = yearMonth,
            primaryIncome = primaryIncome,
            primaryExpense = primaryExpense,
            incomeDeltaPct = computeDeltaPct(currentMtdIncome, prevIncome),
            expenseDeltaPct = computeDeltaPct(currentMtdExpense, prevExpense),
            expenseBreakdown = expenseBreakdown,
            incomeBreakdown = incomeBreakdown,
            expenseSlices = buildSlices(expenseBreakdown, primaryExpense, othersLabel, maxDonutSlices),
            incomeSlices = buildSlices(incomeBreakdown, primaryIncome, othersLabel, maxDonutSlices),
            valasSummaries = valasTotals.entries.map { (code, totals) ->
                ValasMonthSummary(currencyCode = code, income = totals.first, expense = totals.second)
            },
        )
    }

    internal fun computeDeltaPct(current: Long, previous: Long): Int {
        if (previous <= 0L) return 0
        return (((current - previous).toDouble() / previous.toDouble()) * 100.0).roundToInt()
    }

    private fun buildCategoryBreakdown(
        transactions: List<TransactionItem>,
        totalAmount: Long,
        categoryById: Map<Long, CategoryItem>,
        uncategorizedLabel: String,
    ): List<AnalyticsCategoryBreakdown> {
        if (transactions.isEmpty() || totalAmount <= 0L) return emptyList()

        data class ParentBucket(
            val categoryId: Long?,
            val name: String,
            val iconKey: String,
            val colorToken: CategoryColorToken,
            var total: Long = 0L,
            val subTotals: LinkedHashMap<Long, Long> = linkedMapOf(),
        )

        val buckets = linkedMapOf<Long?, ParentBucket>()

        transactions.forEach { tx ->
            val txCat = tx.categoryId?.let { categoryById[it] }
            val parentCat = if (txCat?.parentId != null) {
                categoryById[txCat.parentId]
            } else {
                txCat
            }

            val groupId = parentCat?.id
            val bucket = buckets.getOrPut(groupId) {
                ParentBucket(
                    categoryId = groupId,
                    name = parentCat?.name ?: tx.categoryName ?: uncategorizedLabel,
                    iconKey = parentCat?.iconKey ?: tx.categoryIcon ?: "category",
                    colorToken = parentCat?.colorToken ?: tx.categoryColorToken,
                )
            }
            bucket.total += tx.amount
            if (txCat != null && txCat.parentId != null) {
                bucket.subTotals[txCat.id] = (bucket.subTotals[txCat.id] ?: 0L) + tx.amount
            }
        }

        return buckets.values
            .sortedByDescending { it.total }
            .map { bucket ->
                val pct = ((bucket.total.toDouble() / totalAmount.toDouble()) * 100.0).roundToInt()
                val subs = bucket.subTotals.entries
                    .sortedByDescending { it.value }
                    .map { (subId, subAmount) ->
                        val subCat = categoryById[subId]
                        val subPct = ((subAmount.toDouble() / bucket.total.toDouble()) * 100.0).roundToInt()
                        AnalyticsSubCategoryBreakdown(
                            categoryId = subId,
                            name = subCat?.name ?: uncategorizedLabel,
                            amount = subAmount,
                            percentage = subPct,
                        )
                    }
                AnalyticsCategoryBreakdown(
                    categoryId = bucket.categoryId,
                    name = bucket.name,
                    iconKey = bucket.iconKey,
                    colorToken = bucket.colorToken,
                    amount = bucket.total,
                    percentage = pct,
                    subCategories = subs,
                )
            }
    }

    private fun buildSlices(
        breakdown: List<AnalyticsCategoryBreakdown>,
        totalAmount: Long,
        othersLabel: String,
        maxDonutSlices: Int,
    ): List<AnalyticsDonutSlice> {
        if (breakdown.isEmpty() || totalAmount <= 0L) return emptyList()
        if (breakdown.size <= maxDonutSlices) {
            return breakdown.map { item ->
                AnalyticsDonutSlice(
                    key = item.categoryId?.toString() ?: "uncategorized",
                    categoryId = item.categoryId,
                    label = item.name,
                    amount = item.amount,
                    percentage = item.percentage,
                    colorToken = item.colorToken,
                )
            }
        }

        val topCount = (maxDonutSlices - 1).coerceAtLeast(1)
        val topItems = breakdown.take(topCount)
        val restItems = breakdown.drop(topCount)
        val restAmount = restItems.sumOf { it.amount }
        val restPct = ((restAmount.toDouble() / totalAmount.toDouble()) * 100.0).roundToInt()

        val slices = topItems.map { item ->
            AnalyticsDonutSlice(
                key = item.categoryId?.toString() ?: "uncategorized",
                categoryId = item.categoryId,
                label = item.name,
                amount = item.amount,
                percentage = item.percentage,
                colorToken = item.colorToken,
            )
        }.toMutableList()

        slices.add(
            AnalyticsDonutSlice(
                key = "others",
                categoryId = null,
                label = othersLabel,
                amount = restAmount,
                percentage = restPct,
                colorToken = CategoryColorToken.SLATE,
                isOthers = true,
            ),
        )
        return slices
    }
}
