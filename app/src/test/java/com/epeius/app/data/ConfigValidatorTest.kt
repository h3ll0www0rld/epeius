package com.epeius.app.data

import com.epeius.app.data.model.DnsSettings
import com.epeius.app.data.model.EchOptions
import com.epeius.app.data.model.MieruOptions
import com.epeius.app.data.model.MihomoSettingsState
import com.epeius.app.data.model.NaiveOptions
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderOverride
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import com.epeius.app.data.model.RuleUi
import com.epeius.app.data.model.SnellOptions
import com.epeius.app.data.model.SudokuHttpMaskConfig
import com.epeius.app.data.model.SudokuOptions
import com.epeius.app.data.model.TrustTunnelOptions
import com.epeius.app.ui.navigation.EpeiusRoutes
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigValidatorTest {

    @Test
    fun validMinimalConfigHasNoIssues() {
        val report = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = listOf(ProxyNodeConfig(name = "NodeA", server = "a.example.com", port = 443)),
            proxyProviders = listOf(ProxyProviderUi(name = "Sub1", vehicleType = "http", url = "https://example.com/sub")),
            proxyGroups = listOf(ProxyGroupConfig(name = "PROXY", type = "select", proxies = listOf("NodeA", "DIRECT"), use = listOf("Sub1"))),
            rules = listOf(RuleUi(0, "RULE-SET", "cn", "DIRECT"), RuleUi(1, "MATCH", "", "PROXY")),
            ruleProviders = listOf(RuleProviderUi(name = "cn", vehicleType = "http", url = "https://example.com/cn.mrs"))
        )
        assertTrue(report.issues.isEmpty())
    }

    @Test
    fun renamedProviderAndDeletedGroupReportRouteAndItemErrors() {
        val report = ConfigValidator.validate(
            settings = MihomoSettingsState(
                dns = DnsSettings(enable = true, respectRules = true, nameserver = listOf("https://dns.google/dns-query#MissingGroup"))
            ),
            customProxies = emptyList(),
            proxyProviders = listOf(ProxyProviderUi(name = "NewSub", vehicleType = "http", url = "https://example.com/sub")),
            proxyGroups = listOf(ProxyGroupConfig(name = "G1", type = "select", use = listOf("OldSub"))),
            rules = listOf(RuleUi(0, "RULE-SET", "missing_rp", "DeletedGroup")),
            ruleProviders = emptyList()
        )
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_GROUPS, "G1").isNotEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_RULES, "0").size == 2)
        assertTrue(report.hasRouteError(EpeiusRoutes.SETTINGS_DNS))
        assertTrue(report.issuesForRoute(EpeiusRoutes.SETTINGS_DNS).size >= 2)
        assertFalse(report.hasRouteError(EpeiusRoutes.SETTINGS_PROXIES))
    }

    @Test
    fun detectsProxyGroupCycle() {
        val report = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = emptyList(),
            proxyProviders = emptyList(),
            proxyGroups = listOf(
                ProxyGroupConfig(name = "A", type = "select", proxies = listOf("B")),
                ProxyGroupConfig(name = "B", type = "select", proxies = listOf("A"))
            ),
            rules = emptyList(),
            ruleProviders = emptyList()
        )
        assertTrue(report.issuesForRoute(EpeiusRoutes.SETTINGS_PROXY_GROUPS).any { it.message.contains("循环引用") })
    }

    @Test
    fun validatesProxyProviderDialerProxyTarget() {
        val valid = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = listOf(ProxyNodeConfig(name = "Relay", server = "r.example.com", port = 443)),
            proxyProviders = listOf(
                ProxyProviderUi(
                    name = "SubOk",
                    vehicleType = "http",
                    url = "https://example.com/sub",
                    override = ProxyProviderOverride(dialerProxy = "Relay")
                )
            ),
            proxyGroups = emptyList(),
            rules = emptyList(),
            ruleProviders = emptyList()
        )
        assertTrue(valid.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "SubOk").isEmpty())

        val invalid = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = emptyList(),
            proxyProviders = listOf(
                ProxyProviderUi(
                    name = "SubBad",
                    vehicleType = "http",
                    url = "https://example.com/sub",
                    override = ProxyProviderOverride(dialerProxy = "Ghost")
                )
            ),
            proxyGroups = emptyList(),
            rules = emptyList(),
            ruleProviders = emptyList()
        )
        assertTrue(invalid.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "SubBad").any { it.message.contains("前置代理") })
    }

    @Test
    fun validatesProviderDetourProxyTargets() {
        val report = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = listOf(ProxyNodeConfig(name = "NodeA", server = "a.example.com", port = 443)),
            proxyProviders = listOf(
                ProxyProviderUi(name = "PpDirect", vehicleType = "http", url = "https://example.com/1", proxy = "DIRECT"),
                ProxyProviderUi(name = "PpGroup", vehicleType = "http", url = "https://example.com/2", proxy = "PROXY"),
                ProxyProviderUi(name = "PpBad", vehicleType = "http", url = "https://example.com/3", proxy = "Ghost"),
                ProxyProviderUi(name = "PpFile", vehicleType = "file", path = "./p.yaml", proxy = "Ghost")
            ),
            proxyGroups = listOf(ProxyGroupConfig(name = "PROXY", type = "select", proxies = listOf("NodeA"))),
            rules = emptyList(),
            ruleProviders = listOf(
                RuleProviderUi(name = "RpDirect", vehicleType = "http", url = "https://example.com/r1", proxy = "DIRECT"),
                RuleProviderUi(name = "RpNode", vehicleType = "http", url = "https://example.com/r2", proxy = "NodeA"),
                RuleProviderUi(name = "RpBad", vehicleType = "http", url = "https://example.com/r3", proxy = "Missing"),
                RuleProviderUi(name = "RpFile", vehicleType = "file", path = "./r.mrs", proxy = "Missing")
            )
        )
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "PpDirect").isEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "PpGroup").isEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "PpBad").any { it.message.contains("下载代理") })
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "PpFile").isEmpty())

        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, "RpDirect").isEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, "RpNode").isEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, "RpBad").any { it.message.contains("下载代理") })
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_RULE_PROVIDERS, "RpFile").isEmpty())
    }

    @Test
    fun validatesSudokuAndNaiveConstraints() {
        val report = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = listOf(
                ProxyNodeConfig(
                    name = "SuNoKey",
                    type = "sudoku",
                    server = "su.example.com",
                    port = 443,
                    sudoku = SudokuOptions(key = "", paddingRate = "1.5")
                ),
                ProxyNodeConfig(
                    name = "SuV2ForceNoTls",
                    type = "sudoku",
                    server = "su2.example.com",
                    port = 443,
                    sudoku = SudokuOptions(
                        key = "k",
                        serverKey = "sk",
                        udpMode = "force",
                        httpMask = SudokuHttpMaskConfig(enable = true, tls = false)
                    )
                ),
                ProxyNodeConfig(
                    name = "SuV2Ok",
                    type = "sudoku",
                    server = "su2.example.com",
                    port = 443,
                    sudoku = SudokuOptions(
                        key = "k",
                        serverKey = "sk",
                        paddingRate = "0.2",
                        udpMode = "force",
                        httpMask = SudokuHttpMaskConfig(enable = true, tls = true)
                    )
                ),
                ProxyNodeConfig(
                    name = "NaiveHttpEch",
                    type = "naive",
                    server = "nv.example.com",
                    port = 80,
                    naive = NaiveOptions(protocol = "http", ech = EchOptions(enable = true))
                )
            ),
            proxyProviders = emptyList(),
            proxyGroups = emptyList(),
            rules = emptyList(),
            ruleProviders = emptyList()
        )
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "SuNoKey").size == 2)
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "SuV2ForceNoTls").any { it.message.contains("TLS") })
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "SuV2Ok").isEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "NaiveHttpEch").any { it.message.contains("ECH") })
    }

    @Test
    fun validatesExtendedProtocolConstraints() {
        val report = ConfigValidator.validate(
            settings = MihomoSettingsState(),
            customProxies = listOf(
                ProxyNodeConfig(
                    name = "MieruRangeOk",
                    type = "mieru",
                    server = "m.example.com",
                    port = 0,
                    username = "u",
                    password = "p",
                    mieru = MieruOptions(portRange = "2090-2099")
                ),
                ProxyNodeConfig(
                    name = "SnellDefaultUdp",
                    type = "snell",
                    server = "s0.example.com",
                    port = 443,
                    udp = true,
                    snell = SnellOptions(psk = "k", version = 0)
                ),
                ProxyNodeConfig(
                    name = "SnellV2Bad",
                    type = "snell",
                    server = "s.example.com",
                    port = 443,
                    udp = true,
                    snell = SnellOptions(psk = "k", version = 2, mode = "unshaped")
                ),
                ProxyNodeConfig(
                    name = "SnellV6BadObfs",
                    type = "snell",
                    server = "s.example.com",
                    port = 443,
                    snell = SnellOptions(psk = "k", version = 6, obfsMode = "tls")
                ),
                ProxyNodeConfig(
                    name = "TtConflict",
                    type = "trusttunnel",
                    server = "t.example.com",
                    port = 443,
                    trustTunnel = TrustTunnelOptions(maxConnections = 4, maxStreams = 8)
                ),
                ProxyNodeConfig(
                    name = "MasqueNoKey",
                    type = "masque",
                    server = "m.example.com",
                    port = 443
                )
            ),
            proxyProviders = emptyList(),
            proxyGroups = emptyList(),
            rules = emptyList(),
            ruleProviders = emptyList()
        )
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "MieruRangeOk").isEmpty())
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "SnellDefaultUdp").any { it.message.contains("不支持 UDP") })
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "SnellV2Bad").size == 2)
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "SnellV6BadObfs").any { it.message.contains("tls") })
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "TtConflict").any { it.message.contains("max-streams") })
        assertTrue(report.issuesForItem(EpeiusRoutes.SETTINGS_PROXIES, "MasqueNoKey").any { it.message.contains("公私钥") })
    }
}
