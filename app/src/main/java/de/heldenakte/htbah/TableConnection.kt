package de.heldenakte.htbah

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
private val stunUrl = Regex("""stun:[a-zA-Z0-9.-]+(:\d{1,5})?""")
private val direct = setOf("host", "srflx", "prflx")

internal fun dataOnly(sdp: String): Boolean {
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
    val heroId: String?,
    private val onStatus: (String) -> Unit,
    private val onRoute: (String) -> Unit,
    private val onRoll: (String) -> Unit,
    private val onEnd: (String) -> Unit
) : PeerConnection.Observer, DataChannel.Observer {
    private val main = Handler(Looper.getMainLooper())
    private var socket: WebSocket? = null
    private var factory: PeerConnectionFactory? = null
    private var pc: PeerConnection? = null
    private var channel: DataChannel? = null
    private var answered = false
    private val gathered = linkedSetOf<String>()
    private var sentHello = false
    var admitted by mutableStateOf(false)
        private set
    var digitalTable by mutableStateOf(false)
        private set
    var supportsSheet by mutableStateOf(false)
        private set
    private var initiativeEnabled = false
    private var combatEnabled = false
    private val seenCombat = mutableSetOf<String>()
    private val combatInbox = androidx.compose.runtime.mutableStateListOf<CombatPrompt>()
    val combatPrompt get() = combatInbox.firstOrNull()
    var initiative by mutableStateOf<InitiativePrompt?>(null)
        private set
    var sharing by mutableStateOf(false)
    var backgroundUnavailable by mutableStateOf(false)
    var recovering by mutableStateOf(false)
        private set
    private var desiredSheet: LiveSheet? = null
    private var sheetRevision = 0
    private val lost = Runnable {
        close(tr("Verbindung verloren. Tritt mit einer gültigen Einladung erneut bei.", "Direct connection lost. Rejoin using an open invitation."))
    }
    private var closed = false
    private var last = 0
    private var sequence = 0
    private val timeout = Runnable { close(tr("Zeitüberschreitung. Prüfe die Einladung und das Netzwerk.", "Direct connection timed out. Check the invitation and network.")) }

    private fun post(action: () -> Unit) {
        main.post {
            if (!closed) try { action() } catch (_: Exception) {
                close(tr("Ungültige Nachricht oder Verbindungsfehler.", "Invalid message or connection error."))
            }
        }
    }

    fun join(link: String) {
        val url = parseTableInvitation(link)
        if (url == null) {
            close(tr("Nutze eine HTTPS-Einladung oder einen Link im lokalen Netzwerk.", "Use an HTTPS invitation or a local IPv4 link."))
            return
        }
        onStatus(tr("Lobby wird kontaktiert…", "Contacting lobby…"))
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
                if (!answered) close(tr("Lobby nicht erreichbar. Prüfe Link und Netzwerk.", "Lobby unavailable. Check the link and network."))
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                post { if (!answered || code != 1000) close(tr("Einladung abgelaufen oder abgelehnt.", "Invitation expired or rejected.")) }
            }
        })
    }

    private fun acceptOffer(sdp: String, stun: String) {
        require(dataOnly(sdp))
        val servers = if (stun.isEmpty()) emptyList() else {
            require(stunUrl.matches(stun))
            listOf(IceServer.builder(stun).createIceServer())
        }
        onStatus(tr("Direkte Verbindung wird aufgebaut…", "Establishing a direct connection…"))
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions())
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        val peer = requireNotNull(factory?.createPeerConnection(RTCConfiguration(servers), this))
        pc = peer
        val failure = { post { close(tr("WebRTC-Verbindungsaufbau fehlgeschlagen.", "WebRTC negotiation failed.")) } }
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
            close(tr("Keine direkte Verbindung verfügbar.", "No valid direct connection candidates."))
            return
        }
        answered = socket?.send(JSONObject().put("type", "answer").put("sdp", sdp).toString()) == true
        if (!answered) close(tr("Die Verbindung konnte nicht bestätigt werden.", "Could not send the connection answer."))
    }

    // A selected-pair event can precede the matching stats snapshot. Never send
    // during that gap. Bound the wait and fail immediately for a known relay.
    private fun verify(attempt: Int = 0, action: () -> Unit) {
        if (closed) return
        if (recovering) {
            main.postDelayed({ verify(attempt, action) }, 300)
            return
        }
        pc?.getStats { report -> post {
            val stats = report.statsMap
            val transport = stats.values.firstOrNull { it.type == "transport" && it.members["selectedCandidatePairId"] != null }
            val pair = stats[transport?.members?.get("selectedCandidatePairId") as? String]?.members
            val local = stats[pair?.get("localCandidateId") as? String]?.members?.get("candidateType") as? String
            val remote = stats[pair?.get("remoteCandidateId") as? String]?.members?.get("candidateType") as? String
            if (local == "relay" || remote == "relay") {
                close(tr("Weitergeleitete Verbindungen sind deaktiviert.", "Relayed connections are disabled."))
            } else if (!recovering && pair?.get("state") == "succeeded" && local in direct && remote in direct) {
                onRoute(tr("Direkt · ", "Direct · ") + local + " ↔ " + remote)
                action()
            } else if (attempt < 100) {
                main.postDelayed({ if (!closed) verify(attempt + 1, action) }, 300)
            } else {
                close(tr("Direkte Verbindung konnte nicht bestätigt werden.", "Direct route could not be verified."))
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
                    send(JSONObject().put("type", "hello").put("name", name).put("client", "Hero Dossier")
                        .put("initiativeVersion", 1).put("combatVersion", 1))
                    onStatus(tr("Warte auf den Spielleiter…", "Waiting for the game master…"))
                    main.removeCallbacks(timeout)
                    main.postDelayed(timeout, 120000)
                }
            }
            DataChannel.State.CLOSING, DataChannel.State.CLOSED -> close(tr("Der Tisch wurde geschlossen.", "The table closed."))
            else -> Unit
        }
    }

    private fun send(msg: JSONObject) = sendText(msg.toString())

    private fun sendText(text: String) {
        val bytes = ByteBuffer.wrap(text.toByteArray(Charsets.UTF_8))
        check(channel?.send(DataChannel.Buffer(bytes, false)) == true)
    }

    override fun onMessage(buffer: DataChannel.Buffer) {
        if (buffer.binary || buffer.data.remaining() > 16384) {
            post { close(tr("Ungültige Nachricht.", "Invalid data message.")) }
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
                        digitalTable = msg.optString("gameMode") == "digital"
                        supportsSheet = msg.optInt("sheetVersion") == 1
                        initiativeEnabled = msg.optInt("initiativeVersion") == 1
                        combatEnabled = msg.optInt("combatVersion") == 1
                        admitted = true
                        main.removeCallbacks(timeout)
                        onStatus(tr("Verbunden", "Connected"))
                    }
                    "combat" -> {
                        require(admitted && combatEnabled)
                        val prompt = CombatPrompt.parse(text)
                        val key = prompt.encounter + prompt.request
                        if (prompt.kind == "cancel") {
                            seenCombat.add(key)
                            combatInbox.removeAll { it.encounter == prompt.encounter && it.request == prompt.request }
                        } else if (seenCombat.add(key)) {
                            require(combatInbox.size < 64)
                            combatInbox.add(prompt)
                        }
                    }
                    "initiative", "cancelInitiative" -> {
                        require(admitted && initiativeEnabled)
                        val prompt = InitiativePrompt(msg.getString("encounter"), msg.getString("request"))
                        if (msg.getString("type") == "initiative") initiative = prompt
                        else if (initiative == prompt) initiative = null
                    }
                    "check" -> {
                        val id = msg.getInt("id")
                        require(admitted && id > last)
                        last = id
                        val value = Random.nextInt(1, 101)
                        send(JSONObject().put("type", "result").put("id", id).put("value", value))
                        onRoll(tr("Test $id · W100 ergab $value", "Check $id · D100 rolled $value"))
                    }
                    else -> close(tr("Unerwartete Nachricht vom Tisch.", "Unexpected table message."))
                }
            }
        }
    }

    fun finishCombat(prompt: CombatPrompt, fields: JSONObject? = null) {
        if (closed || !admitted || combatPrompt != prompt) return
        combatInbox.removeAt(0)
        if (fields != null) {
            fields.put("type","combatReply").put("encounter",prompt.encounter)
                .put("request",prompt.request).put("kind",prompt.kind)
            verify { send(fields) }
        }
    }

    fun answer(prompt: InitiativePrompt, result: RollRecord?, physical: Boolean) {
        if (closed || initiative != prompt || !admitted) return
        initiative = null
        val reply = JSONObject().put("type", "initiativeResult")
            .put("encounter", prompt.encounter).put("request", prompt.request)
        if (result == null) reply.put("declined", true)
        else {
            val die = result.dice.single()
            reply.put("die", die).put("physical", physical).put("modifier", result.modifier)
                .put("action", result.value - die - result.modifier).put("value", result.value)
            onRoll("Initiative · " + result.note)
        }
        verify { send(reply) }
    }

    fun updateSheet(sheet: LiveSheet?) {
        if (!admitted || !supportsSheet || closed || desiredSheet == sheet) return
        desiredSheet = sheet
        val revision = ++sheetRevision
        verify {
            // A revocation or newer edit supersedes any pending routing check.
            if (revision == sheetRevision && (sheet == null || sharing)) sendText(sheetMessage(sheet))
        }
    }

    fun sharesRollsFor(id: String?) = id == null || heroId == null || heroId == id

    fun share(roll: RollRecord, sides: Int, bonus: Int, multiplier: Int) {
        if (!admitted || closed || !sharesRollsFor(roll.heroId)) return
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

    fun leave() = close(tr("Du hast den Tisch verlassen.", "You left the table."))

    private fun close(reason: String) {
        if (closed) return
        closed = true
        combatInbox.clear()
        seenCombat.clear()
        initiative = null
        admitted = false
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
        when (state) {
            PeerConnectionState.DISCONNECTED -> if (!recovering) {
                recovering = true
                onStatus(tr("Verbindung unterbrochen. Warte auf das Netzwerk …", "Connection interrupted. Waiting for the network…"))
                main.postDelayed(lost, 30_000)
            }
            PeerConnectionState.CONNECTED -> if (recovering) {
                recovering = false
                main.removeCallbacks(lost)
                verify {
                    onStatus(if (admitted) tr("Verbunden", "Connected")
                        else tr("Warte auf den Spielleiter…", "Waiting for the game master…"))
                }
            }
            PeerConnectionState.FAILED, PeerConnectionState.CLOSED -> lost.run()
            else -> Unit
        }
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
