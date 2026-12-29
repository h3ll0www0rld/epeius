package com.epeius.app.data

import androidx.compose.runtime.Immutable
import com.epeius.app.data.model.MihomoSettingsState
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import com.epeius.app.data.model.RuleUi
import com.epeius.app.ui.navigation.EpeiusRoutes

@Immutable
data class ConfigIssue(
    val route: String,
    val itemKey: String? = null,
    val message: String
)

@Immutable
data class ConfigValidationReport(
    val issues: List<ConfigIssue> = emptyList()
) {
    fun issuesForRoute(route: String): List<ConfigIssue> =
        issues.filter { it.route == route }

    fun issuesForItem(route: String, itemKey: String): List<ConfigIssue> =
        issues.filter { it.route == route && it.itemKey == itemKey }

    fun hasRouteError(route: String): Boolean =
        issues.any { it.route == route }
}

object ConfigValidator {
    private val BUILTIN_POLICIES = setOf("DIRECT", "REJECT", "REJECT-DROP", "PASS", "COMPATIBLE")
    private val RULE_BUILTIN_POLICIES = setOf("DIRECT", "REJECT", "REJECT-DROP", "PASS")
    private val VALID_CONGESTION = setOf("cubic", "reno", "bbr", "bbr3")
    private val VALID_CLIENT_AUTH = setOf("request", "require-any", "verify-if-given", "require-and-verify")

    fun validate(
        settings: MihomoSettingsState,
        customProxies: List<ProxyNodeConfig>,
        proxyProviders: List<ProxyProviderUi>,
        proxyGroups: List<ProxyGroupConfig>,
        rules: List<RuleUi>,
        ruleProviders: List<RuleProviderUi>
    ): ConfigValidationReport {
        val issues = mutableListOf<ConfigIssue>()

        val proxyNames = mutableSetOf<String>()
        customProxies.forEach { p ->
            if (!proxyNames.add(p.name)) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」名称重复"))
            }
            if (p.server.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少服务器地址"))
            }
            val isMieruPortRange = p.type == "mieru" && p.mieru.portRange.isNotBlank()
            if (!isMieruPortRange && p.port !in 1..65535) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」端口无效 (${p.port})"))
            }
            if (p.type == "sudoku") {
                val s = p.sudoku
                if (s.key.isBlank()) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少密钥"))
                }
                if (s.paddingRate.isNotBlank()) {
                    val rate = s.paddingRate.toDoubleOrNull()
                    if (rate == null || rate.isNaN() || rate !in 0.0..1.0) {
                        issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」填充率必须在 0–1 之间"))
                    }
                }
                if (s.serverKey.isNotBlank() && s.httpMask.enable && s.udpMode == "force" && !s.httpMask.tls) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」Sudoku v2 的 udp-mode=force 启用 HTTPMask 时需开启 TLS"))
                }
            }
            if (p.type == "naive" && p.naive.protocol.equals("http", ignoreCase = true) && p.naive.ech.enable) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」Naive 的 http 协议不支持 ECH"))
            }
            if (p.type == "anytls" && p.password.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少密码"))
            }
            if (p.type == "mieru" && (p.username.isBlank() || p.password.isBlank())) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少用户名或密码"))
            }
            if (p.type == "snell") {
                val sn = p.snell
                if (sn.psk.isBlank()) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少 PSK"))
                }
                if (sn.version <= 2 && p.udp) {
                    val verLabel = if (sn.version == 0) "默认(v1)" else "v${sn.version}"
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」Snell $verLabel 不支持 UDP"))
                }
                if (sn.version == 6 && sn.obfsMode.lowercase() in setOf("http", "tls")) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」Snell v6 不支持 ${sn.obfsMode} 混淆"))
                }
                if (sn.version != 6 && (sn.mode.isNotBlank() || sn.userKey.isNotBlank())) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」Snell 的 mode/userkey 仅支持 v6"))
                }
            }
            if (p.type == "ssh" && p.username.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少用户名"))
            }
            if (p.type == "masque" && (p.privateKey.isBlank() || p.publicKey.isBlank())) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」缺少公私钥"))
            }
            if (p.type == "trusttunnel" && p.trustTunnel.maxStreams > 0 &&
                (p.trustTunnel.maxConnections > 0 || p.trustTunnel.minStreams > 0)
            ) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXIES, p.name, "代理节点「${p.name}」max-streams 与 max-connections/min-streams 互斥"))
            }
        }

        val providerNames = proxyProviders.map { it.name }.toSet()
        proxyProviders.forEach { pp ->
            if (pp.vehicleType == "http" && pp.url.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, pp.name, "代理集合「${pp.name}」缺少订阅地址"))
            }
            if (pp.vehicleType == "file" && pp.path.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, pp.name, "代理集合「${pp.name}」缺少文件路径"))
            }
        }

        val groupNames = mutableSetOf<String>()
        val groupMap = mutableMapOf<String, ProxyGroupConfig>()
        proxyGroups.forEach { g ->
            if (!groupNames.add(g.name)) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」名称重复"))
            }
            groupMap[g.name] = g
        }

        val validDialerTargets = proxyNames + groupNames
        val validDownloadProxies = setOf("DIRECT") + proxyNames + groupNames
        proxyProviders.forEach { pp ->
            val dp = pp.override.dialerProxy
            if (dp.isNotBlank() && dp !in validDialerTargets) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, pp.name, "代理集合「${pp.name}」前置代理引用了不存在的节点/策略「$dp」"))
            }
            if (pp.vehicleType == "http" && pp.proxy.isNotBlank() && pp.proxy !in validDownloadProxies) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, pp.name, "代理集合「${pp.name}」下载代理引用了不存在的节点/策略「${pp.proxy}」"))
            }
        }

        val validGroupTargets = BUILTIN_POLICIES + proxyNames + groupNames
        val validNonGroupTargets = BUILTIN_POLICIES + proxyNames
        val validRuleTargets = RULE_BUILTIN_POLICIES + proxyNames + groupNames
        val ruleProviderNames = ruleProviders.map { it.name }.toSet()

        proxyGroups.forEach { g ->
            val hasMembers = g.proxies.isNotEmpty() || g.use.isNotEmpty() ||
                g.includeAll || g.includeAllProxies || g.includeAllProviders
            if (!hasMembers) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」没有可用成员"))
            }
            g.proxies.forEach { ref ->
                if (ref == g.name) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」存在自引用"))
                } else if (ref !in validGroupTargets) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」引用了不存在的节点/策略「$ref」"))
                }
            }
            g.use.forEach { ref ->
                if (ref !in providerNames) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」引用了不存在的代理集合「$ref」"))
                }
            }
            if (g.emptyFallback.isNotBlank()) {
                if (g.emptyFallback in groupNames) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」空回退不能指向策略组「${g.emptyFallback}」"))
                } else if (g.emptyFallback !in validNonGroupTargets) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」空回退引用了不存在的节点「${g.emptyFallback}」"))
                }
            }
            if (g.type == "load-balance" && g.strategy == "round-robin" && g.hashKey.isNotBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, g.name, "策略组「${g.name}」round-robin 不支持 hash-key"))
            }
        }

        // Cycle detection across proxy groups
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        fun dfs(name: String, path: List<String>) {
            if (name in visited) return
            if (!visiting.add(name)) {
                val cycleStart = path.indexOf(name).coerceAtLeast(0)
                val cycle = (path.drop(cycleStart) + name).joinToString(" → ")
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_PROXY_GROUPS, name, "策略组存在循环引用：$cycle"))
                return
            }
            val group = groupMap[name]
            group?.proxies?.forEach { next ->
                if (next != name && next in groupMap) {
                    dfs(next, path + name)
                }
            }
            visiting.remove(name)
            visited.add(name)
        }
        groupNames.forEach { dfs(it, emptyList()) }

        ruleProviders.forEach { rp ->
            if (rp.vehicleType == "http" && rp.url.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, rp.name, "规则集合「${rp.name}」缺少订阅地址"))
            }
            if (rp.vehicleType == "file" && rp.path.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, rp.name, "规则集合「${rp.name}」缺少文件路径"))
            }
            if (rp.vehicleType == "http" && rp.proxy.isNotBlank() && rp.proxy !in validDownloadProxies) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, rp.name, "规则集合「${rp.name}」下载代理引用了不存在的节点/策略「${rp.proxy}」"))
            }
        }

        rules.forEach { r ->
            val key = r.index.toString()
            if (r.proxy.isBlank() || r.proxy !in validRuleTargets) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_RULES, key, "规则 #${r.index + 1} 目标策略「${r.proxy}」不存在"))
            }
            if (r.type.equals("RULE-SET", ignoreCase = true) && r.payload !in ruleProviderNames) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_RULES, key, "规则 #${r.index + 1} 引用了不存在的规则集合「${r.payload}」"))
            }
        }

        // DNS validation
        val dns = settings.dns
        if (dns.enable) {
            if (dns.nameserver.isEmpty()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_DNS, null, "DNS 已启用但未配置上游 DNS"))
            }
            if (dns.respectRules && dns.proxyServerNameserver.isEmpty()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_DNS, null, "启用 respect-rules 时需配置代理节点 DNS"))
            }
            if (dns.enhancedMode == "fake-ip" && !isValidCidr(dns.fakeIpRange)) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_DNS, null, "Fake-IP 网段格式无效：${dns.fakeIpRange}"))
            }
            val dnsTargets = setOf("DIRECT", "REJECT") + proxyNames + groupNames
            val allDnsUrls = dns.defaultNameserver + dns.nameserver + dns.proxyServerNameserver +
                dns.directNameserver + dns.fallback +
                dns.nameserverPolicy.values.flatMap { it.split(',') } +
                dns.proxyServerNameserverPolicy.values.flatMap { it.split(',') }
            allDnsUrls.map { it.trim() }.filter { it.isNotEmpty() }.forEach { url ->
                val policy = DnsUrlCodec.parse(url).policy
                if (policy.isNotBlank() && policy !in dnsTargets) {
                    issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_DNS, null, "DNS「$url」引用了不存在的策略「$policy」"))
                }
            }
        }

        // TUN validation
        val tun = settings.tun
        if (tun.enable) {
            if (tun.mtu !in 1280..65535) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_TUN, null, "TUN MTU 必须在 1280–65535 之间"))
            }
            if (tun.stack.equals("mips", ignoreCase = true) &&
                tun.congestionController.isNotBlank() &&
                tun.congestionController.lowercase() !in VALID_CONGESTION
            ) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_TUN, null, "拥塞控制值无效：${tun.congestionController}"))
            }
        }

        // NTP validation
        val ntp = settings.ntp
        if (ntp.enable) {
            if (ntp.server.isBlank()) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_NTP, null, "NTP 缺少服务器地址"))
            }
            if (ntp.port !in 1..65535) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_NTP, null, "NTP 端口无效 (${ntp.port})"))
            }
            if (ntp.dialerProxy.isNotBlank() && ntp.dialerProxy !in validGroupTargets) {
                issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_NTP, null, "NTP 拨号代理引用了不存在的节点/策略「${ntp.dialerProxy}」"))
            }
        }

        // TLS validation
        val tls = settings.tls
        if (tls.clientAuthType.isNotBlank() && tls.clientAuthType !in VALID_CLIENT_AUTH) {
            issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_TLS, null, "客户端验证类型无效：${tls.clientAuthType}"))
        }
        if (tls.certificate.isNotEmpty() != tls.privateKey.isNotEmpty()) {
            issues.add(ConfigIssue(EpeiusRoutes.SETTINGS_TLS, null, "TLS 证书与私钥需同时配置"))
        }

        return ConfigValidationReport(issues)
    }

    private fun isValidCidr(cidr: String): Boolean {
        val parts = cidr.trim().split('/')
        if (parts.size != 2) return false
        val ip = parts[0]
        val prefix = parts[1].toIntOrNull() ?: return false
        if (!RuleCodec.isIpAddress(ip)) return false
        return if (ip.contains(':')) prefix in 0..128 else prefix in 0..32
    }
}
