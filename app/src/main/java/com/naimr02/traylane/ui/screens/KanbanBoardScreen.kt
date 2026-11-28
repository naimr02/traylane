package com.naimr02.traylane.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffold
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.theme.TraylaneIcons
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.QuickCaptureTargetStage
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.HeroMoment
import com.naimr02.traylane.ui.KanbanColumnWithTasks
import com.naimr02.traylane.ui.KanbanUiState
import com.naimr02.traylane.ui.KanbanViewModel
import com.naimr02.traylane.ui.ScheduleFilter
import com.naimr02.traylane.ui.TaskSortOrder
import com.naimr02.traylane.ui.UndoEvent
import com.naimr02.traylane.ui.components.BoardPulseContent
import com.naimr02.traylane.ui.components.BoardPulseSheet
import com.naimr02.traylane.ui.components.CommandHubOverlay
import com.naimr02.traylane.ui.components.ExpressiveTextField
import com.naimr02.traylane.ui.components.FilterTasksSheet
import com.naimr02.traylane.ui.components.ExpressiveToast
import com.naimr02.traylane.ui.components.ExpressiveToastHost
import com.naimr02.traylane.ui.components.ExpressiveToastKind
import com.naimr02.traylane.ui.components.KanbanColumnCard
import com.naimr02.traylane.ui.components.insetFocusRing
import com.naimr02.traylane.ui.components.TaskEditorContent
import com.naimr02.traylane.ui.components.TaskEditorSheet
import com.naimr02.traylane.ui.components.TaskQuickActionsSheet
import com.naimr02.traylane.ui.components.columnAccentColor
import com.naimr02.traylane.ui.components.columnBadgeColors
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.MorphingCookieToSquircleShape
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun KanbanBoardScreen(
    viewModel: KanbanViewModel,
    onOpenManageColumns: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shapes = LocalKanbanShapes.current
    val haptics = rememberTraylaneHaptics()
    val coroutineScope = rememberCoroutineScope()

    // Single breakpoint source: material3-adaptive's currentWindowAdaptiveInfo(). No
    // material3-window-size-class dependency is added alongside it.
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val boardLayout = boardLayoutModeFor(adaptiveInfo.windowSizeClass)
    val isExpandedBoard = boardLayout == BoardLayoutMode.EXPANDED
    val listDetailNavigator = rememberListDetailPaneScaffoldNavigator<Long>()
    val supportingNavigator = rememberSupportingPaneScaffoldNavigator<Unit>()

    // Sheet state is Bundle-safe (booleans + ids), so it survives rotation and foldable posture
    // switches without dropping an open sheet.
    var editorTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editorInitialColumnId by remember { mutableStateOf<Long?>(null) }
    var showEditorSheet by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showBoardPulseSheet by rememberSaveable { mutableStateOf(false) }
    var showCommandHub by remember { mutableStateOf(false) }
    val commandHubTransitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(showCommandHub) {
        commandHubTransitionState.targetState = showCommandHub
    }
    var splitMenuExpanded by remember { mutableStateOf(false) }
    var quickActionsTaskId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Board search text is owned by the field (TextFieldState); the ViewModel query is mirrored in
    // both directions so a Room/filter re-emission can never rebuild the buffer mid-typing.
    val searchQueryState = rememberTextFieldState(initialText = uiState.searchQuery)
    // M3 1.5.0 SearchBarState drives the collapsed pill <-> expanded full-screen search animation.
    val searchBarState = rememberSearchBarState()
    LaunchedEffect(searchQueryState) {
        var lastPushed = searchQueryState.text.toString()
        snapshotFlow { searchQueryState.text.toString() }.collect { current ->
            if (current != lastPushed) {
                lastPushed = current
                viewModel.updateSearchQuery(current)
            }
        }
    }
    LaunchedEffect(uiState.searchQuery) {
        if (searchQueryState.text.toString() != uiState.searchQuery) {
            searchQueryState.setTextAndPlaceCursorAtEnd(uiState.searchQuery)
        }
    }

    // Keep editing task synced with Room state if reordered in place
    val activeEditorTask = remember(editorTaskId, uiState.columns) {
        val id = editorTaskId ?: return@remember null
        uiState.columns.asSequence()
            .flatMap { it.tasks.asSequence() }
            .firstOrNull { it.id == id }
    }

    // Quick-actions target is persisted as an id and re-resolved from the latest board state, so
    // the sheet never serializes a TaskEntity and never survives as a stale copy.
    val quickActionsTask = quickActionsTaskId?.let { id ->
        uiState.columns.asSequence()
            .flatMap { it.tasks.asSequence() }
            .firstOrNull { it.id == id }
    }
    // Predictive back: dismiss the topmost overlay / inline pane first, leaving system
    // Predictive Back-to-Home unobstructed on the resting board. If the gesture is cancelled the
    // progress flow is cancelled and nothing is dismissed.
    val hasDismissableOverlay = splitMenuExpanded || uiState.isSearchActive || showCommandHub ||
        showFilterSheet || showBoardPulseSheet || showEditorSheet || quickActionsTask != null
    PredictiveBackHandler(enabled = hasDismissableOverlay) { progress ->
        var committed = false
        try {
            progress.collect { }
            committed = true
        } catch (cancellation: CancellationException) {
            throw cancellation
        }
        if (committed) {
            when {
                splitMenuExpanded -> splitMenuExpanded = false
                uiState.isSearchActive -> viewModel.closeSearch()
                showCommandHub -> showCommandHub = false
                showFilterSheet -> showFilterSheet = false
                showBoardPulseSheet -> {
                    showBoardPulseSheet = false
                    if (isExpandedBoard) {
                        coroutineScope.launch {
                            if (supportingNavigator.canNavigateBack()) supportingNavigator.navigateBack()
                        }
                    }
                }
                showEditorSheet -> {
                    showEditorSheet = false
                    editorTaskId = null
                    if (isExpandedBoard) {
                        coroutineScope.launch {
                            if (listDetailNavigator.canNavigateBack()) listDetailNavigator.navigateBack()
                        }
                    }
                }
                else -> quickActionsTaskId = null
            }
        }
    }

    // Keep the adaptive pane navigators in sync with the overlay state flags.
    LaunchedEffect(showEditorSheet, boardLayout) {
        if (isExpandedBoard && showEditorSheet) {
            listDetailNavigator.navigateTo(ListDetailPaneScaffoldRole.Detail, editorTaskId ?: -1L)
        } else if (listDetailNavigator.canNavigateBack()) {
            listDetailNavigator.navigateBack()
        }
    }
    LaunchedEffect(showBoardPulseSheet, boardLayout) {
        if (isExpandedBoard && showBoardPulseSheet) {
            supportingNavigator.navigateTo(SupportingPaneScaffoldRole.Supporting, Unit)
        } else if (supportingNavigator.canNavigateBack()) {
            supportingNavigator.navigateBack()
        }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { uiState.columns.size.coerceAtLeast(1) },
    )
    val expandedRowState = rememberLazyListState()
    // Hoisted out of the pager callbacks: MotionScheme specs are composition-scoped.
    val defaultSpatialSpec = ExpressiveMotion.spatialDefault<Float>()

    // Editor routing shared by the sheet (Compact/Medium) and the inline detail pane (Expanded).
    val editorFallbackColumnId = editorInitialColumnId ?: uiState.columns.firstOrNull()?.column?.id ?: 0L
    val editorParentColumn = activeEditorTask?.let { task ->
        uiState.columns.firstOrNull { it.column.id == task.columnId }
    }
    val editorTaskIndex = if (activeEditorTask != null && editorParentColumn != null) {
        editorParentColumn.tasks.indexOfFirst { it.id == activeEditorTask.id }
    } else {
        -1
    }
    val editorCanMoveUp = editorTaskIndex > 0
    val editorCanMoveDown = editorParentColumn != null &&
        editorTaskIndex in 0 until editorParentColumn.tasks.lastIndex
    val editorOnReorder: ((Boolean) -> Unit)? = activeEditorTask?.let { task ->
        { moveUp -> viewModel.reorderTaskInColumn(task.id, moveUp) }
    }
    val editorOnDelete: (() -> Unit)? = activeEditorTask?.let { task ->
        { viewModel.deleteTask(task.id) }
    }
    val editorOnSave: (Long, String, String, Priority, String, String, String, Int?) -> Unit =
        { columnId, title, description, priority, dueDateLabel, tagsCsv, subtasksJson, effortPoints ->
            val existing = activeEditorTask
            if (existing == null) {
                viewModel.createTask(
                    columnId = columnId,
                    title = title,
                    description = description,
                    priority = priority,
                    dueDateLabel = dueDateLabel,
                    tagsCsv = tagsCsv,
                    subtasksJson = subtasksJson,
                    effortPoints = effortPoints,
                )
            } else {
                viewModel.updateTask(
                    task = existing,
                    targetColumnId = columnId,
                    title = title,
                    description = description,
                    priority = priority,
                    dueDateLabel = dueDateLabel,
                    tagsCsv = tagsCsv,
                    subtasksJson = subtasksJson,
                    effortPoints = effortPoints,
                )
            }
        }
    val dismissEditor = {
        showEditorSheet = false
        editorTaskId = null
    }

    // Hoisted once so KanbanColumnCard / TaskCard never see fresh lambdas when unrelated UI state
    // (toast, pulse, hub) changes recompose the board.
    val boardColumnActions = remember(viewModel) {
        BoardColumnActions(
            onAddTaskInColumn = { columnId ->
                editorTaskId = null
                editorInitialColumnId = columnId
                showEditorSheet = true
            },
            onEditTask = { task ->
                editorTaskId = task.id
                editorInitialColumnId = task.columnId
                showEditorSheet = true
            },
            onLongPressTask = { task -> quickActionsTaskId = task.id },
            onMoveTaskLeft = { task -> viewModel.moveTaskAdjacent(task, moveRight = false) },
            onMoveTaskRight = { task -> viewModel.moveTaskAdjacent(task, moveRight = true) },
            onClearFilters = { viewModel.clearFilters() },
            onSweepCompleted = { columnId -> viewModel.sweepCompletedStage(columnId) },
        )
    }

    // Keep pager page within bounds if columns are deleted
    LaunchedEffect(uiState.columns.size) {
        if (uiState.columns.isNotEmpty() && pagerState.currentPage >= uiState.columns.size) {
            pagerState.scrollToPage(uiState.columns.lastIndex)
        }
    }

    val activeFilterCount = (if (uiState.selectedPriority != null) 1 else 0) +
        (if (uiState.selectedTag != null) 1 else 0) +
        (if (uiState.scheduleFilter != ScheduleFilter.ALL) 1 else 0)
    val showFilterSummaryBar = activeFilterCount > 0 || uiState.sortOrder != TaskSortOrder.MANUAL

    // One single bottom toast queue: hero moments and undo events share the same slot, and the most
    // recent trigger always replaces the previous one (never two popups on screen at once).
    val activeToast: ExpressiveToast? = run {
        val hero = uiState.heroMoment
        val undo = uiState.undoEvent
        val undoLabel = stringResource(R.string.action_undo)
        when {
            hero != null && (undo == null || hero.nonce >= undo.nonce) -> when (hero) {
                is HeroMoment.TaskCompleted -> ExpressiveToast(
                    message = stringResource(R.string.hero_task_done_title),
                    detail = hero.taskTitle,
                    kind = ExpressiveToastKind.Positive,
                    actionLabel = undoLabel,
                    onAction = { viewModel.undoTaskCompleted(hero) },
                    nonce = hero.nonce,
                )
                is HeroMoment.TaskCreated -> ExpressiveToast(
                    message = stringResource(R.string.hero_task_created_title),
                    detail = hero.taskTitle,
                    kind = ExpressiveToastKind.Positive,
                    nonce = hero.nonce,
                )
            }
            undo != null -> when (undo) {
                is UndoEvent.MovedToDone -> ExpressiveToast(
                    message = stringResource(
                        R.string.snackbar_moved_done_format,
                        undo.taskTitle,
                        undo.destinationStageName,
                    ),
                    kind = ExpressiveToastKind.Info,
                    actionLabel = undoLabel,
                    onAction = { viewModel.undoEvent(undo) },
                    nonce = undo.nonce,
                )
                is UndoEvent.TaskDeleted -> ExpressiveToast(
                    message = stringResource(R.string.snackbar_deleted_task_format, undo.task.title),
                    kind = ExpressiveToastKind.Destructive,
                    actionLabel = undoLabel,
                    onAction = { viewModel.undoEvent(undo) },
                    nonce = undo.nonce,
                )
                is UndoEvent.TasksSwept -> ExpressiveToast(
                    message = stringResource(R.string.snackbar_swept_to_archive, undo.tasks.size),
                    kind = ExpressiveToastKind.Destructive,
                    actionLabel = undoLabel,
                    onAction = { viewModel.undoEvent(undo) },
                    nonce = undo.nonce,
                )
            }
            else -> null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                BoardHeader(
                    uiState = uiState,
                    onToggleSearch = {
                        haptics.performLightTap()
                        viewModel.toggleSearch()
                    },
                )

                // M3 1.5.0 SearchBar + ExpandedFullScreenSearchBar driven by rememberSearchBarState()
                if (uiState.isSearchActive) {
                    BoardSearchBar(
                        textFieldState = searchQueryState,
                        searchBarState = searchBarState,
                        placeholder = stringResource(R.string.search_tasks_placeholder),
                        matchCount = uiState.columns.sumOf { it.tasks.size },
                        onClear = { searchQueryState.setTextAndPlaceCursorAtEnd("") },
                        onClose = { viewModel.closeSearch() },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }

                // Compact active-filter bar shown when priority, tag, schedule filter, or urgency sort is active
                AnimatedVisibility(
                    visible = showFilterSummaryBar,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    ActiveFiltersSummaryRow(
                        selectedPriority = uiState.selectedPriority,
                        selectedTag = uiState.selectedTag,
                        selectedSchedule = uiState.scheduleFilter,
                        sortOrder = uiState.sortOrder,
                        onClearPriority = { viewModel.selectPriorityFilter(null) },
                        onClearTag = { viewModel.selectTagFilter(null) },
                        onClearSchedule = { viewModel.selectScheduleFilter(ScheduleFilter.ALL) },
                        onClearSortOrder = { viewModel.selectSortOrder(TaskSortOrder.MANUAL) },
                        onClearAll = viewModel::clearFilters,
                    )
                }

                // Adaptive Kanban Board (material3-adaptive 1.3.0):
                // Compact  -> stage selector + single-column HorizontalPager + modal sheets
                // Medium   -> two columns side by side, no single-column pager
                // Expanded -> multi-column LazyRow with inline detail / supporting panes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (uiState.columns.isNotEmpty()) {
                        when (boardLayout) {
                            BoardLayoutMode.EXPANDED -> {
                                SupportingPaneScaffold(
                                    directive = supportingNavigator.scaffoldDirective,
                                    scaffoldState = supportingNavigator.scaffoldState,
                                    mainPane = {
                                        ListDetailPaneScaffold(
                                            directive = listDetailNavigator.scaffoldDirective,
                                            scaffoldState = listDetailNavigator.scaffoldState,
                                            listPane = {
                                                BoardColumnsRow(
                                                    columns = uiState.columns,
                                                    boardState = uiState,
                                                    rowState = expandedRowState,
                                                    actions = boardColumnActions,
                                                )
                                            },
                                            detailPane = {
                                                if (showEditorSheet) {
                                                    TaskEditorContent(
                                                        existingTask = activeEditorTask,
                                                        initialColumnId = editorFallbackColumnId,
                                                        columns = uiState.columns.map { it.column },
                                                        defaultPriority = uiState.defaultPriority,
                                                        canMoveUp = editorCanMoveUp,
                                                        canMoveDown = editorCanMoveDown,
                                                        onReorderInColumn = editorOnReorder,
                                                        onDelete = editorOnDelete,
                                                        onSave = editorOnSave,
                                                        onDismiss = dismissEditor,
                                                        applyNavigationBarPadding = false,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .testTag("task_editor_pane"),
                                                    )
                                                }
                                            },
                                        )
                                    },
                                    supportingPane = {
                                        BoardPulseContent(
                                            columns = uiState.pulseColumns,
                                            pulse = uiState.boardPulse,
                                            onSelectTaskStage = { targetIndex, task ->
                                                viewModel.focusTaskFromPulse(task.id)
                                                coroutineScope.launch {
                                                    val boundedIndex = targetIndex.coerceIn(
                                                        0,
                                                        (uiState.columns.size - 1).coerceAtLeast(0),
                                                    )
                                                    expandedRowState.animateScrollToItem(boundedIndex)
                                                    showBoardPulseSheet = false
                                                }
                                            },
                                            onDismiss = { showBoardPulseSheet = false },
                                            applyNavigationBarPadding = false,
                                            modifier = Modifier.testTag("board_pulse_pane"),
                                        )
                                    },
                                )
                            }

                            BoardLayoutMode.MEDIUM -> {
                                MediumBoardLayout(
                                    columns = uiState.columns,
                                    boardState = uiState,
                                    selectedIndex = pagerState.currentPage,
                                    onSelectColumn = { targetIndex ->
                                        haptics.performLightTap()
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(
                                                page = targetIndex,
                                                animationSpec = defaultSpatialSpec,
                                            )
                                        }
                                    },
                                    actions = boardColumnActions,
                                )
                            }

                            BoardLayoutMode.COMPACT -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    ExpressiveStageSelectorBar(
                                        columns = uiState.columns,
                                        selectedIndex = pagerState.currentPage,
                                        onSelectColumn = { targetIndex ->
                                            haptics.performLightTap()
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = targetIndex,
                                                    animationSpec = defaultSpatialSpec,
                                                )
                                            }
                                        },
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalPager(
                                        state = pagerState,
                                        key = { pageIndex ->
                                            uiState.columns.getOrNull(pageIndex)?.column?.id ?: pageIndex
                                        },
                                        beyondViewportPageCount = 1,
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        pageSpacing = 12.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                    ) { pageIndex ->
                                        uiState.columns.getOrNull(pageIndex)?.let { colWithTasks ->
                                            BoardColumnEntry(
                                                index = pageIndex,
                                                colWithTasks = colWithTasks,
                                                columns = uiState.columns,
                                                boardState = uiState,
                                                showHeader = false,
                                                actions = boardColumnActions,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(bottom = 12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Centered M3 Expressive Split Button with floating tonal pill options above it
        if (uiState.columns.isNotEmpty()) {
            ExpressiveNewTaskSplitButton(
                columns = uiState.columns,
                expanded = splitMenuExpanded,
                onExpandedChange = { splitMenuExpanded = it },
                onCreateInActiveColumn = {
                    splitMenuExpanded = false
                    val currentCol = when (uiState.defaultTargetStage) {
                        QuickCaptureTargetStage.CURRENT_STAGE ->
                            uiState.columns.getOrNull(pagerState.currentPage)?.column
                                ?: uiState.columns.first().column
                        QuickCaptureTargetStage.FIRST_STAGE ->
                            uiState.columns.first().column
                    }
                    editorTaskId = null
                    editorInitialColumnId = currentCol.id
                    showEditorSheet = true
                },
                onCreateInColumn = { columnId ->
                    splitMenuExpanded = false
                    editorTaskId = null
                    editorInitialColumnId = columnId
                    showEditorSheet = true
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
            )
        }

        // Single bottom-anchored M3E tonal toast, 12dp above the split button.
        ExpressiveToastHost(
            toast = activeToast,
            onDismiss = {
                viewModel.dismissHeroMoment()
                viewModel.dismissUndoEvent()
            },
            bottomClearance = 88.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp)
                .zIndex(30f),
        )

        // Expandable Material 3 Expressive Command Hub overlay (conditionally composed to release nodes when closed)
        if (showCommandHub || !commandHubTransitionState.isIdle || commandHubTransitionState.currentState) {
            CommandHubOverlay(
                transitionState = commandHubTransitionState,
                columns = uiState.pulseColumns,
                boardPulse = uiState.boardPulse,
                activeFilterCount = activeFilterCount,
                archivedCount = uiState.archivedCount,
                onOpenBoardPulse = { showBoardPulseSheet = true },
                onOpenFilters = { showFilterSheet = true },
                onOpenManageColumns = onOpenManageColumns,
                onOpenArchive = onOpenArchive,
                onOpenSettings = onOpenSettings,
                onDismiss = { showCommandHub = false },
                modifier = Modifier.zIndex(10f),
            )
        }

        // Single morphing Trigger / Dismiss button in the exact top-right header slot, elevated above the veil
        MorphingWorkspaceHubButton(
            isOpen = showCommandHub,
            activeFilterCount = activeFilterCount,
            onToggle = {
                haptics.performLightTap()
                showCommandHub = !showCommandHub
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 8.dp, end = 12.dp)
                .zIndex(20f),
        )

    }

    // Long-Press Quick Actions Sheet (Jump to any stage, Duplicate, Delete)
    quickActionsTask?.let { targetTask ->
        TaskQuickActionsSheet(
            task = targetTask,
            columns = uiState.columns.map { it.column },
            onMoveToColumn = { targetColumn ->
                viewModel.moveTaskToColumn(targetTask, targetColumn)
            },
            onDuplicate = { viewModel.duplicateTask(targetTask) },
            onDelete = { viewModel.deleteTask(targetTask.id) },
            onDismiss = { quickActionsTaskId = null },
        )
    }

    // Board Pulse Overview Bottom Sheet (Compact / Medium; Expanded uses the supporting pane).
    if (showBoardPulseSheet && uiState.pulseColumns.isNotEmpty() && !isExpandedBoard) {
        BoardPulseSheet(
            columns = uiState.pulseColumns,
            pulse = uiState.boardPulse,
                                onSelectTaskStage = { targetIndex, task ->
                        viewModel.focusTaskFromPulse(task.id)
                        coroutineScope.launch {
                            val boundedIndex = targetIndex.coerceIn(0, (uiState.columns.size - 1).coerceAtLeast(0))
                            if (isExpandedBoard) {
                                expandedRowState.animateScrollToItem(boundedIndex)
                            } else {
                                pagerState.animateScrollToPage(
                                    page = boundedIndex,
                                    animationSpec = defaultSpatialSpec,
                                )
                            }
                        }
                        showBoardPulseSheet = false
                    },
                    onDismiss = { showBoardPulseSheet = false },
        )
    }

    // Filter Tasks Bottom Sheet
    if (showFilterSheet) {
        FilterTasksSheet(
            selectedPriority = uiState.selectedPriority,
            selectedTag = uiState.selectedTag,
            selectedSchedule = uiState.scheduleFilter,
            sortOrder = uiState.sortOrder,
            allTags = uiState.allTags,
            hasActiveFilters = uiState.hasActiveFilters,
            onSelectPriority = viewModel::selectPriorityFilter,
            onSelectTag = viewModel::selectTagFilter,
            onSelectSchedule = viewModel::selectScheduleFilter,
            onSelectSortOrder = viewModel::selectSortOrder,
            onClearFilters = viewModel::clearFilters,
            onDismiss = { showFilterSheet = false },
        )
    }

    // Create / Edit Task Bottom Sheet (Compact / Medium; Expanded uses the inline detail pane).
    if (showEditorSheet && uiState.columns.isNotEmpty() && !isExpandedBoard) {
        val fallbackColId = editorInitialColumnId ?: uiState.columns.first().column.id
        val parentColumn = activeEditorTask?.let { t ->
            uiState.columns.firstOrNull { it.column.id == t.columnId }
        }
        val taskIndex = if (activeEditorTask != null && parentColumn != null) {
            parentColumn.tasks.indexOfFirst { it.id == activeEditorTask.id }
        } else {
            -1
        }

        TaskEditorSheet(
            existingTask = activeEditorTask,
            initialColumnId = fallbackColId,
            columns = uiState.columns.map { it.column },
            defaultPriority = uiState.defaultPriority,
            canMoveUp = taskIndex > 0,
            canMoveDown = parentColumn != null && taskIndex in 0 until parentColumn.tasks.lastIndex,
            onReorderInColumn = activeEditorTask?.let { t ->
                { moveUp -> viewModel.reorderTaskInColumn(t.id, moveUp) }
            },
            onDelete = activeEditorTask?.let { t ->
                { viewModel.deleteTask(t.id) }
            },
            onSave = { columnId, title, description, priority, dueDateLabel, tagsCsv, subtasksJson, effortPoints ->
                val existing = activeEditorTask
                if (existing == null) {
                    viewModel.createTask(
                        columnId = columnId,
                        title = title,
                        description = description,
                        priority = priority,
                        dueDateLabel = dueDateLabel,
                        tagsCsv = tagsCsv,
                        subtasksJson = subtasksJson,
                        effortPoints = effortPoints,
                    )
                } else {
                    viewModel.updateTask(
                        task = existing,
                        targetColumnId = columnId,
                        title = title,
                        description = description,
                        priority = priority,
                        dueDateLabel = dueDateLabel,
                        tagsCsv = tagsCsv,
                        subtasksJson = subtasksJson,
                        effortPoints = effortPoints,
                    )
                }
            },
            onDismiss = {
                showEditorSheet = false
                editorTaskId = null
            },
        )
    }
}

@Composable
private fun BoardHeader(
    uiState: KanbanUiState,
    onToggleSearch: () -> Unit,
) {
    val searchActive = uiState.isSearchActive

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(start = 20.dp, end = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Compact 42dp circular Search button inside a 48dp accessible tap target
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleSearch)
                    .testTag("toggle_search_button"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (searchActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (searchActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = TraylaneIcons.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // 2. Exact 48dp slot reserved for the single z-elevated MorphingWorkspaceHubButton
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun MorphingWorkspaceHubButton(
    isOpen: Boolean,
    activeFilterCount: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatialSpec = ExpressiveMotion.spatialDefault<Float>()
    val effectsSpec = ExpressiveMotion.effectsDefault<Float>()
    val effectsColorSpec = ExpressiveMotion.effectsDefault<androidx.compose.ui.graphics.Color>()
    val morphProgress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = spatialSpec,
        label = "workspace_hub_morph_progress",
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (isOpen) 90f else 0f,
        animationSpec = spatialSpec,
        label = "workspace_hub_icon_rotation",
    )
    val containerColor by animateColorAsState(
        targetValue = if (isOpen) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = effectsColorSpec,
        label = "workspace_hub_container_color",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isOpen) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = effectsColorSpec,
        label = "workspace_hub_content_color",
    )

    val morphPath = remember { Path() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle)
            .testTag("open_workspace_hub_button"),
    ) {
        Box(modifier = Modifier.size(44.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        MorphingCookieToSquircleShape.buildMorphPath(
                            path = morphPath,
                            size = size,
                            progress = morphProgress,
                            lobes = 12,
                            waveDepthFraction = 0.075f,
                            squircleExponent = 3.3,
                        )
                        drawPath(path = morphPath, color = containerColor)
                    },
            ) {
                AnimatedContent(
                    targetState = isOpen,
                    transitionSpec = {
                        (fadeIn(effectsSpec) + scaleIn(effectsSpec, initialScale = 0.72f))
                            .togetherWith(fadeOut(effectsSpec) + scaleOut(effectsSpec, targetScale = 0.72f))
                    },
                    label = "workspace_hub_icon_crossfade",
                ) { open ->
                    Icon(
                        imageVector = if (open) TraylaneIcons.RoundedClose else TraylaneIcons.GridView,
                        contentDescription = stringResource(
                            if (open) R.string.cd_close else R.string.cd_workspace_hub,
                        ),
                        tint = contentColor,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(iconRotation),
                    )
                }
            }

            if (!isOpen && activeFilterCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .testTag("workspace_hub_filter_dot"),
                )
            }
        }
    }
}

@Composable
private fun ActiveFiltersSummaryRow(
    selectedPriority: Priority?,
    selectedTag: String?,
    selectedSchedule: ScheduleFilter,
    sortOrder: TaskSortOrder,
    onClearPriority: () -> Unit,
    onClearTag: () -> Unit,
    onClearSchedule: () -> Unit,
    onClearSortOrder: () -> Unit,
    onClearAll: () -> Unit,
) {
    val activeCriteriaCount = (if (selectedPriority != null) 1 else 0) +
        (if (selectedTag != null) 1 else 0) +
        (if (selectedSchedule != ScheduleFilter.ALL) 1 else 0) +
        (if (sortOrder != TaskSortOrder.MANUAL) 1 else 0)

    LazyRow(
        contentPadding = PaddingValues(start = 16.dp, end = 36.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (selectedSchedule != ScheduleFilter.ALL) {
            item(key = "active_schedule") {
                DismissibleFilterPill(
                    label = stringResource(selectedSchedule.labelRes),
                    containerColor = if (selectedSchedule == ScheduleFilter.OVERDUE) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (selectedSchedule == ScheduleFilter.OVERDUE) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    onClick = onClearSchedule,
                    modifier = Modifier.testTag("active_schedule_chip"),
                )
            }
        }

        if (sortOrder != TaskSortOrder.MANUAL) {
            item(key = "active_sort_order") {
                DismissibleFilterPill(
                    label = stringResource(sortOrder.labelRes),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onClearSortOrder,
                    modifier = Modifier.testTag("active_sort_chip"),
                )
            }
        }

        if (selectedPriority != null) {
            item(key = "active_priority") {
                DismissibleFilterPill(
                    label = stringResource(selectedPriority.labelRes),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onClearPriority,
                    modifier = Modifier.testTag("active_priority_chip"),
                )
            }
        }

        if (selectedTag != null) {
            item(key = "active_tag") {
                DismissibleFilterPill(
                    label = "#$selectedTag",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onClearTag,
                    modifier = Modifier.testTag("active_tag_chip"),
                )
            }
        }

        if (activeCriteriaCount >= 2) {
            item(key = "clear_all_filters") {
                Surface(
                    onClick = onClearAll,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("clear_filters_chip"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_clear_filters),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DismissibleFilterPill(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
            Icon(
                imageVector = TraylaneIcons.Close,
                contentDescription = stringResource(R.string.action_clear_filters),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Material 3 Expressive stage selector: unselected stages sit in a connected tonal sequence, while
 * the active stage morphs into a prominent pill. Each stage is an explicit selectable with Role.Tab
 * so TalkBack announces which stage is currently shown.
 */
@Composable
private fun ExpressiveStageSelectorBar(
    columns: List<KanbanColumnWithTasks>,
    selectedIndex: Int,
    onSelectColumn: (Int) -> Unit,
) {
    val safeIndex = selectedIndex.coerceIn(0, (columns.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState()

    LaunchedEffect(safeIndex, columns.size) {
        if (columns.isNotEmpty()) {
            // Scroll to trailing spacer when the last tab is selected so "Done" keeps breathing room.
            val targetScrollIndex = if (safeIndex == columns.lastIndex) columns.size else safeIndex
            listState.animateScrollToItem(targetScrollIndex)
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(
            items = columns,
            key = { _, item -> item.column.id },
        ) { index, colWithTasks ->
            val selected = index == safeIndex
            val accent = columnAccentColor(colWithTasks.column)
            val (badgeBg, badgeFg) = columnBadgeColors(colWithTasks.column)
            val wipLimit = colWithTasks.column.wipLimit
            val totalCount = colWithTasks.totalTaskCount
            val totalPoints = colWithTasks.totalEffortPoints
            val isOverWip = wipLimit != null && totalCount > wipLimit

            val counterText = when {
                selected && wipLimit != null && totalPoints > 0 -> stringResource(
                    R.string.stage_summary_tasks_with_wip_and_points,
                    totalCount,
                    wipLimit,
                    totalPoints,
                )
                selected && wipLimit != null -> stringResource(
                    R.string.stage_summary_tasks_with_wip,
                    totalCount,
                    wipLimit,
                )
                selected && totalPoints > 0 -> pluralStringResource(
                    R.plurals.stage_task_count_with_points,
                    colWithTasks.tasks.size,
                    colWithTasks.tasks.size,
                    totalPoints,
                )
                selected -> pluralStringResource(
                    R.plurals.stage_task_count,
                    colWithTasks.tasks.size,
                    colWithTasks.tasks.size,
                )
                wipLimit != null -> stringResource(
                    R.string.columns_count_with_wip,
                    totalCount,
                    wipLimit,
                )
                else -> pluralStringResource(
                    R.plurals.stage_task_count,
                    totalCount,
                    totalCount,
                )
            }

            StageSelectorPill(
                title = colWithTasks.column.title,
                accent = accent,
                badgeBg = badgeBg,
                badgeFg = badgeFg,
                counterText = counterText,
                selected = selected,
                isOverWip = isOverWip,
                onClick = { onSelectColumn(index) },
                modifier = Modifier.testTag("column_tab_${colWithTasks.column.id}"),
            )
        }

        item(key = "stage_trailing_spacer") {
            Spacer(modifier = Modifier.width(16.dp))
        }
    }
}

/**
 * One stage pill. Uses explicit [Modifier.selectable] so the selection is exposed to accessibility
 * services as `Selected` with the Tab role instead of a bare click.
 */
@Composable
private fun StageSelectorPill(
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    badgeBg: androidx.compose.ui.graphics.Color,
    badgeFg: androidx.compose.ui.graphics.Color,
    counterText: String,
    selected: Boolean,
    isOverWip: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "stage_pill_scale",
    )
    // Read inside drawBehind so pill selection changes trigger a redraw, not a recomposition.
    val containerColorState = animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "stage_pill_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "stage_pill_fg",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 28.dp else 20.dp,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "stage_pill_radius",
    )
    val pillBg by animateColorAsState(
        targetValue = when {
            isOverWip -> MaterialTheme.colorScheme.errorContainer
            selected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
            else -> badgeBg
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "stage_pill_counter_bg",
    )
    val pillFg by animateColorAsState(
        targetValue = when {
            isOverWip -> MaterialTheme.colorScheme.onErrorContainer
            selected -> MaterialTheme.colorScheme.onPrimary
            else -> badgeFg
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "stage_pill_counter_fg",
    )

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Transparent,
        contentColor = contentColor,
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            // Clip first so the single capsule fill, the ripple and the content all share the
            // exact same rounded bounds (no un-clipped rectangle can bleed outside the capsule).
            .clip(RoundedCornerShape(cornerRadius))
            .drawBehind {
                drawRoundRect(
                    color = containerColorState.value,
                    cornerRadius = CornerRadius(cornerRadius.toPx()),
                )
            }
            .insetFocusRing(RoundedCornerShape(cornerRadius))
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.onPrimary else accent),
            )
            Text(
                text = title,
                style = if (selected) {
                    MaterialTheme.typography.titleSmallEmphasized
                } else {
                    MaterialTheme.typography.titleSmall
                },
                maxLines = 1,
                softWrap = false,
            )
            Surface(shape = CircleShape, color = pillBg, contentColor = pillFg) {
                Text(
                    text = counterText,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/**
 * Material 3 Expressive Split Button for creating tasks, built on the stock [SplitButtonLayout]:
 * the leading button creates a task in the active stage, the trailing button morphs a rotating
 * chevron and opens a stage-targeting dropdown for direct creation.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveNewTaskSplitButton(
    columns: List<KanbanColumnWithTasks>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCreateInActiveColumn: () -> Unit,
    onCreateInColumn: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "split_fab_chevron_rotation",
    )

    Box(modifier = modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = onCreateInActiveColumn,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .insetFocusRing(RoundedCornerShape(percent = 50))
                        .testTag("new_task_fab"),
                ) {
                    Icon(
                        imageVector = TraylaneIcons.Add,
                        contentDescription = stringResource(R.string.cd_add_task),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_new_task),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = expanded,
                    onCheckedChange = onExpandedChange,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .insetFocusRing(RoundedCornerShape(percent = 50))
                        .testTag("new_task_split_menu_button"),
                ) {
                    Icon(
                        imageVector = TraylaneIcons.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_quick_add_in_column),
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation),
                    )
                }
            },
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            columns.forEach { colWithTasks ->
                val accent = columnAccentColor(colWithTasks.column)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                R.string.quick_add_in_column_format,
                                colWithTasks.column.title,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = { onCreateInColumn(colWithTasks.column.id) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("split_add_column_${colWithTasks.column.id}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoardSearchBar(
    textFieldState: TextFieldState,
    searchBarState: SearchBarState,
    placeholder: String,
    matchCount: Int,
    onClear: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputField: @Composable () -> Unit = {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = { },
            modifier = Modifier.testTag("search_input"),
            placeholder = { Text(text = placeholder) },
            leadingIcon = {
                Icon(imageVector = TraylaneIcons.Search, contentDescription = null)
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        if (textFieldState.text.isNotEmpty()) onClear() else onClose()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("search_close_button"),
                ) {
                    Icon(
                        imageVector = TraylaneIcons.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                    )
                }
            },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
    }

    SearchBar(
        state = searchBarState,
        inputField = inputField,
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        colors = SearchBarDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )

    if (searchBarState.currentValue == SearchBarValue.Expanded) {
        ExpandedFullScreenSearchBar(
            state = searchBarState,
            inputField = inputField,
        ) {
            Text(
                text = pluralStringResource(
                    R.plurals.search_result_count,
                    matchCount,
                    matchCount,
                ),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

/** Width-class driven board layout mode: the single source of truth for adaptive behaviour. */
enum class BoardLayoutMode { COMPACT, MEDIUM, EXPANDED }

/**
 * Maps the material3-adaptive width size class onto Traylane's three board presentations.
 * Medium starts at 600dp and Expanded at 840dp (the currentWindowAdaptiveInfo breakpoints).
 */
fun boardLayoutModeFor(widthSizeClass: WindowSizeClass): BoardLayoutMode = when {
    widthSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) ->
        BoardLayoutMode.EXPANDED
    widthSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) ->
        BoardLayoutMode.MEDIUM
    else -> BoardLayoutMode.COMPACT
}

/** Lambdas hoisted once by the screen so columns and cards never receive fresh instances. */
@Immutable
private class BoardColumnActions(
    val onAddTaskInColumn: (Long) -> Unit,
    val onEditTask: (TaskEntity) -> Unit,
    val onLongPressTask: (TaskEntity) -> Unit,
    val onMoveTaskLeft: (TaskEntity) -> Unit,
    val onMoveTaskRight: (TaskEntity) -> Unit,
    val onClearFilters: () -> Unit,
    val onSweepCompleted: (Long) -> Unit,
)

@Composable
private fun BoardColumnEntry(
    index: Int,
    colWithTasks: KanbanColumnWithTasks,
    columns: List<KanbanColumnWithTasks>,
    boardState: KanbanUiState,
    showHeader: Boolean,
    actions: BoardColumnActions,
    modifier: Modifier = Modifier,
) {
    val nextCol = columns.getOrNull(index + 1)?.column
    KanbanColumnCard(
        columnWithTasks = colWithTasks,
        columnIndex = index,
        totalColumns = columns.size,
        nextColumnIsDone = index + 1 == columns.lastIndex,
        nextColumnAccentIndex = nextCol?.accentIndex,
        showHeader = showHeader,
        hasActiveFilters = boardState.hasActiveFilters,
        recentlyMovedTaskId = boardState.recentlyMovedTaskId,
        dueUrgencies = boardState.dueUrgencies,
        cardDensity = boardState.cardDensity,
        onAddTaskInColumn = { actions.onAddTaskInColumn(colWithTasks.column.id) },
        onEditTask = actions.onEditTask,
        onLongPressTask = actions.onLongPressTask,
        onMoveTaskLeft = actions.onMoveTaskLeft,
        onMoveTaskRight = actions.onMoveTaskRight,
        onClearFilters = actions.onClearFilters,
        onSweepCompleted = if (index == columns.lastIndex) {
            { actions.onSweepCompleted(colWithTasks.column.id) }
        } else {
            null
        },
        modifier = modifier,
    )
}

/** Expanded: multi-column LazyRow hosted by the adaptive list/detail scaffold's list pane. */
@Composable
private fun BoardColumnsRow(
    columns: List<KanbanColumnWithTasks>,
    boardState: KanbanUiState,
    rowState: LazyListState,
    actions: BoardColumnActions,
) {
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(
            items = columns,
            key = { _, item -> item.column.id },
            contentType = { _, _ -> "kanban_column" },
        ) { index, colWithTasks ->
            BoardColumnEntry(
                index = index,
                colWithTasks = colWithTasks,
                columns = columns,
                boardState = boardState,
                showHeader = true,
                actions = actions,
                modifier = Modifier
                    .width(336.dp)
                    .fillMaxHeight(),
            )
        }
    }
}

/** Medium: two stages side by side (no single-column pager) with the adapted stage selector. */
@Composable
private fun MediumBoardLayout(
    columns: List<KanbanColumnWithTasks>,
    boardState: KanbanUiState,
    selectedIndex: Int,
    onSelectColumn: (Int) -> Unit,
    actions: BoardColumnActions,
) {
    val startIndex = selectedIndex.coerceIn(0, columns.lastIndex.coerceAtLeast(0))
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(4.dp))
        ExpressiveStageSelectorBar(
            columns = columns,
            selectedIndex = startIndex,
            onSelectColumn = onSelectColumn,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
        ) {
            for (offset in 0..1) {
                val index = startIndex + offset
                val colWithTasks = columns.getOrNull(index)
                if (colWithTasks != null) {
                    BoardColumnEntry(
                        index = index,
                        colWithTasks = colWithTasks,
                        columns = columns,
                        boardState = boardState,
                        showHeader = true,
                        actions = actions,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
