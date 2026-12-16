package id.rflihmmm.sakura.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnalyticsAggregatorTest {

    private fun cat(
        id: Long,
        name: String,
        type: CategoryType = CategoryType.EXPENSE,
        parentId: Long? = null,
        color: CategoryColorToken = CategoryColorToken.PRIMARY,
    ) = CategoryItem(
        id = id,
        name = name,
        type = type,
        iconKey = "shopping_bag",
        colorToken = color,
        isDefault = true,
        isArchived = false,
        sortOrder = id,
        parentId = parentId,
        createdAt = 0L,
    )

    private fun tx(
        id: Long,
        type: TransactionType,
        amount: Long,
        categoryId: Long?,
        walletType: PocketWalletType = PocketWalletType.BANK,
        currencyCode: String? = null,
    ) = TransactionItem(
        id = id,
        type = type,
        amount = amount,
        pocketId = 1L,
        toPocketId = null,
        categoryId = categoryId,
        occurredAt = 1_000L,
        note = "",
        categoryName = null,
        categoryIcon = null,
        categoryColorToken = CategoryColorToken.PRIMARY,
        pocketName = "Main",
        toPocketName = null,
        pocketCurrencyCode = currencyCode,
        pocketWalletType = walletType,
        createdAt = 0L,
        updatedAt = 0L,
    )

    @Test
    fun aggregatesSubCategoriesIntoParentAndComputesDeltas() {
        val foodParent = cat(1L, "Makan & Kopi", color = CategoryColorToken.SECONDARY)
        val coffeeSub = cat(2L, "Kopi", parentId = 1L)
        val lunchSub = cat(3L, "Makan Siang", parentId = 1L)
        val bills = cat(4L, "Kebutuhan Pokok", color = CategoryColorToken.PRIMARY)
        val salary = cat(5L, "Gaji", type = CategoryType.INCOME, color = CategoryColorToken.TERTIARY)

        val current = listOf(
            tx(1L, TransactionType.EXPENSE, 200_000L, coffeeSub.id),
            tx(2L, TransactionType.EXPENSE, 600_000L, lunchSub.id),
            tx(3L, TransactionType.EXPENSE, 1_200_000L, bills.id),
            tx(4L, TransactionType.INCOME, 5_600_000L, salary.id),
            tx(5L, TransactionType.TRANSFER, 500_000L, null), // ignored
            tx(6L, TransactionType.EXPENSE, 50L, bills.id, PocketWalletType.VALAS, "USD"),
        )
        val previous = listOf(
            tx(7L, TransactionType.EXPENSE, 2_500_000L, bills.id),
            tx(8L, TransactionType.INCOME, 5_000_000L, salary.id),
        )

        val summary = AnalyticsAggregator.summarizeMonth(
            yearMonth = SimpleYearMonth(2026, 12),
            currentMonthTransactions = current,
            previousMonthTransactions = previous,
            categories = listOf(foodParent, coffeeSub, lunchSub, bills, salary),
            primaryCurrency = SakuraCurrency.IDR,
            uncategorizedLabel = "Uncategorized",
            othersLabel = "Others",
            today = SimpleDate(2026, 12, 15),
            dayOfMonthProvider = { 10 },
        )

        assertEquals(5_600_000L, summary.primaryIncome)
        assertEquals(2_000_000L, summary.primaryExpense)
        assertEquals(12, summary.incomeDeltaPct)
        assertEquals(-20, summary.expenseDeltaPct)

        assertEquals(2, summary.expenseBreakdown.size)
        assertEquals("Kebutuhan Pokok", summary.expenseBreakdown[0].name)
        assertEquals(60, summary.expenseBreakdown[0].percentage)
        assertTrue(summary.expenseBreakdown[0].subCategories.isEmpty())

        val foodBreakdown = summary.expenseBreakdown[1]
        assertEquals("Makan & Kopi", foodBreakdown.name)
        assertEquals(800_000L, foodBreakdown.amount)
        assertEquals(40, foodBreakdown.percentage)
        assertEquals(2, foodBreakdown.subCategories.size)
        assertEquals("Makan Siang", foodBreakdown.subCategories[0].name)
        assertEquals(75, foodBreakdown.subCategories[0].percentage)
        assertEquals("Kopi", foodBreakdown.subCategories[1].name)
        assertEquals(25, foodBreakdown.subCategories[1].percentage)

        assertEquals(1, summary.valasSummaries.size)
        assertEquals("USD", summary.valasSummaries[0].currencyCode)
        assertEquals(50L, summary.valasSummaries[0].expense)
    }

    @Test
    fun returnsZeroDeltaWhenPreviousMonthIsEmptyAndGroupsOthersSlice() {
        val cats = (1L..6L).map { id -> cat(id, "Cat $id") }
        val current = cats.mapIndexed { index, category ->
            tx(index.toLong() + 1L, TransactionType.EXPENSE, (6 - index) * 100_000L, category.id)
        }

        val summary = AnalyticsAggregator.summarizeMonth(
            yearMonth = SimpleYearMonth(2026, 12),
            currentMonthTransactions = current,
            previousMonthTransactions = emptyList(),
            categories = cats,
            primaryCurrency = SakuraCurrency.IDR,
            uncategorizedLabel = "Uncategorized",
            othersLabel = "Lainnya",
            today = SimpleDate(2026, 12, 15),
            dayOfMonthProvider = { 5 },
            maxDonutSlices = 4,
        )

        assertEquals(0, summary.incomeDeltaPct)
        assertEquals(0, summary.expenseDeltaPct)
        assertEquals(4, summary.expenseSlices.size)
        assertTrue(summary.expenseSlices.last().isOthers)
        assertEquals("Lainnya", summary.expenseSlices.last().label)
        assertEquals(600_000L, summary.expenseSlices.last().amount)
    }

    @Test
    fun comparesMonthToDateWithSameDayCutoffInPreviousMonth() {
        val bills = cat(1L, "Kebutuhan Pokok")
        val current = listOf(
            tx(1L, TransactionType.EXPENSE, 500_000L, bills.id).copy(occurredAt = 10L),
        )
        val previous = listOf(
            tx(2L, TransactionType.EXPENSE, 500_000L, bills.id).copy(occurredAt = 15L),
            tx(3L, TransactionType.EXPENSE, 2_000_000L, bills.id).copy(occurredAt = 25L),
        )

        val summary = AnalyticsAggregator.summarizeMonth(
            yearMonth = SimpleYearMonth(2026, 12),
            currentMonthTransactions = current,
            previousMonthTransactions = previous,
            categories = listOf(bills),
            primaryCurrency = SakuraCurrency.IDR,
            uncategorizedLabel = "Uncategorized",
            othersLabel = "Others",
            today = SimpleDate(2026, 12, 15),
            dayOfMonthProvider = { epoch -> epoch.toInt() },
        )

        // Day 1..15 in Dec (500rb) == Day 1..15 in Nov (500rb), ignoring Nov day 25 (2jt)
        assertEquals(0, summary.expenseDeltaPct)
    }

    @Test
    fun formatsCompactAmountsForSelectedSummaryFormat() {
        assertEquals("Rp 9,5jt", SakuraCurrencyFormatter.formatCompact(9_500_000L, "IDR", SummaryNumberFormat.RB_JT_M))
        assertEquals("-Rp 3,58jt", SakuraCurrencyFormatter.formatCompact(-3_580_000L, "IDR", SummaryNumberFormat.RB_JT_M))
        assertEquals("Rp 250rb", SakuraCurrencyFormatter.formatCompact(250_000L, "IDR", SummaryNumberFormat.RB_JT_M))
        assertEquals("Rp 1,2M", SakuraCurrencyFormatter.formatCompact(1_200_000_000L, "IDR", SummaryNumberFormat.RB_JT_M))

        assertEquals("$9.5M", SakuraCurrencyFormatter.formatCompact(950_000_000L, "USD", SummaryNumberFormat.K_M_B))
        assertEquals("-$250K", SakuraCurrencyFormatter.formatCompact(-25_000_000L, "USD", SummaryNumberFormat.K_M_B))
        assertEquals("$1.2B", SakuraCurrencyFormatter.formatCompact(120_000_000_000L, "USD", SummaryNumberFormat.K_M_B))
        assertEquals("Rp 500", SakuraCurrencyFormatter.formatCompact(500L, "IDR", SummaryNumberFormat.RB_JT_M))
    }
}
