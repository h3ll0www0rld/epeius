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
import com.epeius.app.data.model.PackageFilterMode
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.RouteConfigIssuesAction
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection
import com.epeius.app.ui.navigation.EpeiusRoutes

private val TunStacks = listOf("mips", "mixed", "gvisor", "system")
private val CongestionOptions = listOf("", "cubic", "reno", "bbr", "bbr3")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit,
    onOpenAppProxy: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tun = settings.tun

    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeText by remember { mutableStateOf<String?>(null) }
    var activeList by remember { mutableStateOf<String?>(null) }

    val packageSummary = when (tun.packageFilterMode) {
        PackageFilterMode.ALL -> "全部应用"
        PackageFilterMode.INCLUDE -> "白名单 · ${tun.includePackages.size} 应用"
        PackageFilterMode.EXCLUDE -> "黑名单 · ${tun.excludePackages.size} 应用"
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("TUN") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    RouteConfigIssuesAction(viewModel, EpeiusRoutes.SETTINGS_TUN, "TUN 配置问题")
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
            val ifaceKeys = buildList {
                add("enable")
                if (tun.enable) {
                    add("stack")
                    add("mtu")
                    if (settings.general.ipv6) add("inet6-address")
                    add("dns-hijack")
                }
            }
            segmentedSection(keyPrefix = "iface_${ifaceKeys.size}", title = "接口", count = ifaceKeys.size) { index, count ->
                when (ifaceKeys[index]) {
                    "enable" -> SwitchSegmentedItem(index, count, "启用", tun.enable) { v ->
                        viewModel.updateSettings { it.copy(tun = it.tun.copy(enable = v)) }
                    }
                    "stack" -> NavSegmentedItem(index, count, "协议栈", tun.stack) { activeChoice = "stack" }
                    "mtu" -> NavSegmentedItem(index, count, "MTU", tun.mtu.toString()) { activeText = "mtu" }
                    "inet6-address" -> NavSegmentedItem(index, count, "IPv6 地址", "${tun.inet6Address.size} 项") { activeList = "inet6-address" }
                    else -> NavSegmentedItem(index, count, "DNS 劫持", "${tun.dnsHijack.size} 项") { activeList = "dns-hijack" }
                }
            }

            if (tun.enable) {
                val routeKeys = buildList {
                    add("endpoint-independent-nat")
                    add("udp-timeout")
                    add("disable-icmp-forwarding")
                    if (!tun.disableIcmpForwarding) add("icmp-timeout")
                    if (tun.stack.equals("mips", ignoreCase = true)) add("congestion-controller")
                }
                segmentedSection(keyPrefix = "route_${routeKeys.size}", title = "路由与性能", count = routeKeys.size) { index, count ->
                    when (routeKeys[index]) {
                        "endpoint-independent-nat" -> SwitchSegmentedItem(index, count, "独立 NAT", tun.endpointIndependentNat) { v ->
                            viewModel.updateSettings { it.copy(tun = it.tun.copy(endpointIndependentNat = v)) }
                        }
                        "udp-timeout" -> NavSegmentedItem(index, count, "UDP 超时", "${tun.udpTimeout} s") { activeText = "udp-timeout" }
                        "disable-icmp-forwarding" -> SwitchSegmentedItem(index, count, "禁用 ICMP 转发", tun.disableIcmpForwarding) { v ->
                            viewModel.updateSettings { it.copy(tun = it.tun.copy(disableIcmpForwarding = v)) }
                        }
                        "icmp-timeout" -> NavSegmentedItem(index, count, "ICMP 超时", "${tun.icmpTimeout} s") { activeText = "icmp-timeout" }
                        else -> NavSegmentedItem(
                            index, count, "拥塞控制",
                            tun.congestionController.ifEmpty { "默认 (cubic)" }
                        ) { activeChoice = "congestion-controller" }
                    }
                }

                segmentedSection(keyPrefix = "app_proxy", title = "分应用", count = 1) { index, count ->
                    NavSegmentedItem(
                        index = index,
                        count = count,
                        title = "分应用代理",
                        valueText = packageSummary,
                        onClick = onOpenAppProxy
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeChoice) {
        "stack" -> SingleChoiceDialog("协议栈", TunStacks, tun.stack.lowercase(), { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(tun = it.tun.copy(stack = v)) }
        }
        "congestion-controller" -> {
            val labels = CongestionOptions.map { if (it.isEmpty()) "默认 (cubic)" else it }
            val currentLabel = if (tun.congestionController.isEmpty()) "默认 (cubic)" else tun.congestionController
            SingleChoiceDialog("拥塞控制", labels, currentLabel, { activeChoice = null }) { chosen ->
                val raw = if (chosen == "默认 (cubic)") "" else chosen
                viewModel.updateSettings { it.copy(tun = it.tun.copy(congestionController = raw)) }
            }
        }
    }

    when (activeText) {
        "mtu" -> TextValueDialog("MTU", tun.mtu.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it in 1280..65535 }?.let { m -> viewModel.updateSettings { it.copy(tun = it.tun.copy(mtu = m)) } }
            activeText = null
        }
        "udp-timeout" -> TextValueDialog("UDP 超时", tun.udpTimeout.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { s -> viewModel.updateSettings { it.copy(tun = it.tun.copy(udpTimeout = s)) } }
            activeText = null
        }
        "icmp-timeout" -> TextValueDialog("ICMP 超时", tun.icmpTimeout.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { s -> viewModel.updateSettings { it.copy(tun = it.tun.copy(icmpTimeout = s)) } }
            activeText = null
        }
    }

    when (activeList) {
        "inet6-address" -> StringListEditorDialog("IPv6 地址", tun.inet6Address, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(tun = it.tun.copy(inet6Address = list)) }; activeList = null
        }
        "dns-hijack" -> StringListEditorDialog("DNS 劫持", tun.dnsHijack, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(tun = it.tun.copy(dnsHijack = list)) }; activeList = null
        }
    }
}
