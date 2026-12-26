package com.epeius.core

object MihomoBridge {
    init {
        System.loadLibrary("mihomo")
    }

    interface PlatformCallback {
        fun protectFd(fd: Int): Boolean
        fun resolvePackageName(
            protocol: Int,
            srcIp: String,
            srcPort: Int,
            dstIp: String,
            dstPort: Int
        ): String
    }

    external fun nativeInit(homeDir: String, configPath: String, callback: PlatformCallback)
    external fun nativeUpdateSystemDns(serversCsv: String)
    external fun nativeGetVersion(): String
    external fun nativeStart(tunFd: Int): String
    external fun nativeReload(tunFd: Int): String
    external fun nativeStop()
    external fun nativeGetTunnelSnapshotJson(): String
    external fun nativeGetProxyGroupsJson(): String
    external fun nativeSelectProxy(groupName: String, nodeName: String): Boolean
    external fun nativeTestGroupDelayJson(groupName: String): String
    external fun nativeTestNodeDelay(nodeName: String): Int
    external fun nativeGetProxyProvidersJson(): String
    external fun nativeUpdateProxyProvider(name: String): String
    external fun nativeTestProxyProviderDelayJson(name: String): String
    external fun nativeGetRulesJson(): String
    external fun nativeGetRuleProvidersJson(): String
    external fun nativeUpdateRuleProvider(name: String): String
    external fun nativeGetConnectionsJson(): String
    external fun nativeCloseConnection(id: String)
    external fun nativeCloseAllConnections()
    external fun nativeGetLogsJson(): String
    external fun nativeGetLogsSinceJson(afterId: Long, epoch: Long): String
    external fun nativeClearLogs()
    external fun nativeSetMode(mode: String): Boolean
    external fun nativeReadConfigModelJson(): String
    external fun nativeReadTunBootConfigJson(): String
    external fun nativePatchSettingsJson(settingsJson: String): String
    external fun nativeUpsertProxyJson(oldName: String, proxyJson: String): String
    external fun nativeDeleteProxy(name: String): String
    external fun nativeUpsertProxyProviderJson(oldName: String, providerJson: String): String
    external fun nativeDeleteProxyProvider(name: String): String
    external fun nativeUpsertProxyGroupJson(oldName: String, groupJson: String): String
    external fun nativeDeleteProxyGroup(name: String): String
    external fun nativeSaveRulesJson(rulesJson: String): String
    external fun nativeUpsertRuleProviderJson(oldName: String, providerJson: String): String
    external fun nativeDeleteRuleProvider(name: String): String
    external fun nativeReorderEntities(kind: String, namesJson: String): String
    external fun nativeImportRawConfig(rawYaml: String): String
    external fun nativeValidateConfig(rawYaml: String): String
}
