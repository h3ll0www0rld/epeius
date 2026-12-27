package com.epeius.app.ui.screen.activity

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.RuleCodec
import com.epeius.app.data.model.ConnectionUi
import com.epeius.app.data.model.LogEntryUi
import com.epeius.app.data.model.LogLevel
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.ConnectedModeSelector
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.segmentedItems
import com.epeius.app.ui.screen.settings.sub.rules.RuleEditorSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActivityScreen(viewModel: EpeiusViewModel) {
    val liveConnections by viewModel.connections.collectAsStateWithLifecycle()
    val liveLogs by viewModel.logs.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val proxyGroups by viewModel.proxyGroups.collectAsStateWithLifecycle()
    val ruleProviders by viewModel.ruleProviders.collectAsStateWithLifecycle()

    var tabIndex by remember { mutableIntStateOf(0) }
    var searchVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var netFilter by remember { mutableStateOf("ALL") }
    var levelFilter by remember { mutableStateOf<LogLevel?>(null) }
    var selectedConnection by remember { mutableStateOf<ConnectionUi?>(null) }
    var prefilledRule by remember { mutableStateOf<Pair<String, String>?>(null) }
    var paused by remember { mutableStateOf(false) }
    var frozenConnections by remember { mutableStateOf<List<ConnectionUi>>(emptyList()) }
    var frozenLogs by remember { mutableStateOf<List<LogEntryUi>>(emptyList()) }
    var connSort by remember { mutableStateOf(ConnectionSort.TIME) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    DisposableEffect(Unit) {
        viewModel.setActivityScreenActive(true)
        onDispose { viewModel.setActivityScreenActive(false) }
    }

    LaunchedEffect(Unit) {
        viewModel.ensureInstalledAppsLoaded()
    }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }

    val connections = if (paused) frozenConnections else liveConnections
    val logs = if (paused) frozenLogs else liveLogs

    val filteredConnections = remember(connections, query, netFilter, connSort) {
        val base = connections.filter { conn ->
            val matchNet = netFilter == "ALL" || conn.network.equals(netFilter, ignoreCase = true)
            val q = query.trim()
            val matchQuery = q.isEmpty() ||
                conn.host.contains(q, ignoreCase = true) ||
                conn.destinationIp.contains(q, ignoreCase = true) ||
                conn.rule.contains(q, ignoreCase = true) ||
                conn.process.contains(q, ignoreCase = true)
            matchNet && matchQuery
        }
        when (connSort) {
            ConnectionSort.TIME -> base
            ConnectionSort.DOWNLOAD -> base.sortedByDescending { it.downloadBytes }
            ConnectionSort.UPLOAD -> base.sortedByDescending { it.uploadBytes }
        }
    }

    val filteredLogs = remember(logs, query, levelFilter) {
        logs.filter { entry ->
            val matchLevel = levelFilter == null || entry.level == levelFilter
            val q = query.trim()
            val matchQuery = q.isEmpty() || entry.payload.contains(q, ignoreCase = true)
            matchLevel && matchQuery
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ActivityTopBar(
                scrollBehavior = scrollBehavior,
                tabIndex = tabIndex,
                paused = paused,
                searchVisible = searchVisible,
                connSort = connSort,
                sortMenuExpanded = sortMenuExpanded,
                onTogglePause = {
                    if (!paused) {
                        frozenConnections = liveConnections
                        frozenLogs = liveLogs
                    }
                    paused = !paused
                },
                onSortMenuExpandedChange = { sortMenuExpanded = it },
                onSelectSort = { connSort = it },
                onToggleSearch = {
                    searchVisible = !searchVisible
                    if (!searchVisible) query = ""
                },
                onClear = {
                    if (tabIndex == 0) {
                        viewModel.closeAllConnections()
                        if (paused) frozenConnections = emptyList()
                    } else {
                        viewModel.clearLogs()
                        if (paused) frozenLogs = emptyList()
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
                options = listOf("连接 (${connections.size})", "日志 (${logs.size})"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                CompactSearchPill(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = if (tabIndex == 0) "筛选连接" else "筛选日志",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            val tabEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = tabIndex,
                transitionSpec = { fadeIn(tabEffectsSpec) togetherWith fadeOut(tabEffectsSpec) },
                modifier = Modifier.weight(1f),
                label = "activity_tab"
            ) { currentTab ->
                Column(modifier = Modifier.fillMaxSize()) {
                    if (currentTab == 0) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(listOf("ALL", "TCP", "UDP"), key = { it }) { net ->
                                FilterChip(
                                    selected = netFilter == net,
                                    onClick = { netFilter = net },
                                    label = { Text(if (net == "ALL") "全部" else net) }
                                )
                            }
                        }
                        if (filteredConnections.isEmpty()) {
                            EmptyStateIcon(
                                icon = Icons.Rounded.SwapVert,
                                label = if (query.isNotBlank() || netFilter != "ALL") "无匹配项" else "暂无连接"
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                segmentedItems(
                                    items = filteredConnections,
                                    key = { it.id },
                                    contentType = "conn"
                                ) { index, count, conn ->
                                    ConnectionRow(
                                        conn = conn,
                                        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
                                        appLabel = if (conn.process.isNotBlank()) appLabelMap[conn.process] ?: conn.process else null,
                                        viewModel = viewModel,
                                        onClick = { selectedConnection = conn }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "all_levels") {
                                FilterChip(
                                    selected = levelFilter == null,
                                    onClick = { levelFilter = null },
                                    label = { Text("全部") }
                                )
                            }
                            items(LogLevel.entries, key = { it.name }) { level ->
                                FilterChip(
                                    selected = levelFilter == level,
                                    onClick = { levelFilter = level },
                                    label = { Text(level.label) }
                                )
                            }
                        }
                        if (filteredLogs.isEmpty()) {
                            EmptyStateIcon(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                label = if (query.isNotBlank() || levelFilter != null) "无匹配项" else "暂无日志"
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                segmentedItems(
                                    items = filteredLogs,
                                    key = { it.id },
                                    contentType = "log"
                                ) { index, count, entry ->
                                    LogRow(
                                        entry = entry,
                                        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
                                        onClick = {
                                            val cm = context.getSystemService(ClipboardManager::class.java)
                                            val text = "[${entry.timestamp}] [${entry.level.label}] ${entry.payload}"
                                            cm?.setPrimaryClip(ClipData.newPlainText("log", text))
                                            scope.launch {
                                                snackbarHostState.showSnackbar("已复制")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedConnection?.let { conn ->
        val canAddDomain = conn.host.isNotBlank() && !RuleCodec.isIpAddress(conn.host)
        val canAddApp = conn.process.isNotBlank()
        ConnectionDetailSheet(
            conn = conn,
            onDismiss = { selectedConnection = null },
            onCloseConnection = {
                viewModel.closeConnection(conn.id)
                if (paused) frozenConnections = frozenConnections.filterNot { it.id == conn.id }
                selectedConnection = null
            },
            onAddDomainRule = if (canAddDomain) {
                {
                    val root = RuleCodec.extractRootDomain(conn.host)
                    selectedConnection = null
                    prefilledRule = "DOMAIN-SUFFIX" to root
                }
            } else null,
            onAddAppRule = if (canAddApp) {
                {
                    val pkg = conn.process
                    selectedConnection = null
                    prefilledRule = "PROCESS-NAME" to pkg
                }
            } else null
        )
    }

    prefilledRule?.let { (rType, rPayload) ->
        val rawRules = remember(rules) {
            rules.map { r ->
                r.raw.ifBlank { RuleCodec.formatRuleString(r.type, r.payload, r.proxy, r.noResolve) }
            }
        }
        val availablePolicies = remember(groupConfigs, proxyGroups) {
            (groupConfigs.map { it.name } + proxyGroups.map { it.name }).distinct()
        }
        val ruleProviderNames = remember(ruleProviders) { ruleProviders.map { it.name } }
        RuleEditorSheet(
            initialType = rType,
            initialPayload = rPayload,
            initialProxy = availablePolicies.firstOrNull() ?: "DIRECT",
            isEditMode = false,
            availablePolicies = availablePolicies,
            ruleProviderNames = ruleProviderNames,
            installedApps = installedApps,
            appsLoading = appsLoading,
            onEnsureAppsLoaded = { viewModel.ensureInstalledAppsLoaded() },
            getCachedAppIcon = { viewModel.getCachedAppIcon(it) },
            loadAppIcon = { viewModel.loadAppIcon(it) },
            onDismiss = { prefilledRule = null },
            onSave = { ruleStr, insertTop ->
                viewModel.saveRules(RuleCodec.insertRule(rawRules, ruleStr, insertTop))
                prefilledRule = null
                scope.launch { snackbarHostState.showSnackbar("已添加规则") }
            }
        )
    }
}
