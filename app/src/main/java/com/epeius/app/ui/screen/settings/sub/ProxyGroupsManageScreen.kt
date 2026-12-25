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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.ProxyGroupIcon
import com.epeius.app.ui.components.segmentedItems
import com.epeius.app.ui.navigation.EpeiusRoutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyGroupsManageScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val groups by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val report by viewModel.validationReport.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("策略组") },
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
        if (groups.isEmpty()) {
            EmptyStateIcon(
                icon = Icons.Rounded.Hub,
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
                    items = groups,
                    key = { it.name },
                    contentType = "group_item"
                ) { index, count, g ->
                    val summary = if (g.includeAll) {
                        "${g.type} · 全部"
                    } else {
                        "${g.type} · ${g.proxies.size} 节点 · ${g.use.size} 集合"
                    }
                    val issues = report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name)
                    NavSegmentedItem(
                        index = index,
                        count = count,
                        title = g.name,
                        valueText = summary,
                        leadingIcon = {
                            ProxyGroupIcon(
                                iconUrl = g.icon.ifBlank { null },
                                fallbackName = g.name,
                                size = 32.dp
                            )
                        },
                        issues = issues,
                        issuesTitle = "策略组「${g.name}」",
                        onClick = { onEdit(g.name) }
                    )
                }
                item { Spacer(modifier = Modifier.navigationBarsPadding()) }
            }
        }
    }
}
