package com.epeius.app.data

import androidx.compose.runtime.Immutable

enum class DnsProtocol(val label: String, val scheme: String) {
    DOH("DoH", "https"),
    DOT("DoT", "tls"),
    DOQ("DoQ", "quic"),
    UDP("UDP", "udp"),
    DHCP("DHCP", "dhcp");

    companion object {
        fun fromScheme(scheme: String): DnsProtocol =
            entries.firstOrNull { it.scheme.equals(scheme, ignoreCase = true) } ?: UDP
    }
}

@Immutable
data class DnsServerSpec(
    val protocol: DnsProtocol,
    val host: String,
    val path: String = "",
    val policy: String = "",
    val h3: Boolean = false,
    val ecs: String = "",
    val skipCertVerify: Boolean = false,
    val extraParams: Map<String, String> = emptyMap()
)

@Immutable
data class DnsPreset(
    val label: String,
    val spec: DnsServerSpec
)

val DnsPresets = listOf(
    DnsPreset("AliDNS", DnsServerSpec(DnsProtocol.DOH, "dns.alidns.com", path = "/dns-query", h3 = true)),
    DnsPreset("DNSPod", DnsServerSpec(DnsProtocol.DOH, "doh.pub", path = "/dns-query")),
    DnsPreset("Cloudflare", DnsServerSpec(DnsProtocol.DOH, "cloudflare-dns.com", path = "/dns-query", h3 = true)),
    DnsPreset("Google", DnsServerSpec(DnsProtocol.DOH, "dns.google", path = "/dns-query", h3 = true)),
    DnsPreset("Quad9", DnsServerSpec(DnsProtocol.DOH, "dns.quad9.net", path = "/dns-query")),
    DnsPreset("System", DnsServerSpec(DnsProtocol.DHCP, "system"))
)

object DnsUrlCodec {
    private const val DEFAULT_DOH_PATH = "/dns-query"

    fun parse(raw: String): DnsServerSpec {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return DnsServerSpec(DnsProtocol.UDP, "")
        }

        val hashIdx = trimmed.indexOf('#')
        val mainPart = if (hashIdx >= 0) trimmed.substring(0, hashIdx).trim() else trimmed
        val fragment = if (hashIdx >= 0) trimmed.substring(hashIdx + 1).trim() else ""

        var policy = ""
        var h3 = false
        var ecs = ""
        var skipCertVerify = false
        val extra = linkedMapOf<String, String>()

        if (fragment.isNotEmpty()) {
            fragment.split('&').forEachIndexed { idx, seg ->
                val part = seg.trim()
                if (part.isEmpty()) return@forEachIndexed
                val eqIdx = part.indexOf('=')
                if (eqIdx < 0) {
                    if (idx == 0 && policy.isEmpty()) {
                        policy = part
                    } else {
                        extra[part] = ""
                    }
                } else {
                    val k = part.substring(0, eqIdx).trim()
                    val v = part.substring(eqIdx + 1).trim()
                    when (k.lowercase()) {
                        "h3" -> h3 = v.equals("true", ignoreCase = true) || v == "1"
                        "ecs" -> ecs = v
                        "skip-cert-verify" -> skipCertVerify = v.equals("true", ignoreCase = true) || v == "1"
                        else -> extra[k] = v
                    }
                }
            }
        }

        if (mainPart.equals("system", ignoreCase = true)) {
            return DnsServerSpec(
                protocol = DnsProtocol.DHCP,
                host = "system",
                policy = policy,
                h3 = false,
                ecs = ecs,
                skipCertVerify = false,
                extraParams = extra
            )
        }

        val schemeSep = mainPart.indexOf("://")
        val protocol: DnsProtocol
        val remainder: String
        if (schemeSep > 0) {
            protocol = DnsProtocol.fromScheme(mainPart.substring(0, schemeSep))
            remainder = mainPart.substring(schemeSep + 3)
        } else {
            protocol = DnsProtocol.UDP
            remainder = mainPart
        }

        val (host, path) = if (protocol == DnsProtocol.DOH) {
            splitHostAndPath(remainder)
        } else {
            remainder.trimEnd('/') to ""
        }

        return DnsServerSpec(
            protocol = protocol,
            host = host,
            path = if (protocol == DnsProtocol.DOH) path.ifEmpty { DEFAULT_DOH_PATH } else "",
            policy = policy,
            h3 = protocol == DnsProtocol.DOH && h3,
            ecs = ecs,
            skipCertVerify = skipCertVerify,
            extraParams = extra
        )
    }

    fun build(spec: DnsServerSpec): String {
        val host = spec.host.trim()
        if (host.isEmpty()) return ""

        val base = when (spec.protocol) {
            DnsProtocol.DHCP -> {
                if (host.equals("system", ignoreCase = true)) "system"
                else "dhcp://${host.removePrefix("dhcp://")}"
            }
            DnsProtocol.DOH -> {
                val cleanHost = host.removePrefix("https://").trimEnd('/')
                val rawPath = spec.path.trim()
                val normalizedPath = when {
                    rawPath.isEmpty() -> DEFAULT_DOH_PATH
                    rawPath.startsWith("/") -> rawPath
                    else -> "/$rawPath"
                }
                if (cleanHost.contains('/') && !cleanHost.startsWith('[')) {
                    "https://$cleanHost"
                } else {
                    "https://$cleanHost$normalizedPath"
                }
            }
            DnsProtocol.DOT -> "tls://${host.removePrefix("tls://").trimEnd('/')}"
            DnsProtocol.DOQ -> "quic://${host.removePrefix("quic://").trimEnd('/')}"
            DnsProtocol.UDP -> "udp://${host.removePrefix("udp://").trimEnd('/')}"
        }

        val fragParts = buildList {
            if (spec.policy.isNotBlank()) add(spec.policy.trim())
            if (spec.protocol == DnsProtocol.DOH && spec.h3) add("h3=true")
            if (spec.ecs.isNotBlank()) add("ecs=${spec.ecs.trim()}")
            if (spec.protocol in setOf(DnsProtocol.DOH, DnsProtocol.DOT, DnsProtocol.DOQ) && spec.skipCertVerify) {
                add("skip-cert-verify=true")
            }
            spec.extraParams.forEach { (k, v) ->
                if (k.isNotBlank()) {
                    add(if (v.isEmpty()) k else "$k=$v")
                }
            }
        }

        return if (fragParts.isEmpty()) base else "$base#${fragParts.joinToString("&")}"
    }

    private fun splitHostAndPath(authorityAndPath: String): Pair<String, String> {
        val s = authorityAndPath.trim()
        val slashIdx = if (s.startsWith('[')) {
            val closeBracket = s.indexOf(']')
            if (closeBracket >= 0) s.indexOf('/', closeBracket + 1) else s.indexOf('/')
        } else {
            s.indexOf('/')
        }
        return if (slashIdx < 0) {
            s to ""
        } else {
            s.substring(0, slashIdx) to s.substring(slashIdx)
        }
    }
}
