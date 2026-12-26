//go:build android

package main

import (
	"encoding/json"
	"strings"
	"time"

	"github.com/metacubex/mihomo/tunnel"
)

func (c *coreController) ruleProvidersJson() string {
	c.configMu.Lock()
	cfgItems := ReadRuleProvidersFromConfig(c.configPath)
	c.configMu.Unlock()

	c.mu.Lock()
	running := c.running
	c.mu.Unlock()

	if !running {
		sig := c.configSignature()
		c.offlineMu.Lock()
		needSync := c.offlineConfigSig != sig || c.offlineGroups == nil
		c.offlineMu.Unlock()
		if needSync {
			_ = c.getOfflineGroups()
		}
	}

	c.offlineMu.Lock()
	offlineStats := make(map[string]offlineProviderStat, len(c.offlineRuleProviders))
	for k, v := range c.offlineRuleProviders {
		offlineStats[k] = v
	}
	c.offlineMu.Unlock()

	live := tunnel.RuleProviders()
	out := make([]ruleProviderItem, 0, len(cfgItems))
	for _, meta := range cfgItems {
		if running {
			if prov, ok := live[meta.Name]; ok && prov != nil {
				format, updatedAt := extractProviderMeta(prov)
				if format == "" {
					format = meta.Format
				}
				if format == "" {
					format = "yaml"
				}
				if updatedAt == "" {
					updatedAt = fileUpdatedAt("rules", meta.Path, meta.URL)
				}
				out = append(out, ruleProviderItem{
					Name:        meta.Name,
					Behavior:    strings.ToLower(prov.Behavior().String()),
					Format:      format,
					VehicleType: strings.ToLower(prov.VehicleType().String()),
					URL:         meta.URL,
					Path:        meta.Path,
					Interval:    meta.Interval,
					RuleCount:   prov.Count(),
					UpdatedAt:   updatedAt,
				})
				continue
			}
		}
		count := 0
		updatedAt := fileUpdatedAt("rules", meta.Path, meta.URL)
		if stat, ok := offlineStats[meta.Name]; ok {
			count = stat.count
			if stat.updatedAt != "" {
				updatedAt = stat.updatedAt
			}
		}
		out = append(out, ruleProviderItem{
			Name:        meta.Name,
			Behavior:    meta.Behavior,
			Format:      meta.Format,
			VehicleType: meta.VehicleType,
			URL:         meta.URL,
			Path:        meta.Path,
			Interval:    meta.Interval,
			RuleCount:   count,
			UpdatedAt:   updatedAt,
		})
	}
	b, _ := json.Marshal(out)
	return string(b)
}

func (c *coreController) updateRuleProvider(name string) string {
	c.mu.Lock()
	running := c.running
	c.mu.Unlock()

	if running {
		prov, ok := tunnel.RuleProviders()[name]
		if !ok {
			return "not found"
		}
		if err := prov.Update(); err != nil {
			return err.Error()
		}
		return ""
	}

	c.offlineUpdateMu.Lock()
	defer c.offlineUpdateMu.Unlock()

	cfg, err := c.parseOfflineConfig()
	if err != nil {
		return err.Error()
	}
	defer closeParsedProviders(cfg)

	prov, ok := cfg.RuleProviders[name]
	if !ok {
		return "not found"
	}
	if err := prov.Update(); err != nil {
		return err.Error()
	}
	_, updatedAt := extractProviderMeta(prov)
	if updatedAt == "" {
		updatedAt = formatProviderTime(time.Now())
	}
	c.offlineMu.Lock()
	c.offlineRuleProviders[name] = offlineProviderStat{count: prov.Count(), updatedAt: updatedAt}
	c.offlineMu.Unlock()
	return ""
}
