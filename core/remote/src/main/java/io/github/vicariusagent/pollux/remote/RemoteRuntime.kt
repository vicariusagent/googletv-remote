package io.github.vicariusagent.pollux.remote

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Process-wide remote controller shared by the activity and Floating Remote service. */
object RemoteRuntime {
    @Volatile
    private var instance: AndroidTvRemoteProvider? = null

    @Synchronized
    fun get(context: Context): AndroidTvRemoteProvider {
        instance?.let { return it }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        return AndroidTvRemoteProvider(context.applicationContext, scope).also {
            instance = it
            it.reconnectLastDevice()
        }
    }
}
