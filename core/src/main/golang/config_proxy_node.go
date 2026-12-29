package main

import (
	"strings"

	"gopkg.in/yaml.v3"
)

func readProxyNodeFromYaml(item *yaml.Node) ProxyNodeConfigJson {
	node := ProxyNodeConfigJson{
		Name:              nodeStr(item, "name", ""),
		Type:              nodeStr(item, "type", "vless"),
		Server:            nodeStr(item, "server", ""),
		Port:              nodeInt(item, "port", 443),
		UDP:               nodeBool(item, "udp", true),
		TFO:               nodeBool(item, "tfo", false),
		UUID:              nodeStr(item, "uuid", ""),
		Password:          nodeStr(item, "password", ""),
		Cipher:            nodeStr(item, "cipher", "aes-256-gcm"),
		TLS:               nodeBool(item, "tls", false),
		SNI:               nodeStr(item, "servername", nodeStr(item, "sni", "")),
		SkipCertVerify:    nodeBool(item, "skip-cert-verify", false),
		Network:           nodeStr(item, "network", "tcp"),
		Flow:              nodeStr(item, "flow", ""),
		PacketEncoding:    nodeStr(item, "packet-encoding", ""),
		Username:          nodeStr(item, "username", ""),
		PrivateKey:        nodeStr(item, "private-key", ""),
		PublicKey:         nodeStr(item, "public-key", ""),
		ClientFingerprint: nodeStr(item, "client-fingerprint", ""),
		ALPN:              nodeStrList(item, "alpn", []string{}),
		Obfs:              nodeStr(item, "obfs", ""),
		ObfsPassword:      nodeStr(item, "obfs-password", ""),
		Plugin:            nodeStr(item, "plugin", ""),
		PluginOpts:        nodeOrderedStrMap(item, "plugin-opts"),
		Sudoku:            SudokuOptionsJson{CustomTables: []string{}, EnablePureDownlink: true, HTTPMask: SudokuHTTPMaskJson{Enable: true}},
		Ssh:               SshOptionsJson{HostKey: []string{}, HostKeyAlgorithms: []string{}},
		Masque:            MasqueOptionsJson{Dns: []string{}},
	}
	switch strings.ToLower(node.Type) {
	case "sudoku":
		node.Sudoku = readSudokuOpts(item)
	case "naive":
		node.Naive = readNaiveOpts(item)
	case "anytls":
		node.AnyTLS = readAnyTLSOpts(item)
	case "mieru":
		node.Mieru = readMieruOpts(item)
	case "snell":
		node.Snell = readSnellOpts(item)
	case "ssh":
		node.Ssh = readSshOpts(item)
	case "shadowquic":
		node.ShadowQuic = readShadowQuicOpts(item)
	case "trusttunnel":
		node.TrustTunnel = readTrustTunnelOpts(item)
	case "masque":
		node.Masque = readMasqueOpts(item)
	}
	if ro := derefAlias(mapGet(item, "reality-opts")); ro != nil && ro.Kind == yaml.MappingNode {
		node.RealityPublicKey = nodeStr(ro, "public-key", "")
		node.RealityShortID = nodeStr(ro, "short-id", "")
		node.RealitySupportX25519MLKEM = nodeBool(ro, "support-x25519mlkem768", false)
	}
	if ws := derefAlias(mapGet(item, "ws-opts")); ws != nil && ws.Kind == yaml.MappingNode {
		node.WSPath = nodeStr(ws, "path", "")
		if hdr := derefAlias(mapGet(ws, "headers")); hdr != nil && hdr.Kind == yaml.MappingNode {
			node.WSHost = nodeStr(hdr, "Host", nodeStr(hdr, "host", ""))
		}
	}
	if gr := derefAlias(mapGet(item, "grpc-opts")); gr != nil && gr.Kind == yaml.MappingNode {
		node.GRPCServiceName = nodeStr(gr, "grpc-service-name", "")
	}
	if h2 := derefAlias(mapGet(item, "h2-opts")); h2 != nil && h2.Kind == yaml.MappingNode {
		node.H2Path = nodeStr(h2, "path", "")
		if hosts := nodeStrList(h2, "host", nil); len(hosts) > 0 {
			node.H2Host = hosts[0]
		} else {
			node.H2Host = nodeStr(h2, "host", "")
		}
	}
	if xh := derefAlias(mapGet(item, "xhttp-opts")); xh != nil && xh.Kind == yaml.MappingNode {
		node.XHTTPPath = nodeStr(xh, "path", "")
		node.XHTTPHost = nodeStr(xh, "host", "")
		node.XHTTPMode = nodeStr(xh, "mode", "")
		node.XHTTPNoGRPCHeader = nodeBool(xh, "no-grpc-header", false)
		node.XHTTPPaddingBytes = nodeStr(xh, "x-padding-bytes", "")
		if rs := derefAlias(mapGet(xh, "reuse-settings")); rs != nil && rs.Kind == yaml.MappingNode {
			node.XHTTPReuseSettings = XHTTPReuseSettingsJson{
				MaxConcurrency:   nodeStr(rs, "max-concurrency", ""),
				MaxConnections:   nodeStr(rs, "max-connections", ""),
				CMaxReuseTimes:   nodeStr(rs, "c-max-reuse-times", ""),
				HMaxRequestTimes: nodeStr(rs, "h-max-request-times", ""),
				HMaxReusableSecs: nodeStr(rs, "h-max-reusable-secs", ""),
				HKeepAlivePeriod: nodeInt(rs, "h-keep-alive-period", 0),
			}
		}
	}
	return node
}

func setOptStr(m *yaml.Node, key, val string) {
	if val != "" {
		mapSetStr(m, key, val)
	} else {
		mapDelete(m, key)
	}
}

func pruneEmptySubmap(parent *yaml.Node, key string) {
	sub := derefAlias(mapGet(parent, key))
	if sub != nil && sub.Kind == yaml.MappingNode && len(sub.Content) == 0 {
		mapDelete(parent, key)
	}
}

func applyTlsExtras(entry *yaml.Node, p ProxyNodeConfigJson, sniKey string, withReality bool) {
	setOptStr(entry, sniKey, p.SNI)
	mapSetBool(entry, "skip-cert-verify", p.SkipCertVerify)
	if len(p.ALPN) > 0 {
		mapSetStrList(entry, "alpn", p.ALPN)
	} else {
		mapDelete(entry, "alpn")
	}
	setOptStr(entry, "client-fingerprint", p.ClientFingerprint)
	if withReality {
		if p.RealityPublicKey != "" || p.RealityShortID != "" || p.RealitySupportX25519MLKEM {
			ro := mapEnsureSubmap(entry, "reality-opts")
			setOptStr(ro, "public-key", p.RealityPublicKey)
			setOptStr(ro, "short-id", p.RealityShortID)
			if p.RealitySupportX25519MLKEM {
				mapSetBool(ro, "support-x25519mlkem768", true)
			} else {
				mapDelete(ro, "support-x25519mlkem768")
			}
			pruneEmptySubmap(entry, "reality-opts")
		} else if ro := derefAlias(mapGet(entry, "reality-opts")); ro != nil {
			mapDelete(ro, "public-key")
			mapDelete(ro, "short-id")
			mapDelete(ro, "support-x25519mlkem768")
			pruneEmptySubmap(entry, "reality-opts")
		}
	}
}

func applyTransportOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	net := strings.ToLower(strings.TrimSpace(p.Network))
	if net == "" {
		net = "tcp"
	}
	mapSetStr(entry, "network", net)

	if net == "ws" {
		if p.WSPath != "" || p.WSHost != "" || mapGet(entry, "ws-opts") != nil {
			ws := mapEnsureSubmap(entry, "ws-opts")
			setOptStr(ws, "path", p.WSPath)
			if p.WSHost != "" {
				hdr := mapEnsureSubmap(ws, "headers")
				mapDelete(hdr, "host")
				mapSetStr(hdr, "Host", p.WSHost)
			} else if hdr := derefAlias(mapGet(ws, "headers")); hdr != nil {
				mapDelete(hdr, "Host")
				mapDelete(hdr, "host")
				pruneEmptySubmap(ws, "headers")
			}
			pruneEmptySubmap(entry, "ws-opts")
		}
	}
	if net == "grpc" {
		if p.GRPCServiceName != "" || mapGet(entry, "grpc-opts") != nil {
			gr := mapEnsureSubmap(entry, "grpc-opts")
			setOptStr(gr, "grpc-service-name", p.GRPCServiceName)
			pruneEmptySubmap(entry, "grpc-opts")
		}
	}
	if net == "h2" {
		if p.H2Path != "" || p.H2Host != "" || mapGet(entry, "h2-opts") != nil {
			h2 := mapEnsureSubmap(entry, "h2-opts")
			setOptStr(h2, "path", p.H2Path)
			if p.H2Host != "" {
				mapSetStrList(h2, "host", []string{p.H2Host})
			} else {
				mapDelete(h2, "host")
			}
			pruneEmptySubmap(entry, "h2-opts")
		}
	}
	if net == "xhttp" {
		rs := p.XHTTPReuseSettings
		hasReuse := rs.MaxConcurrency != "" || rs.MaxConnections != "" || rs.CMaxReuseTimes != "" ||
			rs.HMaxRequestTimes != "" || rs.HMaxReusableSecs != "" || rs.HKeepAlivePeriod > 0
		hasXhttp := p.XHTTPPath != "" || p.XHTTPHost != "" || p.XHTTPMode != "" ||
			p.XHTTPNoGRPCHeader || p.XHTTPPaddingBytes != "" || hasReuse
		if hasXhttp || mapGet(entry, "xhttp-opts") != nil {
			xh := mapEnsureSubmap(entry, "xhttp-opts")
			setOptStr(xh, "path", p.XHTTPPath)
			setOptStr(xh, "host", p.XHTTPHost)
			setOptStr(xh, "mode", p.XHTTPMode)
			if p.XHTTPNoGRPCHeader {
				mapSetBool(xh, "no-grpc-header", true)
			} else {
				mapDelete(xh, "no-grpc-header")
			}
			setOptStr(xh, "x-padding-bytes", p.XHTTPPaddingBytes)
			if hasReuse || mapGet(xh, "reuse-settings") != nil {
				rsNode := mapEnsureSubmap(xh, "reuse-settings")
				setOptStr(rsNode, "max-concurrency", rs.MaxConcurrency)
				setOptStr(rsNode, "max-connections", rs.MaxConnections)
				setOptStr(rsNode, "c-max-reuse-times", rs.CMaxReuseTimes)
				setOptStr(rsNode, "h-max-request-times", rs.HMaxRequestTimes)
				setOptStr(rsNode, "h-max-reusable-secs", rs.HMaxReusableSecs)
				if rs.HKeepAlivePeriod > 0 {
					mapSetInt(rsNode, "h-keep-alive-period", rs.HKeepAlivePeriod)
				} else {
					mapDelete(rsNode, "h-keep-alive-period")
				}
				pruneEmptySubmap(xh, "reuse-settings")
			}
			pruneEmptySubmap(entry, "xhttp-opts")
		}
	}
}

func applyProxyNodeToYaml(entry *yaml.Node, p ProxyNodeConfigJson) {
	mapSetStr(entry, "name", p.Name)
	mapSetStr(entry, "type", p.Type)
	mapSetStr(entry, "server", p.Server)
	mapSetInt(entry, "port", p.Port)
	mapSetBool(entry, "udp", p.UDP)
	if p.TFO {
		mapSetBool(entry, "tfo", true)
	} else {
		mapDelete(entry, "tfo")
	}

	switch p.Type {
	case "vless":
		mapSetStr(entry, "uuid", p.UUID)
		mapSetBool(entry, "tls", p.TLS)
		setOptStr(entry, "flow", p.Flow)
		setOptStr(entry, "packet-encoding", p.PacketEncoding)
		applyTlsExtras(entry, p, "servername", true)
		applyTransportOpts(entry, p)
	case "vmess":
		mapSetStr(entry, "uuid", p.UUID)
		if mapGet(entry, "alterId") == nil {
			mapSetInt(entry, "alterId", 0)
		}
		mapSetStr(entry, "cipher", p.Cipher)
		mapSetBool(entry, "tls", p.TLS)
		applyTlsExtras(entry, p, "servername", true)
		applyTransportOpts(entry, p)
	case "trojan":
		mapSetStr(entry, "password", p.Password)
		applyTlsExtras(entry, p, "sni", false)
		applyTransportOpts(entry, p)
	case "hysteria2":
		mapSetStr(entry, "password", p.Password)
		applyTlsExtras(entry, p, "sni", false)
		setOptStr(entry, "obfs", p.Obfs)
		if p.Obfs != "" {
			setOptStr(entry, "obfs-password", p.ObfsPassword)
		} else {
			mapDelete(entry, "obfs-password")
		}
	case "ss":
		mapSetStr(entry, "cipher", p.Cipher)
		mapSetStr(entry, "password", p.Password)
		if p.Plugin != "" {
			mapSetStr(entry, "plugin", p.Plugin)
			if p.PluginOpts.Len() > 0 {
				mapSetOrderedStrMap(entry, "plugin-opts", p.PluginOpts)
			} else {
				mapDelete(entry, "plugin-opts")
			}
		} else {
			mapDelete(entry, "plugin")
			mapDelete(entry, "plugin-opts")
		}
	case "tuic":
		mapSetStr(entry, "uuid", p.UUID)
		mapSetStr(entry, "password", p.Password)
		applyTlsExtras(entry, p, "sni", false)
	case "wireguard":
		mapSetStr(entry, "private-key", p.PrivateKey)
		mapSetStr(entry, "public-key", p.PublicKey)
	case "sudoku":
		applySudokuOpts(entry, p.Sudoku)
	case "naive":
		applyNaiveOpts(entry, p)
	case "anytls":
		applyAnyTLSOpts(entry, p)
	case "mieru":
		applyMieruOpts(entry, p)
	case "snell":
		applySnellOpts(entry, p)
	case "ssh":
		applySshOpts(entry, p)
	case "shadowquic":
		applyShadowQuicOpts(entry, p)
	case "trusttunnel":
		applyTrustTunnelOpts(entry, p)
	case "masque":
		applyMasqueOpts(entry, p)
	default:
		setOptStr(entry, "username", p.Username)
		setOptStr(entry, "password", p.Password)
		if p.TLS {
			mapSetBool(entry, "tls", true)
		} else if mapGet(entry, "tls") != nil {
			mapSetBool(entry, "tls", false)
		}
	}
}
