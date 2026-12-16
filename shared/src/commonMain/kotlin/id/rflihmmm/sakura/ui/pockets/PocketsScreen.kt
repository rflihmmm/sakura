package id.rflihmmm.sakura.ui.pockets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.CategoryColorToken
import id.rflihmmm.sakura.data.ExchangeRateClient
import id.rflihmmm.sakura.data.ExchangeRateQuote
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.PocketItem
import id.rflihmmm.sakura.ui.components.NominalVisualTransformation
import id.rflihmmm.sakura.data.PocketMutationResult
import id.rflihmmm.sakura.data.PocketValidationError
import id.rflihmmm.sakura.data.PocketWalletType
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.data.computePocketSummary
import id.rflihmmm.sakura.data.convertCurrencyAmount
import id.rflihmmm.sakura.i18n.SakuraStrings
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.CategoryIconBadge
import id.rflihmmm.sakura.ui.components.IconColorPickerGrid
import id.rflihmmm.sakura.ui.components.SakuraIconCatalog
import id.rflihmmm.sakura.ui.components.SakuraPillBadge
import id.rflihmmm.sakura.ui.components.SakuraSectionLabel
import id.rflihmmm.sakura.ui.components.resolveCategoryColors
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private sealed interface PocketEditorState {
    data object Create : PocketEditorState
    data class Edit(val pocket: PocketItem) : PocketEditorState
}

@Composable
fun PocketsScreen(
    pockets: List<PocketItem>,
    primaryCurrency: SakuraCurrency,
    exchangeRateClient: ExchangeRateClient,
    showCreateSheet: Boolean,
    onDismissCreateSheet: () -> Unit,
    onCreatePocket: (
        name: String,
        description: String,
        initialBalance: Long,
        targetAmount: Long?,
        colorToken: CategoryColorToken,
        iconKey: String,
        walletType: PocketWalletType,
        currencyCode: String?,
        isPrimary: Boolean,
    ) -> PocketMutationResult,
    onUpdatePocket: (
        id: Long,
        name: String,
        description: String,
        balance: Long,
        targetAmount: Long?,
        colorToken: CategoryColorToken,
        iconKey: String,
        walletType: PocketWalletType,
        currencyCode: String?,
        isPrimary: Boolean,
    ) -> PocketMutationResult,
    onArchivePocket: (id: Long) -> PocketMutationResult,
    onRestorePocket: (id: Long) -> PocketMutationResult,
    onMoveBalanceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val activePockets = remember(pockets) { pockets.filter { !it.isArchived } }
    val archivedPockets = remember(pockets) { pockets.filter { it.isArchived } }
    val summary = remember(pockets, primaryCurrency) {
        computePocketSummary(pockets, primaryCurrency)
    }

    var showArchived by remember { mutableStateOf(false) }
    var editorState by remember { mutableStateOf<PocketEditorState?>(null) }

    LaunchedEffect(showCreateSheet) {
        if (showCreateSheet) {
            editorState = PocketEditorState.Create
            onDismissCreateSheet()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.pocketsTitle,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.pocketsSubtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "total_card") {
                val numberFormat = LocalNumberFormatStyle.current
                TotalSakuSummaryCard(
                    totalPrimaryBalance = SakuraCurrencyFormatter.format(
                        summary.primaryCurrencyTotal,
                        primaryCurrency.code,
                        numberFormat,
                    ),
                    primaryCount = summary.primaryCurrencyPocketCount,
                    totalActiveCount = summary.totalActivePockets,
                    valasTotals = summary.valasPockets.map { (code, amount) ->
                        "$code ${SakuraCurrencyFormatter.format(amount, code, numberFormat)}"
                    },
                    strings = strings,
                    onMoveBalanceClick = {
                        if (activePockets.size < 2) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(strings.pocketsTransferNeedTwo)
                            }
                        } else {
                            onMoveBalanceClick()
                        }
                    },
                )
            }

            item(key = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.pocketsSectionCards,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (archivedPockets.isNotEmpty() || showArchived) {
                        val archiveLabel = if (archivedPockets.isNotEmpty()) {
                            "${strings.categoriesShowArchived} (${archivedPockets.size})"
                        } else {
                            strings.categoriesShowArchived
                        }
                        FilterChip(
                            selected = showArchived,
                            onClick = { showArchived = !showArchived },
                            label = {
                                Text(
                                    text = archiveLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }

            items(activePockets, key = { "pocket_${it.id}" }) { pocket ->
                PocketDebitCard(
                    pocket = pocket,
                    primaryCurrency = primaryCurrency,
                    strings = strings,
                    onClick = { editorState = PocketEditorState.Edit(pocket) },
                )
            }

            if (showArchived && archivedPockets.isNotEmpty()) {
                item(key = "archived_label") {
                    Spacer(modifier = Modifier.height(4.dp))
                    SakuraSectionLabel(title = strings.categoriesArchivedSection)
                }

                items(archivedPockets, key = { "archived_pocket_${it.id}" }) { pocket ->
                    ArchivedPocketRow(
                        pocket = pocket,
                        primaryCurrency = primaryCurrency,
                        strings = strings,
                        onRestore = {
                            when (val res = onRestorePocket(pocket.id)) {
                                is PocketMutationResult.Success -> Unit
                                is PocketMutationResult.ValidationError -> {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(res.reason.toLocalizedMessage(strings))
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
        )
    }

    val currentEditor = editorState
    if (currentEditor != null) {
        PocketEditorSheet(
            state = currentEditor,
            primaryCurrency = primaryCurrency,
            strings = strings,
            onDismiss = { editorState = null },
            onSave = { name, desc, balance, target, color, icon, walletType, currencyCode, isPrimary ->
                val result = when (currentEditor) {
                    is PocketEditorState.Create -> onCreatePocket(
                        name,
                        desc,
                        balance,
                        target,
                        color,
                        icon,
                        walletType,
                        currencyCode,
                        isPrimary,
                    )
                    is PocketEditorState.Edit -> onUpdatePocket(
                        currentEditor.pocket.id,
                        name,
                        desc,
                        balance,
                        target,
                        color,
                        icon,
                        walletType,
                        currencyCode,
                        isPrimary,
                    )
                }
                when (result) {
                    is PocketMutationResult.Success -> {
                        editorState = null
                        null
                    }
                    is PocketMutationResult.ValidationError -> result.reason.toLocalizedMessage(strings)
                }
            },
            onArchive = { pocketId ->
                when (val result = onArchivePocket(pocketId)) {
                    is PocketMutationResult.Success -> {
                        editorState = null
                        null
                    }
                    is PocketMutationResult.ValidationError -> result.reason.toLocalizedMessage(strings)
                }
            },
        )
    }
}

@Composable
private fun TotalSakuSummaryCard(
    totalPrimaryBalance: String,
    primaryCount: Int,
    totalActiveCount: Int,
    valasTotals: List<String>,
    strings: SakuraStrings,
    onMoveBalanceClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Text(
                text = strings.pocketsTotalBalance(totalActiveCount),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = totalPrimaryBalance,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = strings.pocketsFromCount(primaryCount),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }

            if (valasTotals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${strings.pocketsValasSummaryPrefix} ${valasTotals.joinToString(" • ")}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onMoveBalanceClick,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                MaterialSymbol.Filled.Rounded(
                    icon = MaterialSymbols.SWAP_HORIZ,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.pocketsMoveBalance,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PocketDebitCard(
    pocket: PocketItem,
    primaryCurrency: SakuraCurrency,
    strings: SakuraStrings,
    onClick: () -> Unit,
) {
    val colors = resolveCategoryColors(pocket.colorToken)
    val effectiveCode = pocket.effectiveCurrencyCode(primaryCurrency)
    val numberFormat = LocalNumberFormatStyle.current
    val formattedBalance = SakuraCurrencyFormatter.format(pocket.balance, effectiveCode, numberFormat)
    val walletLabel = when (pocket.walletType) {
        PocketWalletType.BANK -> strings.pocketsTypeBank
        PocketWalletType.EWALLET -> strings.pocketsTypeEwallet
        PocketWalletType.CASH -> strings.pocketsTypeCash
        PocketWalletType.VALAS -> "${strings.pocketsTypeValas} • $effectiveCode"
    }

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            colors.containerColor,
            colors.accentColor.copy(alpha = 0.24f),
        ),
    )

    Surface(
        color = colors.containerColor,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush),
        ) {
            // Decorative translucent circles inspired by FigCraft DebitCard
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 36.dp, y = (-40).dp)
                    .clip(CircleShape)
                    .background(colors.accentColor.copy(alpha = 0.14f)),
            )
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 20.dp, y = 32.dp)
                    .clip(CircleShape)
                    .background(colors.contentColor.copy(alpha = 0.08f)),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = walletLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.contentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }

                        if (pocket.isPrimary) {
                            Surface(
                                color = colors.accentColor,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = strings.pocketsPrimaryBadge,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol.Filled.Rounded(
                                icon = SakuraIconCatalog.resolve(pocket.iconKey),
                                size = 18.dp,
                                tint = colors.contentColor,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = formattedBalance,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = pocket.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (pocket.description.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = pocket.description,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.contentColor.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val target = pocket.targetAmount
                if (target != null && target > 0L) {
                    val progress = (pocket.balance.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = colors.accentColor,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.pocketsTargetProgress(
                            SakuraCurrencyFormatter.format(target, effectiveCode, numberFormat),
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.contentColor.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedPocketRow(
    pocket: PocketItem,
    primaryCurrency: SakuraCurrency,
    strings: SakuraStrings,
    onRestore: () -> Unit,
) {
    val effectiveCode = pocket.effectiveCurrencyCode(primaryCurrency)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBadge(
                iconKey = pocket.iconKey,
                colorToken = pocket.colorToken,
                modifier = Modifier.alpha(0.65f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pocket.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = SakuraCurrencyFormatter.format(pocket.balance, effectiveCode, LocalNumberFormatStyle.current),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SakuraPillBadge(
                text = strings.categoriesRestore,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onRestore,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PocketEditorSheet(
    state: PocketEditorState,
    primaryCurrency: SakuraCurrency,
    strings: SakuraStrings,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        balance: Long,
        targetAmount: Long?,
        colorToken: CategoryColorToken,
        iconKey: String,
        walletType: PocketWalletType,
        currencyCode: String?,
        isPrimary: Boolean,
    ) -> String?,
    onArchive: (id: Long) -> String?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val numberFormat = LocalNumberFormatStyle.current
    val editing = (state as? PocketEditorState.Edit)?.pocket
    val initialCurrencyCode = editing?.effectiveCurrencyCode(primaryCurrency) ?: primaryCurrency.code

    var nameInput by remember(state) { mutableStateOf(editing?.name.orEmpty()) }
    var accountInput by remember(state) { mutableStateOf(editing?.description.orEmpty()) }
    var balanceInput by remember(state) {
        mutableStateOf(
            editing?.balance?.let {
                SakuraCurrencyFormatter.formatMinorUnitsForInput(it, initialCurrencyCode)
            }.orEmpty(),
        )
    }
    var targetInput by remember(state) {
        mutableStateOf(
            editing?.targetAmount?.let {
                SakuraCurrencyFormatter.formatMinorUnitsForInput(it, initialCurrencyCode)
            }.orEmpty(),
        )
    }
    var walletType by remember(state) { mutableStateOf(editing?.walletType ?: PocketWalletType.BANK) }
    val defaultValasCode = remember(primaryCurrency) {
        SakuraCurrencyFormatter.valasCurrencies
            .firstOrNull { it.code != primaryCurrency.code }
            ?.code ?: "USD"
    }
    var valasCurrencyCode by remember(state) {
        mutableStateOf(editing?.currencyCode ?: defaultValasCode)
    }
    var selectedColor by remember(state) {
        mutableStateOf(editing?.colorToken ?: CategoryColorToken.PRIMARY)
    }
    var selectedIcon by remember(state) {
        mutableStateOf(editing?.iconKey ?: "wallet")
    }
    var isPrimary by remember(state) { mutableStateOf(editing?.isPrimary ?: false) }
    var errorMessage by remember(state) { mutableStateOf<String?>(null) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryIconBadge(
                    iconKey = selectedIcon,
                    colorToken = selectedColor,
                    size = 44.dp,
                    iconSize = 22.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (editing == null) strings.pocketsNewTitle else strings.pocketsEditTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    errorMessage = null
                },
                label = { Text(strings.pocketsNameLabel) },
                placeholder = { Text(strings.pocketsNamePlaceholder) },
                singleLine = true,
                isError = errorMessage != null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = accountInput,
                onValueChange = { accountInput = it },
                label = { Text(strings.pocketsAccountLabel) },
                placeholder = { Text(strings.pocketsAccountPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.pocketsWalletTypeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PocketWalletType.entries.forEach { type ->
                    val label = when (type) {
                        PocketWalletType.BANK -> strings.pocketsTypeBank
                        PocketWalletType.EWALLET -> strings.pocketsTypeEwallet
                        PocketWalletType.CASH -> strings.pocketsTypeCash
                        PocketWalletType.VALAS -> strings.pocketsTypeValas
                    }
                    FilterChip(
                        selected = walletType == type,
                        onClick = { walletType = type },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        shape = CircleShape,
                    )
                }
            }

            if (walletType == PocketWalletType.VALAS) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.pocketsValasCurrencyLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val valasOptions = SakuraCurrencyFormatter.valasCurrencies
                    .filter { it.code != primaryCurrency.code }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    valasOptions.forEach { option ->
                        FilterChip(
                            selected = valasCurrencyCode == option.code,
                            onClick = { valasCurrencyCode = option.code },
                            label = {
                                Text(
                                    text = "${option.code} (${option.symbol})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                            shape = CircleShape,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val activeCurrencyCode = if (walletType == PocketWalletType.VALAS) {
                valasCurrencyCode
            } else {
                primaryCurrency.code
            }
            val activeKeyboardType = if (SakuraCurrencyFormatter.supportsDecimals(activeCurrencyCode)) {
                KeyboardType.Decimal
            } else {
                KeyboardType.Number
            }
            OutlinedTextField(
                value = balanceInput,
                onValueChange = { raw ->
                    balanceInput = SakuraCurrencyFormatter.normalizeNominalInput(
                        previousCanonical = balanceInput,
                        newRaw = raw,
                        currencyCode = activeCurrencyCode,
                        numberFormat = numberFormat,
                    )
                    errorMessage = null
                },
                label = {
                    Text(
                        "${if (editing == null) strings.pocketsInitialBalanceLabel else strings.pocketsBalanceLabel} ($activeCurrencyCode)",
                    )
                },
                visualTransformation = NominalVisualTransformation(numberFormat),
                keyboardOptions = KeyboardOptions(keyboardType = activeKeyboardType),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = targetInput,
                onValueChange = { raw ->
                    targetInput = SakuraCurrencyFormatter.normalizeNominalInput(
                        previousCanonical = targetInput,
                        newRaw = raw,
                        currencyCode = activeCurrencyCode,
                        numberFormat = numberFormat,
                    )
                },
                label = { Text("${strings.pocketsTargetLabel} ($activeCurrencyCode)") },
                visualTransformation = NominalVisualTransformation(numberFormat),
                keyboardOptions = KeyboardOptions(keyboardType = activeKeyboardType),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isPrimary = !isPrimary }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pocketsSetPrimaryLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.pocketsSetPrimarySub,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it },
                    )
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

            Spacer(modifier = Modifier.height(16.dp))

            IconColorPickerGrid(
                selectedIconKey = selectedIcon,
                onSelectIcon = { selectedIcon = it },
                selectedColorToken = selectedColor,
                onSelectColor = { selectedColor = it },
                colorLabel = strings.categoriesColorLabel,
                iconLabel = strings.categoriesIconLabel,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (editing != null) {
                    TextButton(
                        onClick = { showArchiveConfirm = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(strings.categoriesArchive, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                TextButton(onClick = onDismiss) {
                    Text(strings.actionCancel)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        val parsedBalance = SakuraCurrencyFormatter.parseNominalInputToMinorUnits(
                            balanceInput,
                            activeCurrencyCode,
                        ) ?: 0L
                        val parsedTarget = targetInput.takeIf { it.isNotBlank() }?.let {
                            SakuraCurrencyFormatter.parseNominalInputToMinorUnits(it, activeCurrencyCode)
                        }
                        errorMessage = onSave(
                            nameInput,
                            accountInput,
                            parsedBalance,
                            parsedTarget,
                            selectedColor,
                            selectedIcon,
                            walletType,
                            if (walletType == PocketWalletType.VALAS) valasCurrencyCode else null,
                            isPrimary,
                        )
                    },
                    shape = CircleShape,
                ) {
                    Text(strings.actionSave, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showArchiveConfirm && editing != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(strings.pocketsArchiveConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.pocketsArchiveConfirmBody(editing.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveConfirm = false
                        val err = onArchive(editing.id)
                        if (err != null) {
                            errorMessage = err
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(strings.categoriesArchive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text(strings.actionCancel)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PocketTransferSheet(
    pockets: List<PocketItem>,
    primaryCurrency: SakuraCurrency,
    exchangeRateClient: ExchangeRateClient,
    strings: SakuraStrings,
    onDismiss: () -> Unit,
    onConfirmTransfer: (
        fromPocketId: Long,
        toPocketId: Long,
        sourceAmount: Long,
        convertedTargetAmount: Long,
        note: String,
    ) -> String?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fromPocket by remember(pockets) { mutableStateOf(pockets.first()) }
    var toPocket by remember(pockets) { mutableStateOf(pockets.getOrElse(1) { pockets.first() }) }
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fromCurrency = fromPocket.effectiveCurrencyCode(primaryCurrency)
    val toCurrency = toPocket.effectiveCurrencyCode(primaryCurrency)
    val isCrossCurrency = fromCurrency != toCurrency

    var rateQuote by remember { mutableStateOf<ExchangeRateQuote?>(null) }
    var isFetchingRate by remember { mutableStateOf(false) }
    var rateError by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }

    LaunchedEffect(fromCurrency, toCurrency, retryToken) {
        if (fromCurrency == toCurrency) {
            rateQuote = ExchangeRateQuote(fromCurrency, toCurrency, 1.0)
            isFetchingRate = false
            rateError = false
        } else {
            isFetchingRate = true
            rateError = false
            rateQuote = null
            val res = exchangeRateClient.fetchRate(fromCurrency, toCurrency)
            isFetchingRate = false
            res.onSuccess {
                rateQuote = it
            }.onFailure {
                rateError = true
            }
        }
    }

    val numberFormat = LocalNumberFormatStyle.current
    val parsedAmount = SakuraCurrencyFormatter.parseNominalInputToMinorUnits(amountInput, fromCurrency) ?: 0L
    val convertedAmount = if (isCrossCurrency) {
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = strings.pocketsTransferTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.pocketsTransferUnrecordedHint,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            PocketSelectorField(
                label = strings.pocketsTransferFrom,
                pockets = pockets,
                selectedPocket = fromPocket,
                primaryCurrency = primaryCurrency,
                onSelect = {
                    fromPocket = it
                    errorMessage = null
                },
            )

            Spacer(modifier = Modifier.height(12.dp))

            PocketSelectorField(
                label = strings.pocketsTransferTo,
                pockets = pockets,
                selectedPocket = toPocket,
                primaryCurrency = primaryCurrency,
                onSelect = {
                    toPocket = it
                    errorMessage = null
                },
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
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
                label = { Text("${strings.pocketsTransferAmount} ($fromCurrency)") },
                visualTransformation = NominalVisualTransformation(numberFormat),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (SakuraCurrencyFormatter.supportsDecimals(fromCurrency)) {
                        KeyboardType.Decimal
                    } else {
                        KeyboardType.Number
                    },
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (isCrossCurrency) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when {
                            isFetchingRate -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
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

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text(strings.pocketsTransferNote) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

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
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(strings.actionCancel)
                }
                Spacer(modifier = Modifier.width(8.dp))
                val canSubmit = !isCrossCurrency || (!isFetchingRate && !rateError && rateQuote != null)
                Button(
                    onClick = {
                        val finalNote = if (isCrossCurrency && rateQuote != null) {
                            val fxTag = "[$fromCurrency -> $toCurrency @ ${rateQuote!!.rate}]"
                            if (noteInput.isBlank()) fxTag else "${noteInput.trim()} $fxTag"
                        } else {
                            noteInput
                        }
                        errorMessage = onConfirmTransfer(
                            fromPocket.id,
                            toPocket.id,
                            parsedAmount,
                            convertedAmount,
                            finalNote,
                        )
                    },
                    enabled = canSubmit,
                    shape = CircleShape,
                ) {
                    Text(strings.pocketsTransferConfirm, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PocketSelectorField(
    label: String,
    pockets: List<PocketItem>,
    selectedPocket: PocketItem,
    primaryCurrency: SakuraCurrency,
    onSelect: (PocketItem) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedCode = selectedPocket.effectiveCurrencyCode(primaryCurrency)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { expanded = true },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryIconBadge(
                        iconKey = selectedPocket.iconKey,
                        colorToken = selectedPocket.colorToken,
                        size = 32.dp,
                        iconSize = 16.dp,
                        cornerRadius = 10.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedPocket.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = SakuraCurrencyFormatter.format(selectedPocket.balance, selectedCode, LocalNumberFormatStyle.current),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.KEYBOARD_ARROW_DOWN,
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                val numberFormat = LocalNumberFormatStyle.current
                pockets.forEach { pocket ->
                    val code = pocket.effectiveCurrencyCode(primaryCurrency)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${pocket.name} • ${SakuraCurrencyFormatter.format(pocket.balance, code, numberFormat)}",
                                fontWeight = if (pocket.id == selectedPocket.id) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(pocket)
                        },
                    )
                }
            }
        }
    }
}

private fun PocketValidationError.toLocalizedMessage(strings: SakuraStrings): String {
    return when (this) {
        PocketValidationError.EMPTY_NAME -> strings.pocketsErrorEmptyName
        PocketValidationError.DUPLICATE_NAME -> strings.pocketsErrorDuplicateName
        PocketValidationError.NEGATIVE_BALANCE,
        PocketValidationError.INVALID_TARGET_AMOUNT,
        -> strings.pocketsErrorNegativeBalance
        PocketValidationError.INSUFFICIENT_BALANCE -> strings.pocketsErrorInsufficientBalance
        PocketValidationError.SAME_POCKET_TRANSFER -> strings.pocketsErrorSamePocket
        PocketValidationError.INVALID_TRANSFER_AMOUNT,
        PocketValidationError.INVALID_CONVERTED_AMOUNT,
        -> strings.pocketsErrorInvalidAmount
        PocketValidationError.LAST_ACTIVE_POCKET -> strings.pocketsErrorLastActive
        PocketValidationError.PRIMARY_POCKET_CANNOT_ARCHIVE -> strings.pocketsErrorPrimaryArchive
        PocketValidationError.MISSING_VALAS_CURRENCY,
        PocketValidationError.POCKET_NOT_FOUND,
        PocketValidationError.DATABASE_UNAVAILABLE,
        -> strings.pocketsErrorDuplicateName
    }
}
