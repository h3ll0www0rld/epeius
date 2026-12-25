package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.ConfigIssuesAction
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.formatDelay
import com.epeius.app.ui.components.segmentedItems
import com.epeius.app.ui.navigation.EpeiusRoutes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProxiesManageScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val proxies by viewModel.customProxies.collectAsStateWithLifecycle()
    val report by viewModel.validationReport.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("代理节点") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
    ) { innerPadding ->
        if (proxies.isEmpty()) {
            EmptyStateIcon(
                icon = Icons.Rounded.Router,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp)
            ) {
                segmentedItems(
                    items = proxies,
                    key = { it.name },
                    contentType = "proxy_item"
                ) { index, count, node ->
                    val issues = report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, node.name)
                    NavSegmentedItem(
                        index = index,
                        count = count,
                        title = node.name,
                        valueText = "${node.type} · ${node.server}:${node.port} · ${formatDelay(node.delayMs)}",
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConfigIssuesAction("代理节点「${node.name}」", issues)
                                IconButton(
                                    onClick = { viewModel.testCustomProxyDelay(node.name) },
                                    enabled = !node.testing
                                ) {
                                    if (node.testing) {
                                        LoadingIndicator(modifier = Modifier.size(20.dp))
                                    } else {
                                        Icon(Icons.Rounded.Speed, contentDescription = null)
                                    }
                                }
                            }
                        },
                        onClick = { onEdit(node.name) }
                    )
                }
                item { Spacer(modifier = Modifier.navigationBarsPadding()) }
            }
        }
    }
}
