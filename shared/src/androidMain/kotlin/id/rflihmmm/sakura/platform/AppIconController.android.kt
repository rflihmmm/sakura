package id.rflihmmm.sakura.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlin.system.exitProcess

actual class AppIconController(private val context: Context) {
    actual fun setAppIcon(variant: AppIconVariant, restartApp: Boolean) {
        val packageManager = context.packageManager
        val packageName = context.packageName

        AppIconVariant.entries.forEach { entry ->
            val componentName = ComponentName(packageName, "$packageName${entry.androidAliasSuffix}")
            val desiredState = if (entry == variant) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (packageManager.getComponentEnabledSetting(componentName) != desiredState) {
                packageManager.setComponentEnabledSetting(
                    componentName,
                    desiredState,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }

        if (restartApp) {
            val activeComponent = ComponentName(packageName, "$packageName${variant.androidAliasSuffix}")
            val restartIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = activeComponent
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            context.startActivity(restartIntent)
            exitProcess(0)
        }
    }
}
