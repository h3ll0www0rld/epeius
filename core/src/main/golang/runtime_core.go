//go:build android

package main

import (
	"encoding/json"
	"fmt"
	"os"
	"strings"
	"sync"
	"sync/atomic"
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

// Lock hierarchy: mu -> configMu -> logMu / offlineMu. Never acquire mu while holding configMu.
type coreController struct {
	mu           sync.Mutex
	configMu     sync.Mutex
	homeDir      string
	configPath   string
	running       atomic.Bool
	startedAtUnix atomic.Int64
	protectFn    func(fd int) bool
	resolvePkgFn func(proto int, srcIP string, srcPort int, dstIP string, dstPort int) string

	offlineUpdateMu       sync.Mutex
	offlineMu             sync.Mutex
	offlineGroups         []groupItem
	offlineConfigSig      string
	offlineProxyProviders map[string]offlineProviderStat
	offlineRuleProviders  map[string]offlineProviderStat

	logSub    observable.Subscription[log.Event]
	logMu     sync.Mutex
	logLevel  string
	logEpoch  int64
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
) {
	c.mu.Lock()
	defer c.mu.Unlock()

	c.homeDir = homeDir
	c.configPath = configPath
	c.protectFn = protectFn
	c.resolvePkgFn = resolvePkgFn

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
	prevLen := len(c.logs)
	c.logs = filterLogEntries(c.logs, lvl)
	if len(c.logs) < prevLen {
		c.logEpoch++
	}
	c.logMu.Unlock()
}

func (c *coreController) syncLogLevelFromConfig() {
	if c.configPath == "" {
		return
	}
	c.configMu.Lock()
	m, err := ReadConfigModel(c.configPath)
	c.configMu.Unlock()
	if err == nil && m != nil {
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
		c.logMu.Unlock()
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

func (c *coreController) notifyNetworkChanged() {
	iface.FlushCache()
	resolver.ResetConnection()
	if !c.running.Load() {
		return
	}
	c.mu.Lock()
	defer c.mu.Unlock()
	if !c.running.Load() {
		return
	}
	c.closeAllConnectionsLocked()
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
	c.configMu.Lock()
	raw, err := os.ReadFile(c.configPath)
	c.configMu.Unlock()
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
	if !c.running.Load() || !isReload {
		c.startedAtUnix.Store(time.Now().UnixNano())
	}
	c.running.Store(true)
	return ""
}

func (c *coreController) stop() {
	c.mu.Lock()
	defer c.mu.Unlock()

	c.closeAllConnectionsLocked()
	executor.Shutdown()
	listener.LastTunConf = LC.Tun{}
	c.running.Store(false)
	c.startedAtUnix.Store(0)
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
	running := c.running.Load()
	startedNs := c.startedAtUnix.Load()

	up, down := statistic.DefaultManager.Now()
	totalUp, totalDown := statistic.DefaultManager.Total()
	mem := statistic.DefaultManager.Memory()
	snap := statistic.DefaultManager.Snapshot()
	var uptime int64
	if running && startedNs > 0 {
		uptime = int64(time.Since(time.Unix(0, startedNs)).Seconds())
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

func (c *coreController) logsSinceJson(afterID int64, epoch int64) string {
	c.logMu.Lock()
	defer c.logMu.Unlock()

	resp := logDeltaResponse{
		Epoch:    c.logEpoch,
		LatestID: c.nextLogID,
		Entries:  []logEntryItem{},
	}
	if epoch != c.logEpoch || afterID <= 0 || afterID > c.nextLogID {
		resp.Reset = true
		if len(c.logs) > 0 {
			resp.Entries = make([]logEntryItem, len(c.logs))
			copy(resp.Entries, c.logs)
		}
	} else {
		for _, e := range c.logs {
			if e.ID > afterID {
				resp.Entries = append(resp.Entries, e)
			}
		}
	}
	b, _ := json.Marshal(resp)
	return string(b)
}

func (c *coreController) clearLogs() {
	c.logMu.Lock()
	c.logs = nil
	c.logEpoch++
	c.logMu.Unlock()
}

func (c *coreController) setMode(mode string) bool {
	if m, ok := tunnel.ModeMapping[strings.ToLower(mode)]; ok {
		tunnel.SetMode(m)
		if c.configPath != "" {
			c.configMu.Lock()
			_ = PatchMode(c.configPath, strings.ToLower(mode))
			c.configMu.Unlock()
		}
		return true
	}
	return false
}

func (c *coreController) importRawConfig(rawYaml string) string {
	if err := validateConfigBytes([]byte(rawYaml)); err != "" {
		return err
	}
	if c.configPath == "" {
		return "config path empty"
	}
	c.configMu.Lock()
	err := WriteFileAtomic(c.configPath, []byte(rawYaml))
	c.configMu.Unlock()
	if err != nil {
		return err.Error()
	}
	c.syncLogLevelFromConfig()
	c.invalidateOfflineCache()
	return ""
}

func validateConfigBytes(raw []byte) string {
	cfg, err := executor.ParseWithBytes(raw)
	if err != nil {
		return err.Error()
	}
	closeParsedProviders(cfg)
	return ""
}
