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
