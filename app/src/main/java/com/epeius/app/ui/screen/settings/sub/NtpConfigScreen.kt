package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import com.epeius.app.ui.components.RouteConfigIssuesAction
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleEntityPickerSheet
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection
import com.epeius.app.ui.navigation.EpeiusRoutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NtpConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customProxies by viewModel.customProxies.collectAsStateWithLifecycle()
    val proxyGroupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val ntp = settings.ntp

    var activeText by remember { mutableStateOf<String?>(null) }
    var showDialerPicker by remember { mutableStateOf(false) }

    val dialerCandidates = remember(customProxies, proxyGroupConfigs) {
        (listOf("DIRECT", "REJECT") + proxyGroupConfigs.map { it.name } + customProxies.map { it.name }).distinct()
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("NTP") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    RouteConfigIssuesAction(viewModel, EpeiusRoutes.SETTINGS_NTP, "NTP 配置问题")
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp)
        ) {
            val ntpCount = if (ntp.enable) 5 else 1
            segmentedSection(keyPrefix = "ntp_$ntpCount", count = ntpCount) { index, count ->
                when (index) {
                    0 -> SwitchSegmentedItem(index, count, "启用", ntp.enable) { checked ->
                        viewModel.updateSettings { it.copy(ntp = it.ntp.copy(enable = checked)) }
                    }
                    1 -> NavSegmentedItem(index, count, "服务器", ntp.server.ifEmpty { "--" }) {
                        activeText = "server"
                    }
                    2 -> NavSegmentedItem(index, count, "端口", ntp.port.toString()) {
                        activeText = "port"
                    }
                    3 -> NavSegmentedItem(index, count, "间隔", "${ntp.interval} m") {
                        activeText = "interval"
                    }
                    else -> NavSegmentedItem(index, count, "拨号代理", ntp.dialerProxy.ifEmpty { "默认" }) {
                        showDialerPicker = true
                    }
                }
            }
            item { Spacer(modifier = Modifier.navigationBarsPadding()) }
        }
    }

    when (activeText) {
        "server" -> TextValueDialog("服务器", ntp.server, onDismiss = { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(ntp = it.ntp.copy(server = v)) }
            activeText = null
        }
        "port" -> TextValueDialog("端口", ntp.port.toString(), isNumber = true, onDismiss = { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it in 1..65535 }?.let { p ->
                viewModel.updateSettings { it.copy(ntp = it.ntp.copy(port = p)) }
            }
            activeText = null
        }
        "interval" -> TextValueDialog("间隔", ntp.interval.toString(), isNumber = true, onDismiss = { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { m ->
                viewModel.updateSettings { it.copy(ntp = it.ntp.copy(interval = m)) }
            }
            activeText = null
        }
    }

    if (showDialerPicker) {
        SingleEntityPickerSheet(
            title = "拨号代理",
            candidates = dialerCandidates,
            selected = ntp.dialerProxy,
            emptyLabel = "默认",
            onDismiss = { showDialerPicker = false },
            onSelect = { chosen ->
                viewModel.updateSettings { it.copy(ntp = it.ntp.copy(dialerProxy = chosen)) }
            }
        )
    }
}
