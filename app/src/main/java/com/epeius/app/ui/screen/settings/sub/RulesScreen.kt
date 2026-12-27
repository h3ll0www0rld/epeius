package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.ConfigIssue
import com.epeius.app.data.RuleCodec
import com.epeius.app.data.model.RuleUi
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.ConfigIssuesDialog
import com.epeius.app.ui.components.DragHandle
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.TooltipIconButton
import com.epeius.app.ui.components.dragReorderModifier
import com.epeius.app.ui.components.rememberLazyListDragReorderState
import com.epeius.app.ui.components.swapByIndex
import com.epeius.app.ui.navigation.EpeiusRoutes
import com.epeius.app.ui.screen.settings.sub.rules.RuleEditorSheet
import com.epeius.app.ui.screen.settings.sub.rules.RuleRowItem
import com.epeius.app.ui.theme.TabularTextStyle

private data class KeyedRule(val id: Long, val rule: RuleUi)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RulesScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val report by viewModel.validationReport.collectAsStateWithLifecycle()
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val proxyGroups by viewModel.proxyGroups.collectAsStateWithLifecycle()
    val ruleProviders by viewModel.ruleProviders.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<RuleUi?>(null) }
    var activeIssues by remember { mutableStateOf<Pair<Int, List<ConfigIssue>>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val working = remember { mutableStateListOf<KeyedRule>() }
    val nextId = remember { longArrayOf(0L) }

    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val rawOf: (RuleUi) -> String = { r ->
        r.raw.ifBlank { RuleCodec.formatRuleString(r.type, r.payload, r.proxy, r.noResolve) }
    }
    val rawRules = remember(rules) { rules.map(rawOf) }
    val availablePolicies = remember(groupConfigs, proxyGroups) {
        (groupConfigs.map { it.name } + proxyGroups.map { it.name }).distinct()
    }
    val ruleProviderNames = remember(ruleProviders) {
        ruleProviders.map { it.name }
    }

    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        onMove = { fromKey, toKey ->
            val fromIdx = working.indexOfFirst { it.id == fromKey }
            val toIdx = working.indexOfFirst { it.id == toKey }
            working.swapByIndex(fromIdx, toIdx)
        },
        onDragEnd = {
            viewModel.saveRules(working.map { rawOf(it.rule) })
        }
    )

    LaunchedEffect(rules, dragState.draggingKey) {
        if (dragState.draggingKey == null) {
            working.clear()
            rules.forEach { r ->
                working.add(KeyedRule(id = nextId[0]++, rule = r))
            }
        }
    }

    val trimmed = query.trim()
    val canDrag = trimmed.isEmpty() && working.size > 1
    val filtered = remember(working.toList(), trimmed) {
        if (trimmed.isEmpty()) working.toList() else working.filter {
            it.rule.type.contains(trimmed, ignoreCase = true) ||
                it.rule.payload.contains(trimmed, ignoreCase = true) ||
                it.rule.proxy.contains(trimmed, ignoreCase = true)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumFlexibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("分流规则") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                navigationIcon = {
                    TooltipIconButton(tooltip = "返回", onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "${filtered.size}",
                            style = TabularTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier.navigationBarsPadding()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "添加规则")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CompactSearchPill(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (filtered.isEmpty()) {
                EmptyStateIcon(
                    icon = Icons.Rounded.Route,
                    label = if (trimmed.isNotEmpty()) "无匹配项" else "暂无规则"
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = filtered,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "rule_item" }
                    ) { idx, item ->
                        val rule = item.rule
                        val ruleIssues = report.issuesForItem(EpeiusRoutes.SETTINGS_RULES, rule.index.toString())
                        RuleRowItem(
                            rule = rule,
                            displayIndex = if (canDrag) idx else rule.index,
                            dragHandle = if (canDrag) {
                                { DragHandle(state = dragState, itemKey = item.id) }
                            } else null,
                            hasError = ruleIssues.isNotEmpty(),
                            onErrorClick = { activeIssues = rule.index to ruleIssues },
                            onClick = { editingRule = rule },
                            modifier = dragReorderModifier(dragState, item.id)
                        )
                    }
                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Spacer(modifier = Modifier.navigationBarsPadding())
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        RuleEditorSheet(
            isEditMode = false,
            availablePolicies = availablePolicies,
            ruleProviderNames = ruleProviderNames,
            installedApps = installedApps,
            appsLoading = appsLoading,
            onEnsureAppsLoaded = { viewModel.ensureInstalledAppsLoaded() },
            getCachedAppIcon = { viewModel.getCachedAppIcon(it) },
            loadAppIcon = { viewModel.loadAppIcon(it) },
            onDismiss = { showAddSheet = false },
            onSave = { ruleStr, insertTop ->
                viewModel.saveRules(RuleCodec.insertRule(rawRules, ruleStr, insertTop))
                showAddSheet = false
            }
        )
    }

    editingRule?.let { target ->
        RuleEditorSheet(
            initialType = target.type,
            initialPayload = target.payload,
            initialProxy = target.proxy,
            initialNoResolve = target.noResolve,
            isEditMode = true,
            availablePolicies = availablePolicies,
            ruleProviderNames = ruleProviderNames,
            installedApps = installedApps,
            appsLoading = appsLoading,
            onEnsureAppsLoaded = { viewModel.ensureInstalledAppsLoaded() },
            getCachedAppIcon = { viewModel.getCachedAppIcon(it) },
            loadAppIcon = { viewModel.loadAppIcon(it) },
            onDismiss = { editingRule = null },
            onSave = { ruleStr, _ ->
                val next = rawRules.toMutableList().apply {
                    if (target.index in indices) set(target.index, ruleStr)
                }
                viewModel.saveRules(next)
                editingRule = null
            },
            onDelete = {
                val next = rawRules.toMutableList().apply {
                    if (target.index in indices) removeAt(target.index)
                }
                viewModel.saveRules(next)
                editingRule = null
            }
        )
    }

    activeIssues?.let { (idx, list) ->
        ConfigIssuesDialog("规则 #${idx + 1}", list) { activeIssues = null }
    }
}
