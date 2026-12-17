package id.rflihmmm.sakura.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.SakuraSubPageTopBar

@Composable
fun RestoreBackupScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding(),
    ) {
        SakuraSubPageTopBar(
            title = strings.settingsRestoreBackup,
            onBackClick = onBackClick,
        )
        Box(modifier = Modifier.fillMaxSize())
    }
}
