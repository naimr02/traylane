package com.naimr02.traylane.web

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.naimr02.traylane.R
import com.naimr02.traylane.data.KanbanRepository
import com.naimr02.traylane.data.TraylaneDatabase
import com.naimr02.traylane.data.WebServerPreferences
import com.naimr02.traylane.data.WebServerSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.BindException
import java.net.InetAddress

private const val CHANNEL_ID = "web_access"
private const val NOTIFICATION_ID = 1
private const val STOPPED_NOTIFICATION_ID = 2
private const val ACTION_STOP = "com.naimr02.traylane.web.STOP"
private const val WIFI_WAIT_MILLIS = 3_000L
private const val WIFI_LOSS_GRACE_MILLIS = 10_000L

/** Keeps the server alive while the app is in the background. It is started only by the Start button. */
class WebServerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serveJob: Job? = null
    private var notificationText: String? = null

    @Volatile
    private var server: LanHttpServer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutDown(WebServerStatus.Stopped)
        } else if (enterForeground() && serveJob == null) {
            serveJob = scope.launch { serve() }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serveJob?.cancel()
        server?.close()
        scope.cancel()
        if (WebServerController.status.value is WebServerStatus.Running) {
            WebServerController.publish(WebServerStatus.Stopped)
        }
        super.onDestroy()
    }

    private suspend fun serve() {
        try {
            runServer()
        } catch (e: CancellationException) {
            throw e
        } catch (_: BindException) {
            finish(WebServerError.PORT_IN_USE)
        } catch (_: Exception) {
            finish(WebServerError.START_FAILED)
        }
    }

    private suspend fun runServer(): Unit = coroutineScope {
        val preferences = WebServerPreferences(applicationContext)
        val initial = preferences.load()

        var wifiFlow: StateFlow<List<WifiAddress>>? = null
        var wifi: WifiAddress? = null
        if (!initial.localhostOnly) {
            val flow = wifiAddresses(getSystemService(ConnectivityManager::class.java))
                .stateIn(this, SharingStarted.Eagerly, emptyList())
            wifiFlow = flow
            wifi = withTimeoutOrNull(WIFI_WAIT_MILLIS) { flow.first { it.isNotEmpty() } }?.firstOrNull()
            if (wifi == null) {
                finish(WebServerError.NO_WIFI)
                return@coroutineScope
            }
        }

        val port = initial.port
        val lanHost = wifi?.address?.hostAddress
        val hostname = MutableStateFlow<String?>(null)
        val clients = ClientTracker(SystemClock::elapsedRealtime)
        val router = createRouter(
            preferences = preferences,
            // The bound addresses decide whether the LAN rules apply, whatever the setting says later.
            settings = { preferences.load().copy(localhostOnly = initial.localhostOnly) },
            allowedHosts = {
                setOfNotNull(
                    lanHost?.let { "$it:$port" },
                    hostname.value?.let { "$it.local:$port" },
                    "127.0.0.1:$port",
                    "localhost:$port",
                )
            },
            clients = clients,
        )
        val subnet = wifi
        val httpServer = LanHttpServer(
            handler = router::handle,
            isPeerAllowed = { peer -> peer.isLoopbackAddress || subnet?.contains(peer) == true },
        )
        server = httpServer
        // Cancellation can land while the sockets are being bound, so closing cannot rely on onDestroy.
        try {
            val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
            httpServer.start(listOfNotNull(subnet?.address, loopback), port)

            val running = WebServerStatus.Running(
                lanUrl = lanHost?.let { "http://$it:$port" },
                localhostUrl = "http://127.0.0.1:$port",
                mdnsUrl = null,
                clientCount = 0,
            )
            withContext(Dispatchers.Main.immediate) {
                WebServerController.publish(running)
                notificationText = running.lanUrl ?: running.localhostUrl
                enterForeground()
            }

            launch(Dispatchers.Main.immediate) {
                combine(clients.count, hostname) { count, name ->
                    running.copy(clientCount = count, mdnsUrl = name?.let { "http://$it.local:$port" })
                }.collect(WebServerController::publish)
            }
            launch { finish(awaitAutoStop(clients, SystemClock::elapsedRealtime)) }

            val addresses = wifiFlow
            if (addresses != null && subnet != null) {
                launch {
                    addresses.hostnamesWhileOnWifi(subnet.address) { wifiNow ->
                        advertiseWebServer(applicationContext, wifiNow.network, port)
                    }.collect { hostname.value = it }
                }
                addresses.awaitLoss(subnet.address, WIFI_LOSS_GRACE_MILLIS)
                finish(WebServerError.WIFI_LOST)
            } else {
                awaitCancellation()
            }
        } finally {
            httpServer.close()
        }
    }

    private fun createRouter(
        preferences: WebServerPreferences,
        settings: () -> WebServerSettings,
        allowedHosts: () -> Set<String>,
        clients: ClientTracker,
    ): WebRouter {
        val repository = KanbanRepository(TraylaneDatabase.getInstance(applicationContext))
        return WebRouter(
            settings = settings,
            settingsChanges = preferences.changes,
            allowedHosts = allowedHosts,
            board = combine(repository.columns, repository.tasks, ::BoardSnapshot),
            editor = TaskEditor(repository),
            asset = ::readAsset,
            sessions = SessionStore(),
            rateLimiter = LoginRateLimiter(SystemClock::elapsedRealtime),
            clients = clients,
        )
    }

    private fun readAsset(path: String): ByteArray {
        val font = when (path) {
            "/fonts/display.ttf" -> R.font.bricolage_grotesque
            "/fonts/body.ttf" -> R.font.plus_jakarta_sans
            "/fonts/mono.ttf" -> R.font.jetbrains_mono
            else -> null
        }
        val stream = if (font != null) resources.openRawResource(font) else assets.open("web$path")
        return stream.use { it.readBytes() }
    }

    private suspend fun finish(error: WebServerError) = withContext(Dispatchers.Main.immediate) {
        shutDown(WebServerStatus.Failed(error))
    }

    private fun shutDown(status: WebServerStatus) {
        serveJob?.cancel()
        serveJob = null
        server?.close()
        server = null
        notificationText = null
        WebServerController.publish(status)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (status is WebServerStatus.Failed) notifyIfUnattended(status.error)
        stopSelf()
    }

    /** Explains a stop that can happen while nobody is looking at the app. */
    private fun notifyIfUnattended(error: WebServerError) {
        if (!error.isAutoStop && error != WebServerError.WIFI_LOST) return
        val text = getString(error.messageRes)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_web_access)
            .setContentTitle(getString(R.string.web_server_notification_stopped))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify(STOPPED_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notifications are off. The settings screen still shows the reason.
        }
    }

    private fun openAppIntent(): PendingIntent? =
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        }

    /** Posts or refreshes the ongoing notification. Returns false if Android refuses. */
    private fun enterForeground(): Boolean {
        val notifications = NotificationManagerCompat.from(this)
        notifications.cancel(STOPPED_NOTIFICATION_ID)
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(getString(R.string.web_server_notification_channel))
                .build(),
        )
        val stop = PendingIntent.getService(
            this,
            0,
            Intent(this, WebServerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_web_access)
            .setContentTitle(getString(R.string.web_server_notification_title))
            .setContentText(notificationText ?: getString(R.string.web_server_notification_starting))
            .setContentIntent(openAppIntent())
            .addAction(0, getString(R.string.web_server_stop), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        return try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
            true
        } catch (_: IllegalStateException) {
            shutDown(WebServerStatus.Failed(WebServerError.START_FAILED))
            false
        } catch (_: SecurityException) {
            shutDown(WebServerStatus.Failed(WebServerError.START_FAILED))
            false
        }
    }
}
