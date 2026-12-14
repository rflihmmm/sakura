package id.rflihmmm.sakura.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import dev.vicart.compose.material.symbols.SymbolIcon
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.nav_analytics
import sakura.shared.generated.resources.nav_budgets
import sakura.shared.generated.resources.nav_history
import sakura.shared.generated.resources.nav_home
import sakura.shared.generated.resources.nav_pockets

enum class SakuraDestination(
    val labelRes: StringResource,
    val symbol: SymbolIcon,
) {
    HOME(Res.string.nav_home, MaterialSymbols.HOME),
    HISTORY(Res.string.nav_history, MaterialSymbols.CALENDAR_MONTH),
    BUDGETS(Res.string.nav_budgets, MaterialSymbols.SAVINGS),
    ANALYTICS(Res.string.nav_analytics, MaterialSymbols.BAR_CHART),
    POCKETS(Res.string.nav_pockets, MaterialSymbols.ACCOUNT_BALANCE_WALLET),
}

@Composable
fun SakuraBottomNavBar(
    selectedDestination: SakuraDestination,
    onSelectDestination: (SakuraDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SakuraDestination.entries.forEach { destination ->
                    SakuraNavItem(
                        destination = destination,
                        selected = destination == selectedDestination,
                        onClick = { onSelectDestination(destination) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SakuraNavItem(
    destination: SakuraDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        label = "navPillColor",
    )
    val pillWidth by animateDpAsState(
        targetValue = if (selected) 56.dp else 44.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navPillWidth",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "navIconTint",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(pillWidth)
                .height(32.dp)
                .clip(CircleShape)
                .background(pillColor),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                MaterialSymbol.Filled.Rounded(
                    icon = destination.symbol,
                    weight = FontWeight.SemiBold,
                    size = 22.dp,
                    tint = iconTint,
                )
            } else {
                MaterialSymbol.Outlined.Rounded(
                    icon = destination.symbol,
                    weight = FontWeight.Normal,
                    size = 22.dp,
                    tint = iconTint,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(destination.labelRes),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
