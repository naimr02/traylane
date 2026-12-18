package com.naimr02.traylane.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Gesture state of one custom surface that is neither a NavHost destination nor a sheet/dialog. */
@Stable
class PredictiveBackMotion {
    internal val progress = Animatable(0f)
    internal var swipeEdge by mutableIntStateOf(BackEventCompat.EDGE_LEFT)

    /** Returns a surface that stays on screen after a committed gesture to its resting position. */
    suspend fun settle() {
        progress.animateTo(0f)
    }
}

@Composable
fun rememberPredictiveBackMotion(): PredictiveBackMotion = remember { PredictiveBackMotion() }

/**
 * [PredictiveBackHandler] that feeds the gesture into [motion]. A committed gesture calls [onBack]
 * and keeps the last progress, so an exit animation continues from where the finger left off.
 * A cancelled gesture springs back to rest.
 */
@Composable
fun PredictiveBackDismissHandler(
    enabled: Boolean,
    motion: PredictiveBackMotion,
    onBack: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val settleSpec = ExpressiveMotion.spatialFast<Float>()

    LaunchedEffect(enabled) {
        if (enabled) motion.progress.snapTo(0f)
    }

    PredictiveBackHandler(enabled = enabled) { backEvents ->
        try {
            backEvents.collect { event ->
                motion.swipeEdge = event.swipeEdge
                motion.progress.snapTo(event.progress)
            }
        } catch (cancellation: CancellationException) {
            // This coroutine is already cancelled, so the spring back runs in the composition scope.
            scope.launch { motion.progress.animateTo(0f, settleSpec) }
            throw cancellation
        }
        onBack()
    }
}

/** Shrinks, shifts away from the swiped edge and fades a surface as the back gesture advances. */
fun Modifier.predictiveBackTransform(motion: PredictiveBackMotion): Modifier = graphicsLayer {
    val progress = motion.progress.value.coerceIn(0f, 1f)
    val scale = 1f - 0.1f * progress
    val direction = if (motion.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
    scaleX = scale
    scaleY = scale
    translationX = direction * 16.dp.toPx() * progress
    alpha = 1f - 0.3f * progress
}
