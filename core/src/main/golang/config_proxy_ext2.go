package main

import (
	"strings"

	"gopkg.in/yaml.v3"
)

func readEchOpts(item *yaml.Node) EchOptionsJson {
	ech := derefAlias(mapGet(item, "ech-opts"))
	if ech == nil || ech.Kind != yaml.MappingNode {
		return EchOptionsJson{}
	}
	return EchOptionsJson{
		Enable:          nodeBool(ech, "enable", false),
		Config:          nodeStr(ech, "config", ""),
		QueryServerName: nodeStr(ech, "query-server-name", ""),
	}
}

func applyEchOpts(entry *yaml.Node, opts EchOptionsJson) {
	if opts.Enable {
		ech := mapEnsureSubmap(entry, "ech-opts")
		mapSetBool(ech, "enable", true)
		setOptStr(ech, "config", strings.TrimSpace(opts.Config))
		setOptStr(ech, "query-server-name", strings.TrimSpace(opts.QueryServerName))
	} else if ech := derefAlias(mapGet(entry, "ech-opts")); ech != nil {
		mapDelete(ech, "enable")
		mapDelete(ech, "config")
		mapDelete(ech, "query-server-name")
		pruneEmptySubmap(entry, "ech-opts")
	}
}

func setOptInt(m *yaml.Node, key string, val int) {
	if val > 0 {
		mapSetInt(m, key, val)
	} else {
		mapDelete(m, key)
	}
}

func setOptTrue(m *yaml.Node, key string, val bool) {
	if val {
		mapSetBool(m, key, true)
	} else {
		mapDelete(m, key)
	}
}

func setOptStrList(m *yaml.Node, key string, items []string) {
	if len(items) > 0 {
		mapSetStrList(m, key, items)
	} else {
		mapDelete(m, key)
	}
}

func applyQuicCongestion(entry *yaml.Node, cc string, cwnd int, bbrProfile string) {
	ccNorm := strings.ToLower(strings.TrimSpace(cc))
	setOptStr(entry, "congestion-controller", ccNorm)
	setOptInt(entry, "cwnd", cwnd)
	if ccNorm == "bbr" || ccNorm == "bbr_meta_v2" {
		setOptStr(entry, "bbr-profile", strings.ToLower(strings.TrimSpace(bbrProfile)))
	} else {
		mapDelete(entry, "bbr-profile")
	}
}

func readAnyTLSOpts(item *yaml.Node) AnyTLSOptionsJson {
	return AnyTLSOptionsJson{
		IdleSessionCheckInterval: nodeInt(item, "idle-session-check-interval", 0),
		IdleSessionTimeout:       nodeInt(item, "idle-session-timeout", 0),
		MinIdleSession:           nodeInt(item, "min-idle-session", 0),
		DisableReuse:             nodeBool(item, "disable-reuse", false),
		ECH:                      readEchOpts(item),
	}
}

func applyAnyTLSOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	mapSetStr(entry, "password", p.Password)
	applyTlsExtras(entry, p, "sni", false)
	applyEchOpts(entry, p.AnyTLS.ECH)
	setOptInt(entry, "idle-session-check-interval", p.AnyTLS.IdleSessionCheckInterval)
	setOptInt(entry, "idle-session-timeout", p.AnyTLS.IdleSessionTimeout)
	setOptInt(entry, "min-idle-session", p.AnyTLS.MinIdleSession)
	setOptTrue(entry, "disable-reuse", p.AnyTLS.DisableReuse)
}

func readMieruOpts(item *yaml.Node) MieruOptionsJson {
	return MieruOptionsJson{
		PortRange:      nodeStr(item, "port-range", ""),
		Transport:      nodeStr(item, "transport", ""),
		Multiplexing:   nodeStr(item, "multiplexing", ""),
		HandshakeMode:  nodeStr(item, "handshake-mode", ""),
		TrafficPattern: nodeStr(item, "traffic-pattern", ""),
	}
}

func applyMieruOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	setOptStr(entry, "username", p.Username)
	setOptStr(entry, "password", p.Password)
	if pr := strings.TrimSpace(p.Mieru.PortRange); pr != "" {
		mapDelete(entry, "port")
		mapSetStr(entry, "port-range", pr)
	} else {
		mapDelete(entry, "port-range")
	}
	transport := strings.ToUpper(strings.TrimSpace(p.Mieru.Transport))
	if transport == "" {
		transport = "TCP"
	}
	mapSetStr(entry, "transport", transport)
	setOptStr(entry, "multiplexing", strings.TrimSpace(p.Mieru.Multiplexing))
	setOptStr(entry, "handshake-mode", strings.TrimSpace(p.Mieru.HandshakeMode))
	setOptStr(entry, "traffic-pattern", strings.TrimSpace(p.Mieru.TrafficPattern))
}

func readSnellOpts(item *yaml.Node) SnellOptionsJson {
	s := SnellOptionsJson{
		Psk:     nodeStr(item, "psk", ""),
		UserKey: nodeStr(item, "userkey", ""),
		Version: nodeInt(item, "version", 0),
		Reuse:   nodeBool(item, "reuse", false),
		Mode:    nodeStr(item, "mode", ""),
	}
	if obfs := derefAlias(mapGet(item, "obfs-opts")); obfs != nil && obfs.Kind == yaml.MappingNode {
		s.ObfsMode = nodeStr(obfs, "mode", "")
		s.ObfsHost = nodeStr(obfs, "host", "")
	}
	return s
}

func applySnellOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	s := p.Snell
	mapSetStr(entry, "psk", s.Psk)
	setOptInt(entry, "version", s.Version)
	setOptStr(entry, "client-fingerprint", p.ClientFingerprint)
	if s.Version == 1 || s.Version == 2 {
		mapDelete(entry, "udp")
	}
	if s.Version == 6 {
		setOptStr(entry, "userkey", strings.TrimSpace(s.UserKey))
		setOptStr(entry, "mode", strings.TrimSpace(s.Mode))
		setOptTrue(entry, "reuse", s.Reuse)
	} else {
		mapDelete(entry, "userkey")
		mapDelete(entry, "mode")
		if s.Version == 4 || s.Version == 5 {
			setOptTrue(entry, "reuse", s.Reuse)
		} else {
			mapDelete(entry, "reuse")
		}
	}
	obfsMode := strings.ToLower(strings.TrimSpace(s.ObfsMode))
	invalidForV6 := s.Version == 6 && (obfsMode == "http" || obfsMode == "tls")
	if obfsMode != "" && !invalidForV6 {
		obfs := mapEnsureSubmap(entry, "obfs-opts")
		mapSetStr(obfs, "mode", obfsMode)
		setOptStr(obfs, "host", strings.TrimSpace(s.ObfsHost))
	} else if obfs := derefAlias(mapGet(entry, "obfs-opts")); obfs != nil {
		mapDelete(obfs, "mode")
		mapDelete(obfs, "host")
		pruneEmptySubmap(entry, "obfs-opts")
	}
}

func readSshOpts(item *yaml.Node) SshOptionsJson {
	return SshOptionsJson{
		PrivateKeyPassphrase: nodeStr(item, "private-key-passphrase", ""),
		HostKey:              nodeStrList(item, "host-key", []string{}),
		HostKeyAlgorithms:    nodeStrList(item, "host-key-algorithms", []string{}),
	}
}

func applySshOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	setOptStr(entry, "username", p.Username)
	setOptStr(entry, "password", p.Password)
	setOptStr(entry, "private-key", p.PrivateKey)
	setOptStr(entry, "private-key-passphrase", p.Ssh.PrivateKeyPassphrase)
	setOptStrList(entry, "host-key", p.Ssh.HostKey)
	setOptStrList(entry, "host-key-algorithms", p.Ssh.HostKeyAlgorithms)
}

func readShadowQuicOpts(item *yaml.Node) ShadowQuicOptionsJson {
	return ShadowQuicOptionsJson{
		UDPOverStream:        nodeBool(item, "udp-over-stream", false),
		ZeroRTT:              nodeBool(item, "zero-rtt", false),
		KeepAliveInterval:    nodeInt(item, "keep-alive-interval", 0),
		CongestionController: nodeStr(item, "congestion-controller", ""),
		Up:                   nodeStr(item, "up", ""),
		Down:                 nodeStr(item, "down", ""),
		CWND:                 nodeInt(item, "cwnd", 0),
		BBRProfile:           nodeStr(item, "bbr-profile", ""),
		DisableMTUDiscovery:  nodeBool(item, "disable-mtu-discovery", false),
	}
}

func applyShadowQuicOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	sq := p.ShadowQuic
	setOptStr(entry, "username", p.Username)
	setOptStr(entry, "password", p.Password)
	setOptStr(entry, "sni", p.SNI)
	setOptStrList(entry, "alpn", p.ALPN)
	setOptTrue(entry, "udp-over-stream", sq.UDPOverStream)
	setOptTrue(entry, "zero-rtt", sq.ZeroRTT)
	setOptInt(entry, "keep-alive-interval", sq.KeepAliveInterval)
	applyQuicCongestion(entry, sq.CongestionController, sq.CWND, sq.BBRProfile)
	setOptStr(entry, "up", strings.TrimSpace(sq.Up))
	setOptStr(entry, "down", strings.TrimSpace(sq.Down))
	setOptTrue(entry, "disable-mtu-discovery", sq.DisableMTUDiscovery)
}

func readTrustTunnelOpts(item *yaml.Node) TrustTunnelOptionsJson {
	return TrustTunnelOptionsJson{
		HealthCheck:          nodeBool(item, "health-check", false),
		Quic:                 nodeBool(item, "quic", false),
		CongestionController: nodeStr(item, "congestion-controller", ""),
		CWND:                 nodeInt(item, "cwnd", 0),
		BBRProfile:           nodeStr(item, "bbr-profile", ""),
		MaxConnections:       nodeInt(item, "max-connections", 0),
		MinStreams:           nodeInt(item, "min-streams", 0),
		MaxStreams:           nodeInt(item, "max-streams", 0),
		ECH:                  readEchOpts(item),
	}
}

func applyTrustTunnelOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	tt := p.TrustTunnel
	setOptStr(entry, "username", p.Username)
	setOptStr(entry, "password", p.Password)
	applyTlsExtras(entry, p, "sni", false)
	applyEchOpts(entry, tt.ECH)
	setOptTrue(entry, "health-check", tt.HealthCheck)
	if tt.Quic {
		mapSetBool(entry, "quic", true)
		applyQuicCongestion(entry, tt.CongestionController, tt.CWND, tt.BBRProfile)
	} else {
		mapDelete(entry, "quic")
		mapDelete(entry, "congestion-controller")
		mapDelete(entry, "cwnd")
		mapDelete(entry, "bbr-profile")
	}
	if tt.MaxStreams > 0 {
		mapSetInt(entry, "max-streams", tt.MaxStreams)
		mapDelete(entry, "max-connections")
		mapDelete(entry, "min-streams")
	} else {
		mapDelete(entry, "max-streams")
		setOptInt(entry, "max-connections", tt.MaxConnections)
		setOptInt(entry, "min-streams", tt.MinStreams)
	}
}

func readMasqueOpts(item *yaml.Node) MasqueOptionsJson {
	return MasqueOptionsJson{
		IP:                   nodeStr(item, "ip", ""),
		IPv6:                 nodeStr(item, "ipv6", ""),
		URI:                  nodeStr(item, "uri", ""),
		MTU:                  nodeInt(item, "mtu", 0),
		HandshakeTimeout:     nodeInt(item, "handshake-timeout", 0),
		Network:              nodeStr(item, "network", ""),
		CongestionController: nodeStr(item, "congestion-controller", ""),
		CWND:                 nodeInt(item, "cwnd", 0),
		BBRProfile:           nodeStr(item, "bbr-profile", ""),
		RemoteDnsResolve:     nodeBool(item, "remote-dns-resolve", false),
		Dns:                  nodeStrList(item, "dns", []string{}),
	}
}

func applyMasqueOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	mq := p.Masque
	mapSetStr(entry, "private-key", p.PrivateKey)
	mapSetStr(entry, "public-key", p.PublicKey)
	setOptStr(entry, "ip", strings.TrimSpace(mq.IP))
	setOptStr(entry, "ipv6", strings.TrimSpace(mq.IPv6))
	setOptStr(entry, "uri", strings.TrimSpace(mq.URI))
	setOptStr(entry, "sni", p.SNI)
	setOptInt(entry, "mtu", mq.MTU)
	mapSetBool(entry, "skip-cert-verify", p.SkipCertVerify)
	setOptStr(entry, "network", strings.TrimSpace(mq.Network))
	setOptInt(entry, "handshake-timeout", mq.HandshakeTimeout)
	applyQuicCongestion(entry, mq.CongestionController, mq.CWND, mq.BBRProfile)
	if mq.RemoteDnsResolve {
		mapSetBool(entry, "remote-dns-resolve", true)
		setOptStrList(entry, "dns", mq.Dns)
	} else {
		mapDelete(entry, "remote-dns-resolve")
		mapDelete(entry, "dns")
	}
}
