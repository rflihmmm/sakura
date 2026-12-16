package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SearchTransactionNoteHistory
import id.rflihmmm.sakura.db.SelectRecentTransactions
import id.rflihmmm.sakura.db.SelectTransactionsInRange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TransactionType(val dbValue: String) {
    EXPENSE("EXPENSE"),
    INCOME("INCOME"),
    TRANSFER("TRANSFER");

    companion object {
        fun fromDbValue(value: String?): TransactionType {
            return entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: EXPENSE
        }
    }
}

data class TransactionItem(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val pocketId: Long,
    val toPocketId: Long?,
    val categoryId: Long?,
    val occurredAt: Long,
    val note: String,
    val categoryName: String?,
    val categoryIcon: String?,
    val categoryColorToken: CategoryColorToken,
    val pocketName: String,
    val toPocketName: String?,
    val pocketCurrencyCode: String?,
    val pocketWalletType: PocketWalletType,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun effectiveCurrencyCode(primaryCurrency: SakuraCurrency): String {
        return if (pocketWalletType == PocketWalletType.VALAS && !pocketCurrencyCode.isNullOrBlank()) {
            pocketCurrencyCode.trim().uppercase()
        } else {
            primaryCurrency.code
        }
    }
}

enum class TransactionValidationError {
    INVALID_AMOUNT,
    POCKET_NOT_FOUND,
    SAME_POCKET_TRANSFER,
    CATEGORY_REQUIRED,
    TRANSACTION_NOT_FOUND,
    DATABASE_UNAVAILABLE,
}

sealed interface TransactionMutationResult {
    data class Success(val transactionId: Long) : TransactionMutationResult
    data class ValidationError(val reason: TransactionValidationError) : TransactionMutationResult
}

class TransactionRepository(
    private val database: SakuraDatabase?,
    private val onPocketsMutated: () -> Unit = {},
    private val nowProvider: () -> Long = { SakuraDateTime.currentTimeMillis() },
) {
    private val _recentTransactions = MutableStateFlow(loadRecent(20L))
    val recentTransactions: StateFlow<List<TransactionItem>> = _recentTransactions.asStateFlow()

    private val _mutationTick = MutableStateFlow(0L)
    val mutationTick: StateFlow<Long> = _mutationTick.asStateFlow()

    fun reload() {
        _recentTransactions.value = loadRecent(20L)
        _mutationTick.value = _mutationTick.value + 1L
    }

    private fun loadRecent(limit: Long): List<TransactionItem> {
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        return queries.selectRecentTransactions(limit).executeAsList().map { it.toDomain() }
    }

    fun transactionsForMonth(year: Int, month: Int): List<TransactionItem> {
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        val start = SakuraDateTime.localDateToEpochMillis(SimpleDate(year, month, 1), hour = 0, minute = 0)
        val nextYm = SimpleYearMonth(year, month).plusMonths(1)
        val end = SakuraDateTime.localDateToEpochMillis(
            SimpleDate(nextYm.year, nextYm.month, 1),
            hour = 0,
            minute = 0,
        )
        return queries.selectTransactionsInRange(start, end).executeAsList().map { it.toDomain() }
    }

    fun transactionsInDateRange(
        dateFrom: SimpleDate?,
        dateTo: SimpleDate?,
    ): List<TransactionItem> {
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        val start = if (dateFrom != null) {
            SakuraDateTime.localDateToEpochMillis(dateFrom, hour = 0, minute = 0)
        } else {
            Long.MIN_VALUE
        }
        val end = if (dateTo != null) {
            SakuraDateTime.localDateToEpochMillis(dateTo, hour = 23, minute = 59) + 60_000L
        } else {
            Long.MAX_VALUE
        }
        return queries.selectTransactionsInRange(start, end).executeAsList().map { it.toDomain() }
    }

    fun suggestLabelHistory(
        type: TransactionType,
        query: String,
        limit: Int = 6,
    ): List<TransactionItem> {
        if (type == TransactionType.TRANSFER) return emptyList()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        val rows = queries.searchTransactionNoteHistory(
            txType = type.name,
            query = trimmed,
            rowLimit = (limit * 6).toLong(),
        ).executeAsList()

        val seenLabels = HashSet<String>(limit)
        val result = ArrayList<TransactionItem>(limit)
        for (row in rows) {
            val item = row.toDomain()
            val normalizedLabel = item.note.trim().lowercase()
            if (normalizedLabel.isNotEmpty() && seenLabels.add(normalizedLabel)) {
                result.add(item)
                if (result.size >= limit) break
            }
        }
        return result
    }

    fun recordTransaction(
        type: TransactionType,
        amount: Long,
        pocketId: Long,
        toPocketId: Long? = null,
        categoryId: Long? = null,
        occurredAt: Long,
        note: String = "",
        convertedTargetAmount: Long = amount,
    ): TransactionMutationResult {
        val db = database ?: return TransactionMutationResult.ValidationError(
            TransactionValidationError.DATABASE_UNAVAILABLE,
        )
        if (amount <= 0L || (type == TransactionType.TRANSFER && convertedTargetAmount <= 0L)) {
            return TransactionMutationResult.ValidationError(TransactionValidationError.INVALID_AMOUNT)
        }
        if (type == TransactionType.TRANSFER && (toPocketId == null || toPocketId == pocketId)) {
            return TransactionMutationResult.ValidationError(TransactionValidationError.SAME_POCKET_TRANSFER)
        }
        if (type != TransactionType.TRANSFER && categoryId == null) {
            return TransactionMutationResult.ValidationError(TransactionValidationError.CATEGORY_REQUIRED)
        }

        val queries = db.sakuraDatabaseQueries
        var result: TransactionMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val sourcePocket = queries.selectPocketById(pocketId).executeAsOneOrNull()
            if (sourcePocket == null || sourcePocket.is_archived != 0L) {
                result = TransactionMutationResult.ValidationError(TransactionValidationError.POCKET_NOT_FOUND)
                return@transaction
            }
            if (type == TransactionType.TRANSFER) {
                val destPocket = toPocketId?.let { queries.selectPocketById(it).executeAsOneOrNull() }
                if (destPocket == null || destPocket.is_archived != 0L) {
                    result = TransactionMutationResult.ValidationError(TransactionValidationError.POCKET_NOT_FOUND)
                    return@transaction
                }
            }

            queries.insertTransaction(
                type = type.dbValue,
                amount = amount,
                pocket_id = pocketId,
                to_pocket_id = if (type == TransactionType.TRANSFER) toPocketId else null,
                category_id = if (type == TransactionType.TRANSFER) null else categoryId,
                occurred_at = occurredAt,
                note = note.trim(),
                created_at = now,
                updated_at = now,
            )
            val id = queries.lastInsertTransactionId().executeAsOne()

            when (type) {
                TransactionType.EXPENSE -> {
                    queries.updatePocketBalance(balance = -amount, updated_at = now, id = pocketId)
                }
                TransactionType.INCOME -> {
                    queries.updatePocketBalance(balance = amount, updated_at = now, id = pocketId)
                }
                TransactionType.TRANSFER -> {
                    queries.updatePocketBalance(balance = -amount, updated_at = now, id = pocketId)
                    queries.updatePocketBalance(balance = convertedTargetAmount, updated_at = now, id = toPocketId!!)
                }
            }

            result = TransactionMutationResult.Success(id)
        }

        reload()
        onPocketsMutated()
        return result ?: TransactionMutationResult.ValidationError(
            TransactionValidationError.DATABASE_UNAVAILABLE,
        )
    }

    fun updateTransaction(
        id: Long,
        type: TransactionType,
        amount: Long,
        pocketId: Long,
        toPocketId: Long? = null,
        categoryId: Long? = null,
        occurredAt: Long,
        note: String = "",
        convertedTargetAmount: Long = amount,
    ): TransactionMutationResult {
        val db = database ?: return TransactionMutationResult.ValidationError(
            TransactionValidationError.DATABASE_UNAVAILABLE,
        )
        if (amount <= 0L || (type == TransactionType.TRANSFER && convertedTargetAmount <= 0L)) {
            return TransactionMutationResult.ValidationError(TransactionValidationError.INVALID_AMOUNT)
        }
        if (type == TransactionType.TRANSFER && (toPocketId == null || toPocketId == pocketId)) {
            return TransactionMutationResult.ValidationError(TransactionValidationError.SAME_POCKET_TRANSFER)
        }
        if (type != TransactionType.TRANSFER && categoryId == null) {
            return TransactionMutationResult.ValidationError(TransactionValidationError.CATEGORY_REQUIRED)
        }

        val queries = db.sakuraDatabaseQueries
        var result: TransactionMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val old = queries.selectTransactionById(id).executeAsOneOrNull()
            if (old == null) {
                result = TransactionMutationResult.ValidationError(TransactionValidationError.TRANSACTION_NOT_FOUND)
                return@transaction
            }
            val newSource = queries.selectPocketById(pocketId).executeAsOneOrNull()
            if (newSource == null) {
                result = TransactionMutationResult.ValidationError(TransactionValidationError.POCKET_NOT_FOUND)
                return@transaction
            }
            if (type == TransactionType.TRANSFER) {
                val newDest = toPocketId?.let { queries.selectPocketById(it).executeAsOneOrNull() }
                if (newDest == null) {
                    result = TransactionMutationResult.ValidationError(TransactionValidationError.POCKET_NOT_FOUND)
                    return@transaction
                }
            }

            // Reverse old balance effect
            when (TransactionType.fromDbValue(old.type)) {
                TransactionType.EXPENSE -> {
                    queries.updatePocketBalance(balance = old.amount, updated_at = now, id = old.pocket_id)
                }
                TransactionType.INCOME -> {
                    queries.updatePocketBalance(balance = -old.amount, updated_at = now, id = old.pocket_id)
                }
                TransactionType.TRANSFER -> {
                    queries.updatePocketBalance(balance = old.amount, updated_at = now, id = old.pocket_id)
                    old.to_pocket_id?.let { oldDest ->
                        queries.updatePocketBalance(balance = -old.amount, updated_at = now, id = oldDest)
                    }
                }
            }

            queries.updateTransaction(
                type = type.dbValue,
                amount = amount,
                pocket_id = pocketId,
                to_pocket_id = if (type == TransactionType.TRANSFER) toPocketId else null,
                category_id = if (type == TransactionType.TRANSFER) null else categoryId,
                occurred_at = occurredAt,
                note = note.trim(),
                updated_at = now,
                id = id,
            )

            // Apply new balance effect
            when (type) {
                TransactionType.EXPENSE -> {
                    queries.updatePocketBalance(balance = -amount, updated_at = now, id = pocketId)
                }
                TransactionType.INCOME -> {
                    queries.updatePocketBalance(balance = amount, updated_at = now, id = pocketId)
                }
                TransactionType.TRANSFER -> {
                    queries.updatePocketBalance(balance = -amount, updated_at = now, id = pocketId)
                    queries.updatePocketBalance(balance = convertedTargetAmount, updated_at = now, id = toPocketId!!)
                }
            }

            result = TransactionMutationResult.Success(id)
        }

        reload()
        onPocketsMutated()
        return result ?: TransactionMutationResult.ValidationError(
            TransactionValidationError.DATABASE_UNAVAILABLE,
        )
    }

    fun deleteTransaction(id: Long): TransactionMutationResult {
        val db = database ?: return TransactionMutationResult.ValidationError(
            TransactionValidationError.DATABASE_UNAVAILABLE,
        )
        val queries = db.sakuraDatabaseQueries
        var result: TransactionMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val old = queries.selectTransactionById(id).executeAsOneOrNull()
            if (old == null) {
                result = TransactionMutationResult.ValidationError(TransactionValidationError.TRANSACTION_NOT_FOUND)
                return@transaction
            }

            when (TransactionType.fromDbValue(old.type)) {
                TransactionType.EXPENSE -> {
                    queries.updatePocketBalance(balance = old.amount, updated_at = now, id = old.pocket_id)
                }
                TransactionType.INCOME -> {
                    queries.updatePocketBalance(balance = -old.amount, updated_at = now, id = old.pocket_id)
                }
                TransactionType.TRANSFER -> {
                    queries.updatePocketBalance(balance = old.amount, updated_at = now, id = old.pocket_id)
                    old.to_pocket_id?.let { oldDest ->
                        queries.updatePocketBalance(balance = -old.amount, updated_at = now, id = oldDest)
                    }
                }
            }

            queries.deleteTransactionById(id)
            result = TransactionMutationResult.Success(id)
        }

        reload()
        onPocketsMutated()
        return result ?: TransactionMutationResult.ValidationError(
            TransactionValidationError.DATABASE_UNAVAILABLE,
        )
    }
}

private fun SelectTransactionsInRange.toDomain(): TransactionItem {
    return TransactionItem(
        id = id,
        type = TransactionType.fromDbValue(type),
        amount = amount,
        pocketId = pocket_id,
        toPocketId = to_pocket_id,
        categoryId = category_id,
        occurredAt = occurred_at,
        note = note,
        categoryName = category_name,
        categoryIcon = category_icon,
        categoryColorToken = CategoryColorToken.fromKey(category_color),
        pocketName = pocket_name,
        toPocketName = to_pocket_name,
        pocketCurrencyCode = pocket_currency,
        pocketWalletType = PocketWalletType.fromDbValue(pocket_wallet_type),
        createdAt = created_at,
        updatedAt = updated_at,
    )
}

private fun SelectRecentTransactions.toDomain(): TransactionItem {
    return TransactionItem(
        id = id,
        type = TransactionType.fromDbValue(type),
        amount = amount,
        pocketId = pocket_id,
        toPocketId = to_pocket_id,
        categoryId = category_id,
        occurredAt = occurred_at,
        note = note,
        categoryName = category_name,
        categoryIcon = category_icon,
        categoryColorToken = CategoryColorToken.fromKey(category_color),
        pocketName = pocket_name,
        toPocketName = to_pocket_name,
        pocketCurrencyCode = pocket_currency,
        pocketWalletType = PocketWalletType.fromDbValue(pocket_wallet_type),
        createdAt = created_at,
        updatedAt = updated_at,
    )
}

private fun SearchTransactionNoteHistory.toDomain(): TransactionItem {
    return TransactionItem(
        id = id,
        type = TransactionType.fromDbValue(type),
        amount = amount,
        pocketId = pocket_id,
        toPocketId = to_pocket_id,
        categoryId = category_id,
        occurredAt = occurred_at,
        note = note,
        categoryName = category_name,
        categoryIcon = category_icon,
        categoryColorToken = CategoryColorToken.fromKey(category_color),
        pocketName = pocket_name,
        toPocketName = to_pocket_name,
        pocketCurrencyCode = pocket_currency,
        pocketWalletType = PocketWalletType.fromDbValue(pocket_wallet_type),
        createdAt = created_at,
        updatedAt = updated_at,
    )
}
