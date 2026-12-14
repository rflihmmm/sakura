package id.rflihmmm.sakura.platform

import platform.UIKit.UIApplication

actual class AppIconController {
    actual fun setAppIcon(variant: AppIconVariant, restartApp: Boolean) {
        val application = UIApplication.sharedApplication
        if (!application.supportsAlternateIcons) return
        if (application.alternateIconName != variant.iosIconName) {
            application.setAlternateIconName(variant.iosIconName, completionHandler = null)
        }
    }
}
