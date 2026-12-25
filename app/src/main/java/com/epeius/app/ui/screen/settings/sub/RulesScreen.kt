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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.epeius.app.data.ConfigIssue
import com.epeius.app.data.RuleCodec
import com.epeius.app.data.model.RuleUi
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.ConfigIssuesDialog
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.navigation.EpeiusRoutes
import com.epeius.app.ui.screen.settings.sub.rules.RuleEditorSheet
import com.epeius.app.ui.screen.settings.sub.rules.RuleRowItem
import com.epeius.app.ui.theme.TabularTextStyle

@OptIn(ExperimentalMaterial3Api::class)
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
    var reorderMode by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<RuleUi?>(null) }
    var activeIssues by remember { mutableStateOf<Pair<Int, List<ConfigIssue>>?>(null) }

    val rawRules = remember(rules) {
        rules.map { r ->
            r.raw.ifBlank { RuleCodec.formatRuleString(r.type, r.payload, r.proxy, r.noResolve) }
        }
    }
    val availablePolicies = remember(groupConfigs, proxyGroups) {
        (groupConfigs.map { it.name } + proxyGroups.map { it.name }).distinct()
    }
    val ruleProviderNames = remember(ruleProviders) {
        ruleProviders.map { it.name }
    }

    val filtered = remember(rules, query, reorderMode) {
        val q = if (reorderMode) "" else query.trim()
        if (q.isEmpty()) rules else rules.filter {
            it.type.contains(q, ignoreCase = true) ||
                it.payload.contains(q, ignoreCase = true) ||
                it.proxy.contains(q, ignoreCase = true)
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("分流规则") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${filtered.size}",
                            style = TabularTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    FilledTonalIconToggleButton(
                        checked = reorderMode,
                        onCheckedChange = { checked ->
                            reorderMode = checked
                            if (checked) query = ""
                        },
                        modifier = Modifier.padding(start = 6.dp, end = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (reorderMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                            contentDescription = null
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (!reorderMode) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!reorderMode) {
                CompactSearchPill(
                    query = query,
                    onQueryChange = { query = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            if (filtered.isEmpty()) {
                EmptyStateIcon(icon = Icons.Rounded.Route)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filtered,
                        key = { "${it.index}_${it.raw}" },
                        contentType = { "rule_item" }
                    ) { rule ->
                        val ruleIssues = report.issuesForItem(EpeiusRoutes.SETTINGS_RULES, rule.index.toString())
                        RuleRowItem(
                            rule = rule,
                            reorderMode = reorderMode,
                            canMoveUp = rule.index > 0,
                            canMoveDown = rule.index < rawRules.lastIndex,
                            hasError = ruleIssues.isNotEmpty(),
                            onErrorClick = { activeIssues = rule.index to ruleIssues },
                            onClick = { editingRule = rule },
                            onMoveUp = {
                                viewModel.saveRules(RuleCodec.moveRule(rawRules, rule.index, rule.index - 1))
                            },
                            onMoveDown = {
                                viewModel.saveRules(RuleCodec.moveRule(rawRules, rule.index, rule.index + 1))
                            },
                            onDelete = {
                                val next = rawRules.toMutableList().apply {
                                    if (rule.index in indices) removeAt(rule.index)
                                }
                                viewModel.saveRules(next)
                            }
                        )
                    }
                    item {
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
