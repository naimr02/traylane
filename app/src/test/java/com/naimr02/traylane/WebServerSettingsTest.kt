package com.naimr02.traylane

import android.content.Context
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.naimr02.traylane.data.DEFAULT_WEB_SERVER_PORT
import com.naimr02.traylane.data.GENERATED_WEB_PASSWORD_LENGTH
import com.naimr02.traylane.data.WEB_PASSWORD_ALPHABET
import com.naimr02.traylane.data.WebAccessMode
import com.naimr02.traylane.data.WebServerPreferences
import com.naimr02.traylane.data.WebServerSettings
import com.naimr02.traylane.data.generateWebPassword
import com.naimr02.traylane.data.isValidWebServerPort
import com.naimr02.traylane.ui.WebServerViewModel
import com.naimr02.traylane.ui.components.PortInputTransformation
import com.naimr02.traylane.ui.screens.WebServerScreen
import com.naimr02.traylane.ui.theme.TraylaneTheme
import com.naimr02.traylane.web.WebServerError
import com.naimr02.traylane.web.WebServerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Covers the web access preferences, input rules and settings screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h2000dp")
class WebServerSettingsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private class Recorder {
        var starts = 0
        var stops = 0
        val ports = mutableListOf<Int>()
        val passwords = mutableListOf<String>()
        val modes = mutableListOf<WebAccessMode>()
    }

    private fun setScreen(
        recorder: Recorder,
        settings: WebServerSettings = WebServerSettings(password = "abcdefgh"),
        status: WebServerStatus = WebServerStatus.Stopped,
        registry: SaveableStateRegistry? = null,
    ) {
        composeRule.setContent {
            val content = @androidx.compose.runtime.Composable {
                TraylaneTheme(darkTheme = false, dynamicColor = false) {
                    WebServerScreen(
                        settings = settings,
                        status = status,
                        onPortChange = { recorder.ports += it },
                        onLocalhostOnlyChange = {},
                        onAuthEnabledChange = {},
                        onPasswordChange = { recorder.passwords += it },
                        onRegeneratePassword = { "regenerated" },
                        onAccessModeChange = { recorder.modes += it },
                        onStart = { recorder.starts++ },
                        onStop = { recorder.stops++ },
                        onNavigateBack = {},
                    )
                }
            }
            if (registry == null) {
                content()
            } else {
                CompositionLocalProvider(LocalSaveableStateRegistry provides registry) { content() }
            }
        }
    }

    @Test
    fun portRange_acceptsOnlyUnprivilegedPorts() {
        assertFalse(isValidWebServerPort(1023))
        assertTrue(isValidWebServerPort(1024))
        assertTrue(isValidWebServerPort(65535))
        assertFalse(isValidWebServerPort(65536))
    }

    @Test
    fun portTransformation_keepsAtMostFiveDigits() {
        lateinit var state: TextFieldState
        composeRule.setContent {
            state = rememberTextFieldState()
            BasicTextField(
                state = state,
                inputTransformation = PortInputTransformation,
                modifier = Modifier.testTag("port_probe"),
            )
        }

        composeRule.onNodeWithTag("port_probe").performTextInput("8a0 8-0123")
        composeRule.runOnIdle { assertEquals("80801", state.text.toString()) }
    }

    @Test
    fun generatedPasswords_useTheUnambiguousAlphabet() {
        val first = generateWebPassword()
        assertEquals(GENERATED_WEB_PASSWORD_LENGTH, first.length)
        assertTrue(first.all { it in WEB_PASSWORD_ALPHABET })
        assertNotEquals(first, generateWebPassword())
    }

    @Test
    fun preferences_startSafeAndKeepTheGeneratedPassword() {
        val settings = WebServerPreferences(context).load()

        assertEquals(DEFAULT_WEB_SERVER_PORT, settings.port)
        assertFalse(settings.localhostOnly)
        assertTrue(settings.authEnabled)
        assertEquals(WebAccessMode.READ_ONLY, settings.accessMode)
        assertEquals(GENERATED_WEB_PASSWORD_LENGTH, settings.password.length)
        assertEquals(settings.password, WebServerPreferences(context).load().password)
    }

    @Test
    fun viewModel_persistsValidValuesOnly() {
        val viewModel = WebServerViewModel(WebServerPreferences(context))
        val original = viewModel.settings.value.password

        viewModel.setPort(80)
        viewModel.setPassword("abc")
        assertEquals(DEFAULT_WEB_SERVER_PORT, viewModel.settings.value.port)
        assertEquals(original, viewModel.settings.value.password)

        viewModel.setPort(9000)
        val regenerated = viewModel.regeneratePassword()
        val reloaded = WebServerPreferences(context).load()
        assertEquals(9000, reloaded.port)
        assertEquals(regenerated, reloaded.password)
    }

    @Test
    fun editing_requiresAPasswordOutsideLocalhost() {
        val open = WebServerSettings(authEnabled = false, accessMode = WebAccessMode.FULL_EDIT)

        assertEquals(WebAccessMode.READ_ONLY, open.effectiveAccessMode)
        assertEquals(WebAccessMode.FULL_EDIT, open.copy(localhostOnly = true).effectiveAccessMode)
        assertEquals(WebAccessMode.FULL_EDIT, open.copy(authEnabled = true).effectiveAccessMode)
    }

    @Test
    fun screen_blocksFullEditWithoutAPasswordOnWifi() {
        val recorder = Recorder()
        setScreen(recorder, WebServerSettings(authEnabled = false, accessMode = WebAccessMode.FULL_EDIT))

        composeRule.onNodeWithTag("web_server_access_0").assertIsSelected()
        composeRule.onNodeWithTag("web_server_access_1").performClick()

        composeRule.runOnIdle { assertTrue(recorder.modes.isEmpty()) }
    }

    @Test
    fun screen_doesNotStartWithAnOutOfRangePort() {
        val recorder = Recorder()
        setScreen(recorder)

        composeRule.onNodeWithTag("web_server_port_field").performTextReplacement("80")
        composeRule.onNodeWithTag("web_server_fab").performClick()
        composeRule.runOnIdle { assertEquals(0, recorder.starts) }

        composeRule.onNodeWithTag("web_server_port_field").performTextReplacement("8081")
        composeRule.onNodeWithTag("web_server_fab").performClick()
        composeRule.runOnIdle {
            assertEquals(1, recorder.starts)
            assertEquals(8081, recorder.ports.last())
        }
    }

    @Test
    fun screen_locksConnectionSettingsWhileRunning() {
        val recorder = Recorder()
        setScreen(
            recorder,
            status = WebServerStatus.Running(
                lanUrl = "http://192.168.1.5:8080",
                localhostUrl = "http://127.0.0.1:8080",
                mdnsUrl = null,
                clientCount = 1,
            ),
        )

        composeRule.onNodeWithTag("web_server_port_field").assertIsNotEnabled()
        composeRule.onNodeWithTag("web_server_localhost_switch").assertIsNotEnabled()
        composeRule.onNodeWithTag("web_server_address_lan").assertExists()
        composeRule.onNodeWithTag("web_server_address_mdns").assertDoesNotExist()
        composeRule.onNodeWithTag("web_server_fab").performClick()

        composeRule.runOnIdle { assertEquals(1, recorder.stops) }
    }

    @Test
    fun screen_showsTheWifiAddressAsAQrCode() {
        setScreen(
            Recorder(),
            status = WebServerStatus.Running(
                lanUrl = "http://192.168.1.5:8080",
                localhostUrl = "http://127.0.0.1:8080",
                mdnsUrl = "http://android_1a2b.local:8080",
                clientCount = 0,
            ),
        )
        composeRule.onNodeWithTag("web_server_address_mdns").assertExists()
        composeRule.onNodeWithTag("web_server_address_localhost_qr").assertDoesNotExist()
        composeRule.onNodeWithTag("web_server_qr_code").assertDoesNotExist()

        composeRule.onNodeWithTag("web_server_address_lan_qr").performClick()

        composeRule
            .onNodeWithContentDescription(context.getString(R.string.web_server_cd_qr, "http://192.168.1.5:8080"))
            .assertExists()
    }

    @Test
    fun screen_explainsAnAutomaticStop() {
        setScreen(Recorder(), status = WebServerStatus.Failed(WebServerError.IDLE))

        composeRule.onNodeWithTag("web_server_error")
            .assertTextEquals(context.getString(R.string.web_server_stopped_idle))
    }

    @Test
    fun screen_neverWritesThePasswordIntoSavedState() {
        val registry = SaveableStateRegistry(restoredValues = null, canBeSaved = { true })
        val recorder = Recorder()
        setScreen(recorder, registry = registry)

        composeRule.onNodeWithTag("web_server_password_field").performTextReplacement("hunter2secret")

        composeRule.runOnIdle {
            assertEquals("hunter2secret", recorder.passwords.last())
            // The registry's own map prints only an identity hash, so copy it to print the values.
            val saved = registry.performSave().toMap().toString()
            // The port draft is saved, which shows the field contents are visible in this string.
            assertTrue(saved.contains(DEFAULT_WEB_SERVER_PORT.toString()))
            assertFalse(saved.contains("hunter2secret"))
        }
    }

    @Test
    fun screen_regeneratesThePasswordInPlace() {
        val recorder = Recorder()
        setScreen(recorder)

        composeRule.onNodeWithTag("web_server_regenerate_password").performClick()

        composeRule.runOnIdle { assertEquals("regenerated", recorder.passwords.last()) }
    }
}
