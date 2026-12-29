package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val g = settings.general

    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeText by remember { mutableStateOf<String?>(null) }
    var activeList by remember { mutableStateOf<String?>(null) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("通用") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            segmentedSection(keyPrefix = "run", title = "运行", count = 6) { index, count ->
                when (index) {
                    0 -> NavSegmentedItem(index, count, "日志级别", g.logLevel) { activeChoice = "log-level" }
                    1 -> SwitchSegmentedItem(index, count, "IPv6", g.ipv6) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(ipv6 = v)) }
                    }
                    2 -> SwitchSegmentedItem(index, count, "TCP 并发", g.tcpConcurrent) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(tcpConcurrent = v)) }
                    }
                    3 -> SwitchSegmentedItem(index, count, "统一延迟", g.unifiedDelay) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(unifiedDelay = v)) }
                    }
                    4 -> NavSegmentedItem(index, count, "进程匹配模式", g.findProcessMode) { activeChoice = "find-process-mode" }
                    else -> SwitchSegmentedItem(index, count, "ETag 支持", g.etagSupport) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(etagSupport = v)) }
                    }
                }
            }

            val hasAnyPort = g.mixedPort > 0 || g.port > 0 || g.socksPort > 0
            val inboundKeys = buildList {
                add("mixed-port")
                add("port")
                add("socks-port")
                add("allow-lan")
                if (g.allowLan) {
                    add("bind-address")
                    add("lan-allowed-ips")
                    add("lan-disallowed-ips")
                }
                if (hasAnyPort) {
                    add("inbound-tfo")
                }
            }
            segmentedSection(keyPrefix = "inbound_${inboundKeys.size}", title = "入站与端口", count = inboundKeys.size) { index, count ->
                when (inboundKeys[index]) {
                    "mixed-port" -> NavSegmentedItem(index, count, "混合端口", g.mixedPort.toString()) { activeText = "mixed-port" }
                    "port" -> NavSegmentedItem(index, count, "HTTP 端口", g.port.toString()) { activeText = "port" }
                    "socks-port" -> NavSegmentedItem(index, count, "SOCKS 端口", g.socksPort.toString()) { activeText = "socks-port" }
                    "allow-lan" -> SwitchSegmentedItem(index, count, "允许局域网连接", g.allowLan) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(allowLan = v)) }
                    }
                    "bind-address" -> NavSegmentedItem(index, count, "监听地址", g.bindAddress) { activeText = "bind-address" }
                    "lan-allowed-ips" -> NavSegmentedItem(index, count, "局域网允许 IP", "${g.lanAllowedIps.size} 项") { activeList = "lan-allowed-ips" }
                    "lan-disallowed-ips" -> NavSegmentedItem(index, count, "局域网禁止 IP", "${g.lanDisallowedIps.size} 项") { activeList = "lan-disallowed-ips" }
                    else -> SwitchSegmentedItem(index, count, "入站 TFO", g.inboundTfo) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(inboundTfo = v)) }
                    }
                }
            }

            val outboundKeys = buildList {
                add("global-client-fingerprint")
                add("global-ua")
                add("disable-keep-alive")
                if (!g.disableKeepAlive) {
                    add("keep-alive-idle")
                    add("keep-alive-interval")
                }
            }
            segmentedSection(keyPrefix = "outbound_${outboundKeys.size}", title = "连接与出站", count = outboundKeys.size) { index, count ->
                when (outboundKeys[index]) {
                    "global-client-fingerprint" -> NavSegmentedItem(index, count, "全局指纹", g.globalClientFingerprint.ifEmpty { "默认" }) { activeChoice = "global-client-fingerprint" }
                    "global-ua" -> NavSegmentedItem(index, count, "全局 UA", g.globalUa.ifEmpty { "默认" }) { activeText = "global-ua" }
                    "disable-keep-alive" -> SwitchSegmentedItem(index, count, "禁用保活", g.disableKeepAlive) { v ->
                        viewModel.updateSettings { it.copy(general = it.general.copy(disableKeepAlive = v)) }
                    }
                    "keep-alive-idle" -> NavSegmentedItem(index, count, "保活空闲", "${g.keepAliveIdle} s") { activeText = "keep-alive-idle" }
                    else -> NavSegmentedItem(index, count, "保活间隔", "${g.keepAliveInterval} s") { activeText = "keep-alive-interval" }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeChoice) {
        "log-level" -> SingleChoiceDialog("日志级别", listOf("silent", "error", "warning", "info", "debug"), g.logLevel, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(general = it.general.copy(logLevel = v)) }
        }
        "find-process-mode" -> SingleChoiceDialog("进程匹配模式", listOf("strict", "always", "off"), g.findProcessMode, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(general = it.general.copy(findProcessMode = v)) }
        }
        "global-client-fingerprint" -> {
            val opts = listOf("", "chrome", "firefox", "safari", "ios", "android", "edge", "360", "qq", "random", "randomized", "none")
            val labels = opts.map { if (it.isEmpty()) "默认" else it }
            val currentLabel = g.globalClientFingerprint.ifEmpty { "默认" }
            SingleChoiceDialog("全局指纹", labels, currentLabel, { activeChoice = null }) { v ->
                viewModel.updateSettings { it.copy(general = it.general.copy(globalClientFingerprint = if (v == "默认") "" else v)) }
            }
        }
    }

    when (activeText) {
        "mixed-port" -> TextValueDialog("混合端口", g.mixedPort.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it in 0..65535 }?.let { p -> viewModel.updateSettings { it.copy(general = it.general.copy(mixedPort = p)) } }
            activeText = null
        }
        "port" -> TextValueDialog("HTTP 端口", g.port.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it in 0..65535 }?.let { p -> viewModel.updateSettings { it.copy(general = it.general.copy(port = p)) } }
            activeText = null
        }
        "socks-port" -> TextValueDialog("SOCKS 端口", g.socksPort.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it in 0..65535 }?.let { p -> viewModel.updateSettings { it.copy(general = it.general.copy(socksPort = p)) } }
            activeText = null
        }
        "bind-address" -> TextValueDialog("监听地址", g.bindAddress, false, { activeText = null }) { v ->
            if (v.isNotEmpty()) viewModel.updateSettings { it.copy(general = it.general.copy(bindAddress = v)) }
            activeText = null
        }
        "global-ua" -> TextValueDialog("全局 UA", g.globalUa, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(general = it.general.copy(globalUa = v)) }
            activeText = null
        }
        "keep-alive-idle" -> TextValueDialog("保活空闲", g.keepAliveIdle.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { s -> viewModel.updateSettings { it.copy(general = it.general.copy(keepAliveIdle = s)) } }
            activeText = null
        }
        "keep-alive-interval" -> TextValueDialog("保活间隔", g.keepAliveInterval.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { s -> viewModel.updateSettings { it.copy(general = it.general.copy(keepAliveInterval = s)) } }
            activeText = null
        }
        "interface-name" -> TextValueDialog("出站接口", g.interfaceName, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(general = it.general.copy(interfaceName = v)) }
            activeText = null
        }
        "routing-mark" -> TextValueDialog("路由标记", g.routingMark.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { m -> viewModel.updateSettings { it.copy(general = it.general.copy(routingMark = m)) } }
            activeText = null
        }
    }

    when (activeList) {
        "lan-allowed-ips" -> StringListEditorDialog("局域网允许 IP", g.lanAllowedIps, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(general = it.general.copy(lanAllowedIps = list)) }
            activeList = null
        }
        "lan-disallowed-ips" -> StringListEditorDialog("局域网禁止 IP", g.lanDisallowedIps, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(general = it.general.copy(lanDisallowedIps = list)) }
            activeList = null
        }
    }
}
