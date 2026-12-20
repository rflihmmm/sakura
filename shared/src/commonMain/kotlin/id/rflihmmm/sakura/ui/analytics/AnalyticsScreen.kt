package id.rflihmmm.sakura.ui.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.AnalyticsAggregator
import id.rflihmmm.sakura.data.AnalyticsCategoryBreakdown
import id.rflihmmm.sakura.data.AnalyticsDonutSlice
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.data.CycleDateRange
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.data.SimpleDate
import id.rflihmmm.sakura.data.SimpleYearMonth
import id.rflihmmm.sakura.data.SummaryNumberFormat
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.TransactionType
import id.rflihmmm.sakura.data.ValasMonthSummary
import id.rflihmmm.sakura.data.activeCycleMonth
import id.rflihmmm.sakura.data.cycleDateRange
import id.rflihmmm.sakura.data.normalizeCycleStartDay
import id.rflihmmm.sakura.i18n.SakuraStrings
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.CategoryIconBadge
import id.rflihmmm.sakura.ui.components.SakuraGroupedCard
import id.rflihmmm.sakura.ui.components.SakuraRowDivider
import id.rflihmmm.sakura.ui.components.resolveCategoryColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun AnalyticsScreen(
    modifier: Modifier = Modifier,
    categories: List<CategoryItem>,
    transactionsForMonth: (Int, Int) -> List<TransactionItem>,
    transactionsInRange: ((SimpleDate, SimpleDate) -> List<TransactionItem>)? = null,
    cycleStartDay: Int = 1,
    onCycleStartDayChange: (Int) -> Unit = {},
    mutationTick: Long,
    primaryCurrency: SakuraCurrency,
    summaryNumberFormat: SummaryNumberFormat,
) {
    val strings = sakuraStrings()
    val today = remember { SakuraDateTime.today() }
    val normalizedStartDay = remember(cycleStartDay) { normalizeCycleStartDay(cycleStartDay) }

    var selectedMonth by remember { mutableStateOf(activeCycleMonth(today, normalizedStartDay)) }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedSliceKey by remember { mutableStateOf<String?>(null) }
    var expandedCategoryId by remember { mutableStateOf<Long?>(null) }
    var showCycleSheet by remember { mutableStateOf(false) }

    LaunchedEffect(normalizedStartDay) {
        selectedMonth = activeCycleMonth(today, normalizedStartDay)
    }

    val previousMonth = remember(selectedMonth) { selectedMonth.plusMonths(-1) }
    val currentRange = remember(selectedMonth, normalizedStartDay) {
        cycleDateRange(selectedMonth, normalizedStartDay)
    }
    val previousRange = remember(previousMonth, normalizedStartDay) {
        cycleDateRange(previousMonth, normalizedStartDay)
    }

    val currentTransactions = remember(currentRange, normalizedStartDay, mutationTick) {
        if (normalizedStartDay == 1 || transactionsInRange == null) {
            transactionsForMonth(selectedMonth.year, selectedMonth.month)
        } else {
            transactionsInRange(currentRange.startDate, currentRange.endDate)
        }
    }
    val previousTransactions = remember(previousRange, normalizedStartDay, mutationTick) {
        if (normalizedStartDay == 1 || transactionsInRange == null) {
            transactionsForMonth(previousMonth.year, previousMonth.month)
        } else {
            transactionsInRange(previousRange.startDate, previousRange.endDate)
        }
    }

    val summary = remember(
        selectedMonth,
        normalizedStartDay,
        currentTransactions,
        previousTransactions,
        categories,
        primaryCurrency,
        strings.analyticsUncategorized,
        strings.analyticsOthers,
    ) {
        AnalyticsAggregator.summarizeMonth(
            yearMonth = selectedMonth,
            currentMonthTransactions = currentTransactions,
            previousMonthTransactions = previousTransactions,
            categories = categories,
            primaryCurrency = primaryCurrency,
            uncategorizedLabel = strings.analyticsUncategorized,
            othersLabel = strings.analyticsOthers,
            today = today,
            cycleStartDay = normalizedStartDay,
        )
    }

    LaunchedEffect(selectedMonth, selectedType, normalizedStartDay) {
        selectedSliceKey = null
        expandedCategoryId = null
    }

    val periodLabel = remember(selectedMonth, currentRange, normalizedStartDay, strings.activityMonthsShort) {
        if (normalizedStartDay == 1) {
            val monthName = strings.activityMonthsShort.getOrElse(selectedMonth.month - 1) {
                selectedMonth.month.toString()
            }
            "$monthName ${selectedMonth.year}"
        } else {
            formatCycleRangeLabel(currentRange, strings.activityMonthsShort)
        }
    }
    val prevPeriodLabel = remember(previousMonth, previousRange, normalizedStartDay, strings.activityMonthsShort) {
        if (normalizedStartDay == 1) {
            strings.activityMonthsShort.getOrElse(previousMonth.month - 1) {
                previousMonth.month.toString()
            }
        } else {
            formatCycleRangeLabel(previousRange, strings.activityMonthsShort)
        }
    }

    val activeSlices = summary.slicesFor(selectedType)
    val activeBreakdown = summary.breakdownFor(selectedType)
    val activeTotal = summary.totalFor(selectedType)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            AnalyticsTopHeader(
                title = strings.analyticsTitle,
                monthLabel = periodLabel,
                cycleButtonDescription = strings.cycle.startDayChip(normalizedStartDay),
                onPreviousMonth = { selectedMonth = selectedMonth.plusMonths(-1) },
                onNextMonth = { selectedMonth = selectedMonth.plusMonths(1) },
                onCycleChipClick = { showCycleSheet = true },
            )
        }

        item {
            AnalyticsSummaryCardsRow(
                income = summary.primaryIncome,
                expense = summary.primaryExpense,
                incomeDeltaPct = summary.incomeDeltaPct,
                expenseDeltaPct = summary.expenseDeltaPct,
                prevMonthShort = prevPeriodLabel,
                currencyCode = primaryCurrency.code,
                summaryFormat = summaryNumberFormat,
                strings = strings,
            )
        }

        if (summary.valasSummaries.isNotEmpty()) {
            item {
                ValasSummaryStrip(
                    summaries = summary.valasSummaries,
                    summaryFormat = summaryNumberFormat,
                    labelPrefix = strings.analyticsValasNotePrefix,
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    TransactionType.EXPENSE to strings.analyticsExpense,
                    TransactionType.INCOME to strings.analyticsIncome,
                )
                options.forEachIndexed { index, (type, label) ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size,
                        ),
                        label = {
                            Text(
                                text = label,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }

        item {
            AnalyticsDonutChartCard(
                title = if (selectedType == TransactionType.EXPENSE) {
                    strings.analyticsSpendingByCategory
                } else {
                    strings.analyticsIncomeByCategory
                },
                totalAmount = activeTotal,
                slices = activeSlices,
                selectedSliceKey = selectedSliceKey,
                onSliceSelected = { key ->
                    selectedSliceKey = if (selectedSliceKey == key) null else key
                },
                currencyCode = primaryCurrency.code,
                summaryFormat = summaryNumberFormat,
                strings = strings,
            )
        }

        if (activeBreakdown.isNotEmpty()) {
            item {
                Text(
                    text = if (selectedType == TransactionType.EXPENSE) {
                        strings.analyticsTopCategories
                    } else {
                        strings.analyticsTopIncomeCategories
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            item {
                SakuraGroupedCard {
                    activeBreakdown.forEachIndexed { index, item ->
                        val sliceKey = remember(item, activeSlices) {
                            val directKey = item.categoryId?.toString() ?: "uncategorized"
                            if (activeSlices.any { it.key == directKey }) {
                                directKey
                            } else if (activeSlices.any { it.isOthers }) {
                                "others"
                            } else {
                                null
                            }
                        }
                        val isHighlighted = sliceKey != null && selectedSliceKey == sliceKey
                        val isExpanded = item.categoryId != null && expandedCategoryId == item.categoryId

                        TopCategoryBreakdownRow(
                            item = item,
                            currencyCode = primaryCurrency.code,
                            isHighlighted = isHighlighted,
                            isExpanded = isExpanded,
                            onClick = {
                                if (sliceKey != null) {
                                    selectedSliceKey = if (selectedSliceKey == sliceKey) null else sliceKey
                                }
                                if (item.categoryId != null && item.subCategories.isNotEmpty()) {
                                    expandedCategoryId = if (expandedCategoryId == item.categoryId) {
                                        null
                                    } else {
                                        item.categoryId
                                    }
                                }
                            },
                        )
                        if (index < activeBreakdown.lastIndex) {
                            SakuraRowDivider()
                        }
                    }
                }
            }
        }
    }

    if (showCycleSheet) {
        CycleStartDaySheet(
            initialDay = normalizedStartDay,
            onDismiss = { showCycleSheet = false },
            onApply = { day ->
                onCycleStartDayChange(day)
                showCycleSheet = false
            },
        )
    }
}

private fun formatCycleRangeLabel(
    range: CycleDateRange,
    monthsShort: List<String>,
): String {
    val startMonth = monthsShort.getOrElse(range.startDate.month - 1) {
        range.startDate.month.toString()
    }
    val endMonth = monthsShort.getOrElse(range.endDate.month - 1) {
        range.endDate.month.toString()
    }
    return if (range.startDate.year == range.endDate.year) {
        "${range.startDate.day} $startMonth – ${range.endDate.day} $endMonth"
    } else {
        val shortEndYear = (range.endDate.year % 100).toString().padStart(2, '0')
        "${range.startDate.day} $startMonth – ${range.endDate.day} $endMonth '$shortEndYear"
    }
}

@Composable
private fun AnalyticsTopHeader(
    title: String,
    monthLabel: String,
    cycleButtonDescription: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCycleChipClick: () -> Unit,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                        maxLines = 1,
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

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(
                        onClickLabel = cycleButtonDescription,
                        onClick = onCycleChipClick,
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaterialSymbol.Outlined.Rounded(
                        icon = MaterialSymbols.CALENDAR_MONTH,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 18.dp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CycleStartDaySheet(
    initialDay: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit,
) {
    val strings = sakuraStrings()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDay by remember(initialDay) { mutableStateOf(normalizeCycleStartDay(initialDay)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = strings.cycle.sheetTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.cycle.sheetSubtitle,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..31).chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        week.forEach { day ->
                            val isSelected = selectedDay == day
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedDay = day },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = day.toString(),
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Text(
                text = strings.cycle.shortMonthHint,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = { onApply(selectedDay) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = strings.cycle.applyAction,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AnalyticsSummaryCardsRow(
    income: Long,
    expense: Long,
    incomeDeltaPct: Int,
    expenseDeltaPct: Int,
    prevMonthShort: String,
    currencyCode: String,
    summaryFormat: SummaryNumberFormat,
    strings: SakuraStrings,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val numberFormat = LocalNumberFormatStyle.current
        val incomeFormatted = SakuraCurrencyFormatter.formatSummary(income, currencyCode, summaryFormat, numberFormat)
        val incomeDisplay = if (income > 0L) "+$incomeFormatted" else incomeFormatted
        val incomeDeltaColor = when {
            incomeDeltaPct > 0 -> MaterialTheme.colorScheme.tertiary
            incomeDeltaPct < 0 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        SummaryMetricCard(
            modifier = Modifier.weight(1f),
            label = strings.analyticsIncome,
            value = incomeDisplay,
            deltaPct = incomeDeltaPct,
            prevMonthShort = prevMonthShort,
            vsPrefix = strings.analyticsVsPrefix,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            deltaColor = incomeDeltaColor,
        )

        val expenseFormatted = SakuraCurrencyFormatter.formatSummary(expense, currencyCode, summaryFormat, numberFormat)
        val expenseDisplay = if (expense > 0L) "-$expenseFormatted" else expenseFormatted
        val expenseDeltaColor = when {
            expenseDeltaPct < 0 -> MaterialTheme.colorScheme.tertiary
            expenseDeltaPct > 0 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        SummaryMetricCard(
            modifier = Modifier.weight(1f),
            label = strings.analyticsExpense,
            value = expenseDisplay,
            deltaPct = expenseDeltaPct,
            prevMonthShort = prevMonthShort,
            vsPrefix = strings.analyticsVsPrefix,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            deltaColor = expenseDeltaColor,
        )
    }
}

@Composable
private fun SummaryMetricCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    deltaPct: Int,
    prevMonthShort: String,
    vsPrefix: String,
    containerColor: Color,
    contentColor: Color,
    deltaColor: Color,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor.copy(alpha = 0.85f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sign = if (deltaPct > 0) "+" else ""
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Text(
                    text = "$sign$deltaPct% $vsPrefix $prevMonthShort",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = deltaColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ValasSummaryStrip(
    summaries: List<ValasMonthSummary>,
    summaryFormat: SummaryNumberFormat,
    labelPrefix: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$labelPrefix:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        val numberFormat = LocalNumberFormatStyle.current
        summaries.forEach { item ->
            val parts = buildList {
                if (item.income > 0L) {
                    add("+${SakuraCurrencyFormatter.formatSummary(item.income, item.currencyCode, summaryFormat, numberFormat)}")
                }
                if (item.expense > 0L) {
                    add("-${SakuraCurrencyFormatter.formatSummary(item.expense, item.currencyCode, summaryFormat, numberFormat)}")
                }
            }.joinToString(" · ")

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "${item.currencyCode}: $parts",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun AnalyticsDonutChartCard(
    title: String,
    totalAmount: Long,
    slices: List<AnalyticsDonutSlice>,
    selectedSliceKey: String?,
    onSliceSelected: (String) -> Unit,
    currencyCode: String,
    summaryFormat: SummaryNumberFormat,
    strings: SakuraStrings,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (slices.isEmpty() || totalAmount <= 0L) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.DONUT_LARGE,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 26.dp,
                            )
                        }
                    }
                    Text(
                        text = strings.analyticsEmptyTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.analyticsEmptySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val selectedSlice = slices.firstOrNull { it.key == selectedSliceKey }
                val centerLabel = selectedSlice?.label ?: strings.analyticsTotalLabel
                val numberFormat = LocalNumberFormatStyle.current
                val centerValue = SakuraCurrencyFormatter.formatSummary(
                    amount = selectedSlice?.amount ?: totalAmount,
                    currencyCode = currencyCode,
                    summaryFormat = summaryFormat,
                    numberFormat = numberFormat,
                )
                val centerSub = selectedSlice?.let { "${it.percentage}%" }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    InteractiveM3DonutChart(
                        slices = slices,
                        totalAmount = totalAmount,
                        selectedSliceKey = selectedSliceKey,
                        onSliceSelected = onSliceSelected,
                        centerLabel = centerLabel,
                        centerValue = centerValue,
                        centerSub = centerSub,
                        modifier = Modifier.size(152.dp),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        slices.forEach { slice ->
                            val sliceColor = resolveCategoryColors(slice.colorToken).accentColor
                            val isSelected = selectedSliceKey == slice.key
                            val alpha = if (selectedSliceKey == null || isSelected) 1f else 0.45f

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable { onSliceSelected(slice.key) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(sliceColor.copy(alpha = alpha)),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${slice.percentage}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                                )
                            }
                        }

                        SakuraRowDivider(modifier = Modifier.padding(vertical = 2.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.analyticsTotalLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = SakuraCurrencyFormatter.formatSummary(
                                    totalAmount,
                                    currencyCode,
                                    summaryFormat,
                                    numberFormat,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Text(
                    text = strings.analyticsTapSliceHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InteractiveM3DonutChart(
    slices: List<AnalyticsDonutSlice>,
    totalAmount: Long,
    selectedSliceKey: String?,
    onSliceSelected: (String) -> Unit,
    centerLabel: String,
    centerValue: String,
    centerSub: String?,
    modifier: Modifier = Modifier,
) {
    val sliceColors = slices.map { resolveCategoryColors(it.colorToken).accentColor }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val gapDegrees = if (slices.size > 1) 6f else 0f
    val totalGap = gapDegrees * slices.size
    val usableDegrees = (360f - totalGap).coerceAtLeast(1f)

    val sliceAngles = remember(slices, totalAmount, usableDegrees, gapDegrees) {
        var cursor = -90f
        slices.map { slice ->
            val sweep = ((slice.amount.toDouble() / totalAmount.toDouble()) * usableDegrees).toFloat()
                .coerceAtLeast(2f)
            val start = cursor
            cursor += sweep + gapDegrees
            Triple(slice.key, start, sweep)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 450),
        label = "donut_reveal",
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val strokeWidths = slices.map { slice ->
            val target = if (selectedSliceKey == slice.key) 26.dp else 20.dp
            animateDpAsState(targetValue = target, animationSpec = tween(200), label = "slice_width").value
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sliceAngles) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val outerR = minOf(cx, cy)
                        val innerR = outerR * 0.48f
                        if (dist in innerR..outerR) {
                            var deg = (atan2(dy, dx) * 180.0 / PI).toFloat()
                            if (deg < -90f) deg += 360f
                            val hit = sliceAngles.firstOrNull { (_, start, sweep) ->
                                deg >= start && deg <= start + sweep
                            }
                            if (hit != null) {
                                onSliceSelected(hit.first)
                            }
                        }
                    }
                },
        ) {
            val baseStrokePx = 20.dp.toPx()
            val inset = baseStrokePx * 0.7f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStrokePx, cap = StrokeCap.Round),
            )

            sliceAngles.forEachIndexed { index, (key, start, sweep) ->
                val isSelected = selectedSliceKey == key
                val alpha = if (selectedSliceKey == null || isSelected) 1f else 0.30f
                val strokePx = strokeWidths[index].toPx()

                drawArc(
                    color = sliceColors[index].copy(alpha = alpha),
                    startAngle = start,
                    sweepAngle = sweep * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (centerSub != null) {
                Text(
                    text = centerSub,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun TopCategoryBreakdownRow(
    item: AnalyticsCategoryBreakdown,
    currencyCode: String,
    isHighlighted: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val palette = resolveCategoryColors(item.colorToken)
    val animatedProgress by animateFloatAsState(
        targetValue = (item.percentage / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "cat_progress",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isHighlighted) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBadge(
                iconKey = item.iconKey,
                colorToken = item.colorToken,
                size = 38.dp,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.percentage}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentColor,
                )
            }
            val numberFormat = LocalNumberFormatStyle.current
            Text(
                text = SakuraCurrencyFormatter.format(item.amount, currencyCode, numberFormat),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (item.subCategories.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                MaterialSymbol.Outlined.Rounded(
                    icon = if (isExpanded) {
                        MaterialSymbols.KEYBOARD_ARROW_UP
                    } else {
                        MaterialSymbols.KEYBOARD_ARROW_DOWN
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 20.dp,
                )
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = palette.accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
        )

        AnimatedVisibility(
            visible = isExpanded && item.subCategories.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 50.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item.subCategories.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accentColor.copy(alpha = 0.7f)),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = sub.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            text = SakuraCurrencyFormatter.format(sub.amount, currencyCode, LocalNumberFormatStyle.current),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
