package id.rflihmmm.sakura

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import id.rflihmmm.sakura.ui.navigation.SakuraBottomNavBar
import id.rflihmmm.sakura.ui.navigation.SakuraDestination
import id.rflihmmm.sakura.ui.theme.SakuraTheme
import org.jetbrains.compose.resources.stringResource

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
        ) { innerPadding ->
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
