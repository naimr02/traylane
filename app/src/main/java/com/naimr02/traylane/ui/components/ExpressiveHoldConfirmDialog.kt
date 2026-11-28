package com.naimr02.traylane.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalHapticsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ExpressiveHoldConfirmDialog(
    title: String,
    body: String,
    holdButtonLabel: String,
    holdingButtonLabel: String,
    buttonIcon: ImageVector,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
    dialogTestTag: String,
    buttonTestTag: String,
    cancelTestTag: String,
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    val crossedMilestones = remember { mutableSetOf<Float>() }

    val resetSpec = ExpressiveMotion.spatialFast<Float>()

    LaunchedEffect(isHolding) {
        if (isHolding && !completed) {
            crossedMilestones.clear()
            progress.snapTo(0f)
            val earlyMilestones = listOf(0.18f, 0.36f, 0.52f)
            val lateMilestones = listOf(0.66f, 0.78f, 0.88f, 0.95f)

            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 1500,
                    easing = LinearEasing,
                ),
            ) {
                if (hapticsEnabled) {
                    earlyMilestones.forEach { milestone ->
                        if (value >= milestone && crossedMilestones.add(milestone)) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                    lateMilestones.forEach { milestone ->
                        if (value >= milestone && crossedMilestones.add(milestone)) {
                            val triggered = view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (!triggered) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                        }
                    }
                }
            }

            if (progress.value >= 0.995f && !completed) {
                completed = true
                isHolding = false
                if (hapticsEnabled) {
                    val confirmConstant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                    view.performHapticFeedback(confirmConstant)
                }
                onConfirmed()
            }
        } else if (!completed) {
            crossedMilestones.clear()
            if (progress.value > 0f) {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = resetSpec,
                )
            }
        }
    }

    val holdButtonScale by animateFloatAsState(
        targetValue = if (isHolding) 0.96f else 1f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "hold_confirm_scale",
    )
    val holdButtonBg by animateColorAsState(
        targetValue = if (isHolding) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "hold_confirm_bg",
    )
    val holdButtonFg by animateColorAsState(
        targetValue = if (isHolding) {
            MaterialTheme.colorScheme.onError
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "hold_confirm_fg",
    )

    BasicAlertDialog(
        onDismissRequest = {
            if (!isHolding) onDismiss()
        },
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(dialogTestTag),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                WavyCircularProgressIndicator(
                    progress = progress.value,
                    isHolding = isHolding,
                    modifier = Modifier.size(104.dp),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(22.dp))

                Surface(
                    shape = CircleShape,
                    color = holdButtonBg,
                    contentColor = holdButtonFg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(holdButtonScale)
                        .clip(CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    if (completed) return@detectTapGestures
                                    isHolding = true
                                    tryAwaitRelease()
                                    if (!completed) {
                                        isHolding = false
                                    }
                                },
                            )
                        }
                        .testTag(buttonTestTag),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = buttonIcon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHolding) holdingButtonLabel else holdButtonLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    enabled = !isHolding,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(cancelTestTag),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun WavyCircularProgressIndicator(
    progress: Float,
    isHolding: Boolean,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = MaterialTheme.colorScheme.error
    val centerContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)

    val infiniteTransition = rememberInfiniteTransition(label = "wavy_ring_phase")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavy_phase_rad",
    )

    val clamped = progress.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 7.dp.toPx()
            val waveAmpPx = if (isHolding || clamped > 0.01f) 3.dp.toPx() else 0f
            val baseRadius = (min(size.width, size.height) / 2f) - strokePx - waveAmpPx
            val cx = size.width / 2f
            val cy = size.height / 2f

            drawCircle(
                color = trackColor,
                radius = baseRadius,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx),
            )

            if (clamped > 0.005f) {
                val path = Path()
                val totalSweepRad = (2.0 * PI * clamped).toFloat()
                val startRad = (-PI / 2.0).toFloat()
                val steps = (clamped * 140).roundToInt().coerceAtLeast(16)
                val waveFrequency = 10f

                for (i in 0..steps) {
                    val t = i.toFloat() / steps.toFloat()
                    val theta = startRad + totalSweepRad * t
                    val r = baseRadius + waveAmpPx * sin(waveFrequency * theta - wavePhase)
                    val x = cx + r * cos(theta)
                    val y = cy + r * sin(theta)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                    ),
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = centerContainerColor,
            contentColor = activeColor,
            modifier = Modifier.size(62.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (clamped > 0.02f) {
                    Text(
                        text = "${(clamped * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = activeColor,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = activeColor,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}
