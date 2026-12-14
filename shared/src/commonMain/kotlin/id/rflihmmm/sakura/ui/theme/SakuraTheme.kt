package id.rflihmmm.sakura.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SakuraPrimary = Color(0xFFC83E6B)
val SakuraOnPrimary = Color(0xFFFFFFFF)
val SakuraPrimaryContainer = Color(0xFFFFD9E2)
val SakuraOnPrimaryContainer = Color(0xFF3E001D)

val SakuraSecondary = Color(0xFF7A535D)
val SakuraSecondaryContainer = Color(0xFFF6DCE2)
val SakuraOnSecondaryContainer = Color(0xFF2E151C)

val SakuraTertiary = Color(0xFF256A4C)
val SakuraTertiaryContainer = Color(0xFFC7F2DA)
val SakuraOnTertiaryContainer = Color(0xFF002114)

val SakuraSurface = Color(0xFFFFF8F8)
val SakuraSurfaceContainerLow = Color(0xFFFDF1F4)
val SakuraSurfaceContainer = Color(0xFFF8E8EC)
val SakuraSurfaceContainerHigh = Color(0xFFF2DCE2)
val SakuraOnSurface = Color(0xFF22191C)
val SakuraOnSurfaceVariant = Color(0xFF524347)
val SakuraOutline = Color(0xFF847377)
val SakuraOutlineVariant = Color(0xFFD7C2C7)
val SakuraError = Color(0xFFBA1A1A)

private val SakuraLightColorScheme = lightColorScheme(
    primary = SakuraPrimary,
    onPrimary = SakuraOnPrimary,
    primaryContainer = SakuraPrimaryContainer,
    onPrimaryContainer = SakuraOnPrimaryContainer,
    secondary = SakuraSecondary,
    onSecondary = Color.White,
    secondaryContainer = SakuraSecondaryContainer,
    onSecondaryContainer = SakuraOnSecondaryContainer,
    tertiary = SakuraTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SakuraTertiaryContainer,
    onTertiaryContainer = SakuraOnTertiaryContainer,
    background = SakuraSurface,
    onBackground = SakuraOnSurface,
    surface = SakuraSurface,
    onSurface = SakuraOnSurface,
    onSurfaceVariant = SakuraOnSurfaceVariant,
    surfaceContainerLow = SakuraSurfaceContainerLow,
    surfaceContainer = SakuraSurfaceContainer,
    surfaceContainerHigh = SakuraSurfaceContainerHigh,
    outline = SakuraOutline,
    outlineVariant = SakuraOutlineVariant,
    error = SakuraError,
    onError = Color.White,
)

@Composable
fun SakuraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SakuraLightColorScheme,
        content = content,
    )
}
