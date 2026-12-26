package main

import (
	"strconv"

	"gopkg.in/yaml.v3"
)

func readOptBool(m *yaml.Node, key string) *bool {
	v := derefAlias(mapGet(m, key))
	if v == nil || v.Kind != yaml.ScalarNode {
		return nil
	}
	b, err := strconv.ParseBool(v.Value)
	if err != nil {
		return nil
	}
	return &b
}

func setOptBool(m *yaml.Node, key string, val *bool) {
	if val != nil {
		mapSetBool(m, key, *val)
	} else {
		mapDelete(m, key)
	}
}

func readProxyProviderOverride(val *yaml.Node) ProxyProviderOverrideJson {
	ov := ProxyProviderOverrideJson{
		ProxyName:    []ProxyNameReplaceJson{},
		OverrideExpr: []string{},
	}
	sub := derefAlias(mapGet(val, "override"))
	if sub == nil || sub.Kind != yaml.MappingNode {
		return ov
	}
	ov.TFO = readOptBool(sub, "tfo")
	ov.UDP = readOptBool(sub, "udp")
	ov.UDPOverTCP = readOptBool(sub, "udp-over-tcp")
	ov.SkipCertVerify = readOptBool(sub, "skip-cert-verify")
	ov.NameCertVerify = nodeStr(sub, "name-cert-verify", "")
	ov.DialerProxy = nodeStr(sub, "dialer-proxy", "")
	ov.IPVersion = nodeStr(sub, "ip-version", "")
	ov.Up = nodeStr(sub, "up", "")
	ov.Down = nodeStr(sub, "down", "")
	ov.AdditionalPrefix = nodeStr(sub, "additional-prefix", "")
	ov.AdditionalSuffix = nodeStr(sub, "additional-suffix", "")
	ov.OverrideExpr = nodeStrList(sub, "override-expr", []string{})

	if pn := derefAlias(mapGet(sub, "proxy-name")); pn != nil && pn.Kind == yaml.SequenceNode {
		for _, elem := range pn.Content {
			elem = derefAlias(elem)
			if elem == nil || elem.Kind != yaml.MappingNode {
				continue
			}
			pattern := nodeStr(elem, "pattern", "")
			if pattern == "" {
				continue
			}
			ov.ProxyName = append(ov.ProxyName, ProxyNameReplaceJson{
				Pattern: pattern,
				Target:  nodeStr(elem, "target", ""),
			})
		}
	}
	return ov
}

func hasAnyOverrideField(ov ProxyProviderOverrideJson) bool {
	return ov.TFO != nil ||
		ov.UDP != nil ||
		ov.UDPOverTCP != nil ||
		ov.SkipCertVerify != nil ||
		ov.NameCertVerify != "" ||
		ov.DialerProxy != "" ||
		ov.IPVersion != "" ||
		ov.Up != "" ||
		ov.Down != "" ||
		ov.AdditionalPrefix != "" ||
		ov.AdditionalSuffix != "" ||
		len(ov.ProxyName) > 0 ||
		len(ov.OverrideExpr) > 0
}

func applyProxyProviderOverride(entry *yaml.Node, ov ProxyProviderOverrideJson) {
	if !hasAnyOverrideField(ov) && mapGet(entry, "override") == nil {
		return
	}
	sub := mapEnsureSubmap(entry, "override")
	setOptBool(sub, "tfo", ov.TFO)
	setOptBool(sub, "udp", ov.UDP)
	setOptBool(sub, "udp-over-tcp", ov.UDPOverTCP)
	setOptBool(sub, "skip-cert-verify", ov.SkipCertVerify)
	setOptStr(sub, "name-cert-verify", ov.NameCertVerify)
	setOptStr(sub, "dialer-proxy", ov.DialerProxy)
	setOptStr(sub, "ip-version", ov.IPVersion)
	setOptStr(sub, "up", ov.Up)
	setOptStr(sub, "down", ov.Down)
	setOptStr(sub, "additional-prefix", ov.AdditionalPrefix)
	setOptStr(sub, "additional-suffix", ov.AdditionalSuffix)

	if len(ov.ProxyName) > 0 {
		seq := &yaml.Node{Kind: yaml.SequenceNode, Tag: "!!seq"}
		for _, rule := range ov.ProxyName {
			if rule.Pattern == "" {
				continue
			}
			item := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
			mapSetStr(item, "pattern", rule.Pattern)
			mapSetStr(item, "target", rule.Target)
			seq.Content = append(seq.Content, item)
		}
		if len(seq.Content) > 0 {
			found := false
			for i := 0; i+1 < len(sub.Content); i += 2 {
				if sub.Content[i].Value == "proxy-name" {
					sub.Content[i+1] = seq
					found = true
					break
				}
			}
			if !found {
				sub.Content = append(sub.Content,
					&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: "proxy-name"},
					seq,
				)
			}
		} else {
			mapDelete(sub, "proxy-name")
		}
	} else {
		mapDelete(sub, "proxy-name")
	}

	if len(ov.OverrideExpr) > 0 {
		mapSetStrList(sub, "override-expr", ov.OverrideExpr)
	} else {
		mapDelete(sub, "override-expr")
	}

	pruneEmptySubmap(entry, "override")
}
