package id.rflihmmm.sakura.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    ID("id", "Indonesia");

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

@Immutable
data class SakuraStrings(
    val appName: String,
    val navHome: String,
    val navHistory: String,
    val navBudgets: String,
    val navAnalytics: String,
    val navPockets: String,
    val homeGreeting: (String) -> String,
    val homeTotalBalance: String,
    val homeRemainingPlan: (String) -> String,
    val homeQuickAdd: String,
    val homeTransfer: String,
    val homeMyPockets: String,
    val homeRecentTransactions: String,
    val actionSeeAll: String,
    val actionManage: String,
    val actionRecord: String,
    val actionCancel: String,
    val actionSave: String,
    val actionClose: String,
    val settingsTitle: String,
    val settingsProfileAppearance: String,
    val settingsUserName: String,
    val settingsEditUserName: String,
    val settingsUserNameHint: String,
    val settingsThemeColor: String,
    val settingsDarkMode: String,
    val settingsAppIcon: String,
    val settingsAppIconConfirmTitle: String,
    val settingsAppIconConfirmBody: String,
    val settingsAppIconConfirmAction: String,
    val settingsLanguage: String,
    val settingsFinanceCategories: String,
    val settingsCategoriesSubcategories: String,
    val settingsManageArrow: String,
    val settingsPrimaryCurrency: String,
    val settingsSelectCurrency: String,
    val settingsRemindersData: String,
    val settingsDailyReminder: String,
    val settingsReminderSub: String,
    val settingsReminderTimeTitle: String,
    val settingsRestoreBackup: String,
    val settingsBackupAction: String,
    val settingsBackupPlaceholder: String,
    val settingsAboutApp: String,
    val settingsAboutDescription: String,
    val categoriesPlaceholderTitle: String,
    val categoriesPlaceholderBody: String,
)

private val EnglishStrings = SakuraStrings(
    appName = "Sakura",
    navHome = "Home",
    navHistory = "History",
    navBudgets = "Budgets",
    navAnalytics = "Analytics",
    navPockets = "Pockets",
    homeGreeting = { name -> "Hello, $name" },
    homeTotalBalance = "Total Pockets & Plan",
    homeRemainingPlan = { amount -> "Remaining Plan: $amount" },
    homeQuickAdd = "+ Quick Add",
    homeTransfer = "Move Pocket",
    homeMyPockets = "My Pockets",
    homeRecentTransactions = "Recent Transactions",
    actionSeeAll = "All",
    actionManage = "Manage",
    actionRecord = "Record",
    actionCancel = "Cancel",
    actionSave = "Save",
    actionClose = "Close",
    settingsTitle = "Settings",
    settingsProfileAppearance = "Profile & Appearance",
    settingsUserName = "User Name",
    settingsEditUserName = "Edit User Name",
    settingsUserNameHint = "Display name",
    settingsThemeColor = "Color Theme",
    settingsDarkMode = "Dark Mode",
    settingsAppIcon = "App Icon",
    settingsAppIconConfirmTitle = "Restart to Change Icon?",
    settingsAppIconConfirmBody = "Applying a new launcher icon requires restarting Sakura so the system refreshes the icon.",
    settingsAppIconConfirmAction = "Restart & Apply",
    settingsLanguage = "Language",
    settingsFinanceCategories = "Finance & Categories",
    settingsCategoriesSubcategories = "Categories & Sub-Categories",
    settingsManageArrow = "Manage >",
    settingsPrimaryCurrency = "Primary Currency",
    settingsSelectCurrency = "Select Currency",
    settingsRemindersData = "Reminders & Data",
    settingsDailyReminder = "Daily Reminder",
    settingsReminderSub = "Tap time to change notification schedule",
    settingsReminderTimeTitle = "Reminder Time",
    settingsRestoreBackup = "Restore & Backup",
    settingsBackupAction = "Backup / Restore >",
    settingsBackupPlaceholder = "Local database backup & CSV/JSON export will be available in the next step.",
    settingsAboutApp = "About App",
    settingsAboutDescription = "Sakura v1.0.0 — Personal finance manager built with Kotlin Multiplatform & Material 3 Expressive.",
    categoriesPlaceholderTitle = "Categories & Sub-Categories",
    categoriesPlaceholderBody = "Full category and sub-category management will be implemented here.",
)

private val IndonesianStrings = SakuraStrings(
    appName = "Sakura",
    navHome = "Beranda",
    navHistory = "Riwayat",
    navBudgets = "Rancangan",
    navAnalytics = "Analitik",
    navPockets = "Saku",
    homeGreeting = { name -> "Halo, $name" },
    homeTotalBalance = "Total Saku & Rancangan",
    homeRemainingPlan = { amount -> "Sisa Rancangan: $amount" },
    homeQuickAdd = "+ Catat Cepat",
    homeTransfer = "Pindah Saku",
    homeMyPockets = "Saku Saya",
    homeRecentTransactions = "Transaksi Terbaru",
    actionSeeAll = "Semua",
    actionManage = "Atur",
    actionRecord = "Catat",
    actionCancel = "Batal",
    actionSave = "Simpan",
    actionClose = "Tutup",
    settingsTitle = "Pengaturan",
    settingsProfileAppearance = "Profil & Tampilan",
    settingsUserName = "Nama Pengguna",
    settingsEditUserName = "Ubah Nama Pengguna",
    settingsUserNameHint = "Nama panggilan",
    settingsThemeColor = "Tema Warna",
    settingsDarkMode = "Mode Gelap",
    settingsAppIcon = "Icon Aplikasi",
    settingsAppIconConfirmTitle = "Restart untuk Ganti Icon?",
    settingsAppIconConfirmBody = "Mengganti icon aplikasi memerlukan restart Sakura agar launcher memperbarui tampilan icon.",
    settingsAppIconConfirmAction = "Restart & Terapkan",
    settingsLanguage = "Bahasa",
    settingsFinanceCategories = "Keuangan & Kategori",
    settingsCategoriesSubcategories = "Kategori & Sub-Kategori",
    settingsManageArrow = "Kelola >",
    settingsPrimaryCurrency = "Mata Uang Utama",
    settingsSelectCurrency = "Pilih Mata Uang",
    settingsRemindersData = "Pengingat & Data",
    settingsDailyReminder = "Pengingat Harian",
    settingsReminderSub = "Ketuk jam untuk ubah jadwal notifikasi",
    settingsReminderTimeTitle = "Waktu Pengingat",
    settingsRestoreBackup = "Pulihkan & Cadangkan",
    settingsBackupAction = "Backup / Restore >",
    settingsBackupPlaceholder = "Fitur backup database lokal & ekspor CSV/JSON akan hadir di tahap berikutnya.",
    settingsAboutApp = "Tentang Aplikasi",
    settingsAboutDescription = "Sakura v1.0.0 — Pengelola keuangan pribadi dengan Kotlin Multiplatform & Material 3 Expressive.",
    categoriesPlaceholderTitle = "Kategori & Sub-Kategori",
    categoriesPlaceholderBody = "Halaman pengelolaan kategori dan sub-kategori akan diimplementasikan di sini.",
)

@Composable
@ReadOnlyComposable
fun sakuraStrings(): SakuraStrings {
    return when (LocalAppLanguage.current) {
        AppLanguage.EN -> EnglishStrings
        AppLanguage.ID -> IndonesianStrings
    }
}
