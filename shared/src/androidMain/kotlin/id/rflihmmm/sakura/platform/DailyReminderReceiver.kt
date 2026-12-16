package id.rflihmmm.sakura.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import id.rflihmmm.sakura.data.PreferencesRepository
import id.rflihmmm.sakura.data.parseReminderTime
import id.rflihmmm.sakura.db.DatabaseDriverFactory
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import id.rflihmmm.sakura.i18n.dailyReminderNotificationCopy
import id.rflihmmm.sakura.shared.R

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        AndroidDailyReminderScheduler.createNotificationChannel(context)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Daily Reminder"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Take a moment to record today's finances."
        val activeVariant = resolveActiveAppIconVariant(context)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val largeIconBitmap = loadVariantLargeIcon(context, activeVariant)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, AndroidDailyReminderScheduler.notificationChannelId())
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context).setPriority(Notification.PRIORITY_DEFAULT)
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_sakura_notification)
            .setColor(variantAccentColor(activeVariant))
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .apply {
                if (largeIconBitmap != null) setLargeIcon(largeIconBitmap)
                if (contentIntent != null) setContentIntent(contentIntent)
            }
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    private fun resolveActiveAppIconVariant(context: Context): AppIconVariant {
        val packageManager = context.packageManager
        val packageName = context.packageName
        return AppIconVariant.entries.firstOrNull { entry ->
            val componentName = ComponentName(packageName, "$packageName${entry.androidAliasSuffix}")
            packageManager.getComponentEnabledSetting(componentName) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: AppIconVariant.PINK
    }

    @SuppressLint("DiscouragedApi")
    private fun loadVariantLargeIcon(context: Context, variant: AppIconVariant): Bitmap? {
        val mipmapName = when (variant) {
            AppIconVariant.PINK -> "ic_launcher_round"
            AppIconVariant.VIOLET -> "ic_launcher_violet_round"
            AppIconVariant.BLUE -> "ic_launcher_blue_round"
            AppIconVariant.GREEN -> "ic_launcher_green_round"
        }
        val resId = context.resources.getIdentifier(mipmapName, "mipmap", context.packageName)
        if (resId == 0) return null
        return BitmapFactory.decodeResource(context.resources, resId)
    }

    private fun variantAccentColor(variant: AppIconVariant): Int {
        return when (variant) {
            AppIconVariant.PINK -> 0xFFC83E6B.toInt()
            AppIconVariant.VIOLET -> 0xFF7B4BAF.toInt()
            AppIconVariant.BLUE -> 0xFF2D6BB4.toInt()
            AppIconVariant.GREEN -> 0xFF256A4C.toInt()
        }
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        private const val NOTIFICATION_ID = 2101
    }
}

class DailyReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val driver = DatabaseDriverFactory(context).createDriver()
        try {
            val database = SakuraDatabase(driver)
            SakuraDatabaseFactory.seedDefaultsIfEmpty(database, System.currentTimeMillis())
            val preferences = PreferencesRepository(database).state.value
            if (!preferences.reminderEnabled) return
            parseReminderTime(preferences.reminderTime)?.let { time ->
                AndroidDailyReminderScheduler.scheduleFromReceiver(
                    context,
                    time,
                    preferences.language.dailyReminderNotificationCopy(),
                )
            }
        } finally {
            driver.close()
        }
    }
}
