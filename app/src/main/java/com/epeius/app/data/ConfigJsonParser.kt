package com.epeius.app.data

import com.epeius.app.data.model.AppearanceSettings
import com.epeius.app.data.model.DnsSettings
import com.epeius.app.data.model.ExperimentalSettings
import com.epeius.app.data.model.FallbackFilterSettings
import com.epeius.app.data.model.GeneralSettings
import com.epeius.app.data.model.GeoDataSettings
import com.epeius.app.data.model.MihomoSettingsState
import com.epeius.app.data.model.NtpSettings
import com.epeius.app.data.model.PackageFilterMode
import com.epeius.app.data.model.ProfileSettings
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyMode
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.SnifferSettings
import com.epeius.app.data.model.TlsSettings
import com.epeius.app.data.model.TunSettings
import org.json.JSONArray
import org.json.JSONObject

internal fun parseConfigModelJson(jsonStr: String, appearance: AppearanceSettings): ParsedConfigModel? {
    if (jsonStr.isBlank() || jsonStr == "{}") return null
    val root = JSONObject(jsonStr)

    val gObj = root.optJSONObject("general") ?: JSONObject()
    val general = GeneralSettings(
        mode = ProxyMode.fromYaml(gObj.optString("mode", "rule")),
        logLevel = gObj.optString("logLevel", "info"),
        port = gObj.optInt("port", 0),
        socksPort = gObj.optInt("socksPort", 0),
        mixedPort = gObj.optInt("mixedPort", 7890),
        allowLan = gObj.optBoolean("allowLan", false),
        bindAddress = gObj.optString("bindAddress", "*"),
        lanAllowedIps = gObj.optStringList("lanAllowedIps"),
        lanDisallowedIps = gObj.optStringList("lanDisallowedIps"),
        inboundTfo = gObj.optBoolean("inboundTfo", false),
        inboundMptcp = gObj.optBoolean("inboundMptcp", false),
        ipv6 = gObj.optBoolean("ipv6", true),
        tcpConcurrent = gObj.optBoolean("tcpConcurrent", false),
        unifiedDelay = gObj.optBoolean("unifiedDelay", false),
        findProcessMode = gObj.optString("findProcessMode", "strict"),
        globalClientFingerprint = gObj.optString("globalClientFingerprint", ""),
        globalUa = gObj.optString("globalUa", ""),
        etagSupport = gObj.optBoolean("etagSupport", true),
        keepAliveIdle = gObj.optInt("keepAliveIdle", 600),
        keepAliveInterval = gObj.optInt("keepAliveInterval", 30),
        disableKeepAlive = gObj.optBoolean("disableKeepAlive", false),
        interfaceName = gObj.optString("interfaceName", ""),
        routingMark = gObj.optInt("routingMark", 0)
    )

    val dObj = root.optJSONObject("dns") ?: JSONObject()
    val ffObj = dObj.optJSONObject("fallbackFilter") ?: JSONObject()
    val dns = DnsSettings(
        enable = dObj.optBoolean("enable", false),
        listen = dObj.optString("listen", "0.0.0.0:1053"),
        preferH3 = dObj.optBoolean("preferH3", false),
        ipv6 = dObj.optBoolean("ipv6", false),
        ipv6Timeout = dObj.optInt("ipv6Timeout", 100),
        useHosts = dObj.optBoolean("useHosts", true),
        useSystemHosts = dObj.optBoolean("useSystemHosts", true),
        respectRules = dObj.optBoolean("respectRules", false),
        enhancedMode = dObj.optString("enhancedMode", "fake-ip"),
        fakeIpRange = dObj.optString("fakeIpRange", "198.18.0.1/16"),
        fakeIpRange6 = dObj.optString("fakeIpRange6", ""),
        fakeIpFilterMode = dObj.optString("fakeIpFilterMode", "blacklist"),
        fakeIpFilter = dObj.optStringList("fakeIpFilter"),
        fakeIpTtl = dObj.optInt("fakeIpTtl", 1),
        fakeIpDisableMapping = dObj.optBoolean("fakeIpDisableMapping", false),
        cacheAlgorithm = dObj.optString("cacheAlgorithm", "lru"),
        cacheMaxSize = dObj.optInt("cacheMaxSize", 4096),
        defaultNameserver = dObj.optStringList("defaultNameserver"),
        nameserver = dObj.optStringList("nameserver"),
        proxyServerNameserver = dObj.optStringList("proxyServerNameserver"),
        proxyServerNameserverPolicy = dObj.optStringMap("proxyServerNameserverPolicy"),
        directNameserver = dObj.optStringList("directNameserver"),
        directNameserverFollowPolicy = dObj.optBoolean("directNameserverFollowPolicy", false),
        fallback = dObj.optStringList("fallback"),
        fallbackLazyQuery = dObj.optBoolean("fallbackLazyQuery", false),
        fallbackFilter = FallbackFilterSettings(
            geoip = ffObj.optBoolean("geoip", true),
            geoipCode = ffObj.optString("geoipCode", "CN"),
            ipcidr = ffObj.optStringList("ipcidr"),
            domain = ffObj.optStringList("domain"),
            geosite = ffObj.optStringList("geosite")
        ),
        nameserverPolicy = dObj.optStringMap("nameserverPolicy")
    )

    val tObj = root.optJSONObject("tun") ?: JSONObject()
    val incPkgs = tObj.optStringList("includePackages").toSet()
    val excPkgs = tObj.optStringList("excludePackages").toSet()
    val pkgMode = when {
        incPkgs.isNotEmpty() -> PackageFilterMode.INCLUDE
        excPkgs.isNotEmpty() -> PackageFilterMode.EXCLUDE
        else -> PackageFilterMode.ALL
    }
    val tun = TunSettings(
        enable = tObj.optBoolean("enable", true),
        device = tObj.optString("device", ""),
        stack = tObj.optString("stack", "mixed"),
        dnsMode = tObj.optString("dnsMode", ""),
        mtu = tObj.optInt("mtu", 9000),
        inet6Address = tObj.optStringList("inet6Address"),
        dnsHijack = tObj.optStringList("dnsHijack"),
        autoRoute = tObj.optBoolean("autoRoute", true),
        autoDetectInterface = tObj.optBoolean("autoDetectInterface", true),
        strictRoute = tObj.optBoolean("strictRoute", false),
        gso = tObj.optBoolean("gso", false),
        gsoMaxSize = tObj.optInt("gsoMaxSize", 65536),
        endpointIndependentNat = tObj.optBoolean("endpointIndependentNat", false),
        udpTimeout = tObj.optInt("udpTimeout", 300),
        icmpTimeout = tObj.optInt("icmpTimeout", 30),
        disableIcmpForwarding = tObj.optBoolean("disableIcmpForwarding", false),
        congestionController = tObj.optString("congestionController", ""),
        routeAddress = tObj.optStringList("routeAddress"),
        routeExcludeAddress = tObj.optStringList("routeExcludeAddress"),
        packageFilterMode = pkgMode,
        includePackages = incPkgs,
        excludePackages = excPkgs
    )

    val sObj = root.optJSONObject("sniffer") ?: JSONObject()
    val sniffer = SnifferSettings(
        enable = sObj.optBoolean("enable", false),
        forceDnsMapping = sObj.optBoolean("forceDnsMapping", true),
        parsePureIp = sObj.optBoolean("parsePureIp", true),
        overrideDestination = sObj.optBoolean("overrideDestination", true),
        httpPorts = sObj.optStringList("httpPorts"),
        httpOverrideDest = sObj.optBoolean("httpOverrideDest", true),
        tlsPorts = sObj.optStringList("tlsPorts"),
        quicPorts = sObj.optStringList("quicPorts"),
        forceDomain = sObj.optStringList("forceDomain"),
        skipDomain = sObj.optStringList("skipDomain"),
        skipSrcAddress = sObj.optStringList("skipSrcAddress"),
        skipDstAddress = sObj.optStringList("skipDstAddress")
    )

    val geoObj = root.optJSONObject("geodata") ?: JSONObject()
    val geodata = GeoDataSettings(
        geodataMode = geoObj.optBoolean("geodataMode", false),
        geodataLoader = geoObj.optString("geodataLoader", "memconservative"),
        geositeMatcher = geoObj.optString("geositeMatcher", "succinct"),
        geoAutoUpdate = geoObj.optBoolean("geoAutoUpdate", false),
        geoUpdateInterval = geoObj.optInt("geoUpdateInterval", 24),
        geoipUrl = geoObj.optString("geoipUrl", ""),
        geositeUrl = geoObj.optString("geositeUrl", ""),
        mmdbUrl = geoObj.optString("mmdbUrl", ""),
        asnUrl = geoObj.optString("asnUrl", "")
    )

    val pObj = root.optJSONObject("profile") ?: JSONObject()
    val profile = ProfileSettings(
        storeSelected = pObj.optBoolean("storeSelected", true),
        storeFakeIp = pObj.optBoolean("storeFakeIp", false)
    )

    val nObj = root.optJSONObject("ntp") ?: JSONObject()
    val ntp = NtpSettings(
        enable = nObj.optBoolean("enable", false),
        server = nObj.optString("server", "time.apple.com"),
        port = nObj.optInt("port", 123),
        interval = nObj.optInt("interval", 30),
        dialerProxy = nObj.optString("dialerProxy", ""),
        writeToSystem = nObj.optBoolean("writeToSystem", false)
    )

    val tlsObj = root.optJSONObject("tls") ?: JSONObject()
    val tls = TlsSettings(
        certificate = tlsObj.optString("certificate", ""),
        privateKey = tlsObj.optString("privateKey", ""),
        clientAuthType = tlsObj.optString("clientAuthType", ""),
        clientAuthCert = tlsObj.optString("clientAuthCert", ""),
        echKey = tlsObj.optString("echKey", ""),
        customCertificates = tlsObj.optStringList("customCertificates")
    )

    val eObj = root.optJSONObject("experimental") ?: JSONObject()
    val experimental = ExperimentalSettings(
        quicGoDisableGso = eObj.optBoolean("quicGoDisableGso", false),
        quicGoDisableEcn = eObj.optBoolean("quicGoDisableEcn", true),
        dialerIp4pConvert = eObj.optBoolean("dialerIp4pConvert", false),
        fingerprints = eObj.optStringList("fingerprints")
    )

    val settings = MihomoSettingsState(
        general = general,
        dns = dns,
        tun = tun,
        sniffer = sniffer,
        hosts = root.optStringMap("hosts"),
        geodata = geodata,
        profile = profile,
        ntp = ntp,
        tls = tls,
        experimental = experimental,
        appearance = appearance
    )

    val cpArr = root.optJSONArray("customProxies") ?: JSONArray()
    val customProxies = List(cpArr.length()) { i ->
        val o = cpArr.getJSONObject(i)
        ProxyNodeConfig(
            name = o.optString("name"),
            type = o.optString("type", "vless"),
            server = o.optString("server"),
            port = o.optInt("port", 443),
            udp = o.optBoolean("udp", true),
            tfo = o.optBoolean("tfo", false),
            uuid = o.optString("uuid"),
            password = o.optString("password"),
            cipher = o.optString("cipher", "aes-256-gcm"),
            tls = o.optBoolean("tls", false),
            sni = o.optString("sni"),
            skipCertVerify = o.optBoolean("skipCertVerify", false),
            network = o.optString("network", "tcp"),
            flow = o.optString("flow"),
            packetEncoding = o.optString("packetEncoding"),
            username = o.optString("username"),
            privateKey = o.optString("privateKey"),
            publicKey = o.optString("publicKey"),
            clientFingerprint = o.optString("clientFingerprint"),
            alpn = o.optStringList("alpn"),
            realityPublicKey = o.optString("realityPublicKey"),
            realityShortId = o.optString("realityShortId"),
            realitySupportX25519Mlkem768 = o.optBoolean("realitySupportX25519Mlkem768", false),
            wsPath = o.optString("wsPath"),
            wsHost = o.optString("wsHost"),
            grpcServiceName = o.optString("grpcServiceName"),
            h2Path = o.optString("h2Path"),
            h2Host = o.optString("h2Host"),
            xhttpPath = o.optString("xhttpPath"),
            xhttpHost = o.optString("xhttpHost"),
            xhttpMode = o.optString("xhttpMode"),
            xhttpNoGrpcHeader = o.optBoolean("xhttpNoGrpcHeader", false),
            xhttpPaddingBytes = o.optString("xhttpPaddingBytes"),
            xhttpReuseSettings = RuntimeJsonCodec.parseXhttpReuseSettings(o.optJSONObject("xhttpReuseSettings")),
            obfs = o.optString("obfs"),
            obfsPassword = o.optString("obfsPassword"),
            plugin = o.optString("plugin"),
            pluginOpts = o.optStringMap("pluginOpts")
        )
    }

    val pgArr = root.optJSONArray("proxyGroups") ?: JSONArray()
    val proxyGroupConfigs = List(pgArr.length()) { i ->
        val o = pgArr.getJSONObject(i)
        ProxyGroupConfig(
            name = o.optString("name"),
            type = o.optString("type", "select"),
            proxies = o.optStringList("proxies"),
            use = o.optStringList("use"),
            icon = o.optString("icon", ""),
            hidden = o.optBoolean("hidden", false),
            disableUdp = o.optBoolean("disableUdp", false),
            emptyFallback = o.optString("emptyFallback", ""),
            includeAll = o.optBoolean("includeAll", false),
            includeAllProxies = o.optBoolean("includeAllProxies", false),
            includeAllProviders = o.optBoolean("includeAllProviders", false),
            filter = o.optString("filter", ""),
            excludeFilter = o.optString("excludeFilter", ""),
            excludeType = o.optString("excludeType", ""),
            url = o.optString("url", ""),
            interval = o.optInt("interval", 0),
            timeout = o.optInt("timeout", 0),
            lazy = o.optBoolean("lazy", true),
            expectedStatus = o.optString("expectedStatus", ""),
            maxFailedTimes = o.optInt("maxFailedTimes", 0),
            tolerance = o.optInt("tolerance", 0),
            defaultSelected = o.optString("defaultSelected", ""),
            strategy = o.optString("strategy", ""),
            hashKey = o.optString("hashKey", "")
        )
    }

    val ppArr = root.optJSONArray("proxyProviders") ?: JSONArray()
    val proxyProviders = List(ppArr.length()) { i ->
        RuntimeJsonCodec.parseProviderObject(ppArr.getJSONObject(i))
    }

    return ParsedConfigModel(settings, customProxies, proxyProviders, proxyGroupConfigs)
}
