package id.rflihmmm.sakura.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import id.rflihmmm.sakura.data.ReminderTime
import id.rflihmmm.sakura.i18n.DailyReminderNotificationCopy
import java.util.Calendar

private const val REMINDER_REQUEST_CODE = 2101
private const val REMINDER_CHANNEL_ID = "daily_reminder"
private const val REMINDER_CHANNEL_NAME = "Daily Reminder"

class AndroidDailyReminderScheduler(
    private val activity: ComponentActivity,
) : DailyReminderScheduler {
    private var pendingResult: ((Boolean) -> Unit)? = null
    private var pendingSchedule: (() -> Unit)? = null

    private val permissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) pendingSchedule?.invoke()
        pendingResult?.invoke(granted)
        pendingResult = null
        pendingSchedule = null
    }

    override fun requestPermissionAndSchedule(
        time: ReminderTime,
        copy: DailyReminderNotificationCopy,
        onResult: (Boolean) -> Unit,
    ) {
        val schedule = { scheduleAlarm(activity, time, copy) }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasNotificationPermission()) {
            schedule()
            onResult(true)
            return
        }

        pendingResult = onResult
        pendingSchedule = schedule
        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun schedule(time: ReminderTime, copy: DailyReminderNotificationCopy) {
        if (hasNotificationPermission()) scheduleAlarm(activity, time, copy)
    }

    override fun cancel() {
        cancelAlarm(activity)
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    companion object {
        fun scheduleFromReceiver(context: Context, time: ReminderTime, copy: DailyReminderNotificationCopy) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            scheduleAlarm(context, time, copy)
        }

        private fun scheduleAlarm(context: Context, time: ReminderTime, copy: DailyReminderNotificationCopy) {
            createNotificationChannel(context)
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val now = Calendar.getInstance()
            val trigger = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, time.hour)
                set(Calendar.MINUTE, time.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            alarmManager.cancel(alarmIntent(context))
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                trigger.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                alarmIntent(context, copy),
            )
        }

        private fun cancelAlarm(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            alarmManager.cancel(alarmIntent(context))
        }

        private fun alarmIntent(
            context: Context,
            copy: DailyReminderNotificationCopy? = null,
        ): PendingIntent {
            val intent = Intent(context, DailyReminderReceiver::class.java).apply {
                copy?.let {
                    putExtra(DailyReminderReceiver.EXTRA_TITLE, it.title)
                    putExtra(DailyReminderReceiver.EXTRA_BODY, it.body)
                }
            }
            return PendingIntent.getBroadcast(
                context,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        internal fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                    NotificationChannel(
                        REMINDER_CHANNEL_ID,
                        REMINDER_CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ),
                )
            }
        }

        internal fun notificationChannelId(): String = REMINDER_CHANNEL_ID
    }
}
