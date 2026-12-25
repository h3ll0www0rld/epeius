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
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyProviderEditorScreen(
    viewModel: EpeiusViewModel,
    existingName: String?,
    onBack: () -> Unit
) {
    val providers by viewModel.proxyProviders.collectAsStateWithLifecycle()
    val original = remember(existingName) {
        providers.firstOrNull { it.name == existingName }
    }
    var draft by remember(existingName) {
        mutableStateOf(original ?: ProxyProviderUi(name = ""))
    }

    var activeText by remember { mutableStateOf<String?>(null) }
    var showTypeDialog by remember { mutableStateOf(false) }

    val canSave = draft.name.isNotBlank() &&
        if (draft.vehicleType == "http") draft.url.isNotBlank() else draft.path.isNotBlank()

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(if (original == null) "添加代理集合" else "编辑代理集合") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(
                        enabled = canSave,
                        onClick = {
                            val finalPath = draft.path.ifBlank { "./proxy_providers/${draft.name.trim()}.yaml" }
                            viewModel.upsertProxyProvider(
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
            val baseCount = if (draft.vehicleType == "http") 5 else 3
            segmentedSection(keyPrefix = "base_${draft.vehicleType}", title = "基础", count = baseCount) { index, count ->
                if (draft.vehicleType == "http") {
                    when (index) {
                        0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) {
                            activeText = "name"
                        }
                        1 -> NavSegmentedItem(index, count, "类型", draft.vehicleType) {
                            showTypeDialog = true
                        }
                        2 -> NavSegmentedItem(index, count, "订阅地址", draft.url.ifEmpty { "--" }) {
                            activeText = "url"
                        }
                        3 -> NavSegmentedItem(index, count, "文件路径", draft.path.ifEmpty { "--" }) {
                            activeText = "path"
                        }
                        else -> NavSegmentedItem(index, count, "更新间隔", "${draft.interval} s") {
                            activeText = "interval"
                        }
                    }
                } else {
                    when (index) {
                        0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) {
                            activeText = "name"
                        }
                        1 -> NavSegmentedItem(index, count, "类型", draft.vehicleType) {
                            showTypeDialog = true
                        }
                        else -> NavSegmentedItem(index, count, "文件路径", draft.path.ifEmpty { "--" }) {
                            activeText = "path"
                        }
                    }
                }
            }

            val hcCount = if (draft.healthCheckEnable) 3 else 1
            segmentedSection(keyPrefix = "hc_$hcCount", title = "健康检查", count = hcCount) { index, count ->
                when (index) {
                    0 -> SwitchSegmentedItem(index, count, "启用", draft.healthCheckEnable) {
                        draft = draft.copy(healthCheckEnable = it)
                    }
                    1 -> NavSegmentedItem(index, count, "检测地址", draft.healthCheckUrl) {
                        activeText = "healthCheckUrl"
                    }
                    else -> NavSegmentedItem(index, count, "检测间隔", "${draft.healthCheckInterval} s") {
                        activeText = "healthCheckInterval"
                    }
                }
            }

            segmentedSection(keyPrefix = "filter", title = "筛选", count = 2) { index, count ->
                when (index) {
                    0 -> NavSegmentedItem(index, count, "包含正则", draft.filter.ifEmpty { "--" }) {
                        activeText = "filter"
                    }
                    else -> NavSegmentedItem(index, count, "排除正则", draft.excludeFilter.ifEmpty { "--" }) {
                        activeText = "excludeFilter"
                    }
                }
            }

            if (original != null) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            viewModel.deleteProxyProvider(original.name)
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

    if (showTypeDialog) {
        SingleChoiceDialog(
            title = "类型",
            options = listOf("http", "file"),
            selected = draft.vehicleType,
            onDismiss = { showTypeDialog = false },
            onSelect = { draft = draft.copy(vehicleType = it) }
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
        "healthCheckUrl" -> TextValueDialog("检测地址", draft.healthCheckUrl, onDismiss = { activeText = null }) {
            draft = draft.copy(healthCheckUrl = it); activeText = null
        }
        "healthCheckInterval" -> TextValueDialog("检测间隔", draft.healthCheckInterval.toString(), isNumber = true, onDismiss = { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it > 0 }?.let { draft = draft.copy(healthCheckInterval = it) }
            activeText = null
        }
        "filter" -> TextValueDialog("包含正则", draft.filter, onDismiss = { activeText = null }) {
            draft = draft.copy(filter = it); activeText = null
        }
        "excludeFilter" -> TextValueDialog("排除正则", draft.excludeFilter, onDismiss = { activeText = null }) {
            draft = draft.copy(excludeFilter = it); activeText = null
        }
    }
}
