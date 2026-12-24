package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RumivoDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = OnGoldDark,
    primaryContainer = DeepAntiqueGold,
    onPrimaryContainer = TextIvory,
    secondary = ImperialRose,
    onSecondary = TextIvory,
    secondaryContainer = RoyalBlueElevated,
    onSecondaryContainer = LightChampagneGold,
    tertiary = StudioCyan,
    onTertiary = RoyalNavyDeep,
    background = RoyalNavyBg,
    onBackground = TextIvory,
    surface = RoyalBlueSurface,
    onSurface = TextIvory,
    surfaceVariant = RoyalBlueElevated,
    onSurfaceVariant = TextSilverBlue,
    outline = RoyalBlueBorder,
    outlineVariant = GoldBorderGlow,
    error = AlertCrimson,
    onError = TextIvory
)

val RumivoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RumivoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RumivoDarkColorScheme,
        typography = Typography,
        shapes = RumivoShapes,
        content = content
    )
}
