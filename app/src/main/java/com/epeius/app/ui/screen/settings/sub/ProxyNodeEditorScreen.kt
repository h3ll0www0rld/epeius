package com.epeius.app.ui.screen.settings.sub

import android.content.ClipboardManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.ProxyUriParser
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection
import kotlinx.coroutines.launch

private val SupportedProtocols = listOf(
    "vless", "vmess", "trojan", "ss", "hysteria2", "tuic", "wireguard", "socks5", "http"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyNodeEditorScreen(
    viewModel: EpeiusViewModel,
    existingName: String?,
    onBack: () -> Unit
) {
    val proxies by viewModel.customProxies.collectAsStateWithLifecycle()
    val original = remember(existingName) {
        proxies.firstOrNull { it.name == existingName }
    }
    var draft by remember(existingName) {
        mutableStateOf(original ?: ProxyNodeConfig(name = ""))
    }

    var activeText by remember { mutableStateOf<String?>(null) }
    var activeChoice by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val canSave = draft.name.isNotBlank() && draft.server.isNotBlank() && draft.port in 1..65535

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(if (original == null) "添加节点" else "编辑节点") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        val raw = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        val parsed = ProxyUriParser.parse(raw)
                        if (parsed != null) {
                            draft = parsed
                            scope.launch { snackbarHostState.showSnackbar("已解析") }
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("无效链接") }
                        }
                    }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null)
                    }
                    IconButton(
                        enabled = canSave,
                        onClick = {
                            viewModel.upsertCustomProxy(original?.name, draft.copy(name = draft.name.trim()))
                            onBack()
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            segmentedSection(keyPrefix = "base", title = "基础", count = 5) { index, count ->
                when (index) {
                    0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) {
                        activeText = "name"
                    }
                    1 -> NavSegmentedItem(index, count, "协议", draft.type) {
                        activeChoice = "type"
                    }
                    2 -> NavSegmentedItem(index, count, "服务器", draft.server.ifEmpty { "--" }) {
                        activeText = "server"
                    }
                    3 -> NavSegmentedItem(index, count, "端口", draft.port.toString()) {
                        activeText = "port"
                    }
                    else -> SwitchSegmentedItem(index, count, "UDP", draft.udp) {
                        draft = draft.copy(udp = it)
                    }
                }
            }

            val authItems = buildList {
                when (draft.type) {
                    "vless", "vmess" -> add("uuid")
                    "tuic" -> {
                        add("uuid")
                        add("password")
                    }
                    "ss" -> {
                        add("cipher")
                        add("password")
                    }
                    "wireguard" -> {
                        add("privateKey")
                        add("publicKey")
                    }
                    "socks5", "http" -> {
                        add("username")
                        add("password")
                    }
                    else -> add("password")
                }
                if (draft.type == "vmess") add("cipher")
            }
            segmentedSection(keyPrefix = "auth_${draft.type}", title = "认证", count = authItems.size) { index, count ->
                when (val field = authItems[index]) {
                    "uuid" -> NavSegmentedItem(index, count, "UUID", draft.uuid.ifEmpty { "--" }) {
                        activeText = field
                    }
                    "password" -> NavSegmentedItem(index, count, "密码", if (draft.password.isEmpty()) "--" else "••••••") {
                        activeText = field
                    }
                    "cipher" -> NavSegmentedItem(index, count, "加密方式", draft.cipher) {
                        activeChoice = "cipher"
                    }
                    "username" -> NavSegmentedItem(index, count, "用户名", draft.username.ifEmpty { "--" }) {
                        activeText = field
                    }
                    "privateKey" -> NavSegmentedItem(index, count, "私钥", draft.privateKey.ifEmpty { "--" }) {
                        activeText = field
                    }
                    "publicKey" -> NavSegmentedItem(index, count, "公钥", draft.publicKey.ifEmpty { "--" }) {
                        activeText = field
                    }
                }
            }

            val alwaysTls = draft.type in setOf("trojan", "hysteria2", "tuic")
            val transportItems = buildList {
                if (draft.type !in setOf("wireguard", "ss")) {
                    if (!alwaysTls) add("tls")
                    if (alwaysTls || draft.tls) {
                        add("sni")
                        add("skipCertVerify")
                    }
                    if (draft.type in setOf("vless", "vmess")) add("network")
                    if (draft.type == "vless") add("flow")
                }
            }
            if (transportItems.isNotEmpty()) {
                segmentedSection(keyPrefix = "transport_${draft.type}_${transportItems.size}", title = "传输与 TLS", count = transportItems.size) { index, count ->
                    when (transportItems[index]) {
                        "tls" -> SwitchSegmentedItem(index, count, "TLS", draft.tls) {
                            draft = draft.copy(tls = it)
                        }
                        "sni" -> NavSegmentedItem(index, count, "SNI", draft.sni.ifEmpty { "--" }) {
                            activeText = "sni"
                        }
                        "skipCertVerify" -> SwitchSegmentedItem(index, count, "跳过证书校验", draft.skipCertVerify) {
                            draft = draft.copy(skipCertVerify = it)
                        }
                        "network" -> NavSegmentedItem(index, count, "传输协议", draft.network) {
                            activeChoice = "network"
                        }
                        else -> NavSegmentedItem(index, count, "Flow", draft.flow.ifEmpty { "无" }) {
                            activeChoice = "flow"
                        }
                    }
                }
            }

            if (original != null) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            viewModel.deleteCustomProxy(original.name)
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("删除")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeChoice) {
        "type" -> SingleChoiceDialog(
            title = "协议",
            options = SupportedProtocols,
            selected = draft.type,
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(type = it) }
        )
        "cipher" -> SingleChoiceDialog(
            title = "加密方式",
            options = listOf(
                "aes-256-gcm",
                "aes-128-gcm",
                "chacha20-ietf-poly1305",
                "2022-blake3-aes-128-gcm",
                "2022-blake3-aes-256-gcm",
                "auto"
            ),
            selected = draft.cipher,
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(cipher = it) }
        )
        "network" -> SingleChoiceDialog(
            title = "传输协议",
            options = listOf("tcp", "ws", "grpc", "h2"),
            selected = draft.network,
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(network = it) }
        )
        "flow" -> SingleChoiceDialog(
            title = "Flow",
            options = listOf("无", "xtls-rprx-vision"),
            selected = draft.flow.ifEmpty { "无" },
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(flow = if (it == "无") "" else it) }
        )
    }

    when (activeText) {
        "name" -> TextValueDialog("名称", draft.name, onDismiss = { activeText = null }) {
            draft = draft.copy(name = it); activeText = null
        }
        "server" -> TextValueDialog("服务器", draft.server, onDismiss = { activeText = null }) {
            draft = draft.copy(server = it); activeText = null
        }
        "port" -> TextValueDialog("端口", draft.port.toString(), isNumber = true, onDismiss = { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it in 1..65535 }?.let { draft = draft.copy(port = it) }
            activeText = null
        }
        "uuid" -> TextValueDialog("UUID", draft.uuid, onDismiss = { activeText = null }) {
            draft = draft.copy(uuid = it); activeText = null
        }
        "password" -> TextValueDialog("密码", draft.password, onDismiss = { activeText = null }) {
            draft = draft.copy(password = it); activeText = null
        }
        "username" -> TextValueDialog("用户名", draft.username, onDismiss = { activeText = null }) {
            draft = draft.copy(username = it); activeText = null
        }
        "privateKey" -> TextValueDialog("私钥", draft.privateKey, onDismiss = { activeText = null }) {
            draft = draft.copy(privateKey = it); activeText = null
        }
        "publicKey" -> TextValueDialog("公钥", draft.publicKey, onDismiss = { activeText = null }) {
            draft = draft.copy(publicKey = it); activeText = null
        }
        "sni" -> TextValueDialog("SNI", draft.sni, onDismiss = { activeText = null }) {
            draft = draft.copy(sni = it); activeText = null
        }
    }
}
