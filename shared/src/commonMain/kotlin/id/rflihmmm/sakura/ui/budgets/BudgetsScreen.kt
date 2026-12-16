package id.rflihmmm.sakura.ui.budgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.BudgetAggregator
import id.rflihmmm.sakura.data.BudgetCategoryProgress
import id.rflihmmm.sakura.data.BudgetHealthStatus
import id.rflihmmm.sakura.data.BudgetMutationResult
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.data.CategoryType
import id.rflihmmm.sakura.data.MonthlyBudgetSummary
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.ui.components.NominalVisualTransformation
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.data.SimpleYearMonth
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.buildCategoryGroups
import id.rflihmmm.sakura.i18n.SakuraStrings
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.CategoryIconBadge
import id.rflihmmm.sakura.ui.components.SakuraRowDivider
import id.rflihmmm.sakura.ui.components.resolveCategoryColors
import kotlin.math.abs

@Composable
fun BudgetsScreen(
    modifier: Modifier = Modifier,
    categories: List<CategoryItem>,
    budgetsForMonth: (SimpleYearMonth) -> List<id.rflihmmm.sakura.data.BudgetEntry>,
    latestBudgetMonthBefore: (SimpleYearMonth) -> SimpleYearMonth?,
    transactionsForMonth: (Int, Int) -> List<TransactionItem>,
    budgetMutationTick: Long,
    txMutationTick: Long,
    primaryCurrency: SakuraCurrency,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onUpsertBudget: (categoryId: Long, month: SimpleYearMonth, limitAmount: Long, alertThresholdPct: Int) -> BudgetMutationResult,
    onDeleteBudget: (categoryId: Long, month: SimpleYearMonth) -> BudgetMutationResult,
    onCopyBudgetsFromMonth: (sourceMonth: SimpleYearMonth, targetMonth: SimpleYearMonth) -> Int,
) {
    val strings = sakuraStrings()
    val today = remember { SakuraDateTime.today() }
    var selectedMonth by remember { mutableStateOf(SimpleYearMonth(today.year, today.month)) }

    var editingItem by remember { mutableStateOf<BudgetCategoryProgress?>(null) }

    val monthBudgets = remember(selectedMonth, budgetMutationTick) {
        budgetsForMonth(selectedMonth)
    }
    val monthTransactions = remember(selectedMonth, txMutationTick) {
        transactionsForMonth(selectedMonth.year, selectedMonth.month)
    }
    val latestPrevMonth = remember(selectedMonth, budgetMutationTick) {
        if (monthBudgets.isEmpty()) latestBudgetMonthBefore(selectedMonth) else null
    }

    val summary = remember(selectedMonth, monthBudgets, monthTransactions, categories, primaryCurrency, today) {
        BudgetAggregator.summarizeMonth(
            yearMonth = selectedMonth,
            budgets = monthBudgets,
            monthTransactions = monthTransactions,
            categories = categories,
            primaryCurrency = primaryCurrency,
            today = today,
        )
    }

    val expenseParentCategories = remember(categories) {
        buildCategoryGroups(categories, CategoryType.EXPENSE, includeArchived = false).map { it.parent }
    }
    val budgetedCategoryIds = remember(monthBudgets) {
        monthBudgets.map { it.categoryId }.toSet()
    }
    val availableCategoriesToAdd = remember(expenseParentCategories, budgetedCategoryIds) {
        expenseParentCategories.filter { it.id !in budgetedCategoryIds }
    }

    val monthLabel = remember(selectedMonth, strings.activityMonthsShort) {
        val monthName = strings.activityMonthsShort.getOrElse(selectedMonth.month - 1) {
            selectedMonth.month.toString()
        }
        "$monthName ${selectedMonth.year}"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BudgetsTopHeader(
                title = strings.budgetsTitle,
                monthLabel = monthLabel,
                onPreviousMonth = { selectedMonth = selectedMonth.plusMonths(-1) },
                onNextMonth = { selectedMonth = selectedMonth.plusMonths(1) },
            )
        }

        if (summary.items.isNotEmpty()) {
            item {
                BudgetSummaryCard(
                    summary = summary,
                    currencyCode = primaryCurrency.code,
                    strings = strings,
                )
            }
        }

        item {
            Text(
                text = strings.budgetsByCategory,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (summary.items.isEmpty()) {
            item {
                BudgetsEmptyStateCard(
                    strings = strings,
                    prevMonth = latestPrevMonth,
                    onCopyFromPrev = { prev ->
                        onCopyBudgetsFromMonth(prev, selectedMonth)
                    },
                )
            }
        } else {
            items(summary.items, key = { it.entry.categoryId }) { item ->
                BudgetCategoryCard(
                    item = item,
                    currencyCode = primaryCurrency.code,
                    onClick = { editingItem = item },
                )
            }
        }
    }

    if (showAddSheet) {
        AddBudgetSheet(
            availableCategories = availableCategoriesToAdd,
            currencyCode = primaryCurrency.code,
            strings = strings,
            onDismiss = onDismissAddSheet,
            onSave = { categoryId, limit, threshold ->
                val result = onUpsertBudget(categoryId, selectedMonth, limit, threshold)
                if (result is BudgetMutationResult.Success) {
                    onDismissAddSheet()
                }
            },
        )
    }

    val activeEdit = editingItem
    if (activeEdit != null) {
        EditBudgetSheet(
            item = activeEdit,
            currencyCode = primaryCurrency.code,
            strings = strings,
            onDismiss = { editingItem = null },
            onSave = { limit, threshold ->
                val result = onUpsertBudget(activeEdit.entry.categoryId, selectedMonth, limit, threshold)
                if (result is BudgetMutationResult.Success) {
                    editingItem = null
                }
            },
            onDelete = {
                onDeleteBudget(activeEdit.entry.categoryId, selectedMonth)
                editingItem = null
            },
        )
    }
}

@Composable
private fun BudgetsTopHeader(
    title: String,
    monthLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.size(30.dp),
                ) {
                    MaterialSymbol.Outlined.Rounded(
                        icon = MaterialSymbols.CHEVRON_LEFT,
                        tint = LocalContentColor.current,
                        size = 18.dp,
                    )
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.size(30.dp),
                ) {
                    MaterialSymbol.Outlined.Rounded(
                        icon = MaterialSymbols.CHEVRON_RIGHT,
                        tint = LocalContentColor.current,
                        size = 18.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetSummaryCard(
    summary: MonthlyBudgetSummary,
    currencyCode: String,
    strings: SakuraStrings,
) {
    val statusColors = budgetStatusColors(summary.overallStatus)
    val animatedProgress by animateFloatAsState(
        targetValue = (summary.overallPercentage / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "budget_summary_progress",
    )

    val badgeContainer = if (summary.overallStatus == BudgetHealthStatus.SAFE) {
        MaterialTheme.colorScheme.primary
    } else {
        statusColors.pillContainer
    }
    val badgeContent = if (summary.overallStatus == BudgetHealthStatus.SAFE) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        statusColors.pillContent
    }
    val barColor = if (summary.overallStatus == BudgetHealthStatus.SAFE) {
        MaterialTheme.colorScheme.primary
    } else {
        statusColors.indicator
    }

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        ),
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.budgetsSpentThisMonth,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = badgeContainer,
                        contentColor = badgeContent,
                    ) {
                        Text(
                            text = "${summary.overallPercentage}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                val numberFormat = LocalNumberFormatStyle.current
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = SakuraCurrencyFormatter.format(summary.totalSpent, currencyCode, numberFormat),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = strings.budgetsOfLimit(
                            SakuraCurrencyFormatter.format(summary.totalLimit, currencyCode, numberFormat),
                            summary.overallPercentage,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    strokeCap = StrokeCap.Round,
                )

                val noteText = if (summary.remainingAmount >= 0L) {
                    strings.budgetsRemainingSafe(
                        SakuraCurrencyFormatter.format(summary.remainingAmount, currencyCode, numberFormat),
                        summary.remainingDaysInMonth,
                    )
                } else {
                    strings.budgetsOverLimitNote(
                        SakuraCurrencyFormatter.format(abs(summary.remainingAmount), currencyCode, numberFormat),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Text(
                        text = noteText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (summary.remainingAmount >= 0L) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetsEmptyStateCard(
    strings: SakuraStrings,
    prevMonth: SimpleYearMonth?,
    onCopyFromPrev: (SimpleYearMonth) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.SAVINGS,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 26.dp,
                    )
                }
            }

            Text(
                text = strings.budgetsEmptyTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = strings.budgetsEmptySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (prevMonth != null) {
                Spacer(modifier = Modifier.height(4.dp))
                val prevMonthName = strings.activityMonthsShort.getOrElse(prevMonth.month - 1) {
                    prevMonth.month.toString()
                }
                FilledTonalButton(
                    onClick = { onCopyFromPrev(prevMonth) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.budgetsCopyFromPrev("$prevMonthName ${prevMonth.year}"),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetCategoryCard(
    item: BudgetCategoryProgress,
    currencyCode: String,
    onClick: () -> Unit,
) {
    val palette = resolveCategoryColors(item.entry.categoryColorToken)
    val statusColors = budgetStatusColors(item.status)
    val animatedProgress by animateFloatAsState(
        targetValue = (item.percentage / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "budget_item_progress",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIconBadge(
                    iconKey = item.entry.categoryIcon,
                    colorToken = item.entry.categoryColorToken,
                    size = 38.dp,
                    iconSize = 20.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entry.categoryName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val numberFormat = LocalNumberFormatStyle.current
                    Text(
                        text = "${SakuraCurrencyFormatter.format(item.spentAmount, currencyCode, numberFormat)} / ${
                            SakuraCurrencyFormatter.format(item.entry.limitAmount, currencyCode, numberFormat)
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = statusColors.pillContainer,
                ) {
                    Text(
                        text = "${item.percentage}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColors.pillContent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (item.status == BudgetHealthStatus.SAFE) palette.accentColor else statusColors.indicator,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

private data class BudgetStatusPalette(
    val pillContainer: Color,
    val pillContent: Color,
    val indicator: Color,
)

@Composable
private fun budgetStatusColors(status: BudgetHealthStatus): BudgetStatusPalette {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    return when (status) {
        BudgetHealthStatus.SAFE -> BudgetStatusPalette(
            pillContainer = scheme.tertiaryContainer,
            pillContent = scheme.onTertiaryContainer,
            indicator = scheme.tertiary,
        )
        BudgetHealthStatus.WARNING -> if (isDark) {
            BudgetStatusPalette(
                pillContainer = Color(0xFF4D3400),
                pillContent = Color(0xFFFFD580),
                indicator = Color(0xFFFFB74D),
            )
        } else {
            BudgetStatusPalette(
                pillContainer = Color(0xFFFFEFC7),
                pillContent = Color(0xFF7A4F00),
                indicator = Color(0xFFD98200),
            )
        }
        BudgetHealthStatus.OVER_BUDGET -> BudgetStatusPalette(
            pillContainer = scheme.errorContainer,
            pillContent = scheme.onErrorContainer,
            indicator = scheme.error,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBudgetSheet(
    availableCategories: List<CategoryItem>,
    currencyCode: String,
    strings: SakuraStrings,
    onDismiss: () -> Unit,
    onSave: (categoryId: Long, limitAmount: Long, thresholdPct: Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategoryId by remember(availableCategories) {
        mutableStateOf(availableCategories.firstOrNull()?.id)
    }
    var limitInput by remember { mutableStateOf("") }
    var thresholdPct by remember { mutableStateOf(85) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = strings.budgetsSheetAddTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (availableCategories.isEmpty()) {
                Text(
                    text = strings.budgetsAllCategoriesBudgeted,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Text(
                    text = strings.budgetsSelectCategory,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = cat.id
                                errorMessage = null
                            },
                            shape = CircleShape,
                            label = { Text(cat.name) },
                        )
                    }
                }

                val numberFormat = LocalNumberFormatStyle.current
                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { raw ->
                        limitInput = SakuraCurrencyFormatter.normalizeNominalInput(
                            previousCanonical = limitInput,
                            newRaw = raw,
                            currencyCode = currencyCode,
                            numberFormat = numberFormat,
                        )
                        errorMessage = null
                    },
                    label = { Text("${strings.budgetsLimitAmountLabel} ($currencyCode)") },
                    singleLine = true,
                    visualTransformation = NominalVisualTransformation(numberFormat),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (SakuraCurrencyFormatter.supportsDecimals(currencyCode)) {
                            KeyboardType.Decimal
                        } else {
                            KeyboardType.Number
                        },
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                ThresholdSelectorRow(
                    label = strings.budgetsThresholdLabel,
                    selectedPct = thresholdPct,
                    onSelectPct = { thresholdPct = it },
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        val catId = selectedCategoryId
                        val limit = SakuraCurrencyFormatter.parseNominalInputToMinorUnits(limitInput, currencyCode) ?: 0L
                        when {
                            catId == null -> errorMessage = strings.budgetsErrorSelectCategory
                            limit <= 0L -> errorMessage = strings.budgetsErrorInvalidLimit
                            else -> onSave(catId, limit, thresholdPct)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.budgetsSaveAction, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBudgetSheet(
    item: BudgetCategoryProgress,
    currencyCode: String,
    strings: SakuraStrings,
    onDismiss: () -> Unit,
    onSave: (limitAmount: Long, thresholdPct: Int) -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val numberFormat = LocalNumberFormatStyle.current
    var limitInput by remember(item) {
        mutableStateOf(SakuraCurrencyFormatter.formatMinorUnitsForInput(item.entry.limitAmount, currencyCode))
    }
    var thresholdPct by remember(item) { mutableStateOf(item.entry.alertThresholdPct) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIconBadge(
                    iconKey = item.entry.categoryIcon,
                    colorToken = item.entry.categoryColorToken,
                    size = 40.dp,
                    iconSize = 22.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entry.categoryName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${SakuraCurrencyFormatter.format(item.spentAmount, currencyCode, numberFormat)} / ${
                            SakuraCurrencyFormatter.format(item.entry.limitAmount, currencyCode, numberFormat)
                        } (${item.percentage}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (item.subCategories.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.budgetsSubCategoryBreakdown,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SakuraRowDivider()
                        item.subCategories.forEach { sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = sub.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${sub.percentage}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Text(
                                    text = SakuraCurrencyFormatter.format(sub.amount, currencyCode, numberFormat),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = limitInput,
                onValueChange = { raw ->
                    limitInput = SakuraCurrencyFormatter.normalizeNominalInput(
                        previousCanonical = limitInput,
                        newRaw = raw,
                        currencyCode = currencyCode,
                        numberFormat = numberFormat,
                    )
                    errorMessage = null
                },
                label = { Text("${strings.budgetsLimitAmountLabel} ($currencyCode)") },
                singleLine = true,
                visualTransformation = NominalVisualTransformation(numberFormat),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (SakuraCurrencyFormatter.supportsDecimals(currencyCode)) {
                        KeyboardType.Decimal
                    } else {
                        KeyboardType.Number
                    },
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            ThresholdSelectorRow(
                label = strings.budgetsThresholdLabel,
                selectedPct = thresholdPct,
                onSelectPct = { thresholdPct = it },
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = strings.budgetsDeleteAction,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Button(
                    onClick = {
                        val limit = SakuraCurrencyFormatter.parseNominalInputToMinorUnits(limitInput, currencyCode) ?: 0L
                        if (limit <= 0L) {
                            errorMessage = strings.budgetsErrorInvalidLimit
                        } else {
                            onSave(limit, thresholdPct)
                        }
                    },
                    modifier = Modifier.weight(2f),
                ) {
                    Text(strings.budgetsSaveAction, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ThresholdSelectorRow(
    label: String,
    selectedPct: Int,
    onSelectPct: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(75, 80, 85, 90).forEach { pct ->
                FilterChip(
                    selected = selectedPct == pct,
                    onClick = { onSelectPct(pct) },
                    shape = CircleShape,
                    label = { Text("$pct%") },
                )
            }
        }
    }
}
