package com.epeius.app.ui.screen.settings.sub

import androidx.compose.runtime.Composable
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.components.KeyValueMapEditorDialog
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.TextValueDialog

internal val SupportedProtocols = listOf(
    "vless", "vmess", "trojan", "ss", "hysteria2", "tuic", "wireguard", "socks5", "http"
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
private val ObfsOptions = listOf("无", "salamander")
private val SsPlugins = listOf("无", "obfs", "v2ray-plugin", "shadow-tls", "restls", "gost-plugin")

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
            onDraftChange(draft.copy(type = it))
        }
        "cipher" -> SingleChoiceDialog("加密方式", CipherOptions, draft.cipher, onDismissChoice) {
            onDraftChange(draft.copy(cipher = it))
        }
        "network" -> {
            val opts = if (draft.type == "trojan") listOf("tcp", "ws", "grpc") else listOf("tcp", "ws", "grpc", "h2")
            SingleChoiceDialog("传输协议", opts, draft.network, onDismissChoice) {
                onDraftChange(draft.copy(network = it))
            }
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
