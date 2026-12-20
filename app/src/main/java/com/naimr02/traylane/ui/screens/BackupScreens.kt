package com.naimr02.traylane.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.BackupParseError
import com.naimr02.traylane.data.BackupParseResult
import com.naimr02.traylane.data.BoardBackupPreview
import com.naimr02.traylane.ui.components.ExpressiveHoldConfirmDialog
import com.naimr02.traylane.ui.components.columnAccentColor
import com.naimr02.traylane.ui.components.columnBadgeColors
import com.naimr02.traylane.ui.components.columnBadgeColorsByIndex
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.naimr02.traylane.ui.theme.cloverBadgeShape
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExportBackupScreen(
    columnCount: Int,
    taskCount: Int,
    onExportToStream: suspend (OutputStream) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val backupErrorMessage = stringResource(R.string.backup_export_error)
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberTraylaneHaptics()
    var exportSuccess by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val defaultFileName = remember {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        "traylane-backup-$date.json"
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isExporting = true
            exportSuccess = false
            exportError = null
            try {
                val wrote = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        onExportToStream(stream)
                        stream.flush()
                        true
                    } ?: false
                }
                if (wrote) {
                    exportSuccess = true
                    haptics.performLightTap()
                } else {
                    exportError = backupErrorMessage
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                exportError = backupErrorMessage
            } finally {
                isExporting = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("export_backup_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Button(
                    onClick = { createDocumentLauncher.launch(defaultFileName) },
                    enabled = !isExporting,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("export_json_cta"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.backup_export_cta),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                // M3E wavy streaming progress while the JsonWriter backup runs.
                AnimatedVisibility(visible = isExporting) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("export_stream_progress"),
                    ) {
                        LinearWavyProgressIndicator(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ContainedLoadingIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                BackupShapeRibbonRow()

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = stringResource(R.string.backup_export_headline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.backup_export_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live summary pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("export_summary_pill"),
                ) {
                    Text(
                        text = stringResource(
                            R.string.backup_export_summary_pill,
                            pluralStringResource(R.plurals.stage_count, columnCount, columnCount),
                            pluralStringResource(R.plurals.stage_task_count, taskCount, taskCount),
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Friendly tonal explainer card
                BackupExplainerCard(
                    icon = Icons.Outlined.Lock,
                    title = stringResource(R.string.backup_export_explainer_title),
                    body = stringResource(R.string.backup_export_explainer_body),
                )

                // Confirmation banner immediately below the explainer card
                AnimatedVisibility(
                    visible = exportSuccess,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        ScallopedConfirmationBanner(
                            message = stringResource(R.string.backup_export_success),
                            modifier = Modifier.testTag("export_success_banner"),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = exportError != null,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    exportError?.let { msg ->
                        Box(modifier = Modifier.padding(top = 16.dp)) {
                            BackupErrorCard(
                                message = msg,
                                modifier = Modifier.testTag("export_error_card"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImportBackupScreen(
    currentColumnCount: Int,
    currentTaskCount: Int,
    onParseBackupStream: suspend (InputStream) -> BackupParseResult,
    onConfirmRestore: suspend (BoardBackupPreview) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val backupImportErrorMessage = stringResource(R.string.backup_import_error_read)
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberTraylaneHaptics()
    // The parsed preview is a rich domain object and stays in `remember`; only Bundle-safe flags
    // and ids are saved so a rotation keeps the confirmation flow intact without serialization risk.
    var preview by remember { mutableStateOf<BoardBackupPreview?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var restoreSuccess by rememberSaveable { mutableStateOf(false) }
    var showHoldConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isBusy = true
            restoreSuccess = false
            errorMessage = null
            preview = null
            selectedFileName = null
            try {
                val (fileName, parseResult) = withContext(Dispatchers.IO) {
                    val name = resolveDisplayName(context, uri)
                    val parsed = context.contentResolver.openInputStream(uri)?.use { stream ->
                        onParseBackupStream(stream)
                    }
                    name to parsed
                }
                if (parseResult == null) {
                    errorMessage = backupImportErrorMessage
                } else {
                    when (parseResult) {
                        is BackupParseResult.Success -> {
                            selectedFileName = fileName
                            preview = parseResult.preview
                            haptics.performLightTap()
                        }
                        is BackupParseResult.Error -> {
                            errorMessage = parseResult.error.toUserMessage(context)
                        }
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                errorMessage = backupImportErrorMessage
            } finally {
                isBusy = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("import_backup_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Button(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    enabled = !isBusy,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("import_json_cta"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (preview != null) R.string.backup_import_cta_another else R.string.backup_import_cta,
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                // M3E wavy streaming progress while the JsonReader restore parse runs.
                AnimatedVisibility(visible = isBusy) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("import_stream_progress"),
                    ) {
                        LinearWavyProgressIndicator(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ContainedLoadingIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                BackupShapeRibbonRow()

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = stringResource(R.string.backup_import_headline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.backup_import_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Friendly tonal explainer card
                BackupExplainerCard(
                    icon = Icons.Outlined.Shield,
                    title = stringResource(R.string.backup_import_explainer_title),
                    body = stringResource(R.string.backup_import_explainer_body),
                )

                // Confirmation banner immediately below the explainer card (consistent with Export screen)
                AnimatedVisibility(
                    visible = restoreSuccess,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        ScallopedConfirmationBanner(
                            message = stringResource(R.string.backup_import_success),
                            modifier = Modifier.testTag("import_success_banner"),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    errorMessage?.let { msg ->
                        Box(modifier = Modifier.padding(top = 16.dp)) {
                            BackupErrorCard(
                                message = msg,
                                modifier = Modifier.testTag("import_error_card"),
                            )
                        }
                    }
                }

                // Rich Backup File Preview Card before overwriting Room data
                AnimatedVisibility(
                    visible = preview != null,
                    enter = expandVertically(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                    exit = shrinkVertically(ExpressiveMotion.spatialFast()) + fadeOut(ExpressiveMotion.effectsDefault()),
                ) {
                    preview?.let { parsed ->
                        val subtasksCount = remember(parsed) {
                            parsed.tasks.sumOf { it.subtasks.size }
                        }
                        val taskCountByColumn = remember(parsed) {
                            parsed.tasks.groupingBy { it.columnId }.eachCount()
                        }
                        val formattedExportDate = remember(parsed.exportedAt) {
                            SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
                                .format(Date(parsed.exportedAt))
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                                .testTag("import_preview_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_import_preview_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Selected file name & export timestamp
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = selectedFileName ?: "traylane-backup.json",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.backup_import_exported_at_format, formattedExportDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 24.dp),
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Comprehensive summary counts: stages • tasks • subtasks
                                Text(
                                    text = stringResource(
                                        R.string.backup_import_preview_full_counts,
                                        pluralStringResource(R.plurals.stage_count, parsed.columns.size, parsed.columns.size),
                                        pluralStringResource(R.plurals.stage_task_count, parsed.tasks.size, parsed.tasks.size),
                                        pluralStringResource(R.plurals.subtask_count, subtasksCount, subtasksCount),
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Wrapped colored stage pills with per-stage task counts
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    parsed.columns.forEach { col ->
                                        val accent = columnAccentColor(col)
                                        val (bg, fg) = columnBadgeColors(col)
                                        val stageTaskCount = taskCountByColumn[col.id] ?: 0
                                        Surface(
                                            shape = CircleShape,
                                            color = bg,
                                            contentColor = fg,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(accent),
                                                )
                                                Text(
                                                    text = "${col.title} ($stageTaskCount)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Subtle warning callout comparing against the live board
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.backup_import_replace_warning,
                                                pluralStringResource(R.plurals.stage_count, currentColumnCount, currentColumnCount),
                                                pluralStringResource(R.plurals.stage_task_count, currentTaskCount, currentTaskCount),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                FilledTonalButton(
                                    onClick = { showHoldConfirmDialog = true },
                                    enabled = !isBusy,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("import_confirm_restore_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.backup_import_confirm_cta),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // M3 Expressive Press-and-Hold Confirmation Dialog with Wavy Circular Progress & Escalating Haptics
    val pendingPreview = preview
    if (showHoldConfirmDialog && pendingPreview != null) {
        ExpressiveHoldConfirmDialog(
            title = stringResource(R.string.backup_import_hold_dialog_title),
            body = stringResource(
                R.string.backup_import_hold_dialog_body,
                pluralStringResource(R.plurals.stage_count, currentColumnCount, currentColumnCount),
                pluralStringResource(R.plurals.stage_task_count, currentTaskCount, currentTaskCount),
            ),
            holdButtonLabel = stringResource(R.string.backup_import_hold_button),
            holdingButtonLabel = stringResource(R.string.backup_import_holding_button),
            buttonIcon = Icons.Outlined.Restore,
            onDismiss = { showHoldConfirmDialog = false },
            onConfirmed = {
                showHoldConfirmDialog = false
                coroutineScope.launch {
                    isBusy = true
                    try {
                        onConfirmRestore(pendingPreview)
                        preview = null
                        selectedFileName = null
                        restoreSuccess = true
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        errorMessage = backupImportErrorMessage
                    } finally {
                        isBusy = false
                    }
                }
            },
            dialogTestTag = "hold_to_restore_dialog",
            buttonTestTag = "hold_to_restore_button",
            cancelTestTag = "hold_to_restore_cancel",
        )
    }
}

internal fun BackupParseError.toUserMessage(context: Context): String = when (this) {
    BackupParseError.EmptyFile -> context.getString(R.string.backup_error_empty_file)
    BackupParseError.InvalidJson -> context.getString(R.string.backup_error_invalid_json)
    BackupParseError.NotTraylaneBackup -> context.getString(R.string.backup_error_not_traylane)
    is BackupParseError.UnsupportedSchemaVersion ->
        context.getString(R.string.backup_error_unsupported_version, schemaVersion)
    BackupParseError.MissingStages -> context.getString(R.string.backup_error_missing_stages)
    is BackupParseError.TooFewStages -> context.resources.getQuantityString(
        R.plurals.backup_error_too_few_stages,
        minimumStages,
        minimumStages,
    )
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        // Fallback below
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "traylane-backup.json"
}

@Composable
private fun BackupShapeRibbonRow(
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val items = listOf(
        Triple(0, doneCookieBadgeShape(), Icons.Outlined.ViewKanban),
        Triple(1, RoundedCornerShape(16.dp), Icons.Outlined.ViewColumn),
        Triple(2, cloverBadgeShape(), Icons.Outlined.Description),
        Triple(3, doneCookieBadgeShape(), Icons.Outlined.CheckCircle),
        Triple(5, RoundedCornerShape(16.dp), Icons.Outlined.Checklist),
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        items.forEach { (colorIndex, shape, icon) ->
            val (bg, fg) = columnBadgeColorsByIndex(colorIndex)
            Surface(
                shape = shape,
                color = bg,
                contentColor = fg,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupExplainerCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScallopedConfirmationBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val expressive = LocalExpressiveColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = expressive.doneContainer,
        contentColor = expressive.onDoneContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                shape = doneCookieBadgeShape(),
                color = expressive.doneAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = expressive.onDoneContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BackupErrorCard(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
