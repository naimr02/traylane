package com.naimr02.traylane.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.EFFORT_POINT_OPTIONS
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.SubtaskItem
import com.naimr02.traylane.data.SubtaskJson
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.ScheduleFilter
import com.naimr02.traylane.ui.TaskSortOrder
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskEntity?,
    initialColumnId: Long,
    columns: List<KanbanColumnEntity>,
    defaultPriority: Priority = Priority.MEDIUM,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onReorderInColumn: ((Boolean) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSave: (
        columnId: Long,
        title: String,
        description: String,
        priority: Priority,
        dueDateLabel: String,
        tagsCsv: String,
        subtasksJson: String,
        effortPoints: Int?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = LocalKanbanShapes.current.modalSheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("task_editor_sheet"),
    ) {
        TaskEditorContent(
            existingTask = existingTask,
            initialColumnId = initialColumnId,
            columns = columns,
            defaultPriority = defaultPriority,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            onReorderInColumn = onReorderInColumn,
            onDelete = onDelete,
            onSave = onSave,
            onDismiss = onDismiss,
            modifier = Modifier.testTag("task_editor_content"),
        )
    }
}

/**
 * Shared editor body: used by the compact/medium bottom sheet and the expanded inline detail pane,
 * so both surfaces share the exact same TextFieldState, InputTransformation, single-fire submit
 * latch and testTags.
 */
@Composable
fun TaskEditorContent(
    existingTask: TaskEntity?,
    initialColumnId: Long,
    columns: List<KanbanColumnEntity>,
    defaultPriority: Priority = Priority.MEDIUM,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onReorderInColumn: ((Boolean) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSave: (
        columnId: Long,
        title: String,
        description: String,
        priority: Priority,
        dueDateLabel: String,
        tagsCsv: String,
        subtasksJson: String,
        effortPoints: Int?,
    ) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    // Inline detail panes already inherit the Scaffold's navigation-bar insets.
    applyNavigationBarPadding: Boolean = true,
) {
    val shapes = LocalKanbanShapes.current
    val isNewTask = existingTask == null

    var selectedColumnId by remember(existingTask, initialColumnId) {
        mutableLongStateOf(existingTask?.columnId ?: initialColumnId)
    }
    var selectedPriority by remember(existingTask, defaultPriority) {
        mutableStateOf(existingTask?.priority ?: defaultPriority)
    }
    var dueDateLabel by remember(existingTask) { mutableStateOf(existingTask?.dueDateLabel.orEmpty()) }
    var subtasks by remember(existingTask) { mutableStateOf(existingTask?.subtasks.orEmpty()) }
    var selectedEffortPoints by remember(existingTask) { mutableStateOf(existingTask?.effortPoints) }

    // Editor text lives in TextFieldState instances keyed on the editor session (the task id), so a
    // background Room re-emission can never rebuild the buffer and wipe an in-flight edit.
    val titleState = key(existingTask?.id) {
        rememberTextFieldState(initialText = existingTask?.title.orEmpty())
    }
    val descriptionState = key(existingTask?.id) {
        rememberTextFieldState(initialText = existingTask?.description.orEmpty())
    }
    val tagsState = key(existingTask?.id) {
        rememberTextFieldState(initialText = existingTask?.tagsCsv.orEmpty())
    }
    val newSubtaskState = rememberTextFieldState()
    var hasSubmitted by remember(existingTask?.id) { mutableStateOf(false) }
    var showExtraDetails by remember(existingTask) { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val titleFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Release the editable focus before the sheet leaves the window so no dead focus trap survives
    // the dismissal and focus can return to the underlying board/trigger.
    val dismissSheet = {
        focusManager.clearFocus(force = true)
        onDismiss()
    }

    // Only steal focus once the editor surface is on screen: requesting it from a hidden sheet was
    // what made the first frame jump while the IME opened.
    LaunchedEffect(isNewTask) {
        if (isNewTask) {
            delay(120)
            titleFocusRequester.requestFocus()
        }
    }

    val addSubtask = {
        val trimmed = newSubtaskState.text.toString().trim()
        if (trimmed.isNotEmpty()) {
            subtasks = subtasks + SubtaskItem(
                id = UUID.randomUUID().toString(),
                title = trimmed,
                isDone = false,
            )
            newSubtaskState.setTextAndPlaceCursorAtEnd("")
        }
    }

    // Single-fire submit: IME Done and the Save CTA both route here, so a double-tap can no longer
    // duplicate the row / call onDismiss twice.
    val submitTask = {
        val title = titleState.text.toString()
        if (!hasSubmitted && title.isNotBlank()) {
            hasSubmitted = true
            val draftSubtask = newSubtaskState.text.toString()
            val finalSubtasks = if (draftSubtask.isNotBlank()) {
                subtasks + SubtaskItem(
                    id = UUID.randomUUID().toString(),
                    title = draftSubtask.trim(),
                    isDone = false,
                )
            } else {
                subtasks
            }
            onSave(
                selectedColumnId,
                title,
                descriptionState.text.toString(),
                selectedPriority,
                dueDateLabel,
                tagsState.text.toString(),
                SubtaskJson.encode(finalSubtasks),
                selectedEffortPoints,
            )
            dismissSheet()
        }
    }

    val activeColumn = columns.firstOrNull { it.id == selectedColumnId } ?: columns.firstOrNull()
    val descriptionText = descriptionState.text.toString()
    val tagsText = tagsState.text.toString()
    val parsedTagCount = remember(tagsText) {
        tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().size
    }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
            // 1. Pinned Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isNewTask) R.string.sheet_create_task_title else R.string.sheet_edit_task_title,
                    ),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (isNewTask && activeColumn != null) {
                    val (badgeBg, badgeFg) = columnBadgeColors(activeColumn)
                    Surface(
                        onClick = { showExtraDetails = !showExtraDetails },
                        shape = shapes.tagPill,
                        color = badgeBg,
                        contentColor = badgeFg,
                        modifier = Modifier.testTag("editor_active_column_pill"),
                    ) {
                        Text(
                            text = activeColumn.title,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                } else if (!isNewTask) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (onReorderInColumn != null) {
                            FilledTonalIconButton(
                                onClick = { onReorderInColumn(true) },
                                enabled = canMoveUp,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("editor_reorder_up"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = stringResource(R.string.cd_move_up),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { onReorderInColumn(false) },
                                enabled = canMoveDown,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("editor_reorder_down"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDownward,
                                    contentDescription = stringResource(R.string.cd_move_down),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (onDelete != null) {
                            FilledTonalIconButton(
                                onClick = {
                                    onDelete()
                                    dismissSheet()
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("editor_delete_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_task),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Independently Scrollable Middle Content Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            ) {
                ExpressiveTextField(
                    state = titleState,
                    label = stringResource(R.string.field_title_label),
                    placeholder = stringResource(R.string.field_title_placeholder),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { submitTask() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .testTag("task_title_input"),
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Material 3 Expressive Connected Button Group for Priority
                ExpressiveConnectedButtonGroup(
                    items = Priority.entries,
                    selectedItem = selectedPriority,
                    onSelect = { selectedPriority = it },
                    labelProvider = { stringResource(it.labelRes) },
                    unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    testTagPrefix = "priority_segment",
                )

                // Unified top-level Checklist section (compact & height-bounded) for both New & Edit Task
                Spacer(modifier = Modifier.height(14.dp))
                EditorChecklistSection(
                    subtasks = subtasks,
                    newSubtaskState = newSubtaskState,
                    onAddSubtask = addSubtask,
                    onToggleSubtask = { item ->
                        subtasks = subtasks.map {
                            if (it.id == item.id) it.copy(isDone = !it.isDone) else it
                        }
                    },
                    onRemoveSubtask = { item ->
                        subtasks = subtasks.filterNot { it.id == item.id }
                    },
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Collapsible "More details" toggle row with discoverable metadata indicator pills
                Surface(
                    onClick = { showExtraDetails = !showExtraDetails },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_more_details_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (showExtraDetails) R.string.action_less_details else R.string.action_more_details,
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )

                        if (!showExtraDetails) {
                            selectedEffortPoints?.let { points ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.testTag("more_details_effort_badge"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.effort_points_format, points),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (dueDateLabel.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = dueDateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            if (parsedTagCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ) {
                                    Text(
                                        text = if (parsedTagCount == 1) {
                                            stringResource(R.string.indicator_tag_single)
                                        } else {
                                            stringResource(R.string.indicator_tags_plural, parsedTagCount)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (descriptionText.isNotBlank() &&
                                selectedEffortPoints == null &&
                                dueDateLabel.isBlank() &&
                                parsedTagCount == 0
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ) {
                                    Text(
                                        text = stringResource(R.string.indicator_notes),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = if (showExtraDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showExtraDetails,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(14.dp))

                        EditorColumnSelectorSection(
                            columns = columns,
                            selectedColumnId = selectedColumnId,
                            onSelectColumn = { selectedColumnId = it },
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.field_effort_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpressiveConnectedButtonGroup(
                            items = EFFORT_POINT_OPTIONS,
                            selectedItem = selectedEffortPoints,
                            onSelect = { selectedEffortPoints = it },
                            labelProvider = { points ->
                                if (points == null) {
                                    stringResource(R.string.effort_none)
                                } else {
                                    stringResource(R.string.effort_points_format, points)
                                }
                            },
                            unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            testTagPrefix = "effort_segment",
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.effort_guide_caption),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        ExpressiveTextField(
                            state = descriptionState,
                            label = stringResource(R.string.field_description_label),
                            placeholder = stringResource(R.string.field_description_placeholder),
                            lineLimits = TextFieldLineLimits.MultiLine(
                                minHeightInLines = 2,
                                maxHeightInLines = 4,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_description_input"),
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.field_due_date_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Tactile Due Date selector opening a real Material 3 DatePickerDialog
                        Surface(
                            onClick = { showDatePickerDialog = true },
                            shape = shapes.textField,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("task_due_picker_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = if (dueDateLabel.isNotBlank()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = dueDateLabel.ifBlank { stringResource(R.string.field_due_date_placeholder) },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (dueDateLabel.isNotBlank()) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stringResource(R.string.action_pick_date),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick date chips: Today, Tomorrow, and Clear
                        val todayLabel = stringResource(R.string.quick_date_today)
                        val tomorrowLabel = stringResource(R.string.quick_date_tomorrow)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ExpressiveTonalPillChip(
                                label = todayLabel,
                                selected = dueDateLabel.equals(todayLabel, ignoreCase = true),
                                onClick = { dueDateLabel = todayLabel },
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                showCheckmarkWhenSelected = false,
                                modifier = Modifier.testTag("quick_date_today"),
                            )
                            ExpressiveTonalPillChip(
                                label = tomorrowLabel,
                                selected = dueDateLabel.equals(tomorrowLabel, ignoreCase = true),
                                onClick = { dueDateLabel = tomorrowLabel },
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                showCheckmarkWhenSelected = false,
                                modifier = Modifier.testTag("quick_date_tomorrow"),
                            )
                            if (dueDateLabel.isNotBlank()) {
                                Surface(
                                    onClick = { dueDateLabel = "" },
                                    shape = shapes.tagPill,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_date_clear"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.action_clear),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ExpressiveTextField(
                            state = tagsState,
                            label = stringResource(R.string.field_tags_label),
                            placeholder = stringResource(R.string.field_tags_placeholder),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            inputTransformation = TagCsvInputTransformation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_tags_input"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // 4. Pinned Bottom Action Bar (Cancel | Save)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (applyNavigationBarPadding) Modifier.navigationBarsPadding() else Modifier)
                            .imePadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                    ) {
                        FilledTonalButton(
                            onClick = dismissSheet,
                            shape = shapes.primaryFab,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("task_editor_cancel"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Button(
                            onClick = submitTask,
                            enabled = titleState.text.isNotBlank(),
                            shape = shapes.primaryFab,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("task_editor_save"),
                        ) {
                            Text(
                                text = stringResource(
                                    if (isNewTask) R.string.action_create else R.string.action_save,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dueDateLabel = formatUtcDateMillis(millis)
                        }
                        showDatePickerDialog = false
                    },
                    modifier = Modifier.testTag("date_picker_confirm"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePickerDialog = false },
                    modifier = Modifier.testTag("date_picker_cancel"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatUtcDateMillis(utcMillis: Long): String {
    val formatter = SimpleDateFormat("MMM d", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(utcMillis))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterTasksSheet(
    selectedPriority: Priority?,
    selectedTag: String?,
    selectedSchedule: ScheduleFilter,
    sortOrder: TaskSortOrder,
    allTags: List<String>,
    hasActiveFilters: Boolean,
    onSelectPriority: (Priority?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSelectSchedule: (ScheduleFilter) -> Unit,
    onSelectSortOrder: (TaskSortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val shapes = LocalKanbanShapes.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.modalSheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("filter_tasks_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.sheet_filter_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.sheet_filter_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.filter_section_schedule),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveConnectedButtonGroup(
                items = ScheduleFilter.entries,
                selectedItem = selectedSchedule,
                onSelect = onSelectSchedule,
                labelProvider = { stringResource(it.labelRes) },
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                testTagPrefix = "filter_schedule",
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.filter_section_sort),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveConnectedButtonGroup(
                items = TaskSortOrder.entries,
                selectedItem = sortOrder,
                onSelect = onSelectSortOrder,
                labelProvider = { stringResource(it.labelRes) },
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                testTagPrefix = "filter_sort",
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.filter_section_priority),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveConnectedButtonGroup(
                items = Priority.entries,
                selectedItem = selectedPriority,
                onSelect = onSelectPriority,
                labelProvider = { stringResource(it.labelRes) },
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                testTagPrefix = "filter_priority",
            )

            if (allTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.filter_section_tags),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    allTags.forEach { tag ->
                        val isSelected = selectedTag == tag
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectTag(tag) },
                            shape = CircleShape,
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            label = {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("filter_tag_$tag"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = {
                        onClearFilters()
                        onDismiss()
                    },
                    enabled = hasActiveFilters,
                    shape = shapes.primaryFab,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("filter_sheet_clear"),
                ) {
                    Text(
                        text = stringResource(R.string.action_clear_filters),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Button(
                    onClick = onDismiss,
                    shape = shapes.primaryFab,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("filter_sheet_done"),
                ) {
                    Text(
                        text = stringResource(R.string.action_done),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorColumnSelectorSection(
    columns: List<KanbanColumnEntity>,
    selectedColumnId: Long,
    onSelectColumn: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.field_column_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            columns.forEach { col ->
                val selected = col.id == selectedColumnId
                val accent = columnAccentColor(col)
                val bgColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    animationSpec = ExpressiveMotion.effectsDefault(),
                    label = "col_chip_bg_${col.id}",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = ExpressiveMotion.effectsDefault(),
                    label = "col_chip_fg_${col.id}",
                )

                Surface(
                    onClick = { onSelectColumn(col.id) },
                    shape = CircleShape,
                    color = bgColor,
                    contentColor = fgColor,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("editor_column_segment_${col.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.onPrimary else accent),
                        )
                        Text(
                            text = col.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorChecklistSection(
    subtasks: List<SubtaskItem>,
    newSubtaskState: TextFieldState,
    onAddSubtask: () -> Unit,
    onToggleSubtask: (SubtaskItem) -> Unit,
    onRemoveSubtask: (SubtaskItem) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.field_checklist_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (subtasks.isNotEmpty()) {
                val doneCount = subtasks.count { it.isDone }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = "$doneCount/${subtasks.size}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (subtasks.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 164.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                ) {
                    subtasks.forEach { item ->
                        SubtaskEditorRow(
                            item = item,
                            onToggle = { onToggleSubtask(item) },
                            onRemove = { onRemoveSubtask(item) },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ExpressiveTextField(
                state = newSubtaskState,
                placeholder = stringResource(R.string.field_add_subtask_placeholder),
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = { onAddSubtask() },
                modifier = Modifier
                    .weight(1f)
                    .testTag("subtask_new_input"),
            )
            FilledTonalIconButton(
                onClick = onAddSubtask,
                enabled = newSubtaskState.text.isNotBlank(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("subtask_add_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_subtask),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun SubtaskEditorRow(
    item: SubtaskItem,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
) {
    val haptics = rememberTraylaneHaptics()
    val checkScale by animateFloatAsState(
        targetValue = if (item.isDone) 1.08f else 1f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "subtask_check_scale_${item.id}",
    )
    val checkBg by animateColorAsState(
        targetValue = if (item.isDone) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "subtask_check_bg_${item.id}",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        IconButton(
            onClick = {
                haptics.performLightTap()
                onToggle()
            },
            modifier = Modifier
                .size(40.dp)
                .testTag("subtask_toggle_${item.id}"),
        ) {
            Surface(
                shape = CircleShape,
                color = checkBg,
                border = if (item.isDone) {
                    null
                } else {
                    BorderStroke(1.8.dp, MaterialTheme.colorScheme.outline)
                },
                modifier = Modifier
                    .size(20.dp)
                    .scale(checkScale),
            ) {
                if (item.isDone) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.cd_toggle_subtask),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = if (item.isDone) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .size(40.dp)
                .testTag("subtask_remove_${item.id}"),
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.cd_remove_subtask),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskQuickActionsSheet(
    task: TaskEntity,
    columns: List<KanbanColumnEntity>,
    onMoveToColumn: (KanbanColumnEntity) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val shapes = LocalKanbanShapes.current
    val currentColumn = remember(columns, task.columnId) {
        columns.firstOrNull { it.id == task.columnId }
    }
    val otherColumns = remember(columns, task.columnId) {
        columns.filter { it.id != task.columnId }
    }

    val currentAccent = currentColumn?.let { columnAccentColor(it) } ?: MaterialTheme.colorScheme.primary
    val (currentBadgeBg, currentBadgeFg) = currentColumn?.let { columnBadgeColors(it) }
        ?: (MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.modalSheet,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("quick_actions_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            // 1. Tonal Preview Header Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_actions_header_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    val isFinalStage = columns.lastOrNull()?.id == currentColumn?.id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(doneCookieBadgeShape())
                            .background(currentBadgeBg),
                    ) {
                        if (isFinalStage) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = currentBadgeFg,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(currentAccent),
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PriorityBadge(priority = task.priority)
                            if (currentColumn != null) {
                                Text(
                                    text = currentColumn.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Clean 2-Column Stage Destination Tiles
            if (otherColumns.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.quick_actions_move_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                val columnRows = remember(otherColumns) { otherColumns.chunked(2) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    columnRows.forEach { rowColumns ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowColumns.forEach { targetCol ->
                                val accent = columnAccentColor(targetCol)
                                val (badgeBg, badgeFg) = columnBadgeColors(targetCol)
                                Surface(
                                    onClick = {
                                        onMoveToColumn(targetCol)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = badgeBg,
                                    contentColor = badgeFg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("quick_move_to_${targetCol.id}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(accent),
                                        )
                                        Text(
                                            text = targetCol.title,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = badgeFg.copy(alpha = 0.75f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Connected Expressive Action Pair (Duplicate | Delete)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = {
                        onDuplicate()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(
                        topStart = CornerSize(50),
                        bottomStart = CornerSize(50),
                        topEnd = CornerSize(8.dp),
                        bottomEnd = CornerSize(8.dp),
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quick_action_duplicate"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_duplicate),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }

                FilledTonalButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(
                        topStart = CornerSize(8.dp),
                        bottomStart = CornerSize(8.dp),
                        topEnd = CornerSize(50),
                        bottomEnd = CornerSize(50),
                    ),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quick_action_delete"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
