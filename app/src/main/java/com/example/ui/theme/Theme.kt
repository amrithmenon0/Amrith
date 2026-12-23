package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorShiftHighest = androidx.compose.ui.graphics.Color(0xFF312B22)

private val SillageDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = BurnishedGoldBright,
    secondary = SmokedBronze,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianContainerHigh,
    onSecondaryContainer = ChampagneText,
    tertiary = ClimateVersatileSage,
    onTertiary = ObsidianVoid,
    tertiaryContainer = ClimateVersatileContainer,
    onTertiaryContainer = ChampagneText,
    background = ObsidianVoid,
    onBackground = ChampagneText,
    surface = ObsidianVoid,
    onSurface = ChampagneText,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = SmokedBronze,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = ColorShiftHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = CriteriaExcludeCrimson,
    onError = ObsidianVoid,
    errorContainer = CriteriaExcludeContainer,
    onErrorContainer = ChampagneText
)

val SillageShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SillageTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = SillageDarkColorScheme,
        typography = SillageTypography,
        shapes = SillageShapes,
        content = content
    )
}
