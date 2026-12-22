package de.heldenakte.htbah

import android.content.Context
import android.os.Handler
import android.os.Looper
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import org.webrtc.*
import org.webrtc.PeerConnection.*
import java.nio.ByteBuffer
import kotlin.random.Random

private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build()
private val inviteToken = Regex("[A-Za-z0-9_-]{24}")
private val localHost = Regex("""(?:127|10)\.\d+\.\d+\.\d+|192\.168\.\d+\.\d+|172\.(?:1[6-9]|2\d|3[01])\.\d+\.\d+""")
private val stunUrl = Regex("""stun:[a-zA-Z0-9.-]+(:\d{1,5})?""")
private val direct = setOf("host", "srflx", "prflx")

private fun dataOnly(sdp: String): Boolean {
    if (sdp.length > 24000 || Regex("""\btyp\s+relay\b""", RegexOption.IGNORE_CASE).containsMatchIn(sdp)) return false
    val media = sdp.lines().filter { it.startsWith("m=") }
    val candidates = sdp.lines().filter { it.startsWith("a=candidate:") }
    return media.singleOrNull()?.startsWith("m=application ") == true && candidates.isNotEmpty() &&
        candidates.all { it.split(Regex("""\s+""")).getOrNull(7) in direct }
}

private open class DescriptionObserver(private val failed: () -> Unit) : SdpObserver {
    override fun onSetFailure(error: String) = failed()
    override fun onCreateFailure(error: String) = failed()
    override fun onSetSuccess() {}
    override fun onCreateSuccess(description: SessionDescription) {}
}

/** All mutable session state and native disposal are serialized on the main thread. */
internal class TableConnection(
    private val context: Context,
    private val name: String,
    private val onStatus: (String) -> Unit,
    private val onRoute: (String) -> Unit,
    private val onRoll: (String) -> Unit,
    private val onEnd: (String) -> Unit
) : PeerConnection.Observer, DataChannel.Observer, LiveTable {
    private val main = Handler(Looper.getMainLooper())
    private var socket: WebSocket? = null
    private var factory: PeerConnectionFactory? = null
    private var pc: PeerConnection? = null
    private var channel: DataChannel? = null
    private var answered = false
    private val gathered = linkedSetOf<String>()
    private var sentHello = false
    private var admitted = false
    private var closed = false
    private var last = 0
    private var sequence = 0
    private val timeout = Runnable { close("Direct connection timed out. Check the invitation and network.") }

    private fun post(action: () -> Unit) {
        main.post {
            if (!closed) try { action() } catch (_: Exception) {
                close("Invalid message or connection error.")
            }
        }
    }

    fun join(link: String) {
        val url = link.toHttpUrlOrNull()
        if (url == null || url.encodedPath != "/join" || !inviteToken.matches(url.fragment.orEmpty()) ||
            url.username.isNotEmpty() || url.password.isNotEmpty() || url.query != null ||
            (!url.isHttps && url.host != "localhost" && !localHost.matches(url.host))) {
            close("Use an HTTPS invitation or a local IPv4 test link.")
            return
        }
        onStatus("Contacting lobby…")
        main.postDelayed(timeout, 25000)
        val endpoint = url.newBuilder().encodedPath("/lobby").fragment(null).build()
        socket = http.newWebSocket(Request.Builder().url(endpoint).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(JSONObject().put("type", "join").put("token", url.fragment).toString())
            }
            override fun onMessage(webSocket: WebSocket, text: String) = post {
                require(pc == null && text.length <= 32768)
                val offer = JSONObject(text)
                require(offer.getString("type") == "offer")
                acceptOffer(offer.getString("sdp"), offer.optString("stun"))
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = post {
                if (!answered) close("Lobby unavailable. Check the link and network.")
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                post { if (!answered || code != 1000) close("Invitation expired or rejected.") }
            }
        })
    }

    private fun acceptOffer(sdp: String, stun: String) {
        require(dataOnly(sdp))
        val servers = if (stun.isEmpty()) emptyList() else {
            require(stunUrl.matches(stun))
            listOf(IceServer.builder(stun).createIceServer())
        }
        onStatus("Establishing a direct connection…")
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions())
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        val peer = requireNotNull(factory?.createPeerConnection(RTCConfiguration(servers), this))
        pc = peer
        val failure = { post { close("WebRTC negotiation failed.") } }
        peer.setRemoteDescription(object : DescriptionObserver(failure) {
            override fun onSetSuccess() = post {
                peer.createAnswer(object : DescriptionObserver(failure) {
                    override fun onCreateSuccess(description: SessionDescription) = post {
                        peer.setLocalDescription(object : DescriptionObserver(failure) {
                            override fun onSetSuccess() = post { sendAnswer() }
                        }, description)
                    }
                }, MediaConstraints())
            }
        }, SessionDescription(SessionDescription.Type.OFFER, sdp))
    }

    private fun sendAnswer() {
        val peer = pc ?: return
        if (answered || peer.iceGatheringState() != IceGatheringState.COMPLETE) return
        val local = peer.localDescription?.description ?: return
        // Native gathering can finish before the description includes its candidates.
        // Wait for the callbacks and include each candidate once in the single data section.
        if ("a=candidate:" !in local && gathered.isEmpty()) return
        val sdp = local.trimEnd() + "\r\n" + gathered.filterNot { "a=" + it.trim() + "\r\n" in local }
            .joinToString("") { "a=" + it.trim() + "\r\n" }
        if (!dataOnly(sdp)) {
            close("No valid direct connection candidates.")
            return
        }
        answered = socket?.send(JSONObject().put("type", "answer").put("sdp", sdp).toString()) == true
        if (!answered) close("Could not send the connection answer.")
    }

    // A selected-pair event can precede the matching stats snapshot. Never send
    // during that gap. Bound the wait and fail immediately for a known relay.
    private fun verify(attempt: Int = 0, action: () -> Unit) {
        pc?.getStats { report -> post {
            val stats = report.statsMap
            val transport = stats.values.firstOrNull { it.type == "transport" && it.members["selectedCandidatePairId"] != null }
            val pair = stats[transport?.members?.get("selectedCandidatePairId") as? String]?.members
            val local = stats[pair?.get("localCandidateId") as? String]?.members?.get("candidateType") as? String
            val remote = stats[pair?.get("remoteCandidateId") as? String]?.members?.get("candidateType") as? String
            if (local == "relay" || remote == "relay") {
                close("Relayed connections are disabled.")
            } else if (pair?.get("state") == "succeeded" && local in direct && remote in direct) {
                onRoute("Direct · " + local + " ↔ " + remote)
                action()
            } else if (attempt < 10) {
                main.postDelayed({ if (!closed) verify(attempt + 1, action) }, 100)
            } else {
                close("Direct route could not be verified.")
            }
        } }
    }

    override fun onDataChannel(data: DataChannel) = post {
        require(channel == null && data.label() == "table-v1")
        channel = data
        data.registerObserver(this)
        checkChannel()
    }

    private fun checkChannel() {
        when (channel?.state()) {
            DataChannel.State.OPEN -> if (!sentHello) {
                sentHello = true
                verify {
                    send(JSONObject().put("type", "hello").put("name", name).put("client", "Hero Dossier"))
                    onStatus("Waiting for the game master…")
                    main.removeCallbacks(timeout)
                    main.postDelayed(timeout, 120000)
                }
            }
            DataChannel.State.CLOSING, DataChannel.State.CLOSED -> close("The table closed.")
            else -> Unit
        }
    }

    private fun send(msg: JSONObject) {
        val bytes = ByteBuffer.wrap(msg.toString().toByteArray(Charsets.UTF_8))
        check(channel?.send(DataChannel.Buffer(bytes, false)) == true)
    }

    override fun onMessage(buffer: DataChannel.Buffer) {
        if (buffer.binary || buffer.data.remaining() > 512) {
            post { close("Invalid data message.") }
            return
        }
        // Native buffer ownership ends when this callback returns.
        val text = Charsets.UTF_8.decode(buffer.data).toString()
        post {
            val msg = JSONObject(text)
            verify {
                when (msg.getString("type")) {
                    "welcome" -> {
                        require(sentHello && !admitted)
                        admitted = true
                        LiveTable.current = this
                        main.removeCallbacks(timeout)
                        onStatus("Connected")
                    }
                    "check" -> {
                        val id = msg.getInt("id")
                        require(admitted && id > last)
                        last = id
                        val value = Random.nextInt(1, 101)
                        send(JSONObject().put("type", "result").put("id", id).put("value", value))
                        onRoll("Check " + id + " · D100 rolled " + value)
                    }
                    else -> close("Unexpected table message.")
                }
            }
        }
    }

    override fun share(roll: RollRecord, sides: Int, bonus: Int, multiplier: Int) {
        if (!admitted || closed) return
        verify {
            val payload = JSONObject().put("type", "roll").put("id", ++sequence)
                .put("kind", roll.kind.name).put("name", roll.name.take(80))
                .put("dice", org.json.JSONArray(roll.dice)).put("sides", sides)
                .put("bonus", bonus).put("multiplier", multiplier).put("value", roll.value)
                .put("outcome", roll.outcome.name).put("target", roll.target)
                .put("reroll", roll.rerollOf != null).put("flash", roll.flash)
            send(payload)
        }
    }

    override fun close(reason: String) {
        if (closed) return
        closed = true
        if (LiveTable.current === this) LiveTable.current = null
        main.removeCallbacksAndMessages(null)
        socket?.cancel()
        channel?.unregisterObserver()
        channel?.dispose()
        pc?.dispose()
        factory?.dispose()
        onEnd(reason)
    }

    override fun onStateChange() = post { checkChannel() }
    override fun onConnectionChange(state: PeerConnectionState) = post {
        if (state in setOf(PeerConnectionState.DISCONNECTED, PeerConnectionState.FAILED, PeerConnectionState.CLOSED))
            close("Direct connection lost. Rejoin using an open invitation.")
    }
    override fun onSelectedCandidatePairChanged(event: CandidatePairChangeEvent) = post {
        if (sentHello) verify {}
    }
    override fun onIceGatheringChange(state: IceGatheringState) = post { sendAnswer() }
    override fun onBufferedAmountChange(previousAmount: Long) {}
    override fun onIceCandidate(candidate: IceCandidate) = post {
        gathered.add(candidate.sdp)
        sendAnswer()
    }
    override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) {}
    override fun onIceConnectionChange(state: IceConnectionState) {}
    override fun onIceConnectionReceivingChange(receiving: Boolean) {}
    override fun onSignalingChange(state: SignalingState) {}
    override fun onAddStream(stream: MediaStream) {}
    override fun onRemoveStream(stream: MediaStream) {}
    override fun onRenegotiationNeeded() {}
}
