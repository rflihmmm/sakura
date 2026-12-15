package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.db.Pockets
import id.rflihmmm.sakura.db.SakuraDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PocketWalletType(val dbValue: String) {
    BANK("BANK"),
    EWALLET("EWALLET"),
    CASH("CASH"),
    VALAS("VALAS");

    companion object {
        fun fromDbValue(value: String?): PocketWalletType {
            return entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: BANK
        }
    }
}

data class PocketItem(
    val id: Long,
    val name: String,
    val description: String,
    val balance: Long,
    val targetAmount: Long?,
    val colorToken: CategoryColorToken,
    val iconKey: String,
    val walletType: PocketWalletType,
    val currencyCode: String?,
    val isPrimary: Boolean,
    val isArchived: Boolean,
    val sortOrder: Long,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun effectiveCurrencyCode(primaryCurrency: SakuraCurrency): String {
        return if (walletType == PocketWalletType.VALAS && !currencyCode.isNullOrBlank()) {
            currencyCode.trim().uppercase()
        } else {
            primaryCurrency.code
        }
    }
}

enum class PocketValidationError {
    EMPTY_NAME,
    DUPLICATE_NAME,
    NEGATIVE_BALANCE,
    INVALID_TARGET_AMOUNT,
    MISSING_VALAS_CURRENCY,
    LAST_ACTIVE_POCKET,
    PRIMARY_POCKET_CANNOT_ARCHIVE,
    SAME_POCKET_TRANSFER,
    INVALID_TRANSFER_AMOUNT,
    INSUFFICIENT_BALANCE,
    INVALID_CONVERTED_AMOUNT,
    POCKET_NOT_FOUND,
    DATABASE_UNAVAILABLE,
}

sealed interface PocketMutationResult {
    data class Success(val pocketId: Long) : PocketMutationResult
    data class ValidationError(val reason: PocketValidationError) : PocketMutationResult
}

data class PocketSummaryTotals(
    val primaryCurrencyTotal: Long,
    val primaryCurrencyPocketCount: Int,
    val valasPockets: List<Pair<String, Long>>,
    val totalActivePockets: Int,
)

fun computePocketSummary(
    pockets: List<PocketItem>,
    primaryCurrency: SakuraCurrency,
): PocketSummaryTotals {
    val active = pockets.filter { !it.isArchived }
    val primaryCode = primaryCurrency.code
    val primaryPockets = active.filter { it.effectiveCurrencyCode(primaryCurrency) == primaryCode }
    val valasTotals = active
        .filter { it.effectiveCurrencyCode(primaryCurrency) != primaryCode }
        .groupBy { it.effectiveCurrencyCode(primaryCurrency) }
        .map { (code, list) -> code to list.sumOf { it.balance } }
        .sortedBy { it.first }

    return PocketSummaryTotals(
        primaryCurrencyTotal = primaryPockets.sumOf { it.balance },
        primaryCurrencyPocketCount = primaryPockets.size,
        valasPockets = valasTotals,
        totalActivePockets = active.size,
    )
}

class PocketRepository(
    private val database: SakuraDatabase?,
    private val nowProvider: () -> Long = { 0L },
) {
    private val _pockets = MutableStateFlow(loadAll())
    val pockets: StateFlow<List<PocketItem>> = _pockets.asStateFlow()

    fun reload() {
        _pockets.value = loadAll()
    }

    private fun loadAll(): List<PocketItem> {
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        return queries.selectAllPockets().executeAsList().map { it.toDomain() }
    }

    fun createPocket(
        name: String,
        description: String,
        initialBalance: Long,
        targetAmount: Long?,
        colorToken: CategoryColorToken,
        iconKey: String,
        walletType: PocketWalletType,
        currencyCode: String?,
        isPrimary: Boolean,
    ): PocketMutationResult {
        val db = database ?: return PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return PocketMutationResult.ValidationError(PocketValidationError.EMPTY_NAME)
        }
        if (initialBalance < 0L) {
            return PocketMutationResult.ValidationError(PocketValidationError.NEGATIVE_BALANCE)
        }
        if (targetAmount != null && targetAmount < 0L) {
            return PocketMutationResult.ValidationError(PocketValidationError.INVALID_TARGET_AMOUNT)
        }
        val normalizedCurrency = if (walletType == PocketWalletType.VALAS) {
            currencyCode?.trim()?.uppercase()?.takeIf { it.length == 3 }
                ?: return PocketMutationResult.ValidationError(PocketValidationError.MISSING_VALAS_CURRENCY)
        } else {
            null
        }

        val queries = db.sakuraDatabaseQueries
        var result: PocketMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val all = queries.selectAllPockets().executeAsList().map { it.toDomain() }
            val hasDuplicate = all.any {
                !it.isArchived && it.name.trim().equals(trimmedName, ignoreCase = true)
            }
            if (hasDuplicate) {
                result = PocketMutationResult.ValidationError(PocketValidationError.DUPLICATE_NAME)
                return@transaction
            }

            if (isPrimary) {
                queries.clearPrimaryPocket(now)
            }

            val nextSortOrder = (all.maxOfOrNull { it.sortOrder } ?: -1L) + 1L
            queries.insertPocket(
                name = trimmedName,
                description = description.trim(),
                balance = initialBalance,
                target_amount = targetAmount,
                color_token = colorToken.key,
                icon_key = iconKey.ifBlank { "wallet" },
                is_primary = if (isPrimary) 1L else 0L,
                sort_order = nextSortOrder,
                created_at = now,
                updated_at = now,
                wallet_type = walletType.dbValue,
                currency_code = normalizedCurrency,
            )
            val id = queries.lastInsertPocketId().executeAsOne()
            result = PocketMutationResult.Success(id)
        }

        reload()
        return result ?: PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
    }

    fun updatePocket(
        id: Long,
        name: String,
        description: String,
        balance: Long,
        targetAmount: Long?,
        colorToken: CategoryColorToken,
        iconKey: String,
        walletType: PocketWalletType,
        currencyCode: String?,
        isPrimary: Boolean,
    ): PocketMutationResult {
        val db = database ?: return PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return PocketMutationResult.ValidationError(PocketValidationError.EMPTY_NAME)
        }
        if (balance < 0L) {
            return PocketMutationResult.ValidationError(PocketValidationError.NEGATIVE_BALANCE)
        }
        if (targetAmount != null && targetAmount < 0L) {
            return PocketMutationResult.ValidationError(PocketValidationError.INVALID_TARGET_AMOUNT)
        }
        val normalizedCurrency = if (walletType == PocketWalletType.VALAS) {
            currencyCode?.trim()?.uppercase()?.takeIf { it.length == 3 }
                ?: return PocketMutationResult.ValidationError(PocketValidationError.MISSING_VALAS_CURRENCY)
        } else {
            null
        }

        val queries = db.sakuraDatabaseQueries
        var result: PocketMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val all = queries.selectAllPockets().executeAsList().map { it.toDomain() }
            val existing = all.firstOrNull { it.id == id }
            if (existing == null) {
                result = PocketMutationResult.ValidationError(PocketValidationError.POCKET_NOT_FOUND)
                return@transaction
            }

            val hasDuplicate = all.any {
                it.id != id && !it.isArchived && it.name.trim().equals(trimmedName, ignoreCase = true)
            }
            if (hasDuplicate) {
                result = PocketMutationResult.ValidationError(PocketValidationError.DUPLICATE_NAME)
                return@transaction
            }

            if (isPrimary && !existing.isPrimary) {
                queries.clearPrimaryPocket(now)
            }

            // Keep primary status if this is the only primary pocket and user tries to uncheck it
            val finalIsPrimary = if (existing.isPrimary && !isPrimary) {
                val otherPrimaryExists = all.any { it.id != id && !it.isArchived && it.isPrimary }
                !otherPrimaryExists
            } else {
                isPrimary
            }

            queries.updatePocket(
                name = trimmedName,
                description = description.trim(),
                balance = balance,
                target_amount = targetAmount,
                color_token = colorToken.key,
                icon_key = iconKey.ifBlank { existing.iconKey },
                wallet_type = walletType.dbValue,
                currency_code = normalizedCurrency,
                is_primary = if (finalIsPrimary) 1L else 0L,
                updated_at = now,
                id = id,
            )
            result = PocketMutationResult.Success(id)
        }

        reload()
        return result ?: PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
    }

    fun archivePocket(id: Long): PocketMutationResult {
        val db = database ?: return PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
        val queries = db.sakuraDatabaseQueries
        var result: PocketMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val existing = queries.selectPocketById(id).executeAsOneOrNull()?.toDomain()
            if (existing == null) {
                result = PocketMutationResult.ValidationError(PocketValidationError.POCKET_NOT_FOUND)
                return@transaction
            }
            if (existing.isArchived) {
                result = PocketMutationResult.Success(id)
                return@transaction
            }
            if (existing.isPrimary) {
                result = PocketMutationResult.ValidationError(PocketValidationError.PRIMARY_POCKET_CANNOT_ARCHIVE)
                return@transaction
            }
            val activeCount = queries.countActivePockets().executeAsOne()
            if (activeCount <= 1L) {
                result = PocketMutationResult.ValidationError(PocketValidationError.LAST_ACTIVE_POCKET)
                return@transaction
            }

            queries.setPocketArchived(is_archived = 1L, updated_at = now, id = id)
            result = PocketMutationResult.Success(id)
        }

        reload()
        return result ?: PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
    }

    fun restorePocket(id: Long): PocketMutationResult {
        val db = database ?: return PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
        val queries = db.sakuraDatabaseQueries
        var result: PocketMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val all = queries.selectAllPockets().executeAsList().map { it.toDomain() }
            val existing = all.firstOrNull { it.id == id }
            if (existing == null) {
                result = PocketMutationResult.ValidationError(PocketValidationError.POCKET_NOT_FOUND)
                return@transaction
            }
            if (!existing.isArchived) {
                result = PocketMutationResult.Success(id)
                return@transaction
            }

            val hasDuplicate = all.any {
                it.id != id && !it.isArchived && it.name.trim().equals(existing.name.trim(), ignoreCase = true)
            }
            if (hasDuplicate) {
                result = PocketMutationResult.ValidationError(PocketValidationError.DUPLICATE_NAME)
                return@transaction
            }

            queries.setPocketArchived(is_archived = 0L, updated_at = now, id = id)
            result = PocketMutationResult.Success(id)
        }

        reload()
        return result ?: PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
    }

    fun transferBetweenPockets(
        fromPocketId: Long,
        toPocketId: Long,
        sourceAmount: Long,
        convertedTargetAmount: Long = sourceAmount,
        note: String = "",
    ): PocketMutationResult {
        val db = database ?: return PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
        if (fromPocketId == toPocketId) {
            return PocketMutationResult.ValidationError(PocketValidationError.SAME_POCKET_TRANSFER)
        }
        if (sourceAmount <= 0L) {
            return PocketMutationResult.ValidationError(PocketValidationError.INVALID_TRANSFER_AMOUNT)
        }
        if (convertedTargetAmount <= 0L) {
            return PocketMutationResult.ValidationError(PocketValidationError.INVALID_CONVERTED_AMOUNT)
        }

        val queries = db.sakuraDatabaseQueries
        var result: PocketMutationResult? = null
        val now = nowProvider()

        db.transaction {
            val fromPocket = queries.selectPocketById(fromPocketId).executeAsOneOrNull()?.toDomain()
            val toPocket = queries.selectPocketById(toPocketId).executeAsOneOrNull()?.toDomain()
            if (fromPocket == null || toPocket == null || fromPocket.isArchived || toPocket.isArchived) {
                result = PocketMutationResult.ValidationError(PocketValidationError.POCKET_NOT_FOUND)
                return@transaction
            }
            if (sourceAmount > fromPocket.balance) {
                result = PocketMutationResult.ValidationError(PocketValidationError.INSUFFICIENT_BALANCE)
                return@transaction
            }

            queries.insertTransaction(
                type = "TRANSFER",
                amount = sourceAmount,
                pocket_id = fromPocketId,
                to_pocket_id = toPocketId,
                category_id = null,
                occurred_at = now,
                note = note.trim(),
                created_at = now,
                updated_at = now,
            )
            queries.updatePocketBalance(balance = -sourceAmount, updated_at = now, id = fromPocketId)
            queries.updatePocketBalance(balance = convertedTargetAmount, updated_at = now, id = toPocketId)
            result = PocketMutationResult.Success(toPocketId)
        }

        reload()
        return result ?: PocketMutationResult.ValidationError(PocketValidationError.DATABASE_UNAVAILABLE)
    }
}

private fun Pockets.toDomain(): PocketItem {
    return PocketItem(
        id = id,
        name = name,
        description = description,
        balance = balance,
        targetAmount = target_amount,
        colorToken = CategoryColorToken.fromKey(color_token),
        iconKey = icon_key,
        walletType = PocketWalletType.fromDbValue(wallet_type),
        currencyCode = currency_code,
        isPrimary = is_primary != 0L,
        isArchived = is_archived != 0L,
        sortOrder = sort_order,
        createdAt = created_at,
        updatedAt = updated_at,
    )
}
