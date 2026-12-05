package io.github.vicariusagent.pollux.cast

import android.content.Context
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Adapter around the official Cast Sender SDK. */
class GoogleCastMediaProvider(context: Context) : CastMediaProvider {
    private val castContext = CastContext.getSharedInstance(context.applicationContext)
    private val mutableSession = MutableStateFlow<CastMediaSession?>(null)
    override val activeSession: StateFlow<CastMediaSession?> = mutableSession.asStateFlow()
    private var observedClient: RemoteMediaClient? = null

    private val mediaListener = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() = refresh()
        override fun onMetadataUpdated() = refresh()
    }

    private val sessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) = Unit
        override fun onSessionStarted(session: CastSession, sessionId: String) = attach(session)
        override fun onSessionStartFailed(session: CastSession, error: Int) = refresh()
        override fun onSessionEnding(session: CastSession) = Unit
        override fun onSessionEnded(session: CastSession, error: Int) = detach()
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = attach(session)
        override fun onSessionResumeFailed(session: CastSession, error: Int) = refresh()
        override fun onSessionSuspended(session: CastSession, reason: Int) = refresh()
    }

    init {
        castContext.sessionManager.addSessionManagerListener(sessionListener, CastSession::class.java)
        castContext.sessionManager.currentCastSession?.let(::attach)
    }

    fun release() {
        runCatching { observedClient?.unregisterCallback(mediaListener) }
        observedClient = null
        runCatching {
            castContext.sessionManager.removeSessionManagerListener(sessionListener, CastSession::class.java)
        }
        mutableSession.value = null
    }

    override suspend fun startDiscovery() {
        // CastContext manages discovery based on Activity lifecycle, dialog visibility and recovery.
        refresh()
    }

    override suspend fun play() {
        runCatching { observedClient()?.play() }
        refresh()
    }

    override suspend fun pause() {
        runCatching { observedClient()?.pause() }
        refresh()
    }

    override suspend fun seekTo(positionMs: Long) {
        runCatching { observedClient()?.seek(positionMs.coerceAtLeast(0L)) }
    }

    override suspend fun setVolume(volume: Float) {
        runCatching {
            castContext.sessionManager.currentCastSession?.setVolume(volume.coerceIn(0f, 1f).toDouble())
        }
    }

    override suspend fun endSession() {
        runCatching { castContext.sessionManager.endCurrentSession(true) }
        detach()
    }

    private fun observedClient(): RemoteMediaClient? =
        castContext.sessionManager.currentCastSession?.remoteMediaClient

    private fun attach(session: CastSession) {
        val client = session.remoteMediaClient
        if (observedClient !== client) {
            runCatching { observedClient?.unregisterCallback(mediaListener) }
            observedClient = client
            runCatching { client?.registerCallback(mediaListener) }
        }
        refresh()
    }

    private fun detach() {
        observedClient?.unregisterCallback(mediaListener)
        observedClient = null
        mutableSession.value = null
    }

    private fun refresh() {
        runCatching {
            val session = castContext.sessionManager.currentCastSession
            val client = session?.remoteMediaClient
            if (session == null || client == null) {
                mutableSession.value = null
                return
            }
            val status = client.mediaStatus
            val info = status?.mediaInfo
            val device = session.castDevice
            mutableSession.value = CastMediaSession(
                deviceId = device?.deviceId.orEmpty(),
                deviceName = device?.friendlyName ?: "Cast device",
                title = info?.metadata?.getString(com.google.android.gms.cast.MediaMetadata.KEY_TITLE),
                subtitle = info?.metadata?.getString(com.google.android.gms.cast.MediaMetadata.KEY_SUBTITLE),
                imageUrl = info?.metadata?.images?.firstOrNull()?.url?.toString(),
                isPlaying = status?.playerState == MediaStatus.PLAYER_STATE_PLAYING,
                positionMs = client.approximateStreamPosition.coerceAtLeast(0L),
                durationMs = info?.streamDuration?.coerceAtLeast(0L) ?: 0L
            )
        }.onFailure {
            mutableSession.value = null
        }
    }
}
