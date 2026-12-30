package com.naimr02.traylane.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.theme.LocalIsDarkTheme
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.web.QR_SIZE
import com.naimr02.traylane.web.qrModules
import kotlin.math.floor

// Scanners expect four empty modules on every side.
private const val QUIET_MODULES = 4

/** Shows [url] as a QR code. Pass the plain address only, since anyone nearby can scan it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressQrSheet(url: String, onDismiss: () -> Unit) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = LocalKanbanShapes.current.modalSheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = Modifier.testTag("web_server_qr_sheet"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.web_server_qr_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            QrCode(url)
            Text(
                text = url,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.web_server_qr_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun QrCode(url: String) {
    val modules = remember(url) { qrModules(url) }
    val description = stringResource(R.string.web_server_cd_qr, url)
    val colors = MaterialTheme.colorScheme
    // Many scanners need dark on light, so the dark theme swaps to its inverse pair.
    val dark = LocalIsDarkTheme.current
    val paper = if (dark) colors.inverseSurface else colors.surfaceContainerLowest
    val ink = if (dark) colors.inverseOnSurface else colors.onSurface
    Surface(shape = LocalKanbanShapes.current.sectionCard, color = paper) {
        Canvas(
            modifier = Modifier
                .size(264.dp)
                .semantics { contentDescription = description }
                .testTag("web_server_qr_code"),
        ) {
            // Whole pixels keep hairline gaps out of the pattern.
            val module = floor(size.minDimension / (QR_SIZE + 2 * QUIET_MODULES))
            val origin = floor((size.minDimension - module * QR_SIZE) / 2)
            modules.forEachIndexed { row, line ->
                line.forEachIndexed { column, isDark ->
                    if (isDark) {
                        drawRect(
                            color = ink,
                            topLeft = Offset(origin + column * module, origin + row * module),
                            size = Size(module, module),
                        )
                    }
                }
            }
        }
    }
}
