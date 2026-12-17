package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LeafLightColorScheme = lightColorScheme(
    primary = CharcoalInk,
    onPrimary = PureWhite,
    primaryContainer = ActiveHaloMintEnd,
    onPrimaryContainer = CharcoalInk,
    secondary = ForestEmerald,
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

@Composable
fun LeafPdfTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LeafLightColorScheme,
        typography = AppTypography,
        content = content
    )
}
