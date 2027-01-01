package id.rflihmmm.sakura.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.CategoryColorToken
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.data.CategoryType
import id.rflihmmm.sakura.data.ExchangeRateClient
import id.rflihmmm.sakura.data.ExchangeRateQuote
import id.rflihmmm.sakura.data.PocketItem
import id.rflihmmm.sakura.data.PocketWalletType
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.data.SimpleDate
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.TransactionMutationResult
import id.rflihmmm.sakura.data.TransactionType
import id.rflihmmm.sakura.data.TransactionValidationError
import id.rflihmmm.sakura.data.buildCategoryGroups
import id.rflihmmm.sakura.data.convertCurrencyAmount
import id.rflihmmm.sakura.i18n.SakuraStrings
import id.rflihmmm.sakura.i18n.sakuraStrings

@Composable
fun TransactionRowCard(
    transaction: TransactionItem,
    primaryCurrency: SakuraCurrency,
    strings: SakuraStrings,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val numberFormat = LocalNumberFormatStyle.current
    val currencyCode = transaction.effectiveCurrencyCode(primaryCurrency)
    val formattedRaw = SakuraCurrencyFormatter.format(transaction.amount, currencyCode, numberFormat)
    val (amountText, amountColor) = when (transaction.type) {
        TransactionType.EXPENSE -> "-$formattedRaw" to MaterialTheme.colorScheme.error
        TransactionType.INCOME -> "+$formattedRaw" to MaterialTheme.colorScheme.tertiary
        TransactionType.TRANSFER -> formattedRaw to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val (hour, minute) = remember(transaction.occurredAt) {
        SakuraDateTime.epochMillisToHourMinute(transaction.occurredAt)
    }
    val timeStr = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    val titleText = when {
        transaction.note.isNotBlank() -> transaction.note
        transaction.type == TransactionType.TRANSFER -> {
            val dest = transaction.toPocketName ?: ""
            "${transaction.pocketName} -> $dest"
        }
        else -> transaction.categoryName ?: strings.txTransferLabel
    }

    val subtitleText = when (transaction.type) {
        TransactionType.TRANSFER -> "${strings.txTransferLabel} • $timeStr"
        else -> {
            val cat = transaction.categoryName ?: ""
            if (cat.isNotBlank()) "$cat • $timeStr" else "${transaction.pocketName} • $timeStr"
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (transaction.type == TransactionType.TRANSFER) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol.Filled.Rounded(
                            icon = MaterialSymbols.SWAP_HORIZ,
                            size = 20.dp,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            } else {
                CategoryIconBadge(
                    iconKey = transaction.categoryIcon ?: "category",
                    colorToken = transaction.categoryColorToken,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = amountText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = amountColor,
                maxLines = 1,
            )
        }
    }
}

data class RecordTransactionDraft(
    val type: TransactionType,
    val fromPocketId: Long,
    val toPocketId: Long,
    val amountInput: String,
    val selectedDate: SimpleDate,
    val selectedHour: Int,
    val selectedMinute: Int,
    val noteInput: String,
    val selectedCategoryId: Long?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordTransactionSheet(
    categories: List<CategoryItem>,
    pockets: List<PocketItem>,
    primaryCurrency: SakuraCurrency,
    exchangeRateClient: ExchangeRateClient,
    initialDate: SimpleDate,
    initialType: TransactionType = TransactionType.EXPENSE,
    lockTransactionType: Boolean = false,
    editingTransaction: TransactionItem? = null,
    initialDraft: RecordTransactionDraft? = null,
    onOpenManageCategories: ((RecordTransactionDraft) -> Unit)? = null,
    onSuggestLabels: (TransactionType, String) -> List<TransactionItem> = { _, _ -> emptyList() },
    onDismiss: () -> Unit,
    onSave: (
        editingId: Long?,
        type: TransactionType,
        amount: Long,
        pocketId: Long,
        toPocketId: Long?,
        categoryId: Long?,
        occurredAt: Long,
        note: String,
        convertedTargetAmount: Long,
    ) -> TransactionMutationResult,
    onDelete: ((id: Long) -> TransactionMutationResult)? = null,
) {
    val strings = sakuraStrings()
    val numberFormat = LocalNumberFormatStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activePockets = remember(pockets) { pockets.filter { !it.isArchived } }
    if (activePockets.isEmpty()) return

    var selectedType by remember(editingTransaction, initialType, initialDraft) {
        mutableStateOf(initialDraft?.type ?: editingTransaction?.type ?: initialType)
    }
    var fromPocket by remember(editingTransaction, activePockets, initialDraft) {
        mutableStateOf(
            initialDraft?.fromPocketId?.let { id -> activePockets.firstOrNull { it.id == id } }
                ?: editingTransaction?.let { tx -> activePockets.firstOrNull { it.id == tx.pocketId } }
                ?: activePockets.first(),
        )
    }
    var amountInput by remember(editingTransaction, initialDraft) {
        mutableStateOf(
            initialDraft?.amountInput
                ?: editingTransaction?.let { tx ->
                    SakuraCurrencyFormatter.formatMinorUnitsForInput(
                        tx.amount,
                        tx.effectiveCurrencyCode(primaryCurrency),
                    )
                }.orEmpty(),
        )
    }
    var selectedDate by remember(editingTransaction, initialDate, initialDraft) {
        mutableStateOf(
            initialDraft?.selectedDate
                ?: editingTransaction?.let { SakuraDateTime.epochMillisToLocalDate(it.occurredAt) }
                ?: initialDate,
        )
    }
    val initialTime = remember(editingTransaction, initialDraft) {
        if (initialDraft != null) {
            initialDraft.selectedHour to initialDraft.selectedMinute
        } else {
            val millis = editingTransaction?.occurredAt ?: SakuraDateTime.currentTimeMillis()
            SakuraDateTime.epochMillisToHourMinute(millis)
        }
    }
    var selectedHour by remember(editingTransaction, initialDraft) { mutableStateOf(initialTime.first) }
    var selectedMinute by remember(editingTransaction, initialDraft) { mutableStateOf(initialTime.second) }
    var noteInput by remember(editingTransaction, initialDraft) {
        mutableStateOf(initialDraft?.noteInput ?: editingTransaction?.note.orEmpty())
    }
    var toPocket by remember(editingTransaction, activePockets, initialDraft) {
        mutableStateOf(
            initialDraft?.toPocketId?.let { destId -> activePockets.firstOrNull { it.id == destId } }
                ?: editingTransaction?.toPocketId?.let { destId -> activePockets.firstOrNull { it.id == destId } }
                ?: activePockets.getOrElse(1) { activePockets.first() },
        )
    }

    val categoryType = if (selectedType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
    val categoryGroups = remember(categories, categoryType) {
        buildCategoryGroups(categories, categoryType, includeArchived = false)
    }
    val allActiveCategoriesForType = remember(categoryGroups) {
        categoryGroups.flatMap { listOf(it.parent) + it.subCategories }
    }

    var selectedCategoryId by remember(editingTransaction, selectedType, initialDraft) {
        mutableStateOf(
            initialDraft?.selectedCategoryId?.takeIf { id ->
                allActiveCategoriesForType.any { it.id == id }
            }
                ?: editingTransaction?.categoryId?.takeIf { id ->
                    allActiveCategoriesForType.any { it.id == id }
                }
                ?: categoryGroups.firstOrNull()?.parent?.id,
        )
    }

    val snapshotDraft: () -> RecordTransactionDraft = {
        RecordTransactionDraft(
            type = selectedType,
            fromPocketId = fromPocket.id,
            toPocketId = toPocket.id,
            amountInput = amountInput,
            selectedDate = selectedDate,
            selectedHour = selectedHour,
            selectedMinute = selectedMinute,
            noteInput = noteInput,
            selectedCategoryId = selectedCategoryId,
        )
    }

    LaunchedEffect(selectedType, categoryGroups) {
        if (selectedType != TransactionType.TRANSFER &&
            allActiveCategoriesForType.none { it.id == selectedCategoryId }
        ) {
            selectedCategoryId = categoryGroups.firstOrNull()?.parent?.id
        }
    }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var suppressSuggestions by remember(editingTransaction) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var sheetRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var labelBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var isLabelFocused by remember { mutableStateOf(false) }

    val labelSuggestions = remember(editingTransaction, selectedType, noteInput, suppressSuggestions) {
        if (editingTransaction != null || selectedType == TransactionType.TRANSFER || suppressSuggestions) {
            emptyList()
        } else {
            onSuggestLabels(selectedType, noteInput)
        }
    }

    // FX conversion for cross-currency Transfer
    val fromCurrency = fromPocket.effectiveCurrencyCode(primaryCurrency)
    val toCurrency = toPocket.effectiveCurrencyCode(primaryCurrency)
    val isCrossCurrencyTransfer = selectedType == TransactionType.TRANSFER && fromCurrency != toCurrency

    var rateQuote by remember { mutableStateOf<ExchangeRateQuote?>(null) }
    var isFetchingRate by remember { mutableStateOf(false) }
    var rateError by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }

    LaunchedEffect(selectedType, fromCurrency, toCurrency, retryToken) {
        if (!isCrossCurrencyTransfer) {
            rateQuote = null
            isFetchingRate = false
            rateError = false
        } else {
            isFetchingRate = true
            rateError = false
            rateQuote = null
            val res = exchangeRateClient.fetchRate(fromCurrency, toCurrency)
            isFetchingRate = false
            res.onSuccess { rateQuote = it }.onFailure { rateError = true }
        }
    }

    val parsedAmount = SakuraCurrencyFormatter.parseNominalInputToMinorUnits(amountInput, fromCurrency) ?: 0L
    val convertedAmount = if (isCrossCurrencyTransfer) {
        rateQuote?.let { convertCurrencyAmount(parsedAmount, it.rate, fromCurrency, toCurrency) } ?: 0L
    } else {
        parsedAmount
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
                .onGloballyPositioned { sheetRootCoords = it }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val downChange = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                            if (downChange != null && isLabelFocused) {
                                val rootCoords = sheetRootCoords
                                val bounds = labelBoundsInRoot
                                if (rootCoords != null && bounds != null) {
                                    val touchInRoot = rootCoords.localToRoot(downChange.position)
                                    if (!bounds.contains(touchInRoot)) {
                                        suppressSuggestions = true
                                        focusManager.clearFocus()
                                    }
                                }
                            }
                        }
                    }
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = when {
                    editingTransaction != null -> strings.txSheetEditTitle
                    lockTransactionType && selectedType == TransactionType.TRANSFER -> strings.txTransferLabel
                    else -> strings.txSheetCreateTitle
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!lockTransactionType) {
                Spacer(modifier = Modifier.height(14.dp))

                SakuraSegmentedControl(
                    options = listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER),
                    selectedOption = selectedType,
                    onSelectOption = {
                        selectedType = it
                        errorMessage = null
                    },
                    optionLabel = { type ->
                        when (type) {
                            TransactionType.EXPENSE -> strings.txTypeExpense
                            TransactionType.INCOME -> strings.txTypeIncome
                            TransactionType.TRANSFER -> strings.txTypeTransfer
                        }
                    },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedType != TransactionType.TRANSFER) {
                var labelBarHeightPx by remember { mutableIntStateOf(0) }
                val suggestionOffsetPx = with(LocalDensity.current) { 6.dp.roundToPx() }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val anchorWidth = maxWidth
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { labelBoundsInRoot = it.boundsInRoot() }
                            .onSizeChanged { labelBarHeightPx = it.height },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaterialSymbol.Outlined.Rounded(
                                icon = MaterialSymbols.HISTORY,
                                size = 18.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (noteInput.isEmpty()) {
                                    Text(
                                        text = strings.txNoteLabel,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = noteInput,
                                    onValueChange = {
                                        suppressSuggestions = false
                                        noteInput = it
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isLabelFocused = it.isFocused },
                                )
                            }
                            if (noteInput.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            noteInput = ""
                                            suppressSuggestions = false
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MaterialSymbol.Filled.Rounded(
                                        icon = MaterialSymbols.CLOSE,
                                        size = 15.dp,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (isLabelFocused && labelSuggestions.isNotEmpty()) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(0, labelBarHeightPx + suggestionOffsetPx),
                            properties = PopupProperties(focusable = false),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(18.dp),
                                shadowElevation = 6.dp,
                                modifier = Modifier.width(anchorWidth),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                ) {
                                    labelSuggestions.forEachIndexed { index, item ->
                                        val itemPocket = activePockets.firstOrNull { it.id == item.pocketId }
                                        val itemCurrency = itemPocket?.effectiveCurrencyCode(primaryCurrency)
                                            ?: item.effectiveCurrencyCode(primaryCurrency)
                                        val formattedAmount = SakuraCurrencyFormatter.format(
                                            item.amount,
                                            itemCurrency,
                                            numberFormat,
                                        )
                                        val metaParts = listOfNotNull(
                                            item.categoryName?.takeIf { it.isNotBlank() },
                                            item.pocketName.takeIf { it.isNotBlank() },
                                        ).joinToString(" • ")

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    suppressSuggestions = true
                                                    noteInput = item.note.trim()
                                                    val resolvedPocket = itemPocket ?: fromPocket
                                                    fromPocket = resolvedPocket
                                                    val resolvedCurrency = resolvedPocket.effectiveCurrencyCode(primaryCurrency)
                                                    amountInput = SakuraCurrencyFormatter.formatMinorUnitsForInput(
                                                        item.amount,
                                                        resolvedCurrency,
                                                    )
                                                    if (item.categoryId != null &&
                                                        allActiveCategoriesForType.any { it.id == item.categoryId }
                                                    ) {
                                                        selectedCategoryId = item.categoryId
                                                    }
                                                    errorMessage = null
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            CategoryIconBadge(
                                                iconKey = item.categoryIcon ?: "category",
                                                colorToken = item.categoryColorToken,
                                                size = 30.dp,
                                                iconSize = 16.dp,
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${item.note.trim()} · $formattedAmount",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (metaParts.isNotEmpty()) {
                                                    Text(
                                                        text = metaParts,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                        if (index < labelSuggestions.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            val heroContainerColor = when (selectedType) {
                TransactionType.EXPENSE -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                TransactionType.INCOME -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                TransactionType.TRANSFER -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            }
            val heroAccentColor = when (selectedType) {
                TransactionType.EXPENSE -> MaterialTheme.colorScheme.primary
                TransactionType.INCOME -> MaterialTheme.colorScheme.tertiary
                TransactionType.TRANSFER -> MaterialTheme.colorScheme.onSecondaryContainer
            }
            val currencySymbol = remember(fromCurrency) {
                SakuraCurrencyFormatter.valasCurrencies
                    .firstOrNull { it.code.equals(fromCurrency, ignoreCase = true) }
                    ?.symbol
                    ?: fromCurrency
            }

            Surface(
                color = heroContainerColor,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = strings.txAmountLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currencySymbol,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (amountInput.isEmpty()) {
                                heroAccentColor.copy(alpha = 0.45f)
                            } else {
                                heroAccentColor
                            },
                        )
                        Spacer(modifier = Modifier.width(if (currencySymbol.length > 1) 8.dp else 4.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (amountInput.isEmpty()) {
                                Text(
                                    text = "0",
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = heroAccentColor.copy(alpha = 0.32f),
                                )
                            }
                            BasicTextField(
                                value = amountInput,
                                onValueChange = { raw ->
                                    amountInput = SakuraCurrencyFormatter.normalizeNominalInput(
                                        previousCanonical = amountInput,
                                        newRaw = raw,
                                        currencyCode = fromCurrency,
                                        numberFormat = numberFormat,
                                    )
                                    errorMessage = null
                                },
                                visualTransformation = NominalVisualTransformation(numberFormat),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (SakuraCurrencyFormatter.supportsDecimals(fromCurrency)) {
                                        KeyboardType.Decimal
                                    } else {
                                        KeyboardType.Number
                                    },
                                ),
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = heroAccentColor,
                                ),
                                cursorBrush = SolidColor(heroAccentColor),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (selectedType != TransactionType.TRANSFER) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.txCategoryLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))

                val quickParents = categoryGroups.map { it.parent }.take(5)
                val selectedItem = allActiveCategoriesForType.firstOrNull { it.id == selectedCategoryId }
                val displayedPills = buildList {
                    if (selectedItem != null && quickParents.none { it.id == selectedItem.id }) {
                        add(selectedItem)
                    }
                    addAll(quickParents)
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    displayedPills.forEach { cat ->
                        val catColors = resolveCategoryColors(cat.colorToken)
                        val isSelected = selectedCategoryId == cat.id
                        val isOutsideQuickParents = quickParents.none { it.id == cat.id }
                        Surface(
                            color = if (isSelected) {
                                catColors.containerColor
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (isOutsideQuickParents && isSelected) {
                                        showCategoryPicker = true
                                    } else {
                                        selectedCategoryId = cat.id
                                        errorMessage = null
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(catColors.containerColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MaterialSymbol.Filled.Rounded(
                                        icon = SakuraIconCatalog.resolve(cat.iconKey),
                                        size = 14.dp,
                                        tint = catColors.contentColor,
                                    )
                                }
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showCategoryPicker = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.APPS,
                                size = 16.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = strings.txAllCategoriesChip,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedType == TransactionType.TRANSFER) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PocketSelectorCard(
                            label = strings.txFromPocketLabel,
                            pockets = activePockets,
                            selected = fromPocket,
                            primaryCurrency = primaryCurrency,
                            labelInside = true,
                            onSelect = { picked ->
                                if (picked.id == toPocket.id) {
                                    toPocket = fromPocket
                                }
                                fromPocket = picked
                                errorMessage = null
                            },
                        )
                        PocketSelectorCard(
                            label = strings.txToPocketLabel,
                            pockets = activePockets,
                            selected = toPocket,
                            primaryCurrency = primaryCurrency,
                            labelInside = true,
                            onSelect = { picked ->
                                if (picked.id == fromPocket.id) {
                                    fromPocket = toPocket
                                }
                                toPocket = picked
                                errorMessage = null
                            },
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = CircleShape,
                        border = BorderStroke(4.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable {
                                val temp = fromPocket
                                fromPocket = toPocket
                                toPocket = temp
                                errorMessage = null
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.SWAP_VERT,
                                size = 20.dp,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            } else {
                PocketSelectorCard(
                    label = strings.txFromPocketLabel,
                    pockets = activePockets,
                    selected = fromPocket,
                    primaryCurrency = primaryCurrency,
                    onSelect = {
                        fromPocket = it
                        errorMessage = null
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val timeText = "${selectedHour.toString().padStart(2, '0')}:${selectedMinute.toString().padStart(2, '0')}"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CompactDateTimeButton(
                        label = strings.txDateLabel,
                        valueText = formatSimpleDateShort(selectedDate, strings),
                        icon = MaterialSymbols.CALENDAR_MONTH,
                        onClick = { showDatePicker = true },
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CompactDateTimeButton(
                        label = strings.txTimeLabel,
                        valueText = timeText,
                        icon = MaterialSymbols.SCHEDULE,
                        onClick = { showTimePicker = true },
                    )
                }
            }

            if (selectedType == TransactionType.TRANSFER && isCrossCurrencyTransfer) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when {
                            isFetchingRate -> {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.pocketsTransferFetchingRate,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            rateError -> {
                                Text(
                                    text = strings.pocketsTransferRateError,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { retryToken++ }) {
                                    Text(strings.pocketsTransferRetry, fontWeight = FontWeight.Bold)
                                }
                            }
                            rateQuote != null -> {
                                val quote = rateQuote!!
                                val rateDisplay = "1 $fromCurrency = ${quote.rate} $toCurrency"
                                val targetFormatted = SakuraCurrencyFormatter.format(convertedAmount, toCurrency, numberFormat)
                                Text(
                                    text = strings.pocketsTransferPreview(rateDisplay, targetFormatted),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (editingTransaction != null && onDelete != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(strings.txDeleteAction, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                TextButton(onClick = onDismiss) {
                    Text(strings.actionCancel)
                }

                Spacer(modifier = Modifier.width(8.dp))

                val canSubmit = !isCrossCurrencyTransfer || (!isFetchingRate && !rateError && rateQuote != null)
                Button(
                    onClick = {
                        val occurredAtMillis = SakuraDateTime.localDateToEpochMillis(
                            date = selectedDate,
                            hour = selectedHour,
                            minute = selectedMinute,
                        )
                        val res = onSave(
                            editingTransaction?.id,
                            selectedType,
                            parsedAmount,
                            fromPocket.id,
                            if (selectedType == TransactionType.TRANSFER) toPocket.id else null,
                            if (selectedType == TransactionType.TRANSFER) null else selectedCategoryId,
                            occurredAtMillis,
                            if (selectedType == TransactionType.TRANSFER) "" else noteInput,
                            convertedAmount,
                        )
                        when (res) {
                            is TransactionMutationResult.Success -> onDismiss()
                            is TransactionMutationResult.ValidationError -> {
                                errorMessage = res.reason.toLocalizedMessage(strings)
                            }
                        }
                    },
                    enabled = canSubmit,
                    shape = CircleShape,
                ) {
                    Text(strings.txSaveAction, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerSheet(
            title = strings.txCategoryLabel,
            groups = categoryGroups,
            selectedCategoryId = selectedCategoryId,
            onSelectCategory = { cat ->
                selectedCategoryId = cat.id
                errorMessage = null
            },
            onDismiss = { showCategoryPicker = false },
            onManageCategories = onOpenManageCategories?.let { openManage ->
                { openManage(snapshotDraft()) }
            },
        )
    }

    if (showDatePicker) {
        val initialMillis = SakuraDateTime.localDateToEpochMillis(selectedDate, hour = 12, minute = 0)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = SakuraDateTime.epochMillisToLocalDate(millis)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(strings.actionSave, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.actionCancel)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.txTimeLabel, fontWeight = FontWeight.Bold) },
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
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    },
                ) {
                    Text(strings.actionSave, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.actionCancel)
                }
            },
        )
    }

    if (showDeleteConfirm && editingTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.txDeleteConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.txDeleteConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        when (val res = onDelete(editingTransaction.id)) {
                            is TransactionMutationResult.Success -> onDismiss()
                            is TransactionMutationResult.ValidationError -> {
                                errorMessage = res.reason.toLocalizedMessage(strings)
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(strings.txDeleteAction, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.actionCancel)
                }
            },
        )
    }
}

@Composable
private fun PocketSelectorCard(
    label: String,
    pockets: List<PocketItem>,
    selected: PocketItem,
    primaryCurrency: SakuraCurrency,
    onSelect: (PocketItem) -> Unit,
    labelInside: Boolean = false,
) {
    val numberFormat = LocalNumberFormatStyle.current
    val selectedColors = resolveCategoryColors(selected.colorToken)
    val selectedCode = selected.effectiveCurrencyCode(primaryCurrency)
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (!labelInside) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        Surface(
            color = selectedColors.containerColor.copy(alpha = 0.55f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { showPicker = true },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = if (labelInside) 13.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIconBadge(
                    iconKey = selected.iconKey,
                    colorToken = selected.colorToken,
                    size = 40.dp,
                    iconSize = 20.dp,
                    cornerRadius = 14.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (labelInside) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = selected.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = SakuraCurrencyFormatter.format(selected.balance, selectedCode, numberFormat),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MaterialSymbol.Filled.Rounded(
                    icon = MaterialSymbols.KEYBOARD_ARROW_DOWN,
                    size = 20.dp,
                    tint = selectedColors.contentColor,
                )
            }
        }
    }

    if (showPicker) {
        PocketPickerSheet(
            title = label,
            pockets = pockets,
            selectedPocketId = selected.id,
            primaryCurrency = primaryCurrency,
            onSelectPocket = { pocket ->
                onSelect(pocket)
            },
            onDismiss = { showPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PocketPickerSheet(
    title: String,
    pockets: List<PocketItem>,
    selectedPocketId: Long,
    primaryCurrency: SakuraCurrency,
    onSelectPocket: (PocketItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = sakuraStrings()
    val numberFormat = LocalNumberFormatStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    val dismissWithAnimation: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    onDismiss()
                } else {
                    isDismissing = false
                }
            }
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))

            pockets.forEach { pocket ->
                val colors = resolveCategoryColors(pocket.colorToken)
                val isSelected = pocket.id == selectedPocketId
                val code = pocket.effectiveCurrencyCode(primaryCurrency)
                val walletTypeLabel = when (pocket.walletType) {
                    PocketWalletType.BANK -> strings.pocketsTypeBank
                    PocketWalletType.EWALLET -> strings.pocketsTypeEwallet
                    PocketWalletType.CASH -> strings.pocketsTypeCash
                    PocketWalletType.VALAS -> "${strings.pocketsTypeValas} • $code"
                }

                Surface(
                    color = if (isSelected) {
                        colors.containerColor.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onSelectPocket(pocket)
                            dismissWithAnimation()
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryIconBadge(
                            iconKey = pocket.iconKey,
                            colorToken = pocket.colorToken,
                            size = 42.dp,
                            iconSize = 21.dp,
                            cornerRadius = 14.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pocket.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = walletTypeLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (pocket.isPrimary) {
                                    Surface(
                                        color = colors.accentColor.copy(alpha = 0.16f),
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = strings.pocketsPrimaryBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.contentColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = SakuraCurrencyFormatter.format(pocket.balance, code, numberFormat),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.height(2.dp))
                                MaterialSymbol.Filled.Rounded(
                                    icon = MaterialSymbols.CHECK,
                                    size = 16.dp,
                                    tint = colors.accentColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDateTimeButton(
    label: String,
    valueText: String,
    icon: dev.vicart.compose.material.symbols.SymbolIcon,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = valueText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MaterialSymbol.Filled.Rounded(
                    icon = icon,
                    size = 16.dp,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

fun formatSimpleDateShort(date: SimpleDate, strings: SakuraStrings): String {
    val monthName = strings.activityMonthsShort.getOrElse(date.month - 1) { date.month.toString() }
    return "${date.day} $monthName ${date.year}"
}

fun formatSimpleDateDayMonth(date: SimpleDate, strings: SakuraStrings): String {
    val monthName = strings.activityMonthsShort.getOrElse(date.month - 1) { date.month.toString() }
    return "${date.day} $monthName"
}

private fun TransactionValidationError.toLocalizedMessage(strings: SakuraStrings): String {
    return when (this) {
        TransactionValidationError.INVALID_AMOUNT -> strings.txErrorInvalidAmount
        TransactionValidationError.CATEGORY_REQUIRED -> strings.txErrorCategoryRequired
        TransactionValidationError.SAME_POCKET_TRANSFER -> strings.txErrorSamePocket
        TransactionValidationError.POCKET_NOT_FOUND,
        TransactionValidationError.TRANSACTION_NOT_FOUND,
        TransactionValidationError.DATABASE_UNAVAILABLE,
        -> strings.txErrorInvalidAmount
    }
}
