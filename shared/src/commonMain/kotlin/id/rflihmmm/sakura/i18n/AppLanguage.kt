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
    val categoriesTitle: String,
    val categoriesAddButton: String,
    val categoriesTypeExpense: String,
    val categoriesTypeIncome: String,
    val categoriesSubCount: (Int) -> String,
    val categoriesAddSubShort: String,
    val categoriesAddSubLong: String,
    val categoriesEdit: String,
    val categoriesSubHint: String,
    val categoriesBudgetHint: (String) -> String,
    val categoriesShowArchived: String,
    val categoriesArchivedSection: String,
    val categoriesRestore: String,
    val categoriesArchive: String,
    val categoriesNewTitle: String,
    val categoriesEditTitle: String,
    val categoriesNewSubTitle: (String) -> String,
    val categoriesEditSubTitle: String,
    val categoriesNameLabel: String,
    val categoriesNamePlaceholder: String,
    val categoriesColorLabel: String,
    val categoriesIconLabel: String,
    val categoriesArchiveConfirmTitle: String,
    val categoriesArchiveParentConfirmBody: (String, Int) -> String,
    val categoriesArchiveSubConfirmBody: (String) -> String,
    val categoriesErrorEmptyName: String,
    val categoriesErrorDuplicateName: String,
    val categoriesErrorLastActiveParent: String,
    val categoriesEmptyState: String,
    val categoriesParentPrefix: (String) -> String,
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
    categoriesTitle = "Categories",
    categoriesAddButton = "+ Category",
    categoriesTypeExpense = "Expense",
    categoriesTypeIncome = "Income",
    categoriesSubCount = { count ->
        when (count) {
            0 -> "No sub-categories"
            1 -> "1 sub-category"
            else -> "$count sub-categories"
        }
    },
    categoriesAddSubShort = "+ Sub",
    categoriesAddSubLong = "+ Sub-category",
    categoriesEdit = "Edit",
    categoriesSubHint = "Tap a sub-category to edit or archive",
    categoriesBudgetHint = { name -> "Sub-categories roll up into $name budget" },
    categoriesShowArchived = "Show archived",
    categoriesArchivedSection = "Archived",
    categoriesRestore = "Restore",
    categoriesArchive = "Archive",
    categoriesNewTitle = "New Category",
    categoriesEditTitle = "Edit Category",
    categoriesNewSubTitle = { parent -> "New Sub-category in $parent" },
    categoriesEditSubTitle = "Edit Sub-category",
    categoriesNameLabel = "Category Name",
    categoriesNamePlaceholder = "e.g. Dining Out",
    categoriesColorLabel = "Color Accent",
    categoriesIconLabel = "Icon",
    categoriesArchiveConfirmTitle = "Archive Category?",
    categoriesArchiveParentConfirmBody = { name, subCount ->
        if (subCount > 0) {
            "Archiving \"$name\" will also archive its $subCount sub-categories. Past transactions remain intact."
        } else {
            "Archiving \"$name\" hides it from new transactions. Past transactions remain intact."
        }
    },
    categoriesArchiveSubConfirmBody = { name ->
        "Archiving \"$name\" hides it from new transactions. Past transactions remain intact."
    },
    categoriesErrorEmptyName = "Category name cannot be empty.",
    categoriesErrorDuplicateName = "A category with this name already exists here.",
    categoriesErrorLastActiveParent = "Keep at least one active category for this type.",
    categoriesEmptyState = "No categories yet",
    categoriesParentPrefix = { parent -> "in $parent" },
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
    categoriesTitle = "Kategori",
    categoriesAddButton = "+ Kategori",
    categoriesTypeExpense = "Pengeluaran",
    categoriesTypeIncome = "Pemasukan",
    categoriesSubCount = { count ->
        if (count == 0) "Belum ada sub-kategori" else "$count sub-kategori"
    },
    categoriesAddSubShort = "+ Sub",
    categoriesAddSubLong = "+ Sub-kategori",
    categoriesEdit = "Ubah",
    categoriesSubHint = "Ketuk sub-kategori untuk ubah atau arsipkan",
    categoriesBudgetHint = { name -> "Total sub-kategori otomatis masuk anggaran $name" },
    categoriesShowArchived = "Tampilkan arsip",
    categoriesArchivedSection = "Diarsipkan",
    categoriesRestore = "Pulihkan",
    categoriesArchive = "Arsipkan",
    categoriesNewTitle = "Kategori Baru",
    categoriesEditTitle = "Ubah Kategori",
    categoriesNewSubTitle = { parent -> "Sub-kategori Baru di $parent" },
    categoriesEditSubTitle = "Ubah Sub-kategori",
    categoriesNameLabel = "Nama Kategori",
    categoriesNamePlaceholder = "cth. Makan di Luar",
    categoriesColorLabel = "Warna Aksen",
    categoriesIconLabel = "Ikon",
    categoriesArchiveConfirmTitle = "Arsipkan Kategori?",
    categoriesArchiveParentConfirmBody = { name, subCount ->
        if (subCount > 0) {
            "Mengarsipkan \"$name\" juga akan mengarsipkan $subCount sub-kategorinya. Transaksi lama tetap aman."
        } else {
            "Mengarsipkan \"$name\" menyembunyikannya dari transaksi baru. Transaksi lama tetap aman."
        }
    },
    categoriesArchiveSubConfirmBody = { name ->
        "Mengarsipkan \"$name\" menyembunyikannya dari transaksi baru. Transaksi lama tetap aman."
    },
    categoriesErrorEmptyName = "Nama kategori tidak boleh kosong.",
    categoriesErrorDuplicateName = "Nama kategori sudah ada di daftar ini.",
    categoriesErrorLastActiveParent = "Minimal harus ada 1 kategori aktif untuk tipe ini.",
    categoriesEmptyState = "Belum ada kategori",
    categoriesParentPrefix = { parent -> "di $parent" },
)

@Composable
@ReadOnlyComposable
fun sakuraStrings(): SakuraStrings {
    return when (LocalAppLanguage.current) {
        AppLanguage.EN -> EnglishStrings
        AppLanguage.ID -> IndonesianStrings
    }
}
