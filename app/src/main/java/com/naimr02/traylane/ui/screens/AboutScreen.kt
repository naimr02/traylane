package com.naimr02.traylane.ui.screens

import android.content.ClipData
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.BuildConfig
import com.naimr02.traylane.R
import com.naimr02.traylane.ui.components.ExpressiveConnectedButtonGroup
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalExpressiveColors
import com.naimr02.traylane.ui.theme.LocalIsDarkTheme
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.MonoFontFamily
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import com.naimr02.traylane.ui.theme.hubBadgeShape

private enum class IconShowcaseMode {
    ORIGINAL,
    ADAPTIVE,
}

@Composable
fun AboutScreen(
    useDynamicColor: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = LocalKanbanShapes.current
    val expressiveColors = LocalExpressiveColors.current
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberTraylaneHaptics()
    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var iconMode by remember { mutableStateOf(IconShowcaseMode.ORIGINAL) }
    val bounceScale = remember { Animatable(1f) }
    var showCopiedPill by remember { mutableStateOf(false) }

    LaunchedEffect(showCopiedPill) {
        if (showCopiedPill) {
            delay(2_200L)
            showCopiedPill = false
        }
    }

    val switchIconMode: (IconShowcaseMode) -> Unit = { targetMode ->
        haptics.performLightTap()
        iconMode = targetMode
        coroutineScope.launch {
            bounceScale.snapTo(0.94f)
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val dynamicActive = useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isAdaptive = iconMode == IconShowcaseMode.ADAPTIVE

    val adaptiveContainerColor = MaterialTheme.colorScheme.primaryContainer
    val adaptiveEmblemTint = if (dynamicActive || isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        Color(0xFF9C412A)
    }

    val heroContainerColor by animateColorAsState(
        targetValue = if (isAdaptive) adaptiveContainerColor else Color(0xFF425582),
        animationSpec = tween(durationMillis = 320),
        label = "about_hero_container",
    )
    val animatedEmblemTint by animateColorAsState(
        targetValue = adaptiveEmblemTint,
        animationSpec = tween(durationMillis = 320),
        label = "about_hero_emblem_tint",
    )

    val cookieHeroShape = hubBadgeShape()

    val versionString = BuildConfig.VERSION_NAME
    val systemInfoString = stringResource(
        R.string.about_system_format,
        Build.MODEL,
        Build.VERSION.RELEASE,
        Build.VERSION.SDK_INT,
    )
    val copiedToastMessage = stringResource(R.string.about_copied_toast)
    val developerUrl = stringResource(R.string.about_developer_url)
    val heroIconContentDescription = stringResource(R.string.about_cd_app_icon)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.about_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                },
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = onNavigateBack,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("about_back_button"),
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
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                    )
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
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
            ) {
                // A. Interactive App Icon Hero Showcase
                item(key = "about_hero_showcase") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                    ) {
                        Surface(
                            onClick = {
                                val next = if (iconMode == IconShowcaseMode.ORIGINAL) {
                                    IconShowcaseMode.ADAPTIVE
                                } else {
                                    IconShowcaseMode.ORIGINAL
                                }
                                switchIconMode(next)
                            },
                            shape = cookieHeroShape,
                            color = heroContainerColor,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .size(116.dp)
                                .scale(bounceScale.value)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = heroIconContentDescription
                                }
                                .testTag("about_hero_icon"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Crossfade(
                                    targetState = isAdaptive,
                                    animationSpec = tween(durationMillis = 320),
                                    label = "about_icon_crossfade",
                                ) { adaptive ->
                                    if (adaptive) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_launcher_monochrome),
                                            contentDescription = null,
                                            tint = animatedEmblemTint,
                                            modifier = Modifier.size(108.dp),
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(R.drawable.ic_launcher_foreground),
                                            contentDescription = null,
                                            modifier = Modifier.size(108.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Box(modifier = Modifier.widthIn(max = 248.dp)) {
                            ExpressiveConnectedButtonGroup(
                                items = IconShowcaseMode.entries,
                                selectedItem = iconMode,
                                onSelect = { selected ->
                                    if (selected != iconMode) {
                                        switchIconMode(selected)
                                    } else {
                                        haptics.performLightTap()
                                    }
                                },
                                labelProvider = { mode ->
                                    when (mode) {
                                        IconShowcaseMode.ORIGINAL ->
                                            stringResource(R.string.about_icon_mode_original)
                                        IconShowcaseMode.ADAPTIVE ->
                                            stringResource(R.string.about_icon_mode_adaptive)
                                    }
                                },
                                verticalLayout = false,
                                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                                testTagPrefix = "about_icon_mode",
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.testTag("about_beta_badge"),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (BuildConfig.DEBUG) {
                                            R.string.about_channel_beta
                                        } else {
                                            R.string.about_channel_stable
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                // B. Group 1 — Build & Device Diagnostics
                item(key = "about_diagnostics_group") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.about_section_diagnostics),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val topCardShape = RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = 8.dp,
                                bottomEnd = 8.dp,
                            )
                            val bottomCardShape = RoundedCornerShape(
                                topStart = 8.dp,
                                topEnd = 8.dp,
                                bottomStart = 24.dp,
                                bottomEnd = 24.dp,
                            )

                            // Version card (tap to copy version + device diagnostics)
                            Surface(
                                onClick = {
                                    haptics.performLightTap()
                                    val payload = "Traylane $versionString\n$systemInfoString"
                                    showCopiedPill = true
                                    coroutineScope.launch {
                                        clipboard.setClipEntry(
                                            ClipEntry(ClipData.newPlainText("Traylane", payload)),
                                        )
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            message = copiedToastMessage,
                                            duration = SnackbarDuration.Short,
                                        )
                                    }
                                },
                                shape = topCardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_version_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                ) {
                                    ScallopedAboutBadge(
                                        icon = Icons.Outlined.Code,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.about_version_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = versionString,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = MonoFontFamily,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = showCopiedPill,
                                        enter = scaleIn(ExpressiveMotion.spatialFast()) + fadeIn(ExpressiveMotion.effectsDefault()),
                                        exit = scaleOut(ExpressiveMotion.effectsDefault()) + fadeOut(ExpressiveMotion.effectsDefault()),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = expressiveColors.doneContainer,
                                            contentColor = expressiveColors.onDoneContainer,
                                            modifier = Modifier.testTag("about_copied_pill"),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.about_copied_pill),
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // System card
                            Surface(
                                shape = bottomCardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_system_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                ) {
                                    ScallopedAboutBadge(
                                        icon = Icons.Outlined.PhoneAndroid,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.about_system_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = systemInfoString,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = MonoFontFamily,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // C. Group 2 — Creator & Project Links
                item(key = "about_links_group") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.about_section_links),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val topCardShape = RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = 8.dp,
                                bottomEnd = 8.dp,
                            )
                            val bottomCardShape = RoundedCornerShape(
                                topStart = 8.dp,
                                topEnd = 8.dp,
                                bottomStart = 24.dp,
                                bottomEnd = 24.dp,
                            )

                            // Developer card
                            Surface(
                                onClick = {
                                    haptics.performLightTap()
                                    runCatching { uriHandler.openUri(developerUrl) }
                                },
                                shape = topCardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_developer_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                ) {
                                    ScallopedAboutBadge(
                                        icon = Icons.Outlined.Person,
                                        containerColor = expressiveColors.stagePlumContainer,
                                        contentColor = expressiveColors.onStagePlumContainer,
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.about_developer_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = developerUrl,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = stringResource(R.string.cd_open_external_link),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            // Source Code card
                            Surface(
                                onClick = {
                                    haptics.performLightTap()
                                    runCatching {
                                        uriHandler.openUri("https://github.com/naimr02/traylane")
                                    }
                                },
                                shape = bottomCardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_source_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                ) {
                                    ScallopedAboutBadge(
                                        icon = Icons.Outlined.Terminal,
                                        containerColor = expressiveColors.stageTealContainer,
                                        contentColor = expressiveColors.onStageTealContainer,
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.about_source_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.about_source_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = stringResource(R.string.cd_open_external_link),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "about_bottom_spacer") {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ScallopedAboutBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
) {
    val shapes = LocalKanbanShapes.current
    Surface(
        shape = doneCookieBadgeShape(),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}