package id.rflihmmm.sakura

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.CategoryRepository
import id.rflihmmm.sakura.data.PocketRepository
import id.rflihmmm.sakura.data.PreferencesRepository
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.data.SimpleDate
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.TransactionRepository
import id.rflihmmm.sakura.data.createFrankfurterExchangeRateClient
import id.rflihmmm.sakura.db.DatabaseDriverFactory
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import id.rflihmmm.sakura.i18n.LocalAppLanguage
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.platform.AppIconController
import id.rflihmmm.sakura.ui.activity.ActivityScreen
import id.rflihmmm.sakura.ui.components.RecordTransactionSheet
import id.rflihmmm.sakura.ui.home.HomeScreen
import id.rflihmmm.sakura.ui.navigation.SakuraBottomNavBar
import id.rflihmmm.sakura.ui.navigation.SakuraDestination
import id.rflihmmm.sakura.ui.pockets.PocketsScreen
import id.rflihmmm.sakura.ui.settings.CategoriesScreen
import id.rflihmmm.sakura.ui.settings.SettingsScreen
import id.rflihmmm.sakura.ui.theme.SakuraTheme

private enum class AppSubRoute {
    NONE,
    SETTINGS,
    CATEGORIES,
}

private data class TxSheetRequest(
    val initialDate: SimpleDate,
    val editing: TransactionItem? = null,
)

@Composable
@Preview
fun App(
    driverFactory: DatabaseDriverFactory? = null,
    appIconController: AppIconController? = null,
    onThemeResolved: (surfaceArgb: Int, isDark: Boolean) -> Unit = { _, _ -> },
) {
    val database = remember(driverFactory) {
        driverFactory?.let { SakuraDatabaseFactory.create(it, nowMillis = 0L) }
    }
    val preferencesRepository = remember(database) {
        PreferencesRepository(database)
    }
    val categoryRepository = remember(database) {
        CategoryRepository(database)
    }
    val pocketRepository = remember(database) {
        PocketRepository(database)
    }
    val transactionRepository = remember(database, pocketRepository) {
        TransactionRepository(database, onPocketsMutated = pocketRepository::reload)
    }
    val exchangeRateClient = remember {
        createFrankfurterExchangeRateClient()
    }
    val preferences by preferencesRepository.state.collectAsState()
    val categories by categoryRepository.categories.collectAsState()
    val pockets by pocketRepository.pockets.collectAsState()
    val recentTransactions by transactionRepository.recentTransactions.collectAsState()
    val txMutationTick by transactionRepository.mutationTick.collectAsState()
    val effectiveDarkMode = preferences.darkModeOverride ?: isSystemInDarkTheme()

    CompositionLocalProvider(LocalAppLanguage provides preferences.language) {
        SakuraTheme(
            themeColor = preferences.themeColor,
            darkTheme = effectiveDarkMode,
        ) {
            val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()
            SideEffect {
                onThemeResolved(surfaceArgb, effectiveDarkMode)
            }

            val strings = sakuraStrings()
            var selectedDestination by remember { mutableStateOf(SakuraDestination.HOME) }
            var subRoute by remember { mutableStateOf(AppSubRoute.NONE) }
            var showCreatePocketSheet by remember { mutableStateOf(false) }
            var activitySelectedDate by remember { mutableStateOf(SakuraDateTime.today()) }
            var txSheetRequest by remember { mutableStateOf<TxSheetRequest?>(null) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                when (subRoute) {
                    AppSubRoute.SETTINGS -> {
                        SettingsScreen(
                            preferences = preferences,
                            isDarkMode = effectiveDarkMode,
                            onBackClick = { subRoute = AppSubRoute.NONE },
                            onUserNameChange = preferencesRepository::setUserName,
                            onThemeColorChange = preferencesRepository::setThemeColor,
                            onDarkModeChange = preferencesRepository::setDarkMode,
                            onAppIconChange = { variant ->
                                preferencesRepository.setAppIconVariant(variant)
                                appIconController?.setAppIcon(variant, restartApp = true)
                            },
                            onLanguageChange = preferencesRepository::setLanguage,
                            onOpenCategories = { subRoute = AppSubRoute.CATEGORIES },
                            onCurrencyChange = preferencesRepository::setCurrency,
                            onReminderEnabledChange = preferencesRepository::setReminderEnabled,
                            onReminderTimeChange = preferencesRepository::setReminderTime,
                        )
                    }

                    AppSubRoute.CATEGORIES -> {
                        CategoriesScreen(
                            categories = categories,
                            onBackClick = { subRoute = AppSubRoute.SETTINGS },
                            onCreateCategory = categoryRepository::createCategory,
                            onUpdateCategory = categoryRepository::updateCategory,
                            onArchiveCategory = categoryRepository::archiveCategory,
                            onRestoreCategory = categoryRepository::restoreCategory,
                        )
                    }

                    AppSubRoute.NONE -> {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.surface,
                            bottomBar = {
                                SakuraBottomNavBar(
                                    selectedDestination = selectedDestination,
                                    onSelectDestination = { selectedDestination = it },
                                )
                            },
                            floatingActionButton = {
                                if (selectedDestination == SakuraDestination.HOME ||
                                    selectedDestination == SakuraDestination.HISTORY ||
                                    selectedDestination == SakuraDestination.POCKETS
                                ) {
                                    ExtendedFloatingActionButton(
                                        onClick = {
                                            when (selectedDestination) {
                                                SakuraDestination.POCKETS -> showCreatePocketSheet = true
                                                SakuraDestination.HISTORY -> {
                                                    txSheetRequest = TxSheetRequest(initialDate = activitySelectedDate)
                                                }
                                                else -> {
                                                    txSheetRequest = TxSheetRequest(initialDate = SakuraDateTime.today())
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        icon = {
                                            MaterialSymbol.Filled.Rounded(
                                                icon = MaterialSymbols.ADD,
                                                weight = FontWeight.Bold,
                                                size = 20.dp,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = if (selectedDestination == SakuraDestination.POCKETS) {
                                                    strings.pocketsAddButton
                                                } else {
                                                    strings.actionRecord
                                                },
                                                fontWeight = FontWeight.Bold,
                                            )
                                        },
                                    )
                                }
                            },
                        ) { innerPadding ->
                            when (selectedDestination) {
                                SakuraDestination.HOME -> {
                                    HomeScreen(
                                        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                        userName = preferences.userName,
                                        pocketItems = pockets,
                                        recentTransactions = recentTransactions,
                                        primaryCurrency = preferences.currency,
                                        onSettingsClick = { subRoute = AppSubRoute.SETTINGS },
                                        onQuickAddClick = {
                                            txSheetRequest = TxSheetRequest(initialDate = SakuraDateTime.today())
                                        },
                                        onMovePocketClick = { selectedDestination = SakuraDestination.POCKETS },
                                        onManagePocketsClick = { selectedDestination = SakuraDestination.POCKETS },
                                        onSeeAllTransactionsClick = { selectedDestination = SakuraDestination.HISTORY },
                                        onTransactionClick = { tx ->
                                            txSheetRequest = TxSheetRequest(
                                                initialDate = SakuraDateTime.epochMillisToLocalDate(tx.occurredAt),
                                                editing = tx,
                                            )
                                        },
                                    )
                                }

                                SakuraDestination.HISTORY -> {
                                    ActivityScreen(
                                        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                        selectedDate = activitySelectedDate,
                                        onSelectedDateChange = { activitySelectedDate = it },
                                        categories = categories,
                                        pockets = pockets,
                                        transactionsForMonth = transactionRepository::transactionsForMonth,
                                        transactionsInDateRange = transactionRepository::transactionsInDateRange,
                                        mutationTick = txMutationTick,
                                        primaryCurrency = preferences.currency,
                                        onTransactionClick = { tx ->
                                            txSheetRequest = TxSheetRequest(
                                                initialDate = SakuraDateTime.epochMillisToLocalDate(tx.occurredAt),
                                                editing = tx,
                                            )
                                        },
                                    )
                                }

                                SakuraDestination.POCKETS -> {
                                    PocketsScreen(
                                        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                        pockets = pockets,
                                        primaryCurrency = preferences.currency,
                                        exchangeRateClient = exchangeRateClient,
                                        showCreateSheet = showCreatePocketSheet,
                                        onDismissCreateSheet = { showCreatePocketSheet = false },
                                        onCreatePocket = pocketRepository::createPocket,
                                        onUpdatePocket = pocketRepository::updatePocket,
                                        onArchivePocket = pocketRepository::archivePocket,
                                        onRestorePocket = pocketRepository::restorePocket,
                                        onTransferBalance = pocketRepository::transferBetweenPockets,
                                    )
                                }

                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = selectedDestination.localizedLabel(),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        val activeTxSheet = txSheetRequest
                        if (activeTxSheet != null) {
                            RecordTransactionSheet(
                                categories = categories,
                                pockets = pockets,
                                primaryCurrency = preferences.currency,
                                exchangeRateClient = exchangeRateClient,
                                initialDate = activeTxSheet.initialDate,
                                editingTransaction = activeTxSheet.editing,
                                onDismiss = { txSheetRequest = null },
                                onSave = { editingId, type, amount, pocketId, toPocketId, categoryId, occurredAt, note, convertedTargetAmount ->
                                    if (editingId == null) {
                                        transactionRepository.recordTransaction(
                                            type = type,
                                            amount = amount,
                                            pocketId = pocketId,
                                            toPocketId = toPocketId,
                                            categoryId = categoryId,
                                            occurredAt = occurredAt,
                                            note = note,
                                            convertedTargetAmount = convertedTargetAmount,
                                        )
                                    } else {
                                        transactionRepository.updateTransaction(
                                            id = editingId,
                                            type = type,
                                            amount = amount,
                                            pocketId = pocketId,
                                            toPocketId = toPocketId,
                                            categoryId = categoryId,
                                            occurredAt = occurredAt,
                                            note = note,
                                            convertedTargetAmount = convertedTargetAmount,
                                        )
                                    }
                                },
                                onDelete = transactionRepository::deleteTransaction,
                            )
                        }
                    }
                }
            }
        }
    }
}
