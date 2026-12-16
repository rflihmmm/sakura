package id.rflihmmm.sakura.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.data.PreferencesRepository
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.platform.AppIconVariant
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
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
        assertEquals("Daily Pocket", pockets.first().name)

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
        repo.setAppIconVariant(AppIconVariant.BLUE)
        repo.setLanguage(AppLanguage.ID)
        repo.setCurrency(SakuraCurrency.USD)
        repo.setReminderEnabled(false)
        repo.setReminderTime("08:00")

        val reloaded = PreferencesRepository(db).state.value
        assertEquals("Sakura User", reloaded.userName)
        assertEquals(SakuraThemeColor.VIOLET, reloaded.themeColor)
        assertEquals(true, reloaded.darkModeOverride)
        assertEquals(AppIconVariant.BLUE, reloaded.appIconVariant)
        assertEquals(AppLanguage.ID, reloaded.language)
        assertEquals(SakuraCurrency.USD, reloaded.currency)
        assertEquals(false, reloaded.reminderEnabled)
        assertEquals("08:00", reloaded.reminderTime)
    }
}
