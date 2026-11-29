package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NovaLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F2E0),
    onPrimaryContainer = ForestGreenDeep,
    secondary = SkyBlue,
    onSecondary = Color.White,
    secondaryContainer = SkyBlueSoft,
    onSecondaryContainer = Color(0xFF073B57),
    tertiary = NovaPurple,
    onTertiary = Color.White,
    tertiaryContainer = NovaPurpleSoft,
    onTertiaryContainer = Color(0xFF2E1065),
    background = SoftIvory,
    onBackground = InkCharcoal,
    surface = SoftIvory,
    onSurface = InkCharcoal,
    surfaceVariant = WarmIvory,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = IvoryCard,
    surfaceContainer = WarmIvory,
    surfaceContainerHigh = Color(0xFFE9E4D8),
    outline = IvoryOutline,
    error = ErrorCrimson,
    onError = Color.White
)

private val NovaDarkColorScheme = darkColorScheme(
    primary = ForestGreenMint,
    onPrimary = ForestGreenDeep,
    primaryContainer = ForestGreen,
    onPrimaryContainer = Color(0xFFD5F2E0),
    secondary = SkyBlueDark,
    onSecondary = Color(0xFF04263A),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = SkyBlueSoft,
    tertiary = NovaPurpleBright,
    onTertiary = Color(0xFF240B52),
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = NovaPurpleSoft,
    background = ObsidianForest,
    onBackground = IvoryInk,
    surface = DeepPineSurface,
    onSurface = IvoryInk,
    surfaceVariant = PineCardSurface,
    onSurfaceVariant = IvoryInkMuted,
    surfaceContainerLow = DeepPineSurface,
    surfaceContainer = PineCardSurface,
    surfaceContainerHigh = Color(0xFF23382F),
    outline = PineOutline,
    error = ErrorCrimsonDark,
    onError = Color(0xFF690005)
)

val NovaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NovaLearnTheme(
    themeMode: String = "system",
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) NovaDarkColorScheme else NovaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = novaTypography(isArabic = isArabic),
        shapes = NovaShapes,
        content = content
    )
}
