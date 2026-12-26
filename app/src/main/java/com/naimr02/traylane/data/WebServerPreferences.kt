package com.naimr02.traylane.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import java.security.SecureRandom
import java.util.Random

enum class WebAccessMode {
    READ_ONLY,
    FULL_EDIT,
}

const val DEFAULT_WEB_SERVER_PORT = 8080
const val MIN_WEB_SERVER_PORT = 1024
const val MAX_WEB_SERVER_PORT = 65535
const val MIN_WEB_PASSWORD_LENGTH = 6
const val MAX_WEB_PASSWORD_LENGTH = 64
const val GENERATED_WEB_PASSWORD_LENGTH = 8

// Look-alike characters (0 and O, 1, l and I) are left out: the password is typed on another device.
const val WEB_PASSWORD_ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"

fun isValidWebServerPort(port: Int): Boolean = port in MIN_WEB_SERVER_PORT..MAX_WEB_SERVER_PORT

fun isValidWebPassword(password: String): Boolean =
    password.length in MIN_WEB_PASSWORD_LENGTH..MAX_WEB_PASSWORD_LENGTH

fun generateWebPassword(random: Random = SecureRandom()): String = buildString {
    repeat(GENERATED_WEB_PASSWORD_LENGTH) {
        append(WEB_PASSWORD_ALPHABET[random.nextInt(WEB_PASSWORD_ALPHABET.length)])
    }
}

@Immutable
data class WebServerSettings(
    val port: Int = DEFAULT_WEB_SERVER_PORT,
    val localhostOnly: Boolean = false,
    val authEnabled: Boolean = true,
    val password: String = "",
    val accessMode: WebAccessMode = WebAccessMode.READ_ONLY,
) {
    /** Editing needs a password, unless only this device can reach the server. */
    val isEditingAllowed: Boolean
        get() = authEnabled || localhostOnly

    val effectiveAccessMode: WebAccessMode
        get() = if (isEditingAllowed) accessMode else WebAccessMode.READ_ONLY
}

/**
 * The password is kept readable so the settings screen can reveal it. It stays in app-private
 * storage, which is excluded from backups.
 */
class WebServerPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "traylane_web_server_prefs",
        Context.MODE_PRIVATE,
    )

    /** The current settings, then every later change, whichever instance made it. */
    val changes: Flow<WebServerSettings> = callbackFlow {
        // awaitClose keeps the only strong reference that SharedPreferences needs.
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(load()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(load())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    fun load(): WebServerSettings {
        val rawMode = prefs.getString(KEY_ACCESS_MODE, null)
        return WebServerSettings(
            port = prefs.getInt(KEY_PORT, DEFAULT_WEB_SERVER_PORT)
                .takeIf(::isValidWebServerPort) ?: DEFAULT_WEB_SERVER_PORT,
            localhostOnly = prefs.getBoolean(KEY_LOCALHOST_ONLY, false),
            authEnabled = prefs.getBoolean(KEY_AUTH_ENABLED, true),
            password = getOrCreatePassword(),
            accessMode = WebAccessMode.entries.firstOrNull { it.name == rawMode }
                ?: WebAccessMode.READ_ONLY,
        )
    }

    fun setPort(port: Int) {
        if (isValidWebServerPort(port)) prefs.edit { putInt(KEY_PORT, port) }
    }

    fun setLocalhostOnly(localhostOnly: Boolean) {
        prefs.edit { putBoolean(KEY_LOCALHOST_ONLY, localhostOnly) }
    }

    fun setAuthEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AUTH_ENABLED, enabled) }
    }

    fun setPassword(password: String) {
        if (isValidWebPassword(password)) prefs.edit { putString(KEY_PASSWORD, password) }
    }

    fun setAccessMode(mode: WebAccessMode) {
        prefs.edit { putString(KEY_ACCESS_MODE, mode.name) }
    }

    private fun getOrCreatePassword(): String {
        prefs.getString(KEY_PASSWORD, null)?.takeIf(::isValidWebPassword)?.let { return it }
        return generateWebPassword().also(::setPassword)
    }

    private companion object {
        const val KEY_PORT = "port"
        const val KEY_LOCALHOST_ONLY = "localhost_only"
        const val KEY_AUTH_ENABLED = "auth_enabled"
        const val KEY_PASSWORD = "password"
        const val KEY_ACCESS_MODE = "access_mode"
    }
}
