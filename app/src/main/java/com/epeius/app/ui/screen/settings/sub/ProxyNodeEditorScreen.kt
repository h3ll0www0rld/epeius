package com.epeius.app.ui.screen.settings.sub

import android.content.ClipboardManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import com.epeius.app.ui.components.EditorSaveDeleteActions
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TooltipIconButton
import com.epeius.app.ui.components.segmentedSection
import kotlinx.coroutines.launch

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
    var activeSpecial by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val portValid = draft.port in 1..65535 || (draft.type == "mieru" && draft.mieru.portRange.isNotBlank())
    val canSave = draft.name.isNotBlank() && draft.server.isNotBlank() && portValid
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
                    TooltipIconButton(tooltip = "返回", onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TooltipIconButton(tooltip = "从剪贴板导入", onClick = {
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
                        Icon(Icons.Rounded.ContentPaste, contentDescription = "从剪贴板导入")
                    }
                    EditorSaveDeleteActions(
                        canSave = canSave,
                        onSave = {
                            viewModel.upsertCustomProxy(original?.name, draft.copy(name = draft.name.trim()))
                            onBack()
                        },
                        onDelete = original?.let { target ->
                            {
                                viewModel.deleteCustomProxy(target.name)
                                onBack()
                            }
                        }
                    )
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
            segmentedSection(keyPrefix = "base", title = "基础", count = 6) { index, count ->
                when (index) {
                    0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) { activeText = "name" }
                    1 -> NavSegmentedItem(index, count, "协议", draft.type) { activeChoice = "type" }
                    2 -> NavSegmentedItem(index, count, "服务器", draft.server.ifEmpty { "--" }) { activeText = "server" }
                    3 -> NavSegmentedItem(index, count, "端口", draft.port.toString()) { activeText = "port" }
                    4 -> SwitchSegmentedItem(index, count, "UDP", draft.udp) { draft = draft.copy(udp = it) }
                    else -> SwitchSegmentedItem(index, count, "TCP Fast Open", draft.tfo) { draft = draft.copy(tfo = it) }
                }
            }

            val authItems = buildList {
                when (draft.type) {
                    "vless" -> { add("uuid"); add("packetEncoding") }
                    "vmess" -> add("uuid")
                    "tuic" -> { add("uuid"); add("password") }
                    "ss" -> { add("cipher"); add("password") }
                    "wireguard", "masque" -> { add("privateKey"); add("publicKey") }
                    "socks5", "http", "naive", "mieru", "shadowquic", "trusttunnel" -> { add("username"); add("password") }
                    "sudoku", "snell", "ssh" -> Unit
                    else -> add("password")
                }
                if (draft.type == "vmess") add("cipher")
            }
            if (authItems.isNotEmpty()) {
                segmentedSection(keyPrefix = "auth_${draft.type}", title = "认证", count = authItems.size) { index, count ->
                    when (val field = authItems[index]) {
                        "uuid" -> NavSegmentedItem(index, count, "UUID", draft.uuid.ifEmpty { "--" }) { activeText = field }
                        "packetEncoding" -> NavSegmentedItem(index, count, "数据包编码", draft.packetEncoding.ifEmpty { "默认" }) { activeChoice = "packetEncoding" }
                        "password" -> NavSegmentedItem(index, count, "密码", if (draft.password.isEmpty()) "--" else "••••••") { activeText = field }
                        "cipher" -> NavSegmentedItem(index, count, "加密方式", draft.cipher) { activeChoice = "cipher" }
                        "username" -> NavSegmentedItem(index, count, "用户名", draft.username.ifEmpty { "--" }) { activeText = field }
                        "privateKey" -> NavSegmentedItem(index, count, "私钥", draft.privateKey.ifEmpty { "--" }) { activeText = field }
                        "publicKey" -> NavSegmentedItem(index, count, "公钥", draft.publicKey.ifEmpty { "--" }) { activeText = field }
                    }
                }
            }

            if (draft.type == "sudoku") {
                sudokuNodeSections(
                    draft = draft,
                    onDraftChange = { draft = it },
                    onChoice = { activeChoice = it },
                    onText = { activeText = it },
                    onSpecial = { activeSpecial = it }
                )
            }
            if (draft.type == "naive") {
                naiveNodeSections(
                    draft = draft,
                    onDraftChange = { draft = it },
                    onChoice = { activeChoice = it },
                    onText = { activeText = it }
                )
            }
            extraProtocolNodeSections(
                draft = draft,
                onDraftChange = { draft = it },
                onChoice = { activeChoice = it },
                onText = { activeText = it },
                onSpecial = { activeSpecial = it }
            )

            if (draft.type == "ss") {
                val ssKeys = buildList {
                    add("plugin")
                    if (draft.plugin.isNotBlank()) add("pluginOpts")
                }
                segmentedSection(keyPrefix = "ss_plugin_${ssKeys.size}", title = "插件", count = ssKeys.size) { index, count ->
                    when (ssKeys[index]) {
                        "plugin" -> NavSegmentedItem(index, count, "插件", draft.plugin.ifEmpty { "无" }) { activeChoice = "plugin" }
                        else -> NavSegmentedItem(index, count, "插件参数", "${draft.pluginOpts.size} 项") { activeSpecial = "pluginOpts" }
                    }
                }
            }

            val alwaysTls = draft.type in setOf("trojan", "hysteria2", "tuic", "anytls", "trusttunnel")
            val tlsActive = alwaysTls || draft.tls
            val tlsKeys = buildList {
                if (draft.type !in setOf("wireguard", "ss", "sudoku", "naive", "mieru", "snell", "ssh", "shadowquic", "masque")) {
                    if (!alwaysTls) add("tls")
                    if (tlsActive && draft.type !in setOf("socks5", "http")) {
                        add("sni"); add("skipCertVerify"); add("alpn"); add("clientFingerprint")
                        if (draft.type in setOf("vless", "vmess")) {
                            add("realityPublicKey"); add("realityShortId")
                            if (draft.realityPublicKey.isNotBlank()) add("realitySupportX25519Mlkem768")
                        }
                    }
                }
            }
            if (tlsKeys.isNotEmpty()) {
                segmentedSection(keyPrefix = "tls_${draft.type}_${tlsKeys.size}", title = "TLS", count = tlsKeys.size) { index, count ->
                    when (tlsKeys[index]) {
                        "tls" -> SwitchSegmentedItem(index, count, "TLS", draft.tls) { draft = draft.copy(tls = it) }
                        "sni" -> NavSegmentedItem(index, count, "SNI", draft.sni.ifEmpty { "--" }) { activeText = "sni" }
                        "skipCertVerify" -> SwitchSegmentedItem(index, count, "跳过证书校验", draft.skipCertVerify) { draft = draft.copy(skipCertVerify = it) }
                        "alpn" -> NavSegmentedItem(index, count, "ALPN", if (draft.alpn.isEmpty()) "--" else draft.alpn.joinToString(", ")) { activeSpecial = "alpn" }
                        "clientFingerprint" -> NavSegmentedItem(index, count, "客户端指纹", draft.clientFingerprint.ifEmpty { "默认" }) { activeChoice = "clientFingerprint" }
                        "realityPublicKey" -> NavSegmentedItem(index, count, "Reality 公钥", draft.realityPublicKey.ifEmpty { "--" }) { activeText = "realityPublicKey" }
                        "realityShortId" -> NavSegmentedItem(index, count, "Reality Short ID", draft.realityShortId.ifEmpty { "--" }) { activeText = "realityShortId" }
                        else -> SwitchSegmentedItem(index, count, "支持 X25519MLKEM768", draft.realitySupportX25519Mlkem768) {
                            draft = draft.copy(realitySupportX25519Mlkem768 = it)
                        }
                    }
                }
            }

            val transportKeys = buildList {
                if (draft.type in setOf("vless", "vmess", "trojan")) {
                    add("network")
                    when (draft.network) {
                        "ws" -> { add("wsPath"); add("wsHost") }
                        "grpc" -> add("grpcServiceName")
                        "h2" -> { add("h2Path"); add("h2Host") }
                        "xhttp" -> if (draft.type == "vless") {
                            add("xhttpPath"); add("xhttpHost"); add("xhttpMode")
                            add("xhttpNoGrpcHeader"); add("xhttpPaddingBytes")
                            add("xhttpMaxConcurrency"); add("xhttpMaxConnections")
                            add("xhttpCMaxReuseTimes"); add("xhttpHMaxRequestTimes")
                            add("xhttpHMaxReusableSecs"); add("xhttpHKeepAlivePeriod")
                        }
                    }
                    if (draft.type == "vless") add("flow")
                }
            }
            if (transportKeys.isNotEmpty()) {
                val rs = draft.xhttpReuseSettings
                segmentedSection(keyPrefix = "tr_${draft.type}_${draft.network}_${transportKeys.size}", title = "传输", count = transportKeys.size) { index, count ->
                    when (transportKeys[index]) {
                        "network" -> NavSegmentedItem(index, count, "传输协议", draft.network) { activeChoice = "network" }
                        "wsPath" -> NavSegmentedItem(index, count, "WS 路径", draft.wsPath.ifEmpty { "--" }) { activeText = "wsPath" }
                        "wsHost" -> NavSegmentedItem(index, count, "WS Host", draft.wsHost.ifEmpty { "--" }) { activeText = "wsHost" }
                        "grpcServiceName" -> NavSegmentedItem(index, count, "gRPC 服务名", draft.grpcServiceName.ifEmpty { "--" }) { activeText = "grpcServiceName" }
                        "h2Path" -> NavSegmentedItem(index, count, "H2 路径", draft.h2Path.ifEmpty { "--" }) { activeText = "h2Path" }
                        "h2Host" -> NavSegmentedItem(index, count, "H2 Host", draft.h2Host.ifEmpty { "--" }) { activeText = "h2Host" }
                        "xhttpPath" -> NavSegmentedItem(index, count, "XHTTP 路径", draft.xhttpPath.ifEmpty { "--" }) { activeText = "xhttpPath" }
                        "xhttpHost" -> NavSegmentedItem(index, count, "XHTTP Host", draft.xhttpHost.ifEmpty { "--" }) { activeText = "xhttpHost" }
                        "xhttpMode" -> NavSegmentedItem(index, count, "XHTTP 模式", draft.xhttpMode.ifEmpty { "默认" }) { activeChoice = "xhttpMode" }
                        "xhttpNoGrpcHeader" -> SwitchSegmentedItem(index, count, "禁用 gRPC 请求头", draft.xhttpNoGrpcHeader) {
                            draft = draft.copy(xhttpNoGrpcHeader = it)
                        }
                        "xhttpPaddingBytes" -> NavSegmentedItem(index, count, "填充字节", draft.xhttpPaddingBytes.ifEmpty { "--" }) { activeText = "xhttpPaddingBytes" }
                        "xhttpMaxConcurrency" -> NavSegmentedItem(index, count, "最大并发", rs.maxConcurrency.ifEmpty { "--" }) { activeText = "xhttpMaxConcurrency" }
                        "xhttpMaxConnections" -> NavSegmentedItem(index, count, "最大连接数", rs.maxConnections.ifEmpty { "--" }) { activeText = "xhttpMaxConnections" }
                        "xhttpCMaxReuseTimes" -> NavSegmentedItem(index, count, "连接最大复用次数", rs.cMaxReuseTimes.ifEmpty { "--" }) { activeText = "xhttpCMaxReuseTimes" }
                        "xhttpHMaxRequestTimes" -> NavSegmentedItem(index, count, "单连接最大请求数", rs.hMaxRequestTimes.ifEmpty { "--" }) { activeText = "xhttpHMaxRequestTimes" }
                        "xhttpHMaxReusableSecs" -> NavSegmentedItem(index, count, "单连接最大复用时长", rs.hMaxReusableSecs.ifEmpty { "--" }) { activeText = "xhttpHMaxReusableSecs" }
                        "xhttpHKeepAlivePeriod" -> NavSegmentedItem(index, count, "保活周期", if (rs.hKeepAlivePeriod > 0) "${rs.hKeepAlivePeriod} s" else "默认") { activeText = "xhttpHKeepAlivePeriod" }
                        else -> NavSegmentedItem(index, count, "Flow", draft.flow.ifEmpty { "无" }) { activeChoice = "flow" }
                    }
                }
            }

            if (draft.type == "hysteria2") {
                val obfsKeys = buildList {
                    add("obfs")
                    if (draft.obfs == "salamander") add("obfsPassword")
                }
                segmentedSection(keyPrefix = "obfs_${obfsKeys.size}", title = "混淆", count = obfsKeys.size) { index, count ->
                    when (obfsKeys[index]) {
                        "obfs" -> NavSegmentedItem(index, count, "混淆类型", draft.obfs.ifEmpty { "无" }) { activeChoice = "obfs" }
                        else -> NavSegmentedItem(index, count, "混淆密码", if (draft.obfsPassword.isEmpty()) "--" else "••••••") { activeText = "obfsPassword" }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    ProxyNodeEditorDialogs(
        draft = draft,
        activeChoice = activeChoice,
        activeText = activeText,
        activeSpecial = activeSpecial,
        onDraftChange = { draft = it },
        onDismissChoice = { activeChoice = null },
        onDismissText = { activeText = null },
        onDismissSpecial = { activeSpecial = null }
    )
    SudokuNaiveNodeDialogs(
        draft = draft,
        activeChoice = activeChoice,
        activeText = activeText,
        activeSpecial = activeSpecial,
        onDraftChange = { draft = it },
        onDismissChoice = { activeChoice = null },
        onDismissText = { activeText = null },
        onDismissSpecial = { activeSpecial = null }
    )
    ExtraProtocolNodeDialogs(
        draft = draft,
        activeChoice = activeChoice,
        activeText = activeText,
        activeSpecial = activeSpecial,
        onDraftChange = { draft = it },
        onDismissChoice = { activeChoice = null },
        onDismissText = { activeText = null },
        onDismissSpecial = { activeSpecial = null }
    )
}
