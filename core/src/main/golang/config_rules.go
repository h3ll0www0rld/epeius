package main

import (
	"encoding/json"
	"fmt"
	"strings"
)

func SaveRules(configPath string, rulesJson string) error {
	var rules []string
	if err := json.Unmarshal([]byte(rulesJson), &rules); err != nil {
		return err
	}
	cleaned := make([]string, 0, len(rules))
	for _, r := range rules {
		trimmed := strings.TrimSpace(r)
		if trimmed != "" {
			cleaned = append(cleaned, trimmed)
		}
	}
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	mapSetStrList(root, "rules", cleaned)
	return saveYamlDocAtomic(configPath, doc)
}

func UpsertRuleProvider(configPath string, oldName string, providerJson string) error {
	var p RuleProviderConfigItem
	if err := json.Unmarshal([]byte(providerJson), &p); err != nil {
		return err
	}
	p.Name = strings.TrimSpace(p.Name)
	if p.Name == "" {
		return fmt.Errorf("empty rule provider name")
	}
	vehicle := strings.ToLower(strings.TrimSpace(p.VehicleType))
	if vehicle != "file" {
		vehicle = "http"
	}
	behavior := strings.ToLower(strings.TrimSpace(p.Behavior))
	if behavior != "ipcidr" && behavior != "classical" {
		behavior = "domain"
	}
	format := strings.ToLower(strings.TrimSpace(p.Format))
	if format != "yaml" && format != "text" {
		format = "mrs"
	}

	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	rp := mapEnsureSubmap(root, "rule-providers")
	if oldName != "" && oldName != p.Name {
		mapDelete(rp, oldName)
	}
	entry := mapEnsureSubmap(rp, p.Name)
	mapSetStr(entry, "type", vehicle)
	mapSetStr(entry, "behavior", behavior)
	mapSetStr(entry, "format", format)
	if vehicle == "http" {
		mapSetStr(entry, "url", strings.TrimSpace(p.URL))
		interval := p.Interval
		if interval <= 0 {
			interval = 86400
		}
		mapSetInt(entry, "interval", interval)
		setOptStr(entry, "proxy", strings.TrimSpace(p.Proxy))
	} else {
		mapDelete(entry, "url")
		mapDelete(entry, "interval")
		mapDelete(entry, "proxy")
	}
	path := strings.TrimSpace(p.Path)
	if path != "" {
		mapSetStr(entry, "path", path)
	} else {
		mapDelete(entry, "path")
	}
	return saveYamlDocAtomic(configPath, doc)
}

func DeleteRuleProvider(configPath string, name string) error {
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}
	rp := derefAlias(mapGet(root, "rule-providers"))
	if rp != nil {
		mapDelete(rp, name)
	}
	return saveYamlDocAtomic(configPath, doc)
}
