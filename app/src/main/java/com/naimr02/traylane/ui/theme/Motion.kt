package com.naimr02.traylane.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

// Material 3 Expressive Motion:
// Spatial motion comes from the theme's MotionScheme (expressive springs for prominent elements,
// standard springs for utilitarian ones). Only the two list/elevation specs Stay hand-tuned.
object ExpressiveMotion {
    /** Crisp micro-interaction spring (button press, card selection). */
    @Composable
    @ReadOnlyComposable
    fun <T> spatialFast(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    /** Cards moving, reordering, and sheet/panel transitions. */
    @Composable
    @ReadOnlyComposable
    fun <T> spatialDefault(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    /** Hero moments: the most joyful, slowest spatial spring in the scheme. */
    @Composable
    @ReadOnlyComposable
    fun <T> spatialHero(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

    /** Colour, alpha and tonal fades — never bouncy. */
    @Composable
    @ReadOnlyComposable
    fun <T> effectsDefault(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()

    /**
     * Utilitarian, linear-feeling motion for scrolling lists, settings rows and scrim fades.
     * Deliberately pinned to the standard scheme so long lists can never overshoot.
     */
    @Composable
    @ReadOnlyComposable
    fun <T> effectsStandard(): FiniteAnimationSpec<T> = MotionScheme.standard().fastEffectsSpec()

    /** Utilitarian spatial motion for settings rows and bottom-sheet scrims. */
    @Composable
    @ReadOnlyComposable
    fun <T> spatialStandard(): FiniteAnimationSpec<T> = MotionScheme.standard().fastSpatialSpec()

    val itemPlacementSpec: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.78f,
        stiffness = 420f,
    )

    val elevationSpec: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 600f,
    )
}

/**
 * Material 3 Expressive horizontal shared-axis transitions.
 *
 * material3 1.5.0 ships no named SharedAxis* transition classes (verified against the published
 * AAR), so these helpers build the same motion from MotionScheme tokens: a short X slide plus a
 * fade, driven by the caller's composition-scoped spatial/effects specs.
 */
fun sharedAxisEnter(spec: FiniteAnimationSpec<IntOffset>, fade: FiniteAnimationSpec<Float>): EnterTransition =
    slideInHorizontally(animationSpec = spec) { fullWidth -> fullWidth / 8 } +
        fadeIn(animationSpec = fade)

fun sharedAxisExit(spec: FiniteAnimationSpec<IntOffset>, fade: FiniteAnimationSpec<Float>): ExitTransition =
    slideOutHorizontally(animationSpec = spec) { fullWidth -> -fullWidth / 8 } +
        fadeOut(animationSpec = fade)

fun sharedAxisPopEnter(spec: FiniteAnimationSpec<IntOffset>, fade: FiniteAnimationSpec<Float>): EnterTransition =
    slideInHorizontally(animationSpec = spec) { fullWidth -> -fullWidth / 8 } +
        fadeIn(animationSpec = fade)

fun sharedAxisPopExit(
    spec: FiniteAnimationSpec<IntOffset>,
    scale: FiniteAnimationSpec<Float>,
    fade: FiniteAnimationSpec<Float>,
): ExitTransition =
    slideOutHorizontally(animationSpec = spec) { fullWidth -> fullWidth / 8 } +
        scaleOut(
            animationSpec = scale,
            targetScale = 0.9f,
            transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 0.5f),
        ) +
        fadeOut(animationSpec = fade)

/** Material 3 Expressive fade-through transition for peer / onboarding destinations. */
fun fadeThroughEnter(
    spec: FiniteAnimationSpec<Float>,
    fade: FiniteAnimationSpec<Float> = tween(durationMillis = 220),
): EnterTransition = fadeIn(animationSpec = fade) + scaleIn(animationSpec = spec, initialScale = 0.94f)

fun fadeThroughExit(
    spec: FiniteAnimationSpec<Float>,
    fade: FiniteAnimationSpec<Float> = tween(durationMillis = 120),
): ExitTransition = fadeOut(animationSpec = fade) + scaleOut(animationSpec = spec, targetScale = 0.94f)
