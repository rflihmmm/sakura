package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TransactionRepositoryTest {
    private fun createEnv(): Triple<SakuraDatabase, PocketRepository, TransactionRepository> {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_765_700_000_000L)
        val pocketRepo = PocketRepository(db, nowProvider = { 1_765_700_001_000L })
        val txRepo = TransactionRepository(
            database = db,
            onPocketsMutated = pocketRepo::reload,
            nowProvider = { 1_765_700_002_000L },
        )
        return Triple(db, pocketRepo, txRepo)
    }

    @Test
    fun recordsExpenseAllowingNegativeBalanceAndIncome() {
        val (db, pocketRepo, txRepo) = createEnv()
        val pocket = pocketRepo.pockets.value.first { it.name == "Monthly Pocket" }
        val expenseCat = db.sakuraDatabaseQueries.selectActiveCategoriesByType("EXPENSE").executeAsList().first()
        val incomeCat = db.sakuraDatabaseQueries.selectActiveCategoriesByType("INCOME").executeAsList().first()

        val dec14 = SakuraDateTime.localDateToEpochMillis(SimpleDate(2026, 12, 14), 10, 30)
        val expRes = txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 50_000L,
            pocketId = pocket.id,
            categoryId = expenseCat.id,
            occurredAt = dec14,
            note = "Coffee",
        )
        assertIs<TransactionMutationResult.Success>(expRes)
        assertEquals(-50_000L, pocketRepo.pockets.value.first { it.id == pocket.id }.balance)

        val incRes = txRepo.recordTransaction(
            type = TransactionType.INCOME,
            amount = 200_000L,
            pocketId = pocket.id,
            categoryId = incomeCat.id,
            occurredAt = dec14 + 3_600_000L,
            note = "Bonus",
        )
        assertIs<TransactionMutationResult.Success>(incRes)
        assertEquals(150_000L, pocketRepo.pockets.value.first { it.id == pocket.id }.balance)

        val decTxs = txRepo.transactionsForMonth(2026, 12)
        assertEquals(2, decTxs.size)
        assertEquals(0, txRepo.transactionsForMonth(2026, 11).size)
    }

    @Test
    fun updatesAndDeletesTransactionWithAtomicBalanceReversal() {
        val (db, pocketRepo, txRepo) = createEnv()
        val pockets = pocketRepo.pockets.value
        val p1 = pockets[0]
        val p2 = pockets[1]
        val expenseCat = db.sakuraDatabaseQueries.selectActiveCategoriesByType("EXPENSE").executeAsList().first()
        val incomeCat = db.sakuraDatabaseQueries.selectActiveCategoriesByType("INCOME").executeAsList().first()

        val dec15 = SakuraDateTime.localDateToEpochMillis(SimpleDate(2026, 12, 15), 12, 0)
        val created = txRepo.recordTransaction(
            type = TransactionType.EXPENSE,
            amount = 100_000L,
            pocketId = p1.id,
            categoryId = expenseCat.id,
            occurredAt = dec15,
            note = "Lunch",
        ) as TransactionMutationResult.Success
        assertEquals(-100_000L, pocketRepo.pockets.value.first { it.id == p1.id }.balance)

        // Update: move to pocket 2 and switch to INCOME 250_000
        val updated = txRepo.updateTransaction(
            id = created.transactionId,
            type = TransactionType.INCOME,
            amount = 250_000L,
            pocketId = p2.id,
            categoryId = incomeCat.id,
            occurredAt = dec15,
            note = "Refund",
        )
        assertIs<TransactionMutationResult.Success>(updated)
        assertEquals(0L, pocketRepo.pockets.value.first { it.id == p1.id }.balance)
        assertEquals(250_000L, pocketRepo.pockets.value.first { it.id == p2.id }.balance)

        // Delete -> reverses p2 balance back to 0
        val deleted = txRepo.deleteTransaction(created.transactionId)
        assertIs<TransactionMutationResult.Success>(deleted)
        assertEquals(0L, pocketRepo.pockets.value.first { it.id == p2.id }.balance)
        assertEquals(0, txRepo.transactionsForMonth(2026, 12).size)
    }

    @Test
    fun computesCalendarMonthsAndLeapYearsCorrectly() {
        val dec2026 = SimpleYearMonth(2026, 12)
        assertEquals(SimpleYearMonth(2027, 1), dec2026.plusMonths(1))
        assertEquals(SimpleYearMonth(2026, 11), dec2026.plusMonths(-1))
        assertEquals(1, dec2026.monthsUntil(SimpleYearMonth(2027, 1)))
        assertEquals(29, daysInMonth(2024, 2))
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(31, daysInMonth(2026, 12))
    }
}
