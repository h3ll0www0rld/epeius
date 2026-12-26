//go:build android

package main

import (
	"encoding/json"
	"os"
	"strings"
	"time"

	C "github.com/metacubex/mihomo/constant"
	P "github.com/metacubex/mihomo/constant/provider"
	"github.com/metacubex/mihomo/tunnel"
)

func collectProviderNodes(prov P.ProxyProvider) []nodeItem {
	if prov == nil {
		return []nodeItem{}
	}
	testURL := prov.HealthCheckURL()
	if testURL == "" {
		testURL = defaultTestURL
	}
	children := prov.Proxies()
	nodes := make([]nodeItem, 0, len(children))
	for _, child := range children {
		nodes = append(nodes, nodeItem{
			Name:     child.Name(),
			Protocol: strings.ToLower(child.Type().String()),
			DelayMs:  lastDelay(child, testURL),
		})
	}
	return nodes
}

func providerCacheFile(prefix, cfgPath, rawURL string) string {
	if cfgPath != "" {
		return C.Path.Resolve(cfgPath)
	}
	if rawURL != "" {
		return C.Path.GetPathByHash(prefix, rawURL)
	}
	return ""
}

func normalizeRuleFormat(raw string) string {
	switch strings.ToLower(strings.TrimSpace(raw)) {
	case "mrsrule", "mrs":
		return "mrs"
	case "yamlrule", "yaml":
		return "yaml"
	case "textrule", "text":
		return "text"
	default:
		return strings.ToLower(strings.TrimSpace(raw))
	}
}

func formatProviderTime(t time.Time) string {
	if t.IsZero() {
		return "--:--"
	}
	return t.Local().Format("15:04")
}

func extractProviderMeta(v any) (format string, updatedAt string) {
	b, err := json.Marshal(v)
	if err != nil {
		return "", ""
	}
	var meta struct {
		Format    string    `json:"format"`
		UpdatedAt time.Time `json:"updatedAt"`
	}
	if err := json.Unmarshal(b, &meta); err != nil {
		return "", ""
	}
	if meta.Format != "" {
		format = normalizeRuleFormat(meta.Format)
	}
	if !meta.UpdatedAt.IsZero() {
		updatedAt = meta.UpdatedAt.Local().Format("15:04")
	}
	return format, updatedAt
}

func fileUpdatedAt(prefix, path, rawURL string) string {
	resolved := providerCacheFile(prefix, path, rawURL)
	if resolved == "" {
		return "--:--"
	}
	info, err := os.Stat(resolved)
	if err != nil || info.IsDir() {
		return "--:--"
	}
	return info.ModTime().Local().Format("15:04")
}

func (c *coreController) proxyProvidersJson() string {
	c.configMu.Lock()
	model, _ := ReadConfigModel(c.configPath)
	c.configMu.Unlock()
	metaMap := map[string]ProxyProviderJson{}
	order := make([]string, 0)
	if model != nil {
		for _, p := range model.ProxyProviders {
			metaMap[p.Name] = p
			order = append(order, p.Name)
		}
	}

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
	offlineStats := make(map[string]offlineProviderStat, len(c.offlineProxyProviders))
	for k, v := range c.offlineProxyProviders {
		offlineStats[k] = v
	}
	c.offlineMu.Unlock()

	live := tunnel.Providers()
	out := make([]providerItem, 0, len(order))
	for _, name := range order {
		meta := metaMap[name]
		if running {
			if prov, ok := live[name]; ok && prov != nil && prov.VehicleType().String() != "Compatible" {
				_, updatedAt := extractProviderMeta(prov)
				if updatedAt == "" {
					updatedAt = fileUpdatedAt("proxies", meta.Path, meta.URL)
				}
				out = append(out, providerItem{
					Name:                name,
					VehicleType:         strings.ToLower(prov.VehicleType().String()),
					URL:                 meta.URL,
					Path:                meta.Path,
					Interval:            meta.Interval,
					HealthCheckEnable:   meta.HealthCheckEnable,
					HealthCheckURL:      meta.HealthCheckURL,
					HealthCheckInterval: meta.HealthCheckInterval,
					Filter:              meta.Filter,
					ExcludeFilter:       meta.ExcludeFilter,
					Override:            meta.Override,
					NodeCount:           prov.Count(),
					UpdatedAt:           updatedAt,
					Nodes:               collectProviderNodes(prov),
				})
				continue
			}
		}
		count := 0
		updatedAt := fileUpdatedAt("proxies", meta.Path, meta.URL)
		nodes := []nodeItem{}
		if stat, ok := offlineStats[name]; ok {
			count = stat.count
			if stat.updatedAt != "" {
				updatedAt = stat.updatedAt
			}
			if stat.nodes != nil {
				nodes = stat.nodes
			}
		}
		out = append(out, providerItem{
			Name:                name,
			VehicleType:         meta.VehicleType,
			URL:                 meta.URL,
			Path:                meta.Path,
			Interval:            meta.Interval,
			HealthCheckEnable:   meta.HealthCheckEnable,
			HealthCheckURL:      meta.HealthCheckURL,
			HealthCheckInterval: meta.HealthCheckInterval,
			Filter:              meta.Filter,
			ExcludeFilter:       meta.ExcludeFilter,
			Override:            meta.Override,
			NodeCount:           count,
			UpdatedAt:           updatedAt,
			Nodes:               nodes,
		})
	}
	b, _ := json.Marshal(out)
	return string(b)
}

func (c *coreController) updateProxyProvider(name string) string {
	c.mu.Lock()
	running := c.running
	c.mu.Unlock()

	if running {
		prov, ok := tunnel.Providers()[name]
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

	prov, ok := cfg.Providers[name]
	if !ok {
		return "not found"
	}
	if err := prov.Update(); err != nil {
		return err.Error()
	}
	metaMap := map[string]ProxyProviderJson{}
	c.configMu.Lock()
	model, mErr := ReadConfigModel(c.configPath)
	c.configMu.Unlock()
	if mErr == nil && model != nil {
		for _, p := range model.ProxyProviders {
			metaMap[p.Name] = p
		}
	}
	c.snapshotOfflineProxyState(cfg, metaMap, map[string]bool{name: true})
	return ""
}

func (c *coreController) testProxyProviderDelayJson(name string) string {
	prov, ok := tunnel.Providers()[name]
	if !ok || prov == nil {
		return "{}"
	}
	testURL := prov.HealthCheckURL()
	if testURL == "" {
		testURL = defaultTestURL
	}
	return runConcurrentUrlTests(prov.Proxies(), testURL)
}
