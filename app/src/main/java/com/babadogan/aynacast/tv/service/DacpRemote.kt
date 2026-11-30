package com.babadogan.aynacast.tv.service

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * The pure parts of DACP, the protocol an AirPlay audio sender (iPhone, iPad, Mac) accepts remote
 * control over: it advertises a `_dacp._tcp` service named after the `DACP-ID` it sent with the
 * stream, and obeys plain HTTP GETs there that carry its `Active-Remote` number.
 */
object Dacp {
    const val SERVICE_TYPE = "_dacp._tcp"
    private const val SERVICE_PREFIX = "iTunes_Ctrl_"

    enum class Command(val path: String) {
        PLAY("play"),
        PAUSE("pause"),
        NEXT("nextitem"),
        PREVIOUS("previtem")
    }

    /** Both values come from the sender and end up in a request line, so only their own alphabet passes. */
    fun isValidId(dacpId: String): Boolean = dacpId.length in 1..32 && dacpId.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    fun isValidToken(activeRemote: String): Boolean = activeRemote.length in 1..20 && activeRemote.all { it in '0'..'9' }

    /** True when [serviceName], as found on the network, is the control service of [dacpId]. */
    fun matches(serviceName: String?, dacpId: String): Boolean =
        serviceName != null && serviceName.equals(SERVICE_PREFIX + dacpId, ignoreCase = true)

    /** The whole HTTP request for [command]; [host] is the sender's address. */
    fun request(command: Command, activeRemote: String, host: String): String =
        "GET /ctrl-int/1/${command.path} HTTP/1.1\r\n" +
            "Host: $host\r\n" +
            "Active-Remote: $activeRemote\r\n" +
            "Connection: close\r\n\r\n"

    /**
     * Next and Previous are offered to every sender but a classic AirPlay one. The macOS Music app
     * (classic AirPlay) accepts `nextitem`, then stops sending audio and closes the session about
     * twelve seconds later, while its own window goes on as if it played (seen live, twice, on
     * 2026-11-30). Play and Pause work there.
     */
    fun canSkip(classicSender: Boolean): Boolean = !classicSender

    /** True for a 2xx status line (senders answer 204 No Content). */
    fun isSuccess(statusLine: String?): Boolean =
        statusLine != null && Regex("""^HTTP/1\.[01] 2\d\d(\s.*)?$""").matches(statusLine.trim())
}

/** What the sender of the current audio session lets the TV do. */
data class RemoteControl(val playPause: Boolean, val skip: Boolean) {
    companion object {
        val NONE = RemoteControl(playPause = false, skip = false)
    }
}

/**
 * Remote control of the sender of the current AirPlay audio session: Play, Pause, Next, Previous.
 *
 * The control port is found on the local network (`_dacp._tcp`); commands go only to the address
 * the stream itself comes from. Senders that advertise no such service (or send no DACP-ID) simply
 * leave [control] at nothing, and the media session then offers Stop alone, as before.
 *
 * The network is searched only while it is [setNeeded]: an audio-only session, not mirroring.
 */
internal class DacpRemote(context: Context) {

    /** Compared by value: the same sender naming itself again (a new RECORD on resume) changes nothing. */
    private data class Wanted(val dacpId: String, val activeRemote: String, val host: String, val canSkip: Boolean)
    private class Target(val host: String, val port: Int, val activeRemote: String, val canSkip: Boolean)

    private val nsdManager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val retryHandler = Handler(Looper.getMainLooper())

    // Everything below is read and written under [lock]; callbacks arrive on several threads
    private val lock = Any()
    private var executor: ExecutorService? = Executors.newSingleThreadExecutor { Thread(it, "AirPlay-Dacp") }
    private var released = false
    private var needed = false
    private var wanted: Wanted? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private var target: Target? = null
    private var startTries = 0

    private val _control = MutableStateFlow(RemoteControl.NONE)
    /** What can be asked of the sender; nothing until its control port is known. */
    val control: StateFlow<RemoteControl> = _control.asStateFlow()

    /** A session is starting: remember its sender. Safe on any thread. */
    fun connect(dacpId: String, activeRemote: String, host: String, canSkip: Boolean) {
        val request = if (Dacp.isValidId(dacpId) && Dacp.isValidToken(activeRemote) && host.isNotBlank()) {
            Wanted(dacpId, activeRemote, host, canSkip)
        } else null
        update { wanted = request }
    }

    /** True while the session is one whose sender can be controlled (audio only, no mirroring). */
    fun setNeeded(needed: Boolean) = update { this.needed = needed }

    /** The session ended: forget its sender. Safe on any thread. */
    fun clear() = update { wanted = null }

    fun release() {
        update { released = true }
        synchronized(lock) { executor.also { executor = null } }?.shutdownNow()
    }

    /**
     * Applies [change] and brings the search in line with it, all in one step: a search runs
     * exactly while a sender is wanted, the session needs it and this object is alive, and it is
     * always the search for the sender wanted now. NsdManager is called under the lock too (its
     * calls only queue the work), so a stop can never overtake the start it belongs to.
     */
    private fun update(change: () -> Unit) {
        synchronized(lock) {
            val before = wanted
            change()
            val request = wanted.takeIf { needed && !released }
            if (before != wanted || request == null) {
                target = null
                _control.value = RemoteControl.NONE
                startTries = 0
                retryHandler.removeCallbacksAndMessages(null)
                discovery?.let { listener -> runCatching { nsdManager?.stopServiceDiscovery(listener) } }
                discovery = null
            }
            if (request != null && discovery == null) startDiscoveryLocked(request)
        }
    }

    /** Starts the search for [request]; a start that fails is tried again a few times. */
    private fun startDiscoveryLocked(request: Wanted) {
        val manager = nsdManager ?: return
        val listener = discoveryListener(request)
        discovery = listener
        runCatching { manager.discoverServices(Dacp.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
            .onFailure {
                Log.w(TAG, "DACP discovery failed", it)
                discoveryFailed(listener)
            }
    }

    /** The search behind [listener] did not start: forget it and, a few times, start again. */
    private fun discoveryFailed(listener: NsdManager.DiscoveryListener) {
        synchronized(lock) {
            if (discovery !== listener) return
            discovery = null
            if (++startTries >= START_TRIES) return
            retryHandler.postDelayed({ update { } }, START_RETRY_MS)
        }
    }

    private fun discoveryListener(request: Wanted) = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(serviceType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) = Unit
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            Log.w(TAG, "DACP discovery could not start ($errorCode)")
            discoveryFailed(this)
        }
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (Dacp.matches(serviceInfo.serviceName, request.dacpId)) resolve(serviceInfo, request, RESOLVE_TRIES)
        }
        // "Lost" is not taken at its word: a paused iPhone's service is reported lost and found
        // again every few seconds while its port stays the same (seen live), and the buttons must
        // not come and go with that. The port is dropped when a command cannot be delivered.
        override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
    }

    @Suppress("DEPRECATION") // resolveService: the callback-with-executor form needs API 34
    private fun resolve(serviceInfo: NsdServiceInfo, request: Wanted, triesLeft: Int) {
        val manager = nsdManager ?: return
        synchronized(lock) { if (wanted != request || !needed || released) return }
        runCatching {
            manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                    // Before Android 14 only one resolve runs at a time; the service is not announced again
                    if (triesLeft > 1) {
                        retryHandler.postDelayed({ resolve(serviceInfo, request, triesLeft - 1) }, RESOLVE_RETRY_MS)
                    } else Log.w(TAG, "DACP service could not be resolved ($errorCode)")
                }
                override fun onServiceResolved(info: NsdServiceInfo) {
                    val port = info.port
                    if (port !in 1..65535) return
                    synchronized(lock) {
                        // Still the session this search was started for
                        if (wanted != request || !needed || released) return
                        target = Target(request.host, port, request.activeRemote, request.canSkip)
                        _control.value = RemoteControl(playPause = true, skip = request.canSkip)
                    }
                    Log.i(TAG, "Sender remote control ready on port $port")
                }
            })
        }.onFailure { Log.w(TAG, "DACP resolve failed", it) }
    }

    /** Sends [command] to the sender; nothing happens for what [control] does not offer. */
    fun send(command: Dacp.Command) {
        val (to, worker) = synchronized(lock) { (target ?: return) to (executor ?: return) }
        if (!to.canSkip && (command == Dacp.Command.NEXT || command == Dacp.Command.PREVIOUS)) return
        runCatching {
            worker.execute {
                val ok = runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(to.host, to.port), TIMEOUT_MS)
                        socket.soTimeout = TIMEOUT_MS
                        socket.getOutputStream().apply {
                            write(Dacp.request(command, to.activeRemote, to.host).toByteArray(Charsets.US_ASCII))
                            flush()
                        }
                        Dacp.isSuccess(socket.getInputStream().bufferedReader(Charsets.US_ASCII).readLine())
                    }
                }
                when {
                    ok.isFailure -> {
                        // Nobody answers on that port any more: forget it and look for the service again
                        Log.w(TAG, "Sender could not be reached for ${command.path}", ok.exceptionOrNull())
                        targetUnreachable(to)
                    }
                    ok.getOrDefault(false).not() -> Log.w(TAG, "Sender did not accept ${command.path}")
                }
            }
        }
    }

    /** [gone] did not answer: drop it and search again, unless another target took its place. */
    private fun targetUnreachable(gone: Target) {
        synchronized(lock) {
            if (target !== gone) return
            target = null
            _control.value = RemoteControl.NONE
            discovery?.let { listener -> runCatching { nsdManager?.stopServiceDiscovery(listener) } }
            discovery = null
            startTries = 0
        }
        update { }
    }

    private companion object {
        const val TAG = "DacpRemote"
        const val TIMEOUT_MS = 2_000
        const val RESOLVE_TRIES = 4
        const val RESOLVE_RETRY_MS = 700L
        const val START_TRIES = 3
        const val START_RETRY_MS = 2_000L
    }
}
