package com.epeius.app.data

import com.epeius.app.data.model.AnyTlsOptions
import com.epeius.app.data.model.EchOptions
import com.epeius.app.data.model.MasqueOptions
import com.epeius.app.data.model.MieruOptions
import com.epeius.app.data.model.ShadowQuicOptions
import com.epeius.app.data.model.SnellOptions
import com.epeius.app.data.model.SshOptions
import com.epeius.app.data.model.TrustTunnelOptions
import org.json.JSONArray
import org.json.JSONObject

internal object ProxyNodeExtJsonCodec {
    fun echToJson(ech: EchOptions): JSONObject = JSONObject().apply {
        put("enable", ech.enable)
        put("config", ech.config)
        put("queryServerName", ech.queryServerName)
    }

    fun parseEch(o: JSONObject?): EchOptions =
        if (o == null) EchOptions() else EchOptions(
            enable = o.optBoolean("enable", false),
            config = o.optString("config"),
            queryServerName = o.optString("queryServerName")
        )

    fun anyTlsToJson(a: AnyTlsOptions): JSONObject = JSONObject().apply {
        put("idleSessionCheckInterval", a.idleSessionCheckInterval)
        put("idleSessionTimeout", a.idleSessionTimeout)
        put("minIdleSession", a.minIdleSession)
        put("disableReuse", a.disableReuse)
        put("ech", echToJson(a.ech))
    }

    fun parseAnyTls(o: JSONObject?): AnyTlsOptions =
        if (o == null) AnyTlsOptions() else AnyTlsOptions(
            idleSessionCheckInterval = o.optInt("idleSessionCheckInterval", 0),
            idleSessionTimeout = o.optInt("idleSessionTimeout", 0),
            minIdleSession = o.optInt("minIdleSession", 0),
            disableReuse = o.optBoolean("disableReuse", false),
            ech = parseEch(o.optJSONObject("ech"))
        )

    fun mieruToJson(m: MieruOptions): JSONObject = JSONObject().apply {
        put("portRange", m.portRange)
        put("transport", m.transport)
        put("multiplexing", m.multiplexing)
        put("handshakeMode", m.handshakeMode)
        put("trafficPattern", m.trafficPattern)
    }

    fun parseMieru(o: JSONObject?): MieruOptions =
        if (o == null) MieruOptions() else MieruOptions(
            portRange = o.optString("portRange"),
            transport = o.optString("transport", "TCP"),
            multiplexing = o.optString("multiplexing"),
            handshakeMode = o.optString("handshakeMode"),
            trafficPattern = o.optString("trafficPattern")
        )

    fun snellToJson(s: SnellOptions): JSONObject = JSONObject().apply {
        put("psk", s.psk)
        put("userKey", s.userKey)
        put("version", s.version)
        put("reuse", s.reuse)
        put("mode", s.mode)
        put("obfsMode", s.obfsMode)
        put("obfsHost", s.obfsHost)
    }

    fun parseSnell(o: JSONObject?): SnellOptions =
        if (o == null) SnellOptions() else SnellOptions(
            psk = o.optString("psk"),
            userKey = o.optString("userKey"),
            version = o.optInt("version", 0),
            reuse = o.optBoolean("reuse", false),
            mode = o.optString("mode"),
            obfsMode = o.optString("obfsMode"),
            obfsHost = o.optString("obfsHost")
        )

    fun sshToJson(s: SshOptions): JSONObject = JSONObject().apply {
        put("privateKeyPassphrase", s.privateKeyPassphrase)
        put("hostKey", JSONArray(s.hostKey))
        put("hostKeyAlgorithms", JSONArray(s.hostKeyAlgorithms))
    }

    fun parseSsh(o: JSONObject?): SshOptions =
        if (o == null) SshOptions() else SshOptions(
            privateKeyPassphrase = o.optString("privateKeyPassphrase"),
            hostKey = o.optStringList("hostKey"),
            hostKeyAlgorithms = o.optStringList("hostKeyAlgorithms")
        )

    fun shadowQuicToJson(sq: ShadowQuicOptions): JSONObject = JSONObject().apply {
        put("udpOverStream", sq.udpOverStream)
        put("zeroRtt", sq.zeroRtt)
        put("keepAliveInterval", sq.keepAliveInterval)
        put("congestionController", sq.congestionController)
        put("up", sq.up)
        put("down", sq.down)
        put("cwnd", sq.cwnd)
        put("bbrProfile", sq.bbrProfile)
        put("disableMtuDiscovery", sq.disableMtuDiscovery)
    }

    fun parseShadowQuic(o: JSONObject?): ShadowQuicOptions =
        if (o == null) ShadowQuicOptions() else ShadowQuicOptions(
            udpOverStream = o.optBoolean("udpOverStream", false),
            zeroRtt = o.optBoolean("zeroRtt", false),
            keepAliveInterval = o.optInt("keepAliveInterval", 0),
            congestionController = o.optString("congestionController"),
            up = o.optString("up"),
            down = o.optString("down"),
            cwnd = o.optInt("cwnd", 0),
            bbrProfile = o.optString("bbrProfile"),
            disableMtuDiscovery = o.optBoolean("disableMtuDiscovery", false)
        )

    fun trustTunnelToJson(tt: TrustTunnelOptions): JSONObject = JSONObject().apply {
        put("healthCheck", tt.healthCheck)
        put("quic", tt.quic)
        put("congestionController", tt.congestionController)
        put("cwnd", tt.cwnd)
        put("bbrProfile", tt.bbrProfile)
        put("maxConnections", tt.maxConnections)
        put("minStreams", tt.minStreams)
        put("maxStreams", tt.maxStreams)
        put("ech", echToJson(tt.ech))
    }

    fun parseTrustTunnel(o: JSONObject?): TrustTunnelOptions =
        if (o == null) TrustTunnelOptions() else TrustTunnelOptions(
            healthCheck = o.optBoolean("healthCheck", false),
            quic = o.optBoolean("quic", false),
            congestionController = o.optString("congestionController"),
            cwnd = o.optInt("cwnd", 0),
            bbrProfile = o.optString("bbrProfile"),
            maxConnections = o.optInt("maxConnections", 0),
            minStreams = o.optInt("minStreams", 0),
            maxStreams = o.optInt("maxStreams", 0),
            ech = parseEch(o.optJSONObject("ech"))
        )

    fun masqueToJson(mq: MasqueOptions): JSONObject = JSONObject().apply {
        put("ip", mq.ip)
        put("ipv6", mq.ipv6)
        put("uri", mq.uri)
        put("mtu", mq.mtu)
        put("handshakeTimeout", mq.handshakeTimeout)
        put("network", mq.network)
        put("congestionController", mq.congestionController)
        put("cwnd", mq.cwnd)
        put("bbrProfile", mq.bbrProfile)
        put("remoteDnsResolve", mq.remoteDnsResolve)
        put("dns", JSONArray(mq.dns))
    }

    fun parseMasque(o: JSONObject?): MasqueOptions =
        if (o == null) MasqueOptions() else MasqueOptions(
            ip = o.optString("ip"),
            ipv6 = o.optString("ipv6"),
            uri = o.optString("uri"),
            mtu = o.optInt("mtu", 0),
            handshakeTimeout = o.optInt("handshakeTimeout", 0),
            network = o.optString("network"),
            congestionController = o.optString("congestionController"),
            cwnd = o.optInt("cwnd", 0),
            bbrProfile = o.optString("bbrProfile"),
            remoteDnsResolve = o.optBoolean("remoteDnsResolve", false),
            dns = o.optStringList("dns")
        )
}
