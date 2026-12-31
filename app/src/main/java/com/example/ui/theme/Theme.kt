package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ChessBoardColors(
    val lightSquare: Color,
    val darkSquare: Color,
    val frame: Color,
    val selectedTint: Color,
    val lastMoveTint: Color,
    val checkGlow: Color,
    val dotOnLight: Color,
    val dotOnDark: Color
)

val LocalChessBoardColors = staticCompositionLocalOf {
    ChessBoardColors(
        lightSquare = BoardLightSquare,
        darkSquare = BoardDarkSquare,
        frame = BoardFrameLight,
        selectedTint = SquareSelectedTint,
        lastMoveTint = SquareLastMoveTint,
        checkGlow = CheckGlowColor,
        dotOnLight = LegalDotLight,
        dotOnDark = LegalDotDark
    )
}

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = ParchmentSurface,
    primaryContainer = Color(0xFFD5E1D9),
    onPrimaryContainer = ForestGreen,
    secondary = WarmGold,
    onSecondary = EspressoInk,
    secondaryContainer = Color(0xFFF3E7CE),
    onSecondaryContainer = EspressoInk,
    error = WarmCrimson,
    onError = ParchmentSurface,
    background = ParchmentBg,
    onBackground = EspressoInk,
    surface = ParchmentSurface,
    onSurface = EspressoInk,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = LightBorder,
    outlineVariant = Color(0xFFE7E0D3)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB099),
    onPrimary = Color(0xFF102118),
    primaryContainer = ForestGreen,
    onPrimaryContainer = Color(0xFFD8E6DD),
    secondary = WarmGold,
    onSecondary = Color(0xFF23190B),
    secondaryContainer = Color(0xFF3E3220),
    onSecondaryContainer = Color(0xFFF3E3C2),
    error = Color(0xFFE76E57),
    onError = Color(0xFF2C0B06),
    background = ObsidianBg,
    onBackground = IvoryInk,
    surface = ObsidianSurface,
    onSurface = IvoryInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedIvoryInk,
    outline = DarkBorder,
    outlineVariant = Color(0xFF252B26)
)

@Composable
fun ChessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val boardColors = if (darkTheme) {
        ChessBoardColors(
            lightSquare = BoardLightSquareDark,
            darkSquare = BoardDarkSquareDark,
            frame = BoardFrameDark,
            selectedTint = SquareSelectedTint,
            lastMoveTint = SquareLastMoveTint,
            checkGlow = CheckGlowColor,
            dotOnLight = LegalDotLight,
            dotOnDark = LegalDotDark
        )
    } else {
        ChessBoardColors(
            lightSquare = BoardLightSquare,
            darkSquare = BoardDarkSquare,
            frame = BoardFrameLight,
            selectedTint = SquareSelectedTint,
            lastMoveTint = SquareLastMoveTint,
            checkGlow = CheckGlowColor,
            dotOnLight = LegalDotLight,
            dotOnDark = LegalDotDark
        )
    }

    CompositionLocalProvider(LocalChessBoardColors provides boardColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChessTypography,
            content = content
        )
    }
}
