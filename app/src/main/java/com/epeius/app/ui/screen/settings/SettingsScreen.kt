package com.epeius.app.ui.screen.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.model.ThemeMode
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedItems
import com.epeius.app.ui.components.segmentedSection
import com.epeius.app.ui.navigation.EpeiusRoutes
import kotlinx.coroutines.launch

private data class MihomoNavSpec(
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector
)

private val MihomoNavItems = listOf(
    MihomoNavSpec("通用", "日志级别 · 端口 · 局域网", EpeiusRoutes.SETTINGS_GENERAL, Icons.Rounded.Settings),
    MihomoNavSpec("DNS", "上游 · Fake-IP · 分流策略", EpeiusRoutes.SETTINGS_DNS, Icons.Rounded.Dns),
    MihomoNavSpec("TUN", "协议栈 · MTU · 分应用", EpeiusRoutes.SETTINGS_TUN, Icons.Rounded.VpnKey),
    MihomoNavSpec("域名嗅探", "协议端口 · 过滤列表", EpeiusRoutes.SETTINGS_SNIFFER, Icons.Rounded.Radar),
    MihomoNavSpec("代理节点", "节点管理 · 链接导入", EpeiusRoutes.SETTINGS_PROXIES, Icons.Rounded.Router),
    MihomoNavSpec("代理集合", "订阅源 · 健康检查", EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, Icons.Rounded.CloudDownload),
    MihomoNavSpec("策略组", "成员 · 测速策略", EpeiusRoutes.SETTINGS_PROXY_GROUPS, Icons.Rounded.Hub),
    MihomoNavSpec("静态 Hosts", "域名映射", EpeiusRoutes.SETTINGS_HOSTS, Icons.Rounded.Public),
    MihomoNavSpec("分流规则", "规则排序 · 匹配策略", EpeiusRoutes.SETTINGS_RULES, Icons.Rounded.Route),
    MihomoNavSpec("规则集合", "规则源 · 自动更新", EpeiusRoutes.SETTINGS_RULE_PROVIDERS, Icons.Rounded.FilterAlt),
    MihomoNavSpec("地理数据", "格式 · 加载器 · 数据源", EpeiusRoutes.SETTINGS_GEODATA, Icons.Rounded.Storage),
    MihomoNavSpec("缓存配置", "节点选择 · Fake-IP", EpeiusRoutes.SETTINGS_PROFILE, Icons.Rounded.Layers),
    MihomoNavSpec("NTP", "服务器 · 同步间隔", EpeiusRoutes.SETTINGS_NTP, Icons.Rounded.Schedule),
    MihomoNavSpec("TLS", "证书 · ECH · 客户端验证", EpeiusRoutes.SETTINGS_TLS, Icons.Rounded.Lock),
    MihomoNavSpec("实验性", "QUIC · 指纹 · IP4P", EpeiusRoutes.SETTINGS_EXPERIMENTAL, Icons.Rounded.Science)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    viewModel: EpeiusViewModel,
    onNavigate: (String) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val report by viewModel.validationReport.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "0.1.0" }
    }
    var query by remember { mutableStateOf("") }
    var showThemeDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importConfig(uri) { err ->
                scope.launch {
                    snackbarHostState.showSnackbar(if (err.isEmpty()) "已导入" else err)
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-yaml")
    ) { uri ->
        if (uri != null) {
            viewModel.exportConfig(uri) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(if (ok) "已导出" else "失败")
                }
            }
        }
    }

    val trimmed = query.trim()
    val searchResults = remember(trimmed) {
        if (trimmed.isEmpty()) emptyList() else SettingsSearchIndex.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true) ||
                it.keywords.contains(trimmed, ignoreCase = true)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("设置") },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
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
                placeholder = "搜索设置",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            if (trimmed.isNotEmpty()) {
                if (searchResults.isEmpty()) {
                    EmptyStateIcon(icon = Icons.Rounded.Search, label = "无匹配项")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        segmentedItems(
                            items = searchResults,
                            key = { "${it.route}_${it.title}" },
                            contentType = "search_item"
                        ) { index, count, entry ->
                            val issues = report.issuesForRoute(entry.route)
                            NavSegmentedItem(
                                index = index,
                                count = count,
                                title = entry.title,
                                valueText = entry.category,
                                issues = issues,
                                issuesTitle = "${entry.title} 配置问题",
                                onClick = {
                                    if (entry.route == ROUTE_CLIENT_THEME) {
                                        showThemeDialog = true
                                    } else {
                                        onNavigate(entry.route)
                                    }
                                }
                            )
                        }
                        item(key = "bottom_spacer", contentType = "spacer") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    segmentedSection(keyPrefix = "cfg", title = "配置", count = 2) { index, count ->
                        when (index) {
                            0 -> NavSegmentedItem(
                                index = index,
                                count = count,
                                title = "导入配置",
                                valueText = null,
                                leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                                onClick = { importLauncher.launch(arrayOf("*/*")) }
                            )
                            else -> NavSegmentedItem(
                                index = index,
                                count = count,
                                title = "导出配置",
                                valueText = null,
                                leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null) },
                                onClick = { exportLauncher.launch("config.yaml") }
                            )
                        }
                    }

                    segmentedSection(keyPrefix = "mihomo", title = "Mihomo", count = MihomoNavItems.size) { index, count ->
                        val spec = MihomoNavItems[index]
                        val issues = report.issuesForRoute(spec.route)
                        NavSegmentedItem(
                            index = index,
                            count = count,
                            title = spec.title,
                            valueText = spec.subtitle,
                            leadingIcon = { Icon(spec.icon, contentDescription = null) },
                            issues = issues,
                            issuesTitle = "${spec.title} 配置问题",
                            onClick = { onNavigate(spec.route) }
                        )
                    }

                    segmentedSection(keyPrefix = "client", title = "客户端", count = 3) { index, count ->
                        when (index) {
                            0 -> NavSegmentedItem(
                                index, count, "深色模式",
                                settings.appearance.themeMode.label,
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = { showThemeDialog = true }
                            )
                            1 -> SwitchSegmentedItem(
                                index, count, "动态颜色",
                                checked = settings.appearance.dynamicColor,
                                onCheckedChange = { checked ->
                                    viewModel.updateSettings {
                                        it.copy(appearance = it.appearance.copy(dynamicColor = checked))
                                    }
                                }
                            )
                            else -> NavSegmentedItem(
                                index, count, "版本",
                                appVersion,
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                trailingContent = {},
                                onClick = {}
                            )
                        }
                    }

                    item(key = "bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = "深色模式",
            options = ThemeMode.entries.map { it.label },
            selected = settings.appearance.themeMode.label,
            onDismiss = { showThemeDialog = false },
            onSelect = { label ->
                val mode = ThemeMode.entries.first { it.label == label }
                viewModel.updateSettings {
                    it.copy(appearance = it.appearance.copy(themeMode = mode))
                }
            }
        )
    }
}
