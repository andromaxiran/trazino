package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

@Immutable
data class TarazinoSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LocalTarazinoColors = staticCompositionLocalOf {
    TarazinoSemanticColors(
        income = Emerald600,
        incomeContainer = Emerald100,
        expense = Rose600,
        expenseContainer = Rose100,
        warning = Gold500,
        warningContainer = Gold100,
        heroStart = Navy900,
        heroEnd = Navy700,
        heroAccent = Emerald400,
        cardBorder = LightOutline,
        isDark = false
    )
}

private val LightColors = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Navy900,
    secondary = Emerald600,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F7F1),
    onSecondaryContainer = Emerald900,
    tertiary = Gold500,
    onTertiary = Navy950,
    tertiaryContainer = Gold100,
    onTertiaryContainer = Color(0xFF78350F),
    error = Rose600,
    onError = Color.White,
    errorContainer = Rose100,
    onErrorContainer = Color(0xFF881337),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE8EEF5)
)

private val DarkColors = darkColorScheme(
    primary = Emerald400,
    onPrimary = Navy950,
    primaryContainer = Emerald900,
    onPrimaryContainer = Emerald100,
    secondary = Emerald500,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF0E332B),
    onSecondaryContainer = Emerald100,
    tertiary = Gold400,
    onTertiary = Navy950,
    tertiaryContainer = Color(0xFF3E2C0A),
    onTertiaryContainer = Gold100,
    error = Rose400,
    onError = Navy950,
    errorContainer = Color(0xFF421221),
    onErrorContainer = Rose100,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1A2D46)
)

private val TarazinoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object TarazinoThemeExtras {
    val colors: TarazinoSemanticColors
        @Composable get() = LocalTarazinoColors.current
}

@Composable
fun TarazinoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val semantic = if (dark) {
        TarazinoSemanticColors(
            income = Emerald400,
            incomeContainer = Color(0xFF0D3327),
            expense = Rose400,
            expenseContainer = Color(0xFF3F1322),
            warning = Gold400,
            warningContainer = Color(0xFF3B2A0C),
            heroStart = Color(0xFF0D2545),
            heroEnd = Color(0xFF083A33),
            heroAccent = Emerald400,
            cardBorder = DarkOutline,
            isDark = true
        )
    } else {
        TarazinoSemanticColors(
            income = Emerald600,
            incomeContainer = Emerald100,
            expense = Rose600,
            expenseContainer = Rose100,
            warning = Color(0xFFD97706),
            warningContainer = Gold100,
            heroStart = Navy900,
            heroEnd = Color(0xFF0E4A42),
            heroAccent = Emerald400,
            cardBorder = LightOutline,
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalTarazinoColors provides semantic
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = TarazinoTypography,
            shapes = TarazinoShapes,
            content = content
        )
    }
}
