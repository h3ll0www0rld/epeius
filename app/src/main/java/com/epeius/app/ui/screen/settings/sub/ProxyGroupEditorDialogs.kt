package com.epeius.app.ui.screen.settings.sub

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.ui.components.MultiEntityPickerSheet
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SingleEntityPickerSheet
import com.epeius.app.ui.components.TextValueDialog

internal val GroupTypes = listOf("select", "url-test", "fallback", "load-balance")
internal val LoadBalanceStrategies = listOf("consistent-hashing", "round-robin", "sticky-sessions")
internal val LoadBalanceHashKeys = listOf("", "in-user")
internal val BuiltinPolicies = listOf("DIRECT", "REJECT", "REJECT-DROP", "PASS", "COMPATIBLE")
internal val ProxyProtocolTypes = listOf(
    "shadowsocks", "shadowsocksr", "vmess", "vless", "trojan", "hysteria", "hysteria2",
    "tuic", "wireguard", "socks5", "http", "snell", "anytls", "mieru",
    "sudoku", "naive", "masque", "trusttunnel", "shadowquic", "ssh",
    "openvpn", "tailscale", "zerotier", "easytier", "gostrelay",
    "direct", "reject", "rejectdrop", "pass", "dns"
)

@Composable
internal fun ProxyGroupEditorDialogs(
    draft: ProxyGroupConfig,
    groupConfigs: List<ProxyGroupConfig>,
    customProxies: List<ProxyNodeConfig>,
    proxyProviders: List<ProxyProviderUi>,
    activeChoice: String?,
    activeMultiSelect: String?,
    activeSinglePicker: String?,
    activeText: String?,
    onDraftChange: (ProxyGroupConfig) -> Unit,
    onDismissChoice: () -> Unit,
    onDismissMultiSelect: () -> Unit,
    onDismissSinglePicker: () -> Unit,
    onDismissText: () -> Unit
) {
    when (activeChoice) {
        "type" -> SingleChoiceDialog("类型", GroupTypes, draft.type, onDismissChoice) {
            onDraftChange(draft.copy(type = it))
        }
        "strategy" -> SingleChoiceDialog("均衡策略", LoadBalanceStrategies, draft.strategy.ifEmpty { "consistent-hashing" }, onDismissChoice) {
            onDraftChange(draft.copy(strategy = it))
        }
        "hash-key" -> SingleChoiceDialog("哈希键", LoadBalanceHashKeys, draft.hashKey, onDismissChoice) {
            onDraftChange(draft.copy(hashKey = it))
        }
    }

    when (activeMultiSelect) {
        "proxies" -> {
            val candidates = remember(customProxies, groupConfigs, draft.name) {
                (BuiltinPolicies + customProxies.map { it.name } + groupConfigs.map { it.name }.filter { it != draft.name }).distinct()
            }
            MultiEntityPickerSheet(
                title = "节点与策略",
                selected = draft.proxies,
                candidates = candidates,
                onDismiss = onDismissMultiSelect,
                onConfirm = { onDraftChange(draft.copy(proxies = it)); onDismissMultiSelect() }
            )
        }
        "use" -> {
            val candidates = remember(proxyProviders) { proxyProviders.map { it.name } }
            MultiEntityPickerSheet(
                title = "代理集合",
                selected = draft.use,
                candidates = candidates,
                onDismiss = onDismissMultiSelect,
                onConfirm = { onDraftChange(draft.copy(use = it)); onDismissMultiSelect() }
            )
        }
        "exclude-type" -> {
            val currentTypes = remember(draft.excludeType) {
                draft.excludeType.split('|').map {
                    when (val t = it.trim().lowercase()) {
                        "ss" -> "shadowsocks"
                        "ssr" -> "shadowsocksr"
                        else -> t
                    }
                }.filter { it.isNotEmpty() }.distinct()
            }
            MultiEntityPickerSheet(
                title = "排除类型",
                selected = currentTypes,
                candidates = ProxyProtocolTypes,
                reorderable = false,
                onDismiss = onDismissMultiSelect,
                onConfirm = { list ->
                    onDraftChange(draft.copy(excludeType = list.joinToString("|")))
                    onDismissMultiSelect()
                }
            )
        }
    }

    when (activeSinglePicker) {
        "empty-fallback" -> {
            val candidates = remember(customProxies) {
                (listOf("COMPATIBLE", "DIRECT", "REJECT", "REJECT-DROP", "PASS") + customProxies.map { it.name }).distinct()
            }
            SingleEntityPickerSheet(
                title = "空回退",
                candidates = candidates,
                selected = draft.emptyFallback.ifEmpty { "COMPATIBLE" },
                onDismiss = onDismissSinglePicker,
                onSelect = { chosen ->
                    onDraftChange(draft.copy(emptyFallback = if (chosen == "COMPATIBLE") "" else chosen))
                }
            )
        }
        "default-selected" -> {
            val candidates = remember(draft.proxies, draft.use, proxyProviders) {
                val providerNodes = proxyProviders
                    .filter { it.name in draft.use }
                    .flatMap { p -> p.nodes.map { it.name } }
                (draft.proxies + providerNodes).distinct()
            }
            SingleEntityPickerSheet(
                title = "默认选中",
                candidates = candidates,
                selected = draft.defaultSelected,
                emptyLabel = "默认",
                onDismiss = onDismissSinglePicker,
                onSelect = { onDraftChange(draft.copy(defaultSelected = it)) }
            )
        }
    }

    when (activeText) {
        "name" -> TextValueDialog("名称", draft.name, onDismiss = onDismissText) {
            onDraftChange(draft.copy(name = it)); onDismissText()
        }
        "icon" -> TextValueDialog("图标", draft.icon, onDismiss = onDismissText) {
            onDraftChange(draft.copy(icon = it)); onDismissText()
        }
        "filter" -> TextValueDialog("包含正则", draft.filter, onDismiss = onDismissText) {
            onDraftChange(draft.copy(filter = it)); onDismissText()
        }
        "exclude-filter" -> TextValueDialog("排除正则", draft.excludeFilter, onDismiss = onDismissText) {
            onDraftChange(draft.copy(excludeFilter = it)); onDismissText()
        }
        "url" -> TextValueDialog("测速地址", draft.url, onDismiss = onDismissText) {
            onDraftChange(draft.copy(url = it)); onDismissText()
        }
        "interval" -> TextValueDialog("测速间隔", draft.interval.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(interval = it)) }
            onDismissText()
        }
        "timeout" -> TextValueDialog("超时", draft.timeout.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(timeout = it)) }
            onDismissText()
        }
        "tolerance" -> TextValueDialog("容差", draft.tolerance.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(tolerance = it)) }
            onDismissText()
        }
        "expected-status" -> TextValueDialog("期望状态码", draft.expectedStatus, onDismiss = onDismissText) {
            onDraftChange(draft.copy(expectedStatus = it)); onDismissText()
        }
        "max-failed-times" -> TextValueDialog("最大失败次数", draft.maxFailedTimes.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(maxFailedTimes = it)) }
            onDismissText()
        }
    }
}
