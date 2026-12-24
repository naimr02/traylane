package com.naimr02.traylane.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.BoardPulseSnapshot
import com.naimr02.traylane.ui.KanbanColumnWithTasks
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BoardPulseSheet(
    columns: List<KanbanColumnWithTasks>,
    pulse: BoardPulseSnapshot,
    onSelectTaskStage: (columnIndex: Int, task: TaskEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val shapes = LocalKanbanShapes.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.modalSheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = Modifier.testTag("board_pulse_sheet"),
    ) {
        BoardPulseContent(
            columns = columns,
            pulse = pulse,
            onSelectTaskStage = onSelectTaskStage,
            onDismiss = onDismiss,
        )
    }
}

/**
 * Shared Board Pulse body: used by the compact/medium modal sheet and the expanded inline
 * supporting pane, so both surfaces render the exact same analytics and testTags.
 */
@Composable
fun BoardPulseContent(
    columns: List<KanbanColumnWithTasks>,
    pulse: BoardPulseSnapshot,
    onSelectTaskStage: (columnIndex: Int, task: TaskEntity) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    // The inline supporting pane already sits inside the screen Scaffold's safeDrawing insets, so it
    // must not add navigation-bar padding a second time.
    applyNavigationBarPadding: Boolean = true,
) {
    val expressiveColors = LocalExpressiveColors.current
    val haptics = rememberTraylaneHaptics()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .then(if (applyNavigationBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
    ) {
            Text(
                text = stringResource(R.string.pulse_sheet_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (pulse.totalPoints > 0) {
                    stringResource(
                        R.string.pulse_subtitle_with_points,
                        pluralStringResource(R.plurals.stage_task_count, pulse.totalTasks, pulse.totalTasks),
                        pulse.totalPoints,
                        pluralStringResource(R.plurals.stage_count, columns.size, columns.size),
                    )
                } else {
                    stringResource(
                        R.string.pulse_subtitle_no_points,
                        pluralStringResource(R.plurals.stage_task_count, pulse.totalTasks, pulse.totalTasks),
                        pluralStringResource(R.plurals.stage_count, columns.size, columns.size),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // A. Editorial Metric Trio (Active | Done | Overdue)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
            ) {
                PulseMetricCard(
                    value = pulse.activeCount,
                    label = stringResource(R.string.pulse_metric_active),
                    points = pulse.activePoints,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    sublabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("pulse_metric_active"),
                )
                PulseMetricCard(
                    value = pulse.doneCount,
                    label = stringResource(R.string.pulse_metric_done),
                    points = pulse.donePoints,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    sublabelColor = expressiveColors.doneAccent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("pulse_metric_done"),
                )
                val hasOverdue = pulse.overdueCount > 0
                PulseMetricCard(
                    value = pulse.overdueCount,
                    label = stringResource(R.string.pulse_metric_overdue),
                    points = 0,
                    containerColor = if (hasOverdue) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (hasOverdue) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    sublabelColor = if (hasOverdue) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("pulse_metric_overdue"),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // B. Stage Distribution Bar & Legend
            Text(
                text = stringResource(R.string.pulse_stage_distribution_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            val nonEmptyColumns = columns.filter { it.tasks.isNotEmpty() }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .testTag("pulse_stage_distribution_bar"),
            ) {
                nonEmptyColumns.forEach { colWithTasks ->
                    Box(
                        modifier = Modifier
                            .weight(colWithTasks.tasks.size.toFloat())
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(columnAccentColor(colWithTasks.column)),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                columns.forEach { colWithTasks ->
                    val stagePoints = colWithTasks.totalEffortPoints
                    val wipLimit = colWithTasks.column.wipLimit
                    val isOverWip = wipLimit != null && colWithTasks.totalTaskCount > wipLimit
                    val labelText = when {
                        wipLimit != null && stagePoints > 0 -> stringResource(
                            R.string.pulse_legend_wip_count_points,
                            colWithTasks.column.title,
                            colWithTasks.totalTaskCount,
                            wipLimit,
                            stagePoints,
                        )
                        wipLimit != null -> stringResource(
                            R.string.pulse_legend_wip_count,
                            colWithTasks.column.title,
                            colWithTasks.totalTaskCount,
                            wipLimit,
                        )
                        stagePoints > 0 -> stringResource(
                            R.string.pulse_legend_count_points,
                            colWithTasks.column.title,
                            colWithTasks.tasks.size,
                            stagePoints,
                        )
                        else -> stringResource(
                            R.string.pulse_legend_count,
                            colWithTasks.column.title,
                            colWithTasks.tasks.size,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(columnAccentColor(colWithTasks.column)),
                        )
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isOverWip) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isOverWip) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                        if (isOverWip) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.testTag("pulse_wip_overflow_${colWithTasks.column.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.pulse_over_wip_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // C. "Up Next" Spotlight Card or Celebratory Empty State
            val spotlight = pulse.upNext
            if (spotlight != null) {
                val (stageBg, stageFg) = columnBadgeColors(spotlight.column)
                Surface(
                    onClick = {
                        haptics.performLightTap()
                        onSelectTaskStage(spotlight.columnIndex, spotlight.task)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("board_pulse_up_next_card"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.pulse_up_next_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = stageBg,
                                contentColor = stageFg,
                            ) {
                                Text(
                                    text = spotlight.column.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Text(
                            text = spotlight.task.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PriorityBadge(priority = spotlight.task.priority)

                            spotlight.task.effortPoints?.let { points ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(R.string.effort_points_format, points),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            if (spotlight.task.dueDateLabel.isNotBlank()) {
                                val isOverdue = (spotlight.dueOffsetDays ?: 0) < 0
                                Surface(
                                    shape = CircleShape,
                                    color = if (isOverdue) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    contentColor = if (isOverdue) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = spotlight.task.dueDateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("board_pulse_all_caught_up"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Surface(
                            shape = doneCookieBadgeShape(),
                            color = expressiveColors.doneContainer,
                            contentColor = expressiveColors.doneAccent,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.pulse_all_caught_up_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.pulse_all_caught_up_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun PulseMetricCard(
    value: Int,
    label: String,
    points: Int,
    containerColor: Color,
    contentColor: Color,
    sublabelColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.heightIn(min = 104.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = contentColor,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = sublabelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (points > 0) {
                    Text(
                        text = stringResource(R.string.pulse_points_sublabel, points),
                        style = MaterialTheme.typography.labelSmall,
                        color = sublabelColor.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
