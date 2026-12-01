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

private val LightLedgerColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SlateTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = SlateTealContainer,
    onSecondaryContainer = OnSlateTealContainer,
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = CreamBackground,
    onBackground = InkCharcoal,
    surface = LedgerCardWhite,
    onSurface = InkCharcoal,
    surfaceVariant = WarmPaperVariant,
    onSurfaceVariant = SlateMuted,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline,
    error = ExpenseRose,
    onError = Color.White,
    errorContainer = ExpenseRoseContainer,
    onErrorContainer = ExpenseRose
)

private val DarkLedgerColors = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = Color(0xFF04261B),
    primaryContainer = MintContainerDark,
    onPrimaryContainer = OnMintContainerDark,
    secondary = MintPrimaryDark,
    onSecondary = Color(0xFF04261B),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = InkLight,
    tertiary = GoldAccentDark,
    onTertiary = Color(0xFF2D1902),
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = OnGoldContainerDark,
    background = DarkPineBackground,
    onBackground = InkLight,
    surface = DarkSurfaceCard,
    onSurface = InkLight,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = MutedLight,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = ExpenseCoralDark,
    onError = Color(0xFF3E0A0A),
    errorContainer = ExpenseCoralContainerDark,
    onErrorContainer = ExpenseCoralDark
)

val MessKhataShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MessKhataTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkLedgerColors else LightLedgerColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MessKhataShapes,
        content = content
    )
}
