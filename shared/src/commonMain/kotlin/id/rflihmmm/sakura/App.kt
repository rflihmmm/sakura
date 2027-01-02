package id.rflihmmm.sakura

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.LaunchedEffect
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
import id.rflihmmm.sakura.data.BackupRepository
import id.rflihmmm.sakura.data.BudgetAggregator
import id.rflihmmm.sakura.data.BudgetRepository
import id.rflihmmm.sakura.data.CategoryRepository
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.PocketRepository
import id.rflihmmm.sakura.data.PreferencesRepository
import id.rflihmmm.sakura.data.SakuraDateTime
import androidx.compose.ui.platform.LocalUriHandler
import id.rflihmmm.sakura.config.SakuraCreditsConfig
import id.rflihmmm.sakura.data.GitHubRelease
import id.rflihmmm.sakura.data.SimpleDate
import id.rflihmmm.sakura.data.SimpleYearMonth
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.TransactionRepository
import id.rflihmmm.sakura.data.TransactionType
import id.rflihmmm.sakura.data.createFrankfurterExchangeRateClient
import id.rflihmmm.sakura.data.createGitHubUserClient
import id.rflihmmm.sakura.data.isNewerVersion
import id.rflihmmm.sakura.data.normalizeVersionTag
import id.rflihmmm.sakura.db.DatabaseDriverFactory
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import id.rflihmmm.sakura.i18n.LocalAppLanguage
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.platform.AppUpdateController
import id.rflihmmm.sakura.platform.BackupFileController
import id.rflihmmm.sakura.platform.DailyReminderCoordinator
import id.rflihmmm.sakura.platform.DailyReminderScheduler
import id.rflihmmm.sakura.platform.NoOpAppUpdateController
import id.rflihmmm.sakura.platform.NoOpBackupFileController
import id.rflihmmm.sakura.platform.NoOpDailyReminderScheduler
import id.rflihmmm.sakura.platform.SakuraBackHandler
import id.rflihmmm.sakura.ui.activity.ActivityScreen
import id.rflihmmm.sakura.ui.analytics.AnalyticsScreen
import id.rflihmmm.sakura.ui.budgets.BudgetsScreen
import id.rflihmmm.sakura.ui.components.RecordTransactionDraft
import id.rflihmmm.sakura.ui.components.RecordTransactionSheet
import id.rflihmmm.sakura.ui.components.UpdateAvailableSheet
import id.rflihmmm.sakura.ui.components.WhatsNewChangelogSheet
import id.rflihmmm.sakura.ui.home.HomeScreen
import id.rflihmmm.sakura.ui.navigation.SakuraBottomNavBar
import id.rflihmmm.sakura.ui.navigation.SakuraDestination
import id.rflihmmm.sakura.ui.pockets.PocketsScreen
import id.rflihmmm.sakura.ui.settings.AboutAppScreen
import id.rflihmmm.sakura.ui.settings.CategoriesScreen
import id.rflihmmm.sakura.ui.settings.RestoreBackupScreen
import id.rflihmmm.sakura.ui.settings.SettingsScreen
import id.rflihmmm.sakura.ui.setup.SetupScreen
import id.rflihmmm.sakura.ui.theme.SakuraTheme
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor

private enum class AppSubRoute {
    NONE,
    SETTINGS,
    CATEGORIES,
    RESTORE_BACKUP,
    ABOUT,
}

private data class TxSheetRequest(
    val initialDate: SimpleDate,
    val initialType: TransactionType = TransactionType.EXPENSE,
    val lockTransactionType: Boolean = false,
    val editing: TransactionItem? = null,
)

@Composable
@Preview
fun App(
    driverFactory: DatabaseDriverFactory? = null,
    dailyReminderScheduler: DailyReminderScheduler = NoOpDailyReminderScheduler,
    backupFileController: BackupFileController = NoOpBackupFileController,
    appUpdateController: AppUpdateController = NoOpAppUpdateController,
    appVersion: String = getAppVersionName(),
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
    val budgetRepository = remember(database) {
        BudgetRepository(database)
    }
    val backupRepository = remember(database) {
        BackupRepository(database)
    }
    val exchangeRateClient = remember {
        createFrankfurterExchangeRateClient()
    }
    val preferences by preferencesRepository.state.collectAsState()
    val dailyReminderCoordinator = remember(preferencesRepository, dailyReminderScheduler) {
        DailyReminderCoordinator(preferencesRepository, dailyReminderScheduler)
    }
    LaunchedEffect(dailyReminderCoordinator) {
        dailyReminderCoordinator.reconcile()
    }
    val categories by categoryRepository.categories.collectAsState()
    val pockets by pocketRepository.pockets.collectAsState()
    val recentTransactions by transactionRepository.recentTransactions.collectAsState()
    val txMutationTick by transactionRepository.mutationTick.collectAsState()
    val budgetMutationTick by budgetRepository.mutationTick.collectAsState()
    val effectiveDarkMode = preferences.darkModeOverride ?: isSystemInDarkTheme()
    var setupPreviewTheme by remember(preferences.setupCompleted) { mutableStateOf<SakuraThemeColor?>(null) }
    var setupPreviewDarkMode by remember(preferences.setupCompleted) { mutableStateOf<Boolean?>(null) }
    var setupPreviewLanguage by remember(preferences.setupCompleted) { mutableStateOf<id.rflihmmm.sakura.i18n.AppLanguage?>(null) }

    val activeThemeColor = if (!preferences.setupCompleted) {
        setupPreviewTheme ?: preferences.themeColor
    } else {
        preferences.themeColor
    }
    val activeDarkMode = if (!preferences.setupCompleted) {
        setupPreviewDarkMode ?: effectiveDarkMode
    } else {
        effectiveDarkMode
    }
    val activeLanguage = if (!preferences.setupCompleted) {
        setupPreviewLanguage ?: preferences.language
    } else {
        preferences.language
    }

    CompositionLocalProvider(
        LocalAppLanguage provides activeLanguage,
        LocalNumberFormatStyle provides preferences.numberFormat,
    ) {
        SakuraTheme(
            themeColor = activeThemeColor,
            darkTheme = activeDarkMode,
        ) {
            val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()
            SideEffect {
                onThemeResolved(surfaceArgb, activeDarkMode)
            }

            if (!preferences.setupCompleted) {
                SetupScreen(
                    initialPreferences = preferences,
                    initialDarkMode = activeDarkMode,
                    onThemePreviewChange = { setupPreviewTheme = it },
                    onDarkModePreviewChange = { setupPreviewDarkMode = it },
                    onLanguagePreviewChange = { setupPreviewLanguage = it },
                    onFinishSetup = { result ->
                        if (database != null) {
                            SakuraDatabaseFactory.completeSetup(
                                database = database,
                                userName = result.userName,
                                themeColor = result.themeColor,
                                darkModeOverride = result.darkModeOverride,
                                language = result.language,
                                currency = result.currency,
                                numberFormat = result.numberFormat,
                                primaryPocketName = result.primaryPocketName,
                                initialBalance = result.initialBalance,
                                nowMillis = SakuraDateTime.currentTimeMillis(),
                            )
                            preferencesRepository.reload()
                            pocketRepository.reload()
                            categoryRepository.reload()
                        }
                    },
                )
                return@SakuraTheme
            }

            val strings = sakuraStrings()
            val uriHandler = LocalUriHandler.current
            val gitHubClient = remember { createGitHubUserClient() }
            var selectedDestination by remember { mutableStateOf(SakuraDestination.HOME) }
            var subRoute by remember { mutableStateOf(AppSubRoute.NONE) }
            var showCreatePocketSheet by remember { mutableStateOf(false) }
            var showAddBudgetSheet by remember { mutableStateOf(false) }
            var activitySelectedDate by remember { mutableStateOf(SakuraDateTime.today()) }
            var txSheetRequest by remember { mutableStateOf<TxSheetRequest?>(null) }
            var txSheetDraft by remember { mutableStateOf<RecordTransactionDraft?>(null) }
            var categoriesReturnToTxSheet by remember { mutableStateOf(false) }
            var startupUpdateRelease by remember { mutableStateOf<GitHubRelease?>(null) }
            var startupChangelogBody by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(preferences.setupCompleted) {
                if (!preferences.setupCompleted) return@LaunchedEffect
                val normalizedCurrent = normalizeVersionTag(appVersion)
                val lastSeen = preferences.lastSeenAppVersion

                // Fresh install: record current version without showing "What's New".
                if (lastSeen.isBlank()) {
                    preferencesRepository.setLastSeenAppVersion(appVersion)
                } else if (isNewerVersion(lastSeen, appVersion)) {
                    val cachedMatches = normalizeVersionTag(preferences.pendingChangelogVersion) == normalizedCurrent &&
                        preferences.pendingChangelogBody.isNotBlank()
                    val resolvedBody = if (cachedMatches) {
                        preferences.pendingChangelogBody
                    } else {
                        val latest = gitHubClient.fetchLatestRelease(SakuraCreditsConfig.REPOSITORY).getOrNull()
                        if (latest != null &&
                            normalizeVersionTag(latest.tagName) == normalizedCurrent &&
                            !latest.body.isNullOrBlank()
                        ) {
                            latest.body
                        } else {
                            null
                        }
                    }

                    if (!resolvedBody.isNullOrBlank()) {
                        startupChangelogBody = resolvedBody
                        return@LaunchedEffect
                    } else {
                        preferencesRepository.setLastSeenAppVersion(appVersion)
                        preferencesRepository.clearPendingChangelog()
                    }
                }

                // Check GitHub for a newer release if the 24h cooldown has elapsed.
                val nowMillis = SakuraDateTime.currentTimeMillis()
                if (nowMillis < preferences.updateRemindAfterMillis) return@LaunchedEffect

                val latestRelease = gitHubClient.fetchLatestRelease(SakuraCreditsConfig.REPOSITORY).getOrNull()
                if (latestRelease != null && isNewerVersion(appVersion, latestRelease.tagName)) {
                    preferencesRepository.setPendingChangelog(
                        version = latestRelease.tagName,
                        body = latestRelease.body.orEmpty(),
                    )
                    startupUpdateRelease = latestRelease
                }
            }

            SakuraBackHandler(
                enabled = txSheetRequest != null ||
                    subRoute != AppSubRoute.NONE ||
                    selectedDestination != SakuraDestination.HOME,
            ) {
                when {
                    subRoute == AppSubRoute.CATEGORIES && categoriesReturnToTxSheet -> {
                        categoriesReturnToTxSheet = false
                        subRoute = AppSubRoute.NONE
                    }
                    txSheetRequest != null && subRoute == AppSubRoute.NONE -> {
                        txSheetRequest = null
                        txSheetDraft = null
                    }
                    subRoute == AppSubRoute.CATEGORIES ||
                        subRoute == AppSubRoute.RESTORE_BACKUP ||
                        subRoute == AppSubRoute.ABOUT -> subRoute = AppSubRoute.SETTINGS
                    subRoute == AppSubRoute.SETTINGS -> subRoute = AppSubRoute.NONE
                    selectedDestination != SakuraDestination.HOME -> selectedDestination = SakuraDestination.HOME
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                AnimatedContent(
                    targetState = subRoute,
                    transitionSpec = {
                        val isForward = targetState.ordinal > initialState.ordinal
                        if (isForward) {
                            (
                                slideInHorizontally(
                                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                                    initialOffsetX = { it / 3 },
                                ) + fadeIn(tween(240))
                                ) togetherWith (
                                slideOutHorizontally(
                                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    targetOffsetX = { -it / 6 },
                                ) + fadeOut(tween(180))
                                )
                        } else {
                            (
                                slideInHorizontally(
                                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                                    initialOffsetX = { -it / 6 },
                                ) + fadeIn(tween(240))
                                ) togetherWith (
                                slideOutHorizontally(
                                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    targetOffsetX = { it / 3 },
                                ) + fadeOut(tween(180))
                                )
                        } using SizeTransform(clip = false)
                    },
                    label = "sub_route_transition",
                ) { currentSubRoute ->
                    when (currentSubRoute) {
                        AppSubRoute.SETTINGS -> {
                            SettingsScreen(
                                preferences = preferences,
                                isDarkMode = effectiveDarkMode,
                                onBackClick = { subRoute = AppSubRoute.NONE },
                                onUserNameChange = preferencesRepository::setUserName,
                                onThemeColorChange = preferencesRepository::setThemeColor,
                                onDarkModeChange = preferencesRepository::setDarkMode,
                                 onLanguageChange = dailyReminderCoordinator::setLanguage,
                                onOpenCategories = { subRoute = AppSubRoute.CATEGORIES },
                                onCurrencyChange = preferencesRepository::setCurrency,
                                onSummaryNumberFormatChange = preferencesRepository::setSummaryNumberFormat,
                                onNumberFormatChange = preferencesRepository::setNumberFormat,
                                 onReminderEnabledChange = dailyReminderCoordinator::setEnabled,
                                 onReminderTimeChange = dailyReminderCoordinator::setTime,
                                onOpenRestoreBackup = { subRoute = AppSubRoute.RESTORE_BACKUP },
                                onOpenAbout = { subRoute = AppSubRoute.ABOUT },
                            )
                        }

                        AppSubRoute.CATEGORIES -> {
                            CategoriesScreen(
                                categories = categories,
                                onBackClick = {
                                    if (categoriesReturnToTxSheet) {
                                        categoriesReturnToTxSheet = false
                                        subRoute = AppSubRoute.NONE
                                    } else {
                                        subRoute = AppSubRoute.SETTINGS
                                    }
                                },
                                onCreateCategory = categoryRepository::createCategory,
                                onUpdateCategory = categoryRepository::updateCategory,
                                onArchiveCategory = categoryRepository::archiveCategory,
                                onRestoreCategory = categoryRepository::restoreCategory,
                            )
                        }

                        AppSubRoute.RESTORE_BACKUP -> {
                            RestoreBackupScreen(
                                backupRepository = backupRepository,
                                backupFileController = backupFileController,
                                onRestoreCompleted = {
                                    preferencesRepository.reload()
                                    categoryRepository.reload()
                                    pocketRepository.reload()
                                    transactionRepository.reload()
                                    budgetRepository.reload()
                                    dailyReminderCoordinator.reconcile()
                                },
                                onBackClick = { subRoute = AppSubRoute.SETTINGS },
                            )
                        }

                        AppSubRoute.ABOUT -> {
                            AboutAppScreen(
                                appVersion = appVersion,
                                themeColor = preferences.themeColor,
                                isDarkMode = effectiveDarkMode,
                                appUpdateController = appUpdateController,
                                onBackClick = { subRoute = AppSubRoute.SETTINGS },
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
                                    val showFab = selectedDestination == SakuraDestination.HISTORY ||
                                        selectedDestination == SakuraDestination.BUDGETS ||
                                        selectedDestination == SakuraDestination.POCKETS
                                    AnimatedVisibility(
                                        visible = showFab,
                                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180)),
                                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f, animationSpec = tween(140)),
                                    ) {
                                        ExtendedFloatingActionButton(
                                            onClick = {
                                                when (selectedDestination) {
                                                    SakuraDestination.POCKETS -> showCreatePocketSheet = true
                                                    SakuraDestination.BUDGETS -> showAddBudgetSheet = true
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
                                                    text = when (selectedDestination) {
                                                        SakuraDestination.POCKETS -> strings.pocketsAddButton
                                                        SakuraDestination.BUDGETS -> strings.budgetsSheetAddTitle
                                                        else -> strings.actionRecord
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            },
                                        )
                                    }
                                },
                            ) { innerPadding ->
                                AnimatedContent(
                                    targetState = selectedDestination,
                                    transitionSpec = {
                                        (
                                            fadeIn(tween(200)) + scaleIn(
                                                initialScale = 0.98f,
                                                animationSpec = tween(200),
                                            )
                                            ) togetherWith fadeOut(tween(150)) using SizeTransform(clip = false)
                                    },
                                    label = "bottom_tab_transition",
                                ) { destination ->
                                    when (destination) {
                                        SakuraDestination.HOME -> {
                                            val today = remember(txMutationTick, budgetMutationTick) {
                                                SakuraDateTime.today()
                                            }
                                            val currentMonth = remember(today) {
                                                SimpleYearMonth(today.year, today.month)
                                            }
                                            val currentMonthBudgetSummary = remember(
                                                currentMonth,
                                                categories,
                                                preferences.currency,
                                                txMutationTick,
                                                budgetMutationTick,
                                            ) {
                                                val monthBudgets = budgetRepository.budgetsForMonth(currentMonth)
                                                val monthTransactions = transactionRepository.transactionsForMonth(
                                                    currentMonth.year,
                                                    currentMonth.month,
                                                )
                                                BudgetAggregator.summarizeMonth(
                                                    yearMonth = currentMonth,
                                                    budgets = monthBudgets,
                                                    monthTransactions = monthTransactions,
                                                    categories = categories,
                                                    primaryCurrency = preferences.currency,
                                                    today = today,
                                                )
                                            }
                                            HomeScreen(
                                                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                                userName = preferences.userName,
                                                pocketItems = pockets,
                                                recentTransactions = recentTransactions,
                                                primaryCurrency = preferences.currency,
                                                monthlyBudgetSummary = currentMonthBudgetSummary,
                                                isBalanceHidden = preferences.hideHomeBalance,
                                                homeBalanceMode = preferences.homeBalanceMode,
                                                onHomeBalanceModeChange = preferencesRepository::setHomeBalanceMode,
                                                onToggleBalanceVisibility = {
                                                    preferencesRepository.setHideHomeBalance(!preferences.hideHomeBalance)
                                                },
                                                onSettingsClick = { subRoute = AppSubRoute.SETTINGS },
                                                onQuickAddClick = {
                                                    txSheetRequest = TxSheetRequest(initialDate = SakuraDateTime.today())
                                                },
                                                onRemainingPlanClick = { selectedDestination = SakuraDestination.BUDGETS },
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
                                                onMoveBalanceClick = {
                                                    txSheetRequest = TxSheetRequest(
                                                        initialDate = SakuraDateTime.today(),
                                                        initialType = TransactionType.TRANSFER,
                                                        lockTransactionType = true,
                                                    )
                                                },
                                            )
                                        }

                                        SakuraDestination.BUDGETS -> {
                                            BudgetsScreen(
                                                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                                categories = categories,
                                                budgetsForMonth = budgetRepository::budgetsForMonth,
                                                latestBudgetMonthBefore = budgetRepository::latestBudgetMonthBefore,
                                                transactionsForMonth = transactionRepository::transactionsForMonth,
                                                budgetMutationTick = budgetMutationTick,
                                                txMutationTick = txMutationTick,
                                                primaryCurrency = preferences.currency,
                                                showAddSheet = showAddBudgetSheet,
                                                onDismissAddSheet = { showAddBudgetSheet = false },
                                                onUpsertBudget = budgetRepository::upsertBudget,
                                                onDeleteBudget = budgetRepository::deleteBudget,
                                                onCopyBudgetsFromMonth = budgetRepository::copyBudgetsFromMonth,
                                            )
                                        }

                                        SakuraDestination.ANALYTICS -> {
                                            AnalyticsScreen(
                                                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                                categories = categories,
                                                transactionsForMonth = transactionRepository::transactionsForMonth,
                                                transactionsInRange = transactionRepository::transactionsInDateRange,
                                                cycleStartDay = preferences.cycleStartDay,
                                                onCycleStartDayChange = preferencesRepository::setCycleStartDay,
                                                mutationTick = txMutationTick,
                                                primaryCurrency = preferences.currency,
                                                summaryNumberFormat = preferences.summaryNumberFormat,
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
                                                    text = destination.localizedLabel(),
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val activeTxSheet = txSheetRequest
                if (activeTxSheet != null && subRoute != AppSubRoute.CATEGORIES) {
                    RecordTransactionSheet(
                        categories = categories,
                        pockets = pockets,
                        primaryCurrency = preferences.currency,
                        exchangeRateClient = exchangeRateClient,
                        initialDate = activeTxSheet.initialDate,
                        initialType = activeTxSheet.initialType,
                        lockTransactionType = activeTxSheet.lockTransactionType,
                        editingTransaction = activeTxSheet.editing,
                        initialDraft = txSheetDraft,
                        onOpenManageCategories = { draft ->
                            txSheetDraft = draft
                            categoriesReturnToTxSheet = true
                            subRoute = AppSubRoute.CATEGORIES
                        },
                        onSuggestLabels = { type, query ->
                            transactionRepository.suggestLabelHistory(type, query)
                        },
                        onDismiss = {
                            txSheetRequest = null
                            txSheetDraft = null
                        },
                        onSave = { editingId, type, amount, pocketId, toPocketId, categoryId, occurredAt, note, convertedTargetAmount ->
                            txSheetDraft = null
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

                val pendingChangelog = startupChangelogBody
                val pendingUpdate = startupUpdateRelease
                if (subRoute == AppSubRoute.NONE && txSheetRequest == null) {
                    if (pendingChangelog != null) {
                        WhatsNewChangelogSheet(
                            version = appVersion,
                            changelogBody = pendingChangelog,
                            onAcknowledge = {
                                startupChangelogBody = null
                                preferencesRepository.setLastSeenAppVersion(appVersion)
                                preferencesRepository.clearPendingChangelog()
                            },
                        )
                    } else if (pendingUpdate != null) {
                        UpdateAvailableSheet(
                            currentVersion = appVersion,
                            release = pendingUpdate,
                            appUpdateController = appUpdateController,
                            onOpenReleasePage = { url -> uriHandler.openUri(url) },
                            onRemindLater = {
                                val nextReminder = SakuraDateTime.currentTimeMillis() + 24L * 60L * 60L * 1000L
                                preferencesRepository.setUpdateRemindAfterMillis(nextReminder)
                            },
                            onDismiss = {
                                startupUpdateRelease = null
                            },
                        )
                    }
                }
            }
        }
    }
}
