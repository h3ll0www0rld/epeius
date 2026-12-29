package main

import (
	"math"
	"strconv"
	"strings"

	"gopkg.in/yaml.v3"
)

func readSudokuOpts(item *yaml.Node) SudokuOptionsJson {
	serverKey := nodeStr(item, "server-key", "")
	isV2 := strings.TrimSpace(serverKey) != ""
	multiplex := nodeStr(item, "multiplex", "")
	if multiplex == "" {
		multiplex = nodeStr(item, "http-mask-multiplex", "")
	}
	s := SudokuOptionsJson{
		Key:                nodeStr(item, "key", ""),
		ServerKey:          serverKey,
		AEADMethod:         nodeStr(item, "aead-method", ""),
		PaddingRate:        strings.TrimSpace(nodeStr(item, "padding-rate", "")),
		TableType:          nodeStr(item, "table-type", ""),
		CustomTable:        nodeStr(item, "custom-table", ""),
		CustomTables:       nodeStrList(item, "custom-tables", []string{}),
		Multiplex:          multiplex,
		EnablePureDownlink: nodeBool(item, "enable-pure-downlink", false),
		UDPMode:            nodeStr(item, "udp-mode", ""),
		Conns:              nodeInt(item, "conns", 0),
	}
	if hm := derefAlias(mapGet(item, "httpmask")); hm != nil && hm.Kind == yaml.MappingNode {
		s.HTTPMask = SudokuHTTPMaskJson{
			Enable:   !nodeBool(hm, "disable", false),
			Mode:     nodeStr(hm, "mode", ""),
			TLS:      nodeBool(hm, "tls", false),
			Host:     nodeStr(hm, "host", ""),
			PathRoot: nodeStr(hm, "path-root", ""),
		}
		if s.Multiplex == "" {
			s.Multiplex = nodeStr(hm, "multiplex", "")
		}
	} else if isV2 {
		s.HTTPMask = SudokuHTTPMaskJson{Enable: false}
	} else {
		s.HTTPMask = SudokuHTTPMaskJson{
			Enable:   nodeBool(item, "http-mask", true),
			Mode:     nodeStr(item, "http-mask-mode", ""),
			TLS:      nodeBool(item, "http-mask-tls", false),
			Host:     nodeStr(item, "http-mask-host", ""),
			PathRoot: nodeStr(item, "path-root", ""),
		}
	}
	return s
}

func applySudokuOpts(entry *yaml.Node, s SudokuOptionsJson) {
	mapSetStr(entry, "key", s.Key)
	if pr := strings.TrimSpace(s.PaddingRate); pr != "" {
		if f, err := strconv.ParseFloat(pr, 64); err == nil && !math.IsNaN(f) && f >= 0 && f <= 1 {
			mapSetScalar(entry, "padding-rate", "!!float", strconv.FormatFloat(f, 'f', -1, 64))
		} else {
			mapDelete(entry, "padding-rate")
		}
	} else {
		mapDelete(entry, "padding-rate")
	}

	// Remove legacy flat HTTPMask aliases in favor of structured httpmask object.
	for _, legacy := range []string{
		"http-mask", "http-mask-mode", "http-mask-tls",
		"http-mask-host", "path-root", "http-mask-multiplex",
	} {
		mapDelete(entry, legacy)
	}

	serverKey := strings.TrimSpace(s.ServerKey)
	if serverKey != "" {
		// Sudoku v2 (tsudoku)
		mapSetStr(entry, "server-key", serverKey)
		for _, v1Only := range []string{
			"aead-method", "custom-table", "custom-tables",
			"multiplex", "enable-pure-downlink",
		} {
			mapDelete(entry, v1Only)
		}
		tt := strings.ToLower(strings.TrimSpace(s.TableType))
		if tt == "prefer_ascii" || tt == "prefer_entropy" {
			mapSetStr(entry, "table-type", tt)
		} else {
			mapDelete(entry, "table-type")
		}
		setOptStr(entry, "udp-mode", strings.ToLower(strings.TrimSpace(s.UDPMode)))
		if s.Conns > 0 {
			mapSetInt(entry, "conns", s.Conns)
		} else {
			mapDelete(entry, "conns")
		}
		if s.HTTPMask.Enable {
			hm := mapEnsureSubmap(entry, "httpmask")
			mapSetBool(hm, "disable", false)
			mapDelete(hm, "mode")
			mapDelete(hm, "path-root")
			mapDelete(hm, "multiplex")
			if s.HTTPMask.TLS {
				mapSetBool(hm, "tls", true)
			} else {
				mapDelete(hm, "tls")
			}
			setOptStr(hm, "host", strings.TrimSpace(s.HTTPMask.Host))
		} else if hm := derefAlias(mapGet(entry, "httpmask")); hm != nil {
			for _, k := range []string{"disable", "mode", "tls", "host", "path-root", "multiplex"} {
				mapDelete(hm, k)
			}
			if hm.Kind == yaml.MappingNode && len(hm.Content) == 0 {
				mapDelete(entry, "httpmask")
			} else {
				mapSetBool(hm, "disable", true)
			}
		}
		return
	}

	// Sudoku v1
	mapDelete(entry, "server-key")
	mapDelete(entry, "udp-mode")
	mapDelete(entry, "conns")
	setOptStr(entry, "aead-method", strings.TrimSpace(s.AEADMethod))
	setOptStr(entry, "table-type", strings.TrimSpace(s.TableType))
	setOptStr(entry, "custom-table", strings.TrimSpace(s.CustomTable))
	if len(s.CustomTables) > 0 {
		mapSetStrList(entry, "custom-tables", s.CustomTables)
	} else {
		mapDelete(entry, "custom-tables")
	}
	setOptStr(entry, "multiplex", strings.TrimSpace(s.Multiplex))
	if s.EnablePureDownlink {
		mapSetBool(entry, "enable-pure-downlink", true)
	} else {
		mapDelete(entry, "enable-pure-downlink")
	}
	if !s.HTTPMask.Enable {
		hm := mapEnsureSubmap(entry, "httpmask")
		mapSetBool(hm, "disable", true)
		for _, k := range []string{"mode", "tls", "host", "path-root", "multiplex"} {
			mapDelete(hm, k)
		}
		return
	}
	mode := strings.TrimSpace(s.HTTPMask.Mode)
	host := strings.TrimSpace(s.HTTPMask.Host)
	pathRoot := strings.TrimSpace(s.HTTPMask.PathRoot)
	hasSubopts := mode != "" || s.HTTPMask.TLS || host != "" || pathRoot != ""
	if hasSubopts || mapGet(entry, "httpmask") != nil {
		hm := mapEnsureSubmap(entry, "httpmask")
		mapSetBool(hm, "disable", false)
		setOptStr(hm, "mode", mode)
		if s.HTTPMask.TLS {
			mapSetBool(hm, "tls", true)
		} else {
			mapDelete(hm, "tls")
		}
		setOptStr(hm, "host", host)
		setOptStr(hm, "path-root", pathRoot)
		mapDelete(hm, "multiplex")
	}
}

func readNaiveOpts(item *yaml.Node) NaiveOptionsJson {
	n := NaiveOptionsJson{
		Protocol:            nodeStr(item, "protocol", ""),
		UDPOverTCP:          nodeBool(item, "udp-over-tcp", false),
		UDPOverTCPVersion:   nodeInt(item, "udp-over-tcp-version", 0),
		InsecureConcurrency: nodeInt(item, "insecure-concurrency", 0),
		ExtraHeaders:        nodeStr(item, "extra-headers", ""),
		IdleTimeout:         nodeInt(item, "idle-timeout", 0),
		TunnelTimeout:       nodeInt(item, "tunnel-timeout", 0),
		CA:                  nodeStr(item, "ca", ""),
	}
	if ech := derefAlias(mapGet(item, "ech-opts")); ech != nil && ech.Kind == yaml.MappingNode {
		n.ECH = EchOptionsJson{
			Enable:          nodeBool(ech, "enable", false),
			Config:          nodeStr(ech, "config", ""),
			QueryServerName: nodeStr(ech, "query-server-name", ""),
		}
	}
	return n
}

func applyNaiveOpts(entry *yaml.Node, p ProxyNodeConfigJson) {
	setOptStr(entry, "username", p.Username)
	setOptStr(entry, "password", p.Password)
	proto := strings.ToLower(strings.TrimSpace(p.Naive.Protocol))
	setOptStr(entry, "protocol", proto)
	if p.Naive.UDPOverTCP {
		mapSetBool(entry, "udp-over-tcp", true)
		if p.Naive.UDPOverTCPVersion == 1 || p.Naive.UDPOverTCPVersion == 2 {
			mapSetInt(entry, "udp-over-tcp-version", p.Naive.UDPOverTCPVersion)
		} else {
			mapDelete(entry, "udp-over-tcp-version")
		}
	} else {
		mapDelete(entry, "udp-over-tcp")
		mapDelete(entry, "udp-over-tcp-version")
	}
	if p.Naive.InsecureConcurrency > 0 {
		mapSetInt(entry, "insecure-concurrency", p.Naive.InsecureConcurrency)
	} else {
		mapDelete(entry, "insecure-concurrency")
	}
	setOptStr(entry, "extra-headers", p.Naive.ExtraHeaders)
	if p.Naive.IdleTimeout > 0 {
		mapSetInt(entry, "idle-timeout", p.Naive.IdleTimeout)
	} else {
		mapDelete(entry, "idle-timeout")
	}
	if p.Naive.TunnelTimeout > 0 {
		mapSetInt(entry, "tunnel-timeout", p.Naive.TunnelTimeout)
	} else {
		mapDelete(entry, "tunnel-timeout")
	}
	if proto == "http" {
		mapDelete(entry, "sni")
		mapDelete(entry, "ca")
		mapDelete(entry, "ech-opts")
		return
	}
	setOptStr(entry, "sni", p.SNI)
	setOptStr(entry, "ca", p.Naive.CA)
	if p.Naive.ECH.Enable {
		ech := mapEnsureSubmap(entry, "ech-opts")
		mapSetBool(ech, "enable", true)
		setOptStr(ech, "config", strings.TrimSpace(p.Naive.ECH.Config))
		setOptStr(ech, "query-server-name", strings.TrimSpace(p.Naive.ECH.QueryServerName))
	} else if ech := derefAlias(mapGet(entry, "ech-opts")); ech != nil {
		mapDelete(ech, "enable")
		mapDelete(ech, "config")
		mapDelete(ech, "query-server-name")
		pruneEmptySubmap(entry, "ech-opts")
	}
}
