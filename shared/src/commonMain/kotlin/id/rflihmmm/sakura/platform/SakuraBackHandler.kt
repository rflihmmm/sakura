package id.rflihmmm.sakura.platform

import androidx.compose.runtime.Composable

@Composable
expect fun SakuraBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)
