package com.epeius.app.ui.screen.activity

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.epeius.app.ui.components.ConnectedModeSelector
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.screen.settings.sub.rules.RuleEditorSheet
import com.epeius.app.ui.theme.TabularTextStyle
import kotlinx.coroutines.launch

private enum class ConnectionSort(val label: String) {
    TIME("时间"),
    DOWNLOAD("下载"),
    UPLOAD("上传")
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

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
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("活动", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = {
                        if (!paused) {
                            frozenConnections = liveConnections
                            frozenLogs = liveLogs
                        }
                        paused = !paused
                    }) {
                        Icon(
                            imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null
                        )
                    }
                    if (tabIndex == 0) {
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                ConnectionSort.entries.forEach { sort ->
                                    DropdownMenuItem(
                                        text = { Text(sort.label) },
                                        leadingIcon = {
                                            if (connSort == sort) {
                                                Icon(Icons.Rounded.Check, contentDescription = null)
                                            }
                                        },
                                        onClick = {
                                            connSort = sort
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) query = ""
                    }) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = null
                        )
                    }
                    IconButton(onClick = {
                        if (tabIndex == 0) {
                            viewModel.closeAllConnections()
                            if (paused) frozenConnections = emptyList()
                        } else {
                            viewModel.clearLogs()
                            if (paused) frozenLogs = emptyList()
                        }
                    }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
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

            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("筛选") },
                    singleLine = true,
                    textStyle = TabularTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (tabIndex == 0) {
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
                    EmptyStateIcon(icon = Icons.Rounded.SwapVert)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = filteredConnections,
                            key = { it.id },
                            contentType = { "conn" }
                        ) { conn ->
                            ConnectionRow(
                                conn = conn,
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
                    EmptyStateIcon(icon = Icons.AutoMirrored.Rounded.Article)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = filteredLogs,
                            key = { it.id },
                            contentType = { "log" }
                        ) { entry ->
                            LogRow(
                                entry = entry,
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
