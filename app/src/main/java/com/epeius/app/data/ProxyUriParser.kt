package com.epeius.app.data

import android.net.Uri
import android.util.Base64
import com.epeius.app.data.model.ProxyNodeConfig
import org.json.JSONObject
import java.net.URLDecoder

object ProxyUriParser {

    fun parse(raw: String): ProxyNodeConfig? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()
        return runCatching {
            when {
                lower.startsWith("vless://") -> parseVlessOrTrojan(text, "vless")
                lower.startsWith("trojan://") -> parseVlessOrTrojan(text, "trojan")
                lower.startsWith("hysteria2://") || lower.startsWith("hy2://") ->
                    parseVlessOrTrojan(text, "hysteria2")
                lower.startsWith("tuic://") -> parseTuic(text)
                lower.startsWith("vmess://") -> parseVmess(text)
                lower.startsWith("ss://") -> parseShadowsocks(text)
                lower.startsWith("socks5://") -> parseBasicProxy(text, "socks5")
                lower.startsWith("http://") || lower.startsWith("https://") ->
                    parseBasicProxy(text, "http")
                else -> null
            }
        }.getOrNull()
    }

    private fun parseVlessOrTrojan(text: String, type: String): ProxyNodeConfig? {
        val uri = Uri.parse(text)
        val server = uri.host ?: return null
        val port = uri.port.takeIf { it > 0 } ?: 443
        val userInfo = uri.userInfo.orEmpty()
        val name = uri.fragment?.decodeUrl().orEmpty().ifBlank { server }
        val security = uri.getQueryParameter("security").orEmpty()
        val sni = uri.getQueryParameter("sni")
            ?: uri.getQueryParameter("peer")
            ?: ""
        val insecure = uri.getQueryParameter("insecure") == "1" ||
            uri.getQueryParameter("allowInsecure") == "1"
        val network = uri.getQueryParameter("type").orEmpty().ifBlank { "tcp" }
        val flow = uri.getQueryParameter("flow").orEmpty()
        val tls = when (type) {
            "trojan", "hysteria2" -> true
            else -> security.equals("tls", true) || security.equals("reality", true)
        }
        return ProxyNodeConfig(
            name = name,
            type = type,
            server = server,
            port = port,
            uuid = if (type == "vless") userInfo else "",
            password = if (type != "vless") userInfo else "",
            tls = tls,
            sni = sni,
            skipCertVerify = insecure,
            network = network,
            flow = flow
        )
    }

    private fun parseTuic(text: String): ProxyNodeConfig? {
        val uri = Uri.parse(text)
        val server = uri.host ?: return null
        val port = uri.port.takeIf { it > 0 } ?: 443
        val userInfo = uri.userInfo.orEmpty()
        val parts = userInfo.split(":", limit = 2)
        val name = uri.fragment?.decodeUrl().orEmpty().ifBlank { server }
        return ProxyNodeConfig(
            name = name,
            type = "tuic",
            server = server,
            port = port,
            uuid = parts.getOrElse(0) { "" },
            password = parts.getOrElse(1) { "" },
            tls = true,
            sni = uri.getQueryParameter("sni").orEmpty(),
            skipCertVerify = uri.getQueryParameter("allow_insecure") == "1"
        )
    }

    private fun parseVmess(text: String): ProxyNodeConfig? {
        val encoded = text.substringAfter("vmess://").trim()
        val decoded = decodeBase64Flexible(encoded) ?: return null
        val json = JSONObject(decoded)
        val server = json.optString("add").takeIf { it.isNotBlank() } ?: return null
        val port = json.optString("port").toIntOrNull() ?: json.optInt("port", 443)
        val name = json.optString("ps").ifBlank { server }
        val tls = json.optString("tls").equals("tls", ignoreCase = true)
        val net = json.optString("net").ifBlank { "tcp" }
        val cipher = json.optString("scy").ifBlank { "auto" }
        return ProxyNodeConfig(
            name = name,
            type = "vmess",
            server = server,
            port = port,
            uuid = json.optString("id"),
            cipher = cipher,
            tls = tls,
            sni = json.optString("sni"),
            network = net
        )
    }

    private fun parseShadowsocks(text: String): ProxyNodeConfig? {
        val body = text.substringAfter("ss://")
        val fragment = if (body.contains('#')) body.substringAfter('#').decodeUrl() else ""
        val withoutFragment = body.substringBefore('#').substringBefore('?')
        val atIdx = withoutFragment.lastIndexOf('@')
        if (atIdx < 0) {
            val decoded = decodeBase64Flexible(withoutFragment) ?: return null
            val subAt = decoded.lastIndexOf('@')
            if (subAt < 0) return null
            val creds = decoded.substring(0, subAt)
            val hostPort = decoded.substring(subAt + 1)
            val server = hostPort.substringBeforeLast(':').trim('[', ']')
            val port = hostPort.substringAfterLast(':').toIntOrNull() ?: return null
            return ProxyNodeConfig(
                name = fragment.ifBlank { server },
                type = "ss",
                server = server,
                port = port,
                cipher = creds.substringBefore(':'),
                password = creds.substringAfter(':')
            )
        }
        val rawCreds = withoutFragment.substring(0, atIdx)
        val creds = if (rawCreds.contains(':')) {
            rawCreds.decodeUrl()
        } else {
            decodeBase64Flexible(rawCreds) ?: rawCreds
        }
        val hostPort = withoutFragment.substring(atIdx + 1)
        val server = hostPort.substringBeforeLast(':').trim('[', ']')
        val port = hostPort.substringAfterLast(':').toIntOrNull() ?: return null
        return ProxyNodeConfig(
            name = fragment.ifBlank { server },
            type = "ss",
            server = server,
            port = port,
            cipher = creds.substringBefore(':'),
            password = creds.substringAfter(':')
        )
    }

    private fun parseBasicProxy(text: String, type: String): ProxyNodeConfig? {
        val uri = Uri.parse(text)
        val server = uri.host ?: return null
        val port = uri.port.takeIf { it > 0 } ?: if (type == "socks5") 1080 else 8080
        val userInfo = uri.userInfo.orEmpty()
        val parts = userInfo.split(":", limit = 2)
        val name = uri.fragment?.decodeUrl().orEmpty().ifBlank { server }
        return ProxyNodeConfig(
            name = name,
            type = type,
            server = server,
            port = port,
            username = parts.getOrElse(0) { "" }.decodeUrl(),
            password = parts.getOrElse(1) { "" }.decodeUrl(),
            tls = text.lowercase().startsWith("https://")
        )
    }

    private fun decodeBase64Flexible(value: String): String? = runCatching {
        val normalized = value.replace('-', '+').replace('_', '/')
        val padded = when (normalized.length % 4) {
            2 -> "$normalized=="
            3 -> "$normalized="
            else -> normalized
        }
        String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
    }.getOrNull()

    private fun String.decodeUrl(): String = runCatching {
        URLDecoder.decode(this, Charsets.UTF_8.name())
    }.getOrDefault(this)
}
