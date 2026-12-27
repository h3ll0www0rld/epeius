package com.epeius.app.data

import com.epeius.app.data.model.XhttpReuseSettings

internal data class ParsedXhttpExtra(
    val noGrpcHeader: Boolean = false,
    val paddingBytes: String = "",
    val reuseSettings: XhttpReuseSettings = XhttpReuseSettings()
)

internal fun parseXhttpExtra(raw: String?): ParsedXhttpExtra {
    if (raw.isNullOrBlank()) return ParsedXhttpExtra()
    val extra = parseFlatJsonObject(raw) ?: return ParsedXhttpExtra()
    val xmux = extra["xmux"]?.let(::parseFlatJsonObject).orEmpty()
    val reuse = XhttpReuseSettings(
        maxConcurrency = xmux["maxConcurrency"].orEmpty(),
        maxConnections = xmux["maxConnections"].orEmpty(),
        cMaxReuseTimes = xmux["cMaxReuseTimes"].orEmpty(),
        hMaxRequestTimes = xmux["hMaxRequestTimes"].orEmpty(),
        hMaxReusableSecs = xmux["hMaxReusableSecs"].orEmpty(),
        hKeepAlivePeriod = xmux["hKeepAlivePeriod"]?.toIntOrNull()?.takeIf { it > 0 } ?: 0
    )
    return ParsedXhttpExtra(
        noGrpcHeader = extra["noGRPCHeader"].equals("true", ignoreCase = true),
        paddingBytes = extra["xPaddingBytes"].orEmpty(),
        reuseSettings = reuse
    )
}

internal fun parseFlatJsonObject(src: String): Map<String, String>? {
    val s = src.trim()
    if (!s.startsWith('{') || !s.endsWith('}')) return null
    val out = linkedMapOf<String, String>()
    var i = 1
    fun skipWs() {
        while (i < s.length && s[i].isWhitespace()) i++
    }
    fun readStr(): String? {
        if (i >= s.length || s[i] != '"') return null
        i++
        val sb = StringBuilder()
        while (i < s.length) {
            val c = s[i++]
            if (c == '"') return sb.toString()
            if (c == '\\' && i < s.length) {
                when (val esc = s[i++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val code = if (i + 4 <= s.length) s.substring(i, i + 4).toIntOrNull(16) else null
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 4
                        } else {
                            sb.append("\\u")
                        }
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(c)
            }
        }
        return null
    }
    while (i < s.length) {
        skipWs()
        if (i >= s.length || s[i] == '}') break
        val key = readStr() ?: return null
        skipWs()
        if (i >= s.length || s[i] != ':') return null
        i++
        skipWs()
        val value = if (i < s.length && s[i] == '"') {
            readStr() ?: return null
        } else {
            val start = i
            var depth = 0
            var inString = false
            var escaped = false
            while (i < s.length) {
                val c = s[i]
                if (inString) {
                    if (escaped) {
                        escaped = false
                    } else if (c == '\\') {
                        escaped = true
                    } else if (c == '"') {
                        inString = false
                    }
                } else {
                    when {
                        c == '"' -> inString = true
                        c == '{' || c == '[' -> depth++
                        c == '}' || c == ']' -> {
                            if (depth == 0) break
                            depth--
                        }
                        c == ',' && depth == 0 -> break
                    }
                }
                i++
            }
            s.substring(start, i).trim().takeIf { it != "null" }.orEmpty()
        }
        out[key] = value
        skipWs()
        if (i < s.length && s[i] == ',') i++
    }
    return out
}
