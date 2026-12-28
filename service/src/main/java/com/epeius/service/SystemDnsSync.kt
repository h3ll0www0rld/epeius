package com.epeius.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import java.net.Inet6Address

internal object SystemDnsSync {

    fun formatDnsServersCsv(lp: LinkProperties?): String {
        val addrs = lp?.dnsServers ?: return ""
        return addrs.asSequence()
            .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
            .mapNotNull { addr ->
                val raw = addr.hostAddress?.substringBefore('%')?.trim().orEmpty()
                when {
                    raw.isEmpty() -> null
                    addr is Inet6Address -> "[$raw]:53"
                    else -> "$raw:53"
                }
            }
            .distinct()
            .joinToString(",")
    }

    fun resolveActiveDnsCsv(context: Context): String {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return ""
        val active = cm.activeNetwork?.takeIf {
            PhysicalNetworkScore.isUsablePhysical(cm.getNetworkCapabilities(it))
        }
        @Suppress("DEPRECATION")
        val others = cm.allNetworks.asSequence()
            .mapNotNull { net ->
                if (net == active) return@mapNotNull null
                val caps = cm.getNetworkCapabilities(net)
                if (!PhysicalNetworkScore.isUsablePhysical(caps)) return@mapNotNull null
                net to PhysicalNetworkScore.fromCapabilities(caps)
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .toList()
        val candidates = buildList {
            if (active != null) add(active)
            addAll(others)
        }
        for (net in candidates) {
            val csv = formatDnsServersCsv(runCatching { cm.getLinkProperties(net) }.getOrNull())
            if (csv.isNotEmpty()) return csv
        }
        return ""
    }
}
