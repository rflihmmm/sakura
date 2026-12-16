package id.rflihmmm.sakura.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.i18n.dailyReminderNotificationCopy

class ReminderTimeTest {
    @Test
    fun parsesValid24HourTime() {
        assertEquals(ReminderTime(8, 5), parseReminderTime("08:05"))
        assertEquals(ReminderTime(23, 59), parseReminderTime("23:59"))
    }

    @Test
    fun rejectsMalformedAndOutOfRangeTime() {
        listOf("8:05", "08:5", "24:00", "23:60", "12-00", "").forEach { value ->
            assertNull(parseReminderTime(value))
        }
    }

    @Test
    fun exposesValidityCheck() {
        assertEquals(true, isValidReminderTime("00:00"))
        assertEquals(false, isValidReminderTime("24:00"))
    }

    @Test
    fun returnsLocalizedNotificationCopy() {
        assertEquals("Daily Reminder", AppLanguage.EN.dailyReminderNotificationCopy().title)
        assertEquals("Pengingat Harian", AppLanguage.ID.dailyReminderNotificationCopy().title)
    }
}
