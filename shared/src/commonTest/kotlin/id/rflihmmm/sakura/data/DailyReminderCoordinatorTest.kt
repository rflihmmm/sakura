package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.i18n.DailyReminderNotificationCopy
import id.rflihmmm.sakura.i18n.dailyReminderNotificationCopy
import id.rflihmmm.sakura.platform.DailyReminderCoordinator
import id.rflihmmm.sakura.platform.DailyReminderScheduler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
        assertEquals(AppLanguage.EN.dailyReminderNotificationCopy(), scheduler.scheduledCopy)
    }

    @Test
    fun permissionDenialKeepsReminderDisabledAndCancels() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = false)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        coordinator.setEnabled(true)

        assertFalse(preferences.state.value.reminderEnabled)
        assertTrue(scheduler.cancelled)
        assertNull(scheduler.scheduledTime)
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

    @Test
    fun changingTimeWhileDisabledPersistsWithoutScheduling() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = false)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        coordinator.setEnabled(true)
        scheduler.scheduledTime = null
        coordinator.setTime("09:30")

        assertEquals("09:30", preferences.state.value.reminderTime)
        assertNull(scheduler.scheduledTime)
    }

    @Test
    fun changingLanguageReschedulesOnlyWhenEnabled() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = true)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        coordinator.setEnabled(true)
        coordinator.setLanguage(AppLanguage.ID)
        assertEquals(AppLanguage.ID.dailyReminderNotificationCopy(), scheduler.scheduledCopy)

        coordinator.setEnabled(false)
        scheduler.scheduledCopy = null
        coordinator.setLanguage(AppLanguage.EN)
        assertNull(scheduler.scheduledCopy)
    }

    @Test
    fun reconcileMatchesCurrentReminderEnabledState() {
        val preferences = PreferencesRepository(null)
        val scheduler = RecordingScheduler(permissionResult = true)
        val coordinator = DailyReminderCoordinator(preferences, scheduler)

        // Default reminderEnabled is false
        coordinator.reconcile()
        assertTrue(scheduler.cancelled)
        assertNull(scheduler.scheduledTime)

        scheduler.cancelled = false
        preferences.setReminderEnabled(true)
        coordinator.reconcile()
        assertEquals("20:00", scheduler.scheduledTime)
        assertFalse(scheduler.cancelled)
    }

    private class RecordingScheduler(
        private val permissionResult: Boolean,
    ) : DailyReminderScheduler {
        var scheduledTime: String? = null
        var scheduledCopy: DailyReminderNotificationCopy? = null
        var cancelled = false

        override fun requestPermissionAndSchedule(
            time: ReminderTime,
            copy: DailyReminderNotificationCopy,
            onResult: (Boolean) -> Unit,
        ) {
            if (permissionResult) {
                scheduledTime = time.toString()
                scheduledCopy = copy
            }
            onResult(permissionResult)
        }

        override fun schedule(time: ReminderTime, copy: DailyReminderNotificationCopy) {
            scheduledTime = time.toString()
            scheduledCopy = copy
        }

        override fun cancel() {
            cancelled = true
        }
    }
}
