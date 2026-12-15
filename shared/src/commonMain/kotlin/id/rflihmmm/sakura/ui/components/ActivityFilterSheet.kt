package id.rflihmmm.sakura.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.ActivityFilter
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.data.CategoryType
import id.rflihmmm.sakura.data.PocketItem
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.data.SimpleDate
import id.rflihmmm.sakura.data.TimeFilterPreset
import id.rflihmmm.sakura.data.TransactionType
import id.rflihmmm.sakura.data.buildCategoryGroups
import id.rflihmmm.sakura.data.formatMinutesHHmm
import id.rflihmmm.sakura.i18n.sakuraStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActivityFilterSheet(
    initialFilter: ActivityFilter,
    categories: List<CategoryItem>,
    pockets: List<PocketItem>,
    onDismiss: () -> Unit,
    onApply: (ActivityFilter) -> Unit,
) {
    val strings = sakuraStrings()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialFilter) { mutableStateOf(initialFilter) }

    var pickDateTarget by remember { mutableStateOf<DateTarget?>(null) }
    var pickTimeTarget by remember { mutableStateOf<TimeTarget?>(null) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    val activePockets = remember(pockets) { pockets.filter { !it.isArchived } }
    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }
    val parentCategories = remember(activeCategories, draft.type) {
        activeCategories.filter { cat ->
            cat.parentId == null && when (draft.type) {
                TransactionType.EXPENSE -> cat.type == CategoryType.EXPENSE
                TransactionType.INCOME -> cat.type == CategoryType.INCOME
                else -> true
            }
        }
    }
    val pickerGroups = remember(activeCategories, draft.type) {
        when (draft.type) {
            TransactionType.EXPENSE -> buildCategoryGroups(activeCategories, CategoryType.EXPENSE)
            TransactionType.INCOME -> buildCategoryGroups(activeCategories, CategoryType.INCOME)
            else -> buildCategoryGroups(activeCategories, CategoryType.EXPENSE) +
                buildCategoryGroups(activeCategories, CategoryType.INCOME)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.filterTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp),
                ) {
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.CLOSE,
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Option Type Segmented (No "All"; tap selected again to clear to null)
            Text(
                text = strings.filterTypeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        TransactionType.EXPENSE to strings.txTypeExpense,
                        TransactionType.INCOME to strings.txTypeIncome,
                        TransactionType.TRANSFER to strings.txTypeTransfer,
                    ).forEach { (type, label) ->
                        val isSelected = draft.type == type
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    draft = draft.copy(type = if (isSelected) null else type)
                                },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Categories (Multi-select + parent roll-up)
            Text(
                text = strings.filterCategoryLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            val quickParents = parentCategories.take(6)
            val extraSelected = activeCategories.filter {
                it.id in draft.categoryIds && quickParents.none { qp -> qp.id == it.id }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickParents.forEach { cat ->
                    val selected = cat.id in draft.categoryIds
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) draft.categoryIds - cat.id else draft.categoryIds + cat.id
                            draft = draft.copy(categoryIds = next)
                        },
                        label = { Text(cat.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        shape = CircleShape,
                    )
                }
                extraSelected.forEach { cat ->
                    FilterChip(
                        selected = true,
                        onClick = { draft = draft.copy(categoryIds = draft.categoryIds - cat.id) },
                        label = { Text(cat.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        shape = CircleShape,
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showCategoryPicker = true },
                    label = { Text(strings.txAllCategoriesChip, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    shape = CircleShape,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Date Range (Nullable Dari & Sampai)
            Text(
                text = strings.filterDateRangeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    NullablePickerBox(
                        hint = strings.filterDateFromHint,
                        value = draft.dateFrom?.let { formatSimpleDateShort(it, strings) },
                        onClick = { pickDateTarget = DateTarget.FROM },
                        onClear = if (draft.dateFrom != null) {
                            { draft = draft.copy(dateFrom = null) }
                        } else {
                            null
                        },
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    NullablePickerBox(
                        hint = strings.filterDateToHint,
                        value = draft.dateTo?.let { formatSimpleDateShort(it, strings) },
                        onClick = { pickDateTarget = DateTarget.TO },
                        onClear = if (draft.dateTo != null) {
                            { draft = draft.copy(dateTo = null) }
                        } else {
                            null
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Time of Day Presets (Semua / Pagi / Siang / Malam / Custom) + Dari Jam / Sampai Jam
            Text(
                text = strings.filterTimeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    null to strings.filterTimeAll,
                    TimeFilterPreset.MORNING to strings.filterTimeMorning,
                    TimeFilterPreset.AFTERNOON to strings.filterTimeAfternoon,
                    TimeFilterPreset.NIGHT to strings.filterTimeNight,
                    TimeFilterPreset.CUSTOM to strings.filterTimeCustom,
                ).forEach { (preset, label) ->
                    FilterChip(
                        selected = draft.timePreset == preset,
                        onClick = { draft = draft.withTimePreset(preset) },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        shape = CircleShape,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    NullablePickerBox(
                        hint = strings.filterTimeFromHint,
                        value = draft.timeFromMinutes?.let { formatMinutesHHmm(it) },
                        onClick = { pickTimeTarget = TimeTarget.FROM },
                        onClear = if (draft.timeFromMinutes != null) {
                            {
                                draft = draft.copy(
                                    timeFromMinutes = null,
                                    timePreset = if (draft.timeToMinutes == null) null else TimeFilterPreset.CUSTOM,
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    NullablePickerBox(
                        hint = strings.filterTimeToHint,
                        value = draft.timeToMinutes?.let { formatMinutesHHmm(it) },
                        onClick = { pickTimeTarget = TimeTarget.TO },
                        onClear = if (draft.timeToMinutes != null) {
                            {
                                draft = draft.copy(
                                    timeToMinutes = null,
                                    timePreset = if (draft.timeFromMinutes == null) null else TimeFilterPreset.CUSTOM,
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Source Pockets (Multi-select)
            Text(
                text = strings.filterWalletLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                activePockets.forEach { pocket ->
                    val selected = pocket.id in draft.pocketIds
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) draft.pocketIds - pocket.id else draft.pocketIds + pocket.id
                            draft = draft.copy(pocketIds = next)
                        },
                        label = { Text(pocket.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        shape = CircleShape,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { draft = ActivityFilter() },
                ) {
                    Text(strings.filterReset, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        onApply(draft)
                        onDismiss()
                    },
                    shape = CircleShape,
                ) {
                    Text(strings.filterApply, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerSheet(
            title = strings.filterCategoryLabel,
            groups = pickerGroups,
            selectedCategoryId = null,
            onSelectCategory = { cat ->
                val next = if (cat.id in draft.categoryIds) {
                    draft.categoryIds - cat.id
                } else {
                    draft.categoryIds + cat.id
                }
                draft = draft.copy(categoryIds = next)
            },
            onDismiss = { showCategoryPicker = false },
        )
    }

    val currentDateTarget = pickDateTarget
    if (currentDateTarget != null) {
        val seedDate = when (currentDateTarget) {
            DateTarget.FROM -> draft.dateFrom ?: draft.dateTo ?: SakuraDateTime.today()
            DateTarget.TO -> draft.dateTo ?: draft.dateFrom ?: SakuraDateTime.today()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = SakuraDateTime.localDateToEpochMillis(seedDate, 12, 0),
        )
        DatePickerDialog(
            onDismissRequest = { pickDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = SakuraDateTime.epochMillisToLocalDate(millis)
                            draft = when (currentDateTarget) {
                                DateTarget.FROM -> {
                                    val adjustedTo = draft.dateTo?.takeIf { it >= picked } ?: draft.dateTo
                                    draft.copy(dateFrom = picked, dateTo = adjustedTo)
                                }
                                DateTarget.TO -> {
                                    val adjustedFrom = draft.dateFrom?.takeIf { it <= picked } ?: draft.dateFrom
                                    draft.copy(dateFrom = adjustedFrom, dateTo = picked)
                                }
                            }
                        }
                        pickDateTarget = null
                    },
                ) {
                    Text(strings.actionSave, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickDateTarget = null }) {
                    Text(strings.actionCancel)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val currentTimeTarget = pickTimeTarget
    if (currentTimeTarget != null) {
        val initialMinutes = when (currentTimeTarget) {
            TimeTarget.FROM -> draft.timeFromMinutes ?: 0
            TimeTarget.TO -> draft.timeToMinutes ?: (23 * 60 + 59)
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { pickTimeTarget = null },
            title = {
                Text(
                    text = if (currentTimeTarget == TimeTarget.FROM) strings.filterTimeFromHint else strings.filterTimeToHint,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMinutes = timePickerState.hour * 60 + timePickerState.minute
                        draft = when (currentTimeTarget) {
                            TimeTarget.FROM -> draft.withTimeFrom(pickedMinutes)
                            TimeTarget.TO -> draft.withTimeTo(pickedMinutes)
                        }
                        pickTimeTarget = null
                    },
                ) {
                    Text(strings.actionSave, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickTimeTarget = null }) {
                    Text(strings.actionCancel)
                }
            },
        )
    }
}

private enum class DateTarget { FROM, TO }
private enum class TimeTarget { FROM, TO }

@Composable
private fun NullablePickerBox(
    hint: String,
    value: String?,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value ?: "—",
                    fontSize = 13.sp,
                    fontWeight = if (value != null) FontWeight.Bold else FontWeight.Normal,
                    color = if (value != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onClear != null) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClear),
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
