package com.epeius.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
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
        val isPhysical = { caps: NetworkCapabilities? ->
            caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        }
        val active = cm.activeNetwork?.takeIf { isPhysical(cm.getNetworkCapabilities(it)) }
        val candidates = buildList {
            if (active != null) add(active)
            @Suppress("DEPRECATION")
            cm.allNetworks.forEach { net ->
                if (net != active && isPhysical(cm.getNetworkCapabilities(net))) {
                    add(net)
                }
            }
        }
        for (net in candidates) {
            val csv = formatDnsServersCsv(runCatching { cm.getLinkProperties(net) }.getOrNull())
            if (csv.isNotEmpty()) return csv
        }
        return ""
    }
}
