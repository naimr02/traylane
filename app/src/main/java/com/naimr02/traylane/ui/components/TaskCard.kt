package com.naimr02.traylane.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.theme.TraylaneIcons
import com.naimr02.traylane.data.CardDensity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.DueUrgency
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalIsDarkTheme
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator

/**
 * Due chips belong to unfinished work. The card asks the stored completion state instead of
 * inferring it from the due-date label text, which may legitimately read "Completed".
 */
internal fun shouldShowDueDateChip(task: TaskEntity, isDoneColumn: Boolean): Boolean =
    task.dueDateLabel.isNotBlank() && !(isDoneColumn && task.completedAt != null)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TaskCard(
    task: TaskEntity,
    isDoneColumn: Boolean,
    dueUrgency: DueUrgency = DueUrgency.NONE,
    columnAccentIndex: Int,
    nextColumnIsDone: Boolean,
    nextColumnAccentIndex: Int?,
    isEmphasized: Boolean,
    cardDensity: CardDensity = CardDensity.COZY,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onEdit: () -> Unit,
    onLongPress: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    enableCardPressFeedback: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val expressiveColors = LocalExpressiveColors.current
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberTraylaneHaptics()

    val normalizedDoneAccent = ((columnAccentIndex % COLUMN_COLOR_PRESET_COUNT) + COLUMN_COLOR_PRESET_COUNT) % COLUMN_COLOR_PRESET_COUNT
    val isDefaultForestDone = normalizedDoneAccent == 3
    val stageAccent = columnAccentColorByIndex(columnAccentIndex)
    val (stageContainer, onStageContainer) = columnBadgeColorsByIndex(columnAccentIndex)

    val doneSurfaceColor = if (isDefaultForestDone) expressiveColors.doneCardSurface else stageContainer
    val doneContentColor = if (isDefaultForestDone) expressiveColors.onDoneContainer else onStageContainer
    val doneAccentColor = if (isDefaultForestDone) expressiveColors.doneAccent else stageAccent
    val doneActionContainerColor = if (isDefaultForestDone) {
        expressiveColors.doneCardActionContainer
    } else {
        stageAccent.copy(alpha = 0.16f)
    }

    val effectiveEmphasized = isEmphasized && enableCardPressFeedback

    val cardScale by animateFloatAsState(
        targetValue = if (effectiveEmphasized) 1.02f else 1f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "task_card_scale",
    )

    val shadowElevation by animateDpAsState(
        targetValue = if (effectiveEmphasized) 4.dp else 0.dp,
        animationSpec = ExpressiveMotion.elevationSpec,
        label = "task_card_shadow",
    )

    // Single source of truth for the card fill. Every endpoint is 100% opaque so the highlight
    // cooldown can only ever interpolate opaque -> opaque (never through Color.Transparent), and a
    // newly created card lands on exactly the same fill as a card that was never highlighted.
    val restingCardColor = restingTaskCardColor(isDark)
    val containerColorState = animateColorAsState(
        targetValue = taskCardContainerTarget(
            isEmphasized = effectiveEmphasized,
            isDoneColumn = isDoneColumn,
            restingColor = restingCardColor,
            highlightColor = highlightedTaskCardColor(),
            doneColor = doneSurfaceColor,
        ),
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "task_card_bg",
    )

    val cardShape = if (effectiveEmphasized) shapes.taskCardEmphasized else shapes.taskCardDefault
    val effectiveUrgency = if (isDoneColumn) DueUrgency.NONE else dueUrgency
    val cardBorderColor = if (effectiveUrgency == DueUrgency.OVERDUE) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        taskCardHairlineColor(isDark)
    }

    val editActionLabel = stringResource(R.string.cd_edit_task)
    val quickActionsLabel = stringResource(R.string.cd_quick_actions)
    val cardClickModifier = if (enableCardPressFeedback) {
        Modifier.combinedClickable(
            onClickLabel = editActionLabel,
            onLongClickLabel = quickActionsLabel,
            onClick = onEdit,
            onLongClick = {
                haptics.performLongPress()
                onLongPress()
            },
        )
    } else {
        Modifier
    }

    // One single opaque fill, clipped to the morphing card shape at the outer root (before any
    // content padding). There is no Surface tonal/background overlay behind it, so no second,
    // un-rounded rectangle can ever appear inside the card while the highlight is running.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .shadow(elevation = shadowElevation, shape = cardShape, clip = false)
            .clip(cardShape)
            .drawBehind {
                val outline = cardShape.createOutline(size, layoutDirection, this)
                drawOutline(outline = outline, color = containerColorState.value)
                // 1.dp hairline, inset by half its width so it stays fully inside the clipped card.
                val strokeWidth = 1.dp.toPx()
                val inset = strokeWidth / 2f
                val innerWidth = size.width - strokeWidth
                val innerHeight = size.height - strokeWidth
                if (innerWidth > 0f && innerHeight > 0f) {
                    val hairlineOutline = cardShape.createOutline(
                        size = Size(innerWidth, innerHeight),
                        layoutDirection = layoutDirection,
                        density = this,
                    )
                    translate(inset, inset) {
                        drawOutline(
                            outline = hairlineOutline,
                            color = cardBorderColor,
                            style = Stroke(width = strokeWidth),
                        )
                    }
                }
            }
            .insetFocusRing(cardShape)
            .then(cardClickModifier)
            .testTag("task_card_${task.id}"),
    ) {
        if (cardDensity == CardDensity.COMPACT) {
            val subtasks = remember(task.subtasksJson) { task.subtasks }
            val (advanceBg, advanceFg) = when {
                nextColumnIsDone -> expressiveColors.doneContainer to expressiveColors.onDoneContainer
                nextColumnAccentIndex != null -> columnBadgeColorsByIndex(nextColumnAccentIndex)
                else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            }
            val badgeBg = if (isDoneColumn) doneActionContainerColor else stageContainer
            val badgeFg = if (isDoneColumn) doneContentColor else onStageContainer

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PriorityBadge(priority = task.priority)
                        if (isDoneColumn) {
                            Surface(
                                shape = shapes.tagPill,
                                color = doneActionContainerColor,
                                contentColor = doneContentColor,
                            ) {
                                Text(
                                    text = stringResource(R.string.status_completed),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        } else if (effectiveUrgency != DueUrgency.NONE && task.dueDateLabel.isNotBlank()) {
                            DueDateChip(
                                label = task.dueDateLabel,
                                isDone = false,
                                dueUrgency = effectiveUrgency,
                                doneBg = doneActionContainerColor,
                                doneFg = doneContentColor,
                            )
                        }
                        if (subtasks.isNotEmpty()) {
                            val completedCount = subtasks.count { it.isDone }
                            Surface(
                                shape = CircleShape,
                                color = badgeBg,
                                contentColor = badgeFg,
                                modifier = Modifier.testTag("task_checklist_progress_${task.id}"),
                            ) {
                                Text(
                                    text = "$completedCount/${subtasks.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        task.effortPoints?.let { points ->
                            EffortPointsBadge(
                                points = points,
                                isDone = isDoneColumn,
                                doneBg = doneActionContainerColor,
                                doneFg = doneContentColor,
                                compact = true,
                                modifier = Modifier.testTag("task_effort_badge_${task.id}"),
                            )
                        }
                        if (isDoneColumn) {
                            Surface(
                                shape = doneCookieBadgeShape(),
                                color = doneActionContainerColor,
                                contentColor = doneAccentColor,
                                modifier = Modifier.size(22.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = TraylaneIcons.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDecoration = if (isDoneColumn) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (isDoneColumn) {
                            doneContentColor
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (canMoveRight) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performLightTap()
                            onMoveRight()
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = advanceBg,
                            contentColor = advanceFg,
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("task_move_right_${task.id}"),
                    ) {
                        Icon(
                            imageVector = if (nextColumnIsDone) {
                                TraylaneIcons.Check
                            } else {
                                TraylaneIcons.ArrowForward
                            },
                            contentDescription = stringResource(R.string.cd_move_right),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else {
        Column(
            modifier = Modifier.padding(
                start = 18.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 14.dp,
            ),
        ) {
            // Top metadata row: Priority badge + Completed status pill / Due date chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PriorityBadge(priority = task.priority)

                task.effortPoints?.let { points ->
                    EffortPointsBadge(
                        points = points,
                        isDone = isDoneColumn,
                        doneBg = doneActionContainerColor,
                        doneFg = doneContentColor,
                        compact = false,
                        modifier = Modifier.testTag("task_effort_badge_${task.id}"),
                    )
                }

                if (isDoneColumn) {
                    CompletedStatusChip(
                        bg = doneActionContainerColor,
                        fg = doneContentColor,
                    )
                }

                if (shouldShowDueDateChip(task, isDoneColumn)) {
                    DueDateChip(
                        label = task.dueDateLabel,
                        isDone = isDoneColumn,
                        dueUrgency = effectiveUrgency,
                        doneBg = doneActionContainerColor,
                        doneFg = doneContentColor,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isDoneColumn) {
                    Surface(
                        shape = doneCookieBadgeShape(),
                        color = doneActionContainerColor,
                        contentColor = doneAccentColor,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = TraylaneIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Task Title
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDecoration = if (isDoneColumn) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (isDoneColumn) {
                    doneContentColor
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Optional Description preview
            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDoneColumn) {
                        doneContentColor.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Subtask checklist progress bar + monospace completed/total badge
            val subtasks = remember(task.subtasksJson) { task.subtasks }
            if (subtasks.isNotEmpty()) {
                val completedCount = subtasks.count { it.isDone }
                val progressFraction by animateFloatAsState(
                    targetValue = completedCount.toFloat() / subtasks.size.toFloat(),
                    animationSpec = ExpressiveMotion.spatialDefault(),
                    label = "subtask_progress_${task.id}",
                )
                val barAccent = if (isDoneColumn) doneAccentColor else stageAccent
                val barTrack = if (isDoneColumn) {
                    doneActionContainerColor
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val badgeBg = if (isDoneColumn) doneActionContainerColor else stageContainer
                val badgeFg = if (isDoneColumn) doneContentColor else onStageContainer

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_checklist_progress_${task.id}"),
                ) {
                    LinearWavyProgressIndicator(
                        progress = { progressFraction.coerceIn(0f, 1f) },
                        color = barAccent,
                        trackColor = barTrack,
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp),
                    )
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        contentColor = badgeFg,
                    ) {
                        Text(
                            text = "$completedCount/${subtasks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Tag pills
            val tags = remember(task.tagsCsv) { task.tagList }
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tags.take(3).forEach { tag ->
                        Surface(
                            shape = shapes.tagPill,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Clean card footer: only render actionable move controls (no pencil icon, no disabled back arrow)
            if (canMoveLeft || canMoveRight) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (canMoveLeft) {
                        FilledTonalIconButton(
                            onClick = {
                                haptics.performLightTap()
                                onMoveLeft()
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isDoneColumn) {
                                    doneActionContainerColor
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (isDoneColumn) {
                                    doneContentColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("task_move_left_${task.id}"),
                        ) {
                            Icon(
                                imageVector = TraylaneIcons.ArrowBack,
                                contentDescription = stringResource(R.string.cd_move_left),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (canMoveRight) {
                        val advanceInteractionSource = remember { MutableInteractionSource() }
                        val isPressed by advanceInteractionSource.collectIsPressedAsState()
                        val pillScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.94f else 1f,
                            animationSpec = ExpressiveMotion.spatialFast(),
                            label = "advance_pill_scale",
                        )

                        val (pillContainer, pillContent) = when {
                            nextColumnIsDone -> expressiveColors.doneContainer to expressiveColors.onDoneContainer
                            nextColumnAccentIndex != null -> columnBadgeColorsByIndex(nextColumnAccentIndex)
                            else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                        }

                        FilledTonalButton(
                            onClick = {
                                haptics.performLightTap()
                                onMoveRight()
                            },
                            interactionSource = advanceInteractionSource,
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = pillContainer,
                                contentColor = pillContent,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .scale(pillScale)
                                .heightIn(min = 48.dp)
                                .testTag("task_move_right_${task.id}"),
                        ) {
                            Text(
                                text = stringResource(
                                    if (nextColumnIsDone) R.string.action_complete else R.string.action_advance,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (nextColumnIsDone) {
                                    TraylaneIcons.Check
                                } else {
                                    TraylaneIcons.ArrowForward
                                },
                                contentDescription = stringResource(R.string.cd_move_right),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Resting TaskCard fill, used both for cards that were never highlighted and for cards whose
 * creation highlight has cooled down. Always fully opaque, and always one tonal step lighter than
 * the [KanbanColumnCard] container in the active theme:
 *  - Light: surfaceContainerLowest (crisp near-white) on a surfaceContainerLow column.
 *  - Dark: surfaceContainerHigh (elevated charcoal) on a surfaceContainerLow column, because
 *    surfaceContainerLowest is *darker* than the column in dark schemes.
 */
@Composable
internal fun restingTaskCardColor(isDark: Boolean): Color = (if (isDark) {
    MaterialTheme.colorScheme.surfaceContainerHigh
} else {
    MaterialTheme.colorScheme.surfaceContainerLowest
}).copy(alpha = 1f)

/** Fill applied while a task is freshly created / moved (creation highlight). Opaque by design. */
@Composable
internal fun highlightedTaskCardColor(): Color =
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 1f)

/** The container colour painted behind every [TaskCard] (`KanbanColumnCard`'s fill). */
@Composable
internal fun kanbanColumnContainerColor(): Color =
    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 1f)

/** Subtle 1.dp hairline that separates a resting card from its column, per theme. */
@Composable
internal fun taskCardHairlineColor(isDark: Boolean): Color =
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f)

/**
 * Single source of truth for the animated TaskCard fill target. Every branch returns an opaque
 * colour, so cooling down from the highlight can only interpolate opaque -> opaque and always
 * settles on the exact same resting fill a never-highlighted card uses.
 */
internal fun taskCardContainerTarget(
    isEmphasized: Boolean,
    isDoneColumn: Boolean,
    restingColor: Color,
    highlightColor: Color,
    doneColor: Color,
): Color = when {
    isEmphasized -> highlightColor.copy(alpha = 1f)
    isDoneColumn -> doneColor.copy(alpha = 1f)
    else -> restingColor.copy(alpha = 1f)
}

@Composable
fun PriorityBadge(
    priority: Priority,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val expressive = LocalExpressiveColors.current

    val (bg, fg) = when (priority) {
        Priority.URGENT -> expressive.priorityUrgentContainer to expressive.onPriorityUrgentContainer
        Priority.HIGH -> expressive.priorityHighContainer to expressive.onPriorityHighContainer
        Priority.MEDIUM -> expressive.priorityMediumContainer to expressive.onPriorityMediumContainer
        Priority.LOW -> expressive.priorityLowContainer to expressive.onPriorityLowContainer
    }

    Surface(
        shape = shapes.priorityBadge,
        color = bg,
        contentColor = fg,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(priority.labelRes).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun DueDateChip(
    label: String,
    isDone: Boolean,
    dueUrgency: DueUrgency,
    doneBg: androidx.compose.ui.graphics.Color,
    doneFg: androidx.compose.ui.graphics.Color,
) {
    val shapes = LocalKanbanShapes.current
    val (bg, fg) = when {
        isDone -> doneBg to doneFg
        dueUrgency == DueUrgency.OVERDUE ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        dueUrgency == DueUrgency.TODAY ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    val displayText = if (!isDone && dueUrgency == DueUrgency.OVERDUE) {
        stringResource(R.string.due_date_overdue_format, label)
    } else {
        label
    }

    Surface(
        shape = shapes.tagPill,
        color = bg,
        contentColor = fg,
        modifier = Modifier.testTag("task_due_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = TraylaneIcons.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CompletedStatusChip(
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
) {
    val shapes = LocalKanbanShapes.current
    Surface(
        shape = shapes.tagPill,
        color = bg,
        contentColor = fg,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = TraylaneIcons.Check,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(R.string.status_completed),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun EffortPointsBadge(
    points: Int,
    isDone: Boolean,
    doneBg: androidx.compose.ui.graphics.Color,
    doneFg: androidx.compose.ui.graphics.Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isDone) doneBg else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (isDone) doneFg else MaterialTheme.colorScheme.onSecondaryContainer

    Surface(
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.effort_points_format, points),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(
                horizontal = 8.dp,
                vertical = if (compact) 3.dp else 4.dp,
            ),
        )
    }
}
