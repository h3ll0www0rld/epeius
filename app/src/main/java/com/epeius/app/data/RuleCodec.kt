package com.epeius.app.data

object RuleCodec {
    private val NO_RESOLVE_TYPES = setOf("IP-CIDR", "IP-CIDR6", "GEOIP")

    private val MULTI_PART_SUFFIXES = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk", "me.uk",
        "com.cn", "net.cn", "org.cn", "gov.cn", "edu.cn",
        "com.hk", "org.hk", "edu.hk", "net.hk",
        "com.tw", "org.tw", "edu.tw", "net.tw",
        "co.jp", "ne.jp", "or.jp", "ac.jp", "go.jp",
        "com.au", "net.au", "org.au", "edu.au",
        "com.sg", "com.br", "co.kr", "com.tr", "com.mx",
        "co.nz", "co.in", "com.my", "com.vn", "com.ua",
        "com.ar", "com.co", "co.za"
    )

    private val IPV4_REGEX = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")

    fun supportsNoResolve(type: String): Boolean =
        type.uppercase() in NO_RESOLVE_TYPES

    fun isIpAddress(raw: String): Boolean {
        val cleaned = raw.trim().removePrefix("[").substringBefore("]")
        if (cleaned.isEmpty()) return false
        if (cleaned.contains(':')) {
            return cleaned.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }
        }
        if (!IPV4_REGEX.matches(cleaned)) return false
        return cleaned.split('.').all { seg ->
            val n = seg.toIntOrNull()
            n != null && n in 0..255
        }
    }

    fun extractRootDomain(rawHost: String): String {
        val trimmed = rawHost.trim()
        if (trimmed.isEmpty()) return ""
        val withoutBrackets = if (trimmed.startsWith('[')) {
            trimmed.removePrefix("[").substringBefore(']')
        } else {
            val colonCount = trimmed.count { it == ':' }
            if (colonCount == 1) trimmed.substringBefore(':') else trimmed
        }
        val normalized = withoutBrackets.lowercase().trimEnd('.')
        if (normalized.isEmpty() || isIpAddress(normalized)) return normalized

        val labels = normalized.split('.').filter { it.isNotEmpty() }
        if (labels.size <= 2) return labels.joinToString(".")
        val lastTwo = "${labels[labels.size - 2]}.${labels.last()}"
        return if (lastTwo in MULTI_PART_SUFFIXES && labels.size >= 3) {
            labels.takeLast(3).joinToString(".")
        } else {
            labels.takeLast(2).joinToString(".")
        }
    }

    fun formatRuleString(
        type: String,
        payload: String,
        proxy: String,
        noResolve: Boolean = false
    ): String {
        val upperType = type.trim().uppercase()
        val cleanProxy = proxy.trim()
        if (upperType == "MATCH") {
            return "MATCH,$cleanProxy"
        }
        val cleanPayload = payload.trim()
        return if (noResolve && supportsNoResolve(upperType)) {
            "$upperType,$cleanPayload,$cleanProxy,no-resolve"
        } else {
            "$upperType,$cleanPayload,$cleanProxy"
        }
    }

    fun insertRule(existing: List<String>, newRule: String, insertTop: Boolean): List<String> {
        val trimmed = newRule.trim()
        if (trimmed.isEmpty()) return existing
        if (insertTop) {
            return listOf(trimmed) + existing
        }
        val matchIdx = existing.indexOfFirst { it.trim().startsWith("MATCH,", ignoreCase = true) }
        return if (matchIdx >= 0) {
            existing.toMutableList().apply { add(matchIdx, trimmed) }
        } else {
            existing + trimmed
        }
    }

    fun moveRule(existing: List<String>, fromIndex: Int, toIndex: Int): List<String> {
        if (fromIndex !in existing.indices || toIndex !in existing.indices || fromIndex == toIndex) {
            return existing
        }
        val mutable = existing.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }
}
