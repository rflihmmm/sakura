package id.rflihmmm.sakura.db

import app.cash.sqldelight.db.SqlDriver
import id.rflihmmm.sakura.data.NumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

object PreferenceKeys {
    const val THEME_COLOR: String = "theme_color"
    const val DARK_MODE: String = "dark_mode"
    const val CURRENCY_CODE: String = "currency_code"
    const val CYCLE_START_DAY: String = "cycle_start_day"
    const val REMINDER_ENABLED: String = "reminder_enabled"
    const val REMINDER_TIME: String = "reminder_time"
    const val BIOMETRIC_ENABLED: String = "biometric_enabled"
    const val LANGUAGE: String = "language"
    const val USER_NAME: String = "user_name"
    const val SUMMARY_NUMBER_FORMAT: String = "summary_number_format"
    const val NUMBER_FORMAT: String = "number_format"
    const val SETUP_COMPLETED: String = "setup_completed"
    const val HIDE_HOME_BALANCE: String = "hide_home_balance"
    const val HOME_BALANCE_MODE: String = "home_balance_mode"
    const val UPDATE_REMIND_AFTER_MILLIS: String = "update_remind_after_millis"
    const val LAST_SEEN_APP_VERSION: String = "last_seen_app_version"
    const val PENDING_CHANGELOG_VERSION: String = "pending_changelog_version"
    const val PENDING_CHANGELOG_BODY: String = "pending_changelog_body"
}

private data class CategorySeedSpec(
    val name: String,
    val iconKey: String,
    val colorToken: String,
    val subCategories: List<String> = emptyList(),
)

object SakuraDatabaseFactory {
    const val DATABASE_NAME: String = "sakura.db"

    fun create(driverFactory: DatabaseDriverFactory, nowMillis: Long): SakuraDatabase {
        val driver = driverFactory.createDriver()
        val database = SakuraDatabase(driver)
        seedPreferencesIfAbsent(database, nowMillis)
        return database
    }

    fun seedPreferencesIfAbsent(database: SakuraDatabase, nowMillis: Long) {
        database.transaction {
            val queries = database.sakuraDatabaseQueries
            val defaultPrefs = listOf(
                PreferenceKeys.THEME_COLOR to "pink",
                PreferenceKeys.DARK_MODE to "system",
                PreferenceKeys.CURRENCY_CODE to "IDR",
                PreferenceKeys.CYCLE_START_DAY to "1",
                PreferenceKeys.REMINDER_ENABLED to "false",
                PreferenceKeys.REMINDER_TIME to "20:00",
                PreferenceKeys.BIOMETRIC_ENABLED to "true",
                PreferenceKeys.LANGUAGE to "en",
                PreferenceKeys.USER_NAME to "",
                PreferenceKeys.SUMMARY_NUMBER_FORMAT to "rb_jt_m",
            )
            defaultPrefs.forEach { (key, value) ->
                queries.insertPreferenceIfAbsent(
                    pref_key = key,
                    pref_value = value,
                    updated_at = nowMillis,
                )
            }

            if (queries.selectPreference(PreferenceKeys.SETUP_COMPLETED).executeAsOneOrNull() == null) {
                val hasExistingData = queries.countPockets().executeAsOne() > 0L ||
                    queries.countCategories().executeAsOne() > 0L
                queries.insertPreferenceIfAbsent(
                    pref_key = PreferenceKeys.SETUP_COMPLETED,
                    pref_value = if (hasExistingData) "true" else "false",
                    updated_at = nowMillis,
                )
            }
        }
    }

    fun seedDefaultsIfEmpty(database: SakuraDatabase, nowMillis: Long) {
        database.transaction {
            seedPreferencesIfAbsent(database, nowMillis)
            val queries = database.sakuraDatabaseQueries
            queries.upsertPreference(
                pref_key = PreferenceKeys.SETUP_COMPLETED,
                pref_value = "true",
                updated_at = nowMillis,
            )

            if (queries.countPockets().executeAsOne() == 0L) {
                queries.insertPocket(
                    name = "Monthly Pocket",
                    description = "BCA",
                    balance = 0L,
                    target_amount = null,
                    color_token = "primary",
                    icon_key = "wallet",
                    is_primary = 1L,
                    sort_order = 0L,
                    created_at = nowMillis,
                    updated_at = nowMillis,
                    wallet_type = "BANK",
                    currency_code = null,
                )
                queries.insertPocket(
                    name = "Sakura Savings",
                    description = "GoPay",
                    balance = 0L,
                    target_amount = 10_000_000L,
                    color_token = "tertiary",
                    icon_key = "savings",
                    is_primary = 0L,
                    sort_order = 1L,
                    created_at = nowMillis,
                    updated_at = nowMillis,
                    wallet_type = "EWALLET",
                    currency_code = null,
                )
                queries.insertPocket(
                    name = "Emergency Fund",
                    description = "CASH",
                    balance = 0L,
                    target_amount = null,
                    color_token = "secondary",
                    icon_key = "payments",
                    is_primary = 0L,
                    sort_order = 2L,
                    created_at = nowMillis,
                    updated_at = nowMillis,
                    wallet_type = "CASH",
                    currency_code = null,
                )
            }

            if (queries.countCategories().executeAsOne() == 0L) {
                seedCategoriesForLanguage(queries, AppLanguage.EN, nowMillis)
            }
        }
    }

    fun completeSetup(
        database: SakuraDatabase,
        userName: String,
        themeColor: SakuraThemeColor,
        darkModeOverride: Boolean?,
        language: AppLanguage,
        currency: SakuraCurrency,
        numberFormat: NumberFormatStyle,
        primaryPocketName: String,
        initialBalance: Long,
        nowMillis: Long,
    ) {
        val resolvedUserName = userName.trim()
        val resolvedPocketName = primaryPocketName.trim().ifEmpty { defaultPrimaryPocketName(language) }
        val resolvedBalance = initialBalance.coerceAtLeast(0L)

        database.transaction {
            val queries = database.sakuraDatabaseQueries
            val prefs = listOf(
                PreferenceKeys.USER_NAME to resolvedUserName,
                PreferenceKeys.THEME_COLOR to themeColor.key,
                PreferenceKeys.DARK_MODE to (darkModeOverride?.toString() ?: "system"),
                PreferenceKeys.LANGUAGE to language.code,
                PreferenceKeys.CURRENCY_CODE to currency.code,
                PreferenceKeys.NUMBER_FORMAT to numberFormat.key,
                PreferenceKeys.SETUP_COMPLETED to "true",
            )
            prefs.forEach { (key, value) ->
                queries.upsertPreference(
                    pref_key = key,
                    pref_value = value,
                    updated_at = nowMillis,
                )
            }

            if (queries.countPockets().executeAsOne() == 0L) {
                queries.insertPocket(
                    name = resolvedPocketName,
                    description = "",
                    balance = resolvedBalance,
                    target_amount = null,
                    color_token = "primary",
                    icon_key = "wallet",
                    is_primary = 1L,
                    sort_order = 0L,
                    created_at = nowMillis,
                    updated_at = nowMillis,
                    wallet_type = "BANK",
                    currency_code = null,
                )
            }

            if (queries.countCategories().executeAsOne() == 0L) {
                seedCategoriesForLanguage(queries, language, nowMillis)
            }
        }
    }

    fun defaultPrimaryPocketName(language: AppLanguage): String {
        return when (language) {
            AppLanguage.ID -> "Saku Bulanan"
            AppLanguage.EN -> "Monthly Pocket"
        }
    }

    private fun seedCategoriesForLanguage(
        queries: SakuraDatabaseQueries,
        language: AppLanguage,
        nowMillis: Long,
    ) {
        val expenseSpecs = when (language) {
            AppLanguage.ID -> listOf(
                CategorySeedSpec("Kebutuhan Pokok", "shopping_bag", "primary"),
                CategorySeedSpec(
                    name = "Makan & Kopi",
                    iconKey = "coffee",
                    colorToken = "secondary",
                    subCategories = listOf("Makan di Luar", "Kopi & Camilan", "Belanja Harian"),
                ),
                CategorySeedSpec(
                    name = "Transportasi",
                    iconKey = "commute",
                    colorToken = "primary",
                    subCategories = listOf("Transportasi Umum", "Bensin & Parkir"),
                ),
                CategorySeedSpec("Tagihan & Utilitas", "receipt", "secondary"),
                CategorySeedSpec("Hiburan", "celebration", "tertiary"),
            )

            AppLanguage.EN -> listOf(
                CategorySeedSpec("Essentials", "shopping_bag", "primary"),
                CategorySeedSpec(
                    name = "Food & Coffee",
                    iconKey = "coffee",
                    colorToken = "secondary",
                    subCategories = listOf("Dining Out", "Coffee & Snacks", "Groceries"),
                ),
                CategorySeedSpec(
                    name = "Transport",
                    iconKey = "commute",
                    colorToken = "primary",
                    subCategories = listOf("Public Transit", "Fuel & Parking"),
                ),
                CategorySeedSpec("Bills & Utilities", "receipt", "secondary"),
                CategorySeedSpec("Leisure", "celebration", "tertiary"),
            )
        }

        expenseSpecs.forEachIndexed { index, spec ->
            queries.insertCategory(
                name = spec.name,
                type = "EXPENSE",
                icon_key = spec.iconKey,
                color_token = spec.colorToken,
                is_default = 1L,
                sort_order = index.toLong(),
                created_at = nowMillis,
                parent_id = null,
            )
            val parentId = queries.lastInsertCategoryId().executeAsOne()
            spec.subCategories.forEachIndexed { subIdx, subName ->
                queries.insertCategory(
                    name = subName,
                    type = "EXPENSE",
                    icon_key = spec.iconKey,
                    color_token = spec.colorToken,
                    is_default = 1L,
                    sort_order = subIdx.toLong(),
                    created_at = nowMillis,
                    parent_id = parentId,
                )
            }
        }

        val incomeSpecs = when (language) {
            AppLanguage.ID -> listOf(
                CategorySeedSpec("Gaji", "payments", "tertiary"),
                CategorySeedSpec("Freelance", "work", "tertiary"),
                CategorySeedSpec("Pemasukan Lainnya", "add_circle", "primary"),
            )

            AppLanguage.EN -> listOf(
                CategorySeedSpec("Salary", "payments", "tertiary"),
                CategorySeedSpec("Freelance", "work", "tertiary"),
                CategorySeedSpec("Other Income", "add_circle", "primary"),
            )
        }

        incomeSpecs.forEachIndexed { index, spec ->
            queries.insertCategory(
                name = spec.name,
                type = "INCOME",
                icon_key = spec.iconKey,
                color_token = spec.colorToken,
                is_default = 1L,
                sort_order = index.toLong(),
                created_at = nowMillis,
                parent_id = null,
            )
        }
    }
}
