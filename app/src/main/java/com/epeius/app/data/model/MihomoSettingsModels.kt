package com.epeius.app.data.model

import androidx.compose.runtime.Immutable

enum class PackageFilterMode(val label: String) {
    ALL("全部"),
    INCLUDE("白名单"),
    EXCLUDE("黑名单")
}

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

@Immutable
data class GeneralSettings(
    val mode: ProxyMode = ProxyMode.RULE,
    val logLevel: String = "info",
    val port: Int = 0,
    val socksPort: Int = 0,
    val mixedPort: Int = 7890,
    val allowLan: Boolean = false,
    val bindAddress: String = "*",
    val lanAllowedIps: List<String> = listOf("0.0.0.0/0", "::/0"),
    val lanDisallowedIps: List<String> = emptyList(),
    val inboundTfo: Boolean = false,
    val inboundMptcp: Boolean = false,
    val ipv6: Boolean = true,
    val tcpConcurrent: Boolean = false,
    val unifiedDelay: Boolean = false,
    val findProcessMode: String = "strict",
    val globalClientFingerprint: String = "",
    val globalUa: String = "",
    val etagSupport: Boolean = true,
    val keepAliveIdle: Int = 600,
    val keepAliveInterval: Int = 30,
    val disableKeepAlive: Boolean = false,
    val interfaceName: String = "",
    val routingMark: Int = 0
)

@Immutable
data class FallbackFilterSettings(
    val geoip: Boolean = true,
    val geoipCode: String = "CN",
    val ipcidr: List<String> = emptyList(),
    val domain: List<String> = emptyList(),
    val geosite: List<String> = emptyList()
)

@Immutable
data class DnsSettings(
    val enable: Boolean = false,
    val listen: String = "0.0.0.0:1053",
    val preferH3: Boolean = false,
    val ipv6: Boolean = false,
    val ipv6Timeout: Int = 100,
    val useHosts: Boolean = true,
    val useSystemHosts: Boolean = true,
    val respectRules: Boolean = false,
    val enhancedMode: String = "fake-ip",
    val fakeIpRange: String = "198.18.0.1/16",
    val fakeIpRange6: String = "",
    val fakeIpFilterMode: String = "blacklist",
    val fakeIpFilter: List<String> = listOf(
        "dns.msftncsi.com",
        "www.msftncsi.com",
        "www.msftconnecttest.com"
    ),
    val fakeIpTtl: Int = 1,
    val fakeIpDisableMapping: Boolean = false,
    val cacheAlgorithm: String = "lru",
    val cacheMaxSize: Int = 4096,
    val defaultNameserver: List<String> = listOf("114.114.114.114", "223.5.5.5"),
    val nameserver: List<String> = listOf("https://doh.pub/dns-query", "tls://223.5.5.5:853"),
    val proxyServerNameserver: List<String> = emptyList(),
    val proxyServerNameserverPolicy: Map<String, String> = linkedMapOf(),
    val directNameserver: List<String> = emptyList(),
    val directNameserverFollowPolicy: Boolean = false,
    val fallback: List<String> = emptyList(),
    val fallbackLazyQuery: Boolean = false,
    val fallbackFilter: FallbackFilterSettings = FallbackFilterSettings(),
    val nameserverPolicy: Map<String, String> = linkedMapOf()
)

@Immutable
data class TunSettings(
    val enable: Boolean = true,
    val device: String = "",
    val stack: String = "mixed",
    val dnsMode: String = "",
    val mtu: Int = 9000,
    val inet6Address: List<String> = listOf("fdfe:dcba:9876::1/126"),
    val dnsHijack: List<String> = listOf("0.0.0.0:53"),
    val autoRoute: Boolean = true,
    val autoDetectInterface: Boolean = true,
    val strictRoute: Boolean = false,
    val gso: Boolean = false,
    val gsoMaxSize: Int = 65536,
    val endpointIndependentNat: Boolean = false,
    val udpTimeout: Int = 300,
    val icmpTimeout: Int = 30,
    val disableIcmpForwarding: Boolean = false,
    val congestionController: String = "",
    val routeAddress: List<String> = emptyList(),
    val routeExcludeAddress: List<String> = emptyList(),
    val packageFilterMode: PackageFilterMode = PackageFilterMode.ALL,
    val includePackages: Set<String> = emptySet(),
    val excludePackages: Set<String> = emptySet()
)

@Immutable
data class SnifferSettings(
    val enable: Boolean = false,
    val forceDnsMapping: Boolean = true,
    val parsePureIp: Boolean = true,
    val overrideDestination: Boolean = true,
    val httpPorts: List<String> = emptyList(),
    val httpOverrideDest: Boolean = true,
    val tlsPorts: List<String> = emptyList(),
    val quicPorts: List<String> = emptyList(),
    val forceDomain: List<String> = emptyList(),
    val skipDomain: List<String> = emptyList(),
    val skipSrcAddress: List<String> = emptyList(),
    val skipDstAddress: List<String> = emptyList()
)

@Immutable
data class GeoDataSettings(
    val geodataMode: Boolean = false,
    val geodataLoader: String = "memconservative",
    val geositeMatcher: String = "succinct",
    val geoAutoUpdate: Boolean = false,
    val geoUpdateInterval: Int = 24,
    val geoipUrl: String = "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geoip.dat",
    val geositeUrl: String = "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geosite.dat",
    val mmdbUrl: String = "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geoip.metadb",
    val asnUrl: String = "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/GeoLite2-ASN.mmdb"
)

@Immutable
data class ProfileSettings(
    val storeSelected: Boolean = true,
    val storeFakeIp: Boolean = false
)

@Immutable
data class NtpSettings(
    val enable: Boolean = false,
    val server: String = "time.apple.com",
    val port: Int = 123,
    val interval: Int = 30,
    val dialerProxy: String = "",
    val writeToSystem: Boolean = false
)

@Immutable
data class TlsSettings(
    val certificate: String = "",
    val privateKey: String = "",
    val clientAuthType: String = "",
    val clientAuthCert: String = "",
    val echKey: String = "",
    val customCertificates: List<String> = emptyList()
)

@Immutable
data class ExperimentalSettings(
    val quicGoDisableGso: Boolean = false,
    val quicGoDisableEcn: Boolean = true,
    val dialerIp4pConvert: Boolean = false,
    val fingerprints: List<String> = emptyList()
)

@Immutable
data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val proxySingleColumn: Boolean = false
)

@Immutable
data class MihomoSettingsState(
    val general: GeneralSettings = GeneralSettings(),
    val dns: DnsSettings = DnsSettings(),
    val tun: TunSettings = TunSettings(),
    val sniffer: SnifferSettings = SnifferSettings(),
    val hosts: Map<String, String> = linkedMapOf(),
    val geodata: GeoDataSettings = GeoDataSettings(),
    val profile: ProfileSettings = ProfileSettings(),
    val ntp: NtpSettings = NtpSettings(),
    val tls: TlsSettings = TlsSettings(),
    val experimental: ExperimentalSettings = ExperimentalSettings(),
    val appearance: AppearanceSettings = AppearanceSettings()
)
