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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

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

    init {
        scope.launch {
            client.status.collect { status ->
                val device = activeDevice
                mutableState.value = when (status) {
                    ConnectionStatus.Disconnected -> TvConnectionState.Disconnected
                    is ConnectionStatus.Connecting -> device?.let { TvConnectionState.Connecting(it) }
                        ?: TvConnectionState.Disconnected
                    is ConnectionStatus.NeedsPairing -> device?.let { TvConnectionState.Pairing(it) }
                        ?: TvConnectionState.Disconnected
                    is ConnectionStatus.Connected -> {
                        val connected = device?.copy(name = status.deviceName) ?: PolluxDevice(
                            id = status.host,
                            name = status.deviceName,
                            kind = DeviceKind.ANDROID_TV,
                            address = status.host
                        )
                        activeDevice = connected
                        TvConnectionState.Connected(connected)
                    }
                    is ConnectionStatus.Error -> TvConnectionState.Failed(status.message)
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

    override suspend fun connect(device: PolluxDevice) {
        val host = device.address ?: throw IllegalArgumentException("The selected TV has no network address")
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

    override suspend fun disconnect() {
        client.disconnect()
        preferences.edit().remove("last_host").remove("last_name").remove("last_id").apply()
        activeDevice = null
        mutableState.value = TvConnectionState.Disconnected
    }

    private companion object {
        const val PAIRING_READY_TIMEOUT_MS = 12_000L
        const val CONNECTION_TIMEOUT_MS = 20_000L
    }
}
