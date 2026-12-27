package com.epeius.app.ui.screen.proxies

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.ConnectedModeSelector
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.RotatingRefreshIcon
import com.epeius.app.ui.components.TooltipIconButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProxiesScreen(
    viewModel: EpeiusViewModel
) {
    val groups by viewModel.proxyGroups.collectAsStateWithLifecycle()
    val providers by viewModel.proxyProviders.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val singleColumn = appearance.proxySingleColumn
    val columns = if (singleColumn) 1 else 2

    var tabIndex by remember { mutableIntStateOf(0) }
    var searchVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(NodeSortMode.DEFAULT) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }
    val providerExpandedMap = remember { mutableStateMapOf<String, Boolean>() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val anyTesting = groups.any { it.testing }
    val anyUpdating = providers.any { it.updating }
    val trimmedQuery = query.trim()

    val displayedGroups by remember(groups, trimmedQuery, sortMode) {
        derivedStateOf { buildDisplayedGroups(groups, trimmedQuery, sortMode, expandedMap) }
    }

    val locateSelected: (ProxyGroupUi) -> Unit = { targetGroup ->
        expandedMap[targetGroup.name] = true
        var index = 0
        for (dg in displayedGroups) {
            if (dg.group.name == targetGroup.name) {
                val nodeIdx = dg.nodes.indexOfFirst { it.name == targetGroup.selected }
                val rowOffset = if (nodeIdx >= 0) 1 + (nodeIdx / columns) else 0
                val targetIndex = index + rowOffset
                scope.launch { listState.animateScrollToItem(targetIndex) }
                break
            }
            index += 1
            if (dg.expanded) index += (dg.nodes.size + columns - 1) / columns
            index += 1
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumFlexibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("策略") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                actions = {
                    if (tabIndex == 0) {
                        val searchLabel = if (searchVisible) "关闭搜索" else "搜索节点"
                        TooltipIconButton(
                            tooltip = searchLabel,
                            onClick = {
                                searchVisible = !searchVisible
                                if (!searchVisible) query = ""
                            }
                        ) {
                            Icon(
                                imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = searchLabel
                            )
                        }
                        Box {
                            TooltipIconButton(
                                tooltip = "排序方式",
                                onClick = { sortMenuExpanded = true }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "排序方式")
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                NodeSortMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        leadingIcon = {
                                            if (sortMode == mode) {
                                                Icon(Icons.Rounded.Check, contentDescription = null)
                                            }
                                        },
                                        onClick = {
                                            sortMode = mode
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    val columnLabel = if (singleColumn) "切换双列" else "切换单列"
                    TooltipIconButton(
                        tooltip = columnLabel,
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(appearance = it.appearance.copy(proxySingleColumn = !singleColumn))
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (singleColumn) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                            contentDescription = columnLabel
                        )
                    }
                    if (tabIndex == 0) {
                        TooltipIconButton(
                            tooltip = "全部测速",
                            onClick = { viewModel.testAllGroupsDelay() },
                            enabled = !anyTesting
                        ) {
                            if (anyTesting) {
                                LoadingIndicator(modifier = Modifier.size(24.dp))
                            } else {
                                Icon(Icons.Rounded.Speed, contentDescription = "全部测速")
                            }
                        }
                    } else {
                        TooltipIconButton(
                            tooltip = "刷新全部集合",
                            onClick = { viewModel.refreshAllProxyProviders() },
                            enabled = !anyUpdating
                        ) {
                            RotatingRefreshIcon(
                                updating = anyUpdating,
                                contentDescription = "刷新全部集合"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ConnectedModeSelector(
                options = listOf("策略组", "集合"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            AnimatedVisibility(
                visible = tabIndex == 1 && anyUpdating,
                enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AnimatedVisibility(
                visible = tabIndex == 0 && searchVisible,
                enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                CompactSearchPill(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "筛选节点",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            val tabEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = tabIndex,
                transitionSpec = { fadeIn(tabEffectsSpec) togetherWith fadeOut(tabEffectsSpec) },
                modifier = Modifier.weight(1f),
                label = "proxies_tab"
            ) { currentTab ->
                if (currentTab == 0) {
                    ProxyGroupsList(
                        displayedGroups = displayedGroups,
                        listState = listState,
                        singleColumn = singleColumn,
                        hasQuery = trimmedQuery.isNotEmpty(),
                        onToggleExpand = { name, expanded -> expandedMap[name] = expanded },
                        onLocate = locateSelected,
                        onTestGroup = { viewModel.testGroupDelay(it) },
                        onSelectNode = { g, n -> viewModel.selectProxy(g, n) },
                        onTestNodeDelay = { g, n -> viewModel.testNodeDelay(g, n) }
                    )
                } else {
                    ProxyProvidersList(
                        providers = providers,
                        expandedMap = providerExpandedMap,
                        singleColumn = singleColumn,
                        onToggleExpand = { name, expanded -> providerExpandedMap[name] = expanded },
                        onRefresh = { p -> if (!p.updating) viewModel.refreshProxyProvider(p.name) },
                        onTestProvider = { viewModel.testProxyProviderDelay(it) },
                        onTestNodeDelay = { p, n -> viewModel.testProviderNodeDelay(p, n) }
                    )
                }
            }
        }
    }
}
