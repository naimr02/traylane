package com.naimr02.traylane.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.theme.TraylaneIcons
import com.naimr02.traylane.data.CardDensity
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.DueUrgencyLookup
import com.naimr02.traylane.ui.KanbanColumnWithTasks
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics

const val COLUMN_COLOR_PRESET_COUNT = 10

fun columnColorNameRes(accentIndex: Int): Int {
    val normalized = ((accentIndex % COLUMN_COLOR_PRESET_COUNT) + COLUMN_COLOR_PRESET_COUNT) % COLUMN_COLOR_PRESET_COUNT
    return when (normalized) {
        0 -> R.string.stage_color_blue
        1 -> R.string.stage_color_slate_blue
        2 -> R.string.stage_color_amber
        3 -> R.string.stage_color_forest_green
        4 -> R.string.stage_color_crimson
        5 -> R.string.stage_color_plum
        6 -> R.string.stage_color_teal
        7 -> R.string.stage_color_rose
        8 -> R.string.stage_color_indigo
        else -> R.string.stage_color_slate
    }
}

@Composable
fun columnAccentColorByIndex(accentIndex: Int): Color {
    val expressive = LocalExpressiveColors.current
    val normalized = ((accentIndex % COLUMN_COLOR_PRESET_COUNT) + COLUMN_COLOR_PRESET_COUNT) % COLUMN_COLOR_PRESET_COUNT
    return when (normalized) {
        0 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.secondary
        2 -> MaterialTheme.colorScheme.tertiary
        3 -> expressive.doneAccent
        4 -> MaterialTheme.colorScheme.error
        5 -> expressive.stagePlumAccent
        6 -> expressive.stageTealAccent
        7 -> expressive.stageRoseAccent
        8 -> expressive.stageIndigoAccent
        else -> expressive.stageSlateAccent
    }
}

@Composable
fun columnBadgeColorsByIndex(accentIndex: Int): Pair<Color, Color> {
    val expressive = LocalExpressiveColors.current
    val normalized = ((accentIndex % COLUMN_COLOR_PRESET_COUNT) + COLUMN_COLOR_PRESET_COUNT) % COLUMN_COLOR_PRESET_COUNT
    return when (normalized) {
        0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        2 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        3 -> expressive.doneContainer to expressive.onDoneContainer
        4 -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        5 -> expressive.stagePlumContainer to expressive.onStagePlumContainer
        6 -> expressive.stageTealContainer to expressive.onStageTealContainer
        7 -> expressive.stageRoseContainer to expressive.onStageRoseContainer
        8 -> expressive.stageIndigoContainer to expressive.onStageIndigoContainer
        else -> expressive.stageSlateContainer to expressive.onStageSlateContainer
    }
}

@Composable
fun columnAccentColor(column: KanbanColumnEntity): Color = columnAccentColorByIndex(column.accentIndex)

@Composable
fun columnBadgeColors(column: KanbanColumnEntity): Pair<Color, Color> = columnBadgeColorsByIndex(column.accentIndex)

@Composable
fun KanbanColumnCard(
    columnWithTasks: KanbanColumnWithTasks,
    columnIndex: Int,
    totalColumns: Int,
    nextColumnIsDone: Boolean,
    nextColumnAccentIndex: Int?,
    showHeader: Boolean,
    hasActiveFilters: Boolean,
    recentlyMovedTaskId: Long?,
    modifier: Modifier = Modifier,
    dueUrgencies: DueUrgencyLookup = DueUrgencyLookup(),
    cardDensity: CardDensity = CardDensity.COZY,
    onAddTaskInColumn: () -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onLongPressTask: (TaskEntity) -> Unit,
    onMoveTaskLeft: (TaskEntity) -> Unit,
    onMoveTaskRight: (TaskEntity) -> Unit,
    onClearFilters: () -> Unit,
    onSweepCompleted: (() -> Unit)? = null,
) {
    val column = columnWithTasks.column
    val tasks = columnWithTasks.tasks
    val shapes = LocalKanbanShapes.current
    val haptics = rememberTraylaneHaptics()
    val accent = columnAccentColor(column)
    val (badgeBg, badgeFg) = columnBadgeColors(column)
    val wipLimit = column.wipLimit
    val isOverWip = wipLimit != null && columnWithTasks.totalTaskCount > wipLimit

    Surface(
        shape = shapes.columnContainer,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = modifier.testTag("kanban_column_${column.id}"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Only render column header on expanded multi-column views;
            // compact phone layout already shows stage name & count in the active tab.
            if (showHeader) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )

                    Text(
                        text = column.title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    val totalEffort = columnWithTasks.totalEffortPoints
                    val summaryText = when {
                        wipLimit != null && totalEffort > 0 -> pluralStringResource(
                            R.plurals.stage_summary_tasks_with_wip_and_points,
                            wipLimit,
                            columnWithTasks.totalTaskCount,
                            wipLimit,
                            totalEffort,
                        )
                        wipLimit != null -> pluralStringResource(
                            R.plurals.stage_summary_tasks_with_wip,
                            wipLimit,
                            columnWithTasks.totalTaskCount,
                            wipLimit,
                        )
                        totalEffort > 0 -> pluralStringResource(
                            R.plurals.stage_task_count_with_points,
                            tasks.size,
                            tasks.size,
                            totalEffort,
                        )
                        else -> pluralStringResource(
                            R.plurals.stage_task_count,
                            tasks.size,
                            tasks.size,
                        )
                    }

                    Surface(
                        shape = shapes.tagPill,
                        color = if (isOverWip) MaterialTheme.colorScheme.errorContainer else badgeBg,
                        contentColor = if (isOverWip) MaterialTheme.colorScheme.onErrorContainer else badgeFg,
                        modifier = Modifier.testTag("column_summary_pill_${column.id}"),
                    ) {
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onAddTaskInColumn,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("column_add_task_${column.id}"),
                    ) {
                        Icon(
                            imageVector = TraylaneIcons.Add,
                            contentDescription = stringResource(R.string.cd_add_task_in_column, column.title),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Task list or Empty State
            if (tasks.isEmpty()) {
                EmptyColumnState(
                    columnTitle = column.title,
                    hasActiveFilters = hasActiveFilters,
                    onClearFilters = onClearFilters,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = if (showHeader) 4.dp else 14.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (cardDensity == CardDensity.COMPACT) 8.dp else 12.dp,
                    ),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (isOverWip) {
                        item(
                            key = "wip_capacity_banner",
                            contentType = "wip_banner",
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = ExpressiveMotion.effectsStandard(),
                                        fadeOutSpec = ExpressiveMotion.effectsStandard(),
                                        placementSpec = ExpressiveMotion.itemPlacementSpec,
                                    )
                                    .testTag("wip_capacity_banner_${column.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = TraylaneIcons.WarningAmber,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.wip_capacity_banner,
                                            wipLimit,
                                            column.title,
                                            columnWithTasks.totalTaskCount,
                                            wipLimit,
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    val isLastStage = columnIndex == totalColumns - 1
                    if (isLastStage && tasks.size >= 2 && onSweepCompleted != null) {
                        item(
                            key = "sweep_completed_bar",
                            contentType = "sweep_bar",
                        ) {
                            SweepCompletedBar(
                                completedCount = tasks.size,
                                totalEffortPoints = columnWithTasks.totalEffortPoints,
                                onSweepCompleted = onSweepCompleted,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ExpressiveMotion.effectsStandard(),
                                    fadeOutSpec = ExpressiveMotion.effectsStandard(),
                                    placementSpec = ExpressiveMotion.itemPlacementSpec,
                                ),
                            )
                        }
                    }

                    items(
                        items = tasks,
                        key = { it.id },
                        contentType = { cardDensity },
                    ) { task ->
                        val isLastStage = columnIndex == totalColumns - 1
                        TaskCard(
                            task = task,
                            isDoneColumn = isLastStage,
                            dueUrgency = dueUrgencies[task.id],
                            columnAccentIndex = column.accentIndex,
                            nextColumnIsDone = nextColumnIsDone,
                            nextColumnAccentIndex = nextColumnAccentIndex,
                            isEmphasized = task.id == recentlyMovedTaskId,
                            cardDensity = cardDensity,
                            canMoveLeft = columnIndex > 0,
                            canMoveRight = columnIndex < totalColumns - 1,
                            onEdit = { onEditTask(task) },
                            onLongPress = { onLongPressTask(task) },
                            onMoveLeft = { onMoveTaskLeft(task) },
                            onMoveRight = { onMoveTaskRight(task) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = ExpressiveMotion.effectsStandard(),
                                fadeOutSpec = ExpressiveMotion.effectsStandard(),
                                placementSpec = ExpressiveMotion.itemPlacementSpec,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyColumnState(
    columnTitle: String,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (hasActiveFilters) TraylaneIcons.SearchOff else TraylaneIcons.Inbox,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(
                if (hasActiveFilters) R.string.empty_filtered_title else R.string.empty_column_title,
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasActiveFilters) {
                stringResource(R.string.empty_filtered_subtitle)
            } else {
                stringResource(R.string.empty_column_subtitle, columnTitle)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (hasActiveFilters) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onClearFilters,
                modifier = Modifier.testTag("empty_clear_filters_button"),
            ) {
                Text(text = stringResource(R.string.action_clear_filters))
            }
        }
    }
}

@Composable
fun SweepCompletedBar(
    completedCount: Int,
    totalEffortPoints: Int,
    onSweepCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberTraylaneHaptics()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sweep_completed_bar"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = if (totalEffortPoints > 0) {
                    pluralStringResource(
                        R.plurals.sweep_completed_count_points,
                        completedCount,
                        completedCount,
                        totalEffortPoints,
                    )
                } else {
                    pluralStringResource(
                        R.plurals.sweep_completed_count,
                        completedCount,
                        completedCount,
                    )
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Surface(
                onClick = {
                    haptics.performLightTap()
                    onSweepCompleted()
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sweep_completed_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = TraylaneIcons.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_sweep),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Stage / column task-count label with correct singularization: "1 task" or "2 tasks".
 * Shared by the stage selector bar, column headers and every other count surface.
 */
@Composable
fun stageTaskCountLabel(count: Int): String = pluralStringResource(
    R.plurals.stage_task_count,
    count,
    count,
)
