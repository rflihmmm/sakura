package id.rflihmmm.sakura.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import dev.vicart.compose.material.symbols.SymbolIcon
import id.rflihmmm.sakura.data.CategoryColorToken
import id.rflihmmm.sakura.data.CategoryGroup
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.i18n.sakuraStrings

@Immutable
data class CategoryIconOption(
    val key: String,
    val symbol: SymbolIcon,
)

object SakuraIconCatalog {
    val categoryIcons: List<CategoryIconOption> = listOf(
        CategoryIconOption("shopping_bag", MaterialSymbols.SHOPPING_BAG),
        CategoryIconOption("coffee", MaterialSymbols.COFFEE),
        CategoryIconOption("restaurant", MaterialSymbols.RESTAURANT),
        CategoryIconOption("grocery", MaterialSymbols.GROCERY),
        CategoryIconOption("commute", MaterialSymbols.COMMUTE),
        CategoryIconOption("directions_car", MaterialSymbols.DIRECTIONS_CAR),
        CategoryIconOption("two_wheeler", MaterialSymbols.TWO_WHEELER),
        CategoryIconOption("pedal_bike", MaterialSymbols.PEDAL_BIKE),
        CategoryIconOption("local_gas_station", MaterialSymbols.LOCAL_GAS_STATION),
        CategoryIconOption("receipt", MaterialSymbols.RECEIPT),
        CategoryIconOption("electric_bolt", MaterialSymbols.ELECTRIC_BOLT),
        CategoryIconOption("water_drop", MaterialSymbols.WATER_DROP),
        CategoryIconOption("wifi", MaterialSymbols.WIFI),
        CategoryIconOption("phone_android", MaterialSymbols.PHONE_ANDROID),
        CategoryIconOption("home", MaterialSymbols.HOME),
        CategoryIconOption("celebration", MaterialSymbols.CELEBRATION),
        CategoryIconOption("movie", MaterialSymbols.MOVIE),
        CategoryIconOption("music_note", MaterialSymbols.MUSIC_NOTE),
        CategoryIconOption("sports_esports", MaterialSymbols.SPORTS_ESPORTS),
        CategoryIconOption("fitness_center", MaterialSymbols.FITNESS_CENTER),
        CategoryIconOption("health_and_safety", MaterialSymbols.HEALTH_AND_SAFETY),
        CategoryIconOption("spa", MaterialSymbols.SPA),
        CategoryIconOption("school", MaterialSymbols.SCHOOL),
        CategoryIconOption("book", MaterialSymbols.BOOK),
        CategoryIconOption("child_care", MaterialSymbols.CHILD_CARE),
        CategoryIconOption("checkroom", MaterialSymbols.CHECKROOM),
        CategoryIconOption("devices", MaterialSymbols.DEVICES),
        CategoryIconOption("subscriptions", MaterialSymbols.SUBSCRIPTIONS),
        CategoryIconOption("flight", MaterialSymbols.FLIGHT),
        CategoryIconOption("pets", MaterialSymbols.PETS),
        CategoryIconOption("redeem", MaterialSymbols.REDEEM),
        CategoryIconOption("payments", MaterialSymbols.PAYMENTS),
        CategoryIconOption("work", MaterialSymbols.WORK),
        CategoryIconOption("savings", MaterialSymbols.SAVINGS),
        CategoryIconOption("wallet", MaterialSymbols.ACCOUNT_BALANCE_WALLET),
        CategoryIconOption("trending_up", MaterialSymbols.TRENDING_UP),
        CategoryIconOption("add_circle", MaterialSymbols.ADD_CIRCLE),
        CategoryIconOption("favorite", MaterialSymbols.FAVORITE),
        CategoryIconOption("category", MaterialSymbols.CATEGORY),
    )

    private val byKey: Map<String, SymbolIcon> = categoryIcons.associate { it.key to it.symbol }

    fun resolve(iconKey: String): SymbolIcon {
        return byKey[iconKey] ?: MaterialSymbols.CATEGORY
    }
}

@Immutable
data class CategoryColorPair(
    val containerColor: Color,
    val contentColor: Color,
    val accentColor: Color,
)

@Composable
@ReadOnlyComposable
fun resolveCategoryColors(colorToken: CategoryColorToken): CategoryColorPair {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    return when (colorToken) {
        CategoryColorToken.PRIMARY -> CategoryColorPair(
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            accentColor = scheme.primary,
        )
        CategoryColorToken.SECONDARY -> CategoryColorPair(
            containerColor = scheme.secondaryContainer,
            contentColor = scheme.onSecondaryContainer,
            accentColor = scheme.secondary,
        )
        CategoryColorToken.TERTIARY -> CategoryColorPair(
            containerColor = scheme.tertiaryContainer,
            contentColor = scheme.onTertiaryContainer,
            accentColor = scheme.tertiary,
        )
        CategoryColorToken.ERROR -> CategoryColorPair(
            containerColor = scheme.errorContainer,
            contentColor = scheme.onErrorContainer,
            accentColor = scheme.error,
        )
        CategoryColorToken.VIOLET -> if (isDark) {
            CategoryColorPair(Color(0xFF3E2B66), Color(0xFFE4D6FF), Color(0xFFB794FF))
        } else {
            CategoryColorPair(Color(0xFFEDE4FF), Color(0xFF4A258C), Color(0xFF7C4DFF))
        }
        CategoryColorToken.BLUE -> if (isDark) {
            CategoryColorPair(Color(0xFF1A3A5C), Color(0xFFD0E6FF), Color(0xFF7CB8FF))
        } else {
            CategoryColorPair(Color(0xFFDCEEFF), Color(0xFF0E478A), Color(0xFF2979FF))
        }
        CategoryColorToken.AQUA -> if (isDark) {
            CategoryColorPair(Color(0xFF124442), Color(0xFFBDF5F0), Color(0xFF4DD8CE))
        } else {
            CategoryColorPair(Color(0xFFD4F7F4), Color(0xFF005753), Color(0xFF00A89C))
        }
        CategoryColorToken.MINT -> if (isDark) {
            CategoryColorPair(Color(0xFF1B472B), Color(0xFFC5F2D4), Color(0xFF5CD188))
        } else {
            CategoryColorPair(Color(0xFFDCF7E5), Color(0xFF145A32), Color(0xFF2E9E5B))
        }
        CategoryColorToken.ORANGE -> if (isDark) {
            CategoryColorPair(Color(0xFF542912), Color(0xFFFFD5B8), Color(0xFFFF9B52))
        } else {
            CategoryColorPair(Color(0xFFFFE8D6), Color(0xFF8C3800), Color(0xFFF57C00))
        }
        CategoryColorToken.AMBER -> if (isDark) {
            CategoryColorPair(Color(0xFF4B390D), Color(0xFFFFE7A3), Color(0xFFFFCA3A))
        } else {
            CategoryColorPair(Color(0xFFFFF2CC), Color(0xFF6E4E00), Color(0xFFE5A000))
        }
        CategoryColorToken.ROSE -> if (isDark) {
            CategoryColorPair(Color(0xFF571E36), Color(0xFFFFCEE0), Color(0xFFFF75A4))
        } else {
            CategoryColorPair(Color(0xFFFFE0EB), Color(0xFF7D1D45), Color(0xFFE91E63))
        }
        CategoryColorToken.SLATE -> if (isDark) {
            CategoryColorPair(Color(0xFF3A3638), Color(0xFFE8E3E5), Color(0xFFB3AAAE))
        } else {
            CategoryColorPair(Color(0xFFECE8EA), Color(0xFF3D3639), Color(0xFF756C70))
        }
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    colorToken: CategoryColorToken,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 14.dp,
) {
    val colors = resolveCategoryColors(colorToken)
    Surface(
        color = colors.containerColor,
        shape = RoundedCornerShape(cornerRadius),
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            MaterialSymbol.Filled.Rounded(
                icon = SakuraIconCatalog.resolve(iconKey),
                size = iconSize,
                tint = colors.contentColor,
            )
        }
    }
}

@Composable
fun IconColorPickerGrid(
    selectedIconKey: String,
    onSelectIcon: (String) -> Unit,
    selectedColorToken: CategoryColorToken,
    onSelectColor: (CategoryColorToken) -> Unit,
    colorLabel: String,
    iconLabel: String,
    modifier: Modifier = Modifier,
    icons: List<CategoryIconOption> = SakuraIconCatalog.categoryIcons,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = colorLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val colorRows = CategoryColorToken.entries.chunked(6)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            colorRows.forEach { rowTokens ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowTokens.forEach { token ->
                        val colors = resolveCategoryColors(token)
                        val isSelected = token == selectedColorToken
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(colors.containerColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, colors.accentColor, CircleShape)
                                    } else {
                                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    },
                                )
                                .clickable { onSelectColor(token) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                MaterialSymbol.Filled.Rounded(
                                    icon = MaterialSymbols.CHECK,
                                    size = 18.dp,
                                    tint = colors.contentColor,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentColor),
                                )
                            }
                        }
                    }
                    repeat(6 - rowTokens.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val strings = sakuraStrings()
        val hasMoreIcons = icons.size > 18
        var showAllIconsSheet by remember { mutableStateOf(false) }

        Text(
            text = iconLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val selectedColors = resolveCategoryColors(selectedColorToken)
        val previewIcons = remember(icons, selectedIconKey) {
            if (!hasMoreIcons) {
                icons
            } else {
                val top17 = icons.take(17)
                val selectedOption = icons.firstOrNull { it.key == selectedIconKey }
                if (selectedOption == null || top17.any { it.key == selectedIconKey }) {
                    top17
                } else {
                    listOf(selectedOption) + icons.filter { it.key != selectedIconKey }.take(16)
                }
            }
        }
        IconGridRows(
            icons = previewIcons,
            selectedIconKey = selectedIconKey,
            selectedColors = selectedColors,
            onSelectIcon = onSelectIcon,
            expandAction = if (hasMoreIcons) {
                {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .clickable { showAllIconsSheet = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.APPS,
                                size = 20.dp,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            } else {
                null
            },
        )

        if (showAllIconsSheet) {
            AllIconsPickerSheet(
                title = strings.iconPickerSheetTitle,
                icons = icons,
                selectedIconKey = selectedIconKey,
                selectedColors = selectedColors,
                onSelectIcon = { key ->
                    onSelectIcon(key)
                    showAllIconsSheet = false
                },
                onDismiss = { showAllIconsSheet = false },
            )
        }
    }
}

@Composable
private fun IconGridRows(
    icons: List<CategoryIconOption>,
    selectedIconKey: String,
    selectedColors: CategoryColorPair,
    onSelectIcon: (String) -> Unit,
    modifier: Modifier = Modifier,
    expandAction: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
) {
    val rows = icons.chunked(6)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEachIndexed { rowIndex, rowIcons ->
            val isLastRowWithAction = expandAction != null && rowIndex == rows.lastIndex
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowIcons.forEach { option ->
                    val isSelected = option.key == selectedIconKey
                    Surface(
                        color = if (isSelected) {
                            selectedColors.containerColor
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, selectedColors.accentColor)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectIcon(option.key) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol.Filled.Rounded(
                                icon = option.symbol,
                                size = 20.dp,
                                tint = if (isSelected) {
                                    selectedColors.contentColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
                if (isLastRowWithAction) {
                    expandAction!!()
                }
                val usedSlots = rowIcons.size + if (isLastRowWithAction) 1 else 0
                repeat((6 - usedSlots).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllIconsPickerSheet(
    title: String,
    icons: List<CategoryIconOption>,
    selectedIconKey: String,
    selectedColors: CategoryColorPair,
    onSelectIcon: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))
            IconGridRows(
                icons = icons,
                selectedIconKey = selectedIconKey,
                selectedColors = selectedColors,
                onSelectIcon = onSelectIcon,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryPickerSheet(
    title: String,
    groups: List<CategoryGroup>,
    selectedCategoryId: Long?,
    onSelectCategory: (CategoryItem) -> Unit,
    onDismiss: () -> Unit,
    allowSelectingParentWithSubs: Boolean = true,
    onManageCategories: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    val dismissWithAnimation: (() -> Unit) -> Unit = { afterDismiss ->
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    onDismiss()
                    afterDismiss()
                } else {
                    isDismissing = false
                }
            }
        }
    }
    val initialExpandedParentId = remember(groups, selectedCategoryId) {
        if (selectedCategoryId == null) {
            null
        } else {
            groups.firstOrNull { group ->
                group.subCategories.isNotEmpty() && (
                    group.parent.id == selectedCategoryId ||
                        group.subCategories.any { it.id == selectedCategoryId }
                    )
            }?.parent?.id
        }
    }
    var expandedParentId by remember(initialExpandedParentId) {
        mutableStateOf(initialExpandedParentId)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (onManageCategories != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                dismissWithAnimation(onManageCategories)
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.ADD,
                                size = 20.dp,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))

            val rows = remember(groups) { groups.chunked(4) }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { rowGroups ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowGroups.forEach { group ->
                            val parent = group.parent
                            val hasSubs = group.subCategories.isNotEmpty()
                            val isDirectSelected = parent.id == selectedCategoryId
                            val isSubSelected = group.subCategories.any { it.id == selectedCategoryId }
                            val isExpanded = expandedParentId == parent.id
                            val isHighlighted = isDirectSelected || isSubSelected || isExpanded
                            val colors = resolveCategoryColors(parent.colorToken)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (hasSubs) {
                                            expandedParentId = if (isExpanded) null else parent.id
                                        } else {
                                            onSelectCategory(parent)
                                            dismissWithAnimation {}
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Surface(
                                        color = colors.containerColor,
                                        shape = RoundedCornerShape(18.dp),
                                        border = if (isHighlighted) {
                                            BorderStroke(2.dp, colors.accentColor)
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.size(54.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            MaterialSymbol.Filled.Rounded(
                                                icon = SakuraIconCatalog.resolve(parent.iconKey),
                                                size = 24.dp,
                                                tint = colors.contentColor,
                                            )
                                        }
                                    }

                                    if (isDirectSelected || isSubSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(colors.accentColor)
                                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            MaterialSymbol.Filled.Rounded(
                                                icon = MaterialSymbols.CHECK,
                                                size = 11.dp,
                                                tint = MaterialTheme.colorScheme.surface,
                                            )
                                        }
                                    } else if (hasSubs) {
                                        Box(
                                            modifier = Modifier
                                                .padding(2.dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(colors.accentColor.copy(alpha = 0.85f))
                                                .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = parent.name,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isHighlighted) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(4 - rowGroups.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    val activeGroup = rowGroups.firstOrNull { it.parent.id == expandedParentId }
                    AnimatedVisibility(
                        visible = activeGroup != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        if (activeGroup != null) {
                            val parent = activeGroup.parent
                            val parentColors = resolveCategoryColors(parent.colorToken)
                            val parentSelected = parent.id == selectedCategoryId

                            Surface(
                                color = parentColors.containerColor.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, parentColors.accentColor.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CategoryIconBadge(
                                            iconKey = parent.iconKey,
                                            colorToken = parent.colorToken,
                                            size = 28.dp,
                                            iconSize = 15.dp,
                                            cornerRadius = 9.dp,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = parent.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (allowSelectingParentWithSubs) {
                                            Surface(
                                                color = if (parentSelected) {
                                                    parentColors.accentColor
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                                shape = CircleShape,
                                                border = if (parentSelected) {
                                                    null
                                                } else {
                                                    BorderStroke(1.dp, parentColors.accentColor.copy(alpha = 0.45f))
                                                },
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        onSelectCategory(parent)
                                                        dismissWithAnimation {}
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (parentSelected) {
                                                        MaterialSymbol.Filled.Rounded(
                                                            icon = MaterialSymbols.CHECK,
                                                            size = 12.dp,
                                                            tint = MaterialTheme.colorScheme.surface,
                                                        )
                                                    }
                                                    Text(
                                                        text = parent.name,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (parentSelected) {
                                                            MaterialTheme.colorScheme.surface
                                                        } else {
                                                            parentColors.contentColor
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        activeGroup.subCategories.forEach { sub ->
                                            val subSelected = sub.id == selectedCategoryId
                                            val subColors = resolveCategoryColors(sub.colorToken)
                                            Surface(
                                                color = if (subSelected) {
                                                    subColors.containerColor
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                                shape = CircleShape,
                                                border = BorderStroke(
                                                    width = if (subSelected) 1.5.dp else 1.dp,
                                                    color = if (subSelected) {
                                                        subColors.accentColor
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    },
                                                ),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        onSelectCategory(sub)
                                                        dismissWithAnimation {}
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(
                                                        start = 8.dp,
                                                        end = 12.dp,
                                                        top = 7.dp,
                                                        bottom = 7.dp,
                                                    ),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(subColors.containerColor),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        MaterialSymbol.Filled.Rounded(
                                                            icon = SakuraIconCatalog.resolve(sub.iconKey),
                                                            size = 13.dp,
                                                            tint = subColors.contentColor,
                                                        )
                                                    }
                                                    Text(
                                                        text = sub.name,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (subSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (subSelected) {
                                                        MaterialSymbol.Filled.Rounded(
                                                            icon = MaterialSymbols.CHECK,
                                                            size = 14.dp,
                                                            tint = subColors.accentColor,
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
        }
    }
}
