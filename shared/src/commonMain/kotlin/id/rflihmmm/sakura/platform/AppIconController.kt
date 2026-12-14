package id.rflihmmm.sakura.platform

enum class AppIconVariant(
    val key: String,
    val androidAliasSuffix: String,
    val iosIconName: String?,
) {
    PINK("pink", ".MainActivityPink", null),
    GREEN("green", ".MainActivityGreen", "AppIcon-Green"),
    VIOLET("violet", ".MainActivityViolet", "AppIcon-Violet"),
    BLUE("blue", ".MainActivityBlue", "AppIcon-Blue");

    companion object {
        fun fromKey(key: String?): AppIconVariant {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PINK
        }
    }
}

expect class AppIconController {
    fun setAppIcon(variant: AppIconVariant, restartApp: Boolean = false)
}
