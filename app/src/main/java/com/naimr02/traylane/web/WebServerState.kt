package com.naimr02.traylane.web

import androidx.compose.runtime.Immutable

/** The web access screen has no entry point while this is false. */
const val WEB_ACCESS_ENABLED = false

sealed interface WebServerStatus {
    data object Stopped : WebServerStatus

    @Immutable
    data class Running(
        val lanUrl: String?,
        val localhostUrl: String,
        val mdnsUrl: String?,
        val clientCount: Int,
    ) : WebServerStatus
}
