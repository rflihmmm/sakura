package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.i18n.DailyReminderNotificationCopy
import id.rflihmmm.sakura.platform.DailyReminderCoordinator
import id.rflihmmm.sakura.platform.DailyReminderScheduler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyReminderCoordinatorTest {
    @Test
    fun enablingAfterPermissionGrantPersistsAndSchedules() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = true)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        coordinator.setEnabled(true)

        assertTrue(preferences.state.value.reminderEnabled)
        assertEquals("20:00", scheduler.scheduledTime)
    }

    @Test
    fun permissionDenialKeepsReminderDisabledAndCancels() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = false)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        coordinator.setEnabled(true)

        assertFalse(preferences.state.value.reminderEnabled)
        assertTrue(scheduler.cancelled)
    }

    @Test
    fun disablingCancelsAndChangingTimeReschedules() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = true)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        coordinator.setEnabled(true)
        coordinator.setTime("08:05")
        coordinator.setEnabled(false)

        assertEquals("08:05", preferences.state.value.reminderTime)
        assertTrue(scheduler.cancelled)
        assertEquals("08:05", scheduler.scheduledTime)
    }

    private class RecordingScheduler(
        private val permissionResult: Boolean,
    ) : DailyReminderScheduler {
        var scheduledTime: String? = null
        var cancelled = false

        override fun requestPermissionAndSchedule(
            time: ReminderTime,
            copy: DailyReminderNotificationCopy,
            onResult: (Boolean) -> Unit,
        ) {
            if (permissionResult) scheduledTime = time.toString()
            onResult(permissionResult)
        }

        override fun schedule(time: ReminderTime, copy: DailyReminderNotificationCopy) {
            scheduledTime = time.toString()
        }

        override fun cancel() {
            cancelled = true
        }
    }
}
