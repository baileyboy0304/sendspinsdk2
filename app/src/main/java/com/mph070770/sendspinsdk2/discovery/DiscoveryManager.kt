package com.mph070770.sendspinsdk2.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class DiscoveredService(
    val name: String,
    val host: String,
    val port: Int,
    val path: String = "/sendspin",
) {
    val websocketUrl: String
        get() = "ws://$host:$port$path"
}

class DiscoveryManager(context: Context) {
    private val nsdManager = context.getSystemService(NsdManager::class.java)

    fun discoverSendspinServers(): Flow<List<DiscoveredService>> = callbackFlow {
        val services = linkedMapOf<String, DiscoveredService>()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                close(IllegalStateException("Server discovery failed: $errorCode"))
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                close(IllegalStateException("Stopping discovery failed: $errorCode"))
            }

            override fun onDiscoveryStarted(serviceType: String?) = Unit
            override fun onDiscoveryStopped(serviceType: String?) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit

                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        val host = resolved.host?.hostAddress ?: return
                        val path = resolved.attributes["path"]
                            ?.toString(Charsets.UTF_8)
                            ?.takeIf { it.isNotBlank() }
                            ?.let { if (it.startsWith('/')) it else "/$it" }
                            ?: "/sendspin"
                        val item = DiscoveredService(resolved.serviceName, host, resolved.port, path)
                        services[item.websocketUrl] = item
                        trySend(services.values.toList())
                    }
                })
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                services.entries.removeIf { (_, value) -> value.name == serviceInfo.serviceName }
                trySend(services.values.toList())
            }
        }

        nsdManager.discoverServices("_sendspin-server._tcp", NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose { nsdManager.stopServiceDiscovery(listener) }
    }
}
