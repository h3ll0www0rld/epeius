package com.epeius.service

internal object TunAddressMath {

    fun pickSubnetDnsIpv4(ip: String, prefixLength: Int): String? {
        val addr = parseIpv4(ip) ?: return null
        return when (prefixLength) {
            in 1..30 -> {
                val hostBits = 32 - prefixLength
                val mask = (0xFFFFFFFFu shl hostBits)
                val network = addr and mask
                val broadcast = network or mask.inv()
                val firstHost = network + 1u
                val lastHost = broadcast - 1u
                val chosen = if (addr in firstHost until lastHost) addr + 1u else firstHost
                formatIpv4(chosen)
            }
            31 -> formatIpv4(addr xor 1u)
            else -> null
        }
    }

    private fun parseIpv4(ip: String): UInt? {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return null
        var acc = 0u
        for (part in parts) {
            if (part.isEmpty()) return null
            val v = part.toUIntOrNull() ?: return null
            if (v > 255u) return null
            acc = (acc shl 8) or v
        }
        return acc
    }

    private fun formatIpv4(value: UInt): String =
        "${(value shr 24) and 0xFFu}.${(value shr 16) and 0xFFu}.${(value shr 8) and 0xFFu}.${value and 0xFFu}"
}
