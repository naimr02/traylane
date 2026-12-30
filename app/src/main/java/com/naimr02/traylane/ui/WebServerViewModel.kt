package com.naimr02.traylane.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.naimr02.traylane.data.WebAccessMode
import com.naimr02.traylane.data.WebServerPreferences
import com.naimr02.traylane.data.WebServerSettings
import com.naimr02.traylane.data.generateWebPassword
import com.naimr02.traylane.data.isValidWebPassword
import com.naimr02.traylane.data.isValidWebServerPort
import com.naimr02.traylane.web.WebServerStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class WebServerViewModel(
    private val preferences: WebServerPreferences,
    val status: StateFlow<WebServerStatus> = MutableStateFlow(WebServerStatus.Stopped).asStateFlow(),
) : ViewModel() {

    private val _settings = MutableStateFlow(preferences.load())
    val settings: StateFlow<WebServerSettings> = _settings.asStateFlow()

    fun setPort(port: Int) {
        if (!isValidWebServerPort(port)) return
        preferences.setPort(port)
        _settings.update { it.copy(port = port) }
    }

    fun setLocalhostOnly(localhostOnly: Boolean) {
        preferences.setLocalhostOnly(localhostOnly)
        _settings.update { it.copy(localhostOnly = localhostOnly) }
    }

    fun setAuthEnabled(enabled: Boolean) {
        preferences.setAuthEnabled(enabled)
        _settings.update { it.copy(authEnabled = enabled) }
    }

    fun setPassword(password: String) {
        if (!isValidWebPassword(password)) return
        preferences.setPassword(password)
        _settings.update { it.copy(password = password) }
    }

    fun regeneratePassword(): String = generateWebPassword().also(::setPassword)

    fun setAccessMode(mode: WebAccessMode) {
        preferences.setAccessMode(mode)
        _settings.update { it.copy(accessMode = mode) }
    }

    companion object {
        fun provideFactory(
            preferences: WebServerPreferences,
            status: StateFlow<WebServerStatus>,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    WebServerViewModel(preferences, status) as T
            }
    }
}
