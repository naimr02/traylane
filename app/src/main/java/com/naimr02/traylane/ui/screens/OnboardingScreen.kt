package com.naimr02.traylane.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.BackupParseResult
import com.naimr02.traylane.data.BoardBackupPreview
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.data.WorkspaceTemplate
import com.naimr02.traylane.ui.components.PredictiveBackDismissHandler
import com.naimr02.traylane.ui.components.predictiveBackTransform
import com.naimr02.traylane.ui.components.rememberPredictiveBackMotion
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.rememberTraylaneHaptics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream

private const val ONBOARDING_PAGE_COUNT = 4

@Composable
fun OnboardingScreen(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onParseBackupStream: suspend (InputStream) -> BackupParseResult,
    onCompleteWithTemplate: suspend (WorkspaceTemplate) -> Unit,
    onCompleteWithBackup: suspend (BoardBackupPreview) -> Unit,
    onNavigateToBoard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val importReadErrorMessage = stringResource(R.string.backup_import_error_read)
    val haptics = rememberTraylaneHaptics()
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { ONBOARDING_PAGE_COUNT },
    )

    var selectedTemplate by rememberSaveable { mutableStateOf(WorkspaceTemplate.DEFAULT_BOARD) }
    var isBusy by remember { mutableStateOf(false) }
    var restoreErrorMessage by remember { mutableStateOf<String?>(null) }

    // Back steps to the previous onboarding page; on the first page it is left to the system.
    val pageBack = rememberPredictiveBackMotion()
    PredictiveBackDismissHandler(
        enabled = pagerState.currentPage > 0 && !isBusy,
        motion = pageBack,
    ) {
        coroutineScope.launch { pageBack.settle() }
        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isBusy = true
            restoreErrorMessage = null
            try {
                val parseResult = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        onParseBackupStream(stream)
                    }
                }
                when (parseResult) {
                    null -> restoreErrorMessage = importReadErrorMessage
                    is BackupParseResult.Error -> restoreErrorMessage = parseResult.error.toUserMessage(context)
                    is BackupParseResult.Success -> {
                        onCompleteWithBackup(parseResult.preview)
                        haptics.performLongPress()
                        onNavigateToBoard()
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                restoreErrorMessage = importReadErrorMessage
            } finally {
                isBusy = false
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize(),
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            topBar = {
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .heightIn(min = 48.dp),
                ) {
                    AnimatedVisibility(
                        visible = pagerState.currentPage < ONBOARDING_PAGE_COUNT - 1,
                        enter = fadeIn(ExpressiveMotion.effectsDefault()) +
                            scaleIn(ExpressiveMotion.spatialFast(), initialScale = 0.9f),
                        exit = fadeOut(ExpressiveMotion.effectsDefault()) +
                            scaleOut(ExpressiveMotion.effectsDefault(), targetScale = 0.9f),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptics.performLightTap()
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(ONBOARDING_PAGE_COUNT - 1)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_skip_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            },
            bottomBar = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    val isFinalStep = pagerState.currentPage == ONBOARDING_PAGE_COUNT - 1
                    val controlsFadeSpec = ExpressiveMotion.effectsDefault<Float>()
                    AnimatedContent(
                        targetState = isFinalStep,
                        transitionSpec = {
                            fadeIn(controlsFadeSpec)
                                .togetherWith(fadeOut(controlsFadeSpec))
                        },
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth(),
                        label = "onboardingBottomControls",
                    ) { finalStep ->
                        if (!finalStep) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OnboardingPillIndicator(
                                    currentPage = pagerState.currentPage,
                                    pageCount = ONBOARDING_PAGE_COUNT,
                                )

                                Button(
                                    onClick = {
                                        haptics.performLightTap()
                                        val nextPage = (pagerState.currentPage + 1)
                                            .coerceAtMost(ONBOARDING_PAGE_COUNT - 1)
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(nextPage)
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 50.dp)
                                        .testTag("onboarding_next_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.onboarding_next),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OnboardingPillIndicator(
                                    currentPage = pagerState.currentPage,
                                    pageCount = ONBOARDING_PAGE_COUNT,
                                )

                                Button(
                                    onClick = {
                                        if (isBusy) return@Button
                                        coroutineScope.launch {
                                            isBusy = true
                                            try {
                                                onCompleteWithTemplate(selectedTemplate)
                                                haptics.performLongPress()
                                                onNavigateToBoard()
                                            } finally {
                                                isBusy = false
                                            }
                                        }
                                    },
                                    enabled = !isBusy,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .testTag("onboarding_get_started_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.onboarding_get_started),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .predictiveBackTransform(pageBack),
            ) { page ->
                when (page) {
                    0 -> WelcomeOnboardingPage()
                    1 -> InteractiveCompletionOnboardingPage()
                    2 -> AppearanceOnboardingPage(
                        themeMode = themeMode,
                        useDynamicColor = useDynamicColor,
                        onSelectThemeMode = onSelectThemeMode,
                        onToggleDynamicColor = onToggleDynamicColor,
                    )
                    else -> WorkspaceSetupOnboardingPage(
                        selectedTemplate = selectedTemplate,
                        onSelectTemplate = { selectedTemplate = it },
                        onRestoreBackupClick = {
                            restoreErrorMessage = null
                            openDocumentLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        isBusy = isBusy,
                        restoreErrorMessage = restoreErrorMessage,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPillIndicator(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("onboarding_step_indicator"),
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 28.dp else 8.dp,
                animationSpec = ExpressiveMotion.spatialFast(),
                label = "onboardingDotWidth_$index",
            )
            val color by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = ExpressiveMotion.effectsDefault(),
                label = "onboardingDotColor_$index",
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
