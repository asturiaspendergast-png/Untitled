package com.example.qaz.telemetry

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Honest connectivity & local loopback bridge probe using public Android ConnectivityManager
 * APIs (requires only normal ACCESS_NETWORK_STATE permission; zero MAC addresses or trackers).
 */
object NetworkConnectivityProbe {

    fun read(
        context: Context,
        localLlmPort: Int = 11434,
        probeLoopback: Boolean = true,
    ): NetworkConnectivitySnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkConnectivitySnapshot(
                statusReason = "ConnectivityManager unavailable",
            )

        return runCatching {
            val activeNet = cm.activeNetwork
            val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
            val linkProps = activeNet?.let { cm.getLinkProperties(it) }

            val hasActive = activeNet != null && caps != null
            val transport = when {
                caps == null -> "Offline"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
                else -> "Connected"
            }

            val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            val unmetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
            val iface = linkProps?.interfaceName?.takeIf { it.isNotBlank() }
            val dnsList = linkProps?.dnsServers
                ?.mapNotNull { it.hostAddress }
                ?.distinct()
                ?.take(3)
                .orEmpty()
            val localIps = linkProps?.linkAddresses
                ?.mapNotNull { addr ->
                    val inet = addr.address
                    if (inet is Inet4Address) "${inet.hostAddress}/${addr.prefixLength}" else null
                }
                ?.take(2)
                .orEmpty()

            val downKbps = caps?.linkDownstreamBandwidthKbps?.takeIf { it > 0 }
            val upKbps = caps?.linkUpstreamBandwidthKbps?.takeIf { it > 0 }

            val llmLoopbackOpen = if (probeLoopback) {
                probeTcpLoopbackPort(localLlmPort, timeoutMs = 120)
            } else {
                false
            }

            NetworkConnectivitySnapshot(
                hasActiveNetwork = hasActive,
                transportLabel = transport,
                validated = validated,
                unmetered = unmetered,
                interfaceName = iface,
                dnsServers = dnsList,
                ipv4Addresses = localIps,
                downstreamKbps = downKbps,
                upstreamKbps = upKbps,
                loopbackLlmPort = localLlmPort,
                loopbackLlmOpen = llmLoopbackOpen,
                statusReason = if (!hasActive) "No active default Android network" else null,
            )
        }.getOrElse { err ->
            NetworkConnectivitySnapshot(
                statusReason = "Connectivity probe error: ${err.message ?: err.javaClass.simpleName}",
            )
        }
    }

    fun probeTcpLoopbackPort(port: Int, timeoutMs: Int = 150): Boolean {
        if (port !in 1..65535) return false
        return runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress("127.0.0.1", port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    /**
     * Bounded TCP/DNS reachability check for QAZ terminal `qaz-ping` tool.
     * Supports `host` or `host:port` (defaults to port 443 for external hosts, 11434 for localhost).
     */
    fun pingHost(rawTarget: String, timeoutMs: Int = 1200): String {
        val cleaned = rawTarget.trim()
        if (cleaned.isEmpty()) return "Usage: qaz-ping <host[:port]>"
        val hostPart = cleaned.substringBefore(':').trim()
        val explicitPort = cleaned.substringAfter(':', "").toIntOrNull()
        val defaultPort = if (hostPart == "127.0.0.1" || hostPart.equals("localhost", ignoreCase = true)) 11434 else 443
        val targetPort = (explicitPort ?: defaultPort).coerceIn(1, 65535)

        val startNs = System.nanoTime()
        return runCatching {
            val addr = InetAddress.getByName(hostPart)
            val resolvedIp = addr.hostAddress ?: hostPart
            val tcpOpen = runCatching {
                Socket().use { sock ->
                    sock.connect(InetSocketAddress(addr, targetPort), timeoutMs)
                    true
                }
            }.getOrDefault(false)
            val icmpOrEcho = if (!tcpOpen) runCatching { addr.isReachable(timeoutMs) }.getOrDefault(false) else true
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            when {
                tcpOpen -> "PING $hostPart ($resolvedIp): TCP port $targetPort OPEN · ${elapsedMs}ms"
                icmpOrEcho -> "PING $hostPart ($resolvedIp): Host reachable (port $targetPort closed) · ${elapsedMs}ms"
                else -> "PING $hostPart ($resolvedIp): Timeout/Refused on port $targetPort after ${elapsedMs}ms"
            }
        }.getOrElse { err ->
            "PING $hostPart failed: ${err.message ?: err.javaClass.simpleName}"
        }
    }
}
