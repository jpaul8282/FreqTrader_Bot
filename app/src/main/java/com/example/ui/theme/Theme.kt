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
import androidx.compose.ui.unit.dp

@Immutable
data class TradingSemanticColors(
    val profit: Color,
    val profitContainer: Color,
    val onProfitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val onLossContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

val LocalTradingColors = staticCompositionLocalOf {
    TradingSemanticColors(
        profit = EmeraldProfit,
        profitContainer = EmeraldProfitContainer,
        onProfitContainer = OnEmeraldProfit,
        loss = CoralLoss,
        lossContainer = CoralLossContainer,
        onLossContainer = OnCoralLoss,
        warning = AmberWarning,
        warningContainer = AmberWarningContainer,
        onWarningContainer = OnAmberWarning,
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = EmeraldProfit,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldProfitContainer,
    onSecondaryContainer = OnEmeraldProfit,
    tertiary = AmberWarning,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberWarningContainer,
    onTertiaryContainer = OnAmberWarning,
    error = CoralLoss,
    onError = Color.White,
    errorContainer = CoralLossContainer,
    onErrorContainer = OnCoralLoss,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = OnLightPrimaryContainer,
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FreqtradeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Use intentional Quant Terminal colors (disabled dynamicColor so profit/loss semantics stay razor sharp)
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val tradingColors = if (darkTheme) {
        TradingSemanticColors(
            profit = EmeraldProfit,
            profitContainer = EmeraldProfitContainer,
            onProfitContainer = OnEmeraldProfit,
            loss = CoralLoss,
            lossContainer = CoralLossContainer,
            onLossContainer = OnCoralLoss,
            warning = AmberWarning,
            warningContainer = AmberWarningContainer,
            onWarningContainer = OnAmberWarning,
        )
    } else {
        TradingSemanticColors(
            profit = Color(0xFF059669),
            profitContainer = Color(0xFFD1FAE5),
            onProfitContainer = Color(0xFF065F46),
            loss = Color(0xFFE11D48),
            lossContainer = Color(0xFFFFE4E6),
            onLossContainer = Color(0xFF881337),
            warning = Color(0xFFD97706),
            warningContainer = Color(0xFFFEF3C7),
            onWarningContainer = Color(0xFF78350F),
        )
    }

    CompositionLocalProvider(LocalTradingColors provides tradingColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
