package main

import (
	"encoding/json"
	"fmt"

	"gopkg.in/yaml.v3"
)

func proxyNodeToYaml(p ProxyNodeConfigJson) *yaml.Node {
	n := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
	mapSetStr(n, "name", p.Name)
	mapSetStr(n, "type", p.Type)
	mapSetStr(n, "server", p.Server)
	mapSetInt(n, "port", p.Port)
	mapSetBool(n, "udp", p.UDP)
	switch p.Type {
	case "vless":
		mapSetStr(n, "uuid", p.UUID)
		mapSetBool(n, "tls", p.TLS)
		if p.SNI != "" {
			mapSetStr(n, "servername", p.SNI)
		}
		if p.Flow != "" {
			mapSetStr(n, "flow", p.Flow)
		}
		mapSetBool(n, "skip-cert-verify", p.SkipCertVerify)
		mapSetStr(n, "network", p.Network)
	case "vmess":
		mapSetStr(n, "uuid", p.UUID)
		mapSetInt(n, "alterId", 0)
		mapSetStr(n, "cipher", p.Cipher)
		mapSetBool(n, "tls", p.TLS)
		if p.SNI != "" {
			mapSetStr(n, "servername", p.SNI)
		}
		mapSetBool(n, "skip-cert-verify", p.SkipCertVerify)
		mapSetStr(n, "network", p.Network)
	case "trojan", "hysteria2":
		mapSetStr(n, "password", p.Password)
		if p.SNI != "" {
			mapSetStr(n, "sni", p.SNI)
		}
		mapSetBool(n, "skip-cert-verify", p.SkipCertVerify)
	case "ss":
		mapSetStr(n, "cipher", p.Cipher)
		mapSetStr(n, "password", p.Password)
	case "tuic":
		mapSetStr(n, "uuid", p.UUID)
		mapSetStr(n, "password", p.Password)
		if p.SNI != "" {
			mapSetStr(n, "sni", p.SNI)
		}
		mapSetBool(n, "skip-cert-verify", p.SkipCertVerify)
	case "wireguard":
		mapSetStr(n, "private-key", p.PrivateKey)
		mapSetStr(n, "public-key", p.PublicKey)
	default:
		if p.Username != "" {
			mapSetStr(n, "username", p.Username)
		}
		if p.Password != "" {
			mapSetStr(n, "password", p.Password)
		}
		if p.TLS {
			mapSetBool(n, "tls", true)
		}
	}
	return n
}

func UpsertProxy(configPath string, oldName string, proxyJson string) error {
	var p ProxyNodeConfigJson
	if err := json.Unmarshal([]byte(proxyJson), &p); err != nil {
		return err
	}
	if p.Name == "" {
		return fmt.Errorf("empty proxy name")
	}
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}

	var seq *yaml.Node
	for i := 0; i+1 < len(root.Content); i += 2 {
		if root.Content[i].Value == "proxies" {
			seq = derefAlias(root.Content[i+1])
			break
		}
	}
	if seq == nil || seq.Kind != yaml.SequenceNode {
		seq = &yaml.Node{Kind: yaml.SequenceNode, Tag: "!!seq"}
		root.Content = append(root.Content,
			&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: "proxies"},
			seq,
		)
	}

	matchName := p.Name
	if oldName != "" {
		matchName = oldName
	}
	newNode := proxyNodeToYaml(p)
	replaced := false
	for idx, elem := range seq.Content {
		if nodeStr(elem, "name", "") == matchName {
			seq.Content[idx] = newNode
			replaced = true
			break
		}
	}
	if !replaced {
		seq.Content = append(seq.Content, newNode)
	}
	return saveYamlDocAtomic(configPath, doc)
}

func DeleteProxy(configPath string, name string) error {
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	seq := derefAlias(mapGet(root, "proxies"))
	if seq == nil || seq.Kind != yaml.SequenceNode {
		return nil
	}
	filtered := make([]*yaml.Node, 0, len(seq.Content))
	for _, elem := range seq.Content {
		if nodeStr(elem, "name", "") != name {
			filtered = append(filtered, elem)
		}
	}
	seq.Content = filtered
	return saveYamlDocAtomic(configPath, doc)
}

func UpsertProxyProvider(configPath string, oldName string, providerJson string) error {
	var p ProxyProviderJson
	if err := json.Unmarshal([]byte(providerJson), &p); err != nil {
		return err
	}
	if p.Name == "" {
		return fmt.Errorf("empty provider name")
	}
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	pp := mapEnsureSubmap(root, "proxy-providers")
	if oldName != "" && oldName != p.Name {
		mapDelete(pp, oldName)
	}
	entry := mapEnsureSubmap(pp, p.Name)
	mapSetStr(entry, "type", p.VehicleType)
	if p.VehicleType == "http" {
		mapSetStr(entry, "url", p.URL)
		mapSetInt(entry, "interval", p.Interval)
	} else {
		mapDelete(entry, "url")
		mapDelete(entry, "interval")
	}
	mapSetStr(entry, "path", p.Path)
	if p.Filter != "" {
		mapSetStr(entry, "filter", p.Filter)
	} else {
		mapDelete(entry, "filter")
	}
	if p.ExcludeFilter != "" {
		mapSetStr(entry, "exclude-filter", p.ExcludeFilter)
	} else {
		mapDelete(entry, "exclude-filter")
	}
	hc := mapEnsureSubmap(entry, "health-check")
	mapSetBool(hc, "enable", p.HealthCheckEnable)
	mapSetStr(hc, "url", p.HealthCheckURL)
	mapSetInt(hc, "interval", p.HealthCheckInterval)

	return saveYamlDocAtomic(configPath, doc)
}

func DeleteProxyProvider(configPath string, name string) error {
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	pp := mapGet(root, "proxy-providers")
	if pp != nil {
		mapDelete(pp, name)
	}
	return saveYamlDocAtomic(configPath, doc)
}

func UpsertProxyGroup(configPath string, oldName string, groupJson string) error {
	var g ProxyGroupConfigJson
	if err := json.Unmarshal([]byte(groupJson), &g); err != nil {
		return err
	}
	if g.Name == "" {
		return fmt.Errorf("empty proxy group name")
	}
	if g.Type == "" {
		return fmt.Errorf("empty proxy group type")
	}
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}

	var seq *yaml.Node
	for i := 0; i+1 < len(root.Content); i += 2 {
		if root.Content[i].Value == "proxy-groups" {
			seq = derefAlias(root.Content[i+1])
			break
		}
	}
	if seq == nil || seq.Kind != yaml.SequenceNode {
		seq = &yaml.Node{Kind: yaml.SequenceNode, Tag: "!!seq"}
		root.Content = append(root.Content,
			&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: "proxy-groups"},
			seq,
		)
	}

	matchName := g.Name
	if oldName != "" {
		matchName = oldName
	}
	var entry *yaml.Node
	for _, elem := range seq.Content {
		elem = derefAlias(elem)
		if elem != nil && elem.Kind == yaml.MappingNode && nodeStr(elem, "name", "") == matchName {
			entry = elem
			break
		}
	}
	if entry == nil {
		entry = &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
		seq.Content = append(seq.Content, entry)
	}

	setOptionalStr := func(key, val string) {
		if val != "" {
			mapSetStr(entry, key, val)
		} else {
			mapDelete(entry, key)
		}
	}
	setOptionalBool := func(key string, val bool) {
		if val {
			mapSetBool(entry, key, true)
		} else {
			mapDelete(entry, key)
		}
	}
	setOptionalInt := func(key string, val int) {
		if val > 0 {
			mapSetInt(entry, key, val)
		} else {
			mapDelete(entry, key)
		}
	}

	mapSetStr(entry, "name", g.Name)
	mapSetStr(entry, "type", g.Type)
	if len(g.Proxies) > 0 {
		mapSetStrList(entry, "proxies", g.Proxies)
	} else {
		mapDelete(entry, "proxies")
	}
	if len(g.Use) > 0 {
		mapSetStrList(entry, "use", g.Use)
	} else {
		mapDelete(entry, "use")
	}

	setOptionalStr("icon", g.Icon)
	setOptionalStr("empty-fallback", g.EmptyFallback)
	setOptionalStr("filter", g.Filter)
	setOptionalStr("exclude-filter", g.ExcludeFilter)
	setOptionalStr("exclude-type", g.ExcludeType)
	setOptionalStr("expected-status", g.ExpectedStatus)
	setOptionalStr("url", g.URL)

	setOptionalBool("hidden", g.Hidden)
	setOptionalBool("disable-udp", g.DisableUDP)
	setOptionalBool("include-all", g.IncludeAll)
	setOptionalBool("include-all-proxies", g.IncludeAllProxies)
	setOptionalBool("include-all-providers", g.IncludeAllProviders)

	if g.Type == "select" {
		setOptionalStr("default-selected", g.DefaultSelected)
		mapDelete(entry, "tolerance")
		mapDelete(entry, "strategy")
		mapDelete(entry, "hash-key")
		mapDelete(entry, "interval")
		mapDelete(entry, "timeout")
		mapDelete(entry, "max-failed-times")
		mapDelete(entry, "lazy")
	} else {
		setOptionalInt("interval", g.Interval)
		setOptionalInt("timeout", g.Timeout)
		setOptionalInt("max-failed-times", g.MaxFailedTimes)
		if !g.Lazy {
			mapSetBool(entry, "lazy", false)
		} else if mapGet(entry, "lazy") != nil {
			mapSetBool(entry, "lazy", true)
		} else {
			mapDelete(entry, "lazy")
		}
		mapDelete(entry, "default-selected")
		switch g.Type {
		case "url-test":
			setOptionalInt("tolerance", g.Tolerance)
			mapDelete(entry, "strategy")
			mapDelete(entry, "hash-key")
		case "load-balance":
			setOptionalStr("strategy", g.Strategy)
			setOptionalStr("hash-key", g.HashKey)
			mapDelete(entry, "tolerance")
		default: // fallback
			mapDelete(entry, "tolerance")
			mapDelete(entry, "strategy")
			mapDelete(entry, "hash-key")
		}
	}

	return saveYamlDocAtomic(configPath, doc)
}

func DeleteProxyGroup(configPath string, name string) error {
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	seq := derefAlias(mapGet(root, "proxy-groups"))
	if seq == nil || seq.Kind != yaml.SequenceNode {
		return nil
	}
	filtered := make([]*yaml.Node, 0, len(seq.Content))
	for _, elem := range seq.Content {
		if nodeStr(elem, "name", "") != name {
			filtered = append(filtered, elem)
		}
	}
	seq.Content = filtered
	return saveYamlDocAtomic(configPath, doc)
}
