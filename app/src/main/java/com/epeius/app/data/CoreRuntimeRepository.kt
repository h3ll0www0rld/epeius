package com.epeius.app.data

import com.epeius.app.data.model.AppearanceSettings
import com.epeius.app.data.model.ConnectionUi
import com.epeius.app.data.model.LogEntryUi
import com.epeius.app.data.model.MihomoSettingsState
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.data.model.ProxyMode
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import com.epeius.app.data.model.RuleUi
import com.epeius.app.data.model.TunnelState
import kotlinx.coroutines.flow.StateFlow

interface CoreRuntimeRepository {
    val tunnelState: StateFlow<TunnelState>
    val proxyGroups: StateFlow<List<ProxyGroupUi>>
    val proxyGroupConfigs: StateFlow<List<ProxyGroupConfig>>
    val proxyProviders: StateFlow<List<ProxyProviderUi>>
    val customProxies: StateFlow<List<ProxyNodeConfig>>
    val connections: StateFlow<List<ConnectionUi>>
    val logs: StateFlow<List<LogEntryUi>>
    val rules: StateFlow<List<RuleUi>>
    val ruleProviders: StateFlow<List<RuleProviderUi>>
    val settings: StateFlow<MihomoSettingsState>
    val appearance: StateFlow<AppearanceSettings>
    val errorMessage: StateFlow<String?>

    fun clearError(expected: String? = null)
    fun toggleTunnel()
    fun setMode(mode: ProxyMode)
    fun selectProxy(groupName: String, nodeName: String)
    fun testGroupDelay(groupName: String)
    fun testAllGroupsDelay()
    fun testNodeDelay(groupName: String, nodeName: String)
    fun refreshProxyProvider(name: String)
    fun refreshAllProxyProviders()
    fun testProxyProviderDelay(name: String)
    fun testProviderNodeDelay(providerName: String, nodeName: String)
    fun upsertProxyProvider(oldName: String?, provider: ProxyProviderUi)
    fun deleteProxyProvider(name: String)
    fun upsertCustomProxy(oldName: String?, proxy: ProxyNodeConfig)
    fun deleteCustomProxy(name: String)
    fun testCustomProxyDelay(name: String)
    fun upsertProxyGroup(oldName: String?, group: ProxyGroupConfig)
    fun deleteProxyGroup(name: String)
    fun refreshRuleProvider(name: String)
    fun refreshAllRuleProviders()
    fun saveRules(rules: List<String>)
    fun upsertRuleProvider(oldName: String?, provider: RuleProviderUi)
    fun deleteRuleProvider(name: String)
    fun closeConnection(id: String)
    fun closeAllConnections()
    fun clearLogs()
    fun setActivityScreenActive(active: Boolean)
    fun reorderProxyProviders(names: List<String>)
    fun reorderProxyGroups(names: List<String>)
    fun reorderCustomProxies(names: List<String>)
    fun reorderRuleProviders(names: List<String>)
    fun updateSettings(transform: (MihomoSettingsState) -> MihomoSettingsState)
    suspend fun importRawConfig(rawYaml: String): String
    suspend fun importConfigFile(stagedPath: String): String
    suspend fun exportRawConfig(): String
    suspend fun getConfigMeta(): Pair<Long, Long>
    fun release()
}
