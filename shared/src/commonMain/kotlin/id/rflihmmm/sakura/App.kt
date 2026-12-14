package id.rflihmmm.sakura

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.ui.home.HomeScreen
import id.rflihmmm.sakura.ui.navigation.SakuraBottomNavBar
import id.rflihmmm.sakura.ui.navigation.SakuraDestination
import id.rflihmmm.sakura.ui.theme.SakuraTheme
import org.jetbrains.compose.resources.stringResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.action_record

@Composable
@Preview
fun App() {
    SakuraTheme {
        var selectedDestination by remember { mutableStateOf(SakuraDestination.HOME) }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            bottomBar = {
                SakuraBottomNavBar(
                    selectedDestination = selectedDestination,
                    onSelectDestination = { selectedDestination = it },
                )
            },
            floatingActionButton = {
                if (selectedDestination == SakuraDestination.HOME) {
                    ExtendedFloatingActionButton(
                        onClick = { /* UI-only placeholder */ },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.ADD,
                                weight = FontWeight.Bold,
                                size = 20.dp,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(Res.string.action_record),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                    )
                }
            },
        ) { innerPadding ->
            when (selectedDestination) {
                SakuraDestination.HOME -> {
                    HomeScreen(
                        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                        onManagePocketsClick = { selectedDestination = SakuraDestination.POCKETS },
                        onSeeAllTransactionsClick = { selectedDestination = SakuraDestination.HISTORY },
                    )
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(selectedDestination.labelRes),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
