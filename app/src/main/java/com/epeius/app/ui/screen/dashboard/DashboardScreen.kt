package com.epeius.app.ui.screen.dashboard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.model.ProxyMode
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.ConnectedModeSelector
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.ProxyGroupIcon
import com.epeius.app.ui.components.SectionHeader
import com.epeius.app.ui.components.formatDelay
import com.epeius.app.ui.components.segmentedItems

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: EpeiusViewModel,
    onOpenProxies: () -> Unit,
    onOpenActivity: () -> Unit
) {
    val tunnel by viewModel.tunnelState.collectAsStateWithLifecycle()
    val groups by viewModel.proxyGroups.collectAsStateWithLifecycle()
    val overviewGroups = groups.take(4)

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.toggleTunnel()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            viewModel.toggleTunnel()
        }
    }

    val onToggleClick: () -> Unit = {
        if (tunnel.running) {
            viewModel.toggleTunnel()
        } else {
            val needNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            if (needNotif) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val prepareIntent = VpnService.prepare(context)
                if (prepareIntent != null) {
                    vpnPermissionLauncher.launch(prepareIntent)
                } else {
                    viewModel.toggleTunnel()
                }
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(text = "Epeius", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (tunnel.running) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Text(
                            text = if (tunnel.running) tunnel.mode.label else "已停止",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (tunnel.running) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item(key = "status_card", contentType = "status_card") {
                TunnelStatusCard(tunnel = tunnel, onToggleClick = onToggleClick)
            }

            item(key = "mode_selector", contentType = "mode_selector") {
                ConnectedModeSelector(
                    options = ProxyMode.entries.map { it.label },
                    selectedIndex = ProxyMode.entries.indexOf(tunnel.mode),
                    onSelect = { viewModel.setMode(ProxyMode.entries[it]) },
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            item(key = "traffic_card", contentType = "traffic_card") {
                Box(modifier = Modifier.padding(top = 12.dp)) {
                    TrafficChartCard(tunnel = tunnel)
                }
            }

            item(key = "metrics_row", contentType = "metrics_row") {
                Box(modifier = Modifier.padding(top = 12.dp)) {
                    DashboardMetricsRow(tunnel = tunnel, onOpenActivity = onOpenActivity)
                }
            }

            if (overviewGroups.isNotEmpty()) {
                item(key = "overview_hdr", contentType = "section_header") {
                    SectionHeader(
                        title = "策略概览",
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                }
                segmentedItems(
                    items = overviewGroups,
                    key = { "overview_${it.name}" },
                    contentType = "overview_group"
                ) { index, count, group ->
                    val selectedDelay = group.nodes.firstOrNull { it.name == group.selected }?.delayMs
                    NavSegmentedItem(
                        index = index,
                        count = count,
                        title = group.name,
                        valueText = "${group.selected} · ${formatDelay(selectedDelay)}",
                        leadingIcon = {
                            ProxyGroupIcon(
                                iconUrl = group.icon,
                                fallbackName = group.name,
                                size = 32.dp
                            )
                        },
                        onClick = onOpenProxies
                    )
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
