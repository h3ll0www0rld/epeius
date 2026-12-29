package com.epeius.app.ui.screen.settings.sub

import androidx.compose.runtime.Composable
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.components.KeyValueMapEditorDialog
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.TextValueDialog

internal val SupportedProtocols = listOf(
    "vless", "vmess", "trojan", "ss", "hysteria2", "tuic", "wireguard",
    "sudoku", "naive", "anytls", "mieru", "snell", "ssh",
    "shadowquic", "trusttunnel", "masque", "socks5", "http"
)

private val CipherOptions = listOf(
    "aes-256-gcm",
    "aes-128-gcm",
    "chacha20-ietf-poly1305",
    "2022-blake3-aes-128-gcm",
    "2022-blake3-aes-256-gcm",
    "auto"
)

private val ClientFingerprints = listOf(
    "默认", "chrome", "firefox", "safari", "ios", "android", "edge", "360", "qq", "random", "randomized"
)

private val FlowOptions = listOf("无", "xtls-rprx-vision")
private val PacketEncodingOptions = listOf("默认", "xudp", "packetaddr")
private val XhttpModeOptions = listOf("默认", "auto", "packet-up", "stream-up", "stream-one")
private val ObfsOptions = listOf("无", "salamander")
private val SsPlugins = listOf("无", "obfs", "v2ray-plugin", "shadow-tls", "restls", "gost-plugin")

internal fun supportedNetworksFor(protocol: String): List<String> = when (protocol) {
    "trojan" -> listOf("tcp", "ws", "grpc")
    "vless" -> listOf("tcp", "ws", "grpc", "h2", "xhttp")
    else -> listOf("tcp", "ws", "grpc", "h2")
}

internal fun normalizeNetworkForProtocol(protocol: String, currentNetwork: String): String =
    if (currentNetwork in supportedNetworksFor(protocol)) currentNetwork else "tcp"

@Composable
internal fun ProxyNodeEditorDialogs(
    draft: ProxyNodeConfig,
    activeChoice: String?,
    activeText: String?,
    activeSpecial: String?,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onDismissChoice: () -> Unit,
    onDismissText: () -> Unit,
    onDismissSpecial: () -> Unit
) {
    when (activeChoice) {
        "type" -> SingleChoiceDialog("协议", SupportedProtocols, draft.type, onDismissChoice) {
            onDraftChange(
                draft.copy(
                    type = it,
                    network = normalizeNetworkForProtocol(it, draft.network),
                    udp = if (it == "snell" && draft.snell.version <= 2) false else draft.udp
                )
            )
        }
        "cipher" -> SingleChoiceDialog("加密方式", CipherOptions, draft.cipher, onDismissChoice) {
            onDraftChange(draft.copy(cipher = it))
        }
        "network" -> {
            SingleChoiceDialog("传输协议", supportedNetworksFor(draft.type), draft.network, onDismissChoice) {
                onDraftChange(draft.copy(network = it))
            }
        }
        "packetEncoding" -> SingleChoiceDialog("数据包编码", PacketEncodingOptions, draft.packetEncoding.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(packetEncoding = if (it == "默认") "" else it))
        }
        "xhttpMode" -> SingleChoiceDialog("XHTTP 模式", XhttpModeOptions, draft.xhttpMode.ifEmpty { "默认" }, onDismissChoice) {
            onDraftChange(draft.copy(xhttpMode = if (it == "默认") "" else it))
        }
        "flow" -> SingleChoiceDialog("Flow", FlowOptions, draft.flow.ifEmpty { "无" }, onDismissChoice) {
            onDraftChange(draft.copy(flow = if (it == "无") "" else it))
        }
        "clientFingerprint" -> SingleChoiceDialog(
            "客户端指纹",
            ClientFingerprints,
            draft.clientFingerprint.ifEmpty { "默认" },
            onDismissChoice
        ) {
            onDraftChange(draft.copy(clientFingerprint = if (it == "默认") "" else it))
        }
        "obfs" -> SingleChoiceDialog("混淆类型", ObfsOptions, draft.obfs.ifEmpty { "无" }, onDismissChoice) {
            onDraftChange(draft.copy(obfs = if (it == "无") "" else it))
        }
        "plugin" -> SingleChoiceDialog("插件", SsPlugins, draft.plugin.ifEmpty { "无" }, onDismissChoice) {
            onDraftChange(draft.copy(plugin = if (it == "无") "" else it))
        }
    }

    when (activeText) {
        "name" -> TextValueDialog("名称", draft.name, onDismiss = onDismissText) {
            onDraftChange(draft.copy(name = it)); onDismissText()
        }
        "server" -> TextValueDialog("服务器", draft.server, onDismiss = onDismissText) {
            onDraftChange(draft.copy(server = it)); onDismissText()
        }
        "port" -> TextValueDialog("端口", draft.port.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it in 1..65535 }?.let { onDraftChange(draft.copy(port = it)) }
            onDismissText()
        }
        "uuid" -> TextValueDialog("UUID", draft.uuid, onDismiss = onDismissText) {
            onDraftChange(draft.copy(uuid = it)); onDismissText()
        }
        "password" -> TextValueDialog("密码", draft.password, onDismiss = onDismissText) {
            onDraftChange(draft.copy(password = it)); onDismissText()
        }
        "username" -> TextValueDialog("用户名", draft.username, onDismiss = onDismissText) {
            onDraftChange(draft.copy(username = it)); onDismissText()
        }
        "privateKey" -> TextValueDialog("私钥", draft.privateKey, onDismiss = onDismissText) {
            onDraftChange(draft.copy(privateKey = it)); onDismissText()
        }
        "publicKey" -> TextValueDialog("公钥", draft.publicKey, onDismiss = onDismissText) {
            onDraftChange(draft.copy(publicKey = it)); onDismissText()
        }
        "sni" -> TextValueDialog("SNI", draft.sni, onDismiss = onDismissText) {
            onDraftChange(draft.copy(sni = it)); onDismissText()
        }
        "realityPublicKey" -> TextValueDialog("Reality 公钥", draft.realityPublicKey, onDismiss = onDismissText) {
            onDraftChange(draft.copy(realityPublicKey = it)); onDismissText()
        }
        "realityShortId" -> TextValueDialog("Reality Short ID", draft.realityShortId, onDismiss = onDismissText) {
            onDraftChange(draft.copy(realityShortId = it)); onDismissText()
        }
        "wsPath" -> TextValueDialog("WS 路径", draft.wsPath, onDismiss = onDismissText) {
            onDraftChange(draft.copy(wsPath = it)); onDismissText()
        }
        "wsHost" -> TextValueDialog("WS Host", draft.wsHost, onDismiss = onDismissText) {
            onDraftChange(draft.copy(wsHost = it)); onDismissText()
        }
        "grpcServiceName" -> TextValueDialog("gRPC 服务名", draft.grpcServiceName, onDismiss = onDismissText) {
            onDraftChange(draft.copy(grpcServiceName = it)); onDismissText()
        }
        "h2Path" -> TextValueDialog("H2 路径", draft.h2Path, onDismiss = onDismissText) {
            onDraftChange(draft.copy(h2Path = it)); onDismissText()
        }
        "h2Host" -> TextValueDialog("H2 Host", draft.h2Host, onDismiss = onDismissText) {
            onDraftChange(draft.copy(h2Host = it)); onDismissText()
        }
        "xhttpPath" -> TextValueDialog("XHTTP 路径", draft.xhttpPath, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpPath = it)); onDismissText()
        }
        "xhttpHost" -> TextValueDialog("XHTTP Host", draft.xhttpHost, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpHost = it)); onDismissText()
        }
        "xhttpPaddingBytes" -> TextValueDialog("填充字节", draft.xhttpPaddingBytes, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpPaddingBytes = it)); onDismissText()
        }
        "xhttpMaxConcurrency" -> TextValueDialog("最大并发", draft.xhttpReuseSettings.maxConcurrency, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpReuseSettings = draft.xhttpReuseSettings.copy(maxConcurrency = it))); onDismissText()
        }
        "xhttpMaxConnections" -> TextValueDialog("最大连接数", draft.xhttpReuseSettings.maxConnections, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpReuseSettings = draft.xhttpReuseSettings.copy(maxConnections = it))); onDismissText()
        }
        "xhttpCMaxReuseTimes" -> TextValueDialog("连接最大复用次数", draft.xhttpReuseSettings.cMaxReuseTimes, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpReuseSettings = draft.xhttpReuseSettings.copy(cMaxReuseTimes = it))); onDismissText()
        }
        "xhttpHMaxRequestTimes" -> TextValueDialog("单连接最大请求数", draft.xhttpReuseSettings.hMaxRequestTimes, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpReuseSettings = draft.xhttpReuseSettings.copy(hMaxRequestTimes = it))); onDismissText()
        }
        "xhttpHMaxReusableSecs" -> TextValueDialog("单连接最大复用时长", draft.xhttpReuseSettings.hMaxReusableSecs, onDismiss = onDismissText) {
            onDraftChange(draft.copy(xhttpReuseSettings = draft.xhttpReuseSettings.copy(hMaxReusableSecs = it))); onDismissText()
        }
        "xhttpHKeepAlivePeriod" -> TextValueDialog("保活周期", draft.xhttpReuseSettings.hKeepAlivePeriod.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let {
                onDraftChange(draft.copy(xhttpReuseSettings = draft.xhttpReuseSettings.copy(hKeepAlivePeriod = it)))
            }
            onDismissText()
        }
        "obfsPassword" -> TextValueDialog("混淆密码", draft.obfsPassword, onDismiss = onDismissText) {
            onDraftChange(draft.copy(obfsPassword = it)); onDismissText()
        }
    }

    when (activeSpecial) {
        "alpn" -> StringListEditorDialog(
            title = "ALPN",
            items = draft.alpn,
            onDismiss = onDismissSpecial,
            onConfirm = {
                onDraftChange(draft.copy(alpn = it))
                onDismissSpecial()
            }
        )
        "pluginOpts" -> KeyValueMapEditorDialog(
            title = "插件参数",
            keyLabel = "键",
            valueLabel = "值",
            entries = draft.pluginOpts,
            onDismiss = onDismissSpecial,
            onConfirm = {
                onDraftChange(draft.copy(pluginOpts = it))
                onDismissSpecial()
            }
        )
    }
}
