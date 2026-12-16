package id.rflihmmm.sakura.platform

import id.rflihmmm.sakura.data.PreferencesRepository
import id.rflihmmm.sakura.data.ReminderTime
import id.rflihmmm.sakura.data.parseReminderTime
import id.rflihmmm.sakura.i18n.DailyReminderNotificationCopy
import id.rflihmmm.sakura.i18n.dailyReminderNotificationCopy

interface DailyReminderScheduler {
    fun requestPermissionAndSchedule(
        time: ReminderTime,
        copy: DailyReminderNotificationCopy,
        onResult: (Boolean) -> Unit,
    )

    fun schedule(time: ReminderTime, copy: DailyReminderNotificationCopy)

    fun cancel()
}

object NoOpDailyReminderScheduler : DailyReminderScheduler {
    override fun requestPermissionAndSchedule(
        time: ReminderTime,
        copy: DailyReminderNotificationCopy,
        onResult: (Boolean) -> Unit,
    ) = onResult(false)

    override fun schedule(time: ReminderTime, copy: DailyReminderNotificationCopy) = Unit

    override fun cancel() = Unit
}

class DailyReminderCoordinator(
    private val preferences: PreferencesRepository,
    private val scheduler: DailyReminderScheduler,
) {
    fun setEnabled(enabled: Boolean) {
        if (!enabled) {
            preferences.setReminderEnabled(false)
            scheduler.cancel()
            return
        }

        val time = parseReminderTime(preferences.state.value.reminderTime) ?: return
        val copy = preferences.state.value.language.dailyReminderNotificationCopy()
        scheduler.requestPermissionAndSchedule(time, copy) { granted ->
            preferences.setReminderEnabled(granted)
            if (!granted) scheduler.cancel()
        }
    }

    fun setTime(time: String) {
        preferences.setReminderTime(time)
        if (preferences.state.value.reminderEnabled) scheduleCurrent()
    }

    fun setLanguage(language: id.rflihmmm.sakura.i18n.AppLanguage) {
        preferences.setLanguage(language)
        if (preferences.state.value.reminderEnabled) scheduleCurrent()
    }

    fun reconcile() {
        if (preferences.state.value.reminderEnabled) scheduleCurrent() else scheduler.cancel()
    }

    private fun scheduleCurrent() {
        val current = preferences.state.value
        parseReminderTime(current.reminderTime)?.let { time ->
            scheduler.schedule(time, current.language.dailyReminderNotificationCopy())
        }
    }
}
