package com.epeius.app.data.model

import androidx.compose.runtime.Immutable

enum class ProxyMode(val yamlValue: String, val label: String) {
    RULE("rule", "Rule"),
    GLOBAL("global", "Global"),
    DIRECT("direct", "Direct");

    companion object {
        fun fromYaml(value: String): ProxyMode =
            entries.firstOrNull { it.yamlValue.equals(value, ignoreCase = true) } ?: RULE
    }
}

@Immutable
data class SpeedPoint(
    val upBps: Long,
    val downBps: Long
)

@Immutable
data class TunnelState(
    val running: Boolean,
    val uptimeSeconds: Long,
    val mode: ProxyMode,
    val upSpeedBps: Long,
    val downSpeedBps: Long,
    val totalUpBytes: Long,
    val totalDownBytes: Long,
    val memoryBytes: Long,
    val activeConnections: Int,
    val speedHistory: List<SpeedPoint>
)

@Immutable
data class ProxyNodeUi(
    val name: String,
    val protocol: String,
    val delayMs: Int?,
    val testing: Boolean = false
)

@Immutable
data class ProxyGroupUi(
    val name: String,
    val type: String,
    val selected: String,
    val nodes: List<ProxyNodeUi>,
    val icon: String? = null,
    val testing: Boolean = false
)

@Immutable
data class ProxyGroupConfig(
    val name: String,
    val type: String = "select",
    val proxies: List<String> = emptyList(),
    val use: List<String> = emptyList(),
    val icon: String = "",
    val hidden: Boolean = false,
    val disableUdp: Boolean = false,
    val emptyFallback: String = "",
    val includeAll: Boolean = false,
    val includeAllProxies: Boolean = false,
    val includeAllProviders: Boolean = false,
    val filter: String = "",
    val excludeFilter: String = "",
    val excludeType: String = "",
    val url: String = "",
    val interval: Int = 0,
    val timeout: Int = 0,
    val lazy: Boolean = true,
    val expectedStatus: String = "",
    val maxFailedTimes: Int = 0,
    val tolerance: Int = 0,
    val defaultSelected: String = "",
    val strategy: String = "",
    val hashKey: String = ""
)

@Immutable
data class ProxyNameReplaceRule(
    val pattern: String,
    val target: String = ""
)

@Immutable
data class ProxyProviderOverride(
    val tfo: Boolean? = null,
    val udp: Boolean? = null,
    val udpOverTcp: Boolean? = null,
    val skipCertVerify: Boolean? = null,
    val nameCertVerify: String = "",
    val dialerProxy: String = "",
    val ipVersion: String = "",
    val up: String = "",
    val down: String = "",
    val additionalPrefix: String = "",
    val additionalSuffix: String = "",
    val proxyName: List<ProxyNameReplaceRule> = emptyList(),
    val overrideExpr: List<String> = emptyList()
)

@Immutable
data class ProxyProviderUi(
    val name: String,
    val vehicleType: String = "http",
    val url: String = "",
    val path: String = "",
    val proxy: String = "",
    val interval: Int = 3600,
    val healthCheckEnable: Boolean = true,
    val healthCheckUrl: String = "https://www.gstatic.com/generate_204",
    val healthCheckInterval: Int = 300,
    val filter: String = "",
    val excludeFilter: String = "",
    val override: ProxyProviderOverride = ProxyProviderOverride(),
    val nodeCount: Int = 0,
    val updatedAt: String = "--:--",
    val updating: Boolean = false,
    val nodes: List<ProxyNodeUi> = emptyList(),
    val testing: Boolean = false
)

@Immutable
data class XhttpReuseSettings(
    val maxConcurrency: String = "",
    val maxConnections: String = "",
    val cMaxReuseTimes: String = "",
    val hMaxRequestTimes: String = "",
    val hMaxReusableSecs: String = "",
    val hKeepAlivePeriod: Int = 0
)

@Immutable
data class SudokuHttpMaskConfig(
    val enable: Boolean = true,
    val mode: String = "",
    val tls: Boolean = false,
    val host: String = "",
    val pathRoot: String = ""
)

@Immutable
data class SudokuOptions(
    val key: String = "",
    val serverKey: String = "",
    val aeadMethod: String = "",
    val paddingRate: String = "",
    val tableType: String = "",
    val customTable: String = "",
    val customTables: List<String> = emptyList(),
    val multiplex: String = "",
    val enablePureDownlink: Boolean = false,
    val udpMode: String = "",
    val conns: Int = 0,
    val httpMask: SudokuHttpMaskConfig = SudokuHttpMaskConfig()
)

@Immutable
data class EchOptions(
    val enable: Boolean = false,
    val config: String = "",
    val queryServerName: String = ""
)

@Immutable
data class NaiveOptions(
    val protocol: String = "",
    val udpOverTcp: Boolean = false,
    val udpOverTcpVersion: Int = 0,
    val insecureConcurrency: Int = 0,
    val extraHeaders: String = "",
    val idleTimeout: Int = 0,
    val tunnelTimeout: Int = 0,
    val ca: String = "",
    val ech: EchOptions = EchOptions()
)

@Immutable
data class ProxyNodeConfig(
    val name: String,
    val type: String = "vless",
    val server: String = "",
    val port: Int = 443,
    val udp: Boolean = true,
    val tfo: Boolean = false,
    val uuid: String = "",
    val password: String = "",
    val cipher: String = "aes-256-gcm",
    val tls: Boolean = true,
    val sni: String = "",
    val skipCertVerify: Boolean = false,
    val network: String = "tcp",
    val flow: String = "",
    val packetEncoding: String = "",
    val username: String = "",
    val privateKey: String = "",
    val publicKey: String = "",
    val clientFingerprint: String = "",
    val alpn: List<String> = emptyList(),
    val realityPublicKey: String = "",
    val realityShortId: String = "",
    val realitySupportX25519Mlkem768: Boolean = false,
    val wsPath: String = "",
    val wsHost: String = "",
    val grpcServiceName: String = "",
    val h2Path: String = "",
    val h2Host: String = "",
    val xhttpPath: String = "",
    val xhttpHost: String = "",
    val xhttpMode: String = "",
    val xhttpNoGrpcHeader: Boolean = false,
    val xhttpPaddingBytes: String = "",
    val xhttpReuseSettings: XhttpReuseSettings = XhttpReuseSettings(),
    val obfs: String = "",
    val obfsPassword: String = "",
    val plugin: String = "",
    val pluginOpts: Map<String, String> = linkedMapOf(),
    val sudoku: SudokuOptions = SudokuOptions(),
    val naive: NaiveOptions = NaiveOptions(),
    val delayMs: Int? = null,
    val testing: Boolean = false
)

@Immutable
data class ConnectionUi(
    val id: String,
    val host: String,
    val destinationIp: String,
    val port: Int,
    val network: String,
    val rule: String,
    val chain: List<String>,
    val uploadBytes: Long,
    val downloadBytes: Long,
    val process: String,
    val startTime: String
)

enum class LogLevel(val label: String) {
    DEBUG("DEBUG"),
    INFO("INFO"),
    WARNING("WARN"),
    ERROR("ERROR")
}

@Immutable
data class LogEntryUi(
    val id: Long,
    val timestamp: String,
    val level: LogLevel,
    val payload: String
)

@Immutable
data class RuleUi(
    val index: Int,
    val type: String,
    val payload: String,
    val proxy: String,
    val noResolve: Boolean = false,
    val raw: String = ""
)

@Immutable
data class RuleProviderUi(
    val name: String,
    val behavior: String = "domain",
    val format: String = "mrs",
    val vehicleType: String = "http",
    val url: String = "",
    val path: String = "",
    val proxy: String = "",
    val interval: Int = 86400,
    val ruleCount: Int = 0,
    val updatedAt: String = "--:--",
    val updating: Boolean = false
)

@Immutable
data class InstalledAppUi(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean
)
