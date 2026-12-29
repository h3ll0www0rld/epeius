package com.epeius.app.ui.screen.proxies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.ui.components.EmptyStateIcon

internal enum class NodeSortMode(val label: String) {
    DEFAULT("默认"),
    DELAY("延迟"),
    NAME("名称")
}

internal data class DisplayedGroup(
    val group: ProxyGroupUi,
    val nodes: List<ProxyNodeUi>,
    val expanded: Boolean
)

internal fun buildDisplayedGroups(
    groups: List<ProxyGroupUi>,
    trimmedQuery: String,
    sortMode: NodeSortMode,
    expandedMap: Map<String, Boolean>
): List<DisplayedGroup> = groups.mapNotNull { group ->
    val filteredNodes = if (trimmedQuery.isEmpty()) {
        group.nodes
    } else {
        val matched = group.nodes.filter {
            it.name.contains(trimmedQuery, ignoreCase = true) ||
                it.protocol.contains(trimmedQuery, ignoreCase = true)
        }
        if (matched.isNotEmpty() || group.name.contains(trimmedQuery, ignoreCase = true)) {
            if (matched.isNotEmpty()) matched else group.nodes
        } else {
            return@mapNotNull null
        }
    }
    val sortedNodes = when (sortMode) {
        NodeSortMode.DEFAULT -> filteredNodes
        NodeSortMode.DELAY -> filteredNodes.sortedBy {
            val d = it.delayMs
            if (d == null || d <= 0) Int.MAX_VALUE else d
        }
        NodeSortMode.NAME -> filteredNodes.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        )
    }
    val expanded = if (trimmedQuery.isNotEmpty()) {
        true
    } else {
        expandedMap[group.name] ?: false
    }
    DisplayedGroup(group = group, nodes = sortedNodes, expanded = expanded)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyGroupsList(
    displayedGroups: List<DisplayedGroup>,
    listState: LazyListState,
    singleColumn: Boolean,
    hasQuery: Boolean = false,
    onToggleExpand: (String, Boolean) -> Unit,
    onLocate: (ProxyGroupUi) -> Unit,
    onTestGroup: (String) -> Unit,
    onSelectNode: (String, String) -> Unit,
    onTestNodeDelay: (String, String) -> Unit
) {
    val columns = if (singleColumn) 1 else 2
    if (displayedGroups.isEmpty()) {
        EmptyStateIcon(
            icon = Icons.Rounded.Hub,
            label = if (hasQuery) "无匹配项" else "暂无策略组"
        )
        return
    }
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        displayedGroups.forEach { dg ->
            val group = dg.group
            val nodeRows = dg.nodes.chunked(columns)
            val showRows = dg.expanded && nodeRows.isNotEmpty()

            item(key = "hdr_${group.name}", contentType = "group_header") {
                Box(
                    modifier = Modifier.animateItem(
                        fadeInSpec = fadeSpec,
                        placementSpec = placementSpec,
                        fadeOutSpec = fadeSpec
                    )
                ) {
                    ProxyGroupHeader(
                        group = group,
                        expanded = dg.expanded,
                        hasRows = showRows,
                        canLocate = group.selected.isNotBlank() && dg.nodes.isNotEmpty(),
                        onToggleExpand = { onToggleExpand(group.name, !dg.expanded) },
                        onLocate = { onLocate(group) },
                        onTestGroup = { onTestGroup(group.name) }
                    )
                }
            }

            if (showRows) {
                itemsIndexed(
                    items = nodeRows,
                    key = { rowIdx, _ -> "row_${group.name}_${columns}_$rowIdx" },
                    contentType = { _, _ -> "node_row" }
                ) { _, rowNodes ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = fadeSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeSpec
                        )
                    ) {
                        NodeRowContainer(
                            rowNodes = rowNodes,
                            selectedName = group.selected,
                            singleColumn = singleColumn,
                            selectable = true,
                            onNodeClick = { node -> onSelectNode(group.name, node.name) },
                            onNodeDelayClick = { node -> onTestNodeDelay(group.name, node.name) }
                        )
                    }
                }
            }

            item(key = "spc_${group.name}", contentType = "group_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyProvidersList(
    providers: List<ProxyProviderUi>,
    expandedMap: Map<String, Boolean>,
    singleColumn: Boolean,
    onToggleExpand: (String, Boolean) -> Unit,
    onRefresh: (ProxyProviderUi) -> Unit,
    onTestProvider: (String) -> Unit,
    onTestNodeDelay: (String, String) -> Unit
) {
    val columns = if (singleColumn) 1 else 2
    if (providers.isEmpty()) {
        EmptyStateIcon(
            icon = Icons.Rounded.CloudDownload,
            label = "暂无集合"
        )
        return
    }
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        providers.forEach { p ->
            val expanded = expandedMap[p.name] ?: false
            val nodeRows = p.nodes.chunked(columns)
            val showRows = expanded && nodeRows.isNotEmpty()

            item(key = "phdr_${p.name}", contentType = "provider_header") {
                Box(
                    modifier = Modifier.animateItem(
                        fadeInSpec = fadeSpec,
                        placementSpec = placementSpec,
                        fadeOutSpec = fadeSpec
                    )
                ) {
                    ProxyProviderHeader(
                        provider = p,
                        expanded = expanded,
                        hasRows = showRows,
                        onToggleExpand = { onToggleExpand(p.name, !expanded) },
                        onRefresh = { onRefresh(p) },
                        onTestProvider = { onTestProvider(p.name) }
                    )
                }
            }

            if (showRows) {
                itemsIndexed(
                    items = nodeRows,
                    key = { rowIdx, _ -> "prow_${p.name}_${columns}_$rowIdx" },
                    contentType = { _, _ -> "provider_node_row" }
                ) { _, rowNodes ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = fadeSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeSpec
                        )
                    ) {
                        NodeRowContainer(
                            rowNodes = rowNodes,
                            selectedName = null,
                            singleColumn = singleColumn,
                            selectable = false,
                            onNodeClick = { node -> onTestNodeDelay(p.name, node.name) },
                            onNodeDelayClick = { node -> onTestNodeDelay(p.name, node.name) }
                        )
                    }
                }
            }

            item(key = "pspc_${p.name}", contentType = "provider_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun NodeRowContainer(
    rowNodes: List<ProxyNodeUi>,
    selectedName: String?,
    singleColumn: Boolean,
    selectable: Boolean,
    onNodeClick: (ProxyNodeUi) -> Unit,
    onNodeDelayClick: (ProxyNodeUi) -> Unit
) {
    if (singleColumn) {
        val node = rowNodes.first()
        ProxyNodeSingleRowTile(
            node = node,
            selected = selectedName != null && node.name == selectedName,
            onClick = { onNodeClick(node) },
            onDelayClick = { onNodeDelayClick(node) },
            modifier = Modifier.padding(top = 8.dp),
            selectable = selectable
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rowNodes.forEach { node ->
                ProxyNodeTile(
                    node = node,
                    selected = selectedName != null && node.name == selectedName,
                    onClick = { onNodeClick(node) },
                    onDelayClick = { onNodeDelayClick(node) },
                    modifier = Modifier.weight(1f),
                    selectable = selectable
                )
            }
            if (rowNodes.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
