package com.fiz.clouddeck

import kotlinx.coroutines.*
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class FoundHost(val ip: String, val vendor: String)

class HostScanner {
    private val PORTS = listOf(47989, 47990, 47984, 9295, 9296)

    fun scan(callback: (List<FoundHost>) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val local = localIp()
            if (local == null) { withContext(Dispatchers.Main) { callback(emptyList()) }; return@launch }
            val prefix = local.substringBeforeLast('.')
            val found = mutableListOf<FoundHost>()
            val jobs = (1..254).map { i ->
                async {
                    val ip = "$prefix.$i"
                    probe(ip)?.let { v ->
                        synchronized(found) { found.add(FoundHost(ip, v)) }
                    }
                }
            }
            jobs.awaitAll()
            withContext(Dispatchers.Main) { callback(found) }
        }
    }

    private fun probe(ip: String): String? {
        for (port in PORTS) {
            try {
                Socket().use { s ->
                    s.connect(InetSocketAddress(ip, port), 200)
                    return when (port) {
                        47989, 47990, 47984 -> "Sunshine/Moonlight"
                        9295, 9296 -> "PS Remote Play"
                        else -> "Unknown"
                    }
                }
            } catch (e: Exception) {}
        }
        return null
    }

    private fun localIp(): String? {
        try {
            val nis = java.net.NetworkInterface.getNetworkInterfaces()
            for (ni in nis) {
                for (a in ni.inetAddresses) {
                    if (!a.isLoopbackAddress && a is java.net.Inet4Address) {
                        return a.hostAddress
                    }
                }
            }
        } catch (e: Exception) {}
        return null
    }
}
