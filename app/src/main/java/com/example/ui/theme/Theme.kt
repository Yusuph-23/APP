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
data class LedgerColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val chartGrid: Color,
    val brass: Color,
    val slate: Color
)

val LocalLedgerColors = staticCompositionLocalOf {
    LedgerColors(
        income = IncomeGreenLight,
        incomeContainer = IncomeContainerLight,
        expense = ExpenseCoralLight,
        expenseContainer = ExpenseContainerLight,
        warning = WarningAmberLight,
        warningContainer = WarningContainerLight,
        chartGrid = OutlineSubtle,
        brass = BrassSecondary,
        slate = SlateTertiary
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = BrassSecondary,
    onSecondary = BrassOnSecondary,
    secondaryContainer = BrassSecondaryContainer,
    onSecondaryContainer = BrassOnSecondaryContainer,
    tertiary = SlateTertiary,
    onTertiary = SlateOnTertiary,
    tertiaryContainer = SlateTertiaryContainer,
    onTertiaryContainer = SlateOnTertiaryContainer,
    background = AlabasterBackground,
    onBackground = InkOnBackground,
    surface = AlabasterSurface,
    onSurface = InkOnBackground,
    surfaceVariant = AlabasterSurfaceContainer,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterSurfaceLow,
    surfaceContainer = AlabasterSurfaceContainer,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    outline = OutlineSubtle,
    outlineVariant = AlabasterSurfaceHigh,
    error = ExpenseCoralLight,
    onError = Color.White,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCoralLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = MintOnPrimaryDark,
    primaryContainer = MintPrimaryContainerDark,
    onPrimaryContainer = MintOnPrimaryContainerDark,
    secondary = ChampagneSecondaryDark,
    onSecondary = ChampagneOnSecondaryDark,
    secondaryContainer = ChampagneSecondaryContainerDark,
    onSecondaryContainer = ChampagneOnSecondaryContainerDark,
    tertiary = SkySlateTertiaryDark,
    onTertiary = SkySlateOnTertiaryDark,
    tertiaryContainer = SkySlateTertiaryContainerDark,
    onTertiaryContainer = SkySlateOnTertiaryContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = AlabasterOnDark,
    surface = ObsidianSurfaceDark,
    onSurface = AlabasterOnDark,
    surfaceVariant = ObsidianSurfaceContainerDark,
    onSurfaceVariant = AshMutedDark,
    surfaceContainerLowest = ObsidianBackgroundDark,
    surfaceContainerLow = ObsidianSurfaceLowDark,
    surfaceContainer = ObsidianSurfaceContainerDark,
    surfaceContainerHigh = ObsidianSurfaceHighDark,
    outline = OutlineDark,
    outlineVariant = ObsidianSurfaceHighDark,
    error = ExpenseCoralDark,
    onError = Color(0xFF440B06),
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ExpenseCoralDark
)

private val VaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VaultLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) {
        LedgerColors(
            income = IncomeGreenDark,
            incomeContainer = IncomeContainerDark,
            expense = ExpenseCoralDark,
            expenseContainer = ExpenseContainerDark,
            warning = WarningAmberDark,
            warningContainer = WarningContainerDark,
            chartGrid = OutlineDark,
            brass = ChampagneSecondaryDark,
            slate = SkySlateTertiaryDark
        )
    } else {
        LedgerColors(
            income = IncomeGreenLight,
            incomeContainer = IncomeContainerLight,
            expense = ExpenseCoralLight,
            expenseContainer = ExpenseContainerLight,
            warning = WarningAmberLight,
            warningContainer = WarningContainerLight,
            chartGrid = OutlineSubtle,
            brass = BrassSecondary,
            slate = SlateTertiary
        )
    }

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VaultShapes,
            content = content
        )
    }
}
