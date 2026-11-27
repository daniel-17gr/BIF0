package com.example.bif0.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Expressive Light Tonal Palette — Deep Indigo/Violet primary, Soft Lavender secondary, Warm Peach/Coral tertiary
val ExpressivePrimaryLight = Color(0xFF4236C8)
val ExpressiveOnPrimaryLight = Color(0xFFFFFFFF)
val ExpressivePrimaryContainerLight = Color(0xFFE2DFFF)
val ExpressiveOnPrimaryContainerLight = Color(0xFF100069)

val ExpressiveSecondaryLight = Color(0xFF5D568E)
val ExpressiveOnSecondaryLight = Color(0xFFFFFFFF)
val ExpressiveSecondaryContainerLight = Color(0xFFE5DFFF)
val ExpressiveOnSecondaryContainerLight = Color(0xFF191246)

val ExpressiveTertiaryLight = Color(0xFFB74238)
val ExpressiveOnTertiaryLight = Color(0xFFFFFFFF)
val ExpressiveTertiaryContainerLight = Color(0xFFFFDAD5)
val ExpressiveOnTertiaryContainerLight = Color(0xFF410002)

val ExpressiveErrorLight = Color(0xFFBA1A1A)
val ExpressiveOnErrorLight = Color(0xFFFFFFFF)
val ExpressiveErrorContainerLight = Color(0xFFFFDAD6)
val ExpressiveOnErrorContainerLight = Color(0xFF410002)

val ExpressiveBackgroundLight = Color(0xFFFBF8FF)
val ExpressiveOnBackgroundLight = Color(0xFF1A1B23)
val ExpressiveSurfaceLight = Color(0xFFFBF8FF)
val ExpressiveOnSurfaceLight = Color(0xFF1A1B23)
val ExpressiveSurfaceVariantLight = Color(0xFFE3E0F0)
val ExpressiveOnSurfaceVariantLight = Color(0xFF464654)
val ExpressiveOutlineLight = Color(0xFF777685)
val ExpressiveOutlineVariantLight = Color(0xFFC7C5D5)

val ExpressiveSurfaceContainerLowestLight = Color(0xFFFFFFFF)
val ExpressiveSurfaceContainerLowLight = Color(0xFFF4F2FD)
val ExpressiveSurfaceContainerLight = Color(0xFFEEECF8)
val ExpressiveSurfaceContainerHighLight = Color(0xFFE8E6F3)
val ExpressiveSurfaceContainerHighestLight = Color(0xFFE2E0ED)

// Expressive Dark Tonal Palette
val ExpressivePrimaryDark = Color(0xFFC2C1FF)
val ExpressiveOnPrimaryDark = Color(0xFF1F009E)
val ExpressivePrimaryContainerDark = Color(0xFF2D22A8)
val ExpressiveOnPrimaryContainerDark = Color(0xFFE2DFFF)

val ExpressiveSecondaryDark = Color(0xFFC7C0FA)
val ExpressiveOnSecondaryDark = Color(0xFF2F285C)
val ExpressiveSecondaryContainerDark = Color(0xFF453E74)
val ExpressiveOnSecondaryContainerDark = Color(0xFFE5DFFF)

val ExpressiveTertiaryDark = Color(0xFFFFB4AA)
val ExpressiveOnTertiaryDark = Color(0xFF690005)
val ExpressiveTertiaryContainerDark = Color(0xFF912921)
val ExpressiveOnTertiaryContainerDark = Color(0xFFFFDAD5)

val ExpressiveErrorDark = Color(0xFFFFB4AB)
val ExpressiveOnErrorDark = Color(0xFF690005)
val ExpressiveErrorContainerDark = Color(0xFF93000A)
val ExpressiveOnErrorContainerDark = Color(0xFFFFDAD6)

val ExpressiveBackgroundDark = Color(0xFF12121A)
val ExpressiveOnBackgroundDark = Color(0xFFE5E4F0)
val ExpressiveSurfaceDark = Color(0xFF12121A)
val ExpressiveOnSurfaceDark = Color(0xFFE5E4F0)
val ExpressiveSurfaceVariantDark = Color(0xFF464654)
val ExpressiveOnSurfaceVariantDark = Color(0xFFC7C5D5)
val ExpressiveOutlineDark = Color(0xFF918F9F)
val ExpressiveOutlineVariantDark = Color(0xFF464654)

val ExpressiveSurfaceContainerLowestDark = Color(0xFF0D0D14)
val ExpressiveSurfaceContainerLowDark = Color(0xFF1A1A23)
val ExpressiveSurfaceContainerDark = Color(0xFF1E1E28)
val ExpressiveSurfaceContainerHighDark = Color(0xFF292934)
val ExpressiveSurfaceContainerHighestDark = Color(0xFF343440)

@Immutable
data class BifPulseExtendedColors(
    val positive: Color,
    val onPositive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val negative: Color,
    val onNegative: Color,
    val negativeContainer: Color,
    val onNegativeContainer: Color,
    val livePulse: Color,
    val cachedWarning: Color,
    val cachedWarningContainer: Color,
    val onCachedWarningContainer: Color
)

val LightExtendedColors = BifPulseExtendedColors(
    positive = Color(0xFF0E7A4B),
    onPositive = Color(0xFFFFFFFF),
    positiveContainer = Color(0xFFCFF6DF),
    onPositiveContainer = Color(0xFF002112),
    negative = Color(0xFFC4382E),
    onNegative = Color(0xFFFFFFFF),
    negativeContainer = Color(0xFFFFDAD6),
    onNegativeContainer = Color(0xFF410002),
    livePulse = Color(0xFF15995D),
    cachedWarning = Color(0xFFB55D00),
    cachedWarningContainer = Color(0xFFFFE5C7),
    onCachedWarningContainer = Color(0xFF371A00)
)

val DarkExtendedColors = BifPulseExtendedColors(
    positive = Color(0xFF6FE0A4),
    onPositive = Color(0xFF003920),
    positiveContainer = Color(0xFF005230),
    onPositiveContainer = Color(0xFFCFF6DF),
    negative = Color(0xFFFFB4AA),
    onNegative = Color(0xFF690005),
    negativeContainer = Color(0xFF8C1D18),
    onNegativeContainer = Color(0xFFFFDAD6),
    livePulse = Color(0xFF5AE29D),
    cachedWarning = Color(0xFFFFB870),
    cachedWarningContainer = Color(0xFF5D2F00),
    onCachedWarningContainer = Color(0xFFFFE5C7)
)

val LocalBifPulseExtendedColors = staticCompositionLocalOf { LightExtendedColors }
