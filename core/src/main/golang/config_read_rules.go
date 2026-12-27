package main

import (
	"strings"

	"gopkg.in/yaml.v3"
)

func splitRuleParts(raw string) []string {
	var parts []string
	var cur strings.Builder
	depth := 0
	for i := 0; i < len(raw); i++ {
		ch := raw[i]
		switch ch {
		case '(':
			depth++
			cur.WriteByte(ch)
		case ')':
			if depth > 0 {
				depth--
			}
			cur.WriteByte(ch)
		case ',':
			if depth == 0 {
				parts = append(parts, strings.TrimSpace(cur.String()))
				cur.Reset()
			} else {
				cur.WriteByte(ch)
			}
		default:
			cur.WriteByte(ch)
		}
	}
	parts = append(parts, strings.TrimSpace(cur.String()))
	return parts
}

func parseRuleString(index int, raw string) (RuleConfigItem, bool) {
	trimmed := strings.TrimSpace(raw)
	if trimmed == "" {
		return RuleConfigItem{}, false
	}
	parts := splitRuleParts(trimmed)
	if len(parts) < 2 {
		return RuleConfigItem{}, false
	}
	ruleType := parts[0]
	if strings.EqualFold(ruleType, "MATCH") {
		return RuleConfigItem{
			Index:   index,
			Type:    strings.ToUpper(ruleType),
			Payload: "",
			Proxy:   parts[1],
			Raw:     trimmed,
		}, true
	}
	if len(parts) < 3 {
		return RuleConfigItem{}, false
	}
	noResolve := false
	for _, opt := range parts[3:] {
		if strings.EqualFold(strings.TrimSpace(opt), "no-resolve") {
			noResolve = true
			break
		}
	}
	return RuleConfigItem{
		Index:     index,
		Type:      strings.ToUpper(ruleType),
		Payload:   parts[1],
		Proxy:     parts[2],
		NoResolve: noResolve,
		Raw:       trimmed,
	}, true
}

func ReadRulesFromConfig(configPath string) []RuleConfigItem {
	_, root, err := loadYamlRoot(configPath)
	if err != nil {
		return []RuleConfigItem{}
	}
	rulesNode := derefAlias(mapGet(root, "rules"))
	if rulesNode == nil || rulesNode.Kind != yaml.SequenceNode {
		return []RuleConfigItem{}
	}
	out := make([]RuleConfigItem, 0, len(rulesNode.Content))
	for _, item := range rulesNode.Content {
		item = derefAlias(item)
		if item == nil || item.Kind != yaml.ScalarNode {
			continue
		}
		if r, ok := parseRuleString(len(out), item.Value); ok {
			out = append(out, r)
		}
	}
	return out
}

func ReadRuleProvidersFromConfig(configPath string) []RuleProviderConfigItem {
	_, root, err := loadYamlRoot(configPath)
	if err != nil {
		return []RuleProviderConfigItem{}
	}
	rpNode := derefAlias(mapGet(root, "rule-providers"))
	if rpNode == nil || rpNode.Kind != yaml.MappingNode {
		return []RuleProviderConfigItem{}
	}
	out := make([]RuleProviderConfigItem, 0, len(rpNode.Content)/2)
	for i := 0; i+1 < len(rpNode.Content); i += 2 {
		name := rpNode.Content[i].Value
		val := derefAlias(rpNode.Content[i+1])
		if name == "" || val == nil || val.Kind != yaml.MappingNode {
			continue
		}
		format := strings.ToLower(nodeStr(val, "format", "yaml"))
		out = append(out, RuleProviderConfigItem{
			Name:        name,
			Behavior:    strings.ToLower(nodeStr(val, "behavior", "domain")),
			Format:      format,
			VehicleType: strings.ToLower(nodeStr(val, "type", "http")),
			URL:         nodeStr(val, "url", ""),
			Path:        nodeStr(val, "path", ""),
			Proxy:       nodeStr(val, "proxy", ""),
			Interval:    nodeInt(val, "interval", 86400),
		})
	}
	return out
}
