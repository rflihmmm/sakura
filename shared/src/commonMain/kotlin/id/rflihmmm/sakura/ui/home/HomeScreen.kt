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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import dev.vicart.compose.material.symbols.SymbolIcon
import org.jetbrains.compose.resources.stringResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.action_manage
import sakura.shared.generated.resources.action_see_all
import sakura.shared.generated.resources.app_name
import sakura.shared.generated.resources.home_greeting
import sakura.shared.generated.resources.home_my_pockets
import sakura.shared.generated.resources.home_quick_add
import sakura.shared.generated.resources.home_recent_transactions
import sakura.shared.generated.resources.home_remaining_plan
import sakura.shared.generated.resources.home_total_balance
import sakura.shared.generated.resources.home_transfer

data class HomePocketPreview(
    val name: String,
    val balance: String,
    val badge: String,
    val containerColor: Color,
    val contentColor: Color,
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
    userName: String = "Rafli",
    totalBalance: String = "Rp 14.850.000",
    remainingPlan: String = "Rp 1.420.000",
    onMenuClick: () -> Unit = {},
    onQuickAddClick: () -> Unit = {},
    onMovePocketClick: () -> Unit = {},
    onManagePocketsClick: () -> Unit = {},
    onSeeAllTransactionsClick: () -> Unit = {},
) {
    val pockets = listOf(
        HomePocketPreview(
            name = "Daily Pocket",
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
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            HomeTopBar(
                userName = userName,
                onMenuClick = onMenuClick,
            )
        }

        item {
            HeroBalanceCard(
                totalBalance = totalBalance,
                remainingPlan = remainingPlan,
                onQuickAddClick = onQuickAddClick,
                onMovePocketClick = onMovePocketClick,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }

        item {
            SectionHeader(
                title = stringResource(Res.string.home_my_pockets),
                actionText = stringResource(Res.string.action_manage),
                onActionClick = onManagePocketsClick,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(pockets) { pocket ->
                    PocketPreviewCard(pocket = pocket)
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(Res.string.home_recent_transactions),
                actionText = stringResource(Res.string.action_see_all),
                onActionClick = onSeeAllTransactionsClick,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }

        items(transactions) { tx ->
            TransactionPreviewRow(
                transaction = tx,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun HomeTopBar(
    userName: String,
    onMenuClick: () -> Unit,
) {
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
            MaterialSymbol.Filled.Rounded(
                icon = MaterialSymbols.LOCAL_FLORIST,
                weight = FontWeight.SemiBold,
                size = 20.dp,
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.home_greeting, userName),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.app_name),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier
                .size(width = 40.dp, height = 32.dp)
                .clip(CircleShape)
                .clickable(onClick = onMenuClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol.Filled.Rounded(
                    icon = MaterialSymbols.MENU,
                    weight = FontWeight.Bold,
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
    onQuickAddClick: () -> Unit,
    onMovePocketClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.primary),
    ) {
        // Decorative expressive blossom circles
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (-36).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
        )
        Box(
            modifier = Modifier
                .size(100.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 26.dp, y = 24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
        ) {
            Text(
                text = stringResource(Res.string.home_total_balance),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primaryContainer,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = totalBalance,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = Color.White,
                shape = CircleShape,
            ) {
                Text(
                    text = stringResource(Res.string.home_remaining_plan, remainingPlan),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroPillButton(
                    text = stringResource(Res.string.home_quick_add),
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onQuickAddClick,
                    modifier = Modifier.weight(1f),
                )
                HeroPillButton(
                    text = stringResource(Res.string.home_transfer),
                    backgroundColor = Color.White,
                    contentColor = MaterialTheme.colorScheme.primary,
                    onClick = onMovePocketClick,
                    modifier = Modifier.weight(1f),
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
private fun PocketPreviewCard(pocket: HomePocketPreview) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pocket.containerColor)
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
            color = Color.White,
            shape = CircleShape,
        ) {
            Text(
                text = pocket.badge,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = pocket.contentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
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
