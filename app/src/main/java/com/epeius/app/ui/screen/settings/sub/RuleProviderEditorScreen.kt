package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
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
import com.epeius.app.data.model.RuleProviderUi
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SingleEntityPickerSheet
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleProviderEditorScreen(
    viewModel: EpeiusViewModel,
    existingName: String?,
    onBack: () -> Unit
) {
    val providers by viewModel.ruleProviders.collectAsStateWithLifecycle()
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val customProxies by viewModel.customProxies.collectAsStateWithLifecycle()
    val original = remember(existingName) {
        providers.firstOrNull { it.name == existingName }
    }
    var draft by remember(existingName) {
        mutableStateOf(original ?: RuleProviderUi(name = ""))
    }

    var activeText by remember { mutableStateOf<String?>(null) }
    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeSpecial by remember { mutableStateOf<String?>(null) }

    val canSave = draft.name.isNotBlank() &&
        if (draft.vehicleType == "http") draft.url.isNotBlank() else draft.path.isNotBlank()

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(if (original == null) "添加规则集合" else "编辑规则集合") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (original != null) {
                        IconButton(
                            onClick = {
                                viewModel.deleteRuleProvider(original.name)
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(
                        enabled = canSave,
                        onClick = {
                            val ext = when (draft.format) {
                                "mrs" -> "mrs"
                                "text" -> "txt"
                                else -> "yaml"
                            }
                            val finalPath = draft.path.ifBlank { "./rule_providers/${draft.name.trim()}.$ext" }
                            viewModel.upsertRuleProvider(
                                original?.name,
                                draft.copy(name = draft.name.trim(), path = finalPath)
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
            val baseKeys = buildList {
                add("name")
                add("type")
                add("behavior")
                add("format")
                if (draft.vehicleType == "http") {
                    add("url")
                    add("path")
                    add("interval")
                    add("proxy")
                } else {
                    add("path")
                }
            }
            segmentedSection(keyPrefix = "rp_base_${baseKeys.size}", title = "基础", count = baseKeys.size) { index, count ->
                when (baseKeys[index]) {
                    "name" -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) {
                        activeText = "name"
                    }
                    "type" -> NavSegmentedItem(index, count, "类型", draft.vehicleType) {
                        activeChoice = "type"
                    }
                    "behavior" -> NavSegmentedItem(index, count, "行为", draft.behavior) {
                        activeChoice = "behavior"
                    }
                    "format" -> NavSegmentedItem(index, count, "格式", draft.format) {
                        activeChoice = "format"
                    }
                    "url" -> NavSegmentedItem(index, count, "订阅地址", draft.url.ifEmpty { "--" }) {
                        activeText = "url"
                    }
                    "path" -> NavSegmentedItem(index, count, "文件路径", draft.path.ifEmpty { "--" }) {
                        activeText = "path"
                    }
                    "interval" -> NavSegmentedItem(index, count, "更新间隔", "${draft.interval} s") {
                        activeText = "interval"
                    }
                    else -> NavSegmentedItem(index, count, "下载代理", draft.proxy.ifEmpty { "默认" }) {
                        activeSpecial = "proxy"
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeChoice) {
        "type" -> SingleChoiceDialog(
            title = "类型",
            options = listOf("http", "file"),
            selected = draft.vehicleType,
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(vehicleType = it) }
        )
        "behavior" -> SingleChoiceDialog(
            title = "行为",
            options = listOf("domain", "ipcidr", "classical"),
            selected = draft.behavior,
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(behavior = it) }
        )
        "format" -> SingleChoiceDialog(
            title = "格式",
            options = listOf("mrs", "yaml", "text"),
            selected = draft.format,
            onDismiss = { activeChoice = null },
            onSelect = { draft = draft.copy(format = it) }
        )
    }

    when (activeText) {
        "name" -> TextValueDialog("名称", draft.name, onDismiss = { activeText = null }) {
            draft = draft.copy(name = it); activeText = null
        }
        "url" -> TextValueDialog("订阅地址", draft.url, onDismiss = { activeText = null }) {
            draft = draft.copy(url = it); activeText = null
        }
        "path" -> TextValueDialog("文件路径", draft.path, onDismiss = { activeText = null }) {
            draft = draft.copy(path = it); activeText = null
        }
        "interval" -> TextValueDialog("更新间隔", draft.interval.toString(), isNumber = true, onDismiss = { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { draft = draft.copy(interval = it) }
            activeText = null
        }
    }

    if (activeSpecial == "proxy") {
        val candidates = remember(groupConfigs, customProxies) {
            (listOf("DIRECT") + groupConfigs.map { it.name } + customProxies.map { it.name }).distinct()
        }
        SingleEntityPickerSheet(
            title = "下载代理",
            candidates = candidates,
            selected = draft.proxy,
            emptyLabel = "默认",
            onDismiss = { activeSpecial = null },
            onSelect = { draft = draft.copy(proxy = it) }
        )
    }
}
