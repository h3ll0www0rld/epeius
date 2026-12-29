package com.epeius.service

import android.net.NetworkCapabilities

internal data class PhysicalNetworkScore(
    val notSuspended: Boolean = true,
    val validated: Boolean = false,
    val notCaptivePortal: Boolean = true,
    val transportRank: Int = TRANSPORT_UNKNOWN
) : Comparable<PhysicalNetworkScore> {

    override fun compareTo(other: PhysicalNetworkScore): Int {
        val suspendedCmp = notSuspended.compareTo(other.notSuspended)
        if (suspendedCmp != 0) return suspendedCmp
        val validatedCmp = validated.compareTo(other.validated)
        if (validatedCmp != 0) return validatedCmp
        val portalCmp = notCaptivePortal.compareTo(other.notCaptivePortal)
        if (portalCmp != 0) return portalCmp
        return transportRank.compareTo(other.transportRank)
    }

    companion object {
        const val TRANSPORT_UNKNOWN = 0
        const val TRANSPORT_OTHER = 1
        const val TRANSPORT_CELLULAR = 2
        const val TRANSPORT_WIFI = 3
        const val TRANSPORT_ETHERNET = 4

        fun isUsablePhysical(caps: NetworkCapabilities?): Boolean =
            caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)

        fun fromCapabilities(caps: NetworkCapabilities?): PhysicalNetworkScore {
            if (caps == null) return PhysicalNetworkScore()
            val transportRank = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> TRANSPORT_ETHERNET
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> TRANSPORT_WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> TRANSPORT_CELLULAR
                else -> TRANSPORT_OTHER
            }
            return PhysicalNetworkScore(
                notSuspended = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED),
                validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                notCaptivePortal = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL),
                transportRank = transportRank
            )
        }
    }
}

internal data class NetworkSelectionChange<T : Any>(
    val previous: T?,
    val current: T?,
    val primaryChanged: Boolean,
    val shouldNotifyCore: Boolean
)

internal class PhysicalNetworkTracker<T : Any> {
    private val lock = Any()
    private val networks = LinkedHashMap<T, PhysicalNetworkScore>()
    private val confirmedByCallback = HashSet<T>()
    private var primary: T? = null
    private var hasHadPrimary: Boolean = false

    fun currentPrimary(): T? = synchronized(lock) { primary }

    fun seedInitialSnapshot(entries: Iterable<Pair<T, PhysicalNetworkScore>>): T? =
        synchronized(lock) {
            networks.clear()
            confirmedByCallback.clear()
            for ((net, score) in entries) {
                networks[net] = score
            }
            primary = selectBestLocked(null)
            hasHadPrimary = primary != null
            primary
        }

    fun pruneUnconfirmedMissing(currentlyLive: Set<T>): NetworkSelectionChange<T> =
        synchronized(lock) {
            val it = networks.keys.iterator()
            while (it.hasNext()) {
                val net = it.next()
                if (net !in confirmedByCallback && net !in currentlyLive) {
                    it.remove()
                }
            }
            val prev = primary
            val next = selectBestLocked(prev)
            primary = next
            if (next != null) hasHadPrimary = true
            NetworkSelectionChange(
                previous = prev,
                current = next,
                primaryChanged = prev != next,
                shouldNotifyCore = false
            )
        }

    fun onAvailableOrUpdated(network: T, score: PhysicalNetworkScore): NetworkSelectionChange<T> =
        synchronized(lock) {
            networks[network] = score
            confirmedByCallback.add(network)
            recomputeLocked()
        }

    fun onLost(network: T): NetworkSelectionChange<T> =
        synchronized(lock) {
            networks.remove(network)
            confirmedByCallback.remove(network)
            recomputeLocked()
        }

    fun clear() = synchronized(lock) {
        networks.clear()
        confirmedByCallback.clear()
        primary = null
        hasHadPrimary = false
    }

    private fun recomputeLocked(): NetworkSelectionChange<T> {
        val prev = primary
        val next = selectBestLocked(prev)
        val changed = prev != next
        val shouldNotify = changed && (prev != null || hasHadPrimary)
        primary = next
        if (next != null) {
            hasHadPrimary = true
        }
        return NetworkSelectionChange(
            previous = prev,
            current = next,
            primaryChanged = changed,
            shouldNotifyCore = shouldNotify
        )
    }

    private fun selectBestLocked(currentPrimary: T?): T? {
        if (networks.isEmpty()) return null
        var bestNetwork: T? = null
        var bestScore: PhysicalNetworkScore? = null
        for ((net, score) in networks) {
            if (bestScore == null) {
                bestNetwork = net
                bestScore = score
            } else {
                val cmp = score.compareTo(bestScore)
                if (cmp > 0 || (cmp == 0 && net == currentPrimary)) {
                    bestNetwork = net
                    bestScore = score
                }
            }
        }
        return bestNetwork
    }
}
