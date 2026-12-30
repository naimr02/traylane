package com.naimr02.traylane

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.naimr02.traylane.data.KanbanColumnEntity
import com.naimr02.traylane.data.Priority
import com.naimr02.traylane.data.TaskEntity
import com.naimr02.traylane.ui.screens.webServerPermissions
import com.naimr02.traylane.web.BoardJson
import com.naimr02.traylane.web.WEB_STATIC_FILES
import com.naimr02.traylane.web.WifiAddress
import com.naimr02.traylane.web.awaitLoss
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.Inet4Address
import java.net.InetAddress

/** Covers the board JSON, the declared permissions, the Wi-Fi checks and the bundled web page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebBoardAndPlatformTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun address(value: String) = InetAddress.getByName(value) as Inet4Address

    @Test
    fun boardJson_listsActiveTasksInOrder() {
        val columns = listOf(
            KanbanColumnEntity(id = 2, title = "Done", position = 1, isDoneColumn = true),
            KanbanColumnEntity(id = 1, title = "To do \"now\"", position = 0, accentIndex = 4, wipLimit = 3),
        )
        val tasks = listOf(
            TaskEntity(id = 11, columnId = 1, title = "Second", position = 1),
            TaskEntity(
                id = 10,
                columnId = 1,
                title = "<b>First</b>",
                description = "line one\nline two",
                priority = Priority.URGENT,
                dueDateLabel = "Today",
                tagsCsv = "a, b",
                subtasksJson = "[{\"id\":\"s\",\"title\":\"step\",\"isDone\":true}]",
                effortPoints = 5,
                position = 0,
            ),
            TaskEntity(id = 12, columnId = 1, title = "Hidden", isArchived = true),
        )

        val json = JSONObject(BoardJson.encode(columns, tasks, authRequired = true, readOnly = false))

        assertFalse(json.getBoolean("readOnly"))
        assertTrue(json.getBoolean("authRequired"))
        val first = json.getJSONArray("columns").getJSONObject(0)
        assertEquals("To do \"now\"", first.getString("title"))
        assertEquals(4, first.getInt("accentIndex"))
        assertEquals(3, first.getInt("wipLimit"))
        val cards = first.getJSONArray("tasks")
        assertEquals(2, cards.length())
        val card = cards.getJSONObject(0)
        assertEquals("<b>First</b>", card.getString("title"))
        assertEquals("line one\nline two", card.getString("description"))
        assertEquals("URGENT", card.getString("priority"))
        assertEquals("Today", card.getString("dueDate"))
        assertEquals(2, card.getJSONArray("tags").length())
        assertTrue(card.getJSONArray("subtasks").getJSONObject(0).getBoolean("done"))
        assertEquals("s", card.getJSONArray("subtasks").getJSONObject(0).getString("id"))
        assertEquals(5, card.getInt("effort"))
        assertTrue(cards.getJSONObject(1).isNull("effort"))
        val done = json.getJSONArray("columns").getJSONObject(1)
        assertTrue(done.getBoolean("isDone"))
        assertTrue(done.isNull("wipLimit"))
    }

    @Test
    fun manifest_declaresOnlyTheWebAccessPermissions() {
        val declared = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()
            .filter { it.startsWith("android.permission.") }
            .map { it.removePrefix("android.permission.") }
            .toSet()

        assertEquals(
            setOf(
                "INTERNET",
                "ACCESS_NETWORK_STATE",
                "ACCESS_LOCAL_NETWORK",
                "CHANGE_WIFI_MULTICAST_STATE",
                "FOREGROUND_SERVICE",
                "FOREGROUND_SERVICE_CONNECTED_DEVICE",
                "POST_NOTIFICATIONS",
            ),
            declared,
        )
    }

    @Test
    fun runtimePermissions_followTheVersionAndConnectionSetting() {
        assertEquals(emptyList<String>(), webServerPermissions(32, localhostOnly = false))
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), webServerPermissions(36, localhostOnly = false))
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), webServerPermissions(37, localhostOnly = true))
        assertTrue(
            "android.permission.ACCESS_LOCAL_NETWORK" in webServerPermissions(37, localhostOnly = false),
        )
    }

    @Test
    fun wifiAddress_matchesOnlyItsOwnSubnet() {
        val wifi = WifiAddress(address("192.168.1.20"), 24)

        assertTrue(wifi.contains(address("192.168.1.254")))
        assertFalse(wifi.contains(address("192.168.2.1")))
        assertFalse(wifi.contains(InetAddress.getByName("::1")))
        assertFalse(WifiAddress(address("192.168.1.20"), 0).contains(address("8.8.8.8")))
    }

    @Test
    fun awaitLoss_returnsOnlyAfterTheAddressStaysGone() = runBlocking {
        val wifi = WifiAddress(address("192.168.1.20"), 24)
        val addresses = MutableStateFlow(listOf(wifi))
        var lost = false
        val waiting = launch {
            addresses.awaitLoss(wifi.address, graceMillis = 300)
            lost = true
        }

        addresses.value = emptyList()
        delay(50)
        addresses.value = listOf(wifi)
        assertNull(withTimeoutOrNull(500) { waiting.join() })
        assertFalse(lost)

        addresses.value = listOf(WifiAddress(address("10.0.0.5"), 24))
        withTimeout(5_000) { waiting.join() }
        assertTrue(lost)
    }

    @Test
    fun webPage_isBundledAndLoadsNothingFromOutside() {
        val bundled = listOf("index.html", "login.html", "app.css", "app.js").map { name ->
            context.assets.open("web/$name").use { it.readBytes().toString(Charsets.UTF_8) }
        }

        bundled.forEach { text ->
            assertFalse(text.contains("https://"))
            assertFalse(text.contains("http://"))
            assertFalse(text.contains("innerHTML"))
        }
        assertEquals(5, WEB_STATIC_FILES.size)
    }

    @Test
    fun webColors_matchTheAppTheme() {
        val kotlin = File("src/main/java/com/naimr02/traylane/ui/theme/Color.kt").readText()
        val css = File("src/main/assets/web/app.css").readText()
        val declaration = Regex("--([a-z-]+): (#[0-9A-F]{6});")

        fun block(selector: String) = css.substringAfter("$selector {").substringBefore("}")

        fun expressive(name: String) =
            kotlin.substringAfter("val $name = ExpressiveColors(").substringBefore("confettiColors")

        listOf(
            Triple(":root", "light", "LightExpressiveColors"),
            Triple(":root[data-theme=\"dark\"]", "dark", "DarkExpressiveColors"),
        ).forEach { (selector, scheme, expressiveName) ->
            val colors = declaration.findAll(block(selector)).toList()
            assertTrue(colors.size > 40)
            colors.forEach { match ->
                val (cssName, value) = match.destructured
                val name = cssName.split('-').mapIndexed { index, part ->
                    if (index == 0) part else part.replaceFirstChar { it.uppercase() }
                }.joinToString("")
                val argb = "Color(0xFF${value.removePrefix("#")})"
                val inScheme = kotlin.contains("val md_theme_${scheme}_$name = $argb")
                val inExpressive = Regex("\\b$name = ${Regex.escape(argb)}")
                    .containsMatchIn(expressive(expressiveName))
                assertTrue("$scheme --$cssName is $value", inScheme || inExpressive)
            }
        }
    }
}
