package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.DragHandle
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.ProxyGroupIcon
import com.epeius.app.ui.components.dragReorderModifier
import com.epeius.app.ui.components.rememberLazyListDragReorderState
import com.epeius.app.ui.components.swapByIndex
import com.epeius.app.ui.navigation.EpeiusRoutes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val working = remember { mutableStateListOf<ProxyGroupConfig>() }

    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        onMove = { fromKey, toKey ->
            val fromIdx = working.indexOfFirst { it.name == fromKey }
            val toIdx = working.indexOfFirst { it.name == toKey }
            working.swapByIndex(fromIdx, toIdx)
        },
        onDragEnd = {
            viewModel.reorderProxyGroups(working.map { it.name })
        }
    )

    LaunchedEffect(groups, dragState.draggingKey) {
        if (dragState.draggingKey == null) {
            working.clear()
            working.addAll(groups)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
        if (working.isEmpty()) {
            EmptyStateIcon(
                icon = Icons.Rounded.Hub,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp)
            ) {
                itemsIndexed(
                    items = working,
                    key = { _, g -> g.name },
                    contentType = { _, _ -> "group_item" }
                ) { index, g ->
                    val summary = if (g.includeAll) {
                        "${g.type} · 全部"
                    } else {
                        "${g.type} · ${g.proxies.size} 节点 · ${g.use.size} 集合"
                    }
                    val issues = report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name)
                    Box(
                        modifier = dragReorderModifier(dragState, g.name)
                            .then(if (index > 0) Modifier.padding(top = ListItemDefaults.SegmentedGap) else Modifier)
                    ) {
                        NavSegmentedItem(
                            index = index,
                            count = working.size,
                            title = g.name,
                            valueText = summary,
                            leadingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (working.size > 1) {
                                        DragHandle(state = dragState, itemKey = g.name)
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    ProxyGroupIcon(
                                        iconUrl = g.icon.ifBlank { null },
                                        fallbackName = g.name,
                                        size = 32.dp
                                    )
                                }
                            },
                            issues = issues,
                            issuesTitle = "策略组「${g.name}」",
                            onClick = { onEdit(g.name) }
                        )
                    }
                }
                item(key = "bottom_spacer") { Spacer(modifier = Modifier.navigationBarsPadding()) }
            }
        }
    }
}
