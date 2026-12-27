//go:build android

package main

import (
	"os"
	"strings"

	"github.com/metacubex/mihomo/adapter/outboundgroup"
	"github.com/metacubex/mihomo/component/profile"
	"github.com/metacubex/mihomo/component/profile/cachefile"
	"github.com/metacubex/mihomo/config"
	"github.com/metacubex/mihomo/hub/executor"
)

func (c *coreController) snapshotOfflineProxyState(
	cfg *config.Config,
	metaMap map[string]ProxyProviderJson,
	alreadyLoaded map[string]bool,
) {
	if cfg == nil {
		return
	}
	for name, prov := range cfg.Providers {
		if prov.VehicleType().String() == "Compatible" || alreadyLoaded[name] {
			continue
		}
		meta := metaMap[name]
		cachePath := providerCacheFile("proxies", meta.Path, meta.URL)
		if cachePath == "" {
			continue
		}
		if info, err := os.Stat(cachePath); err == nil && !info.IsDir() && info.Size() > 0 {
			_ = prov.Initial()
		}
	}
	if cfg.Profile != nil && cfg.Profile.StoreSelected {
		profile.StoreSelected.Store(true)
		selectedMap := cachefile.Cache().SelectedMap()
		if selectedMap != nil {
			for name, outbound := range cfg.Proxies {
				sel, ok := outbound.Adapter().(outboundgroup.SelectAble)
				if !ok {
					continue
				}
				if chosen, exists := selectedMap[name]; exists {
					sel.ForceSet(chosen)
				}
			}
		}
	}
	c.configMu.Lock()
	order, icons := ReadGroupIconOrder(c.configPath)
	c.configMu.Unlock()
	groups := collectGroupItems(cfg.Proxies, order, icons)
	sig := c.configSignature()

	c.offlineMu.Lock()
	c.offlineGroups = groups
	c.offlineConfigSig = sig
	for name, prov := range cfg.Providers {
		if prov.VehicleType().String() == "Compatible" {
			continue
		}
		if prov.Count() > 0 || alreadyLoaded[name] {
			meta := metaMap[name]
			_, updatedAt := extractProviderMeta(prov)
			if updatedAt == "" {
				updatedAt = fileUpdatedAt("proxies", meta.Path, meta.URL)
			}
			c.offlineProxyProviders[name] = offlineProviderStat{
				count:     prov.Count(),
				updatedAt: updatedAt,
				nodes:     collectProviderNodes(prov),
			}
		}
	}
	c.offlineMu.Unlock()
}

func (c *coreController) getOfflineGroups() []groupItem {
	sig := c.configSignature()
	c.offlineMu.Lock()
	if c.offlineConfigSig == sig && c.offlineGroups != nil {
		cp := make([]groupItem, len(c.offlineGroups))
		copy(cp, c.offlineGroups)
		c.offlineMu.Unlock()
		return cp
	}
	c.offlineMu.Unlock()

	c.offlineUpdateMu.Lock()
	defer c.offlineUpdateMu.Unlock()

	sig = c.configSignature()
	c.offlineMu.Lock()
	if c.offlineConfigSig == sig && c.offlineGroups != nil {
		cp := make([]groupItem, len(c.offlineGroups))
		copy(cp, c.offlineGroups)
		c.offlineMu.Unlock()
		return cp
	}
	c.offlineMu.Unlock()

	cfg, err := c.parseOfflineConfig()
	if err == nil {
		defer closeParsedProviders(cfg)
		metaMap := map[string]ProxyProviderJson{}
		c.configMu.Lock()
		model, mErr := ReadConfigModel(c.configPath)
		c.configMu.Unlock()
		if mErr == nil && model != nil {
			for _, p := range model.ProxyProviders {
				metaMap[p.Name] = p
			}
		}
		c.snapshotOfflineProxyState(cfg, metaMap, map[string]bool{})
		c.offlineMu.Lock()
		cp := make([]groupItem, len(c.offlineGroups))
		copy(cp, c.offlineGroups)
		c.offlineMu.Unlock()
		return cp
	}

	out := make([]groupItem, 0)
	c.configMu.Lock()
	model, mErr := ReadConfigModel(c.configPath)
	c.configMu.Unlock()
	if mErr == nil && model != nil {
		for _, g := range model.ProxyGroups {
			nodes := make([]nodeItem, 0, len(g.Proxies))
			for _, n := range g.Proxies {
				nodes = append(nodes, nodeItem{Name: n})
			}
			selected := g.DefaultSelected
			if selected == "" && len(g.Proxies) > 0 {
				selected = g.Proxies[0]
			}
			out = append(out, groupItem{
				Name:     g.Name,
				Type:     strings.ToLower(g.Type),
				Selected: selected,
				Icon:     g.Icon,
				Nodes:    nodes,
			})
		}
	}
	return out
}

func closeParsedProviders(cfg *config.Config) {
	if cfg == nil {
		return
	}
	type closer interface{ Close() error }
	for _, p := range cfg.Providers {
		if cl, ok := p.(closer); ok {
			_ = cl.Close()
		}
	}
	for _, p := range cfg.RuleProviders {
		if cl, ok := p.(closer); ok {
			_ = cl.Close()
		}
	}
}

func (c *coreController) parseOfflineConfig() (*config.Config, error) {
	c.configMu.Lock()
	raw, err := os.ReadFile(c.configPath)
	c.configMu.Unlock()
	if err != nil {
		return nil, err
	}
	offlineRaw, err := BuildAndroidOfflineYaml(raw)
	if err != nil {
		return nil, err
	}
	cfg, err := executor.ParseWithBytes(offlineRaw)
	if err != nil {
		return nil, err
	}
	c.setLogLevel(cfg.General.LogLevel.String())
	return cfg, nil
}
