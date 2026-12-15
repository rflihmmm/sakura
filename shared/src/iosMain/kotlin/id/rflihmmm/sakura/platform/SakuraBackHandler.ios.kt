package id.rflihmmm.sakura.platform

import androidx.compose.runtime.Composable

@Composable
actual fun SakuraBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // No system back button on iOS
}
