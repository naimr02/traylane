package com.naimr02.traylane.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================================
// Material 3 Expressive Custom Fallback Palette — Vivid Blue, Slate Blue,
// and Amber with a cool-tinted tonal surface hierarchy.
// ============================================================================

// Light Scheme
val md_theme_light_primary = Color(0xFF0A53C7)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFFD6E3FF)
val md_theme_light_onPrimaryContainer = Color(0xFF00429C)

val md_theme_light_secondary = Color(0xFF4C5F7C)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFD3E3FD)
val md_theme_light_onSecondaryContainer = Color(0xFF344763)

val md_theme_light_tertiary = Color(0xFF835500)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFFFDDB2)
val md_theme_light_onTertiaryContainer = Color(0xFF2A1800)

val md_theme_light_error = Color(0xFFBA1A1A)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFFFDAD6)
val md_theme_light_onErrorContainer = Color(0xFF410002)

val md_theme_light_background = Color(0xFFDEE4F3)
val md_theme_light_onBackground = Color(0xFF191C22)
val md_theme_light_surface = Color(0xFFDEE4F3)
val md_theme_light_onSurface = Color(0xFF191C22)
val md_theme_light_surfaceVariant = Color(0xFFDDE3F0)
val md_theme_light_onSurfaceVariant = Color(0xFF42474F)
val md_theme_light_outline = Color(0xFF727780)
val md_theme_light_outlineVariant = Color(0xFFC2C7D2)
val md_theme_light_inverseSurface = Color(0xFF2E3038)
val md_theme_light_inverseOnSurface = Color(0xFFEFF0F9)
val md_theme_light_inversePrimary = Color(0xFFACC7FF)

val md_theme_light_surfaceDim = Color(0xFFCBD3E5)
val md_theme_light_surfaceBright = Color(0xFFF8F9FF)
val md_theme_light_surfaceContainerLowest = Color(0xFFFEFEFF)
val md_theme_light_surfaceContainerLow = Color(0xFFECF0FB)
val md_theme_light_surfaceContainer = Color(0xFFDEE4F3)
val md_theme_light_surfaceContainerHigh = Color(0xFFD6DDEE)
val md_theme_light_surfaceContainerHighest = Color(0xFFCCD4E7)

// Dark Scheme
val md_theme_dark_primary = Color(0xFFACC7FF)
val md_theme_dark_onPrimary = Color(0xFF002F68)
val md_theme_dark_primaryContainer = Color(0xFF004494)
val md_theme_dark_onPrimaryContainer = Color(0xFFD7E2FF)

val md_theme_dark_secondary = Color(0xFFB4C7E9)
val md_theme_dark_onSecondary = Color(0xFF1E314B)
val md_theme_dark_secondaryContainer = Color(0xFF354763)
val md_theme_dark_onSecondaryContainer = Color(0xFFD6E3FF)

val md_theme_dark_tertiary = Color(0xFFFFBA4C)
val md_theme_dark_onTertiary = Color(0xFF462B00)
val md_theme_dark_tertiaryContainer = Color(0xFF643F00)
val md_theme_dark_onTertiaryContainer = Color(0xFFFFDDB2)

val md_theme_dark_error = Color(0xFFFFB4AB)
val md_theme_dark_onError = Color(0xFF690005)
val md_theme_dark_errorContainer = Color(0xFF93000A)
val md_theme_dark_onErrorContainer = Color(0xFFFFDAD6)

val md_theme_dark_background = Color(0xFF0E1116)
val md_theme_dark_onBackground = Color(0xFFE1E2EA)
val md_theme_dark_surface = Color(0xFF0E1116)
val md_theme_dark_onSurface = Color(0xFFE1E2EA)
val md_theme_dark_surfaceVariant = Color(0xFF43474F)
val md_theme_dark_onSurfaceVariant = Color(0xFFC3C6D0)
val md_theme_dark_outline = Color(0xFF8D919A)
val md_theme_dark_outlineVariant = Color(0xFF43474F)
val md_theme_dark_inverseSurface = Color(0xFFE1E2EA)
val md_theme_dark_inverseOnSurface = Color(0xFF2E3038)
val md_theme_dark_inversePrimary = Color(0xFF0A53C7)

val md_theme_dark_surfaceDim = Color(0xFF0E1116)
val md_theme_dark_surfaceBright = Color(0xFF363B44)
val md_theme_dark_surfaceContainerLowest = Color(0xFF090C11)
val md_theme_dark_surfaceContainerLow = Color(0xFF181C23)
val md_theme_dark_surfaceContainer = Color(0xFF1E2229)
val md_theme_dark_surfaceContainerHigh = Color(0xFF282D35)
val md_theme_dark_surfaceContainerHighest = Color(0xFF333841)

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
        Color(0xFF0A53C7),
        Color(0xFF1E7B48),
        Color(0xFFE09612),
        Color(0xFF4C5F7C),
        Color(0xFF5B8DEF),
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
        Color(0xFFACC7FF),
        Color(0xFF6EE09B),
        Color(0xFFFFBA4C),
        Color(0xFFB4C7E9),
        Color(0xFF7CACF8),
    ),
)

val LocalExpressiveColors = staticCompositionLocalOf { LightExpressiveColors }
