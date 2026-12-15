package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransactionFilterTest {
    private fun createEnv(): Triple<CategoryRepository, PocketRepository, TransactionRepository> {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_765_700_000_000L)
        val catRepo = CategoryRepository(db)
        val pocketRepo = PocketRepository(db)
        val txRepo = TransactionRepository(db, onPocketsMutated = pocketRepo::reload)
        return Triple(catRepo, pocketRepo, txRepo)
    }

    @Test
    fun timePresetAndManualEditsFollowCustomAndDefaultBoundsRules() {
        val empty = ActivityFilter()
        assertFalse(empty.isActive)
        assertNull(empty.type)

        val afternoon = empty.withTimePreset(TimeFilterPreset.AFTERNOON)
        assertEquals(TimeFilterPreset.AFTERNOON, afternoon.timePreset)
        assertEquals(11 * 60, afternoon.timeFromMinutes)
        assertEquals(15 * 60 + 59, afternoon.timeToMinutes)

        // Modifying timeFrom while AFTERNOON is active switches to CUSTOM
        val editedFrom = afternoon.withTimeFrom(12 * 60 + 30)
        assertEquals(TimeFilterPreset.CUSTOM, editedFrom.timePreset)
        assertEquals(12 * 60 + 30, editedFrom.timeFromMinutes)
        assertEquals(15 * 60 + 59, editedFrom.timeToMinutes)

        // Setting only timeFrom fills timeTo with 23:59
        val onlyFrom = empty.withTimeFrom(9 * 60)
        assertEquals(TimeFilterPreset.CUSTOM, onlyFrom.timePreset)
        assertEquals(9 * 60, onlyFrom.timeFromMinutes)
        assertEquals(23 * 60 + 59, onlyFrom.timeToMinutes)

        // Setting only timeTo fills timeFrom with 00:01
        val onlyTo = empty.withTimeTo(18 * 60)
        assertEquals(TimeFilterPreset.CUSTOM, onlyTo.timePreset)
        assertEquals(1, onlyTo.timeFromMinutes)
        assertEquals(18 * 60, onlyTo.timeToMinutes)
    }

    @Test
    fun filtersByParentCategoryRollUpDateRangeTimeAndPocket() {
        val (catRepo, pocketRepo, txRepo) = createEnv()
        val categories = catRepo.categories.value
        val foodParent = categories.first { it.name == "Food & Coffee" && it.parentId == null }
        val coffeeSub = categories.first { it.name == "Coffee & Snacks" && it.parentId == foodParent.id }
        val salaryIncome = categories.first { it.name == "Salary" }

        val pockets = pocketRepo.pockets.value
        val p1 = pockets[0]
        val p2 = pockets[1]

        // Nov 25, 08:30 (Morning) - Coffee sub-category on p1
        txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 35_000L,
            pocketId = p1.id,
            categoryId = coffeeSub.id,
            occurredAt = SakuraDateTime.localDateToEpochMillis(SimpleDate(2026, 11, 25), 8, 30),
            note = "Morning latte",
        )
        // Dec 10, 13:00 (Afternoon) - Food parent on p2
        txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 90_000L,
            pocketId = p2.id,
            categoryId = foodParent.id,
            occurredAt = SakuraDateTime.localDateToEpochMillis(SimpleDate(2026, 12, 10), 13, 0),
            note = "Lunch",
        )
        // Dec 12, 20:00 (Night) - Salary income on p1
        txRepo.recordTransaction(
            type = TransactionType.INCOME,
            amount = 5_000_000L,
            pocketId = p1.id,
            categoryId = salaryIncome.id,
            occurredAt = SakuraDateTime.localDateToEpochMillis(SimpleDate(2026, 12, 12), 20, 0),
            note = "Paycheck",
        )

        // Cross-month query
        val crossMonth = txRepo.transactionsInDateRange(
            dateFrom = SimpleDate(2026, 11, 20),
            dateTo = SimpleDate(2026, 12, 15),
        )
        assertEquals(3, crossMonth.size)

        // Parent category roll-up catches both Food parent and Coffee sub
        val foodOnly = applyActivityFilter(
            transactions = crossMonth,
            filter = ActivityFilter(categoryIds = setOf(foodParent.id)),
            categories = categories,
        )
        assertEquals(2, foodOnly.size)

        // Time preset MORNING + pocket p1 catches only Morning latte
        val morningP1 = applyActivityFilter(
            transactions = crossMonth,
            filter = ActivityFilter(pocketIds = setOf(p1.id)).withTimePreset(TimeFilterPreset.MORNING),
            categories = categories,
        )
        assertEquals(1, morningP1.size)
        assertEquals("Morning latte", morningP1.first().note)

        // Type INCOME + search query
        val incomeFiltered = applyActivityFilter(
            transactions = crossMonth,
            filter = ActivityFilter(type = TransactionType.INCOME),
            categories = categories,
            searchQuery = "pay",
        )
        assertEquals(1, incomeFiltered.size)
        assertTrue(incomeFiltered.first().type == TransactionType.INCOME)
    }
}
