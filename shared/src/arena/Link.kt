package arena

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.wearable.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

data class Peer(
    val name: String = "",
    val id: String = "",
    val online: Boolean = false,
    val problem: String = "",
)

interface WatchConnectionManager {
    val peer: StateFlow<Peer>
    val messages: SharedFlow<MotionEvent>

    fun send(event: MotionEvent)

    fun reconnect()
}

/** Both apps listen only while visible. One peer owns a live session. */
class Link(context: Context, private val scope: CoroutineScope) :
    WatchConnectionManager, MessageClient.OnMessageReceivedListener {
    private val nodes = Wearable.getNodeClient(context)
    private val client = Wearable.getMessageClient(context)
    private val ids = RecentIds()
    override val peer = MutableStateFlow(Peer())
    override val messages = MutableSharedFlow<MotionEvent>(extraBufferCapacity = 128)
    private var beat: Job? = null
    private var last = -TIMEOUT
    private var packet: (() -> MotionEvent)? = null

    fun start(heartbeat: () -> MotionEvent) {
        packet = heartbeat
        reconnect()
        beat?.cancel()
        beat =
            scope.launch {
                while (isActive) {
                    if (SystemClock.elapsedRealtime() - last >= TIMEOUT) {
                        if (peer.value.online) Log.i("MotionArena", "Peer timed out")
                        peer.value = peer.value.copy(online = false)
                        discover()
                    }
                    send(heartbeat())
                    delay(HEARTBEAT)
                }
            }
    }

    fun stop() {
        beat?.cancel()
        packet = null
        last = -TIMEOUT
        peer.value = peer.value.copy(online = false)
        client.removeListener(this)
    }

    private fun discover() {
        scope.launch {
            runCatching { nodes.connectedNodes.await() }
                .onSuccess { devices ->
                    if (peer.value.online) return@onSuccess
                    val node = devices.firstOrNull { it.isNearby } ?: devices.firstOrNull()
                    peer.value = node?.let { Peer(it.displayName, it.id) } ?: Peer()
                    // Probe all paired nodes until one replies on the game path.
                    packet?.invoke()?.bytes()?.let { payload ->
                        devices.forEach { client.sendMessage(it.id, PATH, payload) }
                    }
                }
                .onFailure { problem(it) }
        }
    }

    private fun problem(error: Throwable) {
        if (error is CancellationException) return
        Log.w("MotionArena", "Wearable Data Layer", error)
        peer.value = Peer(problem = "Check Google Play services and pairing")
    }

    override fun reconnect() {
        client.addListener(this).addOnFailureListener(::problem)
        discover()
    }

    override fun send(event: MotionEvent) {
        val node = peer.value.id
        if (node.isNotEmpty())
            client.sendMessage(node, PATH, event.bytes()).addOnFailureListener {
                Log.w("MotionArena", "Message delivery failed", it)
            }
    }

    override fun onMessageReceived(message: MessageEvent) {
        if (message.path != PATH || packet == null) return
        val event = MotionEvent.parse(message.data) ?: return
        val state = peer.value
        if ((state.online && state.id != message.sourceNodeId) || !ids.fresh(event.eventId)) return
        last = SystemClock.elapsedRealtime()
        if (!state.online) {
            Log.i("MotionArena", "Controller link ready")
            peer.value =
                Peer(
                    if (state.id == message.sourceNodeId) state.name else message.sourceNodeId,
                    message.sourceNodeId,
                    true,
                )
            packet?.invoke()?.let(::send)
        }
        messages.tryEmit(event)
    }
}
