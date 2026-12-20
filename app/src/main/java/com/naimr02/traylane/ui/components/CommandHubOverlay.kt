package com.naimr02.traylane.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.BoardPulseSnapshot
import com.naimr02.traylane.ui.KanbanColumnWithTasks
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import com.naimr02.traylane.ui.theme.hubBadgeShape

@Composable
fun CommandHubOverlay(
    transitionState: MutableTransitionState<Boolean>,
    columns: List<KanbanColumnWithTasks>,
    boardPulse: BoardPulseSnapshot,
    activeFilterCount: Int,
    archivedCount: Int,
    onOpenBoardPulse: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenManageColumns: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val haptics = rememberTraylaneHaptics()
    val visible = transitionState.targetState

    val backMotion = rememberPredictiveBackMotion()
    PredictiveBackDismissHandler(enabled = visible, motion = backMotion) { onDismiss() }

    val activeTasksCount = boardPulse.activeCount
    val activePoints = boardPulse.activePoints
    val doneTasksCount = boardPulse.doneCount

    val veilAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "command_hub_veil_alpha",
    )

    // Lightweight theme-adaptive tonal surface veil (warm alabaster in light mode, obsidian in dark mode)
    if (veilAlpha > 0.005f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.93f * veilAlpha))
                .then(
                    if (visible) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        )
                    } else {
                        Modifier
                    },
                )
                .testTag("command_hub_scrim"),
        )
    }

    AnimatedVisibility(
        visibleState = transitionState,
        enter = scaleIn(
            animationSpec = ExpressiveMotion.spatialFast(),
            initialScale = 0.90f,
            transformOrigin = TransformOrigin(0.90f, 0.06f),
        ) + fadeIn(ExpressiveMotion.effectsDefault()),
        exit = scaleOut(
            animationSpec = ExpressiveMotion.effectsDefault(),
            targetScale = 0.94f,
            transformOrigin = TransformOrigin(0.90f, 0.06f),
        ) + fadeOut(ExpressiveMotion.effectsDefault()),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 16.dp, end = 16.dp, top = 72.dp, bottom = 16.dp)
                .predictiveBackTransform(backMotion),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .testTag("command_hub_panel"),
            ) {
                // 1. Hero Workspace Card (primaryContainer with live mini stage bar)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_hub_hero_card"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = hubBadgeShape(),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(50.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = stringResource(R.string.hub_hero_title),
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.hub_hero_telemetry,
                                        columns.size,
                                        activeTasksCount,
                                        activePoints,
                                        columns.size,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Slim live mini segmented stage preview bar
                        val nonEmptyColumns = columns.filter { it.tasks.isNotEmpty() }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .testTag("command_hub_hero_stage_bar"),
                        ) {
                            nonEmptyColumns.forEach { colWithTasks ->
                                Box(
                                    modifier = Modifier
                                        .weight(colWithTasks.tasks.size.toFloat())
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(columnAccentColor(colWithTasks.column)),
                                )
                            }
                        }
                    }
                }

                // 2. Primary Board Actions (Connected Pill Stack: 24dp outer corners, 8dp inner corners, 6dp gap)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CommandHubActionRow(
                        icon = Icons.Outlined.Insights,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                        badgeShape = hubBadgeShape(),
                        title = stringResource(R.string.pulse_sheet_title),
                        trailingLabel = stringResource(
                            R.string.hub_pulse_summary,
                            activeTasksCount,
                            doneTasksCount,
                        ),
                        trailingBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        trailingFg = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp,
                            bottomStart = 8.dp,
                            bottomEnd = 8.dp,
                        ),
                        onClick = {
                            haptics.performLightTap()
                            onDismiss()
                            onOpenBoardPulse()
                        },
                        modifier = Modifier.testTag("command_hub_board_pulse"),
                    )

                    CommandHubActionRow(
                        icon = Icons.Outlined.FilterList,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                        badgeShape = hubBadgeShape(),
                        title = stringResource(R.string.hub_filter_title),
                        trailingLabel = if (activeFilterCount > 0) {
                            stringResource(R.string.hub_filter_active_count, activeFilterCount)
                        } else {
                            stringResource(R.string.hub_filter_all)
                        },
                        trailingBg = if (activeFilterCount > 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        trailingFg = if (activeFilterCount > 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        shape = RoundedCornerShape(8.dp),
                        onClick = {
                            haptics.performLightTap()
                            onDismiss()
                            onOpenFilters()
                        },
                        modifier = Modifier.testTag("command_hub_filter_tasks"),
                    )

                    CommandHubActionRow(
                        icon = Icons.Outlined.ViewColumn,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                        badgeShape = hubBadgeShape(),
                        title = stringResource(R.string.hub_manage_columns_title),
                        trailingLabel = pluralStringResource(
                            R.plurals.hub_manage_columns_stages,
                            columns.size,
                            columns.size,
                        ),
                        trailingBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        trailingFg = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        onClick = {
                            haptics.performLightTap()
                            onDismiss()
                            onOpenManageColumns()
                        },
                        modifier = Modifier.testTag("command_hub_manage_columns"),
                    )

                    CommandHubActionRow(
                        icon = Icons.Outlined.Inventory2,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconFg = MaterialTheme.colorScheme.onSurface,
                        badgeShape = hubBadgeShape(),
                        title = stringResource(R.string.archive_title),
                        trailingLabel = stringResource(R.string.archive_count_badge, archivedCount),
                        trailingBg = if (archivedCount > 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        trailingFg = if (archivedCount > 0) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        shape = RoundedCornerShape(
                            topStart = 8.dp,
                            topEnd = 8.dp,
                            bottomStart = 24.dp,
                            bottomEnd = 24.dp,
                        ),
                        onClick = {
                            haptics.performLightTap()
                            onDismiss()
                            onOpenArchive()
                        },
                        modifier = Modifier.testTag("command_hub_archive"),
                    )
                }

                // 3. Bottom Anchor Settings Card (secondaryContainer + tertiaryContainer scalloped gear badge)
                Surface(
                    onClick = {
                        haptics.performLightTap()
                        onDismiss()
                        onOpenSettings()
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .testTag("command_hub_settings"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                    ) {
                        Surface(
                            shape = hubBadgeShape(),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.hub_settings_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.size(4.dp))
            }
        }
    }
}

@Composable
private fun CommandHubActionRow(
    icon: ImageVector,
    iconBg: Color,
    iconFg: Color,
    badgeShape: Shape,
    title: String,
    trailingLabel: String,
    trailingBg: Color,
    trailingFg: Color,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .insetFocusRing(shape),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                shape = badgeShape,
                color = iconBg,
                contentColor = iconFg,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Surface(
                shape = CircleShape,
                color = trailingBg,
                contentColor = trailingFg,
            ) {
                Text(
                    text = trailingLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
