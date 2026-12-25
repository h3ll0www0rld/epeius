package main

import (
	"net/netip"
	"strings"

	"gopkg.in/yaml.v3"
)

func ReadConfigModel(configPath string) (*ConfigModelJson, error) {
	_, root, err := loadYamlRoot(configPath)
	if err != nil {
		return nil, err
	}
	m := defaultConfigModel()

	// General
	m.General.Mode = nodeStr(root, "mode", m.General.Mode)
	m.General.LogLevel = nodeStr(root, "log-level", m.General.LogLevel)
	m.General.Port = nodeInt(root, "port", m.General.Port)
	m.General.SocksPort = nodeInt(root, "socks-port", m.General.SocksPort)
	m.General.MixedPort = nodeInt(root, "mixed-port", m.General.MixedPort)
	m.General.AllowLan = nodeBool(root, "allow-lan", m.General.AllowLan)
	m.General.BindAddress = nodeStr(root, "bind-address", m.General.BindAddress)
	m.General.LanAllowedIps = nodeStrList(root, "lan-allowed-ips", m.General.LanAllowedIps)
	m.General.LanDisallowedIps = nodeStrList(root, "lan-disallowed-ips", m.General.LanDisallowedIps)
	m.General.InboundTfo = nodeBool(root, "inbound-tfo", m.General.InboundTfo)
	m.General.InboundMptcp = nodeBool(root, "inbound-mptcp", m.General.InboundMptcp)
	m.General.IPv6 = nodeBool(root, "ipv6", m.General.IPv6)
	m.General.TCPConcurrent = nodeBool(root, "tcp-concurrent", m.General.TCPConcurrent)
	m.General.UnifiedDelay = nodeBool(root, "unified-delay", m.General.UnifiedDelay)
	m.General.FindProcessMode = nodeStr(root, "find-process-mode", m.General.FindProcessMode)
	m.General.GlobalClientFingerprint = nodeStr(root, "global-client-fingerprint", m.General.GlobalClientFingerprint)
	m.General.GlobalUa = nodeStr(root, "global-ua", m.General.GlobalUa)
	m.General.EtagSupport = nodeBool(root, "etag-support", m.General.EtagSupport)
	m.General.KeepAliveIdle = nodeInt(root, "keep-alive-idle", m.General.KeepAliveIdle)
	m.General.KeepAliveInterval = nodeInt(root, "keep-alive-interval", m.General.KeepAliveInterval)
	m.General.DisableKeepAlive = nodeBool(root, "disable-keep-alive", m.General.DisableKeepAlive)
	m.General.InterfaceName = nodeStr(root, "interface-name", m.General.InterfaceName)
	m.General.RoutingMark = nodeInt(root, "routing-mark", m.General.RoutingMark)

	// GeoData
	m.GeoData.GeodataMode = nodeBool(root, "geodata-mode", m.GeoData.GeodataMode)
	m.GeoData.GeodataLoader = nodeStr(root, "geodata-loader", m.GeoData.GeodataLoader)
	m.GeoData.GeositeMatcher = nodeStr(root, "geosite-matcher", m.GeoData.GeositeMatcher)
	m.GeoData.GeoAutoUpdate = nodeBool(root, "geo-auto-update", m.GeoData.GeoAutoUpdate)
	m.GeoData.GeoUpdateInterval = nodeInt(root, "geo-update-interval", m.GeoData.GeoUpdateInterval)
	if gx := mapGet(root, "geox-url"); gx != nil {
		m.GeoData.GeoIPUrl = nodeStr(gx, "geoip", m.GeoData.GeoIPUrl)
		m.GeoData.GeoSiteUrl = nodeStr(gx, "geosite", m.GeoData.GeoSiteUrl)
		m.GeoData.MMDBUrl = nodeStr(gx, "mmdb", m.GeoData.MMDBUrl)
		m.GeoData.ASNUrl = nodeStr(gx, "asn", m.GeoData.ASNUrl)
	}

	// DNS
	if dnsNode := mapGet(root, "dns"); dnsNode != nil {
		m.Dns.Enable = nodeBool(dnsNode, "enable", m.Dns.Enable)
		m.Dns.Listen = nodeStr(dnsNode, "listen", m.Dns.Listen)
		m.Dns.PreferH3 = nodeBool(dnsNode, "prefer-h3", m.Dns.PreferH3)
		m.Dns.IPv6 = nodeBool(dnsNode, "ipv6", m.Dns.IPv6)
		m.Dns.IPv6Timeout = nodeInt(dnsNode, "ipv6-timeout", m.Dns.IPv6Timeout)
		m.Dns.UseHosts = nodeBool(dnsNode, "use-hosts", m.Dns.UseHosts)
		m.Dns.UseSystemHosts = nodeBool(dnsNode, "use-system-hosts", m.Dns.UseSystemHosts)
		m.Dns.RespectRules = nodeBool(dnsNode, "respect-rules", m.Dns.RespectRules)
		m.Dns.EnhancedMode = nodeStr(dnsNode, "enhanced-mode", m.Dns.EnhancedMode)
		m.Dns.FakeIPRange = nodeStr(dnsNode, "fake-ip-range", m.Dns.FakeIPRange)
		m.Dns.FakeIPRange6 = nodeStr(dnsNode, "fake-ip-range6", m.Dns.FakeIPRange6)
		m.Dns.FakeIPFilterMode = nodeStr(dnsNode, "fake-ip-filter-mode", m.Dns.FakeIPFilterMode)
		m.Dns.FakeIPFilter = nodeStrList(dnsNode, "fake-ip-filter", m.Dns.FakeIPFilter)
		m.Dns.FakeIPTTL = nodeInt(dnsNode, "fake-ip-ttl", m.Dns.FakeIPTTL)
		m.Dns.FakeIPDisableMapping = nodeBool(dnsNode, "fake-ip-disable-mapping", m.Dns.FakeIPDisableMapping)
		m.Dns.CacheAlgorithm = nodeStr(dnsNode, "cache-algorithm", m.Dns.CacheAlgorithm)
		m.Dns.CacheMaxSize = nodeInt(dnsNode, "cache-max-size", m.Dns.CacheMaxSize)
		m.Dns.DefaultNameserver = nodeStrList(dnsNode, "default-nameserver", m.Dns.DefaultNameserver)
		m.Dns.Nameserver = nodeStrList(dnsNode, "nameserver", m.Dns.Nameserver)
		m.Dns.ProxyServerNameserver = nodeStrList(dnsNode, "proxy-server-nameserver", m.Dns.ProxyServerNameserver)
		m.Dns.ProxyServerNameserverPolicy = nodeStrMap(dnsNode, "proxy-server-nameserver-policy")
		m.Dns.DirectNameserver = nodeStrList(dnsNode, "direct-nameserver", m.Dns.DirectNameserver)
		m.Dns.DirectNameserverFollowPolicy = nodeBool(dnsNode, "direct-nameserver-follow-policy", m.Dns.DirectNameserverFollowPolicy)
		m.Dns.Fallback = nodeStrList(dnsNode, "fallback", m.Dns.Fallback)
		m.Dns.FallbackLazyQuery = nodeBool(dnsNode, "fallback-lazy-query", m.Dns.FallbackLazyQuery)
		m.Dns.NameserverPolicy = nodeStrMap(dnsNode, "nameserver-policy")
		if ff := mapGet(dnsNode, "fallback-filter"); ff != nil {
			m.Dns.FallbackFilter.GeoIP = nodeBool(ff, "geoip", m.Dns.FallbackFilter.GeoIP)
			m.Dns.FallbackFilter.GeoIPCode = nodeStr(ff, "geoip-code", m.Dns.FallbackFilter.GeoIPCode)
			m.Dns.FallbackFilter.IPCIDR = nodeStrList(ff, "ipcidr", m.Dns.FallbackFilter.IPCIDR)
			m.Dns.FallbackFilter.Domain = nodeStrList(ff, "domain", m.Dns.FallbackFilter.Domain)
			m.Dns.FallbackFilter.GeoSite = nodeStrList(ff, "geosite", m.Dns.FallbackFilter.GeoSite)
		}
	}

	// TUN
	if tunNode := mapGet(root, "tun"); tunNode != nil {
		m.Tun.Enable = nodeBool(tunNode, "enable", m.Tun.Enable)
		m.Tun.Device = nodeStr(tunNode, "device", m.Tun.Device)
		m.Tun.Stack = nodeStr(tunNode, "stack", m.Tun.Stack)
		m.Tun.DNSMode = nodeStr(tunNode, "dns-mode", m.Tun.DNSMode)
		m.Tun.MTU = nodeInt(tunNode, "mtu", m.Tun.MTU)
		m.Tun.Inet6Address = nodeStrList(tunNode, "inet6-address", m.Tun.Inet6Address)
		m.Tun.DNSHijack = nodeStrList(tunNode, "dns-hijack", m.Tun.DNSHijack)
		m.Tun.AutoRoute = nodeBool(tunNode, "auto-route", m.Tun.AutoRoute)
		m.Tun.AutoDetectInterface = nodeBool(tunNode, "auto-detect-interface", m.Tun.AutoDetectInterface)
		m.Tun.StrictRoute = nodeBool(tunNode, "strict-route", m.Tun.StrictRoute)
		m.Tun.GSO = nodeBool(tunNode, "gso", m.Tun.GSO)
		m.Tun.GSOMaxSize = nodeInt(tunNode, "gso-max-size", m.Tun.GSOMaxSize)
		m.Tun.EndpointIndependentNat = nodeBool(tunNode, "endpoint-independent-nat", m.Tun.EndpointIndependentNat)
		m.Tun.UDPTimeout = nodeInt(tunNode, "udp-timeout", m.Tun.UDPTimeout)
		m.Tun.ICMPTimeout = nodeInt(tunNode, "icmp-timeout", m.Tun.ICMPTimeout)
		m.Tun.DisableICMPForwarding = nodeBool(tunNode, "disable-icmp-forwarding", m.Tun.DisableICMPForwarding)
		m.Tun.CongestionController = nodeStr(tunNode, "congestion-controller", m.Tun.CongestionController)
		m.Tun.RouteAddress = nodeStrList(tunNode, "route-address", m.Tun.RouteAddress)
		m.Tun.RouteExcludeAddress = nodeStrList(tunNode, "route-exclude-address", m.Tun.RouteExcludeAddress)
		m.Tun.IncludePackages = nodeStrList(tunNode, "include-package", m.Tun.IncludePackages)
		m.Tun.ExcludePackages = nodeStrList(tunNode, "exclude-package", m.Tun.ExcludePackages)
	}

	// Sniffer
	if snNode := mapGet(root, "sniffer"); snNode != nil {
		m.Sniffer.Enable = nodeBool(snNode, "enable", m.Sniffer.Enable)
		m.Sniffer.ForceDNSMapping = nodeBool(snNode, "force-dns-mapping", m.Sniffer.ForceDNSMapping)
		m.Sniffer.ParsePureIP = nodeBool(snNode, "parse-pure-ip", m.Sniffer.ParsePureIP)
		m.Sniffer.OverrideDestination = nodeBool(snNode, "override-destination", m.Sniffer.OverrideDestination)
		m.Sniffer.ForceDomain = nodeStrList(snNode, "force-domain", m.Sniffer.ForceDomain)
		m.Sniffer.SkipDomain = nodeStrList(snNode, "skip-domain", m.Sniffer.SkipDomain)
		m.Sniffer.SkipSrcAddress = nodeStrList(snNode, "skip-src-address", m.Sniffer.SkipSrcAddress)
		m.Sniffer.SkipDstAddress = nodeStrList(snNode, "skip-dst-address", m.Sniffer.SkipDstAddress)
		if sniff := mapGet(snNode, "sniff"); sniff != nil {
			if httpNode := mapGet(sniff, "HTTP"); httpNode != nil {
				m.Sniffer.HTTPPorts = nodeStrList(httpNode, "ports", m.Sniffer.HTTPPorts)
				m.Sniffer.HTTPOverrideDest = nodeBool(httpNode, "override-destination", m.Sniffer.HTTPOverrideDest)
			}
			if tlsNode := mapGet(sniff, "TLS"); tlsNode != nil {
				m.Sniffer.TLSPorts = nodeStrList(tlsNode, "ports", m.Sniffer.TLSPorts)
			}
			if quicNode := mapGet(sniff, "QUIC"); quicNode != nil {
				m.Sniffer.QUICPorts = nodeStrList(quicNode, "ports", m.Sniffer.QUICPorts)
			}
		}
	}

	// Hosts
	m.Hosts = nodeStrMap(root, "hosts")

	// Profile
	if pf := mapGet(root, "profile"); pf != nil {
		m.Profile.StoreSelected = nodeBool(pf, "store-selected", m.Profile.StoreSelected)
		m.Profile.StoreFakeIP = nodeBool(pf, "store-fake-ip", m.Profile.StoreFakeIP)
	}

	// NTP
	if ntp := mapGet(root, "ntp"); ntp != nil {
		m.Ntp.Enable = nodeBool(ntp, "enable", m.Ntp.Enable)
		m.Ntp.Server = nodeStr(ntp, "server", m.Ntp.Server)
		m.Ntp.Port = nodeInt(ntp, "port", m.Ntp.Port)
		m.Ntp.Interval = nodeInt(ntp, "interval", m.Ntp.Interval)
		m.Ntp.DialerProxy = nodeStr(ntp, "dialer-proxy", m.Ntp.DialerProxy)
		m.Ntp.WriteToSystem = nodeBool(ntp, "write-to-system", m.Ntp.WriteToSystem)
	}

	// TLS (exact v1.19.35 tag: custom-certifactes)
	if tlsNode := mapGet(root, "tls"); tlsNode != nil {
		m.Tls.Certificate = nodeStr(tlsNode, "certificate", m.Tls.Certificate)
		m.Tls.PrivateKey = nodeStr(tlsNode, "private-key", m.Tls.PrivateKey)
		m.Tls.ClientAuthType = nodeStr(tlsNode, "client-auth-type", m.Tls.ClientAuthType)
		m.Tls.ClientAuthCert = nodeStr(tlsNode, "client-auth-cert", m.Tls.ClientAuthCert)
		m.Tls.EchKey = nodeStr(tlsNode, "ech-key", m.Tls.EchKey)
		m.Tls.CustomCertificates = nodeStrList(tlsNode, "custom-certifactes", m.Tls.CustomCertificates)
	}

	// Experimental
	if exp := mapGet(root, "experimental"); exp != nil {
		m.Experimental.QUICGoDisableGSO = nodeBool(exp, "quic-go-disable-gso", m.Experimental.QUICGoDisableGSO)
		m.Experimental.QUICGoDisableECN = nodeBool(exp, "quic-go-disable-ecn", m.Experimental.QUICGoDisableECN)
		m.Experimental.DialerIP4PConvert = nodeBool(exp, "dialer-ip4p-convert", m.Experimental.DialerIP4PConvert)
		m.Experimental.Fingerprints = nodeStrList(exp, "fingerprints", m.Experimental.Fingerprints)
	}

	// Custom Proxies
	if proxiesNode := derefAlias(mapGet(root, "proxies")); proxiesNode != nil && proxiesNode.Kind == yaml.SequenceNode {
		for _, item := range proxiesNode.Content {
			item = derefAlias(item)
			if item == nil || item.Kind != yaml.MappingNode {
				continue
			}
			m.CustomProxies = append(m.CustomProxies, ProxyNodeConfigJson{
				Name:           nodeStr(item, "name", ""),
				Type:           nodeStr(item, "type", "vless"),
				Server:         nodeStr(item, "server", ""),
				Port:           nodeInt(item, "port", 443),
				UDP:            nodeBool(item, "udp", true),
				UUID:           nodeStr(item, "uuid", ""),
				Password:       nodeStr(item, "password", ""),
				Cipher:         nodeStr(item, "cipher", "aes-256-gcm"),
				TLS:            nodeBool(item, "tls", false),
				SNI:            nodeStr(item, "servername", nodeStr(item, "sni", "")),
				SkipCertVerify: nodeBool(item, "skip-cert-verify", false),
				Network:        nodeStr(item, "network", "tcp"),
				Flow:           nodeStr(item, "flow", ""),
				Username:       nodeStr(item, "username", ""),
				PrivateKey:     nodeStr(item, "private-key", ""),
				PublicKey:      nodeStr(item, "public-key", ""),
			})
		}
	}

	// Proxy Providers
	if ppNode := derefAlias(mapGet(root, "proxy-providers")); ppNode != nil && ppNode.Kind == yaml.MappingNode {
		for i := 0; i+1 < len(ppNode.Content); i += 2 {
			name := ppNode.Content[i].Value
			val := derefAlias(ppNode.Content[i+1])
			if val == nil || val.Kind != yaml.MappingNode {
				continue
			}
			p := ProxyProviderJson{
				Name:                name,
				VehicleType:         strings.ToLower(nodeStr(val, "type", "http")),
				URL:                 nodeStr(val, "url", ""),
				Path:                nodeStr(val, "path", ""),
				Interval:            nodeInt(val, "interval", 3600),
				HealthCheckEnable:   false,
				HealthCheckURL:      "https://www.gstatic.com/generate_204",
				HealthCheckInterval: 300,
				Filter:              nodeStr(val, "filter", ""),
				ExcludeFilter:       nodeStr(val, "exclude-filter", ""),
			}
			if hc := mapGet(val, "health-check"); hc != nil {
				p.HealthCheckEnable = nodeBool(hc, "enable", false)
				p.HealthCheckURL = nodeStr(hc, "url", p.HealthCheckURL)
				p.HealthCheckInterval = nodeInt(hc, "interval", p.HealthCheckInterval)
			}
			m.ProxyProviders = append(m.ProxyProviders, p)
		}
	}

	// Proxy Groups
	if pgNode := derefAlias(mapGet(root, "proxy-groups")); pgNode != nil && pgNode.Kind == yaml.SequenceNode {
		for _, item := range pgNode.Content {
			item = derefAlias(item)
			if item == nil || item.Kind != yaml.MappingNode {
				continue
			}
			name := nodeStr(item, "name", "")
			if name == "" {
				continue
			}
			g := ProxyGroupConfigJson{
				Name:                name,
				Type:                nodeStr(item, "type", "select"),
				Proxies:             nodeStrList(item, "proxies", nil),
				Use:                 nodeStrList(item, "use", nil),
				Icon:                nodeStr(item, "icon", ""),
				Hidden:              nodeBool(item, "hidden", false),
				DisableUDP:          nodeBool(item, "disable-udp", false),
				EmptyFallback:       nodeStr(item, "empty-fallback", ""),
				IncludeAll:          nodeBool(item, "include-all", false),
				IncludeAllProxies:   nodeBool(item, "include-all-proxies", false),
				IncludeAllProviders: nodeBool(item, "include-all-providers", false),
				Filter:              nodeStr(item, "filter", ""),
				ExcludeFilter:       nodeStr(item, "exclude-filter", ""),
				ExcludeType:         nodeStr(item, "exclude-type", ""),
				URL:                 nodeStr(item, "url", ""),
				Interval:            nodeInt(item, "interval", 0),
				Timeout:             nodeInt(item, "timeout", 0),
				Lazy:                nodeBool(item, "lazy", true),
				ExpectedStatus:      nodeStr(item, "expected-status", ""),
				MaxFailedTimes:      nodeInt(item, "max-failed-times", 0),
				Tolerance:           nodeInt(item, "tolerance", 0),
				DefaultSelected:     nodeStr(item, "default-selected", ""),
				Strategy:            nodeStr(item, "strategy", ""),
				HashKey:             nodeStr(item, "hash-key", ""),
			}
			m.ProxyGroups = append(m.ProxyGroups, g)
		}
	}

	return &m, nil
}

func ReadTunBootConfig(configPath string) (*TunBootConfig, error) {
	m, err := ReadConfigModel(configPath)
	if err != nil {
		return nil, err
	}
	fakeRange := m.Dns.FakeIPRange
	if fakeRange == "" {
		fakeRange = "198.18.0.1/16"
	}
	prefix, err := netip.ParsePrefix(fakeRange)
	if err != nil {
		prefix = netip.MustParsePrefix("198.18.0.1/16")
	}
	inet4 := netip.PrefixFrom(prefix.Addr(), 30).String()
	return &TunBootConfig{
		Enable:          m.Tun.Enable,
		Stack:           m.Tun.Stack,
		MTU:             m.Tun.MTU,
		Inet4Address:    inet4,
		Inet6Address:    m.Tun.Inet6Address,
		IPv6:            m.General.IPv6,
		DNSHijack:       m.Tun.DNSHijack,
		IncludePackages: m.Tun.IncludePackages,
		ExcludePackages: m.Tun.ExcludePackages,
	}, nil
}

func ReadGroupIconOrder(configPath string) ([]string, map[string]string) {
	_, root, err := loadYamlRoot(configPath)
	if err != nil {
		return nil, nil
	}
	order := []string{}
	icons := map[string]string{}
	pg := derefAlias(mapGet(root, "proxy-groups"))
	if pg == nil || pg.Kind != yaml.SequenceNode {
		return order, icons
	}
	for _, item := range pg.Content {
		name := nodeStr(item, "name", "")
		if name == "" {
			continue
		}
		order = append(order, name)
		if icon := nodeStr(item, "icon", ""); icon != "" {
			icons[name] = icon
		}
	}
	return order, icons
}
