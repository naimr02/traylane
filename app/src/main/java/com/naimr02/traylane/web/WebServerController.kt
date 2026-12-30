package com.naimr02.traylane.web

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The process-wide handle on the server. A new process always starts stopped. */
object WebServerController {
    private val mutableStatus = MutableStateFlow<WebServerStatus>(WebServerStatus.Stopped)
    val status: StateFlow<WebServerStatus> = mutableStatus.asStateFlow()

    /** Call only while the app is visible; Android refuses foreground services from the background. */
    fun start(context: Context) {
        try {
            ContextCompat.startForegroundService(context, Intent(context, WebServerService::class.java))
        } catch (_: IllegalStateException) {
            publish(WebServerStatus.Failed(WebServerError.START_FAILED))
        } catch (_: SecurityException) {
            publish(WebServerStatus.Failed(WebServerError.START_FAILED))
        }
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, WebServerService::class.java))
    }

    fun clearFailure() {
        if (mutableStatus.value is WebServerStatus.Failed) publish(WebServerStatus.Stopped)
    }

    internal fun publish(status: WebServerStatus) {
        mutableStatus.value = status
    }
}
