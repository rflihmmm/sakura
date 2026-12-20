package id.rflihmmm.sakura.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.data.BackupRepository
import id.rflihmmm.sakura.data.NumberFormatStyle
import id.rflihmmm.sakura.data.PreferencesRepository
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SakuraDatabaseTest {
    private fun createInMemoryDatabase(): SakuraDatabase {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_765_700_000_000L)
        return db
    }

    @Test
    fun seedsDefaultPocketsCategoriesAndPreferences() {
        val db = createInMemoryDatabase()
        val queries = db.sakuraDatabaseQueries

        val pockets = queries.selectActivePockets().executeAsList()
        assertEquals(3, pockets.size)
        assertEquals("Monthly Pocket", pockets.first().name)

        val expenses = queries.selectParentCategoriesByType("EXPENSE").executeAsList()
        assertEquals(5, expenses.size)

        val foodCategory = expenses.first { it.name == "Food & Coffee" }
        val foodSubs = queries.selectSubCategories(foodCategory.id).executeAsList()
        assertEquals(3, foodSubs.size)

        val incomes = queries.selectParentCategoriesByType("INCOME").executeAsList()
        assertEquals(3, incomes.size)

        assertEquals("pink", queries.selectPreference(PreferenceKeys.THEME_COLOR).executeAsOneOrNull())
        assertEquals("IDR", queries.selectPreference(PreferenceKeys.CURRENCY_CODE).executeAsOneOrNull())
        assertEquals("en", queries.selectPreference(PreferenceKeys.LANGUAGE).executeAsOneOrNull())
        assertEquals("false", queries.selectPreference(PreferenceKeys.REMINDER_ENABLED).executeAsOneOrNull())
        assertEquals(AppLanguage.ID, AppLanguage.fromCode("id"))
        assertEquals(AppLanguage.ID, AppLanguage.fromCode("in"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))

        queries.upsertPreference(
            pref_key = PreferenceKeys.THEME_COLOR,
            pref_value = "violet",
            updated_at = 1_765_700_001_000L,
        )
        assertEquals("violet", queries.selectPreference(PreferenceKeys.THEME_COLOR).executeAsOneOrNull())
    }

    @Test
    fun persistsHideHomeBalancePreference() {
        val db = createInMemoryDatabase()
        val repo = id.rflihmmm.sakura.data.PreferencesRepository(db, nowProvider = { 1_765_700_000_000L })

        assertEquals(false, repo.state.value.hideHomeBalance)
        repo.setHideHomeBalance(true)
        assertEquals(true, repo.state.value.hideHomeBalance)

        val reloaded = id.rflihmmm.sakura.data.PreferencesRepository(db)
        assertEquals(true, reloaded.state.value.hideHomeBalance)
    }

    @Test
    fun recordsIncomeAndExpenseAndUpdatesPocketBalance() {
        val db = createInMemoryDatabase()
        val queries = db.sakuraDatabaseQueries
        val pocketId = queries.selectActivePockets().executeAsList().first().id
        val incomeCatId = queries.selectActiveCategoriesByType("INCOME").executeAsList().first().id
        val expenseCatId = queries.selectActiveCategoriesByType("EXPENSE").executeAsList().first().id
        val now = 1_765_700_000_000L

        db.transaction {
            queries.insertTransaction(
                type = "INCOME",
                amount = 1_000_000L,
                pocket_id = pocketId,
                to_pocket_id = null,
                category_id = incomeCatId,
                occurred_at = now,
                note = "Monthly salary",
                created_at = now,
                updated_at = now,
            )
            queries.updatePocketBalance(1_000_000L, now, pocketId)

            queries.insertTransaction(
                type = "EXPENSE",
                amount = 85_000L,
                pocket_id = pocketId,
                to_pocket_id = null,
                category_id = expenseCatId,
                occurred_at = now + 1000L,
                note = "Team lunch",
                created_at = now + 1000L,
                updated_at = now + 1000L,
            )
            queries.updatePocketBalance(-85_000L, now + 1000L, pocketId)
        }

        val updatedPocket = queries.selectPocketById(pocketId).executeAsOne()
        assertEquals(915_000L, updatedPocket.balance)
        assertEquals(2, queries.selectRecentTransactions(10L).executeAsList().size)
    }

    @Test
    fun rollsUpSubCategoryExpensesIntoParentCategory() {
        val db = createInMemoryDatabase()
        val queries = db.sakuraDatabaseQueries
        val pocketId = queries.selectActivePockets().executeAsList().first().id
        val foodParent = queries.selectParentCategoriesByType("EXPENSE").executeAsList().first { it.name == "Food & Coffee" }
        val coffeeSub = queries.selectSubCategories(foodParent.id).executeAsList().first { it.name == "Coffee & Snacks" }
        val now = 1_765_700_000_000L

        db.transaction {
            queries.insertTransaction(
                type = "EXPENSE",
                amount = 38_000L,
                pocket_id = pocketId,
                to_pocket_id = null,
                category_id = coffeeSub.id,
                occurred_at = now,
                note = "Iced latte",
                created_at = now,
                updated_at = now,
            )
            queries.insertTransaction(
                type = "EXPENSE",
                amount = 50_000L,
                pocket_id = pocketId,
                to_pocket_id = null,
                category_id = foodParent.id,
                occurred_at = now + 100L,
                note = "Lunch",
                created_at = now + 100L,
                updated_at = now + 100L,
            )
        }

        val summary = queries.sumExpenseByCategoryInRange(now - 1000L, now + 1000L).executeAsList()
        val foodTotal = summary.first { it.category_id == foodParent.id }.total_spent
        assertEquals(88_000L, foodTotal.toLong())
    }

    @Test
    fun preferencesRepositoryPersistsAllSettingsAcrossReload() {
        val db = createInMemoryDatabase()
        val repo = PreferencesRepository(db, nowProvider = { 1_765_700_005_000L })
        assertNull(repo.state.value.darkModeOverride)

        repo.setUserName("Sakura User")
        repo.setThemeColor(SakuraThemeColor.VIOLET)
        repo.setDarkMode(true)
        repo.setLanguage(AppLanguage.ID)
        repo.setCurrency(SakuraCurrency.USD)
        repo.setReminderEnabled(false)
        repo.setReminderTime("08:00")

        val reloaded = PreferencesRepository(db).state.value
        assertEquals("Sakura User", reloaded.userName)
        assertEquals(SakuraThemeColor.VIOLET, reloaded.themeColor)
        assertEquals(true, reloaded.darkModeOverride)
        assertEquals(AppLanguage.ID, reloaded.language)
        assertEquals(SakuraCurrency.USD, reloaded.currency)
        assertEquals(false, reloaded.reminderEnabled)
        assertEquals("08:00", reloaded.reminderTime)
    }

    @Test
    fun backupRepositoryRoundTripsAllTablesAndRejectsInvalidJson() {
        val sourceDb = createInMemoryDatabase()
        val now = 1_765_700_010_000L
        val sourceQueries = sourceDb.sakuraDatabaseQueries

        sourceQueries.insertPocket(
            name = "Backup Pocket",
            description = "Savings",
            balance = 250_000L,
            target_amount = 1_000_000L,
            color_token = "primary",
            icon_key = "savings",
            is_primary = 1L,
            sort_order = 0L,
            created_at = now,
            updated_at = now,
            wallet_type = "BANK",
            currency_code = "IDR",
        )
        val pocketId = sourceQueries.lastInsertPocketId().executeAsOne()

        sourceQueries.insertCategory(
            name = "Snacks",
            type = "EXPENSE",
            icon_key = "coffee",
            color_token = "primary",
            is_default = 0L,
            sort_order = 1L,
            created_at = now,
            parent_id = null,
        )
        val categoryId = sourceQueries.lastInsertPocketId().executeAsOne()

        sourceQueries.insertTransaction(
            type = "EXPENSE",
            amount = 35_000L,
            pocket_id = pocketId,
            to_pocket_id = null,
            category_id = categoryId,
            occurred_at = now,
            note = "Matcha \"latte\"",
            created_at = now,
            updated_at = now,
        )
        sourceQueries.insertBudgetOrIgnore(
            category_id = categoryId,
            month_key = "2026-12",
            limit_amount = 300_000L,
            alert_threshold_pct = 85L,
            created_at = now,
            updated_at = now,
        )
        PreferencesRepository(sourceDb, nowProvider = { now }).setUserName("Restored User")

        val sourceBackup = BackupRepository(sourceDb)
        val json = sourceBackup.exportToJson(now).getOrThrow()

        val targetDb = createInMemoryDatabase()
        val targetBackup = BackupRepository(targetDb)
        val parsed = targetBackup.parseAndValidate(json).getOrThrow()
        assertEquals(sourceQueries.selectAllPockets().executeAsList().size, parsed.pockets.size)
        assertEquals(sourceQueries.selectAllTransactionsForBackup().executeAsList().size, parsed.transactions.size)

        targetBackup.restoreSnapshot(parsed).getOrThrow()
        val targetQueries = targetDb.sakuraDatabaseQueries
        assertEquals("Restored User", PreferencesRepository(targetDb).state.value.userName)
        assertEquals(1, targetQueries.selectAllTransactionsForBackup().executeAsList().size)
        assertEquals("Matcha \"latte\"", targetQueries.selectAllTransactionsForBackup().executeAsList().first().note)
        assertEquals(1, targetQueries.selectAllBudgetsForBackup().executeAsList().size)

        assertTrue(targetBackup.parseAndValidate("{\"schemaVersion\":999}").isFailure)
        assertTrue(targetBackup.parseAndValidate("not-json").isFailure)
    }

    @Test
    fun seedPreferencesIfAbsentMarksFreshInstallIncomplete() {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)

        SakuraDatabaseFactory.seedPreferencesIfAbsent(db, nowMillis = 1_765_700_000_000L)

        val prefs = PreferencesRepository(db).state.value
        assertFalse(prefs.setupCompleted)
        assertEquals(0L, db.sakuraDatabaseQueries.countPockets().executeAsOne())
        assertEquals(0L, db.sakuraDatabaseQueries.countCategories().executeAsOne())
    }

    @Test
    fun completeSetupSeedsIndonesianCategoriesAndSinglePrimaryPocket() {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedPreferencesIfAbsent(db, nowMillis = 1_765_700_000_000L)

        SakuraDatabaseFactory.completeSetup(
            database = db,
            userName = "Budi",
            themeColor = SakuraThemeColor.GREEN,
            darkModeOverride = true,
            language = AppLanguage.ID,
            currency = SakuraCurrency.IDR,
            numberFormat = NumberFormatStyle.INDONESIA,
            primaryPocketName = "Saku Bulanan",
            initialBalance = 4_250_000L,
            nowMillis = 1_765_700_001_000L,
        )

        val prefs = PreferencesRepository(db).state.value
        assertTrue(prefs.setupCompleted)
        assertEquals("Budi", prefs.userName)
        assertEquals(SakuraThemeColor.GREEN, prefs.themeColor)
        assertEquals(true, prefs.darkModeOverride)
        assertEquals(AppLanguage.ID, prefs.language)
        assertEquals(SakuraCurrency.IDR, prefs.currency)
        assertEquals(NumberFormatStyle.INDONESIA, prefs.numberFormat)

        val queries = db.sakuraDatabaseQueries
        val pockets = queries.selectActivePockets().executeAsList()
        assertEquals(1, pockets.size)
        assertEquals("Saku Bulanan", pockets.first().name)
        assertEquals(4_250_000L, pockets.first().balance)
        assertEquals(1L, pockets.first().is_primary)

        val expenses = queries.selectParentCategoriesByType("EXPENSE").executeAsList()
        assertEquals(5, expenses.size)
        assertTrue(expenses.any { it.name == "Kebutuhan Pokok" })
        val makan = expenses.first { it.name == "Makan & Kopi" }
        assertEquals(3, queries.selectSubCategories(makan.id).executeAsList().size)

        val incomes = queries.selectParentCategoriesByType("INCOME").executeAsList()
        assertEquals(3, incomes.size)
        assertTrue(incomes.any { it.name == "Gaji" })
    }

    @Test
    fun completeSetupSeedsEnglishCategoriesAndSinglePrimaryPocket() {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedPreferencesIfAbsent(db, nowMillis = 1_765_700_000_000L)

        SakuraDatabaseFactory.completeSetup(
            database = db,
            userName = "Alex",
            themeColor = SakuraThemeColor.BLUE,
            darkModeOverride = false,
            language = AppLanguage.EN,
            currency = SakuraCurrency.USD,
            numberFormat = NumberFormatStyle.US,
            primaryPocketName = "Main Wallet",
            initialBalance = 1500L,
            nowMillis = 1_765_700_001_000L,
        )

        val queries = db.sakuraDatabaseQueries
        val pockets = queries.selectActivePockets().executeAsList()
        assertEquals(1, pockets.size)
        assertEquals("Main Wallet", pockets.first().name)
        assertEquals(1500L, pockets.first().balance)

        val expenses = queries.selectParentCategoriesByType("EXPENSE").executeAsList()
        assertTrue(expenses.any { it.name == "Food & Coffee" })
        val incomes = queries.selectParentCategoriesByType("INCOME").executeAsList()
        assertTrue(incomes.any { it.name == "Salary" })
    }
}
