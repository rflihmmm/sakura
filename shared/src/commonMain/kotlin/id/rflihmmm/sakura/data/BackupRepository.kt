package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.db.SakuraDatabase

data class BackupPocketRecord(
    val id: Long,
    val name: String,
    val description: String,
    val balance: Long,
    val targetAmount: Long?,
    val colorToken: String,
    val iconKey: String,
    val isPrimary: Long,
    val isArchived: Long,
    val sortOrder: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val walletType: String,
    val currencyCode: String?,
)

data class BackupCategoryRecord(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorToken: String,
    val isDefault: Long,
    val isArchived: Long,
    val sortOrder: Long,
    val createdAt: Long,
    val parentId: Long?,
)

data class BackupTransactionRecord(
    val id: Long,
    val type: String,
    val amount: Long,
    val pocketId: Long,
    val toPocketId: Long?,
    val categoryId: Long?,
    val occurredAt: Long,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class BackupBudgetRecord(
    val id: Long,
    val categoryId: Long,
    val monthKey: String,
    val limitAmount: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val alertThresholdPct: Long,
)

data class BackupPreferenceRecord(
    val prefKey: String,
    val prefValue: String,
    val updatedAt: Long,
)

data class SakuraBackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long,
    val pockets: List<BackupPocketRecord>,
    val categories: List<BackupCategoryRecord>,
    val transactions: List<BackupTransactionRecord>,
    val budgets: List<BackupBudgetRecord>,
    val preferences: List<BackupPreferenceRecord>,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 4
    }
}

class BackupRepository(
    private val database: SakuraDatabase?,
) {
    fun exportToJson(nowMillis: Long): Result<String> = runCatching {
        val queries = database?.sakuraDatabaseQueries
            ?: error("Database is not initialized")
        val snapshot = SakuraBackupSnapshot(
            schemaVersion = SakuraBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAt = nowMillis,
            pockets = queries.selectAllPockets().executeAsList().map {
                BackupPocketRecord(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    balance = it.balance,
                    targetAmount = it.target_amount,
                    colorToken = it.color_token,
                    iconKey = it.icon_key,
                    isPrimary = it.is_primary,
                    isArchived = it.is_archived,
                    sortOrder = it.sort_order,
                    createdAt = it.created_at,
                    updatedAt = it.updated_at,
                    walletType = it.wallet_type,
                    currencyCode = it.currency_code,
                )
            },
            categories = queries.selectAllCategories().executeAsList().map {
                BackupCategoryRecord(
                    id = it.id,
                    name = it.name,
                    type = it.type,
                    iconKey = it.icon_key,
                    colorToken = it.color_token,
                    isDefault = it.is_default,
                    isArchived = it.is_archived,
                    sortOrder = it.sort_order,
                    createdAt = it.created_at,
                    parentId = it.parent_id,
                )
            },
            transactions = queries.selectAllTransactionsForBackup().executeAsList().map {
                BackupTransactionRecord(
                    id = it.id,
                    type = it.type,
                    amount = it.amount,
                    pocketId = it.pocket_id,
                    toPocketId = it.to_pocket_id,
                    categoryId = it.category_id,
                    occurredAt = it.occurred_at,
                    note = it.note,
                    createdAt = it.created_at,
                    updatedAt = it.updated_at,
                )
            },
            budgets = queries.selectAllBudgetsForBackup().executeAsList().map {
                BackupBudgetRecord(
                    id = it.id,
                    categoryId = it.category_id,
                    monthKey = it.month_key,
                    limitAmount = it.limit_amount,
                    createdAt = it.created_at,
                    updatedAt = it.updated_at,
                    alertThresholdPct = it.alert_threshold_pct,
                )
            },
            preferences = queries.selectAllPreferences().executeAsList().map {
                BackupPreferenceRecord(
                    prefKey = it.pref_key,
                    prefValue = it.pref_value,
                    updatedAt = it.updated_at,
                )
            },
        )
        encodeSnapshotToJson(snapshot)
    }

    fun parseAndValidate(json: String): Result<SakuraBackupSnapshot> = runCatching {
        val root = MiniJsonParser(json).parseObject()
        val app = root.optString("app")
        if (app != null && app != "sakura") {
            error("Invalid backup file: unsupported app '$app'")
        }
        val schemaVersion = root.reqLong("schemaVersion").toInt()
        if (schemaVersion !in 1..SakuraBackupSnapshot.CURRENT_SCHEMA_VERSION) {
            error("Unsupported backup schemaVersion: $schemaVersion")
        }
        val exportedAt = root.optLong("exportedAt") ?: 0L

        val pockets = root.reqArray("pockets").map { item ->
            val obj = item.asObject("pocket")
            BackupPocketRecord(
                id = obj.reqLong("id"),
                name = obj.reqString("name"),
                description = obj.optString("description") ?: "",
                balance = obj.reqLong("balance"),
                targetAmount = obj.optLong("target_amount"),
                colorToken = obj.optString("color_token") ?: "primary",
                iconKey = obj.optString("icon_key") ?: "wallet",
                isPrimary = obj.optLong("is_primary") ?: 0L,
                isArchived = obj.optLong("is_archived") ?: 0L,
                sortOrder = obj.optLong("sort_order") ?: 0L,
                createdAt = obj.optLong("created_at") ?: 0L,
                updatedAt = obj.optLong("updated_at") ?: 0L,
                walletType = obj.optString("wallet_type") ?: "BANK",
                currencyCode = obj.optString("currency_code"),
            )
        }

        val categories = root.reqArray("categories").map { item ->
            val obj = item.asObject("category")
            val type = obj.reqString("type")
            require(type == "EXPENSE" || type == "INCOME") {
                "Invalid category type: $type"
            }
            BackupCategoryRecord(
                id = obj.reqLong("id"),
                name = obj.reqString("name"),
                type = type,
                iconKey = obj.reqString("icon_key"),
                colorToken = obj.optString("color_token") ?: "primary",
                isDefault = obj.optLong("is_default") ?: 0L,
                isArchived = obj.optLong("is_archived") ?: 0L,
                sortOrder = obj.optLong("sort_order") ?: 0L,
                createdAt = obj.optLong("created_at") ?: 0L,
                parentId = obj.optLong("parent_id"),
            )
        }

        val transactions = root.reqArray("transactions").map { item ->
            val obj = item.asObject("transaction")
            val type = obj.reqString("type")
            require(type == "EXPENSE" || type == "INCOME" || type == "TRANSFER") {
                "Invalid transaction type: $type"
            }
            val amount = obj.reqLong("amount")
            require(amount > 0L) { "Transaction amount must be > 0" }
            BackupTransactionRecord(
                id = obj.reqLong("id"),
                type = type,
                amount = amount,
                pocketId = obj.reqLong("pocket_id"),
                toPocketId = obj.optLong("to_pocket_id"),
                categoryId = obj.optLong("category_id"),
                occurredAt = obj.reqLong("occurred_at"),
                note = obj.optString("note") ?: "",
                createdAt = obj.optLong("created_at") ?: 0L,
                updatedAt = obj.optLong("updated_at") ?: 0L,
            )
        }

        val budgets = root.reqArray("budgets").map { item ->
            val obj = item.asObject("budget")
            val limitAmount = obj.reqLong("limit_amount")
            require(limitAmount >= 0L) { "Budget limit_amount must be >= 0" }
            BackupBudgetRecord(
                id = obj.reqLong("id"),
                categoryId = obj.reqLong("category_id"),
                monthKey = obj.reqString("month_key"),
                limitAmount = limitAmount,
                createdAt = obj.optLong("created_at") ?: 0L,
                updatedAt = obj.optLong("updated_at") ?: 0L,
                alertThresholdPct = obj.optLong("alert_threshold_pct") ?: 85L,
            )
        }

        val preferences = root.reqArray("preferences").map { item ->
            val obj = item.asObject("preference")
            BackupPreferenceRecord(
                prefKey = obj.reqString("pref_key"),
                prefValue = obj.optString("pref_value") ?: "",
                updatedAt = obj.optLong("updated_at") ?: 0L,
            )
        }

        val pocketIds = pockets.map { it.id }.toSet()
        val categoryIds = categories.map { it.id }.toSet()
        categories.forEach { cat ->
            cat.parentId?.let { pid ->
                require(pid in categoryIds) { "Missing parent category $pid for category ${cat.id}" }
            }
        }
        transactions.forEach { tx ->
            require(tx.pocketId in pocketIds) { "Missing pocket ${tx.pocketId} for transaction ${tx.id}" }
            tx.toPocketId?.let { toId ->
                require(toId in pocketIds) { "Missing to_pocket $toId for transaction ${tx.id}" }
            }
            tx.categoryId?.let { catId ->
                require(catId in categoryIds) { "Missing category $catId for transaction ${tx.id}" }
            }
        }
        budgets.forEach { b ->
            require(b.categoryId in categoryIds) { "Missing category ${b.categoryId} for budget ${b.id}" }
        }

        SakuraBackupSnapshot(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            pockets = pockets,
            categories = categories,
            transactions = transactions,
            budgets = budgets,
            preferences = preferences,
        )
    }

    fun restoreSnapshot(snapshot: SakuraBackupSnapshot): Result<Unit> = runCatching {
        val db = database ?: error("Database is not initialized")
        val queries = db.sakuraDatabaseQueries

        // Sort categories so parent rows are inserted before their child rows.
        val orderedCategories = orderCategoriesParentsFirst(snapshot.categories)

        db.transaction {
            queries.deleteAllBudgets()
            queries.deleteAllTransactions()
            queries.deleteAllCategories()
            queries.deleteAllPockets()
            queries.deleteAllPreferences()

            snapshot.pockets.forEach { p ->
                queries.insertPocketWithId(
                    id = p.id,
                    name = p.name,
                    description = p.description,
                    balance = p.balance,
                    target_amount = p.targetAmount,
                    color_token = p.colorToken,
                    icon_key = p.iconKey,
                    is_primary = p.isPrimary,
                    is_archived = p.isArchived,
                    sort_order = p.sortOrder,
                    created_at = p.createdAt,
                    updated_at = p.updatedAt,
                    wallet_type = p.walletType,
                    currency_code = p.currencyCode,
                )
            }

            orderedCategories.forEach { c ->
                queries.insertCategoryWithId(
                    id = c.id,
                    name = c.name,
                    type = c.type,
                    icon_key = c.iconKey,
                    color_token = c.colorToken,
                    is_default = c.isDefault,
                    is_archived = c.isArchived,
                    sort_order = c.sortOrder,
                    created_at = c.createdAt,
                    parent_id = c.parentId,
                )
            }

            snapshot.transactions.forEach { t ->
                queries.insertTransactionWithId(
                    id = t.id,
                    type = t.type,
                    amount = t.amount,
                    pocket_id = t.pocketId,
                    to_pocket_id = t.toPocketId,
                    category_id = t.categoryId,
                    occurred_at = t.occurredAt,
                    note = t.note,
                    created_at = t.createdAt,
                    updated_at = t.updatedAt,
                )
            }

            snapshot.budgets.forEach { b ->
                queries.insertBudgetWithId(
                    id = b.id,
                    category_id = b.categoryId,
                    month_key = b.monthKey,
                    limit_amount = b.limitAmount,
                    created_at = b.createdAt,
                    updated_at = b.updatedAt,
                    alert_threshold_pct = b.alertThresholdPct,
                )
            }

            snapshot.preferences.forEach { pref ->
                queries.upsertPreference(
                    pref_key = pref.prefKey,
                    pref_value = pref.prefValue,
                    updated_at = pref.updatedAt,
                )
            }
        }
    }

    private fun orderCategoriesParentsFirst(
        categories: List<BackupCategoryRecord>,
    ): List<BackupCategoryRecord> {
        val remaining = categories.toMutableList()
        val insertedIds = mutableSetOf<Long>()
        val ordered = ArrayList<BackupCategoryRecord>(categories.size)
        while (remaining.isNotEmpty()) {
            var progressed = false
            val iter = remaining.iterator()
            while (iter.hasNext()) {
                val cat = iter.next()
                if (cat.parentId == null || cat.parentId in insertedIds) {
                    ordered.add(cat)
                    insertedIds.add(cat.id)
                    iter.remove()
                    progressed = true
                }
            }
            if (!progressed) {
                error("Cyclic parent_id reference in backup categories")
            }
        }
        return ordered
    }
}

private fun encodeSnapshotToJson(snapshot: SakuraBackupSnapshot): String {
    val sb = StringBuilder(4096)
    sb.append("{\n")
    sb.append("  \"app\": \"sakura\",\n")
    sb.append("  \"schemaVersion\": ").append(snapshot.schemaVersion).append(",\n")
    sb.append("  \"exportedAt\": ").append(snapshot.exportedAt).append(",\n")

    sb.append("  \"pockets\": [\n")
    snapshot.pockets.forEachIndexed { idx, p ->
        sb.append("    {")
            .append("\"id\":").append(p.id).append(',')
            .append("\"name\":").appendJsonStr(p.name).append(',')
            .append("\"description\":").appendJsonStr(p.description).append(',')
            .append("\"balance\":").append(p.balance).append(',')
            .append("\"target_amount\":").appendJsonLong(p.targetAmount).append(',')
            .append("\"color_token\":").appendJsonStr(p.colorToken).append(',')
            .append("\"icon_key\":").appendJsonStr(p.iconKey).append(',')
            .append("\"is_primary\":").append(p.isPrimary).append(',')
            .append("\"is_archived\":").append(p.isArchived).append(',')
            .append("\"sort_order\":").append(p.sortOrder).append(',')
            .append("\"created_at\":").append(p.createdAt).append(',')
            .append("\"updated_at\":").append(p.updatedAt).append(',')
            .append("\"wallet_type\":").appendJsonStr(p.walletType).append(',')
            .append("\"currency_code\":").appendJsonStr(p.currencyCode)
            .append('}')
        if (idx < snapshot.pockets.lastIndex) sb.append(',')
        sb.append('\n')
    }
    sb.append("  ],\n")

    sb.append("  \"categories\": [\n")
    snapshot.categories.forEachIndexed { idx, c ->
        sb.append("    {")
            .append("\"id\":").append(c.id).append(',')
            .append("\"name\":").appendJsonStr(c.name).append(',')
            .append("\"type\":").appendJsonStr(c.type).append(',')
            .append("\"icon_key\":").appendJsonStr(c.iconKey).append(',')
            .append("\"color_token\":").appendJsonStr(c.colorToken).append(',')
            .append("\"is_default\":").append(c.isDefault).append(',')
            .append("\"is_archived\":").append(c.isArchived).append(',')
            .append("\"sort_order\":").append(c.sortOrder).append(',')
            .append("\"created_at\":").append(c.createdAt).append(',')
            .append("\"parent_id\":").appendJsonLong(c.parentId)
            .append('}')
        if (idx < snapshot.categories.lastIndex) sb.append(',')
        sb.append('\n')
    }
    sb.append("  ],\n")

    sb.append("  \"transactions\": [\n")
    snapshot.transactions.forEachIndexed { idx, t ->
        sb.append("    {")
            .append("\"id\":").append(t.id).append(',')
            .append("\"type\":").appendJsonStr(t.type).append(',')
            .append("\"amount\":").append(t.amount).append(',')
            .append("\"pocket_id\":").append(t.pocketId).append(',')
            .append("\"to_pocket_id\":").appendJsonLong(t.toPocketId).append(',')
            .append("\"category_id\":").appendJsonLong(t.categoryId).append(',')
            .append("\"occurred_at\":").append(t.occurredAt).append(',')
            .append("\"note\":").appendJsonStr(t.note).append(',')
            .append("\"created_at\":").append(t.createdAt).append(',')
            .append("\"updated_at\":").append(t.updatedAt)
            .append('}')
        if (idx < snapshot.transactions.lastIndex) sb.append(',')
        sb.append('\n')
    }
    sb.append("  ],\n")

    sb.append("  \"budgets\": [\n")
    snapshot.budgets.forEachIndexed { idx, b ->
        sb.append("    {")
            .append("\"id\":").append(b.id).append(',')
            .append("\"category_id\":").append(b.categoryId).append(',')
            .append("\"month_key\":").appendJsonStr(b.monthKey).append(',')
            .append("\"limit_amount\":").append(b.limitAmount).append(',')
            .append("\"created_at\":").append(b.createdAt).append(',')
            .append("\"updated_at\":").append(b.updatedAt).append(',')
            .append("\"alert_threshold_pct\":").append(b.alertThresholdPct)
            .append('}')
        if (idx < snapshot.budgets.lastIndex) sb.append(',')
        sb.append('\n')
    }
    sb.append("  ],\n")

    sb.append("  \"preferences\": [\n")
    snapshot.preferences.forEachIndexed { idx, pref ->
        sb.append("    {")
            .append("\"pref_key\":").appendJsonStr(pref.prefKey).append(',')
            .append("\"pref_value\":").appendJsonStr(pref.prefValue).append(',')
            .append("\"updated_at\":").append(pref.updatedAt)
            .append('}')
        if (idx < snapshot.preferences.lastIndex) sb.append(',')
        sb.append('\n')
    }
    sb.append("  ]\n")
    sb.append('}')
    return sb.toString()
}

private fun StringBuilder.appendJsonLong(value: Long?): StringBuilder =
    if (value == null) append("null") else append(value)

private fun StringBuilder.appendJsonStr(value: String?): StringBuilder {
    if (value == null) return append("null")
    append('"')
    value.forEach { ch ->
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch.code < 0x20) {
                append("\\u").append(ch.code.toString(16).padStart(4, '0'))
            } else {
                append(ch)
            }
        }
    }
    return append('"')
}

private class MiniJsonParser(private val input: String) {
    private var pos = 0

    fun parseObject(): Map<String, Any?> {
        skipWs()
        expect('{')
        skipWs()
        val map = linkedMapOf<String, Any?>()
        if (peek() == '}') {
            pos++
            return map
        }
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            expect(':')
            skipWs()
            map[key] = parseValue()
            skipWs()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> error("Expected ',' or '}' at position $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        skipWs()
        val list = mutableListOf<Any?>()
        if (peek() == ']') {
            pos++
            return list
        }
        while (true) {
            skipWs()
            list.add(parseValue())
            skipWs()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> error("Expected ',' or ']' at position $pos")
            }
        }
    }

    private fun parseValue(): Any? {
        skipWs()
        return when (val ch = peek()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> {
                expectWord("true")
                true
            }
            'f' -> {
                expectWord("false")
                false
            }
            'n' -> {
                expectWord("null")
                null
            }
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected character '$ch' at position $pos")
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) error("Unterminated escape at $pos")
                    when (val esc = input[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > input.length) error("Invalid unicode escape at $pos")
                            val hex = input.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> error("Invalid escape '\\$esc' at $pos")
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (peek() == '-') pos++
        while (pos < input.length && input[pos] in '0'..'9') pos++
        var isFloat = false
        if (pos < input.length && input[pos] == '.') {
            isFloat = true
            pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            isFloat = true
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        val raw = input.substring(start, pos)
        return if (isFloat) raw.toDouble() else raw.toLong()
    }

    private fun expectWord(word: String) {
        if (!input.startsWith(word, pos)) error("Expected '$word' at $pos")
        pos += word.length
    }

    private fun expect(expected: Char) {
        if (pos >= input.length || input[pos] != expected) {
            error("Expected '$expected' at position $pos")
        }
        pos++
    }

    private fun peek(): Char {
        if (pos >= input.length) error("Unexpected end of JSON")
        return input[pos]
    }

    private fun skipWs() {
        while (pos < input.length && input[pos].isWhitespace()) pos++
    }
}

@Suppress("UNCHECKED_CAST")
private fun Any?.asObject(label: String): Map<String, Any?> =
    this as? Map<String, Any?> ?: error("Expected JSON object for $label")

private fun Map<String, Any?>.reqString(key: String): String =
    this[key] as? String ?: error("Missing or invalid string '$key'")

private fun Map<String, Any?>.optString(key: String): String? =
    this[key] as? String

private fun Map<String, Any?>.reqLong(key: String): Long =
    (this[key] as? Number)?.toLong() ?: error("Missing or invalid integer '$key'")

private fun Map<String, Any?>.optLong(key: String): Long? =
    (this[key] as? Number)?.toLong()

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.reqArray(key: String): List<Any?> =
    this[key] as? List<Any?> ?: error("Missing or invalid array '$key'")
