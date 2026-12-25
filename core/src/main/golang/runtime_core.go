//go:build android

package main

import (
	"encoding/json"
	"fmt"
	"os"
	"strings"
	"sync"
	"syscall"
	"time"

	"github.com/metacubex/mihomo/common/observable"
	"github.com/metacubex/mihomo/component/dialer"
	mihomoHttp "github.com/metacubex/mihomo/component/http"
	"github.com/metacubex/mihomo/component/iface"
	"github.com/metacubex/mihomo/component/process"
	"github.com/metacubex/mihomo/component/resolver"
	C "github.com/metacubex/mihomo/constant"
	mihomoDns "github.com/metacubex/mihomo/dns"
	"github.com/metacubex/mihomo/hub/executor"
	"github.com/metacubex/mihomo/listener"
	LC "github.com/metacubex/mihomo/listener/config"
	"github.com/metacubex/mihomo/log"
	"github.com/metacubex/mihomo/tunnel"
	"github.com/metacubex/mihomo/tunnel/statistic"
)

type coreController struct {
	mu           sync.Mutex
	homeDir      string
	configPath   string
	running      bool
	startedAt    time.Time
	protectFn    func(fd int) bool
	resolvePkgFn func(proto int, srcIP string, srcPort int, dstIP string, dstPort int) string
	logFn        func(level, payload string)

	offlineUpdateMu       sync.Mutex
	offlineMu             sync.Mutex
	offlineGroups         []groupItem
	offlineConfigSig      string
	offlineProxyProviders map[string]offlineProviderStat
	offlineRuleProviders  map[string]offlineProviderStat

	logSub    observable.Subscription[log.Event]
	logMu     sync.Mutex
	logLevel  string
	logs      []logEntryItem
	nextLogID int64
}

var core = &coreController{
	offlineProxyProviders: map[string]offlineProviderStat{},
	offlineRuleProviders:  map[string]offlineProviderStat{},
	logLevel:              "info",
}

const defaultTestURL = "https://www.gstatic.com/generate_204"

func (c *coreController) init(
	homeDir, configPath string,
	protectFn func(int) bool,
	resolvePkgFn func(int, string, int, string, int) string,
	logFn func(string, string),
) {
	c.mu.Lock()
	defer c.mu.Unlock()

	c.homeDir = homeDir
	c.configPath = configPath
	c.protectFn = protectFn
	c.resolvePkgFn = resolvePkgFn
	c.logFn = logFn

	syncLocalTimeZone()
	C.SetHomeDir(homeDir)
	C.SetConfig(configPath)
	if mihomoHttp.UA() == "" {
		mihomoHttp.SetUA("clash.meta")
	}

	dialer.DefaultSocketHook = func(network, address string, conn syscall.RawConn) error {
		if c.protectFn == nil {
			return nil
		}
		var controlErr error
		err := conn.Control(func(fd uintptr) {
			if !c.protectFn(int(fd)) {
				controlErr = fmt.Errorf("protect fd %d failed", fd)
			}
		})
		if err != nil {
			return err
		}
		return controlErr
	}

	process.DefaultPackageNameResolver = func(metadata *C.Metadata) (string, error) {
		if c.resolvePkgFn == nil || metadata == nil {
			return "", process.ErrNotFound
		}
		proto := 6
		if metadata.NetWork == C.UDP {
			proto = 17
		}
		srcIP := ""
		if metadata.SrcIP.IsValid() {
			srcIP = metadata.SrcIP.String()
		}
		dstIP := ""
		if metadata.DstIP.IsValid() {
			dstIP = metadata.DstIP.String()
		}
		pkg := c.resolvePkgFn(proto, srcIP, int(metadata.SrcPort), dstIP, int(metadata.DstPort))
		if pkg == "" {
			return "", process.ErrNotFound
		}
		return pkg, nil
	}

	c.syncLogLevelFromConfig()
	if c.logSub == nil {
		c.logSub = log.Subscribe()
		go c.consumeLogs(c.logSub)
	}
}

func (c *coreController) setLogLevel(raw string) {
	lvl := normalizeLogLevel(raw)
	if ml, ok := log.LogLevelMapping[lvl]; ok {
		log.SetLevel(ml)
	}
	c.logMu.Lock()
	c.logLevel = lvl
	c.logs = filterLogEntries(c.logs, lvl)
	c.logMu.Unlock()
}

func (c *coreController) syncLogLevelFromConfig() {
	if c.configPath == "" {
		return
	}
	if m, err := ReadConfigModel(c.configPath); err == nil && m != nil {
		c.setLogLevel(m.General.LogLevel)
	}
}

func (c *coreController) consumeLogs(sub observable.Subscription[log.Event]) {
	for ev := range sub {
		levelStr := strings.ToUpper(ev.LogLevel.String())
		c.logMu.Lock()
		if !shouldRecordLog(levelStr, c.logLevel) {
			c.logMu.Unlock()
			continue
		}
		entry := logEntryItem{
			Timestamp: time.Now().Local().Format("15:04:05"),
			Level:     levelStr,
			Payload:   ev.Payload,
		}
		c.nextLogID++
		entry.ID = c.nextLogID
		c.logs = append(c.logs, entry)
		if len(c.logs) > 500 {
			c.logs = c.logs[len(c.logs)-500:]
		}
		fn := c.logFn
		c.logMu.Unlock()
		if fn != nil {
			fn(entry.Level, entry.Payload)
		}
	}
}

func (c *coreController) configSignature() string {
	if c.configPath == "" {
		return ""
	}
	info, err := os.Stat(c.configPath)
	if err != nil {
		return ""
	}
	return fmt.Sprintf("%d:%d", info.ModTime().UnixNano(), info.Size())
}

func (c *coreController) invalidateOfflineCache() {
	c.offlineMu.Lock()
	c.offlineGroups = nil
	c.offlineConfigSig = ""
	clear(c.offlineProxyProviders)
	clear(c.offlineRuleProviders)
	c.offlineMu.Unlock()
}

func (c *coreController) updateSystemDns(serversCsv string) {
	parts := strings.Split(serversCsv, ",")
	addrs := make([]string, 0, len(parts))
	for _, p := range parts {
		s := strings.TrimSpace(p)
		if s != "" {
			addrs = append(addrs, s)
		}
	}
	mihomoDns.UpdateSystemDNS(addrs)
	iface.FlushCache()
	resolver.ResetConnection()
}

func (c *coreController) startOrReload(tunFd int, isReload bool) string {
	c.mu.Lock()
	defer c.mu.Unlock()

	closeUnusedFd := func() {
		if tunFd > 0 {
			_ = syscall.Close(tunFd)
		}
	}

	if c.configPath == "" {
		closeUnusedFd()
		return "config path empty"
	}
	syncLocalTimeZone()
	raw, err := os.ReadFile(c.configPath)
	if err != nil {
		closeUnusedFd()
		return err.Error()
	}
	runtimeRaw, err := BuildAndroidRuntimeYaml(raw, tunFd)
	if err != nil {
		closeUnusedFd()
		return err.Error()
	}
	cfg, err := executor.ParseWithBytes(runtimeRaw)
	if err != nil {
		closeUnusedFd()
		return err.Error()
	}
	executor.ApplyConfig(cfg, true)
	c.setLogLevel(cfg.General.LogLevel.String())
	c.invalidateOfflineCache()
	if !c.running || !isReload {
		c.startedAt = time.Now()
	}
	c.running = true
	return ""
}

func (c *coreController) stop() {
	c.mu.Lock()
	defer c.mu.Unlock()

	c.closeAllConnectionsLocked()
	executor.Shutdown()
	listener.LastTunConf = LC.Tun{}
	c.running = false
	c.invalidateOfflineCache()
}

func (c *coreController) closeAllConnectionsLocked() {
	snap := statistic.DefaultManager.Snapshot()
	for _, info := range snap.Connections {
		if t := statistic.DefaultManager.Get(info.UUID.String()); t != nil {
			_ = t.Close()
		}
	}
}

func (c *coreController) snapshotJson() string {
	c.mu.Lock()
	running := c.running
	started := c.startedAt
	c.mu.Unlock()

	up, down := statistic.DefaultManager.Now()
	totalUp, totalDown := statistic.DefaultManager.Total()
	mem := statistic.DefaultManager.Memory()
	snap := statistic.DefaultManager.Snapshot()
	var uptime int64
	if running && !started.IsZero() {
		uptime = int64(time.Since(started).Seconds())
	}
	res := snapshotResponse{
		Running:           running,
		UptimeSeconds:     uptime,
		Mode:              tunnel.Mode().String(),
		UpSpeedBps:        up,
		DownSpeedBps:      down,
		TotalUpBytes:      totalUp,
		TotalDownBytes:    totalDown,
		MemoryBytes:       mem,
		ActiveConnections: len(snap.Connections),
	}
	b, _ := json.Marshal(res)
	return string(b)
}

func (c *coreController) logsJson() string {
	c.logMu.Lock()
	defer c.logMu.Unlock()
	b, _ := json.Marshal(c.logs)
	return string(b)
}

func (c *coreController) clearLogs() {
	c.logMu.Lock()
	c.logs = nil
	c.logMu.Unlock()
}

func (c *coreController) setMode(mode string) bool {
	if m, ok := tunnel.ModeMapping[strings.ToLower(mode)]; ok {
		tunnel.SetMode(m)
		if c.configPath != "" {
			_ = PatchMode(c.configPath, strings.ToLower(mode))
		}
		return true
	}
	return false
}

func validateConfigBytes(raw []byte) string {
	if _, err := executor.ParseWithBytes(raw); err != nil {
		return err.Error()
	}
	return ""
}
