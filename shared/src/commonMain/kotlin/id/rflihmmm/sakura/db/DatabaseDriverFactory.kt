package id.rflihmmm.sakura.db

import app.cash.sqldelight.db.SqlDriver

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

object PreferenceKeys {
    const val THEME_COLOR: String = "theme_color"
    const val APP_ICON_VARIANT: String = "app_icon_variant"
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
}

object SakuraDatabaseFactory {
    const val DATABASE_NAME: String = "sakura.db"

    fun create(driverFactory: DatabaseDriverFactory, nowMillis: Long): SakuraDatabase {
        val driver = driverFactory.createDriver()
        val database = SakuraDatabase(driver)
        seedDefaultsIfEmpty(database, nowMillis)
        return database
    }

    fun seedDefaultsIfEmpty(database: SakuraDatabase, nowMillis: Long) {
        database.transaction {
            val queries = database.sakuraDatabaseQueries
            val defaultPrefs = listOf(
                PreferenceKeys.THEME_COLOR to "pink",
                PreferenceKeys.APP_ICON_VARIANT to "pink",
                PreferenceKeys.DARK_MODE to "system",
                PreferenceKeys.CURRENCY_CODE to "IDR",
                PreferenceKeys.CYCLE_START_DAY to "1",
                PreferenceKeys.REMINDER_ENABLED to "false",
                PreferenceKeys.REMINDER_TIME to "20:00",
                PreferenceKeys.BIOMETRIC_ENABLED to "true",
                PreferenceKeys.LANGUAGE to "en",
                PreferenceKeys.USER_NAME to "Rafli",
                PreferenceKeys.SUMMARY_NUMBER_FORMAT to "rb_jt_m",
            )
            defaultPrefs.forEach { (key, value) ->
                queries.insertPreferenceIfAbsent(
                    pref_key = key,
                    pref_value = value,
                    updated_at = nowMillis,
                )
            }

            if (queries.countPockets().executeAsOne() == 0L) {
                queries.insertPocket(
                    name = "Daily Pocket",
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
                val defaultExpenses = listOf(
                    Triple("Essentials", "shopping_bag", "primary"),
                    Triple("Food & Coffee", "coffee", "secondary"),
                    Triple("Transport", "commute", "primary"),
                    Triple("Bills & Utilities", "receipt", "secondary"),
                    Triple("Leisure", "celebration", "tertiary"),
                )
                defaultExpenses.forEachIndexed { index, (name, icon, color) ->
                    queries.insertCategory(
                        name = name,
                        type = "EXPENSE",
                        icon_key = icon,
                        color_token = color,
                        is_default = 1L,
                        sort_order = index.toLong(),
                        created_at = nowMillis,
                        parent_id = null,
                    )
                    val parentId = queries.lastInsertCategoryId().executeAsOne()
                    val subCategories = when (name) {
                        "Food & Coffee" -> listOf("Dining Out", "Coffee & Snacks", "Groceries")
                        "Transport" -> listOf("Public Transit", "Fuel & Parking")
                        else -> emptyList()
                    }
                    subCategories.forEachIndexed { subIdx, subName ->
                        queries.insertCategory(
                            name = subName,
                            type = "EXPENSE",
                            icon_key = icon,
                            color_token = color,
                            is_default = 1L,
                            sort_order = subIdx.toLong(),
                            created_at = nowMillis,
                            parent_id = parentId,
                        )
                    }
                }

                val defaultIncomes = listOf(
                    Triple("Salary", "payments", "tertiary"),
                    Triple("Freelance", "work", "tertiary"),
                    Triple("Other Income", "add_circle", "primary"),
                )
                defaultIncomes.forEachIndexed { index, (name, icon, color) ->
                    queries.insertCategory(
                        name = name,
                        type = "INCOME",
                        icon_key = icon,
                        color_token = color,
                        is_default = 1L,
                        sort_order = index.toLong(),
                        created_at = nowMillis,
                        parent_id = null,
                    )
                }
            }
        }
    }
}
