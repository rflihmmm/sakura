package id.rflihmmm.sakura.data

import kotlin.test.Test
import kotlin.test.assertEquals

class CycleDateRangeTest {
    private fun makeTx(
        id: Long,
        type: TransactionType,
        amount: Long,
        occurredAt: Long,
    ) = TransactionItem(
        id = id,
        type = type,
        amount = amount,
        pocketId = 1L,
        toPocketId = null,
        categoryId = null,
        occurredAt = occurredAt,
        note = "",
        categoryName = null,
        categoryIcon = null,
        categoryColorToken = CategoryColorToken.PRIMARY,
        pocketName = "Main",
        toPocketName = null,
        pocketCurrencyCode = null,
        pocketWalletType = PocketWalletType.BANK,
        createdAt = 0L,
        updatedAt = 0L,
    )

    @Test
    fun activeCycleMonth_resolvesPaydayCycleBeforeAndAfterStartDay() {
        assertEquals(
            SimpleYearMonth(2026, 12),
            activeCycleMonth(SimpleDate(2026, 12, 20), cycleStartDay = 25),
        )
        assertEquals(
            SimpleYearMonth(2027, 1),
            activeCycleMonth(SimpleDate(2026, 12, 25), cycleStartDay = 25),
        )
        assertEquals(
            SimpleYearMonth(2027, 1),
            activeCycleMonth(SimpleDate(2026, 12, 31), cycleStartDay = 25),
        )
        assertEquals(
            SimpleYearMonth(2026, 12),
            activeCycleMonth(SimpleDate(2026, 12, 25), cycleStartDay = 1),
        )
    }

    @Test
    fun cycleDateRange_computesCrossMonthAndClampsShortFebruary() {
        val decPayday = cycleDateRange(SimpleYearMonth(2026, 12), cycleStartDay = 25)
        assertEquals(SimpleDate(2026, 11, 25), decPayday.startDate)
        assertEquals(SimpleDate(2026, 12, 24), decPayday.endDate)

        // Day 31 clamped to Feb 28 (non-leap year 2026) -> Mar cycle starts Feb 28 and ends Mar 30.
        val marClamped = cycleDateRange(SimpleYearMonth(2026, 3), cycleStartDay = 31)
        assertEquals(SimpleDate(2026, 2, 28), marClamped.startDate)
        assertEquals(SimpleDate(2026, 3, 30), marClamped.endDate)
    }

    @Test
    fun summarizeMonth_withCustomCycleStartDayComputesMtdDeltaAcrossMonths() {
        val currentTx = listOf(
            makeTx(id = 1L, type = TransactionType.INCOME, amount = 10_000_000L, occurredAt = 1L),
            makeTx(id = 2L, type = TransactionType.EXPENSE, amount = 2_000_000L, occurredAt = 2L),
        )
        val prevTx = listOf(
            makeTx(id = 3L, type = TransactionType.INCOME, amount = 8_000_000L, occurredAt = 3L),
            makeTx(id = 4L, type = TransactionType.EXPENSE, amount = 1_000_000L, occurredAt = 4L),
            makeTx(id = 5L, type = TransactionType.EXPENSE, amount = 5_000_000L, occurredAt = 5L),
        )

        val dateMap = mapOf(
            1L to SimpleDate(2026, 11, 25),
            2L to SimpleDate(2026, 12, 10),
            3L to SimpleDate(2026, 10, 25),
            4L to SimpleDate(2026, 11, 10),
            5L to SimpleDate(2026, 11, 23),
        )

        val summary = AnalyticsAggregator.summarizeMonth(
            yearMonth = SimpleYearMonth(2026, 12),
            currentMonthTransactions = currentTx,
            previousMonthTransactions = prevTx,
            categories = emptyList(),
            primaryCurrency = SakuraCurrency.IDR,
            uncategorizedLabel = "Uncategorized",
            othersLabel = "Others",
            today = SimpleDate(2026, 12, 15),
            cycleStartDay = 25,
            dateProvider = { id -> dateMap.getValue(id) },
        )

        assertEquals(10_000_000L, summary.primaryIncome)
        assertEquals(2_000_000L, summary.primaryExpense)
        assertEquals(25, summary.incomeDeltaPct)
        assertEquals(100, summary.expenseDeltaPct)
    }
}
