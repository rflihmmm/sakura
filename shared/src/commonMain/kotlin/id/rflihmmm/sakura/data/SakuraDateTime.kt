package id.rflihmmm.sakura.data

data class SimpleDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
) : Comparable<SimpleDate> {
    override fun compareTo(other: SimpleDate): Int {
        return compareValuesBy(this, other, SimpleDate::year, SimpleDate::month, SimpleDate::day)
    }
}

data class SimpleYearMonth(
    val year: Int,
    val month: Int, // 1..12
) : Comparable<SimpleYearMonth> {
    override fun compareTo(other: SimpleYearMonth): Int {
        return compareValuesBy(this, other, SimpleYearMonth::year, SimpleYearMonth::month)
    }

    fun plusMonths(delta: Int): SimpleYearMonth {
        val totalMonths = year * 12 + (month - 1) + delta
        val newYear = totalMonths.floorDiv(12)
        val newMonth = (totalMonths % 12 + 12) % 12 + 1
        return SimpleYearMonth(newYear, newMonth)
    }

    fun monthsUntil(other: SimpleYearMonth): Int {
        return (other.year - year) * 12 + (other.month - month)
    }
}

expect object SakuraDateTime {
    fun currentTimeMillis(): Long
    fun today(): SimpleDate
    fun epochMillisToLocalDate(epochMillis: Long): SimpleDate
    fun epochMillisToHourMinute(epochMillis: Long): Pair<Int, Int>
    fun localDateToEpochMillis(date: SimpleDate, hour: Int = 12, minute: Int = 0): Long
    fun dayOfWeekMondayBased(date: SimpleDate): Int // 1 = Monday .. 7 = Sunday
}

fun daysInMonth(year: Int, month: Int): Int {
    return when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }
}

private fun isLeapYear(year: Int): Boolean {
    return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}

data class CycleDateRange(
    val cycleMonth: SimpleYearMonth,
    val startDate: SimpleDate,
    val endDate: SimpleDate,
)

fun normalizeCycleStartDay(day: Int): Int = day.coerceIn(1, 31)

/**
 * Resolves which cycle month [today] belongs to for a given [cycleStartDay] (1..31).
 * For example, when [cycleStartDay] is 25 and [today] is Dec 20, the active cycle is Dec (Nov 25 - Dec 24);
 * when [today] is Dec 26, the active cycle rolls over to Jan (Dec 25 - Jan 24).
 */
fun activeCycleMonth(today: SimpleDate, cycleStartDay: Int): SimpleYearMonth {
    val startDay = normalizeCycleStartDay(cycleStartDay)
    val currentMonth = SimpleYearMonth(today.year, today.month)
    if (startDay == 1) return currentMonth
    val effectiveStartInCurrent = minOf(startDay, daysInMonth(today.year, today.month))
    return if (today.day >= effectiveStartInCurrent) {
        currentMonth.plusMonths(1)
    } else {
        currentMonth
    }
}

/**
 * Computes the inclusive [startDate, endDate] range for [cycleMonth] given [cycleStartDay] (1..31).
 */
fun cycleDateRange(cycleMonth: SimpleYearMonth, cycleStartDay: Int): CycleDateRange {
    val startDay = normalizeCycleStartDay(cycleStartDay)
    if (startDay == 1) {
        val lastDay = daysInMonth(cycleMonth.year, cycleMonth.month)
        return CycleDateRange(
            cycleMonth = cycleMonth,
            startDate = SimpleDate(cycleMonth.year, cycleMonth.month, 1),
            endDate = SimpleDate(cycleMonth.year, cycleMonth.month, lastDay),
        )
    }
    val prevMonth = cycleMonth.plusMonths(-1)
    val effectiveStartDay = minOf(startDay, daysInMonth(prevMonth.year, prevMonth.month))
    val startDate = SimpleDate(prevMonth.year, prevMonth.month, effectiveStartDay)

    val effectiveNextStartDay = minOf(startDay, daysInMonth(cycleMonth.year, cycleMonth.month))
    val endDate = addDaysToSimpleDate(
        SimpleDate(cycleMonth.year, cycleMonth.month, effectiveNextStartDay),
        -1,
    )
    return CycleDateRange(
        cycleMonth = cycleMonth,
        startDate = startDate,
        endDate = endDate,
    )
}

fun addDaysToSimpleDate(date: SimpleDate, deltaDays: Int): SimpleDate {
    var year = date.year
    var month = date.month
    var day = date.day + deltaDays
    while (day > daysInMonth(year, month)) {
        day -= daysInMonth(year, month)
        val next = SimpleYearMonth(year, month).plusMonths(1)
        year = next.year
        month = next.month
    }
    while (day < 1) {
        val prev = SimpleYearMonth(year, month).plusMonths(-1)
        year = prev.year
        month = prev.month
        day += daysInMonth(year, month)
    }
    return SimpleDate(year, month, day)
}

fun daysBetweenSimpleDates(from: SimpleDate, to: SimpleDate): Int {
    return toEpochDays(to) - toEpochDays(from)
}

private fun toEpochDays(date: SimpleDate): Int {
    var y = date.year
    val m = date.month
    if (m <= 2) y -= 1
    val era = if (y >= 0) y / 400 else (y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + date.day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}
