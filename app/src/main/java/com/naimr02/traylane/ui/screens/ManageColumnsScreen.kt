package com.naimr02.traylane.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.naimr02.traylane.R
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.MAX_KANBAN_STAGES
import com.naimr02.traylane.data.MIN_KANBAN_STAGES
import com.naimr02.traylane.ui.KanbanColumnWithTasks
import com.naimr02.traylane.ui.components.COLUMN_COLOR_PRESET_COUNT
import com.naimr02.traylane.ui.components.ExpressiveConnectedButtonGroup
import com.naimr02.traylane.ui.components.ExpressiveTextField
import com.naimr02.traylane.ui.components.StageTitleInputTransformation
import com.naimr02.traylane.ui.components.columnAccentColor
import com.naimr02.traylane.ui.components.columnAccentColorByIndex
import com.naimr02.traylane.ui.components.columnBadgeColors
import com.naimr02.traylane.ui.components.columnBadgeColorsByIndex
import com.naimr02.traylane.ui.components.columnColorNameRes
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalHapticsEnabled
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.ScallopedCookieShape
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import androidx.compose.ui.semantics.Role

private val WIP_LIMIT_OPTIONS: List<Int?> = listOf(null, 2, 3, 5, 8)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageColumnsScreen(
    columns: List<KanbanColumnWithTasks>,
    onAddColumn: (String, Int) -> Unit,
    onUpdateColumn: (KanbanColumnEntity, String, Int, Int?) -> Unit,
    onReorderColumn: (Long, Boolean) -> Unit,
    onReorderColumns: (List<Long>) -> Unit,
    onDeleteColumn: (KanbanColumnEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val focusManager = LocalFocusManager.current
    val hapticFeedback = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val listState = rememberLazyListState()

    val newColumnNameState = rememberTextFieldState()
    var newColumnAccentIndex by remember(columns.size) {
        mutableIntStateOf(columns.size % COLUMN_COLOR_PRESET_COUNT)
    }
    var editingColumn by remember { mutableStateOf<KanbanColumnEntity?>(null) }
    var columnPendingDelete by remember { mutableStateOf<KanbanColumnWithTasks?>(null) }

    var orderedColumns by remember { mutableStateOf(columns) }
    var draggedColumnId by remember { mutableStateOf<Long?>(null) }
    var draggedOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(columns, draggedColumnId) {
        if (draggedColumnId == null) {
            orderedColumns = columns
        }
    }

    val latestOrderedColumns by rememberUpdatedState(orderedColumns)
    val latestOnReorderColumns by rememberUpdatedState(onReorderColumns)

    val startDrag: (Long) -> Unit = { columnId ->
        draggedColumnId = columnId
        draggedOffsetY = 0f
        if (hapticsEnabled) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val handleDragDelta: (Long, Float) -> Unit = { columnId, deltaY ->
        if (draggedColumnId == columnId) {
            draggedOffsetY += deltaY
            val currentList = latestOrderedColumns
            val currentIndex = currentList.indexOfFirst { it.column.id == columnId }
            if (currentIndex != -1) {
                val visibleItems = listState.layoutInfo.visibleItemsInfo
                val currentItemInfo = visibleItems.firstOrNull { it.key == columnId }
                if (currentItemInfo != null) {
                    val currentCenter = currentItemInfo.offset + draggedOffsetY + (currentItemInfo.size / 2f)
                    if (draggedOffsetY > 0f && currentIndex < currentList.lastIndex) {
                        val nextColId = currentList[currentIndex + 1].column.id
                        val nextInfo = visibleItems.firstOrNull { it.key == nextColId }
                        if (nextInfo != null) {
                            val nextCenter = nextInfo.offset + (nextInfo.size / 2f)
                            if (currentCenter > nextCenter) {
                                val mutable = currentList.toMutableList()
                                val moved = mutable.removeAt(currentIndex)
                                mutable.add(currentIndex + 1, moved)
                                orderedColumns = mutable
                                draggedOffsetY -= (nextInfo.offset - currentItemInfo.offset).toFloat()
                                if (hapticsEnabled) {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    } else if (draggedOffsetY < 0f && currentIndex > 0) {
                        val prevColId = currentList[currentIndex - 1].column.id
                        val prevInfo = visibleItems.firstOrNull { it.key == prevColId }
                        if (prevInfo != null) {
                            val prevCenter = prevInfo.offset + (prevInfo.size / 2f)
                            if (currentCenter < prevCenter) {
                                val mutable = currentList.toMutableList()
                                val moved = mutable.removeAt(currentIndex)
                                mutable.add(currentIndex - 1, moved)
                                orderedColumns = mutable
                                draggedOffsetY += (currentItemInfo.offset - prevInfo.offset).toFloat()
                                if (hapticsEnabled) {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val finishDrag: (Long) -> Unit = { columnId ->
        if (draggedColumnId == columnId) {
            val finalIds = latestOrderedColumns.map { it.column.id }
            draggedColumnId = null
            draggedOffsetY = 0f
            latestOnReorderColumns(finalIds)
        }
    }

    val isAtMaxStages = orderedColumns.size >= MAX_KANBAN_STAGES
    val canDeleteStage = orderedColumns.size > MIN_KANBAN_STAGES

    val submitNewColumn = {
        val candidate = newColumnNameState.text.toString().trim()
        if (!isAtMaxStages && candidate.isNotBlank()) {
            onAddColumn(candidate, newColumnAccentIndex)
            newColumnNameState.setTextAndPlaceCursorAtEnd("")
            newColumnAccentIndex = (newColumnAccentIndex + 1) % COLUMN_COLOR_PRESET_COUNT
        }
        focusManager.clearFocus()
    }

    val moveUpLabel = stringResource(R.string.a11y_move_stage_up)
    val moveDownLabel = stringResource(R.string.a11y_move_stage_down)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.columns_screen_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_columns_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .imePadding(),
            ) {
                item(key = "add_column_card", contentType = "add_column") {
                    Surface(
                        shape = shapes.sectionCard,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.columns_add_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ExpressiveTextField(
                                    state = newColumnNameState,
                                    enabled = !isAtMaxStages,
                                    placeholder = stringResource(R.string.field_new_column_placeholder),
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                    inputTransformation = StageTitleInputTransformation,
                                    shape = CircleShape,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done,
                                    ),
                                    onKeyboardAction = { submitNewColumn() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("new_column_input"),
                                )
                                val canAdd = !isAtMaxStages && newColumnNameState.text.isNotBlank()
                                Button(
                                    onClick = submitNewColumn,
                                    enabled = canAdd,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    ),
                                    modifier = Modifier
                                        .size(54.dp)
                                        .testTag("add_column_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.action_add_column),
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            if (isAtMaxStages) {
                                Text(
                                    text = pluralStringResource(R.plurals.columns_max_stages_helper, MAX_KANBAN_STAGES, MAX_KANBAN_STAGES),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 6.dp, top = 8.dp)
                                        .testTag("max_stages_helper"),
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            ColumnColorSwatchRow(
                                selectedIndex = newColumnAccentIndex,
                                onSelect = { newColumnAccentIndex = it },
                                testTagPrefix = "new_column_color",
                            )
                        }
                    }
                }

                item(key = "section_header", contentType = "section_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, top = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.columns_list_section_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("stage_count_pill"),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.columns_stage_count_format,
                                    orderedColumns.size,
                                    MAX_KANBAN_STAGES,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = orderedColumns,
                    key = { _, item -> item.column.id },
                    contentType = { _, _ -> "stage_row" },
                ) { index, colWithTasks ->
                    val col = colWithTasks.column
                    val isDragging = draggedColumnId == col.id
                    val accent = columnAccentColor(col)
                    val (badgeBg, badgeFg) = columnBadgeColors(col)
                    val isDoneStage = index == orderedColumns.lastIndex
                    val wipLimit = col.wipLimit
                    val isOverWip = wipLimit != null && colWithTasks.totalTaskCount > wipLimit

                    val dragScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.02f else 1f,
                        animationSpec = ExpressiveMotion.spatialFast(),
                        label = "stage_drag_scale_${col.id}",
                    )
                    val dragElevation by animateDpAsState(
                        targetValue = if (isDragging) 6.dp else 0.dp,
                        animationSpec = ExpressiveMotion.elevationSpec,
                        label = "stage_drag_elevation_${col.id}",
                    )
                    val cardContainerColor by animateColorAsState(
                        targetValue = if (isDragging) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        animationSpec = ExpressiveMotion.effectsDefault(),
                        label = "stage_drag_bg_${col.id}",
                    )

                    Surface(
                        shape = shapes.sectionCard,
                        color = cardContainerColor,
                        shadowElevation = dragElevation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .zIndex(if (isDragging) 1f else 0f)
                            .then(
                                if (isDragging) {
                                    Modifier
                                } else {
                                    Modifier.animateItem(placementSpec = ExpressiveMotion.itemPlacementSpec)
                                },
                            )
                            .graphicsLayer {
                                translationY = if (isDragging) draggedOffsetY else 0f
                                scaleX = dragScale
                                scaleY = dragScale
                            }
                            .pointerInput(col.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startDrag(col.id) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        handleDragDelta(col.id, dragAmount.y)
                                    },
                                    onDragEnd = { finishDrag(col.id) },
                                    onDragCancel = { finishDrag(col.id) },
                                )
                            }
                            .semantics {
                                customActions = buildList {
                                    if (index > 0) {
                                        add(
                                            CustomAccessibilityAction(moveUpLabel) {
                                                onReorderColumn(col.id, true)
                                                true
                                            },
                                        )
                                    }
                                    if (index < orderedColumns.lastIndex) {
                                        add(
                                            CustomAccessibilityAction(moveDownLabel) {
                                                onReorderColumn(col.id, false)
                                                true
                                            },
                                        )
                                    }
                                }
                            }
                            .testTag("manage_column_row_${col.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        ) {
                            // Left grip handle supporting immediate vertical touch-drag
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .pointerInput(col.id) {
                                        detectDragGestures(
                                            onDragStart = { startDrag(col.id) },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                handleDragDelta(col.id, dragAmount.y)
                                            },
                                            onDragEnd = { finishDrag(col.id) },
                                            onDragCancel = { finishDrag(col.id) },
                                        )
                                    }
                                    .testTag("column_drag_handle_${col.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = stringResource(R.string.cd_drag_stage, col.title),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            // Scalloped stage color badge
                            Surface(
                                shape = doneCookieBadgeShape(),
                                color = badgeBg,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(accent),
                                    )
                                }
                            }

                            // Title + count/WIP pill + Done stage badge
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = col.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = if (isOverWip) MaterialTheme.colorScheme.errorContainer else badgeBg,
                                    contentColor = if (isOverWip) MaterialTheme.colorScheme.onErrorContainer else badgeFg,
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("column_wip_badge_${col.id}"),
                                ) {
                                    Text(
                                        text = if (wipLimit != null) {
                                            stringResource(
                                                R.string.columns_count_with_wip,
                                                colWithTasks.totalTaskCount,
                                                wipLimit,
                                            )
                                        } else {
                                            colWithTasks.totalTaskCount.toString()
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }

                                if (isDoneStage) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .testTag("column_done_stage_badge_${col.id}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.columns_done_stage_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }

                            // Two clean trailing action buttons: Edit & Delete
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                            ) {
                                IconButton(
                                    onClick = { editingColumn = col },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("column_rename_${col.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.cd_rename_column),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (colWithTasks.totalTaskCount > 0) {
                                            columnPendingDelete = colWithTasks
                                        } else {
                                            onDeleteColumn(col)
                                        }
                                    },
                                    enabled = canDeleteStage,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("column_delete_${col.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_column),
                                        tint = if (canDeleteStage) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "done_stage_footnote", contentType = "footnote") {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 4.dp, end = 4.dp)
                            .testTag("done_stage_footnote"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.columns_done_stage_footnote),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    editingColumn?.let { targetColumn ->
        EditStageSheet(
            column = targetColumn,
            onSave = { newTitle, accentIndex, wipLimit ->
                onUpdateColumn(targetColumn, newTitle, accentIndex, wipLimit)
                editingColumn = null
            },
            onDismiss = { editingColumn = null },
        )
    }

    columnPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { columnPendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.confirm_delete_column_title)) },
            text = {
                Text(
                    pluralStringResource(
                        R.plurals.confirm_delete_column_body,
                        pending.totalTaskCount,
                        pending.column.title,
                        pending.totalTaskCount,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteColumn(pending.column)
                        columnPendingDelete = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { columnPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditStageSheet(
    column: KanbanColumnEntity,
    onSave: (title: String, accentIndex: Int, wipLimit: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val shapes = LocalKanbanShapes.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    // Keyed on the stage id so Room re-emissions never rebuild the buffer mid-edit.
    val titleState = key(column.id) { rememberTextFieldState(initialText = column.title) }
    var accentIndex by remember(column.id) { mutableIntStateOf(column.accentIndex) }
    var wipLimit by remember(column.id) { mutableStateOf(column.wipLimit) }

    val canSave = titleState.text.isNotBlank()
    val offLabel = stringResource(R.string.columns_wip_off)

    val submitStage = {
        if (titleState.text.isNotBlank()) {
            onSave(titleState.text.toString().trim(), accentIndex, wipLimit)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.modalSheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = Modifier.testTag("edit_stage_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.columns_edit_stage_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.columns_edit_stage_name_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveTextField(
                state = titleState,
                lineLimits = TextFieldLineLimits.SingleLine,
                inputTransformation = StageTitleInputTransformation,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = { submitStage() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_stage_name_input"),
            )

            Spacer(modifier = Modifier.height(20.dp))

            ColumnColorSwatchRow(
                selectedIndex = accentIndex,
                onSelect = { accentIndex = it },
                testTagPrefix = "edit_column_color_${column.id}",
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.columns_wip_limit_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveConnectedButtonGroup(
                items = WIP_LIMIT_OPTIONS,
                selectedItem = wipLimit,
                onSelect = { wipLimit = it },
                labelProvider = { option -> option?.toString() ?: offLabel },
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                testTagPrefix = "edit_stage_wip",
                role = Role.RadioButton,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.columns_wip_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = shapes.primaryFab,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("edit_stage_cancel"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Button(
                    onClick = submitStage,
                    enabled = canSave,
                    shape = shapes.primaryFab,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("edit_stage_save"),
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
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
private fun ColumnColorSwatchRow(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val normalizedSelected = ((selectedIndex % COLUMN_COLOR_PRESET_COUNT) + COLUMN_COLOR_PRESET_COUNT) % COLUMN_COLOR_PRESET_COUNT

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.label_stage_color),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )

        FlowRow(
            maxItemsInEachRow = 5,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            for (idx in 0 until COLUMN_COLOR_PRESET_COUNT) {
                val isSelected = idx == normalizedSelected
                val accent = columnAccentColorByIndex(idx)
                val (badgeBg, badgeFg) = columnBadgeColorsByIndex(idx)
                val swatchScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 1f,
                    animationSpec = ExpressiveMotion.spatialFast(),
                    label = "swatch_scale_$idx",
                )
                val waveDepth by animateFloatAsState(
                    targetValue = if (isSelected) 0.085f else 0f,
                    animationSpec = ExpressiveMotion.spatialFast(),
                    label = "swatch_wave_$idx",
                )
                val morphingShape = if (waveDepth <= 0.002f) {
                    CircleShape
                } else {
                    ScallopedCookieShape(lobes = 8, waveDepthFraction = waveDepth)
                }
                val colorName = stringResource(columnColorNameRes(idx))
                val cdLabel = stringResource(R.string.cd_stage_color_swatch, colorName)

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = cdLabel }
                        .testTag("${testTagPrefix}_$idx"),
                ) {
                    Surface(
                        onClick = { onSelect(idx) },
                        shape = morphingShape,
                        color = badgeBg,
                        contentColor = badgeFg,
                        border = if (isSelected) BorderStroke(2.dp, accent) else null,
                        modifier = Modifier
                            .size(44.dp)
                            .scale(swatchScale),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
