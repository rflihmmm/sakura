package id.rflihmmm.sakura.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.NumberFormatStyle
import id.rflihmmm.sakura.data.ReminderTime
import id.rflihmmm.sakura.data.parseReminderTime
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.SakuraPreferences
import id.rflihmmm.sakura.data.SummaryNumberFormat
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.platform.AppIconVariant
import id.rflihmmm.sakura.ui.components.SakuraDropdownRow
import id.rflihmmm.sakura.ui.components.SakuraGroupedCard
import id.rflihmmm.sakura.ui.components.SakuraRowDivider
import id.rflihmmm.sakura.ui.components.SakuraSectionLabel
import id.rflihmmm.sakura.ui.components.SakuraSubPageTopBar
import id.rflihmmm.sakura.ui.components.SakuraSwitchRow
import id.rflihmmm.sakura.ui.components.SakuraValueRow
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.sakura_icon_blue
import sakura.shared.generated.resources.sakura_icon_green
import sakura.shared.generated.resources.sakura_icon_pink
import sakura.shared.generated.resources.sakura_icon_violet

@Composable
fun SettingsScreen(
    preferences: SakuraPreferences,
    isDarkMode: Boolean,
    onBackClick: () -> Unit,
    onUserNameChange: (String) -> Unit,
    onThemeColorChange: (SakuraThemeColor) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onAppIconChange: (AppIconVariant) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenCategories: () -> Unit,
    onCurrencyChange: (SakuraCurrency) -> Unit,
    onSummaryNumberFormatChange: (SummaryNumberFormat) -> Unit,
    onNumberFormatChange: (NumberFormatStyle) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingIconVariant by remember { mutableStateOf<AppIconVariant?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding(),
    ) {
        SakuraSubPageTopBar(
            title = strings.settingsTitle,
            onBackClick = onBackClick,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                CategoriesHighlightCard(
                    title = strings.settingsCategoriesSubcategories,
                    subtitle = strings.settingsCategoriesSubtitle,
                    actionLabel = strings.settingsCategoriesManagePill,
                    onClick = onOpenCategories,
                )
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                SakuraSectionLabel(title = strings.settingsProfileAppearance)
            }

            item {
                SakuraGroupedCard {
                    SakuraValueRow(
                        label = strings.settingsUserName,
                        valueText = "${preferences.userName} >",
                        onClick = { showEditNameDialog = true },
                    )
                    SakuraRowDivider()

                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            text = strings.settingsThemeColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ThemeColorGrid(
                            selectedTheme = preferences.themeColor,
                            isDarkMode = isDarkMode,
                            onSelectTheme = onThemeColorChange,
                        )
                    }
                    SakuraRowDivider()

                    SakuraSwitchRow(
                        label = strings.settingsDarkMode,
                        checked = isDarkMode,
                        onCheckedChange = onDarkModeChange,
                    )
                    SakuraRowDivider()

                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            text = strings.settingsAppIcon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AppIconPickerRow(
                            selectedIcon = preferences.appIconVariant,
                            onSelectIcon = { variant ->
                                if (variant != preferences.appIconVariant) {
                                    pendingIconVariant = variant
                                }
                            },
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SakuraSectionLabel(title = strings.settingsFinanceCategories)
            }

            item {
                SakuraGroupedCard {
                    SakuraDropdownRow(
                        label = strings.settingsLanguage,
                        options = AppLanguage.entries,
                        selectedOption = preferences.language,
                        optionLabel = { it.displayName },
                        onSelectOption = onLanguageChange,
                    )
                    SakuraRowDivider()
                    SakuraValueRow(
                        label = strings.settingsPrimaryCurrency,
                        valueText = preferences.currency.displayLabel,
                        usePillForValue = true,
                        pillContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        pillContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { showCurrencyDialog = true },
                    )
                    SakuraRowDivider()
                    SakuraDropdownRow(
                        label = strings.settingsSummaryFormat,
                        options = SummaryNumberFormat.entries,
                        selectedOption = preferences.summaryNumberFormat,
                        optionLabel = { it.displayLabel },
                        onSelectOption = onSummaryNumberFormatChange,
                    )
                    SakuraRowDivider()
                    SakuraDropdownRow(
                        label = strings.settingsNumberFormat,
                        options = NumberFormatStyle.entries,
                        selectedOption = preferences.numberFormat,
                        optionLabel = { style ->
                            when (style) {
                                NumberFormatStyle.INDONESIA -> strings.numberFormatIndonesia
                                NumberFormatStyle.US -> strings.numberFormatUs
                            }
                        },
                        onSelectOption = onNumberFormatChange,
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SakuraSectionLabel(title = strings.settingsRemindersData)
            }

            item {
                SakuraGroupedCard {
                    SakuraSwitchRow(
                        label = strings.settingsDailyReminder,
                        subtitle = strings.settingsReminderSub,
                        badgeText = preferences.reminderTime,
                        onBadgeClick = { showReminderTimeDialog = true },
                        badgeEnabled = preferences.reminderEnabled,
                        checked = preferences.reminderEnabled,
                        onCheckedChange = onReminderEnabledChange,
                    )
                    SakuraRowDivider()
                    SakuraValueRow(
                        label = strings.settingsRestoreBackup,
                        valueText = strings.settingsBackupAction,
                        onClick = { showBackupDialog = true },
                    )
                    SakuraRowDivider()
                    SakuraValueRow(
                        label = strings.settingsAboutApp,
                        valueText = "Sakura v1.0",
                        usePillForValue = true,
                        onClick = { showAboutDialog = true },
                    )
                }
            }
        }
    }

    if (showEditNameDialog) {
        EditUserNameDialog(
            currentName = preferences.userName,
            onDismiss = { showEditNameDialog = false },
            onSave = { newName ->
                onUserNameChange(newName)
                showEditNameDialog = false
            },
        )
    }

    if (showCurrencyDialog) {
        CurrencySelectionDialog(
            selected = preferences.currency,
            onDismiss = { showCurrencyDialog = false },
            onSelect = { currency ->
                onCurrencyChange(currency)
                showCurrencyDialog = false
            },
        )
    }

    if (showReminderTimeDialog) {
        ReminderTimeSelectionDialog(
            currentTime = preferences.reminderTime,
            onDismiss = { showReminderTimeDialog = false },
            onSelect = { time ->
                onReminderTimeChange(time)
                showReminderTimeDialog = false
            },
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text(strings.settingsRestoreBackup) },
            text = { Text(strings.settingsBackupPlaceholder) },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text(strings.actionClose)
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(strings.appName) },
            text = { Text(strings.settingsAboutDescription) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(strings.actionClose)
                }
            },
        )
    }

    pendingIconVariant?.let { targetVariant ->
        AlertDialog(
            onDismissRequest = { pendingIconVariant = null },
            title = { Text(strings.settingsAppIconConfirmTitle) },
            text = { Text(strings.settingsAppIconConfirmBody) },
            dismissButton = {
                TextButton(onClick = { pendingIconVariant = null }) {
                    Text(strings.actionCancel)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingIconVariant = null
                        onAppIconChange(targetVariant)
                    },
                ) {
                    Text(strings.settingsAppIconConfirmAction)
                }
            },
        )
    }
}

@Composable
private fun ThemeColorGrid(
    selectedTheme: SakuraThemeColor,
    isDarkMode: Boolean,
    onSelectTheme: (SakuraThemeColor) -> Unit,
) {
    val rows = SakuraThemeColor.entries.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { theme ->
                    ThemePreviewCard(
                        theme = theme,
                        isDarkMode = isDarkMode,
                        selected = theme == selectedTheme,
                        onClick = { onSelectTheme(theme) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: SakuraThemeColor,
    isDarkMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardSurface = if (isDarkMode) theme.surfaceDark else theme.surfaceLight
    val accentColor = if (isDarkMode) theme.primaryDark else theme.primaryLight
    val accentContainer = if (isDarkMode) theme.primaryContainerDark else theme.primaryContainerLight
    val borderColor = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 2.dp else 1.dp

    Surface(
        color = cardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(accentContainer),
                    )
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(accentContainer),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(accentContainer),
            )
        }
    }
}

@Composable
private fun AppIconPickerRow(
    selectedIcon: AppIconVariant,
    onSelectIcon: (AppIconVariant) -> Unit,
) {
    val iconResources: Map<AppIconVariant, DrawableResource> = remember {
        mapOf(
            AppIconVariant.PINK to Res.drawable.sakura_icon_pink,
            AppIconVariant.GREEN to Res.drawable.sakura_icon_green,
            AppIconVariant.VIOLET to Res.drawable.sakura_icon_violet,
            AppIconVariant.BLUE to Res.drawable.sakura_icon_blue,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIconVariant.entries.forEach { variant ->
            val isSelected = variant == selectedIcon
            val res = iconResources.getValue(variant)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(18.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(if (isSelected) 4.dp else 2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectIcon(variant) },
            ) {
                Image(
                    painter = painterResource(res),
                    contentDescription = variant.key,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun EditUserNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val strings = sakuraStrings()
    var draftName by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.settingsEditUserName) },
        text = {
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                singleLine = true,
                label = { Text(strings.settingsUserNameHint) },
                shape = RoundedCornerShape(16.dp),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(draftName) },
                enabled = draftName.trim().isNotEmpty(),
            ) {
                Text(strings.actionSave)
            }
        },
    )
}

@Composable
private fun CurrencySelectionDialog(
    selected: SakuraCurrency,
    onDismiss: () -> Unit,
    onSelect: (SakuraCurrency) -> Unit,
) {
    val strings = sakuraStrings()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.settingsSelectCurrency) },
        text = {
            Column {
                SakuraCurrency.entries.forEach { currency ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(currency) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = currency == selected,
                            onClick = { onSelect(currency) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = currency.displayLabel,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = currency.fullName,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionClose)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeSelectionDialog(
    currentTime: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val strings = sakuraStrings()
    val initialTime = remember(currentTime) {
        parseReminderTime(currentTime) ?: ReminderTime(hour = 20, minute = 0)
    }
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.settingsReminderTimeTitle, fontWeight = FontWeight.Bold) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(state = timePickerState)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val formatted = "${timePickerState.hour.toString().padStart(2, '0')}:${
                        timePickerState.minute.toString().padStart(2, '0')
                    }"
                    onSelect(formatted)
                },
            ) {
                Text(strings.actionSave, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun CategoriesHighlightCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.CATEGORY,
                        size = 22.dp,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
