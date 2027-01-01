package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = BotanicalGreen,
    onPrimary = Color.White,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = OnSoftMint,
    secondary = AmberGold,
    onSecondary = Color.White,
    secondaryContainer = CreamContainer,
    onSecondaryContainer = OnCreamContainer,
    tertiary = KraftBrown,
    onTertiary = Color.White,
    tertiaryContainer = KraftContainer,
    onTertiaryContainer = OnKraftContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusHighDrop,
    onError = Color.White,
    errorContainer = Color(0xFFFDE8E7),
    onErrorContainer = Color(0xFF6B1410)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FD345),
    onPrimary = Color(0xFF07340E),
    primaryContainer = Color(0xFF1A4B20),
    onPrimaryContainer = Color(0xFFD5F5CB),
    secondary = Color(0xFFF7BC37),
    onSecondary = Color(0xFF3E2600),
    secondaryContainer = Color(0xFF513400),
    onSecondaryContainer = Color(0xFFFFE6A8),
    tertiary = Color(0xFFD7A26B),
    onTertiary = Color(0xFF3D2307),
    tertiaryContainer = Color(0xFF523212),
    onTertiaryContainer = Color(0xFFF5DECB),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF2736B),
    onError = Color(0xFF4F0E0A),
    errorContainer = Color(0xFF691813),
    onErrorContainer = Color(0xFFFADAD8)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartPackFoodTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
