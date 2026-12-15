package id.rflihmmm.sakura.data

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

actual object SakuraDateTime {
    actual fun currentTimeMillis(): Long {
        return (NSDate().timeIntervalSince1970 * 1000.0).toLong()
    }

    actual fun today(): SimpleDate {
        return dateToSimpleDate(NSDate())
    }

    actual fun epochMillisToLocalDate(epochMillis: Long): SimpleDate {
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis.toDouble() / 1000.0)
        return dateToSimpleDate(date)
    }

    actual fun epochMillisToHourMinute(epochMillis: Long): Pair<Int, Int> {
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis.toDouble() / 1000.0)
        val comps = NSCalendar.currentCalendar.components(
            NSCalendarUnitHour or NSCalendarUnitMinute,
            fromDate = date,
        )
        return comps.hour.toInt() to comps.minute.toInt()
    }

    actual fun localDateToEpochMillis(date: SimpleDate, hour: Int, minute: Int): Long {
        val comps = NSDateComponents().apply {
            year = date.year.toLong()
            month = date.month.toLong()
            day = date.day.toLong()
            this.hour = hour.toLong()
            this.minute = minute.toLong()
            second = 0L
        }
        val nsDate = NSCalendar.currentCalendar.dateFromComponents(comps) ?: NSDate()
        return (nsDate.timeIntervalSince1970 * 1000.0).toLong()
    }

    actual fun dayOfWeekMondayBased(date: SimpleDate): Int {
        val comps = NSDateComponents().apply {
            year = date.year.toLong()
            month = date.month.toLong()
            day = date.day.toLong()
        }
        val calendar = NSCalendar.currentCalendar
        val nsDate = calendar.dateFromComponents(comps) ?: NSDate()
        val weekday = calendar.component(NSCalendarUnitWeekday, fromDate = nsDate).toInt()
        // NSCalendar weekday: 1 = Sunday, 2 = Monday .. 7 = Saturday
        return if (weekday == 1) 7 else weekday - 1
    }

    private fun dateToSimpleDate(date: NSDate): SimpleDate {
        val comps = NSCalendar.currentCalendar.components(
            NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
            fromDate = date,
        )
        return SimpleDate(
            year = comps.year.toInt(),
            month = comps.month.toInt(),
            day = comps.day.toInt(),
        )
    }
}
