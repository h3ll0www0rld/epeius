package com.epeius.app.ui.screen.settings.sub

import androidx.compose.runtime.Composable
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.components.MultilineTextValueDialog
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.TextValueDialog

private val MieruTransports = listOf("TCP", "UDP")
private val MieruMuxModes = listOf("默认", "MULTIPLEXING_OFF", "MULTIPLEXING_LOW", "MULTIPLEXING_MIDDLE", "MULTIPLEXING_HIGH")
private val MieruHandshakeModes = listOf("默认", "HANDSHAKE_STANDARD", "HANDSHAKE_NO_WAIT")
private val SnellVersions = listOf("默认", "1", "2", "3", "4", "5", "6")
private val SnellModes = listOf("默认", "default", "unshaped", "unsafe-raw")
private val SnellObfsModes = listOf("无", "http", "tls")
private val QuicCongestionOptions = listOf("默认", "cubic", "new_reno", "bbr", "bbr_meta_v1", "bbr_meta_v2")
private val BbrProfileOptions = listOf("默认", "standard", "conservative", "aggressive")
private val MasqueNetworks = listOf("默认", "h3", "h2", "h3-l4proxy")

@Composable
internal fun ExtraProtocolNodeDialogs(
    draft: ProxyNodeConfig,
    activeChoice: String?,
    activeText: String?,
    activeSpecial: String?,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onDismissChoice: () -> Unit,
    onDismissText: () -> Unit,
    onDismissSpecial: () -> Unit
) {
    val a = draft.anytls
    val mr = draft.mieru
    val sn = draft.snell
    val sh = draft.ssh
    val sq = draft.shadowQuic
    val tt = draft.trustTunnel
    val mq = draft.masque

    when (activeChoice) {
        "mrTransport" -> SingleChoiceDialog("传输协议", MieruTransports, mr.transport.ifEmpty { "TCP" }, onDismissChoice) {
            onDraftChange(draft.copy(mieru = mr.copy(transport = it)))
        }
        "mrMux" -> SingleChoiceDialog("多路复用", MieruMuxModes, mr.multiplexing.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(mieru = mr.copy(multiplexing = if (it == "默认") "" else it)))
        }
        "mrHandshake" -> SingleChoiceDialog("握手模式", MieruHandshakeModes, mr.handshakeMode.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(mieru = mr.copy(handshakeMode = if (it == "默认") "" else it)))
        }
        "snVer" -> SingleChoiceDialog("版本", SnellVersions, if (sn.version > 0) "${sn.version}" else "默认", onDismissChoice) {
            val v = it.toIntOrNull() ?: 0
            val clearObfs = v == 6 && sn.obfsMode in setOf("http", "tls")
            val nextSn = if (v == 6) {
                sn.copy(
                    version = v,
                    obfsMode = if (clearObfs) "" else sn.obfsMode,
                    obfsHost = if (clearObfs) "" else sn.obfsHost
                )
            } else {
                sn.copy(version = v, userKey = "", mode = "", reuse = if (v == 4 || v == 5) sn.reuse else false)
            }
            onDraftChange(draft.copy(snell = nextSn, udp = if (v <= 2) false else draft.udp))
        }
        "snMode" -> SingleChoiceDialog("模式", SnellModes, sn.mode.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(snell = sn.copy(mode = if (it == "默认") "" else it)))
        }
        "snObfsMode" -> SingleChoiceDialog("混淆类型", SnellObfsModes, sn.obfsMode.ifEmpty { "无" }, onDismissChoice) {
            onDraftChange(draft.copy(snell = sn.copy(obfsMode = if (it == "无") "" else it)))
        }
        "sqCc" -> SingleChoiceDialog("拥塞控制", QuicCongestionOptions, sq.congestionController.ifEmpty { "默认" }, onDismissChoice) {
            val cc = if (it == "默认") "" else it
            onDraftChange(draft.copy(shadowQuic = sq.copy(congestionController = cc, bbrProfile = if (cc in setOf("bbr", "bbr_meta_v2")) sq.bbrProfile else "")))
        }
        "sqBbr" -> SingleChoiceDialog("BBR 配置", BbrProfileOptions, sq.bbrProfile.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(shadowQuic = sq.copy(bbrProfile = if (it == "默认") "" else it)))
        }
        "ttCc" -> SingleChoiceDialog("拥塞控制", QuicCongestionOptions, tt.congestionController.ifEmpty { "默认" }, onDismissChoice) {
            val cc = if (it == "默认") "" else it
            onDraftChange(draft.copy(trustTunnel = tt.copy(congestionController = cc, bbrProfile = if (cc in setOf("bbr", "bbr_meta_v2")) tt.bbrProfile else "")))
        }
        "ttBbr" -> SingleChoiceDialog("BBR 配置", BbrProfileOptions, tt.bbrProfile.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(trustTunnel = tt.copy(bbrProfile = if (it == "默认") "" else it)))
        }
        "mqNet" -> SingleChoiceDialog("网络模式", MasqueNetworks, mq.network.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(masque = mq.copy(network = if (it == "默认") "" else it)))
        }
        "mqCc" -> SingleChoiceDialog("拥塞控制", QuicCongestionOptions, mq.congestionController.ifEmpty { "默认" }, onDismissChoice) {
            val cc = if (it == "默认") "" else it
            onDraftChange(draft.copy(masque = mq.copy(congestionController = cc, bbrProfile = if (cc in setOf("bbr", "bbr_meta_v2")) mq.bbrProfile else "")))
        }
        "mqBbr" -> SingleChoiceDialog("BBR 配置", BbrProfileOptions, mq.bbrProfile.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(masque = mq.copy(bbrProfile = if (it == "默认") "" else it)))
        }
    }

    fun parseIntOpt(raw: String, onVal: (Int) -> Unit) {
        if (raw.isEmpty()) onVal(0)
        else raw.toIntOrNull()?.takeIf { it >= 0 }?.let(onVal)
        onDismissText()
    }

    when (activeText) {
        "atCheck" -> TextValueDialog("空闲检查间隔", if (a.idleSessionCheckInterval > 0) "${a.idleSessionCheckInterval}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(anytls = a.copy(idleSessionCheckInterval = v))) }
        }
        "atTimeout" -> TextValueDialog("空闲会话超时", if (a.idleSessionTimeout > 0) "${a.idleSessionTimeout}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(anytls = a.copy(idleSessionTimeout = v))) }
        }
        "atMinIdle" -> TextValueDialog("最小空闲会话", if (a.minIdleSession > 0) "${a.minIdleSession}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(anytls = a.copy(minIdleSession = v))) }
        }
        "atEchConfig" -> TextValueDialog("ECH 配置", a.ech.config, onDismiss = onDismissText) {
            onDraftChange(draft.copy(anytls = a.copy(ech = a.ech.copy(config = it)))); onDismissText()
        }
        "atEchQuery" -> TextValueDialog("ECH 查询域名", a.ech.queryServerName, onDismiss = onDismissText) {
            onDraftChange(draft.copy(anytls = a.copy(ech = a.ech.copy(queryServerName = it)))); onDismissText()
        }
        "mrPortRange" -> TextValueDialog("端口范围", mr.portRange, onDismiss = onDismissText) {
            onDraftChange(draft.copy(mieru = mr.copy(portRange = it))); onDismissText()
        }
        "mrTraffic" -> MultilineTextValueDialog("流量模式", mr.trafficPattern, onDismissText) {
            onDraftChange(draft.copy(mieru = mr.copy(trafficPattern = it))); onDismissText()
        }
        "snPsk" -> TextValueDialog("PSK", sn.psk, onDismiss = onDismissText) {
            onDraftChange(draft.copy(snell = sn.copy(psk = it))); onDismissText()
        }
        "snUserKey" -> TextValueDialog("UserKey", sn.userKey, onDismiss = onDismissText) {
            onDraftChange(draft.copy(snell = sn.copy(userKey = it))); onDismissText()
        }
        "snObfsHost" -> TextValueDialog("混淆 Host", sn.obfsHost, onDismiss = onDismissText) {
            onDraftChange(draft.copy(snell = sn.copy(obfsHost = it))); onDismissText()
        }
        "sshPrivateKey" -> MultilineTextValueDialog("私钥", draft.privateKey, onDismissText) {
            onDraftChange(draft.copy(privateKey = it)); onDismissText()
        }
        "sshPassphrase" -> TextValueDialog("私钥口令", sh.privateKeyPassphrase, onDismiss = onDismissText) {
            onDraftChange(draft.copy(ssh = sh.copy(privateKeyPassphrase = it))); onDismissText()
        }
        "sqKeepAlive" -> TextValueDialog("保活间隔", if (sq.keepAliveInterval > 0) "${sq.keepAliveInterval}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(shadowQuic = sq.copy(keepAliveInterval = v))) }
        }
        "sqCwnd" -> TextValueDialog("CWND", if (sq.cwnd > 0) "${sq.cwnd}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(shadowQuic = sq.copy(cwnd = v))) }
        }
        "sqUp" -> TextValueDialog("上行带宽", sq.up, onDismiss = onDismissText) {
            onDraftChange(draft.copy(shadowQuic = sq.copy(up = it))); onDismissText()
        }
        "sqDown" -> TextValueDialog("下行带宽", sq.down, onDismiss = onDismissText) {
            onDraftChange(draft.copy(shadowQuic = sq.copy(down = it))); onDismissText()
        }
        "ttCwnd" -> TextValueDialog("CWND", if (tt.cwnd > 0) "${tt.cwnd}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(trustTunnel = tt.copy(cwnd = v))) }
        }
        "ttMaxStreams" -> TextValueDialog("最大并发流", if (tt.maxStreams > 0) "${tt.maxStreams}" else "", true, onDismissText) {
            parseIntOpt(it) { v ->
                val next = if (v > 0) tt.copy(maxStreams = v, maxConnections = 0, minStreams = 0) else tt.copy(maxStreams = 0)
                onDraftChange(draft.copy(trustTunnel = next))
            }
        }
        "ttMaxConn" -> TextValueDialog("最大连接数", if (tt.maxConnections > 0) "${tt.maxConnections}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(trustTunnel = tt.copy(maxConnections = v))) }
        }
        "ttMinStreams" -> TextValueDialog("最小并发流", if (tt.minStreams > 0) "${tt.minStreams}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(trustTunnel = tt.copy(minStreams = v))) }
        }
        "ttEchConfig" -> TextValueDialog("ECH 配置", tt.ech.config, onDismiss = onDismissText) {
            onDraftChange(draft.copy(trustTunnel = tt.copy(ech = tt.ech.copy(config = it)))); onDismissText()
        }
        "ttEchQuery" -> TextValueDialog("ECH 查询域名", tt.ech.queryServerName, onDismiss = onDismissText) {
            onDraftChange(draft.copy(trustTunnel = tt.copy(ech = tt.ech.copy(queryServerName = it)))); onDismissText()
        }
        "mqIp" -> TextValueDialog("IPv4 地址", mq.ip, onDismiss = onDismissText) {
            onDraftChange(draft.copy(masque = mq.copy(ip = it))); onDismissText()
        }
        "mqIpv6" -> TextValueDialog("IPv6 地址", mq.ipv6, onDismiss = onDismissText) {
            onDraftChange(draft.copy(masque = mq.copy(ipv6 = it))); onDismissText()
        }
        "mqUri" -> TextValueDialog("URI", mq.uri, onDismiss = onDismissText) {
            onDraftChange(draft.copy(masque = mq.copy(uri = it))); onDismissText()
        }
        "mqMtu" -> TextValueDialog("MTU", if (mq.mtu > 0) "${mq.mtu}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(masque = mq.copy(mtu = v))) }
        }
        "mqTimeout" -> TextValueDialog("握手超时", if (mq.handshakeTimeout > 0) "${mq.handshakeTimeout}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(masque = mq.copy(handshakeTimeout = v))) }
        }
        "mqCwnd" -> TextValueDialog("CWND", if (mq.cwnd > 0) "${mq.cwnd}" else "", true, onDismissText) {
            parseIntOpt(it) { v -> onDraftChange(draft.copy(masque = mq.copy(cwnd = v))) }
        }
    }

    when (activeSpecial) {
        "sshHostKey" -> StringListEditorDialog("Host Key", sh.hostKey, onDismissSpecial) {
            onDraftChange(draft.copy(ssh = sh.copy(hostKey = it))); onDismissSpecial()
        }
        "sshHostKeyAlgs" -> StringListEditorDialog("主机密钥算法", sh.hostKeyAlgorithms, onDismissSpecial) {
            onDraftChange(draft.copy(ssh = sh.copy(hostKeyAlgorithms = it))); onDismissSpecial()
        }
        "mqDns" -> StringListEditorDialog("DNS 服务器", mq.dns, onDismissSpecial) {
            onDraftChange(draft.copy(masque = mq.copy(dns = it))); onDismissSpecial()
        }
    }
}
