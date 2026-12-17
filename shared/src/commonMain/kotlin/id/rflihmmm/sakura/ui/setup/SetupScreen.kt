package id.rflihmmm.sakura.ui.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.NumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.data.SakuraPreferences
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.platform.SakuraBackHandler
import id.rflihmmm.sakura.platform.getSystemLanguageCode
import id.rflihmmm.sakura.ui.components.NominalVisualTransformation
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.jetbrains.compose.resources.painterResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.ic_sakura_mark

data class SetupResult(
    val userName: String,
    val themeColor: SakuraThemeColor,
    val darkModeOverride: Boolean?,
    val language: AppLanguage,
    val currency: SakuraCurrency,
    val numberFormat: NumberFormatStyle,
    val primaryPocketName: String,
    val initialBalance: Long,
)

@Composable
fun SetupScreen(
    initialPreferences: SakuraPreferences,
    initialDarkMode: Boolean,
    onThemePreviewChange: (SakuraThemeColor) -> Unit,
    onDarkModePreviewChange: (Boolean) -> Unit,
    onLanguagePreviewChange: (AppLanguage) -> Unit,
    onFinishSetup: (SetupResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    var currentStep by remember { mutableIntStateOf(0) }
    var userName by remember { mutableStateOf(initialPreferences.userName) }
    var selectedTheme by remember { mutableStateOf(initialPreferences.themeColor) }
    var darkModeEnabled by remember { mutableStateOf(initialDarkMode) }
    var selectedLanguage by remember { mutableStateOf(initialPreferences.language) }
    var selectedCurrency by remember { mutableStateOf(initialPreferences.currency) }
    var pocketNameTouched by remember { mutableStateOf(false) }
    var pocketName by remember {
        mutableStateOf(SakuraDatabaseFactory.defaultPrimaryPocketName(initialPreferences.language))
    }
    var initialBalanceDigits by remember { mutableStateOf("") }

    val resolvedNumberFormat = remember(selectedLanguage) {
        NumberFormatStyle.resolveDefault(selectedLanguage, getSystemLanguageCode())
    }
    val parsedInitialBalance = remember(initialBalanceDigits) {
        initialBalanceDigits.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    }

    SakuraBackHandler(enabled = currentStep > 0) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SetupTopBar(
            currentStep = currentStep,
            totalSteps = 4,
            onBackClick = { currentStep = (currentStep - 1).coerceAtLeast(0) },
        )

        Spacer(modifier = Modifier.height(20.dp))

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 3 else -fullWidth / 3 },
                    ) + fadeIn(tween(240))
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> if (forward) -fullWidth / 4 else fullWidth / 4 },
                    ) + fadeOut(tween(180))
                    slideIn togetherWith slideOut
                },
                label = "setup_step_transition",
            ) { step ->
                when (step) {
                    0 -> SetupStep1NameAndTheme(
                        userName = userName,
                        onUserNameChange = { userName = it },
                        selectedTheme = selectedTheme,
                        darkModeEnabled = darkModeEnabled,
                        onSelectTheme = { theme ->
                            selectedTheme = theme
                            onThemePreviewChange(theme)
                        },
                        onToggleDarkMode = { enabled ->
                            darkModeEnabled = enabled
                            onDarkModePreviewChange(enabled)
                        },
                    )

                    1 -> SetupStep2LanguageAndCurrency(
                        selectedLanguage = selectedLanguage,
                        selectedCurrency = selectedCurrency,
                        onSelectLanguage = { lang ->
                            selectedLanguage = lang
                            onLanguagePreviewChange(lang)
                            if (!pocketNameTouched) {
                                pocketName = SakuraDatabaseFactory.defaultPrimaryPocketName(lang)
                            }
                        },
                        onSelectCurrency = { selectedCurrency = it },
                    )

                    2 -> SetupStep3PocketAndBalance(
                        pocketName = pocketName,
                        onPocketNameChange = {
                            pocketNameTouched = true
                            pocketName = it
                        },
                        balanceDigits = initialBalanceDigits,
                        onBalanceDigitsChange = { raw ->
                            initialBalanceDigits = raw.filter(Char::isDigit).take(13)
                        },
                        currency = selectedCurrency,
                        numberFormat = resolvedNumberFormat,
                    )

                    else -> SetupStep4Ready(
                        userName = userName.trim(),
                        language = selectedLanguage,
                        currency = selectedCurrency,
                        pocketName = pocketName.trim().ifEmpty {
                            SakuraDatabaseFactory.defaultPrimaryPocketName(selectedLanguage)
                        },
                        formattedBalance = SakuraCurrencyFormatter.format(
                            parsedInitialBalance,
                            selectedCurrency.code,
                            resolvedNumberFormat,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (currentStep < 3) {
                    currentStep += 1
                } else {
                    onFinishSetup(
                        SetupResult(
                            userName = userName.trim(),
                            themeColor = selectedTheme,
                            darkModeOverride = darkModeEnabled,
                            language = selectedLanguage,
                            currency = selectedCurrency,
                            numberFormat = resolvedNumberFormat,
                            primaryPocketName = pocketName.trim().ifEmpty {
                                SakuraDatabaseFactory.defaultPrimaryPocketName(selectedLanguage)
                            },
                            initialBalance = parsedInitialBalance,
                        ),
                    )
                }
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = if (currentStep < 3) strings.setup.next else strings.setup.finishButton,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SetupTopBar(
    currentStep: Int,
    totalSteps: Int,
    onBackClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (currentStep > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackClick),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaterialSymbol.Outlined.Rounded(
                        icon = MaterialSymbols.ARROW_BACK,
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(40.dp))
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(totalSteps) { index ->
                val isActive = index == currentStep
                val isDone = index < currentStep
                val pillWidth by animateDpAsState(
                    targetValue = if (isActive) 34.dp else 24.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "step_pill_width",
                )
                val pillColor by animateColorAsState(
                    targetValue = when {
                        isActive -> MaterialTheme.colorScheme.primary
                        isDone -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    label = "step_pill_color",
                )
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(pillColor),
                )
            }
        }

        Spacer(modifier = Modifier.size(40.dp))
    }
}

@Composable
private fun SetupStep1NameAndTheme(
    userName: String,
    onUserNameChange: (String) -> Unit,
    selectedTheme: SakuraThemeColor,
    darkModeEnabled: Boolean,
    onSelectTheme: (SakuraThemeColor) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
) {
    val strings = sakuraStrings()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(Res.drawable.ic_sakura_mark),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = strings.setup.step1Title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.setup.step1Subtitle,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.setup.nameLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = userName,
            onValueChange = onUserNameChange,
            label = { Text(strings.setup.nameFieldLabel) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.setup.themeLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))

        val themes = SakuraThemeColor.entries
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            themes.chunked(2).forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowThemes.forEach { theme ->
                        ThemePreviewCard(
                            theme = theme,
                            selected = theme == selectedTheme,
                            darkMode = darkModeEnabled,
                            onClick = { onSelectTheme(theme) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { onToggleDarkMode(!darkModeEnabled) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.setup.darkModeTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.setup.darkModeSubtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = darkModeEnabled,
                    onCheckedChange = onToggleDarkMode,
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: SakuraThemeColor,
    selected: Boolean,
    darkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = if (darkMode) theme.primaryDark else theme.primaryLight
    val container = if (darkMode) theme.primaryContainerDark else theme.primaryContainerLight
    val bg = if (darkMode) theme.surfaceLowDark else theme.surfaceLowLight

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(container),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(primary),
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(container),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.25f)),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(container),
            )
        }
    }
}

@Composable
private fun SetupStep2LanguageAndCurrency(
    selectedLanguage: AppLanguage,
    selectedCurrency: SakuraCurrency,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCurrency: (SakuraCurrency) -> Unit,
) {
    val strings = sakuraStrings()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = strings.setup.step2Title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.setup.step2Subtitle,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.setup.languageLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LanguageChoiceCard(
                badge = "ID",
                title = "Bahasa Indonesia",
                subtitle = "Format angka & menu berbahasa Indonesia",
                selected = selectedLanguage == AppLanguage.ID,
                onClick = { onSelectLanguage(AppLanguage.ID) },
            )
            LanguageChoiceCard(
                badge = "EN",
                title = "English",
                subtitle = "International English interface",
                selected = selectedLanguage == AppLanguage.EN,
                onClick = { onSelectLanguage(AppLanguage.EN) },
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.setup.currencyLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SakuraCurrency.entries.forEach { currency ->
                val isSelected = currency == selectedCurrency
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectCurrency(currency) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currency.displayLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.width(86.dp),
                        )
                        Text(
                            text = currency.fullName,
                            fontSize = 13.sp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Text(
                                text = if (isSelected) strings.setup.selectedBadge else strings.setup.selectBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onTertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    badge: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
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
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
            )
        }
    }
}

@Composable
private fun SetupStep3PocketAndBalance(
    pocketName: String,
    onPocketNameChange: (String) -> Unit,
    balanceDigits: String,
    onBalanceDigitsChange: (String) -> Unit,
    currency: SakuraCurrency,
    numberFormat: NumberFormatStyle,
) {
    val strings = sakuraStrings()
    val currencyPrefix = remember(currency) {
        when (currency) {
            SakuraCurrency.IDR -> "Rp"
            SakuraCurrency.USD -> "$"
            SakuraCurrency.SGD -> "S$"
            SakuraCurrency.JPY -> "¥"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = strings.setup.step3Title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.setup.step3Subtitle,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = strings.setup.pocketNameLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = pocketName,
            onValueChange = onPocketNameChange,
            label = { Text(strings.setup.pocketNameFieldLabel) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.setup.initialBalanceLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                OutlinedTextField(
                    value = balanceDigits,
                    onValueChange = onBalanceDigitsChange,
                    prefix = {
                        Text(
                            text = "$currencyPrefix ",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    placeholder = {
                        Text(
                            text = "0",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    },
                    visualTransformation = remember(numberFormat) {
                        NominalVisualTransformation(numberFormat)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.setup.initialBalanceHint,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SetupStep4Ready(
    userName: String,
    language: AppLanguage,
    currency: SakuraCurrency,
    pocketName: String,
    formattedBalance: String,
) {
    val strings = sakuraStrings()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entered = true
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "bloom_badge_scale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "sakura_bloom_loop")
    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_1",
    )
    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, delayMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_2",
    )
    val petalDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "petal_drift",
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = 46.dp.toPx()

                // Concentric pulsing rings
                listOf(ring1Progress, ring2Progress).forEach { progress ->
                    val radius = baseRadius + (58.dp.toPx() * progress)
                    val alpha = (1f - progress) * 0.28f
                    drawCircle(
                        color = primaryColor.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                    )
                }

                // Floating Sakura petals
                val petalCount = 7
                for (i in 0 until petalCount) {
                    val phase = (petalDrift + i / petalCount.toFloat()) % 1f
                    val angleRad = (i * (360f / petalCount) + phase * 55f) * (PI / 180.0)
                    val distance = 52.dp.toPx() + phase * 54.dp.toPx()
                    val px = center.x + (cos(angleRad) * distance).toFloat()
                    val py = center.y + (sin(angleRad) * distance * 0.72f).toFloat()
                    val petalAlpha = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.65f
                    val petalColor = if (i % 2 == 0) primaryColor else tertiaryContainer

                    rotate(degrees = phase * 180f + i * 35f, pivot = Offset(px, py)) {
                        drawOval(
                            color = petalColor.copy(alpha = petalAlpha),
                            topLeft = Offset(px - 6.dp.toPx(), py - 3.5.dp.toPx()),
                            size = Size(12.dp.toPx(), 7.dp.toPx()),
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = containerColor,
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_sakura_mark),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = strings.setup.step4Title(userName),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = strings.setup.step4Subtitle,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(tween(380, delayMillis = 160)) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    initialOffsetY = { it / 3 },
                ),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SetupSummaryRow(
                        label = strings.setup.summaryLanguage,
                        value = if (language == AppLanguage.ID) "Bahasa Indonesia" else "English",
                    )
                    SummaryRowDivider()
                    SetupSummaryRow(
                        label = strings.setup.summaryCurrency,
                        value = currency.displayLabel,
                    )
                    SummaryRowDivider()
                    SetupSummaryRow(
                        label = strings.setup.summaryPocket,
                        value = pocketName,
                    )
                    SummaryRowDivider()
                    SetupSummaryRow(
                        label = strings.setup.summaryBalance,
                        value = formattedBalance,
                        highlightValue = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupSummaryRow(
    label: String,
    value: String,
    highlightValue: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlightValue) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun SummaryRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        thickness = 1.dp,
    )
}
