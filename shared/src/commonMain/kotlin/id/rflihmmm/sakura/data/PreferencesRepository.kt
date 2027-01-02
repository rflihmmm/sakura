package id.rflihmmm.sakura.data

import androidx.compose.runtime.staticCompositionLocalOf
import id.rflihmmm.sakura.db.PreferenceKeys
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.platform.getSystemLanguageCode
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

enum class NumberFormatStyle(
    val key: String,
    val thousandsSeparator: Char,
    val decimalSeparator: Char,
) {
    INDONESIA(key = "id", thousandsSeparator = '.', decimalSeparator = ','),
    US(key = "us", thousandsSeparator = ',', decimalSeparator = '.');

    companion object {
        fun fromKey(key: String?): NumberFormatStyle? {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
        }

        fun resolveDefault(language: AppLanguage, systemLanguageCode: String): NumberFormatStyle {
            return if (language == AppLanguage.ID ||
                systemLanguageCode.lowercase().take(2) in setOf("id", "in")
            ) {
                INDONESIA
            } else {
                US
            }
        }
    }
}

val LocalNumberFormatStyle = staticCompositionLocalOf { NumberFormatStyle.US }

enum class HomeBalanceMode(val key: String) {
    ALL_POCKETS("all_pockets"),
    PRIMARY_POCKET("primary_pocket");

    companion object {
        fun fromKey(key: String?): HomeBalanceMode {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ALL_POCKETS
        }
    }
}

data class SakuraPreferences(
    val userName: String = "",
    val themeColor: SakuraThemeColor = SakuraThemeColor.PINK,
    val darkModeOverride: Boolean? = null,
    val language: AppLanguage = AppLanguage.EN,
    val currency: SakuraCurrency = SakuraCurrency.IDR,
    val summaryNumberFormat: SummaryNumberFormat = SummaryNumberFormat.RB_JT_M,
    val numberFormat: NumberFormatStyle = NumberFormatStyle.US,
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "20:00",
    val setupCompleted: Boolean = true,
    val hideHomeBalance: Boolean = false,
    val homeBalanceMode: HomeBalanceMode = HomeBalanceMode.ALL_POCKETS,
    val cycleStartDay: Int = 1,
    val updateRemindAfterMillis: Long = 0L,
    val lastSeenAppVersion: String = "",
    val pendingChangelogVersion: String = "",
    val pendingChangelogBody: String = "",
)

class PreferencesRepository(
    private val database: SakuraDatabase?,
    private val nowProvider: () -> Long = { 0L },
    private val systemLanguageProvider: () -> String = { getSystemLanguageCode() },
) {
    private val _state = MutableStateFlow(loadInitial())
    val state: StateFlow<SakuraPreferences> = _state.asStateFlow()

    fun reload() {
        _state.value = loadInitial()
    }

    private fun loadInitial(): SakuraPreferences {
        val queries = database?.sakuraDatabaseQueries ?: return SakuraPreferences()
        val map = queries.selectAllPreferences()
            .executeAsList()
            .associate { it.pref_key to it.pref_value }

        val language = AppLanguage.fromCode(map[PreferenceKeys.LANGUAGE])
        val numberFormat = NumberFormatStyle.fromKey(map[PreferenceKeys.NUMBER_FORMAT])
            ?: NumberFormatStyle.resolveDefault(language, systemLanguageProvider())

        return SakuraPreferences(
            userName = map[PreferenceKeys.USER_NAME]?.trim().orEmpty(),
            themeColor = SakuraThemeColor.fromKey(map[PreferenceKeys.THEME_COLOR]),
            darkModeOverride = when (map[PreferenceKeys.DARK_MODE]?.lowercase()) {
                "true" -> true
                "false" -> false
                else -> null
            },
            language = language,
            currency = SakuraCurrency.fromCode(map[PreferenceKeys.CURRENCY_CODE]),
            summaryNumberFormat = SummaryNumberFormat.fromKey(map[PreferenceKeys.SUMMARY_NUMBER_FORMAT]),
            numberFormat = numberFormat,
            reminderEnabled = map[PreferenceKeys.REMINDER_ENABLED] != "false",
            reminderTime = map[PreferenceKeys.REMINDER_TIME] ?: "20:00",
            setupCompleted = map[PreferenceKeys.SETUP_COMPLETED] != "false",
            hideHomeBalance = map[PreferenceKeys.HIDE_HOME_BALANCE] == "true",
            homeBalanceMode = HomeBalanceMode.fromKey(map[PreferenceKeys.HOME_BALANCE_MODE]),
            cycleStartDay = map[PreferenceKeys.CYCLE_START_DAY]?.toIntOrNull()?.let(::normalizeCycleStartDay) ?: 1,
            updateRemindAfterMillis = map[PreferenceKeys.UPDATE_REMIND_AFTER_MILLIS]?.toLongOrNull() ?: 0L,
            lastSeenAppVersion = map[PreferenceKeys.LAST_SEEN_APP_VERSION]?.trim().orEmpty(),
            pendingChangelogVersion = map[PreferenceKeys.PENDING_CHANGELOG_VERSION]?.trim().orEmpty(),
            pendingChangelogBody = map[PreferenceKeys.PENDING_CHANGELOG_BODY].orEmpty(),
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
        val trimmed = name.trim()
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

    fun setLanguage(language: AppLanguage) {
        persist(PreferenceKeys.LANGUAGE, language.code)
        val hasExplicitNumberFormat = database?.sakuraDatabaseQueries
            ?.selectPreference(PreferenceKeys.NUMBER_FORMAT)
            ?.executeAsOneOrNull() != null
        _state.update { current ->
            val updatedFormat = if (hasExplicitNumberFormat) {
                current.numberFormat
            } else {
                NumberFormatStyle.resolveDefault(language, systemLanguageProvider())
            }
            current.copy(language = language, numberFormat = updatedFormat)
        }
    }

    fun setCurrency(currency: SakuraCurrency) {
        persist(PreferenceKeys.CURRENCY_CODE, currency.code)
        _state.update { it.copy(currency = currency) }
    }

    fun setSummaryNumberFormat(format: SummaryNumberFormat) {
        persist(PreferenceKeys.SUMMARY_NUMBER_FORMAT, format.key)
        _state.update { it.copy(summaryNumberFormat = format) }
    }

    fun setNumberFormat(style: NumberFormatStyle) {
        persist(PreferenceKeys.NUMBER_FORMAT, style.key)
        _state.update { it.copy(numberFormat = style) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        persist(PreferenceKeys.REMINDER_ENABLED, enabled.toString())
        _state.update { it.copy(reminderEnabled = enabled) }
    }

    fun setReminderTime(time: String) {
        persist(PreferenceKeys.REMINDER_TIME, time)
        _state.update { it.copy(reminderTime = time) }
    }

    fun setHideHomeBalance(hidden: Boolean) {
        persist(PreferenceKeys.HIDE_HOME_BALANCE, hidden.toString())
        _state.update { it.copy(hideHomeBalance = hidden) }
    }

    fun setHomeBalanceMode(mode: HomeBalanceMode) {
        persist(PreferenceKeys.HOME_BALANCE_MODE, mode.key)
        _state.update { it.copy(homeBalanceMode = mode) }
    }

    fun setCycleStartDay(day: Int) {
        val normalized = normalizeCycleStartDay(day)
        persist(PreferenceKeys.CYCLE_START_DAY, normalized.toString())
        _state.update { it.copy(cycleStartDay = normalized) }
    }

    fun setUpdateRemindAfterMillis(millis: Long) {
        persist(PreferenceKeys.UPDATE_REMIND_AFTER_MILLIS, millis.toString())
        _state.update { it.copy(updateRemindAfterMillis = millis) }
    }

    fun setLastSeenAppVersion(version: String) {
        val trimmed = version.trim()
        persist(PreferenceKeys.LAST_SEEN_APP_VERSION, trimmed)
        _state.update { it.copy(lastSeenAppVersion = trimmed) }
    }

    fun setPendingChangelog(version: String, body: String) {
        val trimmedVersion = version.trim()
        persist(PreferenceKeys.PENDING_CHANGELOG_VERSION, trimmedVersion)
        persist(PreferenceKeys.PENDING_CHANGELOG_BODY, body)
        _state.update {
            it.copy(
                pendingChangelogVersion = trimmedVersion,
                pendingChangelogBody = body,
            )
        }
    }

    fun clearPendingChangelog() {
        persist(PreferenceKeys.PENDING_CHANGELOG_VERSION, "")
        persist(PreferenceKeys.PENDING_CHANGELOG_BODY, "")
        _state.update {
            it.copy(
                pendingChangelogVersion = "",
                pendingChangelogBody = "",
            )
        }
    }
}
