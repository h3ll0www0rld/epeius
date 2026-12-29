package com.epeius.app.data

import com.epeius.app.data.model.NaiveOptions
import com.epeius.app.data.model.ProxyNodeConfig
import java.net.URLDecoder
import java.util.Base64

object ProxyUriParser {

    fun parse(raw: String): ProxyNodeConfig? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()
        return runCatching {
            when {
                lower.startsWith("vless://") -> parseUrlProxy(text, "vless")
                lower.startsWith("trojan://") -> parseUrlProxy(text, "trojan")
                lower.startsWith("hysteria2://") || lower.startsWith("hy2://") ->
                    parseUrlProxy(text, "hysteria2")
                lower.startsWith("tuic://") -> parseTuic(text)
                lower.startsWith("vmess://") -> parseVmess(text)
                lower.startsWith("ss://") -> parseShadowsocks(text)
                lower.startsWith("socks5://") -> parseBasicProxy(text, "socks5")
                lower.startsWith("naive+https://") -> parseNaive(text, "https")
                lower.startsWith("naive+quic://") -> parseNaive(text, "quic")
                lower.startsWith("naive+http://") -> parseNaive(text, "http")
                lower.startsWith("http://") || lower.startsWith("https://") ->
                    parseBasicProxy(text, "http")
                else -> null
            }
        }.getOrNull()
    }

    private data class ParsedUri(
        val userInfo: String,
        val host: String,
        val port: Int?,
        val params: Map<String, String>,
        val fragment: String
    )

    private fun parseGenericUri(text: String): ParsedUri? {
        val afterScheme = text.substringAfter("://")
        val fragment = if (afterScheme.contains('#')) afterScheme.substringAfter('#').decodeUrl() else ""
        val withoutFragment = afterScheme.substringBefore('#')
        val queryStr = if (withoutFragment.contains('?')) withoutFragment.substringAfter('?') else ""
        val beforeQuery = withoutFragment.substringBefore('?').substringBefore('/')

        val atIdx = beforeQuery.lastIndexOf('@')
        val userInfo = if (atIdx >= 0) beforeQuery.substring(0, atIdx) else ""
        val authority = if (atIdx >= 0) beforeQuery.substring(atIdx + 1) else beforeQuery

        val (host, port) = splitHostPort(authority) ?: return null
        if (host.isBlank()) return null

        val params = linkedMapOf<String, String>()
        if (queryStr.isNotEmpty()) {
            queryStr.split('&').forEach { pair ->
                if (pair.isEmpty()) return@forEach
                val key = pair.substringBefore('=').decodeUrl()
                val valRaw = if (pair.contains('=')) pair.substringAfter('=').decodeUrl() else ""
                if (key.isNotEmpty()) params[key] = valRaw
            }
        }
        return ParsedUri(userInfo, host, port, params, fragment)
    }

    private fun splitHostPort(hostPort: String): Pair<String, Int?>? {
        val trimmed = hostPort.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith('[')) {
            val closeIdx = trimmed.indexOf(']')
            if (closeIdx < 0) return null
            val host = trimmed.substring(1, closeIdx)
            val rest = trimmed.substring(closeIdx + 1)
            val port = if (rest.startsWith(':')) {
                rest.substring(1).toIntOrNull() ?: return null
            } else null
            return host to port
        }
        val colonIdx = trimmed.lastIndexOf(':')
        return if (colonIdx >= 0) {
            val port = trimmed.substring(colonIdx + 1).toIntOrNull() ?: return null
            trimmed.substring(0, colonIdx) to port
        } else {
            trimmed to null
        }
    }

    private fun parseAlpn(raw: String?): List<String> =
        raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun parseUrlProxy(text: String, type: String): ProxyNodeConfig? {
        val u = parseGenericUri(text) ?: return null
        val port = u.port?.takeIf { it in 1..65535 } ?: 443
        val decodedUser = u.userInfo.decodeUrl()
        val p = u.params
        val security = p["security"].orEmpty()
        val sni = p["sni"] ?: p["peer"] ?: ""
        val insecure = p["insecure"] == "1" || p["allowInsecure"] == "1"
        val network = p["type"].orEmpty().ifBlank { "tcp" }.lowercase()
        val flow = p["flow"].orEmpty()
        val path = p["path"].orEmpty()
        val host = p["host"].orEmpty()
        val tls = when (type) {
            "trojan", "hysteria2" -> true
            else -> security.equals("tls", true) || security.equals("reality", true)
        }
        val tfo = p["tfo"].equals("true", true) || p["tfo"] == "1"
        val packetEncoding = if (type == "vless") {
            when (p["packetEncoding"]?.lowercase()) {
                "xudp" -> "xudp"
                "packetaddr", "packet" -> "packetaddr"
                else -> ""
            }
        } else ""
        val supportMlkem = p["support-x25519mlkem768"].equals("true", true) ||
            p["support-x25519mlkem768"] == "1"
        val isVlessXhttp = type == "vless" && network == "xhttp"
        val xhttpExtra = if (isVlessXhttp) parseXhttpExtra(p["extra"]) else ParsedXhttpExtra()
        return ProxyNodeConfig(
            name = u.fragment.ifBlank { u.host },
            type = type,
            server = u.host,
            port = port,
            tfo = tfo,
            uuid = if (type == "vless") decodedUser else "",
            password = if (type != "vless") decodedUser else "",
            tls = tls,
            sni = sni,
            skipCertVerify = insecure,
            network = network,
            flow = flow,
            packetEncoding = packetEncoding,
            clientFingerprint = p["fp"].orEmpty(),
            alpn = parseAlpn(p["alpn"]),
            realityPublicKey = p["pbk"].orEmpty(),
            realityShortId = p["sid"].orEmpty(),
            realitySupportX25519Mlkem768 = supportMlkem,
            wsPath = if (network == "ws") path else "",
            wsHost = if (network == "ws") host else "",
            grpcServiceName = if (network == "grpc") p["serviceName"].orEmpty() else "",
            h2Path = if (network == "h2") path else "",
            h2Host = if (network == "h2") host else "",
            xhttpPath = if (isVlessXhttp) path else "",
            xhttpHost = if (isVlessXhttp) host else "",
            xhttpMode = if (isVlessXhttp) p["mode"].orEmpty() else "",
            xhttpNoGrpcHeader = xhttpExtra.noGrpcHeader,
            xhttpPaddingBytes = xhttpExtra.paddingBytes,
            xhttpReuseSettings = xhttpExtra.reuseSettings,
            obfs = if (type == "hysteria2") p["obfs"].orEmpty() else "",
            obfsPassword = if (type == "hysteria2") p["obfs-password"].orEmpty() else ""
        )
    }

    private fun parseTuic(text: String): ProxyNodeConfig? {
        val u = parseGenericUri(text) ?: return null
        val port = u.port?.takeIf { it in 1..65535 } ?: 443
        val parts = u.userInfo.split(":", limit = 2)
        return ProxyNodeConfig(
            name = u.fragment.ifBlank { u.host },
            type = "tuic",
            server = u.host,
            port = port,
            uuid = parts.getOrElse(0) { "" }.decodeUrl(),
            password = parts.getOrElse(1) { "" }.decodeUrl(),
            tls = true,
            sni = u.params["sni"].orEmpty(),
            skipCertVerify = u.params["allow_insecure"] == "1" || u.params["insecure"] == "1",
            alpn = parseAlpn(u.params["alpn"])
        )
    }

    private fun parseVmess(text: String): ProxyNodeConfig? {
        val encoded = text.substringAfter("vmess://").substringBefore('#').trim()
        val decoded = decodeBase64Flexible(encoded) ?: return null
        val fields = parseFlatJsonObject(decoded) ?: return null
        val server = fields["add"]?.takeIf { it.isNotBlank() } ?: return null
        val port = fields["port"]?.toIntOrNull() ?: 443
        val name = fields["ps"].orEmpty().ifBlank { server }
        val tls = fields["tls"].equals("tls", ignoreCase = true)
        val net = fields["net"].orEmpty().ifBlank { "tcp" }.lowercase()
        val cipher = fields["scy"].orEmpty().ifBlank { "auto" }
        val path = fields["path"].orEmpty()
        val host = fields["host"].orEmpty()
        return ProxyNodeConfig(
            name = name,
            type = "vmess",
            server = server,
            port = port,
            uuid = fields["id"].orEmpty(),
            cipher = cipher,
            tls = tls,
            sni = fields["sni"].orEmpty(),
            network = net,
            clientFingerprint = fields["fp"].orEmpty(),
            alpn = parseAlpn(fields["alpn"]),
            wsPath = if (net == "ws") path else "",
            wsHost = if (net == "ws") host else "",
            grpcServiceName = if (net == "grpc") path else "",
            h2Path = if (net == "h2") path else "",
            h2Host = if (net == "h2") host else ""
        )
    }

    private fun parseShadowsocks(text: String): ProxyNodeConfig? {
        val body = text.substringAfter("ss://")
        val fragment = if (body.contains('#')) body.substringAfter('#').decodeUrl() else ""
        val withoutFragment = body.substringBefore('#')
        val queryStr = if (withoutFragment.contains('?')) withoutFragment.substringAfter('?') else ""
        val corePart = withoutFragment.substringBefore('?').substringBefore('/')
        val (plugin, pluginOpts) = parseSsPlugin(queryStr)

        val atIdx = corePart.lastIndexOf('@')
        val (creds, hostPort) = if (atIdx < 0) {
            val decoded = decodeBase64Flexible(corePart) ?: return null
            val subAt = decoded.lastIndexOf('@')
            if (subAt < 0) return null
            decoded.substring(0, subAt) to decoded.substring(subAt + 1)
        } else {
            val rawCreds = corePart.substring(0, atIdx)
            val c = if (rawCreds.contains(':')) {
                val sep = rawCreds.indexOf(':')
                rawCreds.substring(0, sep).decodeUrl() + ":" + rawCreds.substring(sep + 1).decodeUrl()
            } else {
                decodeBase64Flexible(rawCreds) ?: rawCreds.decodeUrl()
            }
            c to corePart.substring(atIdx + 1)
        }
        val (server, port) = splitHostPort(hostPort) ?: return null
        if (server.isBlank() || port == null || port !in 1..65535) return null
        return ProxyNodeConfig(
            name = fragment.ifBlank { server },
            type = "ss",
            server = server,
            port = port,
            cipher = creds.substringBefore(':'),
            password = creds.substringAfter(':'),
            plugin = plugin,
            pluginOpts = pluginOpts
        )
    }

    private fun parseSsPlugin(queryStr: String): Pair<String, Map<String, String>> {
        if (queryStr.isBlank()) return "" to emptyMap()
        val rawPlugin = queryStr.split('&')
            .firstOrNull { it.startsWith("plugin=") }
            ?.substringAfter("plugin=")
            ?.decodeUrl()
            ?.takeIf { it.isNotBlank() } ?: return "" to emptyMap()
        val parts = rawPlugin.split(';').filter { it.isNotBlank() }
        if (parts.isEmpty()) return "" to emptyMap()
        val rawName = parts.first().trim()
        val isLegacyObfs = rawName == "obfs-local" || rawName == "simple-obfs"
        val normalizedName = if (isLegacyObfs) "obfs" else rawName
        val opts = linkedMapOf<String, String>()
        parts.drop(1).forEach { seg ->
            val rawKey = seg.substringBefore('=').trim()
            val value = if (seg.contains('=')) seg.substringAfter('=').trim() else "true"
            val key = if (isLegacyObfs) {
                when (rawKey) {
                    "obfs" -> "mode"
                    "obfs-host" -> "host"
                    else -> rawKey
                }
            } else rawKey
            if (key.isNotEmpty()) opts[key] = value
        }
        return normalizedName to opts
    }

    private fun parseNaive(text: String, schemeProtocol: String): ProxyNodeConfig? {
        val u = parseGenericUri(text) ?: return null
        val defaultPort = if (schemeProtocol == "http") 80 else 443
        val port = u.port?.takeIf { it in 1..65535 } ?: defaultPort
        val parts = u.userInfo.split(":", limit = 2)
        val proto = u.params["protocol"]?.lowercase()?.takeIf { it in setOf("https", "quic", "http") }
            ?: schemeProtocol
        val uotRaw = u.params["udp-over-tcp"] ?: u.params["uot"]
        val uot = uotRaw.equals("true", true) || uotRaw == "1"
        val uotVer = u.params["udp-over-tcp-version"]?.toIntOrNull()?.takeIf { it == 1 || it == 2 } ?: 0
        val extraHeaders = u.params["extra-headers"].orEmpty()
        return ProxyNodeConfig(
            name = u.fragment.ifBlank { u.host },
            type = "naive",
            server = u.host,
            port = port,
            udp = uot,
            username = parts.getOrElse(0) { "" }.decodeUrl(),
            password = parts.getOrElse(1) { "" }.decodeUrl(),
            tls = proto != "http",
            sni = if (proto != "http") (u.params["sni"] ?: u.params["peer"] ?: "") else "",
            naive = NaiveOptions(
                protocol = proto,
                udpOverTcp = uot,
                udpOverTcpVersion = uotVer,
                extraHeaders = extraHeaders
            )
        )
    }

    private fun parseBasicProxy(text: String, type: String): ProxyNodeConfig? {
        val u = parseGenericUri(text) ?: return null
        val port = u.port?.takeIf { it in 1..65535 } ?: if (type == "socks5") 1080 else 8080
        val parts = u.userInfo.split(":", limit = 2)
        return ProxyNodeConfig(
            name = u.fragment.ifBlank { u.host },
            type = type,
            server = u.host,
            port = port,
            username = parts.getOrElse(0) { "" }.decodeUrl(),
            password = parts.getOrElse(1) { "" }.decodeUrl(),
            tls = text.lowercase().startsWith("https://")
        )
    }

    private fun decodeBase64Flexible(value: String): String? = runCatching {
        val normalized = value.trim().replace('-', '+').replace('_', '/')
        val padded = when (normalized.length % 4) {
            2 -> "$normalized=="
            3 -> "$normalized="
            else -> normalized
        }
        String(Base64.getDecoder().decode(padded), Charsets.UTF_8)
    }.getOrNull()

    private fun String.decodeUrl(): String = runCatching {
        URLDecoder.decode(this, Charsets.UTF_8.name())
    }.getOrDefault(this)
}
