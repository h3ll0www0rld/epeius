//go:build android

package main

/*
#include <stdlib.h>
#include "jni_bridge.h"
*/
import "C"

import (
	"encoding/json"
	"unsafe"

	constant "github.com/metacubex/mihomo/constant"
)

//export goInit
func goInit(homeDir *C.char, configPath *C.char) {
	home := C.GoString(homeDir)
	cfg := C.GoString(configPath)

	core.init(
		home,
		cfg,
		func(fd int) bool {
			return C.epeius_protect_fd(C.int(fd)) != 0
		},
		func(proto int, srcIP string, srcPort int, dstIP string, dstPort int) string {
			cSrc := C.CString(srcIP)
			cDst := C.CString(dstIP)
			defer C.free(unsafe.Pointer(cSrc))
			defer C.free(unsafe.Pointer(cDst))
			res := C.epeius_resolve_package_name(C.int(proto), cSrc, C.int(srcPort), cDst, C.int(dstPort))
			if res == nil {
				return ""
			}
			defer C.free(unsafe.Pointer(res))
			return C.GoString(res)
		},
	)
}

//export goUpdateSystemDns
func goUpdateSystemDns(serversCsv *C.char) {
	core.updateSystemDns(C.GoString(serversCsv))
}

//export goCoreVersion
func goCoreVersion() *C.char {
	return C.CString(constant.Version)
}

//export goStart
func goStart(tunFd C.int) *C.char {
	return C.CString(core.startOrReload(int(tunFd), false))
}

//export goReload
func goReload(tunFd C.int) *C.char {
	return C.CString(core.startOrReload(int(tunFd), true))
}

//export goStop
func goStop() {
	core.stop()
}

//export goGetTunnelSnapshotJson
func goGetTunnelSnapshotJson() *C.char {
	return C.CString(core.snapshotJson())
}

//export goGetProxyGroupsJson
func goGetProxyGroupsJson() *C.char {
	return C.CString(core.proxyGroupsJson())
}

//export goSelectProxy
func goSelectProxy(groupName *C.char, nodeName *C.char) C.int {
	if core.selectProxy(C.GoString(groupName), C.GoString(nodeName)) {
		return 1
	}
	return 0
}

//export goTestGroupDelayJson
func goTestGroupDelayJson(groupName *C.char) *C.char {
	return C.CString(core.testGroupDelayJson(C.GoString(groupName)))
}

//export goTestNodeDelay
func goTestNodeDelay(nodeName *C.char) C.int {
	return C.int(core.testNodeDelay(C.GoString(nodeName)))
}

//export goGetProxyProvidersJson
func goGetProxyProvidersJson() *C.char {
	return C.CString(core.proxyProvidersJson())
}

//export goUpdateProxyProvider
func goUpdateProxyProvider(name *C.char) *C.char {
	return C.CString(core.updateProxyProvider(C.GoString(name)))
}

//export goTestProxyProviderDelayJson
func goTestProxyProviderDelayJson(name *C.char) *C.char {
	return C.CString(core.testProxyProviderDelayJson(C.GoString(name)))
}

//export goGetRulesJson
func goGetRulesJson() *C.char {
	return C.CString(core.rulesJson())
}

//export goGetRuleProvidersJson
func goGetRuleProvidersJson() *C.char {
	return C.CString(core.ruleProvidersJson())
}

//export goUpdateRuleProvider
func goUpdateRuleProvider(name *C.char) *C.char {
	return C.CString(core.updateRuleProvider(C.GoString(name)))
}

//export goGetConnectionsJson
func goGetConnectionsJson() *C.char {
	return C.CString(core.connectionsJson())
}

//export goCloseConnection
func goCloseConnection(id *C.char) {
	core.closeConnection(C.GoString(id))
}

//export goCloseAllConnections
func goCloseAllConnections() {
	core.mu.Lock()
	core.closeAllConnectionsLocked()
	core.mu.Unlock()
}

//export goGetLogsJson
func goGetLogsJson() *C.char {
	return C.CString(core.logsJson())
}

//export goGetLogsSinceJson
func goGetLogsSinceJson(afterID C.longlong, epoch C.longlong) *C.char {
	return C.CString(core.logsSinceJson(int64(afterID), int64(epoch)))
}

//export goClearLogs
func goClearLogs() {
	core.clearLogs()
}

//export goSetMode
func goSetMode(mode *C.char) C.int {
	if core.setMode(C.GoString(mode)) {
		return 1
	}
	return 0
}

//export goReadConfigModelJson
func goReadConfigModelJson() *C.char {
	core.configMu.Lock()
	m, err := ReadConfigModel(core.configPath)
	core.configMu.Unlock()
	if err != nil {
		return C.CString("{}")
	}
	b, _ := json.Marshal(m)
	return C.CString(string(b))
}

//export goReadTunBootConfigJson
func goReadTunBootConfigJson() *C.char {
	core.configMu.Lock()
	cfg, err := ReadTunBootConfig(core.configPath)
	core.configMu.Unlock()
	if err != nil {
		return C.CString("{}")
	}
	b, _ := json.Marshal(cfg)
	return C.CString(string(b))
}

func mutateConfigLocked(fn func() error, syncLog bool) *C.char {
	core.configMu.Lock()
	err := fn()
	core.configMu.Unlock()
	if err != nil {
		return C.CString(err.Error())
	}
	if syncLog {
		core.syncLogLevelFromConfig()
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goPatchSettingsJson
func goPatchSettingsJson(settingsJson *C.char) *C.char {
	js := C.GoString(settingsJson)
	return mutateConfigLocked(func() error { return PatchSettings(core.configPath, js) }, true)
}

//export goUpsertProxyJson
func goUpsertProxyJson(oldName *C.char, proxyJson *C.char) *C.char {
	old, js := C.GoString(oldName), C.GoString(proxyJson)
	return mutateConfigLocked(func() error { return UpsertProxy(core.configPath, old, js) }, false)
}

//export goDeleteProxy
func goDeleteProxy(name *C.char) *C.char {
	n := C.GoString(name)
	return mutateConfigLocked(func() error { return DeleteProxy(core.configPath, n) }, false)
}

//export goUpsertProxyProviderJson
func goUpsertProxyProviderJson(oldName *C.char, providerJson *C.char) *C.char {
	old, js := C.GoString(oldName), C.GoString(providerJson)
	return mutateConfigLocked(func() error { return UpsertProxyProvider(core.configPath, old, js) }, false)
}

//export goDeleteProxyProvider
func goDeleteProxyProvider(name *C.char) *C.char {
	n := C.GoString(name)
	return mutateConfigLocked(func() error { return DeleteProxyProvider(core.configPath, n) }, false)
}

//export goUpsertProxyGroupJson
func goUpsertProxyGroupJson(oldName *C.char, groupJson *C.char) *C.char {
	old, js := C.GoString(oldName), C.GoString(groupJson)
	return mutateConfigLocked(func() error { return UpsertProxyGroup(core.configPath, old, js) }, false)
}

//export goDeleteProxyGroup
func goDeleteProxyGroup(name *C.char) *C.char {
	n := C.GoString(name)
	return mutateConfigLocked(func() error { return DeleteProxyGroup(core.configPath, n) }, false)
}

//export goSaveRulesJson
func goSaveRulesJson(rulesJson *C.char) *C.char {
	js := C.GoString(rulesJson)
	return mutateConfigLocked(func() error { return SaveRules(core.configPath, js) }, false)
}

//export goUpsertRuleProviderJson
func goUpsertRuleProviderJson(oldName *C.char, providerJson *C.char) *C.char {
	old, js := C.GoString(oldName), C.GoString(providerJson)
	return mutateConfigLocked(func() error { return UpsertRuleProvider(core.configPath, old, js) }, false)
}

//export goDeleteRuleProvider
func goDeleteRuleProvider(name *C.char) *C.char {
	n := C.GoString(name)
	return mutateConfigLocked(func() error { return DeleteRuleProvider(core.configPath, n) }, false)
}

//export goReorderEntities
func goReorderEntities(kind *C.char, namesJson *C.char) *C.char {
	k, js := C.GoString(kind), C.GoString(namesJson)
	return mutateConfigLocked(func() error { return ReorderEntities(core.configPath, k, js) }, false)
}

//export goImportRawConfig
func goImportRawConfig(rawYaml *C.char) *C.char {
	return C.CString(core.importRawConfig(C.GoString(rawYaml)))
}

//export goValidateConfig
func goValidateConfig(rawYaml *C.char) *C.char {
	return C.CString(validateConfigBytes([]byte(C.GoString(rawYaml))))
}

func main() {}
