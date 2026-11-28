package com.naimr02.traylane.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.naimr02.traylane.R
import com.naimr02.traylane.data.BackupParseResult
import com.naimr02.traylane.data.BoardBackupPreview
import com.naimr02.traylane.data.CardDensity
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.QuickCaptureTargetStage
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.data.ThemePreferences
import com.naimr02.traylane.data.WorkspaceTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class DueUrgency {
    NONE,
    TODAY,
    OVERDUE,
}

enum class ScheduleFilter(@StringRes val labelRes: Int) {
    ALL(R.string.filter_schedule_all),
    OVERDUE(R.string.filter_schedule_overdue),
    TODAY(R.string.filter_schedule_today),
    UPCOMING(R.string.filter_schedule_upcoming),
}

enum class TaskSortOrder(@StringRes val labelRes: Int) {
    MANUAL(R.string.sort_order_manual),
    DUE_DATE_FIRST(R.string.sort_order_due_date),
}

@Immutable
data class DueUrgencyLookup(
    private val byTaskId: Map<Long, DueUrgency> = emptyMap(),
) {
    operator fun get(taskId: Long): DueUrgency = byTaskId[taskId] ?: DueUrgency.NONE
}

@Immutable
data class KanbanColumnWithTasks(
    val column: KanbanColumnEntity,
    val tasks: List<TaskEntity>,
    val totalTaskCount: Int,
    val totalEffortPoints: Int = tasks.sumOf { it.effortPoints ?: 0 },
)

@Immutable
data class UpNextSpotlight(
    val columnIndex: Int,
    val column: KanbanColumnEntity,
    val task: TaskEntity,
    val dueOffsetDays: Int?,
)

@Immutable
data class BoardPulseSnapshot(
    val totalTasks: Int = 0,
    val totalPoints: Int = 0,
    val activeCount: Int = 0,
    val activePoints: Int = 0,
    val doneCount: Int = 0,
    val donePoints: Int = 0,
    val overdueCount: Int = 0,
    val upNext: UpNextSpotlight? = null,
)

@Immutable
sealed interface HeroMoment {
    val nonce: Long

    @Immutable
    data class TaskCompleted(
        val taskId: Long,
        val taskTitle: String,
        val previousColumnId: Long,
        override val nonce: Long = System.currentTimeMillis(),
    ) : HeroMoment

    @Immutable
    data class TaskCreated(
        val taskTitle: String,
        override val nonce: Long = System.currentTimeMillis(),
    ) : HeroMoment
}

@Immutable
sealed interface UndoEvent {
    val nonce: Long

    @Immutable
    data class MovedToDone(
        val taskId: Long,
        val taskTitle: String,
        val destinationStageName: String,
        val previousColumnId: Long,
        val previousPosition: Int,
        override val nonce: Long = System.currentTimeMillis(),
    ) : UndoEvent

    @Immutable
    data class TaskDeleted(
        val task: TaskEntity,
        override val nonce: Long = System.currentTimeMillis(),
    ) : UndoEvent

    @Immutable
    data class TasksSwept(
        val columnId: Long,
        val tasks: List<TaskEntity>,
        val totalPoints: Int,
        override val nonce: Long = System.currentTimeMillis(),
    ) : UndoEvent
}

@Immutable
data class ArchivedTaskItem(
    val task: TaskEntity,
    val stageTitle: String?,
    val formattedDate: String,
    val usesCompletedDate: Boolean,
)

@Immutable
data class ArchiveUiState(
    val items: List<ArchivedTaskItem> = emptyList(),
    val totalArchivedCount: Int = 0,
    val searchQuery: String = "",
    val isLoaded: Boolean = false,
)

@Immutable
data class KanbanUiState(
    val columns: List<KanbanColumnWithTasks> = emptyList(),
    val pulseColumns: List<KanbanColumnWithTasks> = emptyList(),
    val boardPulse: BoardPulseSnapshot = BoardPulseSnapshot(),
    val dueUrgencies: DueUrgencyLookup = DueUrgencyLookup(),
    val totalTasks: Int = 0,
    val archivedCount: Int = 0,
    val allTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedPriority: Priority? = null,
    val selectedTag: String? = null,
    val scheduleFilter: ScheduleFilter = ScheduleFilter.ALL,
    val sortOrder: TaskSortOrder = TaskSortOrder.MANUAL,
    val isSearchActive: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val useDynamicColor: Boolean = false,
    val cardDensity: CardDensity = CardDensity.COZY,
    val hapticsEnabled: Boolean = true,
    val defaultPriority: Priority = Priority.MEDIUM,
    val defaultTargetStage: QuickCaptureTargetStage = QuickCaptureTargetStage.CURRENT_STAGE,
    val heroMoment: HeroMoment? = null,
    val undoEvent: UndoEvent? = null,
    val recentlyMovedTaskId: Long? = null,
    val isLoaded: Boolean = false,
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedPriority != null ||
            selectedTag != null ||
            scheduleFilter != ScheduleFilter.ALL ||
            sortOrder != TaskSortOrder.MANUAL
}

private data class FilterState(
    val searchQuery: String = "",
    val selectedPriority: Priority? = null,
    val selectedTag: String? = null,
    val scheduleFilter: ScheduleFilter = ScheduleFilter.ALL,
    val sortOrder: TaskSortOrder = TaskSortOrder.MANUAL,
    val isSearchActive: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val useDynamicColor: Boolean = false,
    val cardDensity: CardDensity = CardDensity.COZY,
    val hapticsEnabled: Boolean = true,
    val defaultPriority: Priority = Priority.MEDIUM,
    val defaultTargetStage: QuickCaptureTargetStage = QuickCaptureTargetStage.CURRENT_STAGE,
)

@Immutable
data class StartupState(
    val isResolved: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
)

class KanbanViewModel(
    private val repository: KanbanRepository,
    private val themePreferences: ThemePreferences,
) : ViewModel() {

    private val _startupState = MutableStateFlow(
        if (themePreferences.hasCompletedOnboarding()) {
            StartupState(isResolved = true, hasCompletedOnboarding = true)
        } else {
            StartupState(isResolved = false, hasCompletedOnboarding = false)
        },
    )
    val startupState: StateFlow<StartupState> = _startupState.asStateFlow()

    private val filterState = MutableStateFlow(
        FilterState(
            themeMode = themePreferences.getThemeMode(),
            useDynamicColor = themePreferences.isDynamicColorEnabled(),
            cardDensity = themePreferences.getCardDensity(),
            hapticsEnabled = themePreferences.isHapticsEnabled(),
            defaultPriority = themePreferences.getDefaultPriority(),
            defaultTargetStage = themePreferences.getDefaultTargetStage(),
        ),
    )
    private val heroMomentFlow = MutableStateFlow<HeroMoment?>(null)
    private val undoEventFlow = MutableStateFlow<UndoEvent?>(null)
    private val recentlyMovedTaskIdFlow = MutableStateFlow<Long?>(null)
    private val archiveSearchQueryFlow = MutableStateFlow("")

    private var heroDismissJob: Job? = null
    private var undoDismissJob: Job? = null
    private var highlightClearJob: Job? = null

    private val transientOverlaysFlow = combine(
        heroMomentFlow,
        undoEventFlow,
        recentlyMovedTaskIdFlow,
    ) { hero, undo, movedId -> Triple(hero, undo, movedId) }

    val uiState: StateFlow<KanbanUiState> = combine(
        repository.columns,
        repository.tasks,
        repository.archivedCount,
        filterState,
        transientOverlaysFlow,
    ) { columns, tasks, archivedCount, filters, overlays ->
        val (heroMoment, undoEvent, recentlyMovedId) = overlays
        val allTags = tasks
            .flatMap { it.tagList }
            .distinct()
            .sorted()

        val lastStageIndex = columns.lastIndex
        val doneColumnId = columns.lastOrNull()?.id
        val dateParser = DueDateOffsetParser()

        val offsetByTaskId = HashMap<Long, Int?>(tasks.size)
        val urgencyByTaskId = HashMap<Long, DueUrgency>(tasks.size)
        tasks.forEach { task ->
            val isDoneStageTask = doneColumnId != null && task.columnId == doneColumnId
            val offset = if (isDoneStageTask) {
                null
            } else {
                dateParser.parseOffsetFromToday(
                    rawLabel = task.dueDateLabel,
                    isCompleted = task.completedAt != null,
                )
            }
            offsetByTaskId[task.id] = offset
            urgencyByTaskId[task.id] = when {
                isDoneStageTask -> DueUrgency.NONE
                offset == 0 -> DueUrgency.TODAY
                offset != null && offset < 0 -> DueUrgency.OVERDUE
                else -> DueUrgency.NONE
            }
        }

        val query = filters.searchQuery.trim()
        val filteredTasks = tasks.filter { task ->
            val matchesPriority = filters.selectedPriority == null || task.priority == filters.selectedPriority
            val matchesTag = filters.selectedTag == null || task.tagList.any {
                it.equals(filters.selectedTag, ignoreCase = true)
            }
            val matchesSchedule = when (filters.scheduleFilter) {
                ScheduleFilter.ALL -> true
                ScheduleFilter.OVERDUE -> urgencyByTaskId[task.id] == DueUrgency.OVERDUE
                ScheduleFilter.TODAY -> urgencyByTaskId[task.id] == DueUrgency.TODAY
                ScheduleFilter.UPCOMING -> {
                    val isDoneStageTask = doneColumnId != null && task.columnId == doneColumnId
                    val offset = offsetByTaskId[task.id]
                    !isDoneStageTask && offset != null && offset > 0
                }
            }
            val matchesQuery = query.isEmpty() ||
                task.title.contains(query, ignoreCase = true) ||
                task.description.contains(query, ignoreCase = true) ||
                task.dueDateLabel.contains(query, ignoreCase = true) ||
                task.tagList.any { it.contains(query, ignoreCase = true) }
            matchesPriority && matchesTag && matchesSchedule && matchesQuery
        }

        val tasksByColumn = filteredTasks.groupBy { it.columnId }
        val totalByColumn = tasks.groupBy { it.columnId }

        val columnsWithTasks = columns.mapIndexed { index, column ->
            val isDoneStage = index == lastStageIndex
            val rawFiltered = tasksByColumn[column.id].orEmpty()
            val stageFilteredTasks = if (!isDoneStage && filters.sortOrder == TaskSortOrder.DUE_DATE_FIRST) {
                rawFiltered.sortedWith(
                    compareBy<TaskEntity>(
                        { offsetByTaskId[it.id] ?: Int.MAX_VALUE },
                        { it.position },
                    ),
                )
            } else {
                rawFiltered.sortedBy { it.position }
            }
            KanbanColumnWithTasks(
                column = column.copy(isDoneColumn = isDoneStage),
                tasks = stageFilteredTasks,
                totalTaskCount = totalByColumn[column.id]?.size ?: 0,
                totalEffortPoints = stageFilteredTasks.sumOf { it.effortPoints ?: 0 },
            )
        }
        val pulseColumnsWithTasks = columns.mapIndexed { index, column ->
            val allStageTasks = totalByColumn[column.id].orEmpty().sortedBy { it.position }
            KanbanColumnWithTasks(
                column = column.copy(isDoneColumn = index == lastStageIndex),
                tasks = allStageTasks,
                totalTaskCount = allStageTasks.size,
                totalEffortPoints = allStageTasks.sumOf { it.effortPoints ?: 0 },
            )
        }
        val boardPulse = computeBoardPulseSnapshot(pulseColumnsWithTasks, offsetByTaskId)

        KanbanUiState(
            columns = columnsWithTasks,
            pulseColumns = pulseColumnsWithTasks,
            boardPulse = boardPulse,
            dueUrgencies = DueUrgencyLookup(urgencyByTaskId),
            totalTasks = tasks.size,
            archivedCount = archivedCount,
            allTags = allTags,
            searchQuery = filters.searchQuery,
            selectedPriority = filters.selectedPriority,
            selectedTag = filters.selectedTag,
            scheduleFilter = filters.scheduleFilter,
            sortOrder = filters.sortOrder,
            isSearchActive = filters.isSearchActive,
            themeMode = filters.themeMode,
            useDynamicColor = filters.useDynamicColor,
            cardDensity = filters.cardDensity,
            hapticsEnabled = filters.hapticsEnabled,
            defaultPriority = filters.defaultPriority,
            defaultTargetStage = filters.defaultTargetStage,
            heroMoment = heroMoment,
            undoEvent = undoEvent,
            recentlyMovedTaskId = recentlyMovedId,
            isLoaded = columns.isNotEmpty(),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KanbanUiState(
            themeMode = themePreferences.getThemeMode(),
            useDynamicColor = themePreferences.isDynamicColorEnabled(),
            cardDensity = themePreferences.getCardDensity(),
            hapticsEnabled = themePreferences.isHapticsEnabled(),
            defaultPriority = themePreferences.getDefaultPriority(),
            defaultTargetStage = themePreferences.getDefaultTargetStage(),
        ),
    )

    val archiveUiState: StateFlow<ArchiveUiState> = combine(
        repository.columns,
        repository.archivedTasks,
        archiveSearchQueryFlow,
    ) { columns, archivedTasks, rawQuery ->
        val query = rawQuery.trim()
        val stageTitleById = columns.associate { it.id to it.title }
        val dateFormatter = SimpleDateFormat("MMM d", Locale.getDefault())
        val matching = if (query.isEmpty()) {
            archivedTasks
        } else {
            val tagNeedle = query.removePrefix("#").trim()
            archivedTasks.filter { task ->
                task.title.contains(query, ignoreCase = true) ||
                    task.description.contains(query, ignoreCase = true) ||
                    (tagNeedle.isNotEmpty() && task.tagList.any { it.contains(tagNeedle, ignoreCase = true) })
            }
        }
        val items = matching.map { task ->
            val timestamp = task.archivedAt ?: task.completedAt ?: task.createdAt
            ArchivedTaskItem(
                task = task,
                stageTitle = stageTitleById[task.columnId],
                formattedDate = dateFormatter.format(Date(timestamp)),
                usesCompletedDate = task.archivedAt == null && task.completedAt != null,
            )
        }
        ArchiveUiState(
            items = items,
            totalArchivedCount = archivedTasks.size,
            searchQuery = rawQuery,
            isLoaded = true,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ArchiveUiState(),
        )

    init {
        if (!_startupState.value.hasCompletedOnboarding) {
            viewModelScope.launch {
                val hasColumns = withContext(Dispatchers.IO) {
                    repository.hasExistingColumns()
                }
                if (hasColumns) {
                    themePreferences.setHasCompletedOnboarding(true)
                    _startupState.value = StartupState(isResolved = true, hasCompletedOnboarding = true)
                } else {
                    _startupState.value = StartupState(isResolved = true, hasCompletedOnboarding = false)
                }
            }
        }
    }

    fun toggleSearch() {
        val current = filterState.value
        filterState.value = if (current.isSearchActive) {
            current.copy(isSearchActive = false, searchQuery = "")
        } else {
            current.copy(isSearchActive = true)
        }
    }

    fun closeSearch() {
        filterState.value = filterState.value.copy(isSearchActive = false, searchQuery = "")
    }

    fun updateSearchQuery(query: String) {
        filterState.value = filterState.value.copy(searchQuery = query)
    }

    fun selectPriorityFilter(priority: Priority?) {
        val next = if (filterState.value.selectedPriority == priority) null else priority
        filterState.value = filterState.value.copy(selectedPriority = next)
    }

    fun selectTagFilter(tag: String?) {
        val next = if (filterState.value.selectedTag == tag) null else tag
        filterState.value = filterState.value.copy(selectedTag = next)
    }

    fun selectScheduleFilter(filter: ScheduleFilter) {
        val next = if (filterState.value.scheduleFilter == filter && filter != ScheduleFilter.ALL) {
            ScheduleFilter.ALL
        } else {
            filter
        }
        filterState.value = filterState.value.copy(scheduleFilter = next)
    }

    fun selectSortOrder(order: TaskSortOrder) {
        filterState.value = filterState.value.copy(sortOrder = order)
    }

    fun clearFilters() {
        filterState.value = filterState.value.copy(
            searchQuery = "",
            selectedPriority = null,
            selectedTag = null,
            scheduleFilter = ScheduleFilter.ALL,
            sortOrder = TaskSortOrder.MANUAL,
        )
    }

    fun focusTaskFromPulse(taskId: Long) {
        clearFilters()
        highlightTask(taskId)
    }

    fun setThemeMode(mode: ThemeMode) {
        themePreferences.setThemeMode(mode)
        filterState.value = filterState.value.copy(themeMode = mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        themePreferences.setDynamicColorEnabled(enabled)
        filterState.value = filterState.value.copy(useDynamicColor = enabled)
    }

    fun setCardDensity(density: CardDensity) {
        themePreferences.setCardDensity(density)
        filterState.value = filterState.value.copy(cardDensity = density)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        themePreferences.setHapticsEnabled(enabled)
        filterState.value = filterState.value.copy(hapticsEnabled = enabled)
    }

    fun setDefaultPriority(priority: Priority) {
        themePreferences.setDefaultPriority(priority)
        filterState.value = filterState.value.copy(defaultPriority = priority)
    }

    fun setDefaultTargetStage(targetStage: QuickCaptureTargetStage) {
        themePreferences.setDefaultTargetStage(targetStage)
        filterState.value = filterState.value.copy(defaultTargetStage = targetStage)
    }

    suspend fun exportBackupToStream(outputStream: OutputStream) =
        repository.exportBoardToStream(outputStream)

    suspend fun parseBackupFromStream(inputStream: InputStream): BackupParseResult =
        repository.parseBackupFromStream(inputStream)

    suspend fun buildBackupJson(): String = repository.exportBoardJson()

    suspend fun restoreBackup(preview: BoardBackupPreview) {
        dismissHeroMoment()
        dismissUndoEvent()
        clearFilters()
        archiveSearchQueryFlow.value = ""
        repository.restoreBoardFromPreview(preview)
    }

    suspend fun completeOnboardingWithTemplate(template: WorkspaceTemplate) {
        withContext(Dispatchers.IO) {
            repository.seedWorkspaceTemplate(template)
        }
        withTimeoutOrNull(1_000L) {
            uiState.first { it.columns.isNotEmpty() }
        }
        themePreferences.setHasCompletedOnboarding(true)
        _startupState.value = StartupState(isResolved = true, hasCompletedOnboarding = true)
    }

    suspend fun completeOnboardingWithBackup(preview: BoardBackupPreview) {
        restoreBackup(preview)
        withTimeoutOrNull(1_000L) {
            uiState.first { it.columns.isNotEmpty() }
        }
        themePreferences.setHasCompletedOnboarding(true)
        _startupState.value = StartupState(isResolved = true, hasCompletedOnboarding = true)
    }

    fun createTask(
        columnId: Long,
        title: String,
        description: String,
        priority: Priority,
        dueDateLabel: String,
        tagsCsv: String,
        subtasksJson: String = "[]",
        effortPoints: Int? = null,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val finalStageId = uiState.value.columns.lastOrNull()?.column?.id
            val isDone = finalStageId != null && columnId == finalStageId
            val newId = repository.createTask(
                columnId = columnId,
                title = title,
                description = description,
                priority = priority,
                dueDateLabel = dueDateLabel,
                tagsCsv = tagsCsv,
                subtasksJson = subtasksJson,
                effortPoints = effortPoints,
                isDoneColumn = isDone,
            )
            highlightTask(newId)
            triggerHeroMoment(HeroMoment.TaskCreated(taskTitle = title.trim()))
        }
    }

    fun updateTask(
        task: TaskEntity,
        targetColumnId: Long,
        title: String,
        description: String,
        priority: Priority,
        dueDateLabel: String,
        tagsCsv: String,
        subtasksJson: String,
        effortPoints: Int? = null,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val finalStage = uiState.value.columns.lastOrNull()?.column
            val targetIsDone = finalStage != null && targetColumnId == finalStage.id
            val wasInDone = finalStage != null && task.columnId == finalStage.id

            repository.updateTask(
                task = task,
                targetColumnId = targetColumnId,
                title = title,
                description = description,
                priority = priority,
                dueDateLabel = dueDateLabel,
                tagsCsv = tagsCsv,
                subtasksJson = subtasksJson,
                effortPoints = effortPoints,
                targetIsDoneColumn = targetIsDone,
            )
            highlightTask(task.id)

            if (targetIsDone && !wasInDone) {
                triggerUndoEvent(
                    UndoEvent.MovedToDone(
                        taskId = task.id,
                        taskTitle = title.trim(),
                        destinationStageName = finalStage.title,
                        previousColumnId = task.columnId,
                        previousPosition = task.position,
                    ),
                )
            }
        }
    }

    fun moveTaskAdjacent(task: TaskEntity, moveRight: Boolean) {
        val cols = uiState.value.columns.map { it.column }
        val currentIndex = cols.indexOfFirst { it.id == task.columnId }
        if (currentIndex == -1) return
        val targetIndex = if (moveRight) currentIndex + 1 else currentIndex - 1
        if (targetIndex !in cols.indices) return

        val targetColumn = cols[targetIndex]
        moveTaskToColumn(task, targetColumn)
    }

    fun moveTaskToColumn(task: TaskEntity, targetColumn: KanbanColumnEntity) {
        if (task.columnId == targetColumn.id) return
        val previousColumnId = task.columnId
        val previousPosition = task.position
        val finalStage = uiState.value.columns.lastOrNull()?.column
        val targetIsDone = finalStage != null && targetColumn.id == finalStage.id
        val wasInDone = finalStage != null && previousColumnId == finalStage.id

        viewModelScope.launch {
            val moved = repository.moveTaskToColumn(
                taskId = task.id,
                targetColumnId = targetColumn.id,
                targetIsDoneColumn = targetIsDone,
            )
            if (moved) {
                highlightTask(task.id)
                if (targetIsDone && !wasInDone) {
                    triggerUndoEvent(
                        UndoEvent.MovedToDone(
                            taskId = task.id,
                            taskTitle = task.title,
                            destinationStageName = targetColumn.title,
                            previousColumnId = previousColumnId,
                            previousPosition = previousPosition,
                        ),
                    )
                }
            }
        }
    }

    fun duplicateTask(task: TaskEntity) {
        viewModelScope.launch {
            val newId = repository.duplicateTask(task)
            highlightTask(newId)
        }
    }

    fun undoTaskCompleted(event: HeroMoment.TaskCompleted) {
        dismissHeroMoment()
        viewModelScope.launch {
            val cols = uiState.value.columns
            val previousCol = cols
                .firstOrNull { it.column.id == event.previousColumnId }
                ?.column ?: return@launch
            val isFinalStage = cols.lastOrNull()?.column?.id == previousCol.id
            repository.moveTaskToColumn(
                taskId = event.taskId,
                targetColumnId = previousCol.id,
                targetIsDoneColumn = isFinalStage,
            )
            highlightTask(event.taskId)
        }
    }

    fun undoEvent(event: UndoEvent) {
        dismissUndoEvent()
        viewModelScope.launch {
            when (event) {
                is UndoEvent.MovedToDone -> {
                    val cols = uiState.value.columns
                    val previousCol = cols
                        .firstOrNull { it.column.id == event.previousColumnId }
                        ?.column ?: return@launch
                    val isFinalStage = cols.lastOrNull()?.column?.id == previousCol.id
                    repository.moveTaskToColumnAtPosition(
                        taskId = event.taskId,
                        targetColumnId = previousCol.id,
                        targetPosition = event.previousPosition,
                        targetIsDoneColumn = isFinalStage,
                    )
                    highlightTask(event.taskId)
                }
                is UndoEvent.TaskDeleted -> {
                    val targetColumnExists = uiState.value.columns.any { it.column.id == event.task.columnId }
                    val fallbackColumnId = uiState.value.columns.firstOrNull()?.column?.id ?: return@launch
                    val restoredTask = if (targetColumnExists) event.task else event.task.copy(columnId = fallbackColumnId)
                    val restoredId = repository.restoreDeletedTask(restoredTask)
                    highlightTask(restoredId)
                }
                is UndoEvent.TasksSwept -> {
                    val targetColumnExists = uiState.value.columns.any { it.column.id == event.columnId }
                    val targetColumnId = if (targetColumnExists) {
                        event.columnId
                    } else {
                        uiState.value.columns.lastOrNull()?.column?.id ?: return@launch
                    }
                    repository.restoreSweptTasks(targetColumnId, event.tasks)
                }
            }
        }
    }

    fun dismissUndoEvent() {
        undoDismissJob?.cancel()
        undoEventFlow.value = null
    }

    fun reorderTaskInColumn(taskId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.reorderTaskInColumn(taskId, moveUp)
            highlightTask(taskId)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteTask(taskId)
            if (deleted != null) {
                triggerUndoEvent(UndoEvent.TaskDeleted(task = deleted))
            }
        }
    }

    fun sweepCompletedStage(columnId: Long) {
        val finalStageId = uiState.value.columns.lastOrNull()?.column?.id ?: return
        if (columnId != finalStageId) return
        viewModelScope.launch {
            val swept = repository.sweepColumnTasks(columnId)
            if (swept.isNotEmpty()) {
                triggerUndoEvent(
                    UndoEvent.TasksSwept(
                        columnId = columnId,
                        tasks = swept,
                        totalPoints = swept.sumOf { it.effortPoints ?: 0 },
                    ),
                )
            }
        }
    }

    fun updateArchiveSearchQuery(query: String) {
        archiveSearchQueryFlow.value = query
    }

    fun clearArchiveSearch() {
        archiveSearchQueryFlow.value = ""
    }

    fun restoreArchivedTask(task: TaskEntity, onRestored: (String) -> Unit = {}) {
        viewModelScope.launch {
            val destinationTitle = repository.restoreArchivedTask(task)
            if (destinationTitle != null) {
                highlightTask(task.id)
                onRestored(destinationTitle)
            }
        }
    }

    fun deleteArchivedTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteArchivedTask(taskId)
        }
    }

    fun emptyArchive() {
        viewModelScope.launch {
            repository.emptyArchive()
            archiveSearchQueryFlow.value = ""
        }
    }

    fun addColumn(title: String, accentIndex: Int? = null) {
        if (title.isBlank() || uiState.value.columns.size >= MAX_KANBAN_STAGES) return
        viewModelScope.launch {
            repository.addColumn(title, accentIndex)
        }
    }

    fun updateColumn(
        column: KanbanColumnEntity,
        newTitle: String,
        accentIndex: Int,
        wipLimit: Int? = column.wipLimit,
    ) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateColumn(column, newTitle, accentIndex, wipLimit)
        }
    }

    fun reorderColumn(columnId: Long, moveLeft: Boolean) {
        viewModelScope.launch {
            repository.reorderColumn(columnId, moveLeft)
        }
    }

    fun reorderColumns(orderedColumnIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderColumns(orderedColumnIds)
        }
    }

    fun deleteColumn(column: KanbanColumnEntity) {
        if (uiState.value.columns.size <= MIN_KANBAN_STAGES) return
        viewModelScope.launch {
            repository.deleteColumn(column)
        }
    }

    fun dismissHeroMoment() {
        heroDismissJob?.cancel()
        heroMomentFlow.value = null
    }

    private fun triggerHeroMoment(moment: HeroMoment) {
        heroDismissJob?.cancel()
        heroMomentFlow.value = moment
        heroDismissJob = viewModelScope.launch {
            delay(2_800L)
            heroMomentFlow.value = null
        }
    }

    private fun triggerUndoEvent(event: UndoEvent) {
        undoDismissJob?.cancel()
        undoEventFlow.value = event
        undoDismissJob = viewModelScope.launch {
            delay(4_200L)
            undoEventFlow.value = null
        }
    }

    private fun highlightTask(taskId: Long) {
        highlightClearJob?.cancel()
        recentlyMovedTaskIdFlow.value = taskId
        highlightClearJob = viewModelScope.launch {
            delay(1_100L)
            recentlyMovedTaskIdFlow.value = null
        }
    }

    companion object {
        const val MIN_KANBAN_STAGES = com.naimr02.traylane.data.MIN_KANBAN_STAGES
        const val MAX_KANBAN_STAGES = com.naimr02.traylane.data.MAX_KANBAN_STAGES

        fun provideFactory(
            repository: KanbanRepository,
            themePreferences: ThemePreferences,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return KanbanViewModel(repository, themePreferences) as T
                }
            }
    }
}

private fun computeBoardPulseSnapshot(
    columns: List<KanbanColumnWithTasks>,
    offsetByTaskId: Map<Long, Int?>,
): BoardPulseSnapshot {
    if (columns.isEmpty()) return BoardPulseSnapshot()

    val activeStages = if (columns.size > 1) columns.dropLast(1) else emptyList()
    val doneStage = columns.lastOrNull()

    var activeCount = 0
    var activePoints = 0
    var overdueCount = 0
    val spotlightCandidates = ArrayList<UpNextSpotlight>()

    activeStages.forEachIndexed { colIndex, stage ->
        activeCount += stage.tasks.size
        activePoints += stage.totalEffortPoints
        stage.tasks.forEach { task ->
            val offset = offsetByTaskId[task.id]
            if (offset != null && offset < 0) {
                overdueCount++
            }
            spotlightCandidates += UpNextSpotlight(
                columnIndex = colIndex,
                column = stage.column,
                task = task,
                dueOffsetDays = offset,
            )
        }
    }

    val doneCount = doneStage?.tasks?.size ?: 0
    val donePoints = doneStage?.totalEffortPoints ?: 0

    val upNext = spotlightCandidates.minWithOrNull(
        compareBy<UpNextSpotlight>(
            { it.dueOffsetDays ?: Int.MAX_VALUE },
            { it.task.priority.ordinal },
            { it.task.position },
            { it.task.createdAt },
        ),
    )

    return BoardPulseSnapshot(
        totalTasks = activeCount + doneCount,
        totalPoints = activePoints + donePoints,
        activeCount = activeCount,
        activePoints = activePoints,
        doneCount = doneCount,
        donePoints = donePoints,
        overdueCount = overdueCount,
        upNext = upNext,
    )
}

private class DueDateOffsetParser {
    private val todayNoon = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private val yearFormatters: List<SimpleDateFormat>
    private val monthDayFormatters: List<SimpleDateFormat>

    init {
        val locales = listOf(Locale.getDefault(), Locale.US).distinct()
        yearFormatters = listOf("MMM d, yyyy", "yyyy-MM-dd").flatMap { pattern ->
            locales.map { locale ->
                SimpleDateFormat(pattern, locale).apply { isLenient = false }
            }
        }
        monthDayFormatters = listOf("MMM d", "MMMM d").flatMap { pattern ->
            locales.map { locale ->
                SimpleDateFormat(pattern, locale).apply { isLenient = false }
            }
        }
    }

    fun parseOffsetFromToday(rawLabel: String, isCompleted: Boolean = false): Int? {
        val trimmed = rawLabel.trim()
        if (trimmed.isEmpty() || isCompleted) {
            return null
        }
        if (trimmed.equals("Today", ignoreCase = true)) {
            return 0
        }
        if (trimmed.equals("Tomorrow", ignoreCase = true)) {
            return 1
        }

        for (formatter in yearFormatters) {
            val parsed = runCatching { formatter.parse(trimmed) }.getOrNull()
            if (parsed != null) {
                val targetNoon = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return TimeUnit.MILLISECONDS.toDays(targetNoon.timeInMillis - todayNoon.timeInMillis).toInt()
            }
        }

        val currentYear = todayNoon.get(Calendar.YEAR)
        for (formatter in monthDayFormatters) {
            val parsed = runCatching { formatter.parse(trimmed) }.getOrNull()
            if (parsed != null) {
                val targetNoon = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.YEAR, currentYear)
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                var diffDays = TimeUnit.MILLISECONDS.toDays(targetNoon.timeInMillis - todayNoon.timeInMillis).toInt()
                if (diffDays > 180) {
                    targetNoon.add(Calendar.YEAR, -1)
                    diffDays = TimeUnit.MILLISECONDS.toDays(targetNoon.timeInMillis - todayNoon.timeInMillis).toInt()
                } else if (diffDays < -180) {
                    targetNoon.add(Calendar.YEAR, 1)
                    diffDays = TimeUnit.MILLISECONDS.toDays(targetNoon.timeInMillis - todayNoon.timeInMillis).toInt()
                }
                return diffDays
            }
        }
        return null
    }
}
