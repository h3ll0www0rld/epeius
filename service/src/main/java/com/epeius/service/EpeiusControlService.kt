package com.epeius.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

class EpeiusControlService : Service() {

    private val binder = object : IEpeiusService.Stub() {
        override fun getCoreVersion(): String = CoreHost.getCoreVersion()
        override fun startTunnel(): String = CoreHost.startTunnel()
        override fun stopTunnel() = CoreHost.stopTunnel()
        override fun reloadTunnel(rebuildTun: Boolean): String = CoreHost.reloadTunnel(rebuildTun)
        override fun isRunning(): Boolean = CoreHost.isTunnelRunning
        override fun getTunnelSnapshotJson(): String = CoreHost.getTunnelSnapshotJson()
        override fun getProxyGroupsJson(): String = CoreHost.getProxyGroupsJson()
        override fun selectProxy(groupName: String, nodeName: String): Boolean =
            CoreHost.selectProxy(groupName, nodeName)
        override fun testGroupDelayJson(groupName: String): String =
            CoreHost.testGroupDelayJson(groupName)
        override fun testNodeDelay(nodeName: String): Int = CoreHost.testNodeDelay(nodeName)
        override fun getProxyProvidersJson(): String = CoreHost.getProxyProvidersJson()
        override fun updateProxyProvider(name: String): String = CoreHost.updateProxyProvider(name)
        override fun testProxyProviderDelayJson(name: String): String =
            CoreHost.testProxyProviderDelayJson(name)
        override fun getRulesJson(): String = CoreHost.getRulesJson()
        override fun getRuleProvidersJson(): String = CoreHost.getRuleProvidersJson()
        override fun updateRuleProvider(name: String): String = CoreHost.updateRuleProvider(name)
        override fun getConnectionsJson(): String = CoreHost.getConnectionsJson()
        override fun closeConnection(id: String) = CoreHost.closeConnection(id)
        override fun closeAllConnections() = CoreHost.closeAllConnections()
        override fun getLogsJson(): String = CoreHost.getLogsJson()
        override fun getLogsSinceJson(afterId: Long, epoch: Long): String =
            CoreHost.getLogsSinceJson(afterId, epoch)
        override fun clearLogs() = CoreHost.clearLogs()
        override fun setMode(mode: String): Boolean = CoreHost.setMode(mode)
        override fun readConfigModelJson(): String = CoreHost.readConfigModelJson()
        override fun patchSettingsJson(settingsJson: String, rebuildTun: Boolean): String =
            CoreHost.patchSettingsJson(settingsJson, rebuildTun)
        override fun upsertProxyJson(oldName: String, proxyJson: String): String =
            CoreHost.upsertProxyJson(oldName, proxyJson)
        override fun deleteProxy(name: String): String = CoreHost.deleteProxy(name)
        override fun upsertProxyProviderJson(oldName: String, providerJson: String): String =
            CoreHost.upsertProxyProviderJson(oldName, providerJson)
        override fun deleteProxyProvider(name: String): String = CoreHost.deleteProxyProvider(name)
        override fun upsertProxyGroupJson(oldName: String, groupJson: String): String =
            CoreHost.upsertProxyGroupJson(oldName, groupJson)
        override fun deleteProxyGroup(name: String): String = CoreHost.deleteProxyGroup(name)
        override fun saveRulesJson(rulesJson: String): String = CoreHost.saveRulesJson(rulesJson)
        override fun upsertRuleProviderJson(oldName: String, providerJson: String): String =
            CoreHost.upsertRuleProviderJson(oldName, providerJson)
        override fun deleteRuleProvider(name: String): String = CoreHost.deleteRuleProvider(name)
        override fun reorderEntities(kind: String, namesJson: String): String =
            CoreHost.reorderEntities(kind, namesJson)
        override fun importRawConfig(rawYaml: String): String = CoreHost.importRawConfig(rawYaml)
        override fun importConfigFile(stagedPath: String): String =
            CoreHost.importConfigFile(stagedPath)
        override fun exportRawConfig(): String = CoreHost.exportRawConfig()
        override fun getConfigMetaJson(): String = CoreHost.getConfigMetaJson()
    }

    override fun onCreate() {
        super.onCreate()
        CoreHost.ensureInitialized(this)
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
