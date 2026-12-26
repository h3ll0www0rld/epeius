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
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyProviderEditorScreen(
    viewModel: EpeiusViewModel,
    existingName: String?,
    onBack: () -> Unit
) {
    val providers by viewModel.proxyProviders.collectAsStateWithLifecycle()
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val customProxies by viewModel.customProxies.collectAsStateWithLifecycle()

    val original = remember(existingName) {
        providers.firstOrNull { it.name == existingName }
    }
    var draft by remember(existingName) {
        mutableStateOf(original ?: ProxyProviderUi(name = ""))
    }

    var activeText by remember { mutableStateOf<String?>(null) }
    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeSpecial by remember { mutableStateOf<String?>(null) }

    val canSave = draft.name.isNotBlank() &&
        if (draft.vehicleType == "http") draft.url.isNotBlank() else draft.path.isNotBlank()

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val ov = draft.override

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
                        0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) { activeText = "name" }
                        1 -> NavSegmentedItem(index, count, "类型", draft.vehicleType) { activeChoice = "type" }
                        2 -> NavSegmentedItem(index, count, "订阅地址", draft.url.ifEmpty { "--" }) { activeText = "url" }
                        3 -> NavSegmentedItem(index, count, "文件路径", draft.path.ifEmpty { "--" }) { activeText = "path" }
                        else -> NavSegmentedItem(index, count, "更新间隔", "${draft.interval} s") { activeText = "interval" }
                    }
                } else {
                    when (index) {
                        0 -> NavSegmentedItem(index, count, "名称", draft.name.ifEmpty { "--" }) { activeText = "name" }
                        1 -> NavSegmentedItem(index, count, "类型", draft.vehicleType) { activeChoice = "type" }
                        else -> NavSegmentedItem(index, count, "文件路径", draft.path.ifEmpty { "--" }) { activeText = "path" }
                    }
                }
            }

            val hcCount = if (draft.healthCheckEnable) 3 else 1
            segmentedSection(keyPrefix = "hc_$hcCount", title = "健康检查", count = hcCount) { index, count ->
                when (index) {
                    0 -> SwitchSegmentedItem(index, count, "启用", draft.healthCheckEnable) {
                        draft = draft.copy(healthCheckEnable = it)
                    }
                    1 -> NavSegmentedItem(index, count, "检测地址", draft.healthCheckUrl) { activeText = "healthCheckUrl" }
                    else -> NavSegmentedItem(index, count, "检测间隔", "${draft.healthCheckInterval} s") { activeText = "healthCheckInterval" }
                }
            }

            segmentedSection(keyPrefix = "filter", title = "筛选", count = 2) { index, count ->
                when (index) {
                    0 -> NavSegmentedItem(index, count, "包含正则", draft.filter.ifEmpty { "--" }) { activeText = "filter" }
                    else -> NavSegmentedItem(index, count, "排除正则", draft.excludeFilter.ifEmpty { "--" }) { activeText = "excludeFilter" }
                }
            }

            val ovKeys = buildList {
                add("additionalPrefix")
                add("additionalSuffix")
                add("proxyName")
                add("dialerProxy")
                add("ipVersion")
                add("udp")
                add("udpOverTcp")
                add("tfo")
                add("skipCertVerify")
                if (ov.skipCertVerify != true) add("nameCertVerify")
                add("up")
                add("down")
                add("overrideExpr")
            }
            segmentedSection(keyPrefix = "ov_${ovKeys.size}", title = "覆写", count = ovKeys.size) { index, count ->
                when (ovKeys[index]) {
                    "additionalPrefix" -> NavSegmentedItem(index, count, "节点名前缀", ov.additionalPrefix.ifEmpty { "--" }) { activeText = "additionalPrefix" }
                    "additionalSuffix" -> NavSegmentedItem(index, count, "节点名后缀", ov.additionalSuffix.ifEmpty { "--" }) { activeText = "additionalSuffix" }
                    "proxyName" -> NavSegmentedItem(index, count, "节点名替换", "${ov.proxyName.size} 条") { activeSpecial = "proxyName" }
                    "dialerProxy" -> NavSegmentedItem(index, count, "前置代理", ov.dialerProxy.ifEmpty { "不覆写" }) { activeSpecial = "dialerProxy" }
                    "ipVersion" -> NavSegmentedItem(index, count, "IP 版本", ov.ipVersion.ifEmpty { "不覆写" }) { activeChoice = "ipVersion" }
                    "udp" -> NavSegmentedItem(index, count, "UDP", triStateLabel(ov.udp)) { activeChoice = "udp" }
                    "udpOverTcp" -> NavSegmentedItem(index, count, "UDP over TCP", triStateLabel(ov.udpOverTcp)) { activeChoice = "udpOverTcp" }
                    "tfo" -> NavSegmentedItem(index, count, "TCP Fast Open", triStateLabel(ov.tfo)) { activeChoice = "tfo" }
                    "skipCertVerify" -> NavSegmentedItem(index, count, "跳过证书校验", triStateLabel(ov.skipCertVerify)) { activeChoice = "skipCertVerify" }
                    "nameCertVerify" -> NavSegmentedItem(index, count, "证书校验域名", ov.nameCertVerify.ifEmpty { "--" }) { activeText = "nameCertVerify" }
                    "up" -> NavSegmentedItem(index, count, "上行带宽", ov.up.ifEmpty { "--" }) { activeText = "up" }
                    "down" -> NavSegmentedItem(index, count, "下行带宽", ov.down.ifEmpty { "--" }) { activeText = "down" }
                    else -> NavSegmentedItem(index, count, "覆写表达式", "${ov.overrideExpr.size} 条") { activeSpecial = "overrideExpr" }
                }
            }

            if (original != null) {
                item(key = "delete_btn") {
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

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    ProxyProviderEditorDialogs(
        draft = draft,
        groupConfigs = groupConfigs,
        customProxies = customProxies,
        activeChoice = activeChoice,
        activeText = activeText,
        activeSpecial = activeSpecial,
        onDraftChange = { draft = it },
        onDismissChoice = { activeChoice = null },
        onDismissText = { activeText = null },
        onDismissSpecial = { activeSpecial = null }
    )
}
