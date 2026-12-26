// The permission names are plain strings, and each one is requested only on versions that define it.
@file:SuppressLint("InlinedApi")

package com.naimr02.traylane.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naimr02.traylane.ui.WebServerViewModel
import com.naimr02.traylane.web.WebServerController
import com.naimr02.traylane.web.WebServerError
import com.naimr02.traylane.web.WebServerStatus

private const val SDK_LOCAL_NETWORK_PERMISSION = 37

/** The runtime permissions to ask for before starting with the given connection setting. */
fun webServerPermissions(sdk: Int, localhostOnly: Boolean): List<String> = buildList {
    if (sdk >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    if (sdk >= SDK_LOCAL_NETWORK_PERMISSION && !localhostOnly) add(Manifest.permission.ACCESS_LOCAL_NETWORK)
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Connects [WebServerScreen] to the settings, the service and the permission prompts. */
@Composable
fun WebServerRoute(
    viewModel: WebServerViewModel,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()

    // Notifications are optional: without them the server still runs and stops from this screen.
    val start: () -> Unit = {
        val blocked = webServerPermissions(Build.VERSION.SDK_INT, viewModel.settings.value.localhostOnly)
            .filter { it != Manifest.permission.POST_NOTIFICATIONS }
            .any { !context.isGranted(it) }
        if (blocked) {
            WebServerController.publish(WebServerStatus.Failed(WebServerError.LOCAL_NETWORK_DENIED))
        } else {
            WebServerController.start(context)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { start() }

    WebServerScreen(
        settings = settings,
        status = status,
        onPortChange = { port ->
            if (port != settings.port) WebServerController.clearFailure()
            viewModel.setPort(port)
        },
        onLocalhostOnlyChange = { localhostOnly ->
            WebServerController.clearFailure()
            viewModel.setLocalhostOnly(localhostOnly)
        },
        onAuthEnabledChange = viewModel::setAuthEnabled,
        onPasswordChange = viewModel::setPassword,
        onRegeneratePassword = viewModel::regeneratePassword,
        onAccessModeChange = viewModel::setAccessMode,
        onStart = {
            WebServerController.clearFailure()
            val missing = webServerPermissions(Build.VERSION.SDK_INT, settings.localhostOnly)
                .filterNot { context.isGranted(it) }
            if (missing.isEmpty()) start() else permissionLauncher.launch(missing.toTypedArray())
        },
        onStop = { WebServerController.stop(context) },
        onNavigateBack = onNavigateBack,
        editingSupported = false,
        onOpenAppSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        },
    )
}
