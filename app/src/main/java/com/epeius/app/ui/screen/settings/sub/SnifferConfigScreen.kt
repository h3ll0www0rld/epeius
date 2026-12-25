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
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnifferConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sniffer = settings.sniffer

    var activeList by remember { mutableStateOf<String?>(null) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("域名嗅探") },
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
            val baseCount = if (sniffer.enable) 4 else 1
            segmentedSection(keyPrefix = "sniffer_base_$baseCount", title = "基础", count = baseCount) { index, count ->
                when (index) {
                    0 -> SwitchSegmentedItem(index, count, "启用", sniffer.enable) { v ->
                        viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(enable = v)) }
                    }
                    1 -> SwitchSegmentedItem(index, count, "强制 DNS 映射", sniffer.forceDnsMapping) { v ->
                        viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(forceDnsMapping = v)) }
                    }
                    2 -> SwitchSegmentedItem(index, count, "纯 IP 解析", sniffer.parsePureIp) { v ->
                        viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(parsePureIp = v)) }
                    }
                    else -> SwitchSegmentedItem(index, count, "覆盖目标地址", sniffer.overrideDestination) { v ->
                        viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(overrideDestination = v)) }
                    }
                }
            }

            if (sniffer.enable) {
                val portKeys = buildList {
                    add("HTTP")
                    if (sniffer.httpPorts.isNotEmpty()) add("HTTP-override")
                    add("TLS")
                    add("QUIC")
                }
                segmentedSection(keyPrefix = "sniffer_ports_${portKeys.size}", title = "协议端口", count = portKeys.size) { index, count ->
                    when (portKeys[index]) {
                        "HTTP" -> NavSegmentedItem(index, count, "HTTP", sniffer.httpPorts.joinToString(", ").ifEmpty { "0 项" }) { activeList = "HTTP" }
                        "HTTP-override" -> SwitchSegmentedItem(index, count, "HTTP 覆盖目标", sniffer.httpOverrideDest) { v ->
                            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(httpOverrideDest = v)) }
                        }
                        "TLS" -> NavSegmentedItem(index, count, "TLS", sniffer.tlsPorts.joinToString(", ").ifEmpty { "0 项" }) { activeList = "TLS" }
                        else -> NavSegmentedItem(index, count, "QUIC", sniffer.quicPorts.joinToString(", ").ifEmpty { "0 项" }) { activeList = "QUIC" }
                    }
                }

                segmentedSection(keyPrefix = "sniffer_filter", title = "过滤列表", count = 4) { index, count ->
                    when (index) {
                        0 -> NavSegmentedItem(index, count, "强制域名", "${sniffer.forceDomain.size} 项") { activeList = "force-domain" }
                        1 -> NavSegmentedItem(index, count, "跳过域名", "${sniffer.skipDomain.size} 项") { activeList = "skip-domain" }
                        2 -> NavSegmentedItem(index, count, "跳过源地址", "${sniffer.skipSrcAddress.size} 项") { activeList = "skip-src-address" }
                        else -> NavSegmentedItem(index, count, "跳过目标地址", "${sniffer.skipDstAddress.size} 项") { activeList = "skip-dst-address" }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeList) {
        "HTTP" -> StringListEditorDialog("HTTP", sniffer.httpPorts, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(httpPorts = list)) }; activeList = null
        }
        "TLS" -> StringListEditorDialog("TLS", sniffer.tlsPorts, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(tlsPorts = list)) }; activeList = null
        }
        "QUIC" -> StringListEditorDialog("QUIC", sniffer.quicPorts, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(quicPorts = list)) }; activeList = null
        }
        "force-domain" -> StringListEditorDialog("强制域名", sniffer.forceDomain, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(forceDomain = list)) }; activeList = null
        }
        "skip-domain" -> StringListEditorDialog("跳过域名", sniffer.skipDomain, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(skipDomain = list)) }; activeList = null
        }
        "skip-src-address" -> StringListEditorDialog("跳过源地址", sniffer.skipSrcAddress, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(skipSrcAddress = list)) }; activeList = null
        }
        "skip-dst-address" -> StringListEditorDialog("跳过目标地址", sniffer.skipDstAddress, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(sniffer = it.sniffer.copy(skipDstAddress = list)) }; activeList = null
        }
    }
}
