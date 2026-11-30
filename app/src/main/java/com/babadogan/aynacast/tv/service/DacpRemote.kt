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
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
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
    /** The port every mDNS responder also answers direct questions on. */
    const val MDNS_PORT = 5353
    private const val DNS_TYPE_SRV = 33
    private const val DNS_CLASS_IN = 1
    private const val DNS_HEADER_BYTES = 12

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

    /**
     * A DNS question for the SRV record (the port) of [dacpId]'s control service, to be sent
     * straight to the sender's own address on [MDNS_PORT]. A responder answers such a question to
     * the asker alone, so the port is found even where the TV's Wi-Fi drops the multicast
     * announcements the network search depends on (seen live on 2026-11-30: the search found
     * nothing during two sessions in a row while the sender answered a direct question at once).
     * [dacpId] must have passed [isValidId].
     */
    fun srvQuery(dacpId: String, transactionId: Int): ByteArray {
        val out = ByteArrayOutputStream()
        fun u16(value: Int) {
            out.write((value ushr 8) and 0xFF)
            out.write(value and 0xFF)
        }
        u16(transactionId)
        u16(0) // a standard query
        u16(1) // one question
        u16(0); u16(0); u16(0)
        for (label in listOf(SERVICE_PREFIX + dacpId, "_dacp", "_tcp", "local")) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes, 0, bytes.size)
        }
        out.write(0)
        u16(DNS_TYPE_SRV)
        u16(DNS_CLASS_IN)
        return out.toByteArray()
    }

    /**
     * The port in the first SRV answer of [response] (its first [length] bytes), or null when it
     * is not the answer to the question sent with [transactionId], carries no usable port or is cut
     * short or malformed. The bytes come from the network: every read is checked against [length].
     */
    fun srvPort(response: ByteArray, length: Int, transactionId: Int): Int? {
        if (length < DNS_HEADER_BYTES || length > response.size) return null
        fun u16(at: Int): Int = ((response[at].toInt() and 0xFF) shl 8) or (response[at + 1].toInt() and 0xFF)
        if (u16(0) != (transactionId and 0xFFFF)) return null
        if ((u16(2) and 0x8000) == 0) return null // not a response
        var at = DNS_HEADER_BYTES
        // Steps over a name: labels up to the closing zero, or up to a pointer to an earlier name
        fun skipName(): Boolean {
            while (at < length) {
                val size = response[at].toInt() and 0xFF
                when {
                    size == 0 -> { at += 1; return true }
                    (size and 0xC0) == 0xC0 -> { at += 2; return at <= length }
                    else -> at += 1 + size
                }
            }
            return false
        }
        repeat(u16(4)) {
            if (!skipName()) return null
            at += 4 // type and class
        }
        repeat(u16(6)) {
            // type, class, time to live and data length follow the name
            if (!skipName() || at + 10 > length) return null
            val type = u16(at)
            val dataLength = u16(at + 8)
            at += 10
            if (at + dataLength > length) return null
            // SRV data: priority, weight, port, target
            if (type == DNS_TYPE_SRV && dataLength >= 6) {
                val port = u16(at + 4)
                if (port in 1..65535) return port
            }
            at += dataLength
        }
        return null
    }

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
 * The control port is found on the local network (`_dacp._tcp`) and, at the same time, by asking
 * the sender itself ([Dacp.srvQuery]), whichever answers first; commands go only to the address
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
    /** The sender that is being asked directly (see [askSenderLocked]); one round of questions each. */
    private var asking: Wanted? = null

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
                asking = null
                retryHandler.removeCallbacksAndMessages(null)
                discovery?.let { listener -> runCatching { nsdManager?.stopServiceDiscovery(listener) } }
                discovery = null
            }
            if (request != null && discovery == null) startDiscoveryLocked(request)
            if (request != null && target == null && asking != request) {
                asking = request
                askSenderLocked(request, ASK_TRIES)
            }
        }
    }

    /** True while [request] is still the sender looked for and its port is not known yet. */
    private fun stillLookingLocked(request: Wanted): Boolean =
        wanted == request && needed && !released && target == null

    /**
     * Asks the sender itself for its control port, [triesLeft] times: the sender announces the
     * service a moment after the stream starts, so the first questions may go unanswered.
     */
    private fun askSenderLocked(request: Wanted, triesLeft: Int) {
        val worker = executor ?: return
        runCatching {
            worker.execute {
                val port = runCatching { askPort(request) }.getOrNull()
                val found = synchronized(lock) {
                    when {
                        !stillLookingLocked(request) -> false
                        port != null -> {
                            target = Target(request.host, port, request.activeRemote, request.canSkip)
                            _control.value = RemoteControl(playPause = true, skip = request.canSkip)
                            true
                        }
                        else -> {
                            if (triesLeft > 1) {
                                retryHandler.postDelayed({
                                    synchronized(lock) {
                                        if (stillLookingLocked(request)) askSenderLocked(request, triesLeft - 1)
                                    }
                                }, ASK_RETRY_MS)
                            }
                            false
                        }
                    }
                }
                if (found) Log.i(TAG, "Sender remote control ready on port $port (asked directly)")
            }
        }
    }

    /** One question to the sender's own address; null when it does not answer in time. */
    private fun askPort(request: Wanted): Int? = DatagramSocket().use { socket ->
        // Connected: only what comes back from the sender's address and port is received
        socket.connect(InetSocketAddress(request.host, Dacp.MDNS_PORT))
        socket.soTimeout = ASK_TIMEOUT_MS
        val transactionId = (System.nanoTime() and 0xFFFF).toInt()
        val query = Dacp.srvQuery(request.dacpId, transactionId)
        socket.send(DatagramPacket(query, query.size))
        val answer = DatagramPacket(ByteArray(ANSWER_BYTES), ANSWER_BYTES)
        socket.receive(answer)
        Dacp.srvPort(answer.data, answer.length, transactionId)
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
                        // Still the session this search was started for, and not answered directly meanwhile
                        if (!stillLookingLocked(request)) return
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
            asking = null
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
        const val ASK_TRIES = 15
        const val ASK_TIMEOUT_MS = 1_000
        const val ASK_RETRY_MS = 1_000L
        const val ANSWER_BYTES = 1_500
    }
}
