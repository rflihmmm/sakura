package id.rflihmmm.sakura.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import dev.vicart.compose.material.symbols.SymbolIcon
import id.rflihmmm.sakura.data.MonthlyBudgetSummary
import id.rflihmmm.sakura.data.PocketItem
import id.rflihmmm.sakura.data.LocalNumberFormatStyle
import id.rflihmmm.sakura.data.PocketWalletType
import id.rflihmmm.sakura.data.SakuraCurrency
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter
import id.rflihmmm.sakura.data.TransactionItem
import id.rflihmmm.sakura.data.computePocketSummary
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.TransactionRowCard
import id.rflihmmm.sakura.ui.components.resolveCategoryColors
import kotlin.math.abs
import org.jetbrains.compose.resources.painterResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.ic_sakura_mark

data class HomePocketPreview(
    val name: String,
    val balance: String,
    val badge: String,
    val containerColor: Color,
    val contentColor: Color,
    val accentColor: Color = contentColor,
)

data class HomeTransactionPreview(
    val title: String,
    val subtitle: String,
    val amount: String,
    val isIncome: Boolean,
    val icon: SymbolIcon,
    val avatarColor: Color,
)

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    userName: String = "",
    pocketItems: List<PocketItem> = emptyList(),
    recentTransactions: List<TransactionItem> = emptyList(),
    primaryCurrency: SakuraCurrency = SakuraCurrency.IDR,
    totalBalance: String = "Rp 14.850.000",
    remainingPlan: String = "Rp 1.420.000",
    monthlyBudgetSummary: MonthlyBudgetSummary? = null,
    onSettingsClick: () -> Unit = {},
    onQuickAddClick: () -> Unit = {},
    onRemainingPlanClick: () -> Unit = {},
    onManagePocketsClick: () -> Unit = {},
    onSeeAllTransactionsClick: () -> Unit = {},
    onTransactionClick: (TransactionItem) -> Unit = {},
) {
    val strings = sakuraStrings()
    val numberFormat = LocalNumberFormatStyle.current
    val activePocketItems = remember(pocketItems) { pocketItems.filter { !it.isArchived } }
    val resolvedTotalBalance = if (activePocketItems.isNotEmpty()) {
        val summary = computePocketSummary(activePocketItems, primaryCurrency)
        SakuraCurrencyFormatter.format(summary.primaryCurrencyTotal, primaryCurrency.code, numberFormat)
    } else {
        totalBalance
    }
    val pockets = if (activePocketItems.isNotEmpty()) {
        activePocketItems.map { pocket ->
            val colors = resolveCategoryColors(pocket.colorToken)
            val code = pocket.effectiveCurrencyCode(primaryCurrency)
            val badgeText = when {
                pocket.isPrimary -> strings.pocketsPrimaryBadge
                pocket.walletType == PocketWalletType.VALAS -> code
                pocket.description.isNotBlank() -> pocket.description
                else -> when (pocket.walletType) {
                    PocketWalletType.BANK -> strings.pocketsTypeBank
                    PocketWalletType.EWALLET -> strings.pocketsTypeEwallet
                    PocketWalletType.CASH -> strings.pocketsTypeCash
                    PocketWalletType.VALAS -> code
                }
            }
            HomePocketPreview(
                name = pocket.name,
                balance = SakuraCurrencyFormatter.format(pocket.balance, code, numberFormat),
                badge = badgeText,
                containerColor = colors.containerColor,
                contentColor = colors.contentColor,
                accentColor = colors.accentColor,
            )
        }
    } else {
        listOf(
            HomePocketPreview(
                name = "Monthly Pocket",
                balance = "Rp 4.250.000",
                badge = "Active",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            HomePocketPreview(
                name = "Sakura Savings",
                balance = "Rp 8.600.000",
                badge = "+Rp 1.5M",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ),
            HomePocketPreview(
                name = "Emergency Fund",
                balance = "Rp 2.000.000",
                badge = "Safe",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        )
    }

    val transactions = listOf(
        HomeTransactionPreview(
            title = "Kopi Kenangan",
            subtitle = "Food & Coffee • 10:24",
            amount = "-Rp 38.000",
            isIncome = false,
            icon = MaterialSymbols.COFFEE,
            avatarColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        HomeTransactionPreview(
            title = "Monthly Salary",
            subtitle = "Income • Yesterday",
            amount = "+Rp 9.500.000",
            isIncome = true,
            icon = MaterialSymbols.PAYMENTS,
            avatarColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
        HomeTransactionPreview(
            title = "MRT Jakarta",
            subtitle = "Transport • Yesterday",
            amount = "-Rp 14.000",
            isIncome = false,
            icon = MaterialSymbols.COMMUTE,
            avatarColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            HomeTopBar(
                userName = userName,
                onSettingsClick = onSettingsClick,
            )
        }

        item {
            HeroBalanceCard(
                totalBalance = resolvedTotalBalance,
                remainingPlan = remainingPlan,
                monthlyBudgetSummary = monthlyBudgetSummary,
                primaryCurrency = primaryCurrency,
                onRemainingPlanClick = onRemainingPlanClick,
                onQuickAddClick = onQuickAddClick,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }

        item {
            SectionHeader(
                title = strings.homeMyPockets,
                actionText = strings.actionManage,
                onActionClick = onManagePocketsClick,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(pockets) { pocket ->
                    PocketPreviewCard(
                        pocket = pocket,
                        onClick = onManagePocketsClick,
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = strings.homeRecentTransactions,
                actionText = strings.actionSeeAll,
                onActionClick = onSeeAllTransactionsClick,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }

        if (recentTransactions.isNotEmpty()) {
            items(recentTransactions.take(5), key = { "home_tx_${it.id}" }) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    primaryCurrency = primaryCurrency,
                    strings = strings,
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        } else if (pocketItems.isEmpty()) {
            items(transactions) { tx ->
                TransactionPreviewRow(
                    transaction = tx,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        } else {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = strings.activityNoTxInMonth,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    userName: String,
    onSettingsClick: () -> Unit,
) {
    val strings = sakuraStrings()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_sakura_mark),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (userName.isNotBlank()) {
                Text(
                    text = strings.homeGreeting(userName),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = strings.appName,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier
                .size(width = 40.dp, height = 36.dp)
                .clip(CircleShape)
                .clickable(onClick = onSettingsClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol.Filled.Rounded(
                    icon = MaterialSymbols.SETTINGS,
                    weight = FontWeight.SemiBold,
                    size = 20.dp,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    totalBalance: String,
    remainingPlan: String,
    monthlyBudgetSummary: MonthlyBudgetSummary?,
    primaryCurrency: SakuraCurrency,
    onRemainingPlanClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val numberFormat = LocalNumberFormatStyle.current
    val heroBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        ),
    )

    val (pillText, pillContainerColor, pillContentColor) = when {
        monthlyBudgetSummary == null -> Triple(
            strings.homeRemainingPlan(remainingPlan),
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurface,
        )

        monthlyBudgetSummary.items.isEmpty() -> Triple(
            strings.homeNoPlan,
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurface,
        )

        monthlyBudgetSummary.remainingAmount < 0L -> {
            val overAmount = SakuraCurrencyFormatter.format(
                abs(monthlyBudgetSummary.remainingAmount),
                primaryCurrency.code,
                numberFormat,
            )
            Triple(
                strings.homeOverPlan(overAmount),
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer,
            )
        }

        else -> {
            val remainingAmount = SakuraCurrencyFormatter.format(
                monthlyBudgetSummary.remainingAmount,
                primaryCurrency.code,
                numberFormat,
            )
            Triple(
                strings.homeRemainingPlan(remainingAmount),
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush),
        ) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 40.dp, y = (-36).dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            )
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 26.dp, y = 24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f)),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = strings.homeTotalBalance,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = totalBalance,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = pillContainerColor,
                    contentColor = pillContentColor,
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onRemainingPlanClick),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Text(
                            text = pillText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = pillContentColor,
                        )
                        MaterialSymbol.Outlined.Rounded(
                            icon = MaterialSymbols.CHEVRON_RIGHT,
                            size = 14.dp,
                            tint = pillContentColor,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HeroPillButton(
                    text = strings.homeQuickAdd,
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onQuickAddClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HeroPillButton(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = backgroundColor,
        shape = CircleShape,
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = actionText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onActionClick)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PocketPreviewCard(
    pocket: HomePocketPreview,
    onClick: () -> Unit,
) {
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            pocket.containerColor,
            pocket.accentColor.copy(alpha = 0.22f),
        ),
    )

    Surface(
        color = pocket.containerColor,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(16.dp),
        ) {
            Text(
                text = pocket.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = pocket.contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = pocket.balance,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = pocket.contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = CircleShape,
            ) {
                Text(
                    text = pocket.badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun TransactionPreviewRow(
    transaction: HomeTransactionPreview,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(transaction.avatarColor),
            contentAlignment = Alignment.Center,
        ) {
            MaterialSymbol.Filled.Rounded(
                icon = transaction.icon,
                weight = FontWeight.Medium,
                size = 20.dp,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = transaction.subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = transaction.amount,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (transaction.isIncome) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.error
            },
        )
    }
}
