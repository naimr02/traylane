package com.naimr02.traylane.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.CardDensity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.SubtaskItem
import com.naimr02.traylane.data.SubtaskJson
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.data.WorkspaceTemplate
import com.naimr02.traylane.ui.DueUrgency
import com.naimr02.traylane.ui.components.DynamicColorToggleCard
import com.naimr02.traylane.ui.components.SweepCompletedBar
import com.naimr02.traylane.ui.components.TaskCard
import com.naimr02.traylane.ui.components.ThemeModeSelectorCard
import com.naimr02.traylane.ui.components.columnAccentColorByIndex
import com.naimr02.traylane.ui.components.columnBadgeColorsByIndex
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WelcomeOnboardingPage(
    modifier: Modifier = Modifier,
) {
    val emblemScale = remember { Animatable(0.88f) }
    val heroSpatialSpec = ExpressiveMotion.spatialHero<Float>()

    LaunchedEffect(Unit) {
        emblemScale.animateTo(
            targetValue = 1f,
            animationSpec = heroSpatialSpec,
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 4.dp,
                shadowElevation = 3.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .size(96.dp)
                    .scale(emblemScale.value)
                    .testTag("onboarding_welcome_emblem"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = stringResource(R.string.onboarding_cd_emblem),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.28f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.onboarding_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )

            Spacer(modifier = Modifier.height(28.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OnboardingTrustBadge(
                    icon = Icons.Outlined.WifiOff,
                    label = stringResource(R.string.onboarding_badge_offline),
                )
                OnboardingTrustBadge(
                    icon = Icons.Outlined.Storage,
                    label = stringResource(R.string.onboarding_badge_local_storage),
                )
                OnboardingTrustBadge(
                    icon = Icons.Outlined.DataObject,
                    label = stringResource(R.string.onboarding_badge_json_backup),
                )
            }
        }
    }
}

@Composable
private fun OnboardingTrustBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun rememberSampleOnboardingTask(id: Long): TaskEntity {
    val title = stringResource(R.string.onboarding_sample_task_title)
    val description = stringResource(R.string.onboarding_sample_task_desc)
    val dueDateLabel = stringResource(R.string.quick_date_today)
    val tagsCsv = stringResource(R.string.onboarding_sample_task_tags)
    val sub1 = stringResource(R.string.onboarding_sample_subtask_1)
    val sub2 = stringResource(R.string.onboarding_sample_subtask_2)
    val sub3 = stringResource(R.string.onboarding_sample_subtask_3)
    val sub4 = stringResource(R.string.onboarding_sample_subtask_4)
    return remember(id, title, description, dueDateLabel, tagsCsv, sub1, sub2, sub3, sub4) {
        val subtasksJson = SubtaskJson.encode(
            listOf(
                SubtaskItem(id = "s1", title = sub1, isDone = true),
                SubtaskItem(id = "s2", title = sub2, isDone = true),
                SubtaskItem(id = "s3", title = sub3, isDone = false),
                SubtaskItem(id = "s4", title = sub4, isDone = false),
            ),
        )
        TaskEntity(
            id = id,
            columnId = 2L,
            title = title,
            description = description,
            priority = Priority.URGENT,
            dueDateLabel = dueDateLabel,
            tagsCsv = tagsCsv,
            subtasksJson = subtasksJson,
            effortPoints = 3,
            position = 0,
            createdAt = 1_700_000_000_000L,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InteractiveCompletionOnboardingPage(
    modifier: Modifier = Modifier,
) {
    val expressive = LocalExpressiveColors.current
    val haptics = rememberTraylaneHaptics()
    val sampleTask = rememberSampleOnboardingTask(id = 9001L)

    // 0 = To Do, 1 = Review (penultimate start), 2 = Done
    var demoStageIndex by rememberSaveable { mutableIntStateOf(1) }
    var isSwept by rememberSaveable { mutableStateOf(false) }

    val stageAccents = remember { listOf(0, 2, 3) }
    val isDoneStage = !isSwept && demoStageIndex == 2

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_interactive_preview_card"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val stageLabels = listOf(
                            stringResource(R.string.onboarding_stage_todo),
                            stringResource(R.string.onboarding_stage_review),
                            stringResource(R.string.onboarding_stage_done),
                        )
                        stageLabels.forEachIndexed { index, label ->
                            val isSelected = !isSwept && demoStageIndex == index
                            PreviewStagePill(
                                label = label,
                                accentColor = if (index == 2) {
                                    expressive.doneAccent
                                } else {
                                    columnAccentColorByIndex(stageAccents[index])
                                },
                                isHighlighted = isSelected,
                                isDoneHighlight = isSelected && index == 2,
                                onClick = {
                                    haptics.performLightTap()
                                    isSwept = false
                                    demoStageIndex = index
                                },
                                testTag = "onboarding_stage_pill_$index",
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isDoneStage,
                        enter = expandVertically(ExpressiveMotion.spatialDefault()) +
                            fadeIn(ExpressiveMotion.effectsDefault()),
                        exit = shrinkVertically(ExpressiveMotion.spatialFast()) +
                            fadeOut(ExpressiveMotion.effectsDefault()),
                    ) {
                        SweepCompletedBar(
                            completedCount = 1,
                            totalEffortPoints = sampleTask.effortPoints ?: 0,
                            onSweepCompleted = {
                                haptics.performLongPress()
                                isSwept = true
                            },
                        )
                    }

                    val sweepEffectsSpec = ExpressiveMotion.effectsDefault<Float>()
                    AnimatedContent(
                        targetState = isSwept,
                        transitionSpec = {
                            fadeIn(sweepEffectsSpec)
                                .togetherWith(fadeOut(sweepEffectsSpec))
                        },
                        label = "onboardingInteractiveTaskOrSwept",
                    ) { swept ->
                        if (!swept) {
                            val currentStageAccent = stageAccents[demoStageIndex]
                            val nextIndex = (demoStageIndex + 1).takeIf { it < stageAccents.size }
                            val stageTask = remember(sampleTask, demoStageIndex) {
                                sampleTask.copy(
                                    columnId = (demoStageIndex + 1).toLong(),
                                    completedAt = if (demoStageIndex == 2) 1_700_000_100_000L else null,
                                )
                            }
                            TaskCard(
                                task = stageTask,
                                isDoneColumn = demoStageIndex == 2,
                                dueUrgency = if (demoStageIndex == 2) DueUrgency.NONE else DueUrgency.TODAY,
                                columnAccentIndex = currentStageAccent,
                                nextColumnIsDone = nextIndex == 2,
                                nextColumnAccentIndex = nextIndex?.let { stageAccents[it] },
                                isEmphasized = false,
                                cardDensity = CardDensity.COZY,
                                canMoveLeft = demoStageIndex > 0,
                                canMoveRight = demoStageIndex < 2,
                                onEdit = {},
                                onLongPress = {},
                                onMoveLeft = {
                                    if (demoStageIndex > 0) {
                                        demoStageIndex -= 1
                                    }
                                },
                                onMoveRight = {
                                    if (demoStageIndex < 2) {
                                        demoStageIndex += 1
                                        if (demoStageIndex == 2) {
                                            haptics.performLongPress()
                                        }
                                    }
                                },
                                enableCardPressFeedback = false,
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_preview_swept_state"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 22.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = expressive.doneContainer,
                                        contentColor = expressive.onDoneContainer,
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Inventory2,
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.onboarding_preview_swept_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = stringResource(R.string.onboarding_preview_swept_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTap()
                                            isSwept = false
                                            demoStageIndex = 1
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("onboarding_reset_demo_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.onboarding_preview_reset_demo),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.onboarding_completion_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.onboarding_completion_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
        }
    }
}

@Composable
private fun PreviewStagePill(
    label: String,
    accentColor: Color,
    isHighlighted: Boolean,
    isDoneHighlight: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val expressive = LocalExpressiveColors.current
    val bgColor by animateColorAsState(
        targetValue = when {
            isDoneHighlight -> expressive.doneContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "previewStagePillBg",
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            isDoneHighlight -> expressive.onDoneContainer
            isHighlighted -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "previewStagePillFg",
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor,
        border = if (isHighlighted) {
            BorderStroke(1.25.dp, accentColor.copy(alpha = 0.7f))
        } else {
            null
        },
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
internal fun AppearanceOnboardingPage(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberTraylaneHaptics()
    val sampleTask = rememberSampleOnboardingTask(id = 9002L)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.onboarding_appearance_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.onboarding_appearance_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Real production TaskCard wrapped in a subtle stage container to match the board
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_appearance_preview_card"),
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    TaskCard(
                        task = sampleTask,
                        isDoneColumn = false,
                        dueUrgency = DueUrgency.TODAY,
                        columnAccentIndex = 2,
                        nextColumnIsDone = false,
                        nextColumnAccentIndex = 0,
                        isEmphasized = false,
                        cardDensity = CardDensity.COZY,
                        canMoveLeft = true,
                        canMoveRight = true,
                        onEdit = {},
                        onLongPress = {},
                        onMoveLeft = {},
                        onMoveRight = {},
                        enableCardPressFeedback = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ThemeModeSelectorCard(
                themeMode = themeMode,
                onSelectThemeMode = { mode ->
                    haptics.performLightTap()
                    onSelectThemeMode(mode)
                },
                testTagPrefix = "onboarding_theme_mode",
            )

            Spacer(modifier = Modifier.height(12.dp))

            DynamicColorToggleCard(
                useDynamicColor = useDynamicColor,
                onToggleDynamicColor = { enabled ->
                    haptics.performLightTap()
                    onToggleDynamicColor(enabled)
                },
                rowTestTag = "onboarding_dynamic_color_row",
                switchTestTag = "onboarding_dynamic_color_switch",
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private data class WorkspaceStageSpec(
    val titleRes: Int,
    val accentIndex: Int,
    val wipLimit: Int? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkspaceSetupOnboardingPage(
    selectedTemplate: WorkspaceTemplate,
    onSelectTemplate: (WorkspaceTemplate) -> Unit,
    onRestoreBackupClick: () -> Unit,
    isBusy: Boolean,
    restoreErrorMessage: String?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberTraylaneHaptics()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.onboarding_workspace_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WorkspaceTemplateCard(
                    title = stringResource(R.string.onboarding_template_default_title),
                    stages = listOf(
                        WorkspaceStageSpec(R.string.onboarding_stage_backlog, accentIndex = 0),
                        WorkspaceStageSpec(R.string.onboarding_stage_todo, accentIndex = 2),
                        WorkspaceStageSpec(R.string.onboarding_stage_in_progress, accentIndex = 1),
                        WorkspaceStageSpec(R.string.onboarding_stage_done, accentIndex = 3),
                    ),
                    selected = selectedTemplate == WorkspaceTemplate.DEFAULT_BOARD,
                    onClick = {
                        haptics.performLightTap()
                        onSelectTemplate(WorkspaceTemplate.DEFAULT_BOARD)
                    },
                    testTag = "onboarding_template_default",
                )

                WorkspaceTemplateCard(
                    title = stringResource(R.string.onboarding_template_sprint_title),
                    stages = listOf(
                        WorkspaceStageSpec(R.string.onboarding_stage_backlog, accentIndex = 0),
                        WorkspaceStageSpec(R.string.onboarding_stage_sprint_ready, accentIndex = 8),
                        WorkspaceStageSpec(R.string.onboarding_stage_in_progress, accentIndex = 1, wipLimit = 3),
                        WorkspaceStageSpec(R.string.onboarding_stage_review, accentIndex = 5),
                        WorkspaceStageSpec(R.string.onboarding_stage_done, accentIndex = 3),
                    ),
                    selected = selectedTemplate == WorkspaceTemplate.SPRINT_BOARD,
                    onClick = {
                        haptics.performLightTap()
                        onSelectTemplate(WorkspaceTemplate.SPRINT_BOARD)
                    },
                    testTag = "onboarding_template_sprint",
                )

                WorkspaceTemplateCard(
                    title = stringResource(R.string.onboarding_template_minimal_title),
                    stages = listOf(
                        WorkspaceStageSpec(R.string.onboarding_stage_todo, accentIndex = 0),
                        WorkspaceStageSpec(R.string.onboarding_stage_doing, accentIndex = 1),
                        WorkspaceStageSpec(R.string.onboarding_stage_done, accentIndex = 3),
                    ),
                    selected = selectedTemplate == WorkspaceTemplate.MINIMAL_THREE_STAGE,
                    onClick = {
                        haptics.performLightTap()
                        onSelectTemplate(WorkspaceTemplate.MINIMAL_THREE_STAGE)
                    },
                    testTag = "onboarding_template_minimal",
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    haptics.performLightTap()
                    onRestoreBackupClick()
                },
                enabled = !isBusy,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("onboarding_restore_json_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.onboarding_restore_json),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            AnimatedVisibility(
                visible = restoreErrorMessage != null,
                enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
            ) {
                restoreErrorMessage?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("onboarding_restore_error_card"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkspaceTemplateCard(
    title: String,
    stages: List<WorkspaceStageSpec>,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "templateCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "templateCardBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "templateCardBorderWidth",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .testTag(testTag),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        )
                        .border(
                            width = 2.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        ),
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                stages.forEach { stage ->
                    val stageName = stringResource(stage.titleRes)
                    val label = if (stage.wipLimit != null) {
                        stringResource(R.string.onboarding_template_wip_badge, stageName, stage.wipLimit)
                    } else {
                        stageName
                    }
                    val accent = columnAccentColorByIndex(stage.accentIndex)
                    val (badgeBg, badgeFg) = columnBadgeColorsByIndex(stage.accentIndex)
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        contentColor = badgeFg,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(doneCookieBadgeShape())
                                    .background(accent),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
