package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.AppThemeMode

@Immutable
data class LeafExtendedColors(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val bodyInk: Color,
    val sageGlowAccent: Color,
    val primaryButtonBorder: Color,
    val activeHaloStart: Color,
    val activeHaloEnd: Color,
    val mintBadgeBg: Color,
    val mintBadgeInk: Color,
    val coralBadgeBg: Color,
    val coralBadgeInk: Color,
    val skyBadgeBg: Color,
    val skyBadgeInk: Color,
    val amberBadgeBg: Color,
    val amberBadgeInk: Color
)

private val LightExtendedColors = LeafExtendedColors(
    isDark = false,
    canvasTop = SageCanvasTop,
    canvasMid = SageCanvasMid,
    canvasBottom = SageCanvasBottom,
    bodyInk = BodyInk,
    sageGlowAccent = SageGlowAccent,
    primaryButtonBorder = SageGlowAccent,
    activeHaloStart = ActiveHaloMintStart,
    activeHaloEnd = ActiveHaloMintEnd,
    mintBadgeBg = MintBadgeBg,
    mintBadgeInk = MintBadgeInk,
    coralBadgeBg = CoralBadgeBg,
    coralBadgeInk = ErrorCoral,
    skyBadgeBg = SkyBadgeBg,
    skyBadgeInk = SkyBadgeInk,
    amberBadgeBg = AmberBadgeBg,
    amberBadgeInk = AmberBadgeInk
)

private val DarkExtendedColors = LeafExtendedColors(
    isDark = true,
    canvasTop = DarkCanvasTop,
    canvasMid = DarkCanvasMid,
    canvasBottom = DarkCanvasBottom,
    bodyInk = DarkBodyInk,
    sageGlowAccent = DarkGlowAccent,
    primaryButtonBorder = DarkPrimaryInk,
    activeHaloStart = DarkActiveHaloStart,
    activeHaloEnd = DarkActiveHaloEnd,
    mintBadgeBg = DarkMonoBadgeBg,
    mintBadgeInk = DarkMonoBadgeInk,
    coralBadgeBg = DarkMonoBadgeBg,
    coralBadgeInk = DarkMonoBadgeInk,
    skyBadgeBg = DarkMonoBadgeBg,
    skyBadgeInk = DarkMonoBadgeInk,
    amberBadgeBg = DarkMonoBadgeBg,
    amberBadgeInk = DarkMonoBadgeInk
)

private val LocalLeafExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object LeafTheme {
    val colors: LeafExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLeafExtendedColors.current
}

private val LeafLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = PureWhite,
    primaryContainer = ActiveHaloMintEnd,
    onPrimaryContainer = ForestEmerald,
    secondary = MintBadgeInk,
    onSecondary = PureWhite,
    secondaryContainer = MintBadgeBg,
    onSecondaryContainer = MintBadgeInk,
    tertiary = VerifiedBlue,
    onTertiary = PureWhite,
    background = SageCanvasTop,
    onBackground = CharcoalInk,
    surface = PureWhite,
    onSurface = CharcoalInk,
    surfaceVariant = SoftPillSurface,
    onSurfaceVariant = MutedGray,
    outline = SubtleBorder,
    outlineVariant = DragHandleColor,
    error = ErrorCoral,
    onError = PureWhite,
    errorContainer = CoralBadgeBg,
    onErrorContainer = ErrorCoral
)

private val LeafDarkColorScheme = darkColorScheme(
    primary = DarkPrimaryInk,
    onPrimary = DarkCanvasTop,
    primaryContainer = DarkActiveHaloEnd,
    onPrimaryContainer = DarkPrimaryInk,
    secondary = DarkPrimaryInk,
    onSecondary = DarkCanvasTop,
    secondaryContainer = DarkPillSurface,
    onSecondaryContainer = DarkPrimaryInk,
    tertiary = DarkPrimaryInk,
    onTertiary = DarkCanvasTop,
    background = DarkCanvasTop,
    onBackground = DarkPrimaryInk,
    surface = DarkCardSurface,
    onSurface = DarkPrimaryInk,
    surfaceVariant = DarkPillSurface,
    onSurfaceVariant = DarkMutedGray,
    outline = DarkSubtleBorder,
    outlineVariant = DarkDragHandle,
    error = DarkErrorCoral,
    onError = DarkCanvasTop,
    errorContainer = DarkErrorBg,
    onErrorContainer = DarkErrorCoral
)

@Composable
fun LeafPdfTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) LeafDarkColorScheme else LeafLightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalLeafExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
