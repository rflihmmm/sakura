package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.db.PreferenceKeys
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.platform.AppIconVariant
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SakuraCurrency(val code: String, val displayLabel: String, val fullName: String) {
    IDR("IDR", "IDR (Rp)", "Indonesian Rupiah"),
    USD("USD", "USD ($)", "US Dollar"),
    SGD("SGD", "SGD (S$)", "Singapore Dollar"),
    JPY("JPY", "JPY (¥)", "Japanese Yen");

    companion object {
        fun fromCode(code: String?): SakuraCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IDR
        }
    }
}

enum class SummaryNumberFormat(val key: String, val displayLabel: String) {
    RB_JT_M("rb_jt_m", "rb / jt / M"),
    K_M_B("k_m_b", "K / M / B");

    companion object {
        fun fromKey(key: String?): SummaryNumberFormat {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: RB_JT_M
        }
    }
}

data class SakuraPreferences(
    val userName: String = "Rafli",
    val themeColor: SakuraThemeColor = SakuraThemeColor.PINK,
    val darkModeOverride: Boolean? = null,
    val appIconVariant: AppIconVariant = AppIconVariant.PINK,
    val language: AppLanguage = AppLanguage.EN,
    val currency: SakuraCurrency = SakuraCurrency.IDR,
    val summaryNumberFormat: SummaryNumberFormat = SummaryNumberFormat.RB_JT_M,
    val reminderEnabled: Boolean = true,
    val reminderTime: String = "20:00",
)

class PreferencesRepository(
    private val database: SakuraDatabase?,
    private val nowProvider: () -> Long = { 0L },
) {
    private val _state = MutableStateFlow(loadInitial())
    val state: StateFlow<SakuraPreferences> = _state.asStateFlow()

    private fun loadInitial(): SakuraPreferences {
        val queries = database?.sakuraDatabaseQueries ?: return SakuraPreferences()
        val map = queries.selectAllPreferences()
            .executeAsList()
            .associate { it.pref_key to it.pref_value }

        return SakuraPreferences(
            userName = map[PreferenceKeys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Rafli",
            themeColor = SakuraThemeColor.fromKey(map[PreferenceKeys.THEME_COLOR]),
            darkModeOverride = when (map[PreferenceKeys.DARK_MODE]?.lowercase()) {
                "true" -> true
                "false" -> false
                else -> null
            },
            appIconVariant = AppIconVariant.fromKey(map[PreferenceKeys.APP_ICON_VARIANT]),
            language = AppLanguage.fromCode(map[PreferenceKeys.LANGUAGE]),
            currency = SakuraCurrency.fromCode(map[PreferenceKeys.CURRENCY_CODE]),
            summaryNumberFormat = SummaryNumberFormat.fromKey(map[PreferenceKeys.SUMMARY_NUMBER_FORMAT]),
            reminderEnabled = map[PreferenceKeys.REMINDER_ENABLED] != "false",
            reminderTime = map[PreferenceKeys.REMINDER_TIME] ?: "20:00",
        )
    }

    private fun persist(key: String, value: String) {
        database?.sakuraDatabaseQueries?.upsertPreference(
            pref_key = key,
            pref_value = value,
            updated_at = nowProvider(),
        )
    }

    fun setUserName(name: String) {
        val trimmed = name.trim().ifEmpty { return }
        persist(PreferenceKeys.USER_NAME, trimmed)
        _state.update { it.copy(userName = trimmed) }
    }

    fun setThemeColor(themeColor: SakuraThemeColor) {
        persist(PreferenceKeys.THEME_COLOR, themeColor.key)
        _state.update { it.copy(themeColor = themeColor) }
    }

    fun setDarkMode(enabled: Boolean) {
        persist(PreferenceKeys.DARK_MODE, enabled.toString())
        _state.update { it.copy(darkModeOverride = enabled) }
    }

    fun setAppIconVariant(variant: AppIconVariant) {
        persist(PreferenceKeys.APP_ICON_VARIANT, variant.key)
        _state.update { it.copy(appIconVariant = variant) }
    }

    fun setLanguage(language: AppLanguage) {
        persist(PreferenceKeys.LANGUAGE, language.code)
        _state.update { it.copy(language = language) }
    }

    fun setCurrency(currency: SakuraCurrency) {
        persist(PreferenceKeys.CURRENCY_CODE, currency.code)
        _state.update { it.copy(currency = currency) }
    }

    fun setSummaryNumberFormat(format: SummaryNumberFormat) {
        persist(PreferenceKeys.SUMMARY_NUMBER_FORMAT, format.key)
        _state.update { it.copy(summaryNumberFormat = format) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        persist(PreferenceKeys.REMINDER_ENABLED, enabled.toString())
        _state.update { it.copy(reminderEnabled = enabled) }
    }

    fun setReminderTime(time: String) {
        persist(PreferenceKeys.REMINDER_TIME, time)
        _state.update { it.copy(reminderTime = time) }
    }
}
