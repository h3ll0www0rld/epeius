package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyGroupEditorScreen(
    viewModel: EpeiusViewModel,
    existingName: String?,
    onBack: () -> Unit
) {
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val customProxies by viewModel.customProxies.collectAsStateWithLifecycle()
    val proxyProviders by viewModel.proxyProviders.collectAsStateWithLifecycle()

    val original = remember(existingName) {
        groupConfigs.firstOrNull { it.name == existingName }
    }
    var draft by remember(existingName) {
        mutableStateOf(original ?: ProxyGroupConfig(name = ""))
    }

    var activeText by remember { mutableStateOf<String?>(null) }
    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeMultiSelect by remember { mutableStateOf<String?>(null) }
    var activeSinglePicker by remember { mutableStateOf<String?>(null) }

    val canSave = draft.name.isNotBlank() && (
        draft.proxies.isNotEmpty() ||
            draft.use.isNotEmpty() ||
            draft.includeAll ||
            draft.includeAllProxies ||
            draft.includeAllProviders
        )

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(if (original == null) "添加策略组" else "编辑策略组") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        enabled = canSave,
                        onClick = {
                            viewModel.upsertProxyGroup(
                                original?.name,
                                draft.copy(name = draft.name.trim())
                            )
                            onBack()
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            segmentedSection(keyPrefix = "base", title = "基础", count = 6) { index, count ->
                when (index) {
                    0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) { activeText = "name" }
                    1 -> NavSegmentedItem(index, count, "类型", draft.type) { activeChoice = "type" }
                    2 -> NavSegmentedItem(index, count, "图标", draft.icon.ifEmpty { "--" }) { activeText = "icon" }
                    3 -> SwitchSegmentedItem(index, count, "隐藏", draft.hidden) { draft = draft.copy(hidden = it) }
                    4 -> SwitchSegmentedItem(index, count, "禁用 UDP", draft.disableUdp) { draft = draft.copy(disableUdp = it) }
                    else -> NavSegmentedItem(index, count, "空回退", draft.emptyFallback.ifEmpty { "COMPATIBLE" }) {
                        activeSinglePicker = "empty-fallback"
                    }
                }
            }

            val memberKeys = buildList {
                add("proxies")
                add("use")
                add("include-all")
                if (!draft.includeAll) {
                    add("include-all-proxies")
                    add("include-all-providers")
                }
                add("filter")
                add("exclude-filter")
                add("exclude-type")
            }
            segmentedSection(keyPrefix = "members_${memberKeys.size}", title = "成员与筛选", count = memberKeys.size) { index, count ->
                when (memberKeys[index]) {
                    "proxies" -> NavSegmentedItem(index, count, "节点与策略", "${draft.proxies.size} 项") { activeMultiSelect = "proxies" }
                    "use" -> NavSegmentedItem(index, count, "代理集合", "${draft.use.size} 项") { activeMultiSelect = "use" }
                    "include-all" -> SwitchSegmentedItem(index, count, "包含全部", draft.includeAll) { draft = draft.copy(includeAll = it) }
                    "include-all-proxies" -> SwitchSegmentedItem(index, count, "包含全部节点", draft.includeAllProxies) { draft = draft.copy(includeAllProxies = it) }
                    "include-all-providers" -> SwitchSegmentedItem(index, count, "包含全部集合", draft.includeAllProviders) { draft = draft.copy(includeAllProviders = it) }
                    "filter" -> NavSegmentedItem(index, count, "包含正则", draft.filter.ifEmpty { "--" }) { activeText = "filter" }
                    "exclude-filter" -> NavSegmentedItem(index, count, "排除正则", draft.excludeFilter.ifEmpty { "--" }) { activeText = "exclude-filter" }
                    else -> NavSegmentedItem(index, count, "排除类型", draft.excludeType.ifEmpty { "--" }) { activeMultiSelect = "exclude-type" }
                }
            }

            val policyKeys = buildList {
                when (draft.type) {
                    "select" -> {
                        add("default-selected")
                        add("url")
                    }
                    "url-test" -> {
                        add("url"); add("interval"); add("timeout"); add("tolerance")
                        add("lazy"); add("expected-status"); add("max-failed-times")
                    }
                    "load-balance" -> {
                        add("strategy")
                        if (draft.strategy != "round-robin") add("hash-key")
                        add("url"); add("interval"); add("timeout")
                        add("lazy"); add("expected-status"); add("max-failed-times")
                    }
                    else -> {
                        add("url"); add("interval"); add("timeout")
                        add("lazy"); add("expected-status"); add("max-failed-times")
                    }
                }
            }
            segmentedSection(keyPrefix = "policy_${draft.type}_${policyKeys.size}", title = "策略与测速", count = policyKeys.size) { index, count ->
                when (policyKeys[index]) {
                    "default-selected" -> NavSegmentedItem(index, count, "默认选中", draft.defaultSelected.ifEmpty { "--" }) {
                        activeSinglePicker = "default-selected"
                    }
                    "strategy" -> NavSegmentedItem(index, count, "均衡策略", draft.strategy.ifEmpty { "consistent-hashing" }) { activeChoice = "strategy" }
                    "hash-key" -> NavSegmentedItem(index, count, "哈希键", draft.hashKey.ifEmpty { "默认" }) { activeChoice = "hash-key" }
                    "url" -> NavSegmentedItem(index, count, "测速地址", draft.url.ifEmpty { "--" }) { activeText = "url" }
                    "interval" -> NavSegmentedItem(index, count, "测速间隔", if (draft.interval > 0) "${draft.interval} s" else "默认") { activeText = "interval" }
                    "timeout" -> NavSegmentedItem(index, count, "超时", if (draft.timeout > 0) "${draft.timeout} ms" else "默认") { activeText = "timeout" }
                    "tolerance" -> NavSegmentedItem(index, count, "容差", if (draft.tolerance > 0) "${draft.tolerance} ms" else "0 ms") { activeText = "tolerance" }
                    "lazy" -> SwitchSegmentedItem(index, count, "惰性测速", draft.lazy) { draft = draft.copy(lazy = it) }
                    "expected-status" -> NavSegmentedItem(index, count, "期望状态码", draft.expectedStatus.ifEmpty { "*" }) { activeText = "expected-status" }
                    else -> NavSegmentedItem(index, count, "最大失败次数", if (draft.maxFailedTimes > 0) draft.maxFailedTimes.toString() else "默认") { activeText = "max-failed-times" }
                }
            }

            if (original != null) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            viewModel.deleteProxyGroup(original.name)
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("删除")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    ProxyGroupEditorDialogs(
        draft = draft,
        groupConfigs = groupConfigs,
        customProxies = customProxies,
        proxyProviders = proxyProviders,
        activeChoice = activeChoice,
        activeMultiSelect = activeMultiSelect,
        activeSinglePicker = activeSinglePicker,
        activeText = activeText,
        onDraftChange = { draft = it },
        onDismissChoice = { activeChoice = null },
        onDismissMultiSelect = { activeMultiSelect = null },
        onDismissSinglePicker = { activeSinglePicker = null },
        onDismissText = { activeText = null }
    )
}
