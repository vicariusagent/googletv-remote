package io.github.vicariusagent.pollux.remote

import io.github.vicariusagent.pollux.model.PolluxDevice
import io.github.vicariusagent.pollux.model.RemoteCommand
import kotlinx.coroutines.flow.StateFlow

sealed interface TvConnectionState {
    data object Disconnected : TvConnectionState
    data object Discovering : TvConnectionState
    data class Pairing(val device: PolluxDevice) : TvConnectionState
    data class Connecting(val device: PolluxDevice) : TvConnectionState
    data class Connected(val device: PolluxDevice) : TvConnectionState
    data class Failed(val reason: String) : TvConnectionState
}

interface TvRemoteProvider {
    val connectionState: StateFlow<TvConnectionState>
    suspend fun discover(): List<PolluxDevice>
    suspend fun pair(device: PolluxDevice, pin: String)
    suspend fun connect(device: PolluxDevice)
    suspend fun send(command: RemoteCommand)
    suspend fun sendText(text: String)
    suspend fun launchApp(appIdOrUrl: String)
    suspend fun disconnect()
}
