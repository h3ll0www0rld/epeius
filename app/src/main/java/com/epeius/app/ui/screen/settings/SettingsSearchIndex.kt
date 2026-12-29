package com.epeius.app.ui.screen.settings

import com.epeius.app.ui.navigation.EpeiusRoutes

data class SettingSearchEntry(
    val title: String,
    val category: String,
    val route: String,
    val keywords: String
)

const val ROUTE_CLIENT_THEME = "client/theme"

val SettingsSearchIndex: List<SettingSearchEntry> = listOf(
    // 通用
    SettingSearchEntry("通用", "Mihomo", EpeiusRoutes.SETTINGS_GENERAL, "general 日志 端口 局域网 指纹 保活"),
    SettingSearchEntry("日志级别", "通用", EpeiusRoutes.SETTINGS_GENERAL, "log-level debug info warning error silent"),
    SettingSearchEntry("IPv6", "通用", EpeiusRoutes.SETTINGS_GENERAL, "ipv6"),
    SettingSearchEntry("TCP 并发", "通用", EpeiusRoutes.SETTINGS_GENERAL, "tcp-concurrent"),
    SettingSearchEntry("统一延迟", "通用", EpeiusRoutes.SETTINGS_GENERAL, "unified-delay"),
    SettingSearchEntry("进程匹配模式", "通用", EpeiusRoutes.SETTINGS_GENERAL, "find-process-mode strict always off"),
    SettingSearchEntry("ETag 支持", "通用", EpeiusRoutes.SETTINGS_GENERAL, "etag-support"),
    SettingSearchEntry("混合端口", "通用", EpeiusRoutes.SETTINGS_GENERAL, "mixed-port 7890"),
    SettingSearchEntry("HTTP 端口", "通用", EpeiusRoutes.SETTINGS_GENERAL, "port"),
    SettingSearchEntry("SOCKS 端口", "通用", EpeiusRoutes.SETTINGS_GENERAL, "socks-port"),
    SettingSearchEntry("允许局域网连接", "通用", EpeiusRoutes.SETTINGS_GENERAL, "allow-lan lan bind-address"),
    SettingSearchEntry("入站 TFO", "通用", EpeiusRoutes.SETTINGS_GENERAL, "inbound-tfo"),
    SettingSearchEntry("全局指纹", "通用", EpeiusRoutes.SETTINGS_GENERAL, "global-client-fingerprint tls utls"),
    SettingSearchEntry("全局 UA", "通用", EpeiusRoutes.SETTINGS_GENERAL, "global-ua user-agent"),
    SettingSearchEntry("保活设置", "通用", EpeiusRoutes.SETTINGS_GENERAL, "keep-alive-idle keep-alive-interval disable-keep-alive"),

    // DNS
    SettingSearchEntry("DNS", "Mihomo", EpeiusRoutes.SETTINGS_DNS, "dns 上游 fake-ip 分流策略 回退"),
    SettingSearchEntry("监听地址", "DNS", EpeiusRoutes.SETTINGS_DNS, "listen 1053"),
    SettingSearchEntry("优先 HTTP/3", "DNS", EpeiusRoutes.SETTINGS_DNS, "prefer-h3 doh h3"),
    SettingSearchEntry("Fake-IP", "DNS", EpeiusRoutes.SETTINGS_DNS, "enhanced-mode fake-ip redir-host normal fake-ip-range fake-ip-filter ttl"),
    SettingSearchEntry("缓存算法 / 容量", "DNS", EpeiusRoutes.SETTINGS_DNS, "cache-algorithm cache-max-size lru arc"),
    SettingSearchEntry("默认 DNS", "DNS", EpeiusRoutes.SETTINGS_DNS, "default-nameserver"),
    SettingSearchEntry("上游 DNS", "DNS", EpeiusRoutes.SETTINGS_DNS, "nameserver"),
    SettingSearchEntry("代理节点 DNS", "DNS", EpeiusRoutes.SETTINGS_DNS, "proxy-server-nameserver respect-rules"),
    SettingSearchEntry("直连 DNS", "DNS", EpeiusRoutes.SETTINGS_DNS, "direct-nameserver direct-nameserver-follow-policy"),
    SettingSearchEntry("回退 DNS / 回退过滤", "DNS", EpeiusRoutes.SETTINGS_DNS, "fallback fallback-filter fallback-lazy-query geoip"),
    SettingSearchEntry("分流策略", "DNS", EpeiusRoutes.SETTINGS_DNS_POLICY, "nameserver-policy"),
    SettingSearchEntry("节点 DNS 策略", "DNS", EpeiusRoutes.SETTINGS_PROXY_DNS_POLICY, "proxy-server-nameserver-policy"),

    // TUN
    SettingSearchEntry("TUN", "Mihomo", EpeiusRoutes.SETTINGS_TUN, "tun 协议栈 mtu 分应用"),
    SettingSearchEntry("协议栈", "TUN", EpeiusRoutes.SETTINGS_TUN, "stack mips mixed gvisor system"),
    SettingSearchEntry("MTU", "TUN", EpeiusRoutes.SETTINGS_TUN, "mtu"),
    SettingSearchEntry("DNS 劫持", "TUN", EpeiusRoutes.SETTINGS_TUN, "dns-hijack"),
    SettingSearchEntry("独立 NAT", "TUN", EpeiusRoutes.SETTINGS_TUN, "endpoint-independent-nat"),
    SettingSearchEntry("拥塞控制", "TUN", EpeiusRoutes.SETTINGS_TUN, "congestion-controller cubic bbr bbr3 reno"),
    SettingSearchEntry("UDP / ICMP 超时", "TUN", EpeiusRoutes.SETTINGS_TUN, "udp-timeout icmp-timeout disable-icmp-forwarding"),
    SettingSearchEntry("分应用代理", "TUN", EpeiusRoutes.SETTINGS_APP_PROXY, "include-package exclude-package 白名单 黑名单 app"),

    // 嗅探
    SettingSearchEntry("域名嗅探", "Mihomo", EpeiusRoutes.SETTINGS_SNIFFER, "sniffer http tls quic force-domain skip-domain"),

    // 代理与策略
    SettingSearchEntry("代理节点", "Mihomo", EpeiusRoutes.SETTINGS_PROXIES, "proxies vless vmess trojan ss hysteria2 tuic wireguard sudoku tsudoku naive anytls mieru snell ssh shadowquic trusttunnel masque ech xhttp reality xmux tfo packet-encoding"),
    SettingSearchEntry("代理集合", "Mihomo", EpeiusRoutes.SETTINGS_PROXY_PROVIDERS, "proxy-providers 订阅源 健康检查 覆写 override proxy-name dialer-proxy proxy detour 下载代理"),
    SettingSearchEntry("策略组", "Mihomo", EpeiusRoutes.SETTINGS_PROXY_GROUPS, "proxy-groups select url-test fallback load-balance"),

    // Hosts & 规则
    SettingSearchEntry("静态 Hosts", "Mihomo", EpeiusRoutes.SETTINGS_HOSTS, "hosts 域名映射"),
    SettingSearchEntry("分流规则", "Mihomo", EpeiusRoutes.SETTINGS_RULES, "rules domain ip-cidr process-name rule-set match"),
    SettingSearchEntry("规则集合", "Mihomo", EpeiusRoutes.SETTINGS_RULE_PROVIDERS, "rule-providers mrs yaml text proxy detour 下载代理"),

    // 其他
    SettingSearchEntry("地理数据", "Mihomo", EpeiusRoutes.SETTINGS_GEODATA, "geodata geoip geosite mmdb asn dat geodata-loader geosite-matcher"),
    SettingSearchEntry("缓存配置", "Mihomo", EpeiusRoutes.SETTINGS_PROFILE, "profile store-selected store-fake-ip"),
    SettingSearchEntry("NTP", "Mihomo", EpeiusRoutes.SETTINGS_NTP, "ntp server port interval dialer-proxy"),
    SettingSearchEntry("TLS", "Mihomo", EpeiusRoutes.SETTINGS_TLS, "tls certificate private-key ech client-auth-type"),
    SettingSearchEntry("实验性", "Mihomo", EpeiusRoutes.SETTINGS_EXPERIMENTAL, "experimental quic gso ecn ip4p fingerprints"),

    // 客户端
    SettingSearchEntry("深色模式", "客户端", ROUTE_CLIENT_THEME, "theme dark light system 主题")
)
