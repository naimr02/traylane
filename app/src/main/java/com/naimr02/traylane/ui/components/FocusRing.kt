package com.naimr02.traylane.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Hardware-keyboard / D-Pad focus ring drawn as an inset stroke in the draw phase.
 *
 * Compose foundation 1.13.0 ships no public focus-ring modifier, so this uses the verified
 * `onFocusChanged` + `LocalInputModeManager` combination: the ring only appears while the element
 * holds focus *and* the last interaction came from a keyboard (InputMode.Keyboard). Touch taps
 * switch the input mode back to Touch, so no sticky rings are left behind.
 *
 * The ring is drawn above the content but inset from the element bounds, so it can never be
 * clipped by the card's own shape.
 */
@Composable
fun Modifier.insetFocusRing(
    shape: Shape,
    color: Color = MaterialTheme.colorScheme.primary,
    width: Dp = 2.dp,
    inset: Dp = 2.dp,
): Modifier {
    val inputModeManager = LocalInputModeManager.current
    var hasFocus by remember { mutableStateOf(false) }
    val keyboardInteraction = inputModeManager.inputMode == InputMode.Keyboard

    return this
        .onFocusChanged { hasFocus = it.isFocused }
        .then(
            if (hasFocus && keyboardInteraction) {
                Modifier.drawWithContent {
                    drawContent()
                    val insetPx = inset.toPx()
                    val ringWidth = size.width - insetPx * 2f
                    val ringHeight = size.height - insetPx * 2f
                    if (ringWidth > 0f && ringHeight > 0f) {
                        val outline = shape.createOutline(Size(ringWidth, ringHeight), layoutDirection, this)
                        translate(insetPx, insetPx) {
                            drawOutline(outline, color = color, style = Stroke(width = width.toPx()))
                        }
                    }
                }
            } else {
                Modifier
            },
        )
}
