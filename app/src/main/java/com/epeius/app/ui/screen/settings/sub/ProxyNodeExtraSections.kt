package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.lazy.LazyListScope
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedSection

internal fun LazyListScope.extraProtocolNodeSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit,
    onSpecial: (String) -> Unit
) {
    when (draft.type) {
        "anytls" -> anyTlsSections(draft, onDraftChange, onText)
        "mieru" -> mieruSections(draft, onChoice, onText)
        "snell" -> snellSections(draft, onDraftChange, onChoice, onText)
        "ssh" -> sshSections(draft, onText, onSpecial)
        "shadowquic" -> shadowQuicSections(draft, onDraftChange, onChoice, onText, onSpecial)
        "trusttunnel" -> trustTunnelSections(draft, onDraftChange, onChoice, onText)
        "masque" -> masqueSections(draft, onDraftChange, onChoice, onText, onSpecial)
    }
}

private fun LazyListScope.anyTlsSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onText: (String) -> Unit
) {
    val a = draft.anytls
    val keys = buildList {
        add("atCheck"); add("atTimeout"); add("atMinIdle"); add("atDisableReuse"); add("atEch")
        if (a.ech.enable) { add("atEchConfig"); add("atEchQuery") }
    }
    segmentedSection(keyPrefix = "at_${keys.size}", title = "AnyTLS", count = keys.size) { i, c ->
        when (keys[i]) {
            "atCheck" -> NavSegmentedItem(i, c, "空闲检查间隔", if (a.idleSessionCheckInterval > 0) "${a.idleSessionCheckInterval} s" else "默认") { onText("atCheck") }
            "atTimeout" -> NavSegmentedItem(i, c, "空闲会话超时", if (a.idleSessionTimeout > 0) "${a.idleSessionTimeout} s" else "默认") { onText("atTimeout") }
            "atMinIdle" -> NavSegmentedItem(i, c, "最小空闲会话", if (a.minIdleSession > 0) "${a.minIdleSession}" else "默认") { onText("atMinIdle") }
            "atDisableReuse" -> SwitchSegmentedItem(i, c, "禁用连接复用", a.disableReuse) { onDraftChange(draft.copy(anytls = a.copy(disableReuse = it))) }
            "atEch" -> SwitchSegmentedItem(i, c, "ECH", a.ech.enable) { onDraftChange(draft.copy(anytls = a.copy(ech = a.ech.copy(enable = it)))) }
            "atEchConfig" -> NavSegmentedItem(i, c, "ECH 配置", if (a.ech.config.isEmpty()) "--" else "已配置") { onText("atEchConfig") }
            else -> NavSegmentedItem(i, c, "ECH 查询域名", a.ech.queryServerName.ifEmpty { "--" }) { onText("atEchQuery") }
        }
    }
}

private fun LazyListScope.mieruSections(
    draft: ProxyNodeConfig,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit
) {
    val m = draft.mieru
    segmentedSection(keyPrefix = "mr_params", title = "Mieru", count = 5) { i, c ->
        when (i) {
            0 -> NavSegmentedItem(i, c, "端口范围", m.portRange.ifEmpty { "--" }) { onText("mrPortRange") }
            1 -> NavSegmentedItem(i, c, "传输协议", m.transport.ifEmpty { "TCP" }) { onChoice("mrTransport") }
            2 -> NavSegmentedItem(i, c, "多路复用", m.multiplexing.ifEmpty { "默认" }) { onChoice("mrMux") }
            3 -> NavSegmentedItem(i, c, "握手模式", m.handshakeMode.ifEmpty { "默认" }) { onChoice("mrHandshake") }
            else -> NavSegmentedItem(i, c, "流量模式", if (m.trafficPattern.isEmpty()) "--" else "已配置") { onText("mrTraffic") }
        }
    }
}

private fun LazyListScope.snellSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit
) {
    val s = draft.snell
    val keys = buildList {
        add("snPsk"); add("snVer"); add("clientFingerprint")
        if (s.version == 6) { add("snUserKey"); add("snMode"); add("snReuse") }
        else if (s.version == 4 || s.version == 5) add("snReuse")
        add("snObfsMode")
        if (s.obfsMode.isNotBlank() && !(s.version == 6 && s.obfsMode in setOf("http", "tls"))) {
            add("snObfsHost")
        }
    }
    segmentedSection(keyPrefix = "sn_${s.version}_${keys.size}", title = "Snell", count = keys.size) { i, c ->
        when (keys[i]) {
            "snPsk" -> NavSegmentedItem(i, c, "PSK", if (s.psk.isEmpty()) "--" else "••••••") { onText("snPsk") }
            "snVer" -> NavSegmentedItem(i, c, "版本", if (s.version > 0) "v${s.version}" else "默认") { onChoice("snVer") }
            "clientFingerprint" -> NavSegmentedItem(i, c, "客户端指纹", draft.clientFingerprint.ifEmpty { "默认" }) { onChoice("clientFingerprint") }
            "snUserKey" -> NavSegmentedItem(i, c, "UserKey", if (s.userKey.isEmpty()) "--" else "••••••") { onText("snUserKey") }
            "snMode" -> NavSegmentedItem(i, c, "模式", s.mode.ifEmpty { "默认" }) { onChoice("snMode") }
            "snReuse" -> SwitchSegmentedItem(i, c, "连接复用", s.reuse) { onDraftChange(draft.copy(snell = s.copy(reuse = it))) }
            "snObfsMode" -> NavSegmentedItem(i, c, "混淆类型", s.obfsMode.ifEmpty { "无" }) { onChoice("snObfsMode") }
            else -> NavSegmentedItem(i, c, "混淆 Host", s.obfsHost.ifEmpty { "--" }) { onText("snObfsHost") }
        }
    }
}

private fun LazyListScope.sshSections(
    draft: ProxyNodeConfig,
    onText: (String) -> Unit,
    onSpecial: (String) -> Unit
) {
    val s = draft.ssh
    segmentedSection(keyPrefix = "ssh_auth", title = "认证", count = 4) { i, c ->
        when (i) {
            0 -> NavSegmentedItem(i, c, "用户名", draft.username.ifEmpty { "--" }) { onText("username") }
            1 -> NavSegmentedItem(i, c, "密码", if (draft.password.isEmpty()) "--" else "••••••") { onText("password") }
            2 -> NavSegmentedItem(i, c, "私钥", if (draft.privateKey.isEmpty()) "--" else "已配置") { onText("sshPrivateKey") }
            else -> NavSegmentedItem(i, c, "私钥口令", if (s.privateKeyPassphrase.isEmpty()) "--" else "••••••") { onText("sshPassphrase") }
        }
    }
    segmentedSection(keyPrefix = "ssh_hk", title = "主机密钥", count = 2) { i, c ->
        when (i) {
            0 -> NavSegmentedItem(i, c, "Host Key", if (s.hostKey.isEmpty()) "--" else "${s.hostKey.size} 项") { onSpecial("sshHostKey") }
            else -> NavSegmentedItem(i, c, "主机密钥算法", if (s.hostKeyAlgorithms.isEmpty()) "--" else "${s.hostKeyAlgorithms.size} 项") { onSpecial("sshHostKeyAlgs") }
        }
    }
}

private fun LazyListScope.shadowQuicSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit,
    onSpecial: (String) -> Unit
) {
    val sq = draft.shadowQuic
    val isBbr = sq.congestionController in setOf("bbr", "bbr_meta_v2")
    val keys = buildList {
        add("sni"); add("alpn"); add("sqUos"); add("sqZeroRtt"); add("sqKeepAlive")
        add("sqCc"); add("sqCwnd")
        if (isBbr) add("sqBbr")
        add("sqUp"); add("sqDown"); add("sqNoMtu")
    }
    segmentedSection(keyPrefix = "sq_${keys.size}", title = "ShadowQuic", count = keys.size) { i, c ->
        when (keys[i]) {
            "sni" -> NavSegmentedItem(i, c, "SNI", draft.sni.ifEmpty { "--" }) { onText("sni") }
            "alpn" -> NavSegmentedItem(i, c, "ALPN", if (draft.alpn.isEmpty()) "--" else draft.alpn.joinToString(", ")) { onSpecial("alpn") }
            "sqUos" -> SwitchSegmentedItem(i, c, "UDP over Stream", sq.udpOverStream) { onDraftChange(draft.copy(shadowQuic = sq.copy(udpOverStream = it))) }
            "sqZeroRtt" -> SwitchSegmentedItem(i, c, "0-RTT", sq.zeroRtt) { onDraftChange(draft.copy(shadowQuic = sq.copy(zeroRtt = it))) }
            "sqKeepAlive" -> NavSegmentedItem(i, c, "保活间隔", if (sq.keepAliveInterval > 0) "${sq.keepAliveInterval} ms" else "默认") { onText("sqKeepAlive") }
            "sqCc" -> NavSegmentedItem(i, c, "拥塞控制", sq.congestionController.ifEmpty { "默认" }) { onChoice("sqCc") }
            "sqCwnd" -> NavSegmentedItem(i, c, "CWND", if (sq.cwnd > 0) "${sq.cwnd}" else "默认") { onText("sqCwnd") }
            "sqBbr" -> NavSegmentedItem(i, c, "BBR 配置", sq.bbrProfile.ifEmpty { "默认" }) { onChoice("sqBbr") }
            "sqUp" -> NavSegmentedItem(i, c, "上行带宽", sq.up.ifEmpty { "--" }) { onText("sqUp") }
            "sqDown" -> NavSegmentedItem(i, c, "下行带宽", sq.down.ifEmpty { "--" }) { onText("sqDown") }
            else -> SwitchSegmentedItem(i, c, "禁用 MTU 探测", sq.disableMtuDiscovery) { onDraftChange(draft.copy(shadowQuic = sq.copy(disableMtuDiscovery = it))) }
        }
    }
}

private fun LazyListScope.trustTunnelSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit
) {
    val tt = draft.trustTunnel
    val isBbr = tt.congestionController in setOf("bbr", "bbr_meta_v2")
    val keys = buildList {
        add("ttHealth"); add("ttQuic")
        if (tt.quic) {
            add("ttCc"); add("ttCwnd")
            if (isBbr) add("ttBbr")
        }
        add("ttMaxStreams")
        if (tt.maxStreams <= 0) { add("ttMaxConn"); add("ttMinStreams") }
        add("ttEch")
        if (tt.ech.enable) { add("ttEchConfig"); add("ttEchQuery") }
    }
    segmentedSection(keyPrefix = "tt_${keys.size}", title = "TrustTunnel", count = keys.size) { i, c ->
        when (keys[i]) {
            "ttHealth" -> SwitchSegmentedItem(i, c, "健康检查", tt.healthCheck) { onDraftChange(draft.copy(trustTunnel = tt.copy(healthCheck = it))) }
            "ttQuic" -> SwitchSegmentedItem(i, c, "QUIC", tt.quic) { onDraftChange(draft.copy(trustTunnel = tt.copy(quic = it))) }
            "ttCc" -> NavSegmentedItem(i, c, "拥塞控制", tt.congestionController.ifEmpty { "默认" }) { onChoice("ttCc") }
            "ttCwnd" -> NavSegmentedItem(i, c, "CWND", if (tt.cwnd > 0) "${tt.cwnd}" else "默认") { onText("ttCwnd") }
            "ttBbr" -> NavSegmentedItem(i, c, "BBR 配置", tt.bbrProfile.ifEmpty { "默认" }) { onChoice("ttBbr") }
            "ttMaxStreams" -> NavSegmentedItem(i, c, "最大并发流", if (tt.maxStreams > 0) "${tt.maxStreams}" else "默认") { onText("ttMaxStreams") }
            "ttMaxConn" -> NavSegmentedItem(i, c, "最大连接数", if (tt.maxConnections > 0) "${tt.maxConnections}" else "默认") { onText("ttMaxConn") }
            "ttMinStreams" -> NavSegmentedItem(i, c, "最小并发流", if (tt.minStreams > 0) "${tt.minStreams}" else "默认") { onText("ttMinStreams") }
            "ttEch" -> SwitchSegmentedItem(i, c, "ECH", tt.ech.enable) { onDraftChange(draft.copy(trustTunnel = tt.copy(ech = tt.ech.copy(enable = it)))) }
            "ttEchConfig" -> NavSegmentedItem(i, c, "ECH 配置", if (tt.ech.config.isEmpty()) "--" else "已配置") { onText("ttEchConfig") }
            else -> NavSegmentedItem(i, c, "ECH 查询域名", tt.ech.queryServerName.ifEmpty { "--" }) { onText("ttEchQuery") }
        }
    }
}

private fun LazyListScope.masqueSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit,
    onSpecial: (String) -> Unit
) {
    val mq = draft.masque
    val isBbr = mq.congestionController in setOf("bbr", "bbr_meta_v2")
    val keys = buildList {
        add("mqIp"); add("mqIpv6"); add("mqUri"); add("sni"); add("skipCertVerify")
        add("mqMtu"); add("mqNet"); add("mqTimeout"); add("mqCc"); add("mqCwnd")
        if (isBbr) add("mqBbr")
        add("mqRemoteDns")
        if (mq.remoteDnsResolve) add("mqDns")
    }
    segmentedSection(keyPrefix = "mq_${keys.size}", title = "MASQUE", count = keys.size) { i, c ->
        when (keys[i]) {
            "mqIp" -> NavSegmentedItem(i, c, "IPv4 地址", mq.ip.ifEmpty { "--" }) { onText("mqIp") }
            "mqIpv6" -> NavSegmentedItem(i, c, "IPv6 地址", mq.ipv6.ifEmpty { "--" }) { onText("mqIpv6") }
            "mqUri" -> NavSegmentedItem(i, c, "URI", mq.uri.ifEmpty { "--" }) { onText("mqUri") }
            "sni" -> NavSegmentedItem(i, c, "SNI", draft.sni.ifEmpty { "--" }) { onText("sni") }
            "skipCertVerify" -> SwitchSegmentedItem(i, c, "跳过证书校验", draft.skipCertVerify) { onDraftChange(draft.copy(skipCertVerify = it)) }
            "mqMtu" -> NavSegmentedItem(i, c, "MTU", if (mq.mtu > 0) "${mq.mtu}" else "默认") { onText("mqMtu") }
            "mqNet" -> NavSegmentedItem(i, c, "网络模式", mq.network.ifEmpty { "默认" }) { onChoice("mqNet") }
            "mqTimeout" -> NavSegmentedItem(i, c, "握手超时", if (mq.handshakeTimeout > 0) "${mq.handshakeTimeout} s" else "默认") { onText("mqTimeout") }
            "mqCc" -> NavSegmentedItem(i, c, "拥塞控制", mq.congestionController.ifEmpty { "默认" }) { onChoice("mqCc") }
            "mqCwnd" -> NavSegmentedItem(i, c, "CWND", if (mq.cwnd > 0) "${mq.cwnd}" else "默认") { onText("mqCwnd") }
            "mqBbr" -> NavSegmentedItem(i, c, "BBR 配置", mq.bbrProfile.ifEmpty { "默认" }) { onChoice("mqBbr") }
            "mqRemoteDns" -> SwitchSegmentedItem(i, c, "远程 DNS 解析", mq.remoteDnsResolve) { onDraftChange(draft.copy(masque = mq.copy(remoteDnsResolve = it))) }
            else -> NavSegmentedItem(i, c, "DNS 服务器", if (mq.dns.isEmpty()) "--" else "${mq.dns.size} 项") { onSpecial("mqDns") }
        }
    }
}
