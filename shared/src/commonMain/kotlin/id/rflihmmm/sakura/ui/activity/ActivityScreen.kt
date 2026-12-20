package id.rflihmmm.sakura.ui.activity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.ActivityFilter
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.data.PocketItem
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.data.SimpleDate
import id.rflihmmm.sakura.data.SimpleYearMonth
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.TransactionType
import id.rflihmmm.sakura.data.applyActivityFilter
import id.rflihmmm.sakura.data.daysInMonth
import id.rflihmmm.sakura.i18n.SakuraStrings
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.ActivityFilterSheet
import id.rflihmmm.sakura.ui.components.SakuraPillBadge
import id.rflihmmm.sakura.ui.components.TransactionRowCard
import id.rflihmmm.sakura.ui.components.formatSimpleDateDayMonth
import id.rflihmmm.sakura.ui.components.formatSimpleDateShort
import kotlinx.coroutines.launch

private const val PAGER_CENTER_INDEX = 1200
private const val PAGER_TOTAL_MONTHS = 2401

@Composable
fun ActivityScreen(
    selectedDate: SimpleDate,
    onSelectedDateChange: (SimpleDate) -> Unit,
    categories: List<CategoryItem>,
    pockets: List<PocketItem>,
    transactionsForMonth: (year: Int, month: Int) -> List<TransactionItem>,
    transactionsInDateRange: (dateFrom: SimpleDate?, dateTo: SimpleDate?) -> List<TransactionItem>,
    mutationTick: Long,
    primaryCurrency: SakuraCurrency,
    onTransactionClick: (TransactionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val today = remember { SakuraDateTime.today() }
    val todayMonth = remember(today) { SimpleYearMonth(today.year, today.month) }

    val pagerState = rememberPagerState(
        initialPage = PAGER_CENTER_INDEX + todayMonth.monthsUntil(
            SimpleYearMonth(selectedDate.year, selectedDate.month),
        ),
        pageCount = { PAGER_TOTAL_MONTHS },
    )
    val coroutineScope = rememberCoroutineScope()

    val displayedMonth = remember(pagerState.currentPage, todayMonth) {
        todayMonth.plusMonths(pagerState.currentPage - PAGER_CENTER_INDEX)
    }

    // Update selectedDate whenever the user swipes or taps to a different month
    LaunchedEffect(displayedMonth) {
        if (selectedDate.year != displayedMonth.year || selectedDate.month != displayedMonth.month) {
            val nextSelected = if (displayedMonth == todayMonth) {
                today
            } else {
                SimpleDate(displayedMonth.year, displayedMonth.month, 1)
            }
            onSelectedDateChange(nextSelected)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ActivityFilter()) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var isSearchFocused by remember { mutableStateOf(false) }
    var wasImeVisibleWhileFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isSearchFocused, isImeVisible, searchQuery) {
        if (!isSearchFocused) {
            wasImeVisibleWhileFocused = false
        } else if (isImeVisible) {
            wasImeVisibleWhileFocused = true
        } else if (wasImeVisibleWhileFocused) {
            wasImeVisibleWhileFocused = false
            if (searchQuery.isBlank()) {
                focusManager.clearFocus()
            }
        }
    }

    val isCalendarVisible = !isSearchFocused && searchQuery.isBlank()

    val baseTransactions = remember(displayedMonth, activeFilter.dateFrom, activeFilter.dateTo, mutationTick) {
        if (activeFilter.hasDateRange) {
            transactionsInDateRange(activeFilter.dateFrom, activeFilter.dateTo)
        } else {
            transactionsForMonth(displayedMonth.year, displayedMonth.month)
        }
    }

    val filteredTransactions = remember(baseTransactions, activeFilter, categories, searchQuery) {
        applyActivityFilter(
            transactions = baseTransactions,
            filter = activeFilter,
            categories = categories,
            searchQuery = searchQuery,
        )
    }

    val txByDate = remember(filteredTransactions) {
        filteredTransactions.groupBy { SakuraDateTime.epochMillisToLocalDate(it.occurredAt) }
    }

    val selectedDayTransactions = txByDate[selectedDate].orEmpty()
    val sortedAllDates = remember(txByDate) { txByDate.keys.sortedDescending() }
    val otherDates = remember(sortedAllDates, selectedDate) {
        sortedAllDates.filter { it != selectedDate }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "top_bar_and_calendar") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.activityTitle,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    MonthPillNavigator(
                        yearMonth = displayedMonth,
                        strings = strings,
                        onPrevious = {
                            coroutineScope.launch {
                                if (pagerState.currentPage > 0) {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        onNext = {
                            coroutineScope.launch {
                                if (pagerState.currentPage < PAGER_TOTAL_MONTHS - 1) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                    )
                }

                AnimatedVisibility(
                    visible = isCalendarVisible,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = tween(durationMillis = 260),
                    ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = tween(durationMillis = 240),
                    ) + fadeOut(animationSpec = tween(durationMillis = 180)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Text(
                                    text = strings.activityCalendarTitle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Weekday headers (Mon..Sun)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                    ) {
                                        strings.activityWeekdays.forEachIndexed { index, dayName ->
                                            val isWeekend = index >= 5
                                            Text(
                                                text = dayName,
                                                fontSize = 11.sp,
                                                fontWeight = if (isWeekend) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isWeekend) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { pageIndex ->
                                    val pageMonth = todayMonth.plusMonths(pageIndex - PAGER_CENTER_INDEX)
                                    val pageTransactions = remember(pageMonth, mutationTick) {
                                        transactionsForMonth(pageMonth.year, pageMonth.month)
                                    }
                                    val pageByDate = remember(pageTransactions) {
                                        pageTransactions.groupBy { SakuraDateTime.epochMillisToLocalDate(it.occurredAt) }
                                    }

                                    CalendarMonthGrid(
                                        yearMonth = pageMonth,
                                        today = today,
                                        selectedDate = selectedDate,
                                        transactionsByDate = pageByDate,
                                        onSelectDate = onSelectedDateChange,
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                SelectedDaySummaryBar(
                                    selectedDate = selectedDate,
                                    dayTransactions = selectedDayTransactions,
                                    primaryCurrency = primaryCurrency,
                                    strings = strings,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "search_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActivitySearchBar(
                    query = searchQuery,
                    onQueryChange = { newQuery ->
                        searchQuery = newQuery
                        if (newQuery.isBlank() && !isImeVisible) {
                            focusManager.clearFocus()
                        }
                    },
                    onFocusChange = { isSearchFocused = it },
                    placeholder = strings.activitySearchPlaceholder,
                    modifier = Modifier.weight(1f),
                )
                FilterIconButton(
                    hasActiveFilter = activeFilter.isActive,
                    onClick = { showFilterSheet = true },
                )
            }
        }

        if (activeFilter.isActive) {
            item(key = "filter_active_banner") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SakuraPillBadge(
                        text = "${strings.filterActiveLabel} (${filteredTransactions.size})",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { showFilterSheet = true },
                    )
                    Text(
                        text = strings.filterReset,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { activeFilter = ActivityFilter() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (sortedAllDates.isEmpty()) {
                item(key = "filter_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.filterNoResults,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }
            } else {
                sortedAllDates.forEach { date ->
                    val dayItems = txByDate[date].orEmpty()
                    item(key = "flt_hdr_${date.year}_${date.month}_${date.day}") {
                        Text(
                            text = formatSimpleDateShort(date, strings),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(dayItems, key = { "flt_tx_${it.id}" }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            primaryCurrency = primaryCurrency,
                            strings = strings,
                            onClick = { onTransactionClick(tx) },
                        )
                    }
                }
            }
        } else {
            // Selected Date Section — ALWAYS pinned at the top of the transaction list
            item(key = "selected_header") {
                val dateTitle = "${formatSimpleDateShort(selectedDate, strings)} (${strings.activitySelectedSuffix})"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dateTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (selectedDate == today) {
                        SakuraPillBadge(
                            text = strings.activityTodaySuffix,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (selectedDayTransactions.isEmpty()) {
                item(key = "selected_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.activityNoTxOnSelected,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }
            } else {
                items(selectedDayTransactions, key = { "sel_tx_${it.id}" }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        primaryCurrency = primaryCurrency,
                        strings = strings,
                        onClick = { onTransactionClick(tx) },
                    )
                }
            }

            // Remaining dates in the month
            if (otherDates.isNotEmpty()) {
                otherDates.forEach { date ->
                    val dayItems = txByDate[date].orEmpty()
                    item(key = "hdr_${date.year}_${date.month}_${date.day}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatSimpleDateShort(date, strings),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (date == today) {
                                SakuraPillBadge(
                                    text = strings.activityTodaySuffix,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(dayItems, key = { "tx_${it.id}" }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            primaryCurrency = primaryCurrency,
                            strings = strings,
                            onClick = { onTransactionClick(tx) },
                        )
                    }
                }
            } else if (filteredTransactions.isEmpty()) {
                item(key = "month_empty") {
                    Text(
                        text = strings.activityNoTxInMonth,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        ActivityFilterSheet(
            initialFilter = activeFilter,
            categories = categories,
            pockets = pockets,
            onDismiss = { showFilterSheet = false },
            onApply = { activeFilter = it },
        )
    }
}

@Composable
private fun MonthPillNavigator(
    yearMonth: SimpleYearMonth,
    strings: SakuraStrings,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val monthName = strings.activityMonthsShort.getOrElse(yearMonth.month - 1) { yearMonth.month.toString() }
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = CircleShape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPrevious),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol.Outlined.Rounded(
                    icon = MaterialSymbols.CHEVRON_LEFT,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = "$monthName ${yearMonth.year}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol.Outlined.Rounded(
                    icon = MaterialSymbols.CHEVRON_RIGHT,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun FilterIconButton(
    hasActiveFilter: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (hasActiveFilter) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .size(width = 44.dp, height = 40.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            MaterialSymbol.Filled.Rounded(
                icon = MaterialSymbols.TUNE,
                size = 20.dp,
                tint = if (hasActiveFilter) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (hasActiveFilter) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun ActivitySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MaterialSymbol.Outlined.Rounded(
                icon = MaterialSymbols.SEARCH,
                size = 18.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            onFocusChange(focusState.isFocused)
                        },
                )
            }
            if (query.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.CLOSE,
                        size = 14.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    yearMonth: SimpleYearMonth,
    today: SimpleDate,
    selectedDate: SimpleDate,
    transactionsByDate: Map<SimpleDate, List<TransactionItem>>,
    onSelectDate: (SimpleDate) -> Unit,
) {
    val firstDay = SimpleDate(yearMonth.year, yearMonth.month, 1)
    val leadingBlanks = SakuraDateTime.dayOfWeekMondayBased(firstDay) - 1
    val totalDays = daysInMonth(yearMonth.year, yearMonth.month)

    val cells = buildList<SimpleDate?> {
        repeat(leadingBlanks) { add(null) }
        for (d in 1..totalDays) {
            add(SimpleDate(yearMonth.year, yearMonth.month, d))
        }
        while (size % 7 != 0) add(null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEachIndexed { colIndex, date ->
                    if (date == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.05f),
                        )
                    } else {
                        val isWeekend = colIndex >= 5
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        val dayTxs = transactionsByDate[date].orEmpty()
                        val hasExpense = dayTxs.any { it.type == TransactionType.EXPENSE }
                        val hasIncome = dayTxs.any { it.type == TransactionType.INCOME }
                        val hasTransfer = dayTxs.any { it.type == TransactionType.TRANSFER }
                        val dayIncome = dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
                        val dayExpense = dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                        val cellShape = RoundedCornerShape(14.dp)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.05f)
                                .padding(2.dp)
                                .clip(cellShape)
                                .then(
                                    when {
                                        isSelected -> Modifier.background(MaterialTheme.colorScheme.primary)
                                        isToday -> Modifier
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                            .border(1.5.dp, MaterialTheme.colorScheme.primary, cellShape)
                                        dayTxs.isNotEmpty() && dayIncome > dayExpense -> Modifier
                                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
                                        dayTxs.isNotEmpty() && hasExpense -> Modifier
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f))
                                        dayTxs.isNotEmpty() && hasTransfer -> Modifier
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                                        else -> Modifier
                                    },
                                )
                                .clickable { onSelectDate(date) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = date.day.toString(),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.primary
                                        isWeekend -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )

                                if (hasExpense || hasIncome || hasTransfer) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (hasExpense) {
                                            Box(
                                                modifier = Modifier
                                                    .width(if (hasIncome) 7.dp else 12.dp)
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.error
                                                        },
                                                    ),
                                            )
                                        }
                                        if (hasIncome) {
                                            Box(
                                                modifier = Modifier
                                                    .width(if (hasExpense) 7.dp else 12.dp)
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.tertiary
                                                        },
                                                    ),
                                            )
                                        }
                                        if (hasTransfer && !hasExpense && !hasIncome) {
                                            Box(
                                                modifier = Modifier
                                                    .width(12.dp)
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.secondary
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedDaySummaryBar(
    selectedDate: SimpleDate,
    dayTransactions: List<TransactionItem>,
    primaryCurrency: SakuraCurrency,
    strings: SakuraStrings,
) {
    val primaryCode = primaryCurrency.code
    var primaryNet = 0L
    val valasNets = linkedMapOf<String, Long>()

    dayTransactions.forEach { tx ->
        val delta = when (tx.type) {
            TransactionType.INCOME -> tx.amount
            TransactionType.EXPENSE -> -tx.amount
            TransactionType.TRANSFER -> 0L
        }
        if (delta != 0L) {
            val code = tx.effectiveCurrencyCode(primaryCurrency)
            if (code == primaryCode) {
                primaryNet += delta
            } else {
                valasNets[code] = (valasNets[code] ?: 0L) + delta
            }
        }
    }

    val numberFormat = LocalNumberFormatStyle.current
    val netText = when {
        primaryNet > 0L -> "+${SakuraCurrencyFormatter.format(primaryNet, primaryCode, numberFormat)}"
        primaryNet < 0L -> SakuraCurrencyFormatter.format(primaryNet, primaryCode, numberFormat)
        else -> SakuraCurrencyFormatter.format(0L, primaryCode, numberFormat)
    }
    val netColor = when {
        primaryNet > 0L -> MaterialTheme.colorScheme.tertiary
        primaryNet < 0L -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val containerColor = when {
        primaryNet > 0L -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        primaryNet < 0L -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val pillContainerColor = when {
        primaryNet > 0L -> MaterialTheme.colorScheme.tertiaryContainer
        primaryNet < 0L -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val pillContentColor = when {
        primaryNet > 0L -> MaterialTheme.colorScheme.onTertiaryContainer
        primaryNet < 0L -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.activityDaySummary(
                        formatSimpleDateDayMonth(selectedDate, strings),
                        dayTransactions.size,
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    color = pillContainerColor,
                    contentColor = pillContentColor,
                    shape = CircleShape,
                ) {
                    Text(
                        text = netText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillContentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (valasNets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                val valasStr = valasNets.entries.joinToString(" • ") { (code, net) ->
                    val formatted = SakuraCurrencyFormatter.format(net, code, numberFormat)
                    if (net > 0L) "$code +$formatted" else "$code $formatted"
                }
                Text(
                    text = "${strings.pocketsValasSummaryPrefix} $valasStr",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
