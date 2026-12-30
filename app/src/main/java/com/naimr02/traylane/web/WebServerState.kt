package com.naimr02.traylane.web

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.naimr02.traylane.R

/** Controls the web access entry point in Settings. */
const val WEB_ACCESS_ENABLED = true

enum class WebServerError(@param:StringRes val messageRes: Int) {
    LOCAL_NETWORK_DENIED(R.string.web_server_error_local_network),
    NO_WIFI(R.string.web_server_error_no_wifi),
    PORT_IN_USE(R.string.web_server_error_port_in_use),
    WIFI_LOST(R.string.web_server_error_wifi_lost),
    START_FAILED(R.string.web_server_error_start),
    IDLE(R.string.web_server_stopped_idle),
    SESSION_LIMIT(R.string.web_server_stopped_session_limit),
    ;

    /** The server ended as designed, so the reason is shown as information. */
    val isAutoStop: Boolean
        get() = this == IDLE || this == SESSION_LIMIT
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
