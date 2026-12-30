package com.naimr02.traylane.ui.screens

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.MAX_WEB_PASSWORD_LENGTH
import com.naimr02.traylane.data.MAX_WEB_SERVER_PORT
import com.naimr02.traylane.data.MIN_WEB_PASSWORD_LENGTH
import com.naimr02.traylane.data.MIN_WEB_SERVER_PORT
import com.naimr02.traylane.data.WebAccessMode
import com.naimr02.traylane.data.WebServerSettings
import com.naimr02.traylane.data.isValidWebPassword
import com.naimr02.traylane.data.isValidWebServerPort
import com.naimr02.traylane.ui.components.AddressQrSheet
import com.naimr02.traylane.ui.components.ExpressiveConnectedButtonGroup
import com.naimr02.traylane.ui.components.ExpressivePasswordField
import com.naimr02.traylane.ui.components.ExpressiveTextField
import com.naimr02.traylane.ui.components.ExpressiveToast
import com.naimr02.traylane.ui.components.ExpressiveToastHost
import com.naimr02.traylane.ui.components.PortInputTransformation
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import com.naimr02.traylane.web.WebServerError
import com.naimr02.traylane.web.WebServerStatus
import kotlinx.coroutines.launch

@Composable
fun WebServerScreen(
    settings: WebServerSettings,
    status: WebServerStatus,
    onPortChange: (Int) -> Unit,
    onLocalhostOnlyChange: (Boolean) -> Unit,
    onAuthEnabledChange: (Boolean) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRegeneratePassword: () -> String,
    onAccessModeChange: (WebAccessMode) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAppSettings: () -> Unit = {},
) {
    val shapes = LocalKanbanShapes.current
    val running = status as? WebServerStatus.Running
    val error = (status as? WebServerStatus.Failed)?.error
    val portTaken = error == WebServerError.PORT_IN_USE

    // Field states live above the LazyColumn so a draft survives its row scrolling off screen.
    val portState = rememberTextFieldState(initialText = settings.port.toString())
    // Deliberately not saveable: the password must not be written into saved instance state.
    val passwordState = remember { TextFieldState(settings.password) }
    var passwordRevealed by rememberSaveable { mutableStateOf(false) }

    val currentOnPortChange by rememberUpdatedState(onPortChange)
    val currentOnPasswordChange by rememberUpdatedState(onPasswordChange)
    LaunchedEffect(portState) {
        snapshotFlow { portState.text.toString() }.collect { text ->
            text.toIntOrNull()?.let(currentOnPortChange)
        }
    }
    LaunchedEffect(passwordState) {
        snapshotFlow { passwordState.text.toString() }.collect { currentOnPasswordChange(it) }
    }

    val portValid = portState.text.toString().toIntOrNull()?.let(::isValidWebServerPort) == true
    val passwordValid = isValidWebPassword(passwordState.text.toString())
    val canStart = portValid && (!settings.authEnabled || passwordValid)

    var qrVisible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(running == null) {
        if (running == null) qrVisible = false
    }

    var toast by remember { mutableStateOf<ExpressiveToast?>(null) }
    var toastNonce by remember { mutableLongStateOf(0L) }
    val showToast: (String) -> Unit = { message ->
        toastNonce++
        toast = ExpressiveToast(message = message, nonce = toastNonce)
    }

    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.web_server_address_copied)
    val fixFieldsMessage = stringResource(R.string.web_server_fix_fields)
    val accessLockedMessage = stringResource(R.string.web_server_access_locked)

    val fabContainer by animateColorAsState(
        targetValue = if (running != null) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "web_server_fab_container",
    )
    val fabContent by animateColorAsState(
        targetValue = if (running != null) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "web_server_fab_content",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.web_server_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web_server_back_button"),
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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    when {
                        running != null -> onStop()
                        canStart -> onStart()
                        else -> showToast(fixFieldsMessage)
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (running != null) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(
                        stringResource(
                            if (running != null) R.string.web_server_stop else R.string.web_server_start,
                        ),
                    )
                },
                shape = shapes.primaryFab,
                containerColor = fabContainer,
                contentColor = fabContent,
                modifier = Modifier.testTag("web_server_fab"),
            )
        },
        floatingActionButtonPosition = FabPosition.End,
        modifier = modifier,
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                // The bottom padding keeps the last card clear of the floating action button.
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .testTag("web_server_list"),
            ) {
                item(key = "card_status") {
                    StatusCard(
                        running = running,
                        error = error,
                        onOpenAppSettings = onOpenAppSettings,
                        onOpenAddress = { url -> runCatching { uriHandler.openUri(url) } },
                        onCopyAddress = { url ->
                            coroutineScope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Traylane", url)))
                                showToast(copiedMessage)
                            }
                        },
                        onShowQr = { qrVisible = true },
                    )
                }

                item(key = "header_connection") {
                    SectionHeader(stringResource(R.string.web_server_section_connection))
                }

                item(key = "card_port") {
                    Surface(
                        shape = shapes.segmentedTop,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.web_server_port_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            ExpressiveTextField(
                                state = portState,
                                enabled = running == null,
                                isError = !portValid || portTaken,
                                shape = CircleShape,
                                inputTransformation = PortInputTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                supportingText = {
                                    Text(
                                        if (running != null) {
                                            stringResource(R.string.web_server_locked_hint)
                                        } else if (portTaken) {
                                            stringResource(R.string.web_server_error_port_in_use)
                                        } else {
                                            stringResource(
                                                R.string.web_server_port_hint,
                                                MIN_WEB_SERVER_PORT,
                                                MAX_WEB_SERVER_PORT,
                                            )
                                        },
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("web_server_port_field"),
                            )
                        }
                    }
                }

                item(key = "card_localhost") {
                    SwitchCard(
                        title = stringResource(R.string.web_server_localhost_title),
                        description = stringResource(
                            if (running != null) {
                                R.string.web_server_locked_hint
                            } else {
                                R.string.web_server_localhost_desc
                            },
                        ),
                        icon = Icons.Outlined.PhoneAndroid,
                        checked = settings.localhostOnly,
                        enabled = running == null,
                        onCheckedChange = onLocalhostOnlyChange,
                        shape = shapes.segmentedBottom,
                        testTag = "web_server_localhost",
                    )
                }

                item(key = "header_security") {
                    SectionHeader(stringResource(R.string.web_server_section_security))
                }

                item(key = "card_auth") {
                    SwitchCard(
                        title = stringResource(R.string.web_server_auth_title),
                        description = stringResource(R.string.web_server_auth_desc),
                        icon = Icons.Outlined.Lock,
                        checked = settings.authEnabled,
                        enabled = true,
                        onCheckedChange = onAuthEnabledChange,
                        shape = shapes.segmentedTop,
                        testTag = "web_server_auth",
                    )
                }

                if (settings.authEnabled) {
                    item(key = "card_password") {
                        Surface(
                            shape = shapes.segmentedMiddle,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                        ) {
                            ExpressivePasswordField(
                                state = passwordState,
                                revealed = passwordRevealed,
                                onRevealedChange = { passwordRevealed = it },
                                onRegenerate = {
                                    passwordState.setTextAndPlaceCursorAtEnd(onRegeneratePassword())
                                },
                                label = stringResource(R.string.web_server_password_label),
                                supportingText = pluralStringResource(
                                    R.plurals.web_server_password_hint,
                                    MAX_WEB_PASSWORD_LENGTH,
                                    MIN_WEB_PASSWORD_LENGTH,
                                    MAX_WEB_PASSWORD_LENGTH,
                                ),
                                isError = !passwordValid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                                    .testTag("web_server_password_field"),
                            )
                        }
                    }
                }

                item(key = "card_access") {
                    Surface(
                        shape = shapes.segmentedBottom,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.web_server_access_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            ExpressiveConnectedButtonGroup(
                                items = WebAccessMode.entries,
                                selectedItem = settings.effectiveAccessMode,
                                onSelect = { mode ->
                                    if (settings.isEditingAllowed) {
                                        onAccessModeChange(mode)
                                    } else if (mode == WebAccessMode.FULL_EDIT) {
                                        showToast(accessLockedMessage)
                                    }
                                },
                                labelProvider = { mode ->
                                    when (mode) {
                                        WebAccessMode.READ_ONLY ->
                                            stringResource(R.string.web_server_access_read_only)
                                        WebAccessMode.FULL_EDIT ->
                                            stringResource(R.string.web_server_access_full_edit)
                                    }
                                },
                                testTagPrefix = "web_server_access",
                                role = Role.RadioButton,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(
                                    when {
                                        !settings.isEditingAllowed -> R.string.web_server_access_locked
                                        settings.accessMode == WebAccessMode.FULL_EDIT ->
                                            R.string.web_server_access_full_edit_desc
                                        else -> R.string.web_server_access_read_only_desc
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }

                item(key = "card_notes") {
                    NotesCard()
                }
            }

            ExpressiveToastHost(
                toast = toast,
                onDismiss = { toast = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp),
            )
        }
    }

    running?.lanUrl?.takeIf { qrVisible }?.let { url ->
        AddressQrSheet(url = url, onDismiss = { qrVisible = false })
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
    )
}

@Composable
private fun StatusCard(
    running: WebServerStatus.Running?,
    error: WebServerError?,
    onOpenAppSettings: () -> Unit,
    onOpenAddress: (String) -> Unit,
    onCopyAddress: (String) -> Unit,
    onShowQr: () -> Unit,
) {
    // Keeps the last addresses on screen while the details animate closed.
    var lastRunning by remember { mutableStateOf(running) }
    if (running != null) lastRunning = running

    Surface(
        shape = LocalKanbanShapes.current.sectionCard,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("web_server_status_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Badge(
                    icon = Icons.Outlined.Wifi,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (running != null) R.string.web_server_status_on else R.string.web_server_status_off,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (running != null) {
                            pluralStringResource(
                                R.plurals.web_server_clients,
                                running.clientCount,
                                running.clientCount,
                            )
                        } else {
                            stringResource(R.string.web_server_status_off_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (error != null) {
                Text(
                    text = stringResource(error.messageRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (error.isAutoStop) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .testTag("web_server_error"),
                )
                if (error == WebServerError.LOCAL_NETWORK_DENIED) {
                    TextButton(onClick = onOpenAppSettings) {
                        Text(stringResource(R.string.web_server_open_app_settings))
                    }
                }
            }

            AnimatedVisibility(
                visible = running != null,
                enter = expandVertically(animationSpec = ExpressiveMotion.spatialDefault()) +
                    fadeIn(ExpressiveMotion.effectsDefault()),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.spatialDefault()) +
                    fadeOut(ExpressiveMotion.effectsDefault()),
            ) {
                val shown = lastRunning ?: return@AnimatedVisibility
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    shown.lanUrl?.let { url ->
                        AddressRow(
                            label = stringResource(R.string.web_server_address_lan),
                            url = url,
                            onOpen = onOpenAddress,
                            onCopy = onCopyAddress,
                            onShowQr = onShowQr,
                            testTag = "web_server_address_lan",
                        )
                    }
                    AddressRow(
                        label = stringResource(R.string.web_server_address_localhost),
                        url = shown.localhostUrl,
                        onOpen = onOpenAddress,
                        onCopy = onCopyAddress,
                        testTag = "web_server_address_localhost",
                    )
                    shown.mdnsUrl?.let { url ->
                        AddressRow(
                            label = stringResource(R.string.web_server_address_mdns),
                            url = url,
                            onOpen = onOpenAddress,
                            onCopy = onCopyAddress,
                            testTag = "web_server_address_mdns",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressRow(
    label: String,
    url: String,
    onOpen: (String) -> Unit,
    onCopy: (String) -> Unit,
    testTag: String,
    onShowQr: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button) { onOpen(url) }
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = url,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (onShowQr != null) {
            IconButton(
                onClick = onShowQr,
                modifier = Modifier.testTag("${testTag}_qr"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.QrCode2,
                    contentDescription = stringResource(R.string.web_server_cd_show_qr),
                )
            }
        }
        IconButton(
            onClick = { onCopy(url) },
            modifier = Modifier.testTag("${testTag}_copy"),
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.web_server_cd_copy_address, label),
            )
        }
    }
}

@Composable
private fun Badge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = doneCookieBadgeShape(),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.size(46.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun SwitchCard(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: Shape,
    testTag: String,
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        enabled = enabled,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTag}_row"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Badge(
                icon = icon,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.testTag("${testTag}_switch"),
            )
        }
    }
}

@Composable
private fun NotesCard() {
    Surface(
        shape = LocalKanbanShapes.current.sectionCard,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.web_server_notes_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            listOf(
                R.string.web_server_notes_lan,
                R.string.web_server_notes_localhost,
                R.string.web_server_notes_mdns,
                R.string.web_server_notes_auto_stop,
            ).forEach { note ->
                Text(
                    text = stringResource(note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = LocalKanbanShapes.current.textField,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.web_server_notes_trusted),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}
