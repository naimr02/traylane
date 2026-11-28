package com.naimr02.traylane.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.cloverBadgeShape
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import com.naimr02.traylane.ui.theme.hubBadgeShape
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/** Semantic tone of a transient message; drives the leading badge colours and icon. */
enum class ExpressiveToastKind {
    /** Created / completed / restored / exported. */
    Positive,

    /** Deleted / archived / swept. */
    Destructive,

    /** Informational or stage changes. */
    Info,
}

/**
 * One transient message. Exactly one instance is rendered at a time by [ExpressiveToastHost], so a
 * freshly triggered toast always replaces the previous one instead of stacking.
 */
@Immutable
data class ExpressiveToast(
    val message: String,
    val detail: String? = null,
    val kind: ExpressiveToastKind = ExpressiveToastKind.Info,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val nonce: Long = 0L,
)

/**
 * The single, bottom-anchored Material 3 Expressive tonal toast used by every Traylane screen.
 *
 * Replaces both the old top HeroMomentOverlay banner and the pitch-black inverseSurface snackbar:
 * tonal surfaceContainerHigh container, optional semantic badge, tight two-line type hierarchy and
 * a filled-tonal Undo pill. Supports swipe-to-dismiss in either axis.
 */
@Composable
fun ExpressiveToastHost(
    toast: ExpressiveToast?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissMillis: Long = 4_000L,
    // Space kept between the toast and the bottom edge: 88dp clears the 56dp New Task SplitButton
    // by 12dp on the board, while screens without a bottom FAB pass a small natural clearance.
    bottomClearance: Dp = 88.dp,
) {
    // Hold the last non-null toast so the exit animation still has content to draw.
    var rendered by remember { mutableStateOf(toast) }
    if (toast != null) {
        rendered = toast
    }

    LaunchedEffect(toast?.nonce) {
        if (toast != null && autoDismissMillis > 0L) {
            delay(autoDismissMillis)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(
            animationSpec = ExpressiveMotion.spatialDefault(),
            initialOffsetY = { it },
        ) + fadeIn(ExpressiveMotion.effectsDefault()) + scaleIn(
            animationSpec = ExpressiveMotion.spatialDefault(),
            initialScale = 0.92f,
        ),
        exit = fadeOut(ExpressiveMotion.effectsDefault()) + scaleOut(
            animationSpec = ExpressiveMotion.spatialDefault(),
            targetScale = 0.94f,
        ),
        modifier = modifier.padding(bottom = bottomClearance),
    ) {
        val active = rendered ?: return@AnimatedVisibility
        ExpressiveToastCard(
            toast = active,
            enabled = toast != null,
            onAction = {
                active.onAction?.invoke()
                onDismiss()
            },
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ExpressiveToastCard(
    toast: ExpressiveToast,
    enabled: Boolean,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 96.dp.toPx() }
    var dragOffset by remember(toast.nonce) { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "expressive_toast_drag",
    )

    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = MaterialTheme.colorScheme.onSurface
    val (badgeContainer, badgeContent) = when (toast.kind) {
        ExpressiveToastKind.Positive ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ExpressiveToastKind.Destructive ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ExpressiveToastKind.Info ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    val badgeShape = when (toast.kind) {
        ExpressiveToastKind.Positive -> doneCookieBadgeShape()
        ExpressiveToastKind.Destructive -> cloverBadgeShape()
        ExpressiveToastKind.Info -> hubBadgeShape()
    }
    val badgeIcon: ImageVector = when {
        toast.actionLabel != null && toast.kind == ExpressiveToastKind.Positive -> Icons.Filled.CheckCircle
        toast.actionLabel != null && toast.kind == ExpressiveToastKind.Destructive -> Icons.Filled.Delete
        toast.actionLabel != null -> Icons.Filled.Restore
        toast.kind == ExpressiveToastKind.Positive -> Icons.Filled.AutoAwesome
        toast.kind == ExpressiveToastKind.Destructive -> Icons.Filled.Archive
        else -> Icons.Filled.SwapHoriz
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .offset { IntOffset(animatedOffset.roundToInt(), 0) }
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta -> dragOffset += delta },
                onDragStopped = {
                    if (abs(dragOffset) > swipeThreshold) {
                        dragOffset = 0f
                        onDismiss()
                    } else {
                        dragOffset = 0f
                    }
                },
            )
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("expressive_toast_host"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(color = badgeContainer, shape = badgeShape)
                    .border(width = 1.dp, color = badgeContent.copy(alpha = 0.16f), shape = badgeShape),
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = badgeContent,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = toast.message,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!toast.detail.isNullOrBlank()) {
                    Text(
                        text = toast.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (toast.actionLabel != null && toast.onAction != null) {
                FilledTonalButton(
                    onClick = onAction,
                    enabled = enabled,
                    shape = MaterialTheme.shapes.extraLarge,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 18.dp,
                        vertical = 10.dp,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expressive_toast_undo"),
                ) {
                    Text(
                        text = toast.actionLabel,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
