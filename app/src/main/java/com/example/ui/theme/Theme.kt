package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val GridmindExcelColorScheme = lightColorScheme(
    primary = ExcelGreen,
    onPrimary = PureWhite,
    primaryContainer = ExcelMintTint,
    onPrimaryContainer = ExcelDarkGreen,
    secondary = ExcelLightGreen,
    onSecondary = PureWhite,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = FormulaBlue,
    onTertiary = PureWhite,
    background = AppBackground,
    onBackground = InkPrimary,
    surface = SheetSurface,
    onSurface = InkPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = AppBackground,
    surfaceContainer = HeaderBg,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = ExcelMintTint,
    outline = GridLineGray,
    outlineVariant = ExcelMintBorder,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorBg,
    onErrorContainer = ErrorRed
)

private val GridmindShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GridmindTheme(
    darkStatusBarIcons: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkStatusBarIcons
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = GridmindExcelColorScheme,
        typography = GridmindTypography,
        shapes = GridmindShapes,
        content = content
    )
}
