//go:build android

package main

import (
	"context"
	"encoding/json"
	"fmt"
	"strings"
	"sync"
	"time"

	"github.com/metacubex/mihomo/adapter/outboundgroup"
	"github.com/metacubex/mihomo/common/utils"
	"github.com/metacubex/mihomo/component/profile"
	"github.com/metacubex/mihomo/component/profile/cachefile"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/tunnel"
	"github.com/metacubex/mihomo/tunnel/statistic"
)

func collectGroupItems(allProxies map[string]C.Proxy, order []string, icons map[string]string) []groupItem {
	groups := make([]groupItem, 0)
	seen := map[string]bool{}
	appendGroup := func(name string, p C.Proxy) {
		if p == nil || seen[name] {
			return
		}
		g, ok := p.Adapter().(outboundgroup.ProxyGroup)
		if !ok {
			return
		}
		selected := g.Now()
		icon := g.Icon()
		children := g.Proxies()
		if icon == "" {
			icon = icons[name]
		}
		testURL := groupTestURL(p)
		nodes := make([]nodeItem, 0, len(children))
		for _, child := range children {
			nodes = append(nodes, nodeItem{
				Name:     child.Name(),
				Protocol: strings.ToLower(child.Type().String()),
				DelayMs:  lastDelay(child, testURL),
			})
		}
		groups = append(groups, groupItem{
			Name:     name,
			Type:     strings.ToLower(p.Type().String()),
			Selected: selected,
			Icon:     icon,
			Nodes:    nodes,
		})
		seen[name] = true
	}

	for _, name := range order {
		if p, ok := allProxies[name]; ok {
			appendGroup(name, p)
		}
	}
	for name, p := range allProxies {
		appendGroup(name, p)
	}
	return groups
}

func (c *coreController) proxyGroupsJson() string {
	c.mu.Lock()
	running := c.running
	c.mu.Unlock()

	var groups []groupItem
	if running {
		c.configMu.Lock()
		order, icons := ReadGroupIconOrder(c.configPath)
		c.configMu.Unlock()
		groups = collectGroupItems(tunnel.Proxies(), order, icons)
	} else {
		groups = c.getOfflineGroups()
	}

	b, _ := json.Marshal(groups)
	return string(b)
}

func (c *coreController) selectProxy(groupName, nodeName string) bool {
	c.mu.Lock()
	running := c.running
	c.mu.Unlock()

	if running {
		p, ok := tunnel.Proxies()[groupName]
		if !ok || p == nil {
			return false
		}
		sel, ok := p.Adapter().(outboundgroup.SelectAble)
		if !ok {
			return false
		}
		if sel.Set(nodeName) != nil {
			return false
		}
		cachefile.Cache().SetSelected(groupName, nodeName)
		return true
	}

	c.configMu.Lock()
	model, err := ReadConfigModel(c.configPath)
	c.configMu.Unlock()
	if err == nil && model != nil && model.Profile.StoreSelected {
		profile.StoreSelected.Store(true)
		cachefile.Cache().SetSelected(groupName, nodeName)
	}
	c.offlineMu.Lock()
	for i := range c.offlineGroups {
		if c.offlineGroups[i].Name == groupName {
			c.offlineGroups[i].Selected = nodeName
			break
		}
	}
	c.offlineMu.Unlock()
	return true
}

func findProxyByName(name string) C.Proxy {
	if p, ok := tunnel.Proxies()[name]; ok && p != nil {
		return p
	}
	for _, prov := range tunnel.Providers() {
		if prov.VehicleType().String() == "Compatible" {
			continue
		}
		for _, p := range prov.Proxies() {
			if p.Name() == name {
				return p
			}
		}
	}
	return nil
}

// lastDelay returns nil when the node was never tested against url, -1 when the last test failed.
func lastDelay(p C.Proxy, url string) *int {
	if state, ok := p.ExtraDelayHistories()[url]; !ok || len(state.History) == 0 {
		return nil
	}
	v := -1
	if d := p.LastDelayForTestUrl(url); d > 0 && d < 0xffff {
		v = int(d)
	}
	return &v
}

// groupTestURL returns the group's configured `url`, falling back to Mihomo's default test URL.
func groupTestURL(p C.Proxy) string {
	if p == nil {
		return defaultTestURL
	}
	b, err := json.Marshal(p.Adapter())
	if err != nil {
		return defaultTestURL
	}
	var meta struct {
		TestURL string `json:"testUrl"`
	}
	if json.Unmarshal(b, &meta) != nil || meta.TestURL == "" {
		return defaultTestURL
	}
	return meta.TestURL
}

// nodeTestURL resolves the test URL of the first group (in config order) containing the node.
func (c *coreController) nodeTestURL(nodeName string) string {
	all := tunnel.Proxies()
	c.configMu.Lock()
	order, _ := ReadGroupIconOrder(c.configPath)
	c.configMu.Unlock()
	for _, name := range order {
		p, ok := all[name]
		if !ok || p == nil {
			continue
		}
		g, ok := p.Adapter().(outboundgroup.ProxyGroup)
		if !ok {
			continue
		}
		for _, child := range g.Proxies() {
			if child.Name() == nodeName {
				return groupTestURL(p)
			}
		}
	}
	for _, prov := range tunnel.Providers() {
		if prov.VehicleType().String() == "Compatible" {
			continue
		}
		for _, child := range prov.Proxies() {
			if child.Name() == nodeName {
				if url := prov.HealthCheckURL(); url != "" {
					return url
				}
			}
		}
	}
	return defaultTestURL
}

func runConcurrentUrlTests(children []C.Proxy, testURL string) string {
	res := map[string]int{}
	var rMu sync.Mutex
	var wg sync.WaitGroup
	sem := make(chan struct{}, 8)
	expected, _ := utils.NewUnsignedRanges[uint16]("200-299")

	for _, child := range children {
		wg.Add(1)
		go func(node C.Proxy) {
			defer wg.Done()
			sem <- struct{}{}
			defer func() { <-sem }()
			ctx, cancel := context.WithTimeout(context.Background(), 6*time.Second)
			defer cancel()
			d, err := node.URLTest(ctx, testURL, expected)
			rMu.Lock()
			if err == nil && d > 0 {
				res[node.Name()] = int(d)
			} else {
				res[node.Name()] = -1
			}
			rMu.Unlock()
		}(child)
	}
	wg.Wait()
	b, _ := json.Marshal(res)
	return string(b)
}

func (c *coreController) testGroupDelayJson(groupName string) string {
	p, ok := tunnel.Proxies()[groupName]
	if !ok || p == nil {
		return "{}"
	}
	g, ok := p.Adapter().(outboundgroup.ProxyGroup)
	if !ok {
		return "{}"
	}
	return runConcurrentUrlTests(g.Proxies(), groupTestURL(p))
}

func (c *coreController) testNodeDelay(nodeName string) int {
	p := findProxyByName(nodeName)
	if p == nil {
		return -1
	}
	expected, _ := utils.NewUnsignedRanges[uint16]("200-299")
	ctx, cancel := context.WithTimeout(context.Background(), 6*time.Second)
	defer cancel()
	d, err := p.URLTest(ctx, c.nodeTestURL(nodeName), expected)
	if err != nil || d == 0 {
		return -1
	}
	return int(d)
}

func (c *coreController) rulesJson() string {
	c.configMu.Lock()
	cfgRules := ReadRulesFromConfig(c.configPath)
	c.configMu.Unlock()
	out := make([]ruleItem, 0, len(cfgRules))
	for _, r := range cfgRules {
		out = append(out, ruleItem{
			Index:     r.Index,
			Type:      r.Type,
			Payload:   r.Payload,
			Proxy:     r.Proxy,
			NoResolve: r.NoResolve,
			Raw:       r.Raw,
		})
	}
	b, _ := json.Marshal(out)
	return string(b)
}

func (c *coreController) connectionsJson() string {
	snap := statistic.DefaultManager.Snapshot()
	type connOut struct {
		ID            string   `json:"id"`
		Host          string   `json:"host"`
		DestinationIP string   `json:"destinationIp"`
		Port          int      `json:"port"`
		Network       string   `json:"network"`
		Rule          string   `json:"rule"`
		Chain         []string `json:"chain"`
		UploadBytes   int64    `json:"uploadBytes"`
		DownloadBytes int64    `json:"downloadBytes"`
		Process       string   `json:"process"`
		StartTime     string   `json:"startTime"`
	}
	out := make([]connOut, 0, len(snap.Connections))
	for _, info := range snap.Connections {
		host := ""
		dstIP := ""
		port := 0
		netName := "TCP"
		proc := ""
		if info.Metadata != nil {
			host = info.Metadata.Host
			if info.Metadata.DstIP.IsValid() {
				dstIP = info.Metadata.DstIP.String()
			}
			if host == "" {
				host = dstIP
			}
			port = int(info.Metadata.DstPort)
			netName = strings.ToUpper(info.Metadata.NetWork.String())
			proc = info.Metadata.Process
		}
		ruleStr := info.Rule
		if info.RulePayload != "" {
			ruleStr = fmt.Sprintf("%s(%s)", info.Rule, info.RulePayload)
		}
		out = append(out, connOut{
			ID:            info.UUID.String(),
			Host:          host,
			DestinationIP: dstIP,
			Port:          port,
			Network:       netName,
			Rule:          ruleStr,
			Chain:         info.Chain,
			UploadBytes:   info.UploadTotal.Load(),
			DownloadBytes: info.DownloadTotal.Load(),
			Process:       proc,
			StartTime:     info.Start.Local().Format("15:04:05"),
		})
	}
	b, _ := json.Marshal(out)
	return string(b)
}

func (c *coreController) closeConnection(id string) {
	if t := statistic.DefaultManager.Get(id); t != nil {
		_ = t.Close()
	}
}
