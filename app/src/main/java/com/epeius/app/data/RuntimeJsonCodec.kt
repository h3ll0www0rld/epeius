package com.epeius.app.data

import com.epeius.app.data.model.ConnectionUi
import com.epeius.app.data.model.LogEntryUi
import com.epeius.app.data.model.LogLevel
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.data.model.ProxyNameReplaceRule
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.data.model.ProxyProviderOverride
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import com.epeius.app.data.model.RuleUi
import com.epeius.app.data.model.XhttpReuseSettings
import org.json.JSONArray
import org.json.JSONObject

internal data class LogDelta(
    val epoch: Long,
    val latestId: Long,
    val reset: Boolean,
    val entries: List<LogEntryUi>
)

internal object RuntimeJsonCodec {
    fun proxyToJson(p: ProxyNodeConfig): JSONObject = JSONObject().apply {
        put("name", p.name)
        put("type", p.type)
        put("server", p.server)
        put("port", p.port)
        put("udp", p.udp)
        put("tfo", p.tfo)
        put("uuid", p.uuid)
        put("password", p.password)
        put("cipher", p.cipher)
        put("tls", p.tls)
        put("sni", p.sni)
        put("skipCertVerify", p.skipCertVerify)
        put("network", p.network)
        put("flow", p.flow)
        put("packetEncoding", p.packetEncoding)
        put("username", p.username)
        put("privateKey", p.privateKey)
        put("publicKey", p.publicKey)
        put("clientFingerprint", p.clientFingerprint)
        put("alpn", JSONArray(p.alpn))
        put("realityPublicKey", p.realityPublicKey)
        put("realityShortId", p.realityShortId)
        put("realitySupportX25519Mlkem768", p.realitySupportX25519Mlkem768)
        put("wsPath", p.wsPath)
        put("wsHost", p.wsHost)
        put("grpcServiceName", p.grpcServiceName)
        put("h2Path", p.h2Path)
        put("h2Host", p.h2Host)
        put("xhttpPath", p.xhttpPath)
        put("xhttpHost", p.xhttpHost)
        put("xhttpMode", p.xhttpMode)
        put("xhttpNoGrpcHeader", p.xhttpNoGrpcHeader)
        put("xhttpPaddingBytes", p.xhttpPaddingBytes)
        put("xhttpReuseSettings", xhttpReuseToJson(p.xhttpReuseSettings))
        put("obfs", p.obfs)
        put("obfsPassword", p.obfsPassword)
        put("plugin", p.plugin)
        put("pluginOpts", JSONObject(p.pluginOpts))
    }

    private fun xhttpReuseToJson(rs: XhttpReuseSettings): JSONObject = JSONObject().apply {
        put("maxConcurrency", rs.maxConcurrency)
        put("maxConnections", rs.maxConnections)
        put("cMaxReuseTimes", rs.cMaxReuseTimes)
        put("hMaxRequestTimes", rs.hMaxRequestTimes)
        put("hMaxReusableSecs", rs.hMaxReusableSecs)
        put("hKeepAlivePeriod", rs.hKeepAlivePeriod)
    }

    fun parseXhttpReuseSettings(o: JSONObject?): XhttpReuseSettings =
        if (o == null) XhttpReuseSettings() else XhttpReuseSettings(
            maxConcurrency = o.optString("maxConcurrency"),
            maxConnections = o.optString("maxConnections"),
            cMaxReuseTimes = o.optString("cMaxReuseTimes"),
            hMaxRequestTimes = o.optString("hMaxRequestTimes"),
            hMaxReusableSecs = o.optString("hMaxReusableSecs"),
            hKeepAlivePeriod = o.optInt("hKeepAlivePeriod", 0)
        )

    fun providerToJson(p: ProxyProviderUi): JSONObject = JSONObject().apply {
        put("name", p.name)
        put("vehicleType", p.vehicleType)
        put("url", p.url)
        put("path", p.path)
        put("proxy", p.proxy)
        put("interval", p.interval)
        put("healthCheckEnable", p.healthCheckEnable)
        put("healthCheckUrl", p.healthCheckUrl)
        put("healthCheckInterval", p.healthCheckInterval)
        put("filter", p.filter)
        put("excludeFilter", p.excludeFilter)
        put("override", overrideToJson(p.override))
    }

    private fun overrideToJson(ov: ProxyProviderOverride): JSONObject = JSONObject().apply {
        ov.tfo?.let { put("tfo", it) }
        ov.udp?.let { put("udp", it) }
        ov.udpOverTcp?.let { put("udpOverTcp", it) }
        ov.skipCertVerify?.let { put("skipCertVerify", it) }
        put("nameCertVerify", ov.nameCertVerify)
        put("dialerProxy", ov.dialerProxy)
        put("ipVersion", ov.ipVersion)
        put("up", ov.up)
        put("down", ov.down)
        put("additionalPrefix", ov.additionalPrefix)
        put("additionalSuffix", ov.additionalSuffix)
        put("proxyName", JSONArray().apply {
            ov.proxyName.forEach { rule ->
                put(JSONObject().apply {
                    put("pattern", rule.pattern)
                    put("target", rule.target)
                })
            }
        })
        put("overrideExpr", JSONArray(ov.overrideExpr))
    }

    private fun parseOverride(o: JSONObject?): ProxyProviderOverride {
        if (o == null) return ProxyProviderOverride()
        val pnArr = o.optJSONArray("proxyName")
        val proxyName = if (pnArr != null) {
            List(pnArr.length()) { i ->
                val item = pnArr.getJSONObject(i)
                ProxyNameReplaceRule(
                    pattern = item.optString("pattern"),
                    target = item.optString("target")
                )
            }
        } else emptyList()
        return ProxyProviderOverride(
            tfo = o.optNullableBool("tfo"),
            udp = o.optNullableBool("udp"),
            udpOverTcp = o.optNullableBool("udpOverTcp"),
            skipCertVerify = o.optNullableBool("skipCertVerify"),
            nameCertVerify = o.optString("nameCertVerify"),
            dialerProxy = o.optString("dialerProxy"),
            ipVersion = o.optString("ipVersion"),
            up = o.optString("up"),
            down = o.optString("down"),
            additionalPrefix = o.optString("additionalPrefix"),
            additionalSuffix = o.optString("additionalSuffix"),
            proxyName = proxyName,
            overrideExpr = o.optStringList("overrideExpr")
        )
    }

    fun proxyGroupToJson(g: ProxyGroupConfig): JSONObject = JSONObject().apply {
        put("name", g.name)
        put("type", g.type)
        put("proxies", JSONArray(g.proxies))
        put("use", JSONArray(g.use))
        put("icon", g.icon)
        put("hidden", g.hidden)
        put("disableUdp", g.disableUdp)
        put("emptyFallback", g.emptyFallback)
        put("includeAll", g.includeAll)
        put("includeAllProxies", g.includeAllProxies)
        put("includeAllProviders", g.includeAllProviders)
        put("filter", g.filter)
        put("excludeFilter", g.excludeFilter)
        put("excludeType", g.excludeType)
        put("url", g.url)
        put("interval", g.interval)
        put("timeout", g.timeout)
        put("lazy", g.lazy)
        put("expectedStatus", g.expectedStatus)
        put("maxFailedTimes", g.maxFailedTimes)
        put("tolerance", g.tolerance)
        put("defaultSelected", g.defaultSelected)
        put("strategy", g.strategy)
        put("hashKey", g.hashKey)
    }

    private fun parseNodeList(o: JSONObject): List<ProxyNodeUi> {
        val nodesArr = o.optJSONArray("nodes") ?: JSONArray()
        return List(nodesArr.length()) { j ->
            val no = nodesArr.getJSONObject(j)
            ProxyNodeUi(
                name = no.optString("name"),
                protocol = no.optString("protocol"),
                delayMs = if (no.isNull("delayMs")) null else no.optInt("delayMs")
            )
        }
    }

    fun parseGroups(jsonStr: String): List<ProxyGroupUi> {
        val arr = JSONArray(jsonStr)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ProxyGroupUi(
                name = o.optString("name"),
                type = o.optString("type"),
                selected = o.optString("selected"),
                icon = o.optString("icon").ifBlank { null },
                nodes = parseNodeList(o)
            )
        }
    }

    fun parseProviderObject(o: JSONObject): ProxyProviderUi = ProxyProviderUi(
        name = o.optString("name"),
        vehicleType = o.optString("vehicleType", "http"),
        url = o.optString("url"),
        path = o.optString("path"),
        proxy = o.optString("proxy"),
        interval = o.optInt("interval", 3600),
        healthCheckEnable = o.optBoolean("healthCheckEnable", false),
        healthCheckUrl = o.optString("healthCheckUrl", "https://www.gstatic.com/generate_204"),
        healthCheckInterval = o.optInt("healthCheckInterval", 300),
        filter = o.optString("filter"),
        excludeFilter = o.optString("excludeFilter"),
        override = parseOverride(o.optJSONObject("override")),
        nodeCount = o.optInt("nodeCount", 0),
        updatedAt = o.optString("updatedAt", "--:--"),
        nodes = parseNodeList(o)
    )

    fun parseProviders(jsonStr: String): List<ProxyProviderUi> {
        val arr = JSONArray(jsonStr)
        return List(arr.length()) { i -> parseProviderObject(arr.getJSONObject(i)) }
    }

    fun ruleProviderToJson(p: RuleProviderUi): JSONObject = JSONObject().apply {
        put("name", p.name)
        put("behavior", p.behavior)
        put("format", p.format)
        put("vehicleType", p.vehicleType)
        put("url", p.url)
        put("path", p.path)
        put("proxy", p.proxy)
        put("interval", p.interval)
    }

    fun rulesToJsonArray(rules: List<String>): JSONArray = JSONArray().apply {
        rules.forEach { put(it) }
    }

    fun parseRules(jsonStr: String): List<RuleUi> {
        val arr = JSONArray(jsonStr)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            RuleUi(
                index = o.optInt("index", i),
                type = o.optString("type"),
                payload = o.optString("payload"),
                proxy = o.optString("proxy"),
                noResolve = o.optBoolean("noResolve", false),
                raw = o.optString("raw")
            )
        }
    }

    fun parseRuleProviders(jsonStr: String): List<RuleProviderUi> {
        val arr = JSONArray(jsonStr)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            RuleProviderUi(
                name = o.optString("name"),
                behavior = o.optString("behavior", "domain"),
                format = o.optString("format", "mrs"),
                vehicleType = o.optString("vehicleType", "http"),
                url = o.optString("url"),
                path = o.optString("path"),
                proxy = o.optString("proxy"),
                interval = o.optInt("interval", 86400),
                ruleCount = o.optInt("ruleCount", 0),
                updatedAt = o.optString("updatedAt", "--:--")
            )
        }
    }

    fun parseConnections(jsonStr: String): List<ConnectionUi> {
        val arr = JSONArray(jsonStr)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ConnectionUi(
                id = o.optString("id"),
                host = o.optString("host"),
                destinationIp = o.optString("destinationIp"),
                port = o.optInt("port", 0),
                network = o.optString("network", "TCP"),
                rule = o.optString("rule"),
                chain = o.optStringList("chain"),
                uploadBytes = o.optLong("uploadBytes", 0),
                downloadBytes = o.optLong("downloadBytes", 0),
                process = o.optString("process"),
                startTime = o.optString("startTime")
            )
        }
    }

    fun parseLogs(jsonStr: String): List<LogEntryUi> =
        parseLogArray(JSONArray(jsonStr))

    fun parseLogsDelta(jsonStr: String): LogDelta {
        val obj = JSONObject(jsonStr)
        val arr = obj.optJSONArray("entries") ?: JSONArray()
        return LogDelta(
            epoch = obj.optLong("epoch", 0L),
            latestId = obj.optLong("latestId", 0L),
            reset = obj.optBoolean("reset", false),
            entries = parseLogArray(arr)
        )
    }

    private fun parseLogArray(arr: JSONArray): List<LogEntryUi> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val level = when (o.optString("level").uppercase()) {
            "DEBUG" -> LogLevel.DEBUG
            "WARNING", "WARN" -> LogLevel.WARNING
            "ERROR" -> LogLevel.ERROR
            else -> LogLevel.INFO
        }
        LogEntryUi(
            id = o.optLong("id", i.toLong()),
            timestamp = o.optString("timestamp"),
            level = level,
            payload = o.optString("payload")
        )
    }

}

internal fun <T> reorderByNames(list: List<T>, names: List<String>, nameOf: (T) -> String): List<T> {
    val map = list.associateBy(nameOf)
    val out = ArrayList<T>(list.size)
    val used = HashSet<String>()
    names.forEach { n -> if (used.add(n)) map[n]?.let(out::add) }
    list.forEach { item -> if (used.add(nameOf(item))) out.add(item) }
    return out
}

internal fun JSONObject.optNullableBool(key: String): Boolean? =
    if (has(key) && !isNull(key)) optBoolean(key) else null

internal fun JSONObject.optStringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return List(arr.length()) { i -> arr.optString(i) }
}

internal fun JSONObject.optStringMap(key: String): Map<String, String> {
    val obj = optJSONObject(key) ?: return emptyMap()
    val map = linkedMapOf<String, String>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        map[k] = obj.optString(k)
    }
    return map
}
