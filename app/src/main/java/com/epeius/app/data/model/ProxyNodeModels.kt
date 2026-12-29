package com.epeius.app.data.model

import androidx.compose.runtime.Immutable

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
    val enablePureDownlink: Boolean = true,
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
data class AnyTlsOptions(
    val idleSessionCheckInterval: Int = 0,
    val idleSessionTimeout: Int = 0,
    val minIdleSession: Int = 0,
    val disableReuse: Boolean = false,
    val ech: EchOptions = EchOptions()
)

@Immutable
data class MieruOptions(
    val portRange: String = "",
    val transport: String = "TCP",
    val multiplexing: String = "",
    val handshakeMode: String = "",
    val trafficPattern: String = ""
)

@Immutable
data class SnellOptions(
    val psk: String = "",
    val userKey: String = "",
    val version: Int = 0,
    val reuse: Boolean = false,
    val mode: String = "",
    val obfsMode: String = "",
    val obfsHost: String = ""
)

@Immutable
data class SshOptions(
    val privateKeyPassphrase: String = "",
    val hostKey: List<String> = emptyList(),
    val hostKeyAlgorithms: List<String> = emptyList()
)

@Immutable
data class ShadowQuicOptions(
    val udpOverStream: Boolean = false,
    val zeroRtt: Boolean = false,
    val keepAliveInterval: Int = 0,
    val congestionController: String = "",
    val up: String = "",
    val down: String = "",
    val cwnd: Int = 0,
    val bbrProfile: String = "",
    val disableMtuDiscovery: Boolean = false
)

@Immutable
data class TrustTunnelOptions(
    val healthCheck: Boolean = false,
    val quic: Boolean = false,
    val congestionController: String = "",
    val cwnd: Int = 0,
    val bbrProfile: String = "",
    val maxConnections: Int = 0,
    val minStreams: Int = 0,
    val maxStreams: Int = 0,
    val ech: EchOptions = EchOptions()
)

@Immutable
data class MasqueOptions(
    val ip: String = "",
    val ipv6: String = "",
    val uri: String = "",
    val mtu: Int = 0,
    val handshakeTimeout: Int = 0,
    val network: String = "",
    val congestionController: String = "",
    val cwnd: Int = 0,
    val bbrProfile: String = "",
    val remoteDnsResolve: Boolean = false,
    val dns: List<String> = emptyList()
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
    val anytls: AnyTlsOptions = AnyTlsOptions(),
    val mieru: MieruOptions = MieruOptions(),
    val snell: SnellOptions = SnellOptions(),
    val ssh: SshOptions = SshOptions(),
    val shadowQuic: ShadowQuicOptions = ShadowQuicOptions(),
    val trustTunnel: TrustTunnelOptions = TrustTunnelOptions(),
    val masque: MasqueOptions = MasqueOptions(),
    val delayMs: Int? = null,
    val testing: Boolean = false
)
