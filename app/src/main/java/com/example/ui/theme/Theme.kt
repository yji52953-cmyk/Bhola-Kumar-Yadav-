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

private val LightColorScheme = lightColorScheme(
    primary = HarvestGreen,
    onPrimary = Color.White,
    primaryContainer = HarvestGreenContainer,
    onPrimaryContainer = OnHarvestGreenContainer,
    secondary = SaffronAccent,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = TealCrop,
    onTertiary = Color.White,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = OnTealContainer,
    background = CreamCanvas,
    onBackground = SoilInk,
    surface = CardWhite,
    onSurface = SoilInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedBark,
    outline = OutlineStone
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGreenPrimary,
    onPrimary = Color(0xFF062909),
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = DarkSaffron,
    onSecondary = Color(0xFF3E1800),
    secondaryContainer = DarkSaffronContainer,
    onSecondaryContainer = Color(0xFFFFE0B2),
    tertiary = Color(0xFF80CBC4),
    onTertiary = Color(0xFF002521),
    background = DarkCanvas,
    onBackground = Color(0xFFECEFE8),
    surface = DarkSurface,
    onSurface = Color(0xFFECEFE8),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB8C2B3),
    outline = Color(0xFF3D4938)
)

val KisanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KisanBazaarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = KisanShapes,
        content = content
    )
}
