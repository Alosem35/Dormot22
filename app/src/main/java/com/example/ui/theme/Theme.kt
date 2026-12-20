package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.data.ReadingTheme

private val LightDermColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = TealDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4ECEB),
    onSecondaryContainer = LightOnSurface,
    tertiary = ChampagneGoldLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = RoseAccent,
    onError = Color.White
)

private val WarmDermColorScheme = lightColorScheme(
    primary = Color(0xFF0D5F58),
    onPrimary = Color.White,
    primaryContainer = WarmTealContainer,
    onPrimaryContainer = TealOnContainerLight,
    secondary = WarmBrass,
    onSecondary = Color.White,
    secondaryContainer = WarmSurfaceVariant,
    onSecondaryContainer = WarmOnSurface,
    tertiary = WarmBrass,
    onTertiary = Color.White,
    background = WarmBackground,
    onBackground = WarmOnSurface,
    surface = WarmSurface,
    onSurface = WarmOnSurface,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = WarmOnSurfaceVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = RoseAccent,
    onError = Color.White
)

private val DarkDermColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = ChampagneGoldDark,
    onTertiary = Color(0xFF3E2908),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519)
)

@Composable
fun DermNotesTheme(
    readingTheme: ReadingTheme = ReadingTheme.LIGHT,
    forceDarkStatusBar: Boolean = false,
    forceDarkNavBar: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when (readingTheme) {
        ReadingTheme.LIGHT -> LightDermColorScheme
        ReadingTheme.WARM -> WarmDermColorScheme
        ReadingTheme.DARK -> DarkDermColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val isLightTheme = readingTheme != ReadingTheme.DARK
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = isLightTheme && !forceDarkStatusBar
            insetsController.isAppearanceLightNavigationBars = isLightTheme && !forceDarkNavBar
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DermTypography,
            content = content
        )
    }
}
