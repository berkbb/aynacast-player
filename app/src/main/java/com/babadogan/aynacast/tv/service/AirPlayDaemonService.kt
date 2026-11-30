package com.babadogan.aynacast.tv.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.babadogan.aynacast.tv.R
import com.babadogan.aynacast.tv.engine.AirPlayAudioFormat
import com.babadogan.aynacast.tv.engine.AirPlayFeatures
import com.babadogan.aynacast.tv.engine.AirPlayNativeBridge
import com.babadogan.aynacast.tv.engine.AirPortRsa
import com.babadogan.aynacast.tv.engine.AudioPlaybackEngine
import com.babadogan.aynacast.tv.engine.AvSync
import com.babadogan.aynacast.tv.engine.VideoDecoderEngine
import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.pairing.ClassicDigest
import com.babadogan.aynacast.tv.pairing.PinPairingManager
import com.babadogan.aynacast.tv.session.AirPlaySessionManager
import com.babadogan.aynacast.tv.pairing.ServerIdentityStore
import com.babadogan.aynacast.tv.session.NowPlaying
import com.babadogan.aynacast.tv.session.ScreenTransitions
import com.babadogan.aynacast.tv.session.VideoCastSession
import com.babadogan.aynacast.tv.settings.AppSettingsRepository
import com.babadogan.aynacast.tv.ui.AirPlayPlayerActivity
import com.babadogan.aynacast.tv.ui.AirPlaySettingsActivity
import com.babadogan.aynacast.tv.ui.NowPlayingActivity
import com.babadogan.aynacast.tv.ui.PinCodeActivity
import com.babadogan.aynacast.tv.ui.VideoCastActivity
import com.babadogan.aynacast.tv.ui.localization.AirPlayStrings
import com.babadogan.aynacast.tv.util.DeviceIdentityHelper
import com.babadogan.aynacast.tv.util.DisplayHelper
import com.babadogan.aynacast.tv.util.DnsTxtRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.net.Inet4Address
import java.net.NetworkInterface

class AirPlayDaemonService : Service(), AirPlayNativeBridge.AirPlayNativeListener {

    companion object {
        private const val TAG = "AirPlayDaemonService"
        private const val NOTIFICATION_CHANNEL_ID = "airplay_daemon_channel"
        private const val STREAM_CHANNEL_ID = "airplay_stream_channel"
        private const val NOTIFICATION_ID = 1001
        private const val STREAM_NOTIFICATION_ID = 1002
        const val PIN_NOTIFICATION_ID = 1003
        // ~10 s of the PIN on screen (Android queues at most 5 toasts per app).
        private const val PIN_TOAST_REPEATS = 3
        const val VIDEO_CAST_NOTIFICATION_ID = 1004
        private const val ACTION_STOP_STREAMING = "com.babadogan.aynacast.tv.action.STOP_STREAMING"

        /** "Stop streaming" on the TV: disconnects the current sender (mirroring, audio or a cast). */
        fun stopStreaming(context: Context) {
            context.startService(Intent(context, AirPlayDaemonService::class.java).setAction(ACTION_STOP_STREAMING))
        }

        fun settingsActivityIntent(context: Context): Intent =
            Intent(context, AirPlaySettingsActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        private const val RTSP_PORT = 7000
        private const val AUDIO_FLOW_CHECK_MS = 500L
        private const val NETWORK_REFRESH_DELAY_MS = 2_000L
        private const val DISCOVERY_REFRESH_MS = 60_000L
        private const val UNREGISTER_TIMEOUT_MS = 1_500L
        private const val START_RETRY_DELAY_MS = 5_000L
        private const val MAX_START_RETRIES = 5
        private const val MAX_ARTWORK_PX = 1024
        // A paired Mac answers the classic AirPlay challenge at once with the password it saved;
        // when no answer comes in this time it is asking its user, who needs a code on screen.
        private const val CLASSIC_PASSWORD_WAIT_MS = 3_000L

        /** Removes the "tap to open mirroring" notification once the player is visible. */
        fun cancelStreamNotification(context: Context) = cancelScreenNotification(context, STREAM_NOTIFICATION_ID)

        /** Removes a "tap to open" fallback notification (see launchScreen) once it is obsolete. */
        fun cancelScreenNotification(context: Context, id: Int) {
            context.getSystemService(NotificationManager::class.java)?.cancel(id)
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var multicastLock: WifiManager.MulticastLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var nsdPublisher: NsdPublisher? = null
    private var mediaSession: AirPlayMediaSession? = null
    @Volatile private var dacpRemote: DacpRemote? = null
    private var audioFlowJob: Job? = null

    private data class AirPlayMediaInputs(
        val isStreaming: Boolean,
        val isVideoActive: Boolean,
        val isAudioActive: Boolean,
        val nowPlaying: NowPlaying,
        val clientName: String,
        val isAudioFlowing: Boolean = false
    )

    private var serverStarted = false
    private var startRetries = 0
    private var deviceName = ""
    private var macAddress = ""
    private var publishedAddresses: Set<String> = emptySet()
    // The Now Playing screen pops up once per audio-only session (Back then keeps it closed).
    @Volatile private var nowPlayingShownForSession = false

    private val startRetryRunnable = Runnable { startAirPlayServer() }
    private val networkRefreshRunnable = Runnable { refreshNsdIfNetworkChanged() }
    private val discoveryRefreshRunnable = Runnable { refreshDiscovery() }
    private val classicCodeRunnable = Runnable { if (!PinPairingManager.isPairing()) onPinStart() }

    private val language: AppLanguage
        get() = AppSettingsRepository.getInstance(this).settings.value.language

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "AirPlay Daemon Service creating.")
        AudioPlaybackEngine.init(this)
        PinPairingManager.init(this)
        acquireNetworkLocks()
        createNotificationChannels()

        // On-screen PIN pairing (UxPlay "-pin"): native gate + mDNS "pw"/"sf" flags.
        AppSettingsRepository.getInstance(this).settings
            .map { it.pinRequired }
            .distinctUntilChanged()
            .drop(1)
            .onEach { applyPinSettings(republish = true) }
            .launchIn(serviceScope)
        PinPairingManager.pairedDevices
            .drop(1)
            .onEach { applyPinSettings(republish = false) }
            .launchIn(serviceScope)
        // A code or a cast that is over must not be offered from the notification shade anymore.
        PinPairingManager.pinCode
            .onEach { if (it == null) cancelScreenNotification(this, PIN_NOTIFICATION_ID) }
            .launchIn(serviceScope)
        VideoCastSession.media
            .onEach { if (it == null) cancelScreenNotification(this, VIDEO_CAST_NOTIFICATION_ID) }
            .launchIn(serviceScope)

        // Video casting player state answers /playback-info and tells the sender when playback ends.
        VideoCastSession.playback
            .onEach { info ->
                if (!serverStarted) return@onEach
                AirPlayNativeBridge.setVideoCastPlayback(
                    state = when (info.state) {
                        VideoCastSession.State.STOPPED -> 0
                        VideoCastSession.State.LOADING -> 1
                        VideoCastSession.State.PLAYING -> 2
                        VideoCastSession.State.PAUSED -> 3
                    },
                    durationSeconds = info.durationSec,
                    positionSeconds = info.positionSec,
                    bufferedSeconds = info.bufferedSec,
                    rate = info.rate,
                    readyToPlay = info.readyToPlay
                )
            }
            .launchIn(serviceScope)

        // Re-announcement for TVs whose Wi-Fi drops incoming multicast (see refreshDiscovery).
        AppSettingsRepository.getInstance(this).settings
            .map { it.discoveryRefresh }
            .distinctUntilChanged()
            .onEach { enabled ->
                mainHandler.removeCallbacks(discoveryRefreshRunnable)
                if (enabled) mainHandler.postDelayed(discoveryRefreshRunnable, DISCOVERY_REFRESH_MS)
            }
            .launchIn(serviceScope)

        // UxPlay "-vsync" equivalent, chosen in the settings screen.
        AppSettingsRepository.getInstance(this).settings
            .map { it.avSyncEnabled }
            .distinctUntilChanged()
            .onEach { enabled ->
                AvSync.enabled = enabled
                AudioPlaybackEngine.onSyncModeChanged()
                Log.i(TAG, "Timestamp audio/video sync ${if (enabled) "enabled" else "disabled (lowest latency)"}")
            }
            .launchIn(serviceScope)

        // Keep notification texts in the language chosen in the app.
        AppSettingsRepository.getInstance(this).settings
            .map { it.language }
            .distinctUntilChanged()
            .drop(1)
            .onEach {
                createNotificationChannels()
                getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildForegroundNotification())
            }
            .launchIn(serviceScope)

        val remote = DacpRemote(this).also { dacpRemote = it }
        mediaSession = AirPlayMediaSession(this, remote::send)
        val airPlayInputs = combine(
            AirPlaySessionManager.isStreaming,
            AirPlaySessionManager.isVideoActive,
            AirPlaySessionManager.isAudioActive,
            AirPlaySessionManager.nowPlaying,
            AirPlaySessionManager.clientMetadata
        ) { streaming, video, audio, np, client ->
            AirPlayMediaInputs(streaming, video, audio, np, client.deviceName)
        }.combine(AirPlaySessionManager.isAudioFlowing) { inputs, flowing -> inputs.copy(isAudioFlowing = flowing) }
            // A sender that closed its audio stream on pause: its track stays in the media session
            .combine(AirPlaySessionManager.pausedTrack) { inputs, paused ->
                // While nothing plays, the kept track (with its place) stands for the session,
                // unless the sender has named another track meanwhile
                val current = inputs.nowPlaying
                val keep = paused != null && !inputs.isAudioFlowing && (!current.hasContent || current.title == paused.title)
                if (keep) inputs.copy(nowPlaying = paused!!) else inputs
            }
        // The sender is looked for, and can be controlled, only in an audio-only session
        combine(AirPlaySessionManager.isStreaming, AirPlaySessionManager.isVideoActive) { streaming, video -> streaming && !video }
            .distinctUntilChanged()
            .onEach { remote.setNeeded(it) }
            .launchIn(serviceScope)
        // A paused sender keeps its stream and stops sending: noticed by the packets, a few times a second
        AirPlaySessionManager.isStreaming
            .onEach { streaming ->
                audioFlowJob?.cancel()
                audioFlowJob = if (!streaming) null else serviceScope.launch {
                    while (true) {
                        delay(AUDIO_FLOW_CHECK_MS)
                        AirPlaySessionManager.refreshAudioFlowing()
                    }
                }
            }
            .launchIn(serviceScope)
        combine(
            airPlayInputs,
            VideoCastSession.media,
            VideoCastSession.playback,
            AppSettingsRepository.getInstance(this).settings.map { it.language }.distinctUntilChanged(),
            remote.control
        ) { ap, castMedia, castPlayback, lang, remoteControl ->
            resolveMediaSessionSnapshot(
                isStreaming = ap.isStreaming,
                isVideoActive = ap.isVideoActive,
                isAudioActive = ap.isAudioActive,
                nowPlaying = ap.nowPlaying,
                clientName = ap.clientName,
                castMediaActive = castMedia != null,
                castPlayback = castPlayback,
                language = lang,
                remoteControl = remoteControl,
                isAudioFlowing = ap.isAudioFlowing
            ) to if (castMedia == null) ap.nowPlaying.artwork else null
        }
            .distinctUntilChanged()
            .onEach { (snapshot, artwork) -> mediaSession?.update(snapshot, artwork) }
            .launchIn(serviceScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Every startForegroundService() call must be answered with startForeground().
        enterForeground()
        if (intent?.action == ACTION_STOP_STREAMING) {
            Log.i(TAG, "Streaming stopped on the TV")
            // A cast ends through its player, which tells the sender and closes the connections.
            VideoCastSession.stop()
            // Session teardown joins the audio thread; keep it off the main thread.
            if (serverStarted) Thread({ AirPlayNativeBridge.disconnectSender() }, "AirPlay-Disconnect").start()
            return START_STICKY
        }
        if (!serverStarted) {
            mainHandler.removeCallbacks(startRetryRunnable)
            startRetries = 0
            startAirPlayServer()
        }
        return START_STICKY
    }

    private fun enterForeground() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    buildForegroundNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, buildForegroundNotification())
            }
        } catch (e: Exception) {
            // Android 12+ can refuse foreground promotion when restarted from the background.
            Log.e(TAG, "Could not enter foreground state; continuing as a background service", e)
        }
    }

    private fun startAirPlayServer() {
        if (serverStarted) return
        if (!AirPlayNativeBridge.isLoaded) {
            Log.e(TAG, "Native AirPlay core unavailable; receiver cannot start.")
            AirPlaySessionManager.notifyServiceRunning(false)
            return
        }

        deviceName = DeviceIdentityHelper.getAirPlayDeviceName(this)
        macAddress = DeviceIdentityHelper.getDeviceMacAddress(this)

        // Dynamically detect TV's physical display resolution
        val displayInfo = DisplayHelper.getTvDisplayInfo(this)
        Log.i(TAG, "Detected TV display: ${displayInfo.width}x${displayInfo.height} @ ${displayInfo.refreshRate} fps")

        // Same Ed25519 identity on every start, so PIN-paired senders stay paired.
        AirPlayNativeBridge.setIdentitySeed(ServerIdentityStore.seed(this))

        // Start C++ RTSP core server with dynamic device identity
        if (!AirPlayNativeBridge.initNativeServer(RTSP_PORT, deviceName, macAddress, this)) {
            AirPlaySessionManager.notifyServiceRunning(false)
            if (startRetries++ < MAX_START_RETRIES) {
                Log.w(TAG, "AirPlay server failed to start (port $RTSP_PORT busy?); retry $startRetries/$MAX_START_RETRIES")
                mainHandler.postDelayed(startRetryRunnable, START_RETRY_DELAY_MS)
            } else {
                Log.e(TAG, "AirPlay server could not be started; giving up until the service restarts.")
            }
            return
        }
        serverStarted = true

        // Cap AirPlay mirroring display negotiation to 1080p (1920x1080 @ 60fps).
        // Sending 4K forces the sender into 3616x2032 @ 75fps, exceeding the TV's AVC decoder hardware limits.
        val airPlayWidth = minOf(displayInfo.width, 1920)
        val airPlayHeight = minOf(displayInfo.height, 1080)
        val airPlayFps = 60.0f
        AirPlayNativeBridge.setDisplayResolution(airPlayWidth, airPlayHeight, airPlayFps)
        applyPinSettings(republish = false)
        AirPlaySessionManager.setDisplayResolution(airPlayWidth, airPlayHeight, airPlayFps.toInt())
        AirPlaySessionManager.notifyServiceRunning(true)
        getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildForegroundNotification())

        // Advertise only after the server runs, so the mDNS "pk" matches the server's identity key.
        val nsdManager = getSystemService(Context.NSD_SERVICE) as? NsdManager
        if (nsdManager != null) {
            nsdPublisher = NsdPublisher(nsdManager)
            publishedAddresses = currentLocalAddresses()
            nsdPublisher?.publish(buildServiceInfos())
        } else {
            Log.e(TAG, "NsdManager unavailable; the receiver will not be discoverable.")
        }
        // The same TXT records answer GET /info "txtAirPlay" / "txtRAOP" queries.
        publishTxtRecords()
        startNetworkMonitoring()
    }

    /** Pushes the PIN requirement and paired devices to the native server (main thread only). */
    private fun applyPinSettings(republish: Boolean) {
        if (!serverStarted) return
        AirPlayNativeBridge.setPinRequired(pinRequired)
        AirPlayNativeBridge.setPairedClients(PinPairingManager.pairedDevices.value.toTypedArray())
        if (republish) {
            nsdPublisher?.publish(buildServiceInfos())
            publishTxtRecords()
        }
    }

    private val pinRequired: Boolean
        get() = AppSettingsRepository.getInstance(this).settings.value.pinRequired

    private fun publishTxtRecords() {
        val services = buildServiceInfos()
        AirPlayNativeBridge.setTxtRecords(
            DnsTxtRecord.encode(services[0].attributes),
            DnsTxtRecord.encode(services[1].attributes)
        )
    }

    private fun startNetworkMonitoring() {
        if (networkCallback != null) return
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        // AirPlay only needs the LAN, so do not require internet access.
        val request = NetworkRequest.Builder()
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = scheduleNsdRefresh()
            override fun onLost(network: Network) = scheduleNsdRefresh()
            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) = scheduleNsdRefresh()
        }

        try {
            connectivityManager?.registerNetworkCallback(request, callback)
            networkCallback = callback
        } catch (e: Exception) {
            Log.w(TAG, "Network callback registration failed", e)
        }
    }

    /** Network callbacks arrive on a binder thread and in bursts; coalesce them on the main thread. */
    private fun scheduleNsdRefresh() {
        mainHandler.removeCallbacks(networkRefreshRunnable)
        mainHandler.postDelayed(networkRefreshRunnable, NETWORK_REFRESH_DELAY_MS)
    }

    /**
     * Some TVs (an Arçelik / MStar M7322 on Android 11) never receive multicast on Wi-Fi: mdnsd sends
     * the announcements made at registration but cannot answer queries, so a phone that rejoins the
     * network (and asks) does not find the TV. Re-registering announces it again; Apple devices cache
     * announcements they did not ask for. Skipped while a sender is connected: it already knows the
     * TV, and the re-registration's goodbye would only flicker its list.
     */
    private fun refreshDiscovery() {
        mainHandler.removeCallbacks(discoveryRefreshRunnable)
        if (!AppSettingsRepository.getInstance(this).settings.value.discoveryRefresh) return
        mainHandler.postDelayed(discoveryRefreshRunnable, DISCOVERY_REFRESH_MS)
        val publisher = nsdPublisher ?: return
        if (AirPlaySessionManager.isStreaming.value || VideoCastSession.media.value != null) return
        if (publishedAddresses.isEmpty()) return
        Log.i(TAG, "Re-announcing the receiver over mDNS (visibility refresh)")
        publisher.publish(buildServiceInfos())
    }

    private fun refreshNsdIfNetworkChanged() {
        val publisher = nsdPublisher ?: return
        val addresses = currentLocalAddresses()
        if (addresses == publishedAddresses) return
        Log.i(TAG, "Local addresses changed ($publishedAddresses -> $addresses); refreshing mDNS registration.")
        publishedAddresses = addresses
        if (addresses.isNotEmpty()) {
            publisher.publish(buildServiceInfos())
        }
    }

    private fun currentLocalAddresses(): Set<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }
            .toSet()
    }.getOrDefault(emptySet())

    private fun acquireNetworkLocks() {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wifiManager?.let {
            multicastLock = it.createMulticastLock("AirPlayMulticastLock").apply {
                setReferenceCounted(false)
                acquire()
            }
            val wifiMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = it.createWifiLock(wifiMode, "AirPlayWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun buildServiceInfos(): List<NsdServiceInfo> {
        val raopPrefix = DeviceIdentityHelper.getRaopMacPrefix(macAddress)
        val pkHex = runCatching { AirPlayNativeBridge.getPublicKeyHex() }
            .getOrDefault("b07727d6f6cd6e08b58ede525ec3cdeaa252ad9f683feb212ef8a205246554e7")

        Log.i(TAG, "Broadcasting AirPlay device name: '$deviceName', Device ID: '$macAddress', PK: '$pkHex'")

        // 1. _airplay._tcp
        val airplayServiceInfo = NsdServiceInfo().apply {
            serviceName = deviceName
            serviceType = "_airplay._tcp"
            port = RTSP_PORT
            setAttribute("model", "AppleTV5,3")
            setAttribute("features", AirPlayFeatures.txtValue())
            setAttribute("srcvers", "220.68")
            setAttribute("deviceid", macAddress)
            setAttribute("flags", "0x4")
            setAttribute("vv", "2")
            setAttribute("pk", pkHex)
            setAttribute("pi", "2e388006-13ba-4041-9a67-25dd4a43d536")
            if (pinRequired) setAttribute("pw", "true")
        }

        // 2. _raop._tcp
        val raopServiceInfo = NsdServiceInfo().apply {
            serviceName = "$raopPrefix@$deviceName"
            serviceType = "_raop._tcp"
            port = RTSP_PORT
            setAttribute("ch", "2")
            setAttribute("cn", "0,1,2,3")
            setAttribute("da", "true")
            setAttribute("et", "0,3,5")
            setAttribute("md", "0,1,2")
            setAttribute("pw", if (pinRequired) "true" else "false")
            // UxPlay: sf bit 3 (0x08) means "PIN required".
            if (pinRequired) setAttribute("sf", "0x8c")
            setAttribute("sr", "44100")
            setAttribute("ss", "16")
            setAttribute("tp", "UDP")
            setAttribute("vn", "65537")
            setAttribute("vs", "220.68")
            setAttribute("am", "AppleTV5,3")
            setAttribute("sv", "false")
            setAttribute("pk", pkHex) // Advertised by RPiPlay/UxPlay as well
        }
        // 3. Classic AirPlay speaker for the macOS Music app: with the records above it only offers
        // FairPlay version 2, which cannot be implemented; to a classic-only speaker it offers RSA
        // (AirPortRsa). Its own MAC keeps macOS from merging it into the receiver above.
        val classicServiceInfo = NsdServiceInfo().apply {
            serviceName = "${DeviceIdentityHelper.getClassicRaopMacPrefix(macAddress)}@$deviceName (Mac)"
            serviceType = "_raop._tcp"
            port = RTSP_PORT
            setAttribute("txtvers", "1")
            setAttribute("ch", "2")
            setAttribute("cn", "0,1")
            setAttribute("et", "0,1")
            setAttribute("ek", "1")
            setAttribute("sv", "false")
            setAttribute("da", "true")
            setAttribute("sr", "44100")
            setAttribute("ss", "16")
            setAttribute("pw", if (pinRequired) "true" else "false")
            setAttribute("vn", "3")
            setAttribute("tp", "UDP")
            setAttribute("md", "0,1,2")
        }
        return listOf(airplayServiceInfo, raopServiceInfo, classicServiceInfo)
    }

    /**
     * Owns the mDNS registrations. A refresh waits until the previous registrations are gone
     * before registering again; otherwise NsdManager renames the duplicate ("Name (2)").
     * All state is confined to the main thread.
     */
    private inner class NsdPublisher(private val nsdManager: NsdManager) {
        private val registered = mutableListOf<NsdManager.RegistrationListener>()
        private val awaitingUnregistration = mutableSetOf<NsdManager.RegistrationListener>()
        private var queuedServices: List<NsdServiceInfo>? = null
        private val unregisterTimeout = Runnable {
            Log.w(TAG, "mDNS unregistration timed out; registering anyway.")
            awaitingUnregistration.clear()
            flushQueued()
        }

        fun publish(services: List<NsdServiceInfo>) {
            queuedServices = services
            unregisterAll()
            if (awaitingUnregistration.isEmpty()) flushQueued()
        }

        fun shutdown() {
            queuedServices = null
            unregisterAll()
            mainHandler.removeCallbacks(unregisterTimeout)
        }

        private fun unregisterAll() {
            for (listener in registered) {
                try {
                    nsdManager.unregisterService(listener)
                    awaitingUnregistration.add(listener)
                } catch (e: IllegalArgumentException) {
                    // The registration already failed or was removed; nothing to wait for.
                }
            }
            registered.clear()
            if (awaitingUnregistration.isNotEmpty()) {
                mainHandler.removeCallbacks(unregisterTimeout)
                mainHandler.postDelayed(unregisterTimeout, UNREGISTER_TIMEOUT_MS)
            }
        }

        private fun onUnregistered(listener: NsdManager.RegistrationListener) {
            if (awaitingUnregistration.remove(listener) && awaitingUnregistration.isEmpty()) {
                mainHandler.removeCallbacks(unregisterTimeout)
                flushQueued()
            }
        }

        private fun flushQueued() {
            val services = queuedServices ?: return
            queuedServices = null
            services.forEach(::register)
        }

        private fun register(info: NsdServiceInfo) {
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(registeredInfo: NsdServiceInfo?) {
                    Log.i(TAG, "${info.serviceType} registered successfully: ${registeredInfo?.serviceName}")
                }

                override fun onRegistrationFailed(failedInfo: NsdServiceInfo?, errorCode: Int) {
                    Log.e(TAG, "Failed to register ${info.serviceType}, error: $errorCode")
                    mainHandler.post { registered.remove(this) }
                }

                override fun onServiceUnregistered(unregisteredInfo: NsdServiceInfo?) {
                    mainHandler.post { onUnregistered(this) }
                }

                override fun onUnregistrationFailed(failedInfo: NsdServiceInfo?, errorCode: Int) {
                    Log.w(TAG, "Failed to unregister ${info.serviceType}, error: $errorCode")
                    mainHandler.post { onUnregistered(this) }
                }
            }

            try {
                nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
                registered.add(listener)
            } catch (e: Exception) {
                Log.e(TAG, "Exception during ${info.serviceType} registration", e)
            }
        }
    }

    // --- Native Callbacks (invoked on native server threads) ---

    override fun onClientConnected(deviceName: String, ipAddress: String, model: String, clientKey: ByteArray?) {
        Log.i(TAG, "AirPlay client connected: $deviceName ($ipAddress, ${model.ifEmpty { "unknown model" }})")
        AirPlaySessionManager.notifyClientConnected(deviceName, ipAddress)
        PinPairingManager.onClientConnected(deviceName, model, clientKey)
    }

    override fun onRemoteControl(dacpId: String, activeRemote: String, ipAddress: String, classic: Boolean) {
        dacpRemote?.connect(dacpId, activeRemote, ipAddress, canSkip = Dacp.canSkip(classic))
    }

    override fun onStreamStarted() {
        Log.i(TAG, "AirPlay session started (RECORD).")
        nowPlayingShownForSession = false
        AirPlaySessionManager.notifyStreamStarted()
        // The player opens once mirrored video arrives (audio-only AirPlay keeps the current TV app).
        mainHandler.post { launchPlayer() }
    }

    override fun onStreamStopped() {
        Log.i(TAG, "AirPlay stream stopped (TEARDOWN).")
        dacpRemote?.clear()
        AirPlaySessionManager.notifyStreamStopped()
        VideoDecoderEngine.stopCodec()
        AudioPlaybackEngine.stop()
        AvSync.reset()
        cancelStreamNotification(this)
    }

    override fun onVideoStopped() {
        Log.i(TAG, "Mirrored video stopped; AirPlay session continues.")
        AirPlaySessionManager.notifyVideoStopped()
        VideoDecoderEngine.stopCodec()
        AvSync.reset()
        cancelStreamNotification(this)
    }

    override fun onSpsPpsReady(sps: ByteArray, pps: ByteArray) {
        if (!AirPlaySessionManager.isVideoActive.value) {
            Log.i(TAG, "Mirrored video started. Launching AirPlayPlayerActivity on-demand.")
            AirPlaySessionManager.notifyVideoStarted()
            mainHandler.post { launchPlayer() }
        }
        VideoDecoderEngine.onSpsPpsReady(sps, pps)
    }

    override fun onVideoFrame(nalData: ByteArray, pts: Long, isKeyFrame: Boolean) {
        VideoDecoderEngine.feedNalUnit(nalData, pts, isKeyFrame)
    }

    override fun onAudioPacket(pcmData: ByteArray, pts: Long) {
        AudioPlaybackEngine.writePacket(pcmData, pts)
        AirPlaySessionManager.notifyAudioPacket()
    }

    override fun onAudioConfig(codec: Int, sampleRate: Int, channels: Int, samplesPerFrame: Int) {
        AudioPlaybackEngine.configure(codec, sampleRate, channels, samplesPerFrame)
        AirPlaySessionManager.notifyAudioActive(codec != AirPlayAudioFormat.CODEC_STOPPED)
        if (codec == AirPlayAudioFormat.CODEC_STOPPED) {
            AirPlaySessionManager.notifyAudioStopped()
        }
    }

    override fun onNowPlayingMetadata(title: String, artist: String, album: String) {
        AirPlaySessionManager.updateNowPlayingMetadata(title, artist, album)
        mainHandler.post { showNowPlaying() }
    }

    override fun onCoverArt(image: ByteArray) {
        AirPlaySessionManager.updateNowPlayingArtwork(decodeArtwork(image))
        mainHandler.post { showNowPlaying() }
    }

    override fun onPlaybackProgress(positionMs: Long, durationMs: Long) {
        AirPlaySessionManager.updateNowPlayingProgress(positionMs, durationMs)
    }

    override fun onPinStart() {
        val pin = PinPairingManager.startPairing() ?: return
        mainHandler.post {
            launchScreen(
                PinCodeActivity.createIntent(this),
                PIN_NOTIFICATION_ID,
                AirPlayStrings.pinTitle(language),
                AirPlayStrings.notificationPinText(pin, language),
                // The code must stay readable long enough to type it in.
                toastText = AirPlayStrings.toastPin(pin, language),
                toastRepeats = PIN_TOAST_REPEATS
            )
        }
    }

    override fun onPinSetup(step: Int, user: String, input: Array<ByteArray>): Array<ByteArray>? {
        // A sender that skips /pair-pin-start (or retries after the code expired) still gets a
        // fresh code on screen before the exchange starts.
        if (step == 1 && !PinPairingManager.isPairing()) onPinStart()
        return PinPairingManager.handleStep(step, user, input)
    }

    override fun onRsa(mode: Int, input: ByteArray): ByteArray? = AirPortRsa.apply(mode, input)

    override fun onClassicAuth(
        senderId: String, username: String, realm: String, nonce: String,
        method: String, uri: String, response: String
    ): Boolean {
        val decision = PinPairingManager.checkClassicDigest(
            senderId, ClassicDigest.Answer(username, realm, nonce, method, uri, response)
        )
        mainHandler.removeCallbacks(classicCodeRunnable)
        when (decision) {
            ClassicDigest.Decision.PAIRED_PASSWORD, ClassicDigest.Decision.CODE_ON_SCREEN -> return true
            ClassicDigest.Decision.CHALLENGE -> mainHandler.postDelayed(classicCodeRunnable, CLASSIC_PASSWORD_WAIT_MS)
            // The Mac shows its password prompt now: put the code to type on screen.
            ClassicDigest.Decision.NEEDS_CODE, ClassicDigest.Decision.WRONG ->
                if (!PinPairingManager.isPairing()) onPinStart()
        }
        return false
    }

    override fun onVideoCastPlay(url: String, startSeconds: Double) {
        Log.i(TAG, "Video casting started")
        VideoCastSession.play(url, startSeconds)
        mainHandler.post {
            val title = AirPlayStrings.notificationVideoCastTitle(language)
            launchScreen(
                VideoCastActivity.createIntent(this),
                VIDEO_CAST_NOTIFICATION_ID,
                title,
                AirPlayStrings.notificationVideoCastText(language),
                toastText = AirPlayStrings.toastOpenApp("$title.", language)
            )
        }
    }

    override fun onVideoCastSeek(positionSeconds: Double) = VideoCastSession.seek(positionSeconds)

    override fun onVideoCastRate(rate: Float) = VideoCastSession.setRate(rate)

    override fun onVideoCastStop() {
        Log.i(TAG, "Video casting stopped by the sender")
        VideoCastSession.stop()
    }

    /** Decodes cover art, downsampled so a large JPEG does not cost tens of MB of heap. */
    private fun decodeArtwork(image: ByteArray): Bitmap? {
        if (image.isEmpty()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(image, 0, image.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_ARTWORK_PX || bounds.outHeight / (sample * 2) >= MAX_ARTWORK_PX) {
                sample *= 2
            }
            BitmapFactory.decodeByteArray(image, 0, image.size, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Exception) {
            Log.w(TAG, "Could not decode cover art", e)
            null
        }
    }

    /** Apple TV-like Now Playing screen for audio-only AirPlay (music); never during mirroring. */
    private fun showNowPlaying() {
        if (nowPlayingShownForSession) return
        if (!AirPlaySessionManager.isStreaming.value || AirPlaySessionManager.isVideoActive.value) return
        if (!AirPlaySessionManager.nowPlaying.value.hasContent) return
        nowPlayingShownForSession = true
        try {
            startActivity(NowPlayingActivity.createIntent(this))
        } catch (e: Exception) {
            Log.w(TAG, "Could not open the Now Playing screen", e)
        }
    }

    override fun onVolumeChanged(volumeDb: Float) {
        AudioPlaybackEngine.setVolumeDb(volumeDb)
        AirPlaySessionManager.notifyVolumeChanged(AirPlayAudioFormat.volumeDbToLevel(volumeDb))
    }

    private fun launchPlayer() {
        if (!AirPlaySessionManager.isStreaming.value || !AirPlaySessionManager.isVideoActive.value) return
        // iOS resumes mirroring right after a cast or a PIN pairing ends; let that screen's closing card finish.
        val waitMs = ScreenTransitions.outroRemainingMs()
        if (waitMs > 0) {
            mainHandler.postDelayed({ launchPlayer() }, waitMs)
            return
        }
        val clientName = AirPlaySessionManager.clientMetadata.value.deviceName
        val title = AirPlayStrings.notificationStreamTitle(clientName, language)
        launchScreen(
            AirPlayPlayerActivity.createIntent(this),
            STREAM_NOTIFICATION_ID,
            title,
            AirPlayStrings.notificationStreamText(language),
            toastText = AirPlayStrings.toastOpenApp("$title.", language)
        )
    }

    /**
     * Opens one of the receiver's screens from the background. Android 10+ silently blocks that
     * unless the app may draw over other apps, so a notification then lets the user open it.
     * Android TV does not pop notifications up over the app in use, though (they only reach the
     * notification list), so a toast, which a background app may still show, says so on screen.
     */
    private fun launchScreen(
        intent: Intent,
        notificationId: Int,
        title: String,
        text: String,
        toastText: String,
        toastRepeats: Int = 1
    ) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not open ${intent.component?.shortClassName}", e)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !Settings.canDrawOverlays(this)) {
            Log.w(TAG, "No permission to open ${intent.component?.shortClassName} from the background; showing a notification and a toast")
            showScreenNotification(intent, notificationId, title, text)
            // Queued toasts play one after another; each long toast lasts about 3.5 s.
            repeat(toastRepeats) { Toast.makeText(this, toastText, Toast.LENGTH_LONG).show() }
        }
    }

    private fun showScreenNotification(intent: Intent, notificationId: Int, title: String, text: String) {
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, STREAM_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            getSystemService(NotificationManager::class.java)?.notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission not granted; cannot show the fallback notification", e)
        }
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val serviceChannel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            AirPlayStrings.notificationServiceChannel(language),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = AirPlayStrings.notificationServiceChannelDesc(language)
            setShowBadge(false)
        }
        val streamChannel = NotificationChannel(
            STREAM_CHANNEL_ID,
            AirPlayStrings.notificationStreamChannel(language),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setShowBadge(false)
        }
        manager.createNotificationChannels(listOf(serviceChannel, streamChannel))
    }

    private fun buildForegroundNotification(): Notification {
        val settingsIntent = Intent(this, AirPlaySettingsActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            settingsIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val name = deviceName.ifEmpty { DeviceIdentityHelper.getAirPlayDeviceName(this) }

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(AirPlayStrings.notificationServiceTitle(language))
            .setContentText(AirPlayStrings.notificationServiceText(name, language))
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onDestroy() {
        Log.i(TAG, "AirPlay Daemon Service destroying.")
        // Stop the native server first: its threads can still post work (e.g. open the PIN screen)
        // until they are joined. An active session is ended through onStreamStopped().
        if (serverStarted) {
            AirPlayNativeBridge.stopNativeServer()
            serverStarted = false
        }
        mainHandler.removeCallbacksAndMessages(null)
        serviceScope.cancel()
        networkCallback?.let {
            try {
                connectivityManager?.unregisterNetworkCallback(it)
            } catch (_: Exception) {}
        }
        networkCallback = null
        nsdPublisher?.shutdown()
        nsdPublisher = null

        // The native server is gone: nothing can complete a pairing or feed a cast anymore.
        PinPairingManager.cancelPairing()
        VideoCastSession.stop()
        mediaSession?.release()
        mediaSession = null
        dacpRemote?.release()
        dacpRemote = null
        AirPlaySessionManager.notifyServiceRunning(false)
        cancelStreamNotification(this)
        cancelScreenNotification(this, PIN_NOTIFICATION_ID)
        cancelScreenNotification(this, VIDEO_CAST_NOTIFICATION_ID)

        multicastLock?.takeIf { it.isHeld }?.release()
        wifiLock?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
