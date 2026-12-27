package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.RouteConfigIssuesAction
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.TooltipIconButton
import com.epeius.app.ui.components.rememberLazyListDragReorderState
import com.epeius.app.ui.components.segmentedSection
import com.epeius.app.ui.components.swapByIndex
import com.epeius.app.ui.navigation.EpeiusRoutes
import com.epeius.app.ui.screen.settings.sub.dns.DnsEditTarget
import com.epeius.app.ui.screen.settings.sub.dns.DnsEditorSheet
import com.epeius.app.ui.screen.settings.sub.dns.DnsSlotEntry
import com.epeius.app.ui.screen.settings.sub.dns.dnsItemKey
import com.epeius.app.ui.screen.settings.sub.dns.dnsSlotSection

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DnsConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit,
    onOpenNameserverPolicy: () -> Unit,
    onOpenProxyNameserverPolicy: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val proxyGroups by viewModel.proxyGroups.collectAsStateWithLifecycle()
    val dns = settings.dns

    val availablePolicies = remember(groupConfigs, proxyGroups) {
        (groupConfigs.map { it.name } + proxyGroups.map { it.name }).distinct()
    }

    var activeText by remember { mutableStateOf<String?>(null) }
    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeList by remember { mutableStateOf<String?>(null) }
    var editTarget by remember { mutableStateOf<DnsEditTarget?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val nextId = remember { longArrayOf(0L) }
    val slotWorking = remember {
        mapOf(
            "default-nameserver" to mutableStateListOf<DnsSlotEntry>(),
            "nameserver" to mutableStateListOf<DnsSlotEntry>(),
            "proxy-server-nameserver" to mutableStateListOf<DnsSlotEntry>(),
            "direct-nameserver" to mutableStateListOf<DnsSlotEntry>(),
            "fallback" to mutableStateListOf<DnsSlotEntry>()
        )
    }

    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val updateSlot: (String, (List<String>) -> List<String>) -> Unit = { slot, transform ->
        viewModel.updateSettings { state ->
            val d = state.dns
            val next = when (slot) {
                "default-nameserver" -> d.copy(defaultNameserver = transform(d.defaultNameserver))
                "nameserver" -> d.copy(nameserver = transform(d.nameserver))
                "proxy-server-nameserver" -> d.copy(proxyServerNameserver = transform(d.proxyServerNameserver))
                "direct-nameserver" -> d.copy(directNameserver = transform(d.directNameserver))
                "fallback" -> d.copy(fallback = transform(d.fallback))
                else -> d
            }
            state.copy(dns = next)
        }
    }

    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        canSwap = { fromKey, toKey ->
            val f = fromKey.toString()
            val t = toKey.toString()
            f.startsWith("dns|") && t.startsWith("dns|") &&
                f.substringBeforeLast('|') == t.substringBeforeLast('|')
        },
        onMove = { fromKey, toKey ->
            val slot = fromKey.toString().split('|').getOrNull(1) ?: return@rememberLazyListDragReorderState
            val list = slotWorking[slot] ?: return@rememberLazyListDragReorderState
            val fromIdx = list.indexOfFirst { dnsItemKey(slot, it.id) == fromKey }
            val toIdx = list.indexOfFirst { dnsItemKey(slot, it.id) == toKey }
            list.swapByIndex(fromIdx, toIdx)
        },
        onDragEnd = { key ->
            val slot = key.toString().split('|').getOrNull(1) ?: return@rememberLazyListDragReorderState
            val list = slotWorking[slot] ?: return@rememberLazyListDragReorderState
            val urls = list.map { it.url }
            updateSlot(slot) { urls }
        }
    )

    val syncSlot: (String, List<String>) -> Unit = { slot, source ->
        val list = slotWorking[slot]
        if (list != null) {
            list.clear()
            source.forEach { url -> list.add(DnsSlotEntry(nextId[0]++, url)) }
        }
    }

    LaunchedEffect(
        dns.defaultNameserver, dns.nameserver, dns.proxyServerNameserver,
        dns.directNameserver, dns.fallback, dragState.draggingKey
    ) {
        if (dragState.draggingKey == null) {
            syncSlot("default-nameserver", dns.defaultNameserver)
            syncSlot("nameserver", dns.nameserver)
            syncSlot("proxy-server-nameserver", dns.proxyServerNameserver)
            syncSlot("direct-nameserver", dns.directNameserver)
            syncSlot("fallback", dns.fallback)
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
                title = { Text("DNS") },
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
                    RouteConfigIssuesAction(viewModel, EpeiusRoutes.SETTINGS_DNS, "DNS 配置问题")
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            val baseKeys = buildList {
                add("enable")
                if (dns.enable) {
                    add("listen"); add("prefer-h3"); add("ipv6")
                    if (dns.ipv6) add("ipv6-timeout")
                    add("use-hosts"); add("use-system-hosts")
                    if (dns.proxyServerNameserver.isNotEmpty() || dns.respectRules) add("respect-rules")
                    add("cache-algorithm"); add("cache-max-size")
                }
            }
            segmentedSection(keyPrefix = "dns_base_${baseKeys.size}", title = "基础", count = baseKeys.size) { index, count ->
                when (baseKeys[index]) {
                    "enable" -> SwitchSegmentedItem(index, count, "启用", dns.enable) { v ->
                        viewModel.updateSettings { it.copy(dns = it.dns.copy(enable = v)) }
                    }
                    "listen" -> NavSegmentedItem(index, count, "监听地址", dns.listen.ifEmpty { "--" }) { activeText = "listen" }
                    "prefer-h3" -> SwitchSegmentedItem(index, count, "优先 HTTP/3", dns.preferH3) { v ->
                        viewModel.updateSettings { it.copy(dns = it.dns.copy(preferH3 = v)) }
                    }
                    "ipv6" -> SwitchSegmentedItem(index, count, "IPv6", dns.ipv6) { v ->
                        viewModel.updateSettings { it.copy(dns = it.dns.copy(ipv6 = v)) }
                    }
                    "ipv6-timeout" -> NavSegmentedItem(index, count, "IPv6 超时", "${dns.ipv6Timeout} ms") { activeText = "ipv6-timeout" }
                    "use-hosts" -> SwitchSegmentedItem(index, count, "使用 Hosts", dns.useHosts) { v ->
                        viewModel.updateSettings { it.copy(dns = it.dns.copy(useHosts = v)) }
                    }
                    "use-system-hosts" -> SwitchSegmentedItem(index, count, "使用系统 Hosts", dns.useSystemHosts) { v ->
                        viewModel.updateSettings { it.copy(dns = it.dns.copy(useSystemHosts = v)) }
                    }
                    "respect-rules" -> SwitchSegmentedItem(index, count, "遵循规则", dns.respectRules) { v ->
                        viewModel.updateSettings { it.copy(dns = it.dns.copy(respectRules = v)) }
                    }
                    "cache-algorithm" -> NavSegmentedItem(index, count, "缓存算法", dns.cacheAlgorithm) { activeChoice = "cache-algorithm" }
                    else -> NavSegmentedItem(index, count, "缓存容量", dns.cacheMaxSize.toString()) { activeText = "cache-max-size" }
                }
            }

            if (dns.enable) {
                val fakeIpKeys = buildList {
                    add("enhanced-mode")
                    if (dns.enhancedMode == "fake-ip") {
                        add("fake-ip-range")
                        if (dns.ipv6) add("fake-ip-range6")
                        add("fake-ip-filter-mode"); add("fake-ip-filter")
                        add("fake-ip-ttl"); add("fake-ip-disable-mapping")
                    }
                }
                segmentedSection(keyPrefix = "fakeip_${fakeIpKeys.size}", title = "Fake-IP", count = fakeIpKeys.size) { index, count ->
                    when (fakeIpKeys[index]) {
                        "enhanced-mode" -> NavSegmentedItem(index, count, "增强模式", dns.enhancedMode) { activeChoice = "enhanced-mode" }
                        "fake-ip-range" -> NavSegmentedItem(index, count, "Fake-IP 网段", dns.fakeIpRange.ifEmpty { "--" }) { activeText = "fake-ip-range" }
                        "fake-ip-range6" -> NavSegmentedItem(index, count, "Fake-IPv6 网段", dns.fakeIpRange6.ifEmpty { "--" }) { activeText = "fake-ip-range6" }
                        "fake-ip-filter-mode" -> NavSegmentedItem(index, count, "过滤模式", dns.fakeIpFilterMode) { activeChoice = "fake-ip-filter-mode" }
                        "fake-ip-filter" -> NavSegmentedItem(index, count, "过滤列表", "${dns.fakeIpFilter.size} 项") { activeList = "fake-ip-filter" }
                        "fake-ip-ttl" -> NavSegmentedItem(index, count, "TTL", "${dns.fakeIpTtl} s") { activeText = "fake-ip-ttl" }
                        else -> SwitchSegmentedItem(index, count, "禁用映射", dns.fakeIpDisableMapping) { v ->
                            viewModel.updateSettings { it.copy(dns = it.dns.copy(fakeIpDisableMapping = v)) }
                        }
                    }
                }

                dnsSlotSection("默认 DNS", "default-nameserver", slotWorking["default-nameserver"]!!, dragState) { idx, url ->
                    editTarget = DnsEditTarget("default-nameserver", idx, url)
                }
                dnsSlotSection("上游 DNS", "nameserver", slotWorking["nameserver"]!!, dragState) { idx, url ->
                    editTarget = DnsEditTarget("nameserver", idx, url)
                }
                dnsSlotSection("代理节点 DNS", "proxy-server-nameserver", slotWorking["proxy-server-nameserver"]!!, dragState) { idx, url ->
                    editTarget = DnsEditTarget("proxy-server-nameserver", idx, url)
                }
                dnsSlotSection("直连 DNS", "direct-nameserver", slotWorking["direct-nameserver"]!!, dragState) { idx, url ->
                    editTarget = DnsEditTarget("direct-nameserver", idx, url)
                }
                dnsSlotSection("回退 DNS", "fallback", slotWorking["fallback"]!!, dragState) { idx, url ->
                    editTarget = DnsEditTarget("fallback", idx, url)
                }

                val policyKeys = buildList {
                    add("nameserver-policy"); add("proxy-server-nameserver-policy")
                    if (dns.directNameserver.isNotEmpty()) add("direct-nameserver-follow-policy")
                    if (dns.fallback.isNotEmpty()) add("fallback-lazy-query")
                }
                segmentedSection(keyPrefix = "dns_pol_${policyKeys.size}", title = "策略", count = policyKeys.size) { index, count ->
                    when (policyKeys[index]) {
                        "nameserver-policy" -> NavSegmentedItem(index, count, "分流策略", "${dns.nameserverPolicy.size} 条", onClick = onOpenNameserverPolicy)
                        "proxy-server-nameserver-policy" -> NavSegmentedItem(index, count, "节点 DNS 策略", "${dns.proxyServerNameserverPolicy.size} 条", onClick = onOpenProxyNameserverPolicy)
                        "direct-nameserver-follow-policy" -> SwitchSegmentedItem(index, count, "直连遵循策略", dns.directNameserverFollowPolicy) { v ->
                            viewModel.updateSettings { it.copy(dns = it.dns.copy(directNameserverFollowPolicy = v)) }
                        }
                        else -> SwitchSegmentedItem(index, count, "回退惰性查询", dns.fallbackLazyQuery) { v ->
                            viewModel.updateSettings { it.copy(dns = it.dns.copy(fallbackLazyQuery = v)) }
                        }
                    }
                }

                if (dns.fallback.isNotEmpty()) {
                    val ff = dns.fallbackFilter
                    val ffKeys = buildList {
                        add("geoip")
                        if (ff.geoip) add("geoip-code")
                        add("ipcidr"); add("domain"); add("geosite")
                    }
                    segmentedSection(keyPrefix = "ff_${ffKeys.size}", title = "回退过滤", count = ffKeys.size) { index, count ->
                        when (ffKeys[index]) {
                            "geoip" -> SwitchSegmentedItem(index, count, "GeoIP", ff.geoip) { v ->
                                viewModel.updateSettings { it.copy(dns = it.dns.copy(fallbackFilter = ff.copy(geoip = v))) }
                            }
                            "geoip-code" -> NavSegmentedItem(index, count, "GeoIP 代码", ff.geoipCode) { activeText = "geoip-code" }
                            "ipcidr" -> NavSegmentedItem(index, count, "IP-CIDR", "${ff.ipcidr.size} 项") { activeList = "ff-ipcidr" }
                            "domain" -> NavSegmentedItem(index, count, "域名", "${ff.domain.size} 项") { activeList = "ff-domain" }
                            else -> NavSegmentedItem(index, count, "GeoSite", "${ff.geosite.size} 项") { activeList = "ff-geosite" }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeChoice) {
        "enhanced-mode" -> SingleChoiceDialog("增强模式", listOf("fake-ip", "redir-host", "normal"), dns.enhancedMode, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(enhancedMode = v)) }
        }
        "fake-ip-filter-mode" -> SingleChoiceDialog("过滤模式", listOf("blacklist", "whitelist", "rule"), dns.fakeIpFilterMode, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fakeIpFilterMode = v)) }
        }
        "cache-algorithm" -> SingleChoiceDialog("缓存算法", listOf("lru", "arc"), dns.cacheAlgorithm, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(cacheAlgorithm = v)) }
        }
    }

    when (activeText) {
        "listen" -> TextValueDialog("监听地址", dns.listen, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(listen = v)) }; activeText = null
        }
        "ipv6-timeout" -> TextValueDialog("IPv6 超时", dns.ipv6Timeout.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { ms -> viewModel.updateSettings { it.copy(dns = it.dns.copy(ipv6Timeout = ms)) } }
            activeText = null
        }
        "cache-max-size" -> TextValueDialog("缓存容量", dns.cacheMaxSize.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { n -> viewModel.updateSettings { it.copy(dns = it.dns.copy(cacheMaxSize = n)) } }
            activeText = null
        }
        "fake-ip-range" -> TextValueDialog("Fake-IP 网段", dns.fakeIpRange, false, { activeText = null }) { v ->
            if (v.isNotEmpty()) viewModel.updateSettings { it.copy(dns = it.dns.copy(fakeIpRange = v)) }
            activeText = null
        }
        "fake-ip-range6" -> TextValueDialog("Fake-IPv6 网段", dns.fakeIpRange6, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fakeIpRange6 = v)) }; activeText = null
        }
        "fake-ip-ttl" -> TextValueDialog("TTL", dns.fakeIpTtl.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { t -> viewModel.updateSettings { it.copy(dns = it.dns.copy(fakeIpTtl = t)) } }
            activeText = null
        }
        "geoip-code" -> TextValueDialog("GeoIP 代码", dns.fallbackFilter.geoipCode, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fallbackFilter = it.dns.fallbackFilter.copy(geoipCode = v))) }
            activeText = null
        }
    }

    when (activeList) {
        "fake-ip-filter" -> StringListEditorDialog("过滤列表", dns.fakeIpFilter, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fakeIpFilter = list)) }; activeList = null
        }
        "ff-ipcidr" -> StringListEditorDialog("IP-CIDR", dns.fallbackFilter.ipcidr, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fallbackFilter = it.dns.fallbackFilter.copy(ipcidr = list))) }; activeList = null
        }
        "ff-domain" -> StringListEditorDialog("域名", dns.fallbackFilter.domain, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fallbackFilter = it.dns.fallbackFilter.copy(domain = list))) }; activeList = null
        }
        "ff-geosite" -> StringListEditorDialog("GeoSite", dns.fallbackFilter.geosite, { activeList = null }) { list ->
            viewModel.updateSettings { it.copy(dns = it.dns.copy(fallbackFilter = it.dns.fallbackFilter.copy(geosite = list))) }; activeList = null
        }
    }

    editTarget?.let { target ->
        DnsEditorSheet(
            initialUrl = target.initialUrl,
            availablePolicies = availablePolicies,
            onDismiss = { editTarget = null },
            onSave = { url ->
                updateSlot(target.slot) { list ->
                    val next = list.toMutableList()
                    val idx = target.index
                    if (idx != null && idx in next.indices) next[idx] = url else next.add(url)
                    next
                }
                editTarget = null
            },
            onDelete = if (target.index != null) {
                {
                    updateSlot(target.slot) { list ->
                        list.toMutableList().apply { if (target.index in indices) removeAt(target.index) }
                    }
                    editTarget = null
                }
            } else null
        )
    }
}
