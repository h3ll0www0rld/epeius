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
		func(level, payload string) {
			cLvl := C.CString(level)
			cPld := C.CString(payload)
			C.epeius_on_log(cLvl, cPld)
			C.free(unsafe.Pointer(cLvl))
			C.free(unsafe.Pointer(cPld))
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
	m, err := ReadConfigModel(core.configPath)
	if err != nil {
		return C.CString("{}")
	}
	b, _ := json.Marshal(m)
	return C.CString(string(b))
}

//export goReadTunBootConfigJson
func goReadTunBootConfigJson() *C.char {
	cfg, err := ReadTunBootConfig(core.configPath)
	if err != nil {
		return C.CString("{}")
	}
	b, _ := json.Marshal(cfg)
	return C.CString(string(b))
}

//export goPatchSettingsJson
func goPatchSettingsJson(settingsJson *C.char) *C.char {
	if err := PatchSettings(core.configPath, C.GoString(settingsJson)); err != nil {
		return C.CString(err.Error())
	}
	core.syncLogLevelFromConfig()
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goUpsertProxyJson
func goUpsertProxyJson(oldName *C.char, proxyJson *C.char) *C.char {
	if err := UpsertProxy(core.configPath, C.GoString(oldName), C.GoString(proxyJson)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goDeleteProxy
func goDeleteProxy(name *C.char) *C.char {
	if err := DeleteProxy(core.configPath, C.GoString(name)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goUpsertProxyProviderJson
func goUpsertProxyProviderJson(oldName *C.char, providerJson *C.char) *C.char {
	if err := UpsertProxyProvider(core.configPath, C.GoString(oldName), C.GoString(providerJson)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goDeleteProxyProvider
func goDeleteProxyProvider(name *C.char) *C.char {
	if err := DeleteProxyProvider(core.configPath, C.GoString(name)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goUpsertProxyGroupJson
func goUpsertProxyGroupJson(oldName *C.char, groupJson *C.char) *C.char {
	if err := UpsertProxyGroup(core.configPath, C.GoString(oldName), C.GoString(groupJson)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goDeleteProxyGroup
func goDeleteProxyGroup(name *C.char) *C.char {
	if err := DeleteProxyGroup(core.configPath, C.GoString(name)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goSaveRulesJson
func goSaveRulesJson(rulesJson *C.char) *C.char {
	if err := SaveRules(core.configPath, C.GoString(rulesJson)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goUpsertRuleProviderJson
func goUpsertRuleProviderJson(oldName *C.char, providerJson *C.char) *C.char {
	if err := UpsertRuleProvider(core.configPath, C.GoString(oldName), C.GoString(providerJson)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goDeleteRuleProvider
func goDeleteRuleProvider(name *C.char) *C.char {
	if err := DeleteRuleProvider(core.configPath, C.GoString(name)); err != nil {
		return C.CString(err.Error())
	}
	core.invalidateOfflineCache()
	return C.CString("")
}

//export goValidateConfig
func goValidateConfig(rawYaml *C.char) *C.char {
	return C.CString(validateConfigBytes([]byte(C.GoString(rawYaml))))
}

func main() {}
