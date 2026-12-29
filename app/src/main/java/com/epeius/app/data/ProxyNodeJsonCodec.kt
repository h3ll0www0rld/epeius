package com.epeius.app.data

import com.epeius.app.data.model.NaiveOptions
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.SudokuHttpMaskConfig
import com.epeius.app.data.model.SudokuOptions
import com.epeius.app.data.model.XhttpReuseSettings
import org.json.JSONArray
import org.json.JSONObject

internal object ProxyNodeJsonCodec {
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
        put("sudoku", sudokuToJson(p.sudoku))
        put("naive", naiveToJson(p.naive))
        put("anytls", ProxyNodeExtJsonCodec.anyTlsToJson(p.anytls))
        put("mieru", ProxyNodeExtJsonCodec.mieruToJson(p.mieru))
        put("snell", ProxyNodeExtJsonCodec.snellToJson(p.snell))
        put("ssh", ProxyNodeExtJsonCodec.sshToJson(p.ssh))
        put("shadowquic", ProxyNodeExtJsonCodec.shadowQuicToJson(p.shadowQuic))
        put("trusttunnel", ProxyNodeExtJsonCodec.trustTunnelToJson(p.trustTunnel))
        put("masque", ProxyNodeExtJsonCodec.masqueToJson(p.masque))
    }

    fun parseProxyNode(o: JSONObject): ProxyNodeConfig = ProxyNodeConfig(
        name = o.optString("name"),
        type = o.optString("type", "vless"),
        server = o.optString("server"),
        port = o.optInt("port", 443),
        udp = o.optBoolean("udp", true),
        tfo = o.optBoolean("tfo", false),
        uuid = o.optString("uuid"),
        password = o.optString("password"),
        cipher = o.optString("cipher", "aes-256-gcm"),
        tls = o.optBoolean("tls", false),
        sni = o.optString("sni"),
        skipCertVerify = o.optBoolean("skipCertVerify", false),
        network = o.optString("network", "tcp"),
        flow = o.optString("flow"),
        packetEncoding = o.optString("packetEncoding"),
        username = o.optString("username"),
        privateKey = o.optString("privateKey"),
        publicKey = o.optString("publicKey"),
        clientFingerprint = o.optString("clientFingerprint"),
        alpn = o.optStringList("alpn"),
        realityPublicKey = o.optString("realityPublicKey"),
        realityShortId = o.optString("realityShortId"),
        realitySupportX25519Mlkem768 = o.optBoolean("realitySupportX25519Mlkem768", false),
        wsPath = o.optString("wsPath"),
        wsHost = o.optString("wsHost"),
        grpcServiceName = o.optString("grpcServiceName"),
        h2Path = o.optString("h2Path"),
        h2Host = o.optString("h2Host"),
        xhttpPath = o.optString("xhttpPath"),
        xhttpHost = o.optString("xhttpHost"),
        xhttpMode = o.optString("xhttpMode"),
        xhttpNoGrpcHeader = o.optBoolean("xhttpNoGrpcHeader", false),
        xhttpPaddingBytes = o.optString("xhttpPaddingBytes"),
        xhttpReuseSettings = parseXhttpReuseSettings(o.optJSONObject("xhttpReuseSettings")),
        obfs = o.optString("obfs"),
        obfsPassword = o.optString("obfsPassword"),
        plugin = o.optString("plugin"),
        pluginOpts = o.optStringMap("pluginOpts"),
        sudoku = parseSudokuOptions(o.optJSONObject("sudoku")),
        naive = parseNaiveOptions(o.optJSONObject("naive")),
        anytls = ProxyNodeExtJsonCodec.parseAnyTls(o.optJSONObject("anytls")),
        mieru = ProxyNodeExtJsonCodec.parseMieru(o.optJSONObject("mieru")),
        snell = ProxyNodeExtJsonCodec.parseSnell(o.optJSONObject("snell")),
        ssh = ProxyNodeExtJsonCodec.parseSsh(o.optJSONObject("ssh")),
        shadowQuic = ProxyNodeExtJsonCodec.parseShadowQuic(o.optJSONObject("shadowquic")),
        trustTunnel = ProxyNodeExtJsonCodec.parseTrustTunnel(o.optJSONObject("trusttunnel")),
        masque = ProxyNodeExtJsonCodec.parseMasque(o.optJSONObject("masque"))
    )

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

    private fun sudokuToJson(s: SudokuOptions): JSONObject = JSONObject().apply {
        put("key", s.key)
        put("serverKey", s.serverKey)
        put("aeadMethod", s.aeadMethod)
        put("paddingRate", s.paddingRate)
        put("tableType", s.tableType)
        put("customTable", s.customTable)
        put("customTables", JSONArray(s.customTables))
        put("multiplex", s.multiplex)
        put("enablePureDownlink", s.enablePureDownlink)
        put("udpMode", s.udpMode)
        put("conns", s.conns)
        put("httpMask", JSONObject().apply {
            put("enable", s.httpMask.enable)
            put("mode", s.httpMask.mode)
            put("tls", s.httpMask.tls)
            put("host", s.httpMask.host)
            put("pathRoot", s.httpMask.pathRoot)
        })
    }

    private fun parseSudokuOptions(o: JSONObject?): SudokuOptions {
        if (o == null) return SudokuOptions()
        val hm = o.optJSONObject("httpMask")
        return SudokuOptions(
            key = o.optString("key"),
            serverKey = o.optString("serverKey"),
            aeadMethod = o.optString("aeadMethod"),
            paddingRate = o.optString("paddingRate"),
            tableType = o.optString("tableType"),
            customTable = o.optString("customTable"),
            customTables = o.optStringList("customTables"),
            multiplex = o.optString("multiplex"),
            enablePureDownlink = o.optBoolean("enablePureDownlink", true),
            udpMode = o.optString("udpMode"),
            conns = o.optInt("conns", 0),
            httpMask = if (hm == null) SudokuHttpMaskConfig() else SudokuHttpMaskConfig(
                enable = hm.optBoolean("enable", true),
                mode = hm.optString("mode"),
                tls = hm.optBoolean("tls", false),
                host = hm.optString("host"),
                pathRoot = hm.optString("pathRoot")
            )
        )
    }

    private fun naiveToJson(n: NaiveOptions): JSONObject = JSONObject().apply {
        put("protocol", n.protocol)
        put("udpOverTcp", n.udpOverTcp)
        put("udpOverTcpVersion", n.udpOverTcpVersion)
        put("insecureConcurrency", n.insecureConcurrency)
        put("extraHeaders", n.extraHeaders)
        put("idleTimeout", n.idleTimeout)
        put("tunnelTimeout", n.tunnelTimeout)
        put("ca", n.ca)
        put("ech", ProxyNodeExtJsonCodec.echToJson(n.ech))
    }

    private fun parseNaiveOptions(o: JSONObject?): NaiveOptions {
        if (o == null) return NaiveOptions()
        return NaiveOptions(
            protocol = o.optString("protocol"),
            udpOverTcp = o.optBoolean("udpOverTcp", false),
            udpOverTcpVersion = o.optInt("udpOverTcpVersion", 0),
            insecureConcurrency = o.optInt("insecureConcurrency", 0),
            extraHeaders = o.optString("extraHeaders"),
            idleTimeout = o.optInt("idleTimeout", 0),
            tunnelTimeout = o.optInt("tunnelTimeout", 0),
            ca = o.optString("ca"),
            ech = ProxyNodeExtJsonCodec.parseEch(o.optJSONObject("ech"))
        )
    }
}
