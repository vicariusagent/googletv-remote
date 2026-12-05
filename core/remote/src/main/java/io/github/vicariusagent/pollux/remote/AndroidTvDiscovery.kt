package io.github.vicariusagent.pollux.remote

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import io.github.vicariusagent.pollux.model.DeviceCapabilities
import io.github.vicariusagent.pollux.model.DeviceKind
import io.github.vicariusagent.pollux.model.PolluxDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/** Discovers Android TV Remote v2 endpoints over mDNS, separately from Cast discovery. */
class AndroidTvDiscovery(context: Context) {
    private val appContext = context.applicationContext
    private val nsd = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    suspend fun discover(scanDurationMs: Long = DEFAULT_SCAN_MS): List<PolluxDevice> =
        withContext(Dispatchers.IO) {
            val found = ConcurrentHashMap<String, PolluxDevice>()
            val resolving = ConcurrentHashMap.newKeySet<String>()
            val stopped = AtomicBoolean(false)
            val multicastLock = wifi.createMulticastLock("pollux-android-tv-discovery").apply {
                setReferenceCounted(false)
                acquire()
            }

            lateinit var listener: NsdManager.DiscoveryListener
            fun stop() {
                if (stopped.compareAndSet(false, true)) {
                    runCatching { nsd.stopServiceDiscovery(listener) }
                    if (multicastLock.isHeld) multicastLock.release()
                }
            }

            listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = stop()
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = stop()

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    found.entries.removeIf { it.value.name == serviceInfo.serviceName }
                }

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!serviceInfo.serviceType.trimEnd('.').equals(AndroidTvService.serviceType.trimEnd('.'), true)) return
                    val key = serviceInfo.serviceName
                    if (!resolving.add(key)) return
                    @Suppress("DEPRECATION")
                    nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            resolving.remove(key)
                        }

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            resolving.remove(key)
                            val host = info.host?.hostAddress ?: return
                            val id = "$host:${info.port}"
                            found[id] = PolluxDevice(
                                id = id,
                                name = info.serviceName.ifBlank { "Android TV" },
                                kind = DeviceKind.ANDROID_TV,
                                address = host,
                                capabilities = DeviceCapabilities(
                                    dpad = true, home = true, back = true, textInput = true
                                )
                            )
                        }
                    })
                }
            }

            try {
                nsd.discoverServices(AndroidTvService.serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                delay(scanDurationMs)
                found.values.sortedBy { it.name.lowercase() }
            } finally {
                stop()
            }
        }

    private companion object {
        const val DEFAULT_SCAN_MS = 7_000L
    }
}
