package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TransactionLabelSuggestionTest {

    private fun createInMemoryDb(): SakuraDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_700_000_000_000L)
        return db
    }

    @Test
    fun suggestLabelHistory_deduplicatesByLabelKeepingNewestAndFiltersByType() {
        val db = createInMemoryDb()
        val pocketRepo = PocketRepository(db, nowProvider = { 1_700_000_000_000L })
        val categoryRepo = CategoryRepository(db, nowProvider = { 1_700_000_000_000L })
        val txRepo = TransactionRepository(db, nowProvider = { 1_700_000_000_000L })

        val pocketId = pocketRepo.pockets.value.first().id
        val expenseCatId = categoryRepo.categories.value.first { it.type == CategoryType.EXPENSE }.id
        val incomeCatId = categoryRepo.categories.value.first { it.type == CategoryType.INCOME }.id

        // Older "Kopi Komar" (11.000) and newer "kopi komar" (13.000)
        txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 11_000L,
            pocketId = pocketId,
            categoryId = expenseCatId,
            occurredAt = 1_700_000_100_000L,
            note = "Kopi Komar",
        )
        txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 13_000L,
            pocketId = pocketId,
            categoryId = expenseCatId,
            occurredAt = 1_700_000_200_000L,
            note = "kopi komar",
        )
        txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 16_000L,
            pocketId = pocketId,
            categoryId = expenseCatId,
            occurredAt = 1_700_000_150_000L,
            note = "Kopi Moka",
        )
        // Income with "Kopi" should not appear in EXPENSE suggestions
        txRepo.recordTransaction(
            type = TransactionType.INCOME,
            amount = 50_000L,
            pocketId = pocketId,
            categoryId = incomeCatId,
            occurredAt = 1_700_000_300_000L,
            note = "Jual Kopi",
        )

        val suggestions = txRepo.suggestLabelHistory(TransactionType.EXPENSE, "Kopi")
        assertEquals(2, suggestions.size)
        // Most recent first: "kopi komar" (13.000) then "Kopi Moka" (16.000)
        assertEquals("kopi komar", suggestions[0].note)
        assertEquals(13_000L, suggestions[0].amount)
        assertEquals("Kopi Moka", suggestions[1].note)
        assertEquals(16_000L, suggestions[1].amount)

        // Blank query and TRANSFER return empty
        assertTrue(txRepo.suggestLabelHistory(TransactionType.EXPENSE, "   ").isEmpty())
        assertTrue(txRepo.suggestLabelHistory(TransactionType.TRANSFER, "Kopi").isEmpty())
    }
}
