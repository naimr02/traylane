package com.naimr02.traylane.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.ArchiveUiState
import com.naimr02.traylane.ui.ArchivedTaskItem
import com.naimr02.traylane.ui.components.ExpressiveHoldConfirmDialog
import com.naimr02.traylane.ui.components.ExpressiveTextField
import com.naimr02.traylane.ui.components.PriorityBadge
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalIsDarkTheme
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import kotlinx.coroutines.delay
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.rememberSearchBarState
import com.naimr02.traylane.ui.components.ExpressiveToast
import com.naimr02.traylane.ui.components.ExpressiveToastHost
import com.naimr02.traylane.ui.components.ExpressiveToastKind

@Composable
fun ArchiveScreen(
    uiState: ArchiveUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onRestoreTask: (TaskEntity, (String) -> Unit) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onEmptyArchive: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val restoredSnackbarTemplate = stringResource(R.string.archive_restored_snackbar)
    val shapes = LocalKanbanShapes.current
    val haptics = rememberTraylaneHaptics()
    var showEmptyConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var restoredBannerMessage by rememberSaveable { mutableStateOf<String?>(null) }

    // The search text is owned by the field (TextFieldState); the ViewModel query is mirrored in both
    // directions so a filter re-emission can never rebuild the buffer while the user is typing.
    val searchState = rememberTextFieldState(initialText = uiState.searchQuery)
    LaunchedEffect(searchState) {
        var lastPushed = searchState.text.toString()
        snapshotFlow { searchState.text.toString() }.collect { current ->
            if (current != lastPushed) {
                lastPushed = current
                onSearchQueryChange(current)
            }
        }
    }
    LaunchedEffect(uiState.searchQuery) {
        if (searchState.text.toString() != uiState.searchQuery) {
            searchState.setTextAndPlaceCursorAtEnd(uiState.searchQuery)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.archive_title),
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (uiState.totalArchivedCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("archive_count_pill"),
                                ) {
                                    Text(
                                        text = uiState.totalArchivedCount.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("archive_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back),
                            )
                        }
                    },
                    actions = {
                        if (uiState.totalArchivedCount > 0) {
                            TextButton(
                                onClick = {
                                    haptics.performLightTap()
                                    showEmptyConfirmDialog = true
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .padding(end = 6.dp)
                                    .testTag("empty_archive_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.archive_action_empty),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            },
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize(),
                ) {
                    ArchiveSearchBar(
                        textFieldState = searchState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )

                    if (uiState.items.isEmpty()) {
                        val hasQuery = uiState.searchQuery.isNotBlank()
                        ArchiveEmptyState(
                            hasSearchQuery = hasQuery,
                            onClearSearch = onClearSearch,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp, vertical = 32.dp),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = uiState.items,
                                key = { it.task.id },
                                contentType = { "archived_task" },
                            ) { item ->
                                ArchivedTaskCard(
                                    item = item,
                                    onRestore = {
                                        haptics.performLightTap()
                                        onRestoreTask(item.task) { stageTitle ->
                                            restoredBannerMessage = String.format(
                                                restoredSnackbarTemplate,
                                                item.task.title,
                                                stageTitle,
                                            )
                                        }
                                    },
                                    onDeletePermanently = {
                                        haptics.performLightTap()
                                        onDeleteTask(item.task.id)
                                    },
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

        // Single bottom-anchored M3E tonal toast for archive restores.
        ExpressiveToastHost(
            toast = restoredBannerMessage?.let { message ->
                ExpressiveToast(
                    message = message,
                    kind = ExpressiveToastKind.Positive,
                    nonce = message.hashCode().toLong(),
                )
            },
            onDismiss = { restoredBannerMessage = null },
            autoDismissMillis = 2_800L,
            bottomClearance = 20.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        )
    }

    if (showEmptyConfirmDialog) {
        ExpressiveHoldConfirmDialog(
            title = stringResource(R.string.archive_hold_empty_title),
            body = pluralStringResource(R.plurals.archive_hold_empty_body, uiState.totalArchivedCount, uiState.totalArchivedCount),
            holdButtonLabel = stringResource(R.string.archive_hold_empty_button),
            holdingButtonLabel = stringResource(R.string.archive_holding_empty_button),
            buttonIcon = Icons.Outlined.DeleteSweep,
            onDismiss = { showEmptyConfirmDialog = false },
            onConfirmed = {
                showEmptyConfirmDialog = false
                onEmptyArchive()
            },
            dialogTestTag = "hold_to_empty_archive_dialog",
            buttonTestTag = "hold_to_empty_archive_button",
            cancelTestTag = "hold_to_empty_archive_cancel",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchivedTaskCard(
    item: ArchivedTaskItem,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val task = item.task
    val shapes = LocalKanbanShapes.current
    val isDark = LocalIsDarkTheme.current
    // Same light/dark card contrast rule as the board's TaskCard: a single opaque fill that is one
    // tonal step lighter than its surrounding surface, plus a subtle hairline.
    val cardBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg.copy(alpha = 1f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (isDark) 0.35f else 0.45f,
            ),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("archived_task_card_${task.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PriorityBadge(priority = task.priority)

                task.effortPoints?.let { points ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.effort_points_format, points),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                item.stageTitle?.let { stageName ->
                    Surface(
                        shape = shapes.tagPill,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = stageName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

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

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        if (item.usesCompletedDate) {
                            R.string.archive_date_completed_format
                        } else {
                            R.string.archive_date_archived_format
                        },
                        item.formattedDate,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                IconButton(
                    onClick = onDeletePermanently,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("archive_delete_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_archived_task),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }

                FilledTonalButton(
                    onClick = onRestore,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("archive_restore_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Unarchive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.archive_action_restore),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveEmptyState(
    hasSearchQuery: Boolean,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        Surface(
            shape = doneCookieBadgeShape(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (hasSearchQuery) Icons.Outlined.SearchOff else Icons.Outlined.Inventory2,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(
                if (hasSearchQuery) R.string.archive_empty_search_title else R.string.archive_empty_title,
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(
                if (hasSearchQuery) R.string.archive_empty_search_subtitle else R.string.archive_empty_subtitle,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (hasSearchQuery) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onClearSearch,
                modifier = Modifier.testTag("archive_empty_clear_search"),
            ) {
                Text(text = stringResource(R.string.action_clear))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArchiveSearchBar(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier,
) {
    val searchBarState = rememberSearchBarState()
    val inputField: @Composable () -> Unit = {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = { },
            modifier = Modifier.testTag("archive_search_input"),
            placeholder = { Text(text = stringResource(R.string.archive_search_placeholder)) },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
            },
            trailingIcon = if (textFieldState.text.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { textFieldState.setTextAndPlaceCursorAtEnd("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("archive_search_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                        )
                    }
                }
            } else {
                null
            },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
    }

    SearchBar(
        state = searchBarState,
        inputField = inputField,
        modifier = modifier,
        shape = CircleShape,
        colors = SearchBarDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )

    if (searchBarState.currentValue == SearchBarValue.Expanded) {
        ExpandedFullScreenSearchBar(state = searchBarState, inputField = inputField) { }
    }
}
