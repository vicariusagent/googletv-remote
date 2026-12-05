package io.github.vicariusagent.pollux.remote

import android.content.Context
import io.github.vicariusagent.pollux.model.DeviceKind
import io.github.vicariusagent.pollux.model.PolluxDevice
import io.github.vicariusagent.pollux.model.RemoteCommand
import io.github.vicariusagent.pollux.remote.protocol.AndroidTvRemoteV2Client
import io.github.vicariusagent.pollux.remote.protocol.ConnectionStatus
import io.github.vicariusagent.pollux.remote.protocol.IRemoteController
import io.github.vicariusagent.pollux.remote.protocol.RemoteKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/** Adapts the Android TV Remote v2 client to Pollux's capability-oriented provider API. */
class AndroidTvRemoteProvider(
    context: Context,
    private val scope: CoroutineScope
) : TvRemoteProvider {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("pollux_remote_connection", Context.MODE_PRIVATE)
    private val client: IRemoteController = AndroidTvRemoteV2Client(appContext, scope)
    private val mutableState = MutableStateFlow<TvConnectionState>(TvConnectionState.Disconnected)
    override val connectionState: StateFlow<TvConnectionState> = mutableState.asStateFlow()

    @Volatile
    private var activeDevice: PolluxDevice? = null
    private var reconnectJob: Job? = null
    @Volatile
    private var pairingAttemptActive = false

    /** True while an explicit connect or reconnect attempt is being started. */
    @Volatile
    private var connectionRequested = false

    /** Distinguishes a user-requested disconnect from a dropped socket. */
    @Volatile
    private var userDisconnected = false

    init {
        scope.launch {
            client.status.collect { status ->
                val device = activeDevice
                mutableState.value = when (status) {
                    ConnectionStatus.Disconnected -> {
                        if (device != null && !connectionRequested && !pairingAttemptActive && !userDisconnected) {
                            scheduleReconnect(device)
                            TvConnectionState.Connecting(device)
                        } else {
                            TvConnectionState.Disconnected
                        }
                    }
                    is ConnectionStatus.Connecting -> device?.let { TvConnectionState.Connecting(it) }
                        ?: TvConnectionState.Disconnected
                    is ConnectionStatus.NeedsPairing -> {
                        pairingAttemptActive = true
                        reconnectJob?.cancel()
                        device?.let { TvConnectionState.Pairing(it) } ?: TvConnectionState.Disconnected
                    }
                    is ConnectionStatus.Connected -> {
                        pairingAttemptActive = false
                        connectionRequested = false
                        userDisconnected = false
                        reconnectJob?.cancel()
                        val connected = device?.copy(name = status.deviceName) ?: PolluxDevice(
                            id = status.host,
                            name = status.deviceName,
                            kind = DeviceKind.ANDROID_TV,
                            address = status.host
                        )
                        activeDevice = connected
                        TvConnectionState.Connected(connected)
                    }
                    is ConnectionStatus.Error -> {
                        connectionRequested = false
                        if (!pairingAttemptActive && !userDisconnected && device != null) scheduleReconnect(device)
                        TvConnectionState.Failed(status.message)
                    }
                }
            }
        }
    }

    fun release() { client.disconnect() }

    fun reconnectLastDevice() {
        val host = preferences.getString("last_host", null) ?: return
        val name = preferences.getString("last_name", "Google TV") ?: "Google TV"
        val id = preferences.getString("last_id", host) ?: host
        scope.launch {
            runCatching {
                connect(PolluxDevice(id, name, DeviceKind.ANDROID_TV, host))
            }
        }
    }

    override suspend fun discover(): List<PolluxDevice> = AndroidTvDiscovery(appContext).discover()

    private fun scheduleReconnect(device: PolluxDevice) {
        if (reconnectJob?.isActive == true) return
        val host = device.address ?: return
        reconnectJob = scope.launch {
            var attempt = 0
            while (activeDevice?.id == device.id && attempt < ReconnectPolicy.MAX_ATTEMPTS) {
                delay(ReconnectPolicy.delayBeforeAttempt(attempt))
                if (activeDevice?.id != device.id || pairingAttemptActive) break
                connectionRequested = true
                runCatching { client.connect(host) }
                val outcome = withTimeoutOrNull(RECONNECT_ATTEMPT_TIMEOUT_MS) {
                    client.status.first {
                        it is ConnectionStatus.Connected ||
                            it is ConnectionStatus.NeedsPairing ||
                            it is ConnectionStatus.Error
                    }
                }
                if (outcome is ConnectionStatus.Connected || outcome is ConnectionStatus.NeedsPairing) break
                client.disconnect()
                connectionRequested = false
                attempt++
            }
            if (activeDevice?.id == device.id &&
                client.status.value !is ConnectionStatus.Connected &&
                client.status.value !is ConnectionStatus.NeedsPairing
            ) {
                mutableState.value = TvConnectionState.Failed(
                    "Could not reconnect to ${device.name}. Check that the TV is on and retry."
                )
            }
        }
    }

    override suspend fun connect(device: PolluxDevice) {
        val host = device.address ?: throw IllegalArgumentException("The selected TV has no network address")
        reconnectJob?.cancel()
        pairingAttemptActive = false
        connectionRequested = true
        userDisconnected = false
        activeDevice = device
        preferences.edit()
            .putString("last_host", host)
            .putString("last_name", device.name)
            .putString("last_id", device.id)
            .apply()
        mutableState.value = TvConnectionState.Connecting(device)
        client.connect(host)
    }

    override suspend fun pair(device: PolluxDevice, pin: String) {
        val host = device.address ?: throw IllegalArgumentException("The selected TV has no network address")
        pairingAttemptActive = true
        connectionRequested = true
        userDisconnected = false
        reconnectJob?.cancel()
        activeDevice = device
        if (client.status.value !is ConnectionStatus.NeedsPairing) {
            client.connect(host)
            withTimeout(PAIRING_READY_TIMEOUT_MS) {
                client.status.first {
                    it is ConnectionStatus.NeedsPairing ||
                        it is ConnectionStatus.Connected ||
                        it is ConnectionStatus.Error
                }
            }
        }

        when (val status = client.status.value) {
            is ConnectionStatus.NeedsPairing -> client.finishPairing(pin)
            is ConnectionStatus.Connected -> return
            is ConnectionStatus.Error -> throw IllegalStateException(status.message)
            else -> throw IllegalStateException("TV pairing did not become ready")
        }

        val result = withTimeout(CONNECTION_TIMEOUT_MS) {
            client.status.first { it is ConnectionStatus.Connected || it is ConnectionStatus.Error }
        }
        if (result is ConnectionStatus.Error) throw IllegalStateException(result.message)
    }

    override suspend fun send(command: RemoteCommand) {
        val key = when (command) {
            RemoteCommand.UP -> RemoteKey.DPAD_UP
            RemoteCommand.DOWN -> RemoteKey.DPAD_DOWN
            RemoteCommand.LEFT -> RemoteKey.DPAD_LEFT
            RemoteCommand.RIGHT -> RemoteKey.DPAD_RIGHT
            RemoteCommand.SELECT -> RemoteKey.DPAD_CENTER
            RemoteCommand.BACK -> RemoteKey.BACK
            RemoteCommand.HOME -> RemoteKey.HOME
            RemoteCommand.PLAY_PAUSE -> RemoteKey.MEDIA_PLAY_PAUSE
            RemoteCommand.REWIND -> RemoteKey.MEDIA_REWIND
            RemoteCommand.FAST_FORWARD -> RemoteKey.MEDIA_FAST_FORWARD
            RemoteCommand.VOLUME_UP -> RemoteKey.VOLUME_UP
            RemoteCommand.VOLUME_DOWN -> RemoteKey.VOLUME_DOWN
            RemoteCommand.MUTE -> RemoteKey.VOLUME_MUTE
            RemoteCommand.POWER -> RemoteKey.POWER
        }
        client.sendKey(key)
    }

    override suspend fun sendText(text: String) {
        client.sendText(text)
    }

    override suspend fun launchApp(appIdOrUrl: String) {
        client.launchApp(appIdOrUrl)
    }

    val supportsVoice: Boolean
        get() = client.supportsVoice

    suspend fun startVoice(): Int? = client.startVoice()

    fun acceptVoice(sessionId: Int) = client.acceptVoice(sessionId)

    val voiceRequests
        get() = client.voiceRequests

    fun sendVoice(samples: ByteArray, length: Int) = client.sendVoice(samples, length)

    fun endVoice() = client.endVoice()

    val voiceEnded
        get() = client.voiceEnded

    override suspend fun disconnect() {
        reconnectJob?.cancel()
        pairingAttemptActive = false
        connectionRequested = false
        userDisconnected = true
        activeDevice = null
        client.disconnect()
        preferences.edit().remove("last_host").remove("last_name").remove("last_id").apply()
        mutableState.value = TvConnectionState.Disconnected
    }

    private companion object {
        const val PAIRING_READY_TIMEOUT_MS = 12_000L
        const val CONNECTION_TIMEOUT_MS = 20_000L
        const val RECONNECT_ATTEMPT_TIMEOUT_MS = 15_000L
    }
}
