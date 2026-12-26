package com.spellcast.duel.net.online

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.spellcast.duel.BuildConfig
import com.spellcast.duel.net.NetLog
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.nio.ByteBuffer
import java.util.concurrent.Executors

/** WebRTC on Android. It is loaded only when a room first needs it, off the main thread. */
@SuppressLint("StaticFieldLeak") // The application's own context.
internal object RtcHome {
    /** Set when the app starts; null in tests, where only a stand-in is used. */
    @Volatile var context: Context? = null
    val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "rtc").apply { isDaemon = true } }
    @Volatile private var broken = false
    private var made: PeerConnectionFactory? = null

    val possible get() = context != null && !broken

    /** On [worker]. Null when this device cannot run it (then the brokers carry the game). */
    fun factory(): PeerConnectionFactory? {
        made?.let { return it }
        val c = context ?: return null
        if (broken) return null
        // If native code ever ended the app in the middle of this, it is not tried again in this version.
        val note = c.getSharedPreferences("direct", Context.MODE_PRIVATE)
        if (note.getInt("starting", 0) == BuildConfig.VERSION_CODE) { broken = true; NetLog.log("direct", "off: it did not start last time"); return null }
        note.edit().putInt("starting", BuildConfig.VERSION_CODE).commit()
        try {
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(c).createInitializationOptions())
            made = PeerConnectionFactory.builder().createPeerConnectionFactory()
        } catch (t: Throwable) {
            broken = true
            NetLog.log("direct", "off: ${t.javaClass.simpleName}")
        }
        note.edit().remove("starting").commit()
        return made
    }
}

internal fun openRtc(offers: Boolean, listener: Rtc.Listener): Rtc? = if (RtcHome.possible) AndroidRtc(offers, listener) else null

/** One try at a direct connection. Everything WebRTC does here happens on [RtcHome.worker] and its own threads. */
private class AndroidRtc(private val offers: Boolean, private val listener: Rtc.Listener) : Rtc {
    private val main = Handler(Looper.getMainLooper())
    private var pc: PeerConnection? = null
    private var ordered: DataChannel? = null
    private var fast: DataChannel? = null
    /** Addresses that came before the description they belong to. */
    private val early = ArrayList<IceCandidate>()
    private var described = false
    @Volatile private var done = false

    init { work { start() } }

    private fun work(block: () -> Unit) = RtcHome.worker.execute {
        try { block() } catch (t: Throwable) { fail(t.javaClass.simpleName) }
    }

    private fun tell(block: Rtc.Listener.() -> Unit) { main.post { if (!done) listener.block() } }
    private fun fail(why: String) = tell { closed(why) }

    private fun start() {
        if (done) return
        val factory = RtcHome.factory() ?: return fail("not available")
        val config = PeerConnection.RTCConfiguration(Rtcs.STUN.map { PeerConnection.IceServer.builder(it).createIceServer() }).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            // Keeps looking for new ways while it runs, for example when Wi-Fi comes back.
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.DISABLED
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        }
        val c = factory.createPeerConnection(config, observer) ?: return fail("no connection object")
        pc = c
        ordered = c.createDataChannel("r", DataChannel.Init().apply { negotiated = true; id = 0; ordered = true }).also { watch(it) }
        fast = c.createDataChannel("f", DataChannel.Init().apply { negotiated = true; id = 1; ordered = false; maxRetransmits = 0 }).also { watch(it) }
        if (offers) c.createOffer(describe(c), MediaConstraints())
    }

    private fun watch(channel: DataChannel) = channel.registerObserver(object : DataChannel.Observer {
        override fun onBufferedAmountChange(before: Long) = Unit
        override fun onStateChange() = work {
            if (done) return@work
            val a = ordered?.state(); val b = fast?.state()
            if (a == DataChannel.State.OPEN && b == DataChannel.State.OPEN) tell { opened() }
            else if (a == DataChannel.State.CLOSED || b == DataChannel.State.CLOSED) fail("closed")
        }
        override fun onMessage(buffer: DataChannel.Buffer) {
            val b = ByteArray(buffer.data.remaining()).also { buffer.data.get(it) }
            tell { bytes(b) }
        }
    })

    /** Makes the description our own, then passes it on. */
    private fun describe(c: PeerConnection) = object : Sdp() {
        override fun onCreateSuccess(d: SessionDescription) = work {
            if (done) return@work
            c.setLocalDescription(object : Sdp() {
                override fun onSetSuccess() = tell { signal((if (d.type == SessionDescription.Type.OFFER) "o\n" else "a\n") + d.description) }
            }, d)
        }
    }

    private open inner class Sdp : SdpObserver {
        override fun onCreateSuccess(d: SessionDescription) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(why: String?) = fail("sdp")
        override fun onSetFailure(why: String?) = fail("sdp")
    }

    private val observer = object : PeerConnection.Observer {
        override fun onIceCandidate(c: IceCandidate) = tell { signal("c\n${c.sdpMid}\n${c.sdpMLineIndex}\n${c.sdp}") }
        override fun onConnectionChange(s: PeerConnection.PeerConnectionState) {
            if (s == PeerConnection.PeerConnectionState.FAILED) fail("no way through")
        }
        override fun onSelectedCandidatePairChanged(e: org.webrtc.CandidatePairChangeEvent) {
            // Only the kinds, never an address.
            fun kind(c: IceCandidate) = c.sdp.substringAfter(" typ ", "?").substringBefore(' ') + if (c.sdp.split(' ').getOrNull(4)?.contains(':') == true) "/v6" else "/v4"
            NetLog.log("direct", "way ${kind(e.local)} to ${kind(e.remote)}")
        }
        override fun onSignalingChange(s: PeerConnection.SignalingState?) = Unit
        override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) = Unit
        override fun onIceConnectionReceivingChange(on: Boolean) = Unit
        override fun onIceGatheringChange(s: PeerConnection.IceGatheringState?) = Unit
        override fun onIceCandidatesRemoved(c: Array<out IceCandidate>?) = Unit
        override fun onAddStream(s: MediaStream?) = Unit
        override fun onRemoveStream(s: MediaStream?) = Unit
        override fun onDataChannel(c: DataChannel?) = Unit
        override fun onRenegotiationNeeded() = Unit
    }

    override fun signal(text: String) = work {
        val c = pc
        if (done || c == null) return@work
        val kind = text.substringBefore('\n'); val rest = text.substringAfter('\n')
        when (kind) {
            "o", "a" -> c.setRemoteDescription(object : Sdp() {
                override fun onSetSuccess() = work {
                    if (done) return@work
                    described = true
                    early.forEach { c.addIceCandidate(it) }
                    early.clear()
                    if (kind == "o") c.createAnswer(describe(c), MediaConstraints())
                }
            }, SessionDescription(if (kind == "o") SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER, rest))
            "c" -> {
                val p = rest.split('\n', limit = 3)
                if (p.size < 3) return@work
                val ice = IceCandidate(p[0], p[1].toIntOrNull() ?: 0, p[2])
                if (described) c.addIceCandidate(ice) else early.add(ice)
            }
        }
    }

    override fun send(data: ByteArray, fast: Boolean) = work {
        val c = (if (fast) this.fast else ordered) ?: return@work
        if (done || c.state() != DataChannel.State.OPEN) return@work
        // Old news is not worth a queue.
        if (fast && c.bufferedAmount() > FAST_QUEUE) return@work
        c.send(DataChannel.Buffer(ByteBuffer.wrap(data), true))
    }

    override fun close() {
        if (done) return
        done = true
        // Not through work(): it must also run after a failure.
        RtcHome.worker.execute {
            runCatching {
                for (d in listOfNotNull(ordered, fast)) { d.unregisterObserver(); d.close(); d.dispose() }
                ordered = null; fast = null
                pc?.dispose()
                pc = null
            }
        }
    }

    private companion object { const val FAST_QUEUE = 4096L }
}
