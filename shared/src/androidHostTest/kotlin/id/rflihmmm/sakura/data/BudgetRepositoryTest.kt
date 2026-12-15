package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.SakuraDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BudgetRepositoryTest {

    private fun createInMemoryDatabase(): SakuraDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        SakuraDatabase.Schema.create(driver)
        return SakuraDatabase(driver)
    }

    private fun insertParentCategory(db: SakuraDatabase, name: String): Long {
        val queries = db.sakuraDatabaseQueries
        queries.insertCategory(
            name = name,
            type = "EXPENSE",
            icon_key = "shopping_bag",
            color_token = "primary",
            is_default = 0L,
            sort_order = 1L,
            parent_id = null,
            created_at = 1_000L,
        )
        return queries.lastInsertCategoryId().executeAsOne()
    }

    @Test
    fun upsertsUpdatesDeletesAndCopiesBudgetsAcrossMonths() {
        val db = createInMemoryDatabase()
        val repo = BudgetRepository(db) { 2_000L }
        val foodId = insertParentCategory(db, "Makan & Kopi")
        val transportId = insertParentCategory(db, "Transportasi")

        val nov = SimpleYearMonth(2026, 11)
        val dec = SimpleYearMonth(2026, 12)

        assertEquals(BudgetMutationResult.Success, repo.upsertBudget(foodId, nov, 1_000_000L, 85))
        assertEquals(BudgetMutationResult.Success, repo.upsertBudget(transportId, nov, 600_000L, 80))

        // Update existing food budget
        assertEquals(BudgetMutationResult.Success, repo.upsertBudget(foodId, nov, 1_200_000L, 90))
        val novBudgets = repo.budgetsForMonth(nov)
        assertEquals(2, novBudgets.size)
        assertEquals(1_200_000L, novBudgets.first { it.categoryId == foodId }.limitAmount)
        assertEquals(90, novBudgets.first { it.categoryId == foodId }.alertThresholdPct)

        // Latest prior month before Dec is Nov
        assertEquals(nov, repo.latestBudgetMonthBefore(dec))

        // Copy Nov -> Dec
        val copied = repo.copyBudgetsFromMonth(nov, dec)
        assertEquals(2, copied)
        assertEquals(2, repo.budgetsForMonth(dec).size)

        // Delete one budget from Dec
        assertEquals(BudgetMutationResult.Success, repo.deleteBudget(transportId, dec))
        assertEquals(1, repo.budgetsForMonth(dec).size)
    }

    @Test
    fun rollsUpSubCategoriesAndComputesStatusZones() {
        val foodParent = CategoryItem(1L, "Makan & Kopi", CategoryType.EXPENSE, "coffee", CategoryColorToken.PRIMARY, true, false, 1L, null, 0L)
        val coffeeSub = CategoryItem(2L, "Kopi", CategoryType.EXPENSE, "coffee", CategoryColorToken.PRIMARY, true, false, 2L, 1L, 0L)
        val transport = CategoryItem(3L, "Transportasi", CategoryType.EXPENSE, "commute", CategoryColorToken.SECONDARY, true, false, 3L, null, 0L)
        val bills = CategoryItem(4L, "Tagihan", CategoryType.EXPENSE, "receipt", CategoryColorToken.ERROR, true, false, 4L, null, 0L)

        val entries = listOf(
            BudgetEntry(1L, foodParent.id, "2026-12", 1_000_000L, 85, foodParent.name, foodParent.iconKey, foodParent.colorToken),
            BudgetEntry(2L, transport.id, "2026-12", 600_000L, 85, transport.name, transport.iconKey, transport.colorToken),
            BudgetEntry(3L, bills.id, "2026-12", 500_000L, 85, bills.name, bills.iconKey, bills.colorToken),
        )

        fun tx(id: Long, amount: Long, catId: Long, type: TransactionType = TransactionType.EXPENSE, walletType: PocketWalletType = PocketWalletType.BANK, code: String? = null) =
            TransactionItem(id, type, amount, 1L, null, catId, 1_000L, "", null, null, CategoryColorToken.PRIMARY, "Main", null, code, walletType, 0L, 0L)

        val txs = listOf(
            tx(1L, 420_000L, coffeeSub.id), // rolls up to foodParent
            tx(2L, 500_000L, foodParent.id), // direct on parent -> total 920k = 92% (WARNING)
            tx(3L, 360_000L, transport.id), // 60% (SAFE)
            tx(4L, 550_000L, bills.id), // 110% (OVER_BUDGET)
            tx(5L, 999L, bills.id, walletType = PocketWalletType.VALAS, code = "USD"), // ignored in primary budget
        )

        val summary = BudgetAggregator.summarizeMonth(
            yearMonth = SimpleYearMonth(2026, 12),
            budgets = entries,
            monthTransactions = txs,
            categories = listOf(foodParent, coffeeSub, transport, bills),
            primaryCurrency = SakuraCurrency.IDR,
            today = SimpleDate(2026, 12, 14),
        )

        assertEquals(1_830_000L, summary.totalSpent)
        assertEquals(2_100_000L, summary.totalLimit)
        assertEquals(270_000L, summary.remainingAmount)
        assertEquals(17, summary.remainingDaysInMonth)

        val foodItem = summary.items[0]
        assertEquals(920_000L, foodItem.spentAmount)
        assertEquals(92, foodItem.percentage)
        assertEquals(BudgetHealthStatus.WARNING, foodItem.status)
        assertEquals(1, foodItem.subCategories.size)
        assertEquals("Kopi", foodItem.subCategories[0].name)

        assertEquals(BudgetHealthStatus.SAFE, summary.items[1].status)
        assertEquals(BudgetHealthStatus.OVER_BUDGET, summary.items[2].status)
        assertTrue(summary.items[2].remainingAmount < 0L)
    }
}
