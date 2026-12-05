package io.github.vicariusagent.pollux.cast

import kotlinx.coroutines.flow.StateFlow

data class CastMediaSession(
    val deviceId: String,
    val deviceName: String,
    val title: String? = null,
    val subtitle: String? = null,
    val imageUrl: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

interface CastMediaProvider {
    val activeSession: StateFlow<CastMediaSession?>
    suspend fun startDiscovery()
    suspend fun play()
    suspend fun pause()
    suspend fun seekTo(positionMs: Long)
    suspend fun setVolume(volume: Float)
    suspend fun endSession()
}
