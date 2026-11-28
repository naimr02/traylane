package com.naimr02.traylane.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

val LocalHapticsEnabled = compositionLocalOf { true }

@Immutable
class TraylaneHaptics(
    private val hapticFeedback: HapticFeedback,
    private val enabled: Boolean,
) {
    fun performLightTap() {
        if (enabled) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun performLongPress() {
        if (enabled) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

@Composable
fun rememberTraylaneHaptics(): TraylaneHaptics {
    val hapticFeedback = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(hapticFeedback, enabled) {
        TraylaneHaptics(hapticFeedback = hapticFeedback, enabled = enabled)
    }
}
