package com.naimr02.traylane.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================================
// Material 3 Expressive Custom Fallback Palette — Warm Editorial Terracotta,
// Deep Ocean Slate, and Sunlit Ochre with full tonal surface hierarchy.
// ============================================================================

// Light Scheme
val md_theme_light_primary = Color(0xFFB83B1D)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFFFFDBD1)
val md_theme_light_onPrimaryContainer = Color(0xFF3E0800)

val md_theme_light_secondary = Color(0xFF235D6E)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFC5E8F5)
val md_theme_light_onSecondaryContainer = Color(0xFF001F27)

val md_theme_light_tertiary = Color(0xFF835500)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFFFDDB2)
val md_theme_light_onTertiaryContainer = Color(0xFF2A1800)

val md_theme_light_error = Color(0xFFBA1A1A)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFFFDAD6)
val md_theme_light_onErrorContainer = Color(0xFF410002)

val md_theme_light_background = Color(0xFFEFDCD3)
val md_theme_light_onBackground = Color(0xFF231917)
val md_theme_light_surface = Color(0xFFEFDCD3)
val md_theme_light_onSurface = Color(0xFF231917)
val md_theme_light_surfaceVariant = Color(0xFFEDD7CE)
val md_theme_light_onSurfaceVariant = Color(0xFF53433E)
val md_theme_light_outline = Color(0xFF85736E)
val md_theme_light_outlineVariant = Color(0xFFD8C2BC)
val md_theme_light_inverseSurface = Color(0xFF362B28)
val md_theme_light_inverseOnSurface = Color(0xFFFFEDE8)
val md_theme_light_inversePrimary = Color(0xFFFFB5A0)

val md_theme_light_surfaceContainerLowest = Color(0xFFFFFBF9)
val md_theme_light_surfaceContainerLow = Color(0xFFF8ECE6)
val md_theme_light_surfaceContainer = Color(0xFFEFDCD3)
val md_theme_light_surfaceContainerHigh = Color(0xFFE6CFC5)
val md_theme_light_surfaceContainerHighest = Color(0xFFDDC3B7)

// Dark Scheme
val md_theme_dark_primary = Color(0xFFFFB5A0)
val md_theme_dark_onPrimary = Color(0xFF3B0900)
val md_theme_dark_primaryContainer = Color(0xFF8D2209)
val md_theme_dark_onPrimaryContainer = Color(0xFFFFDBD1)

val md_theme_dark_secondary = Color(0xFF92CEE2)
val md_theme_dark_onSecondary = Color(0xFF003643)
val md_theme_dark_secondaryContainer = Color(0xFF064C5E)
val md_theme_dark_onSecondaryContainer = Color(0xFFC5E8F5)

val md_theme_dark_tertiary = Color(0xFFFFBA4C)
val md_theme_dark_onTertiary = Color(0xFF462B00)
val md_theme_dark_tertiaryContainer = Color(0xFF643F00)
val md_theme_dark_onTertiaryContainer = Color(0xFFFFDDB2)

val md_theme_dark_error = Color(0xFFFFB4AB)
val md_theme_dark_onError = Color(0xFF690005)
val md_theme_dark_errorContainer = Color(0xFF93000A)
val md_theme_dark_onErrorContainer = Color(0xFFFFDAD6)

val md_theme_dark_background = Color(0xFF150E0C)
val md_theme_dark_onBackground = Color(0xFFF2E1DB)
val md_theme_dark_surface = Color(0xFF150E0C)
val md_theme_dark_onSurface = Color(0xFFF2E1DB)
val md_theme_dark_surfaceVariant = Color(0xFF53433E)
val md_theme_dark_onSurfaceVariant = Color(0xFFD8C2BC)
val md_theme_dark_outline = Color(0xFFA08D87)
val md_theme_dark_outlineVariant = Color(0xFF53433E)
val md_theme_dark_inverseSurface = Color(0xFFF2E1DB)
val md_theme_dark_inverseOnSurface = Color(0xFF362B28)
val md_theme_dark_inversePrimary = Color(0xFFB83B1D)

val md_theme_dark_surfaceContainerLowest = Color(0xFF100907)
val md_theme_dark_surfaceContainerLow = Color(0xFF231916)
val md_theme_dark_surfaceContainer = Color(0xFF1A1210)
val md_theme_dark_surfaceContainerHigh = Color(0xFF362A26)
val md_theme_dark_surfaceContainerHighest = Color(0xFF433631)

// Semantic Expressive Tokens (Done/Success & Priority Contrast Pairs)
@Immutable
data class ExpressiveColors(
    val doneContainer: Color,
    val onDoneContainer: Color,
    val doneAccent: Color,
    val doneCardSurface: Color,
    val doneCardActionContainer: Color,
    val stagePlumAccent: Color,
    val stagePlumContainer: Color,
    val onStagePlumContainer: Color,
    val stageTealAccent: Color,
    val stageTealContainer: Color,
    val onStageTealContainer: Color,
    val stageRoseAccent: Color,
    val stageRoseContainer: Color,
    val onStageRoseContainer: Color,
    val stageIndigoAccent: Color,
    val stageIndigoContainer: Color,
    val onStageIndigoContainer: Color,
    val stageSlateAccent: Color,
    val stageSlateContainer: Color,
    val onStageSlateContainer: Color,
    val priorityUrgentContainer: Color,
    val onPriorityUrgentContainer: Color,
    val priorityHighContainer: Color,
    val onPriorityHighContainer: Color,
    val priorityMediumContainer: Color,
    val onPriorityMediumContainer: Color,
    val priorityLowContainer: Color,
    val onPriorityLowContainer: Color,
    val confettiColors: List<Color>,
)

val LightExpressiveColors = ExpressiveColors(
    doneContainer = Color(0xFFCAEDD6),
    onDoneContainer = Color(0xFF0A3820),
    doneAccent = Color(0xFF1E7B48),
    doneCardSurface = Color(0xFFE2F3E8),
    doneCardActionContainer = Color(0xFFC7E7D2),
    stagePlumAccent = Color(0xFF6F4296),
    stagePlumContainer = Color(0xFFEFE0FF),
    onStagePlumContainer = Color(0xFF280C45),
    stageTealAccent = Color(0xFF006A63),
    stageTealContainer = Color(0xFFCCF3EE),
    onStageTealContainer = Color(0xFF002B28),
    stageRoseAccent = Color(0xFF98365D),
    stageRoseContainer = Color(0xFFFFD9E3),
    onStageRoseContainer = Color(0xFF3E051E),
    stageIndigoAccent = Color(0xFF3F4D93),
    stageIndigoContainer = Color(0xFFDFE0FF),
    onStageIndigoContainer = Color(0xFF0B1A59),
    stageSlateAccent = Color(0xFF5B524E),
    stageSlateContainer = Color(0xFFEBE3DF),
    onStageSlateContainer = Color(0xFF26201D),
    priorityUrgentContainer = Color(0xFFFFDAD6),
    onPriorityUrgentContainer = Color(0xFF690005),
    priorityHighContainer = Color(0xFFFFDBD1),
    onPriorityHighContainer = Color(0xFF5C1504),
    priorityMediumContainer = Color(0xFFFFE4B5),
    onPriorityMediumContainer = Color(0xFF472C00),
    priorityLowContainer = Color(0xFFD0EBF5),
    onPriorityLowContainer = Color(0xFF0A3542),
    confettiColors = listOf(
        Color(0xFFB83B1D),
        Color(0xFF1E7B48),
        Color(0xFFE09612),
        Color(0xFF235D6E),
        Color(0xFFE05A3F),
    ),
)

val DarkExpressiveColors = ExpressiveColors(
    doneContainer = Color(0xFF134D2E),
    onDoneContainer = Color(0xFFADF0C5),
    doneAccent = Color(0xFF6EE09B),
    doneCardSurface = Color(0xFF1F3829),
    doneCardActionContainer = Color(0xFF2C4D39),
    stagePlumAccent = Color(0xFFD9BAFF),
    stagePlumContainer = Color(0xFF552B7A),
    onStagePlumContainer = Color(0xFFEFE0FF),
    stageTealAccent = Color(0xFF72F5EB),
    stageTealContainer = Color(0xFF0B3B38),
    onStageTealContainer = Color(0xFFCCF3EE),
    stageRoseAccent = Color(0xFFFFB0CA),
    stageRoseContainer = Color(0xFF4A1F31),
    onStageRoseContainer = Color(0xFFFFD9E3),
    stageIndigoAccent = Color(0xFFBAC3FF),
    stageIndigoContainer = Color(0xFF232B54),
    onStageIndigoContainer = Color(0xFFDFE0FF),
    stageSlateAccent = Color(0xFFD5C8C3),
    stageSlateContainer = Color(0xFF36312F),
    onStageSlateContainer = Color(0xFFEBE3DF),
    priorityUrgentContainer = Color(0xFF8C1414),
    onPriorityUrgentContainer = Color(0xFFFFDAD6),
    priorityHighContainer = Color(0xFF7A2611),
    onPriorityHighContainer = Color(0xFFFFDBD1),
    priorityMediumContainer = Color(0xFF5F3D00),
    onPriorityMediumContainer = Color(0xFFFFE4B5),
    priorityLowContainer = Color(0xFF0C4859),
    onPriorityLowContainer = Color(0xFFC5E8F5),
    confettiColors = listOf(
        Color(0xFFFFB5A0),
        Color(0xFF6EE09B),
        Color(0xFFFFBA4C),
        Color(0xFF92CEE2),
        Color(0xFFFF8A70),
    ),
)

val LocalExpressiveColors = staticCompositionLocalOf { LightExpressiveColors }
