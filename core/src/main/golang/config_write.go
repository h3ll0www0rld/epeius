package main

import (
	"encoding/json"
	"strings"

	"gopkg.in/yaml.v3"
)

func PatchSettings(configPath string, settingsJson string) error {
	var in ConfigModelJson
	if err := json.Unmarshal([]byte(settingsJson), &in); err != nil {
		return err
	}
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}

	// General
	mapSetStr(root, "mode", in.General.Mode)
	mapSetStr(root, "log-level", in.General.LogLevel)
	mapSetInt(root, "port", in.General.Port)
	mapSetInt(root, "socks-port", in.General.SocksPort)
	mapSetInt(root, "mixed-port", in.General.MixedPort)
	mapSetBool(root, "allow-lan", in.General.AllowLan)
	mapSetStr(root, "bind-address", in.General.BindAddress)
	mapSetStrList(root, "lan-allowed-ips", in.General.LanAllowedIps)
	mapSetStrList(root, "lan-disallowed-ips", in.General.LanDisallowedIps)
	mapSetBool(root, "inbound-tfo", in.General.InboundTfo)
	mapSetBool(root, "inbound-mptcp", in.General.InboundMptcp)
	mapSetBool(root, "ipv6", in.General.IPv6)
	mapSetBool(root, "tcp-concurrent", in.General.TCPConcurrent)
	mapSetBool(root, "unified-delay", in.General.UnifiedDelay)
	mapSetStr(root, "find-process-mode", in.General.FindProcessMode)
	if in.General.GlobalClientFingerprint != "" {
		mapSetStr(root, "global-client-fingerprint", in.General.GlobalClientFingerprint)
	} else {
		mapDelete(root, "global-client-fingerprint")
	}
	if in.General.GlobalUa != "" {
		mapSetStr(root, "global-ua", in.General.GlobalUa)
	} else {
		mapDelete(root, "global-ua")
	}
	mapSetBool(root, "etag-support", in.General.EtagSupport)
	mapSetInt(root, "keep-alive-idle", in.General.KeepAliveIdle)
	mapSetInt(root, "keep-alive-interval", in.General.KeepAliveInterval)
	mapSetBool(root, "disable-keep-alive", in.General.DisableKeepAlive)
	if in.General.InterfaceName != "" {
		mapSetStr(root, "interface-name", in.General.InterfaceName)
	} else {
		mapDelete(root, "interface-name")
	}
	mapSetInt(root, "routing-mark", in.General.RoutingMark)

	// GeoData
	mapSetBool(root, "geodata-mode", in.GeoData.GeodataMode)
	mapSetStr(root, "geodata-loader", in.GeoData.GeodataLoader)
	if in.GeoData.GeositeMatcher != "" {
		mapSetStr(root, "geosite-matcher", in.GeoData.GeositeMatcher)
	}
	mapSetBool(root, "geo-auto-update", in.GeoData.GeoAutoUpdate)
	mapSetInt(root, "geo-update-interval", in.GeoData.GeoUpdateInterval)
	gx := mapEnsureSubmap(root, "geox-url")
	mapSetStr(gx, "geoip", in.GeoData.GeoIPUrl)
	mapSetStr(gx, "geosite", in.GeoData.GeoSiteUrl)
	mapSetStr(gx, "mmdb", in.GeoData.MMDBUrl)
	mapSetStr(gx, "asn", in.GeoData.ASNUrl)

	// DNS
	d := mapEnsureSubmap(root, "dns")
	mapSetBool(d, "enable", in.Dns.Enable)
	mapSetStr(d, "listen", in.Dns.Listen)
	mapSetBool(d, "prefer-h3", in.Dns.PreferH3)
	mapSetBool(d, "ipv6", in.Dns.IPv6)
	mapSetInt(d, "ipv6-timeout", in.Dns.IPv6Timeout)
	mapSetBool(d, "use-hosts", in.Dns.UseHosts)
	mapSetBool(d, "use-system-hosts", in.Dns.UseSystemHosts)
	mapSetBool(d, "respect-rules", in.Dns.RespectRules)
	mapSetStr(d, "enhanced-mode", in.Dns.EnhancedMode)
	mapSetStr(d, "fake-ip-range", in.Dns.FakeIPRange)
	if in.Dns.FakeIPRange6 != "" {
		mapSetStr(d, "fake-ip-range6", in.Dns.FakeIPRange6)
	} else {
		mapDelete(d, "fake-ip-range6")
	}
	mapSetStr(d, "fake-ip-filter-mode", in.Dns.FakeIPFilterMode)
	mapSetStrList(d, "fake-ip-filter", in.Dns.FakeIPFilter)
	mapSetInt(d, "fake-ip-ttl", in.Dns.FakeIPTTL)
	mapSetBool(d, "fake-ip-disable-mapping", in.Dns.FakeIPDisableMapping)
	mapSetStr(d, "cache-algorithm", in.Dns.CacheAlgorithm)
	mapSetInt(d, "cache-max-size", in.Dns.CacheMaxSize)
	mapSetStrList(d, "default-nameserver", in.Dns.DefaultNameserver)
	mapSetStrList(d, "nameserver", in.Dns.Nameserver)
	mapSetStrList(d, "proxy-server-nameserver", in.Dns.ProxyServerNameserver)
	mapSetOrderedStrMap(d, "proxy-server-nameserver-policy", in.Dns.ProxyServerNameserverPolicy)
	mapSetStrList(d, "direct-nameserver", in.Dns.DirectNameserver)
	mapSetBool(d, "direct-nameserver-follow-policy", in.Dns.DirectNameserverFollowPolicy)
	mapSetStrList(d, "fallback", in.Dns.Fallback)
	mapSetBool(d, "fallback-lazy-query", in.Dns.FallbackLazyQuery)
	mapSetOrderedStrMap(d, "nameserver-policy", in.Dns.NameserverPolicy)
	ff := mapEnsureSubmap(d, "fallback-filter")
	mapSetBool(ff, "geoip", in.Dns.FallbackFilter.GeoIP)
	mapSetStr(ff, "geoip-code", in.Dns.FallbackFilter.GeoIPCode)
	mapSetStrList(ff, "ipcidr", in.Dns.FallbackFilter.IPCIDR)
	mapSetStrList(ff, "domain", in.Dns.FallbackFilter.Domain)
	mapSetStrList(ff, "geosite", in.Dns.FallbackFilter.GeoSite)

	// TUN
	tn := mapEnsureSubmap(root, "tun")
	mapSetBool(tn, "enable", in.Tun.Enable)
	if in.Tun.Device != "" {
		mapSetStr(tn, "device", in.Tun.Device)
	} else {
		mapDelete(tn, "device")
	}
	mapSetStr(tn, "stack", in.Tun.Stack)
	if in.Tun.DNSMode != "" {
		mapSetStr(tn, "dns-mode", in.Tun.DNSMode)
	} else {
		mapDelete(tn, "dns-mode")
	}
	mapSetInt(tn, "mtu", in.Tun.MTU)
	mapSetStrList(tn, "inet6-address", in.Tun.Inet6Address)
	mapSetStrList(tn, "dns-hijack", in.Tun.DNSHijack)
	mapSetBool(tn, "gso", in.Tun.GSO)
	mapSetInt(tn, "gso-max-size", in.Tun.GSOMaxSize)
	mapSetBool(tn, "endpoint-independent-nat", in.Tun.EndpointIndependentNat)
	mapSetInt(tn, "udp-timeout", in.Tun.UDPTimeout)
	mapSetInt(tn, "icmp-timeout", in.Tun.ICMPTimeout)
	mapSetBool(tn, "disable-icmp-forwarding", in.Tun.DisableICMPForwarding)
	if in.Tun.CongestionController != "" {
		mapSetStr(tn, "congestion-controller", in.Tun.CongestionController)
	} else {
		mapDelete(tn, "congestion-controller")
	}
	mapSetStrList(tn, "route-address", in.Tun.RouteAddress)
	mapSetStrList(tn, "route-exclude-address", in.Tun.RouteExcludeAddress)
	if len(in.Tun.IncludePackages) > 0 {
		mapSetStrList(tn, "include-package", in.Tun.IncludePackages)
	} else {
		mapDelete(tn, "include-package")
	}
	if len(in.Tun.ExcludePackages) > 0 {
		mapSetStrList(tn, "exclude-package", in.Tun.ExcludePackages)
	} else {
		mapDelete(tn, "exclude-package")
	}

	// Sniffer
	sn := mapEnsureSubmap(root, "sniffer")
	mapSetBool(sn, "enable", in.Sniffer.Enable)
	mapSetBool(sn, "force-dns-mapping", in.Sniffer.ForceDNSMapping)
	mapSetBool(sn, "parse-pure-ip", in.Sniffer.ParsePureIP)
	mapSetBool(sn, "override-destination", in.Sniffer.OverrideDestination)
	mapSetStrList(sn, "force-domain", in.Sniffer.ForceDomain)
	mapSetStrList(sn, "skip-domain", in.Sniffer.SkipDomain)
	mapSetStrList(sn, "skip-src-address", in.Sniffer.SkipSrcAddress)
	mapSetStrList(sn, "skip-dst-address", in.Sniffer.SkipDstAddress)
	sniff := mapEnsureSubmap(sn, "sniff")
	httpNode := mapEnsureSubmap(sniff, "HTTP")
	mapSetStrList(httpNode, "ports", in.Sniffer.HTTPPorts)
	mapSetBool(httpNode, "override-destination", in.Sniffer.HTTPOverrideDest)
	tlsSniff := mapEnsureSubmap(sniff, "TLS")
	mapSetStrList(tlsSniff, "ports", in.Sniffer.TLSPorts)
	quicSniff := mapEnsureSubmap(sniff, "QUIC")
	mapSetStrList(quicSniff, "ports", in.Sniffer.QUICPorts)

	// Hosts
	mapSetOrderedStrMap(root, "hosts", in.Hosts)

	// Profile
	pf := mapEnsureSubmap(root, "profile")
	mapSetBool(pf, "store-selected", in.Profile.StoreSelected)
	mapSetBool(pf, "store-fake-ip", in.Profile.StoreFakeIP)

	// NTP
	ntp := mapEnsureSubmap(root, "ntp")
	mapSetBool(ntp, "enable", in.Ntp.Enable)
	mapSetStr(ntp, "server", in.Ntp.Server)
	mapSetInt(ntp, "port", in.Ntp.Port)
	mapSetInt(ntp, "interval", in.Ntp.Interval)
	if in.Ntp.DialerProxy != "" {
		mapSetStr(ntp, "dialer-proxy", in.Ntp.DialerProxy)
	} else {
		mapDelete(ntp, "dialer-proxy")
	}
	mapSetBool(ntp, "write-to-system", in.Ntp.WriteToSystem)

	// TLS
	tlsNode := mapEnsureSubmap(root, "tls")
	mapSetStr(tlsNode, "certificate", in.Tls.Certificate)
	mapSetStr(tlsNode, "private-key", in.Tls.PrivateKey)
	mapSetStr(tlsNode, "client-auth-type", in.Tls.ClientAuthType)
	mapSetStr(tlsNode, "client-auth-cert", in.Tls.ClientAuthCert)
	mapSetStr(tlsNode, "ech-key", in.Tls.EchKey)
	// Intentional Mihomo v1.19.35 upstream spelling ("custom-certifactes")
	mapSetStrList(tlsNode, "custom-certifactes", in.Tls.CustomCertificates)

	// Experimental
	exp := mapEnsureSubmap(root, "experimental")
	mapSetBool(exp, "quic-go-disable-gso", in.Experimental.QUICGoDisableGSO)
	mapSetBool(exp, "quic-go-disable-ecn", in.Experimental.QUICGoDisableECN)
	mapSetBool(exp, "dialer-ip4p-convert", in.Experimental.DialerIP4PConvert)
	mapSetStrList(exp, "fingerprints", in.Experimental.Fingerprints)

	return saveYamlDocAtomic(configPath, doc)
}

func PatchMode(configPath string, mode string) error {
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	mapSetStr(root, "mode", mode)
	return saveYamlDocAtomic(configPath, doc)
}

func BuildAndroidRuntimeYaml(raw []byte, tunFd int) ([]byte, error) {
	doc, root, err := parseYamlRoot(raw)
	if err != nil {
		return nil, err
	}
	tun := mapEnsureSubmap(root, "tun")
	mapSetBool(tun, "enable", true)
	mapSetInt(tun, "file-descriptor", tunFd)
	mapSetBool(tun, "auto-route", false)
	mapSetBool(tun, "auto-detect-interface", false)
	mapSetBool(tun, "strict-route", false)
	mapSetBool(tun, "auto-redirect", false)

	var buf strings.Builder
	enc := yaml.NewEncoder(&buf)
	enc.SetIndent(2)
	if err := enc.Encode(doc); err != nil {
		return nil, err
	}
	if err := enc.Close(); err != nil {
		return nil, err
	}
	return []byte(buf.String()), nil
}

func BuildAndroidOfflineYaml(raw []byte) ([]byte, error) {
	doc, root, err := parseYamlRoot(raw)
	if err != nil {
		return nil, err
	}
	if tun := mapGet(root, "tun"); tun != nil {
		mapSetBool(tun, "enable", false)
	}
	mapDelete(root, "dns")
	mapDelete(root, "rules")
	mapDelete(root, "sub-rules")
	var buf strings.Builder
	enc := yaml.NewEncoder(&buf)
	enc.SetIndent(2)
	if err := enc.Encode(doc); err != nil {
		return nil, err
	}
	if err := enc.Close(); err != nil {
		return nil, err
	}
	return []byte(buf.String()), nil
}
