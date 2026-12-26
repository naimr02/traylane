package com.naimr02.traylane.web

import androidx.compose.runtime.Immutable

/** Controls the web access entry point in Settings. */
const val WEB_ACCESS_ENABLED = true

enum class WebServerError {
    LOCAL_NETWORK_DENIED,
    NO_WIFI,
    PORT_IN_USE,
    WIFI_LOST,
    START_FAILED,
}

sealed interface WebServerStatus {
    data object Stopped : WebServerStatus

    /** Not running, with the reason the last run ended or never began. */
    data class Failed(val error: WebServerError) : WebServerStatus

    @Immutable
    data class Running(
        val lanUrl: String?,
        val localhostUrl: String,
        val mdnsUrl: String?,
        val clientCount: Int,
    ) : WebServerStatus
}
