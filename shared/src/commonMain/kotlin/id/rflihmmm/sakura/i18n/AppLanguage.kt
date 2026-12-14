package id.rflihmmm.sakura.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    ID("id", "Bahasa Indonesia");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase()?.take(2)) {
                "id", "in" -> ID
                else -> EN
            }
        }
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }
