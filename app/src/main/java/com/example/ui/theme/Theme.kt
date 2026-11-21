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
    primary = DeepBurgundy,
    onPrimary = Color.White,
    primaryContainer = BlushPink,
    onPrimaryContainer = DeepBurgundy,
    secondary = SoftRose,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5EE),
    onSecondaryContainer = VelvetBurgundy,
    tertiary = ChampagneGold,
    onTertiary = Color.White,
    tertiaryContainer = SoftGold,
    onTertiaryContainer = InkPlum,
    background = WarmCream,
    onBackground = InkPlum,
    surface = PaleBlush,
    onSurface = InkPlum,
    surfaceVariant = Color(0xFFF6E6EC),
    onSurfaceVariant = MutedMauve,
    outline = SoftOutlineLight,
    error = ErrorCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF49BB4),
    onPrimary = VelvetBurgundy,
    primaryContainer = DeepBurgundy,
    onPrimaryContainer = BlushPink,
    secondary = VibrantRose,
    onSecondary = Color.White,
    secondaryContainer = DarkElevatedPlum,
    onSecondaryContainer = BlushPink,
    tertiary = SoftGold,
    onTertiary = MidnightPlum,
    tertiaryContainer = Color(0xFF4D3812),
    onTertiaryContainer = SoftGold,
    background = MidnightPlum,
    onBackground = Color(0xFFFFEEF3),
    surface = DarkSurfacePlum,
    onSurface = Color(0xFFFFEEF3),
    surfaceVariant = DarkElevatedPlum,
    onSurfaceVariant = Color(0xFFD8B7C2),
    outline = SoftOutlineDark,
    error = Color(0xFFFF8A9B),
    onError = MidnightPlum
)

val ForeverShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ForeverAsOneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ForeverShapes,
        content = content
    )
}
