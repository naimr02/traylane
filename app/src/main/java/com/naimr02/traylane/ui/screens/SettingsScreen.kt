package com.naimr02.traylane.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.BuildConfig
import com.naimr02.traylane.R
import com.naimr02.traylane.data.CardDensity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.QuickCaptureTargetStage
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.ui.components.DynamicColorToggleCard
import com.naimr02.traylane.ui.components.ExpressiveConnectedButtonGroup
import com.naimr02.traylane.ui.components.ThemeModeSelectorCard
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.cloverBadgeShape
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import com.naimr02.traylane.ui.theme.hubBadgeShape

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    cardDensity: CardDensity,
    hapticsEnabled: Boolean,
    defaultPriority: Priority,
    defaultTargetStage: QuickCaptureTargetStage,
    columnCount: Int,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectCardDensity: (CardDensity) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectDefaultPriority: (Priority) -> Unit,
    onSelectDefaultTargetStage: (QuickCaptureTargetStage) -> Unit,
    onOpenManageColumns: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenImportBackup: () -> Unit,
    onOpenExportBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenWebAccess: (() -> Unit)? = null,
    webAccessAddress: String? = null,
) {
    val shapes = LocalKanbanShapes.current
    val expressiveColors = LocalExpressiveColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button"),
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
                .padding(innerPadding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
            ) {
                // 1. Appearance Section
                item(key = "header_appearance") {
                    Text(
                        text = stringResource(R.string.settings_section_appearance),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }

                // Segmented appearance group: top/middle/bottom shapes from the 10-step scale.
                item(key = "card_theme_mode") {
                    ThemeModeSelectorCard(
                        themeMode = themeMode,
                        onSelectThemeMode = onSelectThemeMode,
                        testTagPrefix = "theme_mode",
                        shape = LocalKanbanShapes.current.segmentedTop,
                    )
                }

                item(key = "card_dynamic_color") {
                    DynamicColorToggleCard(
                        useDynamicColor = useDynamicColor,
                        onToggleDynamicColor = onToggleDynamicColor,
                        rowTestTag = "settings_dynamic_color_row",
                        switchTestTag = "settings_dynamic_color_switch",
                        shape = LocalKanbanShapes.current.segmentedBottom,
                    )
                }

                // 2. Workspace Section
                item(key = "header_workspace") {
                    Text(
                        text = stringResource(R.string.settings_section_workspace),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    )
                }

                item(key = "card_manage_columns") {
                    Surface(
                        onClick = onOpenManageColumns,
                        shape = shapes.sectionCard,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_manage_columns_row"),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.matchParentSize()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .offset(x = 18.dp, y = 4.dp)
                                        .size(88.dp)
                                        .clip(hubBadgeShape())
                                        .background(
                                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.08f),
                                        ),
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                            ) {
                                Surface(
                                    shape = doneCookieBadgeShape(),
                                    color = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.ViewColumn,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_manage_columns_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = pluralStringResource(R.plurals.settings_manage_columns_desc, columnCount, columnCount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                item(key = "card_archive") {
                    Surface(
                        onClick = onOpenArchive,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_archive_row"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Surface(
                                shape = doneCookieBadgeShape(),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.archive_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_archive_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (onOpenWebAccess != null) {
                    item(key = "card_web_access") {
                        Surface(
                            onClick = onOpenWebAccess,
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_web_access_row"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Surface(
                                    shape = doneCookieBadgeShape(),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Wifi,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.web_server_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = webAccessAddress
                                            ?: stringResource(R.string.settings_web_access_off),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item(key = "card_quick_capture_defaults") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_quick_capture_card"),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.settings_quick_capture_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = stringResource(R.string.settings_default_priority_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ExpressiveConnectedButtonGroup(
                                items = listOf(Priority.LOW, Priority.MEDIUM, Priority.HIGH),
                                selectedItem = defaultPriority,
                                onSelect = onSelectDefaultPriority,
                                labelProvider = { priority -> stringResource(priority.labelRes) },
                                verticalLayout = false,
                                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                                testTagPrefix = "default_priority",
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = stringResource(R.string.settings_default_target_stage_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ExpressiveConnectedButtonGroup(
                                items = QuickCaptureTargetStage.entries,
                                selectedItem = defaultTargetStage,
                                onSelect = onSelectDefaultTargetStage,
                                labelProvider = { targetStage ->
                                    when (targetStage) {
                                        QuickCaptureTargetStage.CURRENT_STAGE ->
                                            stringResource(R.string.settings_target_stage_current)
                                        QuickCaptureTargetStage.FIRST_STAGE ->
                                            stringResource(R.string.settings_target_stage_first)
                                    }
                                },
                                verticalLayout = false,
                                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                                testTagPrefix = "default_target_stage",
                            )
                        }
                    }
                }

                // 3. Experience Section
                item(key = "header_experience") {
                    Text(
                        text = stringResource(R.string.settings_section_experience),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    )
                }

                item(key = "card_density") {
                    Surface(
                        shape = LocalKanbanShapes.current.segmentedTop,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.settings_card_density_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Unified full-width connected selector: 50% / 50% equal stretch, matching
                            // Default priority and Default target stage above.
                            ExpressiveConnectedButtonGroup(
                                items = CardDensity.entries,
                                selectedItem = cardDensity,
                                onSelect = onSelectCardDensity,
                                labelProvider = { density ->
                                    when (density) {
                                        CardDensity.COZY -> stringResource(R.string.settings_density_cozy)
                                        CardDensity.COMPACT -> stringResource(R.string.settings_density_compact)
                                    }
                                },
                                iconProvider = { density ->
                                    when (density) {
                                        CardDensity.COZY -> Icons.Outlined.ViewAgenda
                                        CardDensity.COMPACT -> Icons.Outlined.ViewHeadline
                                    }
                                },
                                verticalLayout = false,
                                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                                testTagPrefix = "card_density",
                                role = Role.RadioButton,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = stringResource(
                                    when (cardDensity) {
                                        CardDensity.COZY -> R.string.settings_density_cozy_desc
                                        CardDensity.COMPACT -> R.string.settings_density_compact_desc
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }

                item(key = "card_haptics") {
                    Surface(
                        onClick = { onToggleHaptics(!hapticsEnabled) },
                        shape = LocalKanbanShapes.current.segmentedBottom,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_haptics_row"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Surface(
                                shape = doneCookieBadgeShape(),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Vibration,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_haptics_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_haptics_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Switch(
                                checked = hapticsEnabled,
                                onCheckedChange = onToggleHaptics,
                                modifier = Modifier.testTag("settings_haptics_switch"),
                            )
                        }
                    }
                }

                // 4. Backup & Restore Section (Two-Card Expressive Split)
                item(key = "header_backup") {
                    Text(
                        text = stringResource(R.string.settings_section_backup),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    )
                }

                item(key = "cards_backup_split") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Left Card: Import (Warm amber/gold adaptive tonal container)
                        Surface(
                            onClick = onOpenImportBackup,
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(136.dp)
                                .testTag("settings_import_card"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                            ) {
                                Surface(
                                    shape = cloverBadgeShape(),
                                    color = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.FileUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_import_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_import_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f),
                                    )
                                }
                            }
                        }

                        // Right Card: Export (Sage/emerald adaptive tonal container matching Done stage)
                        Surface(
                            onClick = onOpenExportBackup,
                            shape = RoundedCornerShape(24.dp),
                            color = expressiveColors.doneContainer,
                            contentColor = expressiveColors.onDoneContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(136.dp)
                                .testTag("settings_export_card"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                            ) {
                                Surface(
                                    shape = cloverBadgeShape(),
                                    color = expressiveColors.doneAccent,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.FileDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_export_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = expressiveColors.onDoneContainer,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_export_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = expressiveColors.onDoneContainer.copy(alpha = 0.82f),
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. About Section
                item(key = "header_about") {
                    Text(
                        text = stringResource(R.string.settings_section_about),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    )
                }

                item(key = "card_about_traylane") {
                    Surface(
                        onClick = onOpenAbout,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_about_row"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Surface(
                                shape = doneCookieBadgeShape(),
                                color = Color(0xFF425582),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_launcher_foreground),
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_about_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_about_subtitle, BuildConfig.VERSION_NAME),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "settings_bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
