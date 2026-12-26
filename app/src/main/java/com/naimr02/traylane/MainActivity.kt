package com.naimr02.traylane

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.naimr02.traylane.data.TraylaneDatabase
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.data.ThemePreferences
import com.naimr02.traylane.data.WebServerPreferences
import com.naimr02.traylane.ui.KanbanViewModel
import com.naimr02.traylane.ui.WebServerViewModel
import com.naimr02.traylane.ui.screens.AboutScreen
import com.naimr02.traylane.ui.screens.ArchiveScreen
import com.naimr02.traylane.ui.screens.ExportBackupScreen
import com.naimr02.traylane.ui.screens.ImportBackupScreen
import com.naimr02.traylane.ui.screens.KanbanBoardScreen
import com.naimr02.traylane.ui.screens.ManageColumnsScreen
import com.naimr02.traylane.ui.screens.OnboardingScreen
import com.naimr02.traylane.ui.screens.SettingsScreen
import com.naimr02.traylane.ui.screens.WebServerScreen
import com.naimr02.traylane.ui.theme.TraylaneTheme
import com.naimr02.traylane.ui.theme.fadeThroughEnter
import com.naimr02.traylane.ui.theme.fadeThroughExit
import com.naimr02.traylane.ui.theme.sharedAxisEnter
import com.naimr02.traylane.ui.theme.sharedAxisExit
import com.naimr02.traylane.ui.theme.sharedAxisPopEnter
import com.naimr02.traylane.ui.theme.sharedAxisPopExit
import com.naimr02.traylane.ui.theme.LocalHapticsEnabled
import com.naimr02.traylane.web.WEB_ACCESS_ENABLED

const val ROUTE_ONBOARDING = "onboarding"
const val ROUTE_BOARD = "board"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_MANAGE_COLUMNS = "manage_columns"
const val ROUTE_ARCHIVE = "archive"
const val ROUTE_EXPORT_BACKUP = "export_backup"
const val ROUTE_IMPORT_BACKUP = "import_backup"
const val ROUTE_ABOUT = "about"
const val ROUTE_WEB_SERVER = "web_server"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = TraylaneDatabase.getInstance(applicationContext)
        val repository = KanbanRepository(
            columnDao = database.columnDao(),
            taskDao = database.taskDao(),
        )
        val themePreferences = ThemePreferences(applicationContext)
        val webServerPreferences = WebServerPreferences(applicationContext)

        setContent {
            val kanbanViewModel: KanbanViewModel = viewModel(
                factory = KanbanViewModel.provideFactory(repository, themePreferences),
            )
            val startupState by kanbanViewModel.startupState.collectAsStateWithLifecycle()
            val uiState by kanbanViewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (uiState.themeMode) {
                ThemeMode.AUTO -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            val navController = rememberNavController()

            TraylaneTheme(
                darkTheme = darkTheme,
                dynamicColor = uiState.useDynamicColor,
            ) {
                val windowBackgroundColor = MaterialTheme.colorScheme.background.toArgb()
                DisposableEffect(windowBackgroundColor) {
                    window.setBackgroundDrawable(windowBackgroundColor.toDrawable())
                    onDispose {}
                }

                CompositionLocalProvider(
                    LocalHapticsEnabled provides uiState.hapticsEnabled,
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        if (startupState.isResolved) {
                            val initialDestination = remember {
                                if (startupState.hasCompletedOnboarding) ROUTE_BOARD else ROUTE_ONBOARDING
                            }
                            // MotionScheme-driven M3E transitions: horizontal shared axis for
                            // hierarchical forward/back navigation, fade-through for onboarding.
                            val navSlideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                            val navScaleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                            val navFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                            NavHost(
                                navController = navController,
                                startDestination = initialDestination,
                                enterTransition = { sharedAxisEnter(navSlideSpec, navFadeSpec) },
                                exitTransition = { sharedAxisExit(navSlideSpec, navFadeSpec) },
                                popEnterTransition = { sharedAxisPopEnter(navSlideSpec, navFadeSpec) },
                                popExitTransition = { sharedAxisPopExit(navSlideSpec, navScaleSpec, navFadeSpec) },
                                // Predictive back gestures have their own pop transitions; keep them identical.
                                predictivePopEnterTransition = { sharedAxisPopEnter(navSlideSpec, navFadeSpec) },
                                predictivePopExitTransition = { sharedAxisPopExit(navSlideSpec, navScaleSpec, navFadeSpec) },
                            ) {
                            composable(
                                route = ROUTE_ONBOARDING,
                                enterTransition = { fadeThroughEnter(navScaleSpec, navFadeSpec) },
                                exitTransition = { fadeThroughExit(navScaleSpec, navFadeSpec) },
                            ) {
                                OnboardingScreen(
                                    themeMode = uiState.themeMode,
                                    useDynamicColor = uiState.useDynamicColor,
                                    onSelectThemeMode = kanbanViewModel::setThemeMode,
                                    onToggleDynamicColor = kanbanViewModel::setDynamicColor,
                                    onParseBackupStream = kanbanViewModel::parseBackupFromStream,
                                    onCompleteWithTemplate = kanbanViewModel::completeOnboardingWithTemplate,
                                    onCompleteWithBackup = kanbanViewModel::completeOnboardingWithBackup,
                                    onNavigateToBoard = {
                                        navController.navigate(ROUTE_BOARD) {
                                            popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            }

                            composable(ROUTE_BOARD) {
                        KanbanBoardScreen(
                            viewModel = kanbanViewModel,
                            onOpenManageColumns = {
                                navController.navigate(ROUTE_MANAGE_COLUMNS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenArchive = {
                                navController.navigate(ROUTE_ARCHIVE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenSettings = {
                                navController.navigate(ROUTE_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            themeMode = uiState.themeMode,
                            useDynamicColor = uiState.useDynamicColor,
                            cardDensity = uiState.cardDensity,
                            hapticsEnabled = uiState.hapticsEnabled,
                            defaultPriority = uiState.defaultPriority,
                            defaultTargetStage = uiState.defaultTargetStage,
                            columnCount = uiState.columns.size,
                            onSelectThemeMode = kanbanViewModel::setThemeMode,
                            onToggleDynamicColor = kanbanViewModel::setDynamicColor,
                            onSelectCardDensity = kanbanViewModel::setCardDensity,
                            onToggleHaptics = kanbanViewModel::setHapticsEnabled,
                            onSelectDefaultPriority = kanbanViewModel::setDefaultPriority,
                            onSelectDefaultTargetStage = kanbanViewModel::setDefaultTargetStage,
                            onOpenManageColumns = {
                                navController.navigate(ROUTE_MANAGE_COLUMNS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenArchive = {
                                navController.navigate(ROUTE_ARCHIVE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenImportBackup = {
                                navController.navigate(ROUTE_IMPORT_BACKUP) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenExportBackup = {
                                navController.navigate(ROUTE_EXPORT_BACKUP) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenAbout = {
                                navController.navigate(ROUTE_ABOUT) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateBack = { navController.popBackStack() },
                            onOpenWebAccess = if (WEB_ACCESS_ENABLED) {
                                {
                                    navController.navigate(ROUTE_WEB_SERVER) {
                                        launchSingleTop = true
                                    }
                                }
                            } else {
                                null
                            },
                        )
                    }

                    composable(ROUTE_WEB_SERVER) {
                        val webServerViewModel: WebServerViewModel = viewModel(
                            factory = WebServerViewModel.provideFactory(webServerPreferences),
                        )
                        val webSettings by webServerViewModel.settings.collectAsStateWithLifecycle()
                        val webStatus by webServerViewModel.status.collectAsStateWithLifecycle()
                        WebServerScreen(
                            settings = webSettings,
                            status = webStatus,
                            onPortChange = webServerViewModel::setPort,
                            onLocalhostOnlyChange = webServerViewModel::setLocalhostOnly,
                            onAuthEnabledChange = webServerViewModel::setAuthEnabled,
                            onPasswordChange = webServerViewModel::setPassword,
                            onRegeneratePassword = webServerViewModel::regeneratePassword,
                            onAccessModeChange = webServerViewModel::setAccessMode,
                            onStart = {},
                            onStop = {},
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(ROUTE_MANAGE_COLUMNS) {
                        ManageColumnsScreen(
                            columns = uiState.columns,
                            onAddColumn = kanbanViewModel::addColumn,
                            onUpdateColumn = kanbanViewModel::updateColumn,
                            onReorderColumn = kanbanViewModel::reorderColumn,
                            onReorderColumns = kanbanViewModel::reorderColumns,
                            onDeleteColumn = kanbanViewModel::deleteColumn,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(ROUTE_ARCHIVE) {
                        val archiveState by kanbanViewModel.archiveUiState.collectAsStateWithLifecycle()
                        ArchiveScreen(
                            uiState = archiveState,
                            onSearchQueryChange = kanbanViewModel::updateArchiveSearchQuery,
                            onClearSearch = kanbanViewModel::clearArchiveSearch,
                            onRestoreTask = kanbanViewModel::restoreArchivedTask,
                            onDeleteTask = kanbanViewModel::deleteArchivedTask,
                            onEmptyArchive = kanbanViewModel::emptyArchive,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(ROUTE_EXPORT_BACKUP) {
                        ExportBackupScreen(
                            columnCount = uiState.columns.size,
                            taskCount = uiState.totalTasks + uiState.archivedCount,
                            onExportToStream = kanbanViewModel::exportBackupToStream,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(ROUTE_IMPORT_BACKUP) {
                        ImportBackupScreen(
                            currentColumnCount = uiState.columns.size,
                            currentTaskCount = uiState.totalTasks + uiState.archivedCount,
                            onParseBackupStream = kanbanViewModel::parseBackupFromStream,
                            onConfirmRestore = kanbanViewModel::restoreBackup,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(ROUTE_ABOUT) {
                        AboutScreen(
                            onNavigateBack = { navController.popBackStack() },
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
