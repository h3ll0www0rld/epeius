package com.epeius.app.data

import android.content.Context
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
import com.epeius.app.data.model.SpeedPoint
import com.epeius.app.data.model.TunnelState
import com.epeius.service.EpeiusServiceClient
import com.epeius.service.IEpeiusService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Collections

class ServiceCoreRuntimeRepository(
    context: Context,
    private val scope: CoroutineScope
) : CoreRuntimeRepository {

    private val client = EpeiusServiceClient(context.applicationContext)
    private val configDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val tunnelActionMutex = Mutex()
    private val appearancePrefs = AppearancePreferences(context.applicationContext)
    private val initialAppearance = appearancePrefs.load()

    private val _tunnelState = MutableStateFlow(
        TunnelState(
            running = false, uptimeSeconds = 0, mode = ProxyMode.RULE,
            upSpeedBps = 0, downSpeedBps = 0, totalUpBytes = 0, totalDownBytes = 0,
            memoryBytes = 0, activeConnections = 0,
            speedHistory = List(30) { SpeedPoint(0, 0) }
        )
    )
    override val tunnelState: StateFlow<TunnelState> = _tunnelState.asStateFlow()

    private val _proxyGroups = MutableStateFlow<List<ProxyGroupUi>>(emptyList())
    override val proxyGroups: StateFlow<List<ProxyGroupUi>> = _proxyGroups.asStateFlow()

    private val _proxyGroupConfigs = MutableStateFlow<List<ProxyGroupConfig>>(emptyList())
    override val proxyGroupConfigs: StateFlow<List<ProxyGroupConfig>> = _proxyGroupConfigs.asStateFlow()

    private val _proxyProviders = MutableStateFlow<List<ProxyProviderUi>>(emptyList())
    override val proxyProviders: StateFlow<List<ProxyProviderUi>> = _proxyProviders.asStateFlow()

    private val _customProxies = MutableStateFlow<List<ProxyNodeConfig>>(emptyList())
    override val customProxies: StateFlow<List<ProxyNodeConfig>> = _customProxies.asStateFlow()

    private val _connections = MutableStateFlow<List<ConnectionUi>>(emptyList())
    override val connections: StateFlow<List<ConnectionUi>> = _connections.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntryUi>>(emptyList())
    override val logs: StateFlow<List<LogEntryUi>> = _logs.asStateFlow()

    private val _rules = MutableStateFlow<List<RuleUi>>(emptyList())
    override val rules: StateFlow<List<RuleUi>> = _rules.asStateFlow()

    private val _ruleProviders = MutableStateFlow<List<RuleProviderUi>>(emptyList())
    override val ruleProviders: StateFlow<List<RuleProviderUi>> = _ruleProviders.asStateFlow()

    private val _appearance = MutableStateFlow(initialAppearance)
    override val appearance: StateFlow<AppearanceSettings> = _appearance.asStateFlow()

    private val _settings = MutableStateFlow(MihomoSettingsState(appearance = initialAppearance))
    override val settings: StateFlow<MihomoSettingsState> = _settings.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    override val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val updatingProxyProviders: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    private val updatingRuleProviders: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private val stateSync = ServiceStateSync(
        serviceProvider = { client.service.value }, scope = scope,
        appearance = _appearance, settings = _settings,
        customProxies = _customProxies, proxyGroupConfigs = _proxyGroupConfigs,
        proxyGroups = _proxyGroups, proxyProviders = _proxyProviders,
        rules = _rules, ruleProviders = _ruleProviders,
        tunnelState = _tunnelState, connections = _connections, logs = _logs,
        errorMessage = _errorMessage,
        updatingProxyProviders = updatingProxyProviders, updatingRuleProviders = updatingRuleProviders
    )

    private val proxyActions = ServiceProxyActions(
        serviceProvider = { client.service.value }, scope = scope,
        proxyGroups = _proxyGroups, proxyProviders = _proxyProviders,
        customProxies = _customProxies, ruleProviders = _ruleProviders,
        errorMessage = _errorMessage,
        updatingProxyProviders = updatingProxyProviders, updatingRuleProviders = updatingRuleProviders
    )

    init {
        client.bind()
        scope.launch {
            client.service.collectLatest { svc ->
                if (svc == null) return@collectLatest
                stateSync.refreshConfigState(svc)
                stateSync.scheduleRuntimeSync(needsReload = false, rebuildTun = false)
                while (true) {
                    stateSync.pollRuntime(svc)
                    delay(1_000)
                }
            }
        }
    }

    override fun clearError(expected: String?) {
        if (expected == null) {
            _errorMessage.value = null
        } else {
            _errorMessage.update { if (it == expected) null else it }
        }
    }

    override fun toggleTunnel() {
        val svc = client.service.value ?: return
        scope.launch(Dispatchers.IO) {
            tunnelActionMutex.withLock {
                runCatching {
                    if (_tunnelState.value.running || svc.isRunning) {
                        stateSync.clearPendingReload()
                        svc.stopTunnel()
                        _errorMessage.value = null
                        _tunnelState.update {
                            it.copy(running = false, upSpeedBps = 0, downSpeedBps = 0, activeConnections = 0)
                        }
                        stateSync.scheduleRuntimeSync(needsReload = false, rebuildTun = false)
                    } else {
                        val err = svc.startTunnel()
                        if (err.isNotEmpty()) {
                            _errorMessage.value = err
                        } else {
                            _errorMessage.value = null
                            _tunnelState.update { it.copy(running = true) }
                            stateSync.refreshConfigState(svc)
                            stateSync.scheduleRuntimeSync(needsReload = false, rebuildTun = false)
                            stateSync.pollRuntime(svc)
                        }
                    }
                }.onFailure { _errorMessage.value = it.message ?: "error" }
            }
        }
    }

    override fun setMode(mode: ProxyMode) {
        val svc = client.service.value ?: return
        _tunnelState.update { it.copy(mode = mode) }
        _settings.update { it.copy(general = it.general.copy(mode = mode)) }
        scope.launch(configDispatcher) { runCatching { svc.setMode(mode.yamlValue) } }
    }

    override fun selectProxy(groupName: String, nodeName: String) = proxyActions.selectProxy(groupName, nodeName)
    override fun testGroupDelay(groupName: String) = proxyActions.testGroupDelay(groupName)
    override fun testAllGroupsDelay() = proxyActions.testAllGroupsDelay()
    override fun testNodeDelay(groupName: String, nodeName: String) = proxyActions.testNodeDelay(groupName, nodeName)
    override fun refreshProxyProvider(name: String) = proxyActions.refreshProxyProvider(name)
    override fun refreshAllProxyProviders() = proxyActions.refreshAllProxyProviders()
    override fun testProxyProviderDelay(name: String) = proxyActions.testProxyProviderDelay(name)
    override fun testProviderNodeDelay(providerName: String, nodeName: String) =
        proxyActions.testProviderNodeDelay(providerName, nodeName)
    override fun testCustomProxyDelay(name: String) = proxyActions.testCustomProxyDelay(name)
    override fun refreshRuleProvider(name: String) = proxyActions.refreshRuleProvider(name)
    override fun refreshAllRuleProviders() = proxyActions.refreshAllRuleProviders()

    private fun mutateConfig(
        needsReload: Boolean = true,
        rebuildTun: Boolean = false,
        optimistic: () -> Unit = {},
        action: (IEpeiusService) -> String
    ) {
        val svc = client.service.value ?: return
        val ver = stateSync.bumpVersion()
        optimistic()
        scope.launch(configDispatcher) {
            val err = runCatching { action(svc) }.getOrElse { it.message ?: "error" }
            _errorMessage.value = err.ifEmpty { null }
            if (err.isNotEmpty()) {
                stateSync.refreshConfigState(svc)
                if (stateSync.isCurrentVersion(ver)) {
                    stateSync.flushPendingSyncIfNeeded()
                }
            } else {
                val isCurrent = stateSync.isCurrentVersion(ver)
                if (isCurrent) {
                    stateSync.refreshConfigState(svc, ver)
                }
                stateSync.scheduleRuntimeSync(
                    needsReload = needsReload,
                    rebuildTun = rebuildTun,
                    dispatchNow = isCurrent
                )
            }
        }
    }

    override fun upsertProxyProvider(oldName: String?, provider: ProxyProviderUi) = mutateConfig(
        optimistic = { _proxyProviders.update { upsertByName(it, oldName, provider) { p -> p.name } } }
    ) { it.upsertProxyProviderJson(oldName.orEmpty(), RuntimeJsonCodec.providerToJson(provider).toString()) }

    override fun deleteProxyProvider(name: String) = mutateConfig(
        optimistic = { _proxyProviders.update { deleteByName(it, name) { p -> p.name } } }
    ) { it.deleteProxyProvider(name) }

    override fun upsertCustomProxy(oldName: String?, proxy: ProxyNodeConfig) = mutateConfig(
        optimistic = { _customProxies.update { upsertByName(it, oldName, proxy) { p -> p.name } } }
    ) { it.upsertProxyJson(oldName.orEmpty(), RuntimeJsonCodec.proxyToJson(proxy).toString()) }

    override fun deleteCustomProxy(name: String) = mutateConfig(
        optimistic = { _customProxies.update { deleteByName(it, name) { p -> p.name } } }
    ) { it.deleteProxy(name) }

    override fun upsertProxyGroup(oldName: String?, group: ProxyGroupConfig) = mutateConfig(
        optimistic = { _proxyGroupConfigs.update { upsertByName(it, oldName, group) { g -> g.name } } }
    ) { it.upsertProxyGroupJson(oldName.orEmpty(), RuntimeJsonCodec.proxyGroupToJson(group).toString()) }

    override fun deleteProxyGroup(name: String) = mutateConfig(
        optimistic = { _proxyGroupConfigs.update { deleteByName(it, name) { g -> g.name } } }
    ) { it.deleteProxyGroup(name) }

    override fun saveRules(rules: List<String>) = mutateConfig(needsReload = true) {
        it.saveRulesJson(RuntimeJsonCodec.rulesToJsonArray(rules).toString())
    }

    override fun upsertRuleProvider(oldName: String?, provider: RuleProviderUi) = mutateConfig(
        optimistic = { _ruleProviders.update { upsertByName(it, oldName, provider) { p -> p.name } } }
    ) { it.upsertRuleProviderJson(oldName.orEmpty(), RuntimeJsonCodec.ruleProviderToJson(provider).toString()) }

    override fun deleteRuleProvider(name: String) = mutateConfig(
        optimistic = { _ruleProviders.update { deleteByName(it, name) { p -> p.name } } }
    ) { it.deleteRuleProvider(name) }

    override fun closeConnection(id: String) {
        val svc = client.service.value ?: return
        scope.launch(Dispatchers.IO) {
            runCatching { svc.closeConnection(id) }
            _connections.update { list -> list.filterNot { it.id == id } }
        }
    }

    override fun closeAllConnections() {
        val svc = client.service.value ?: return
        scope.launch(Dispatchers.IO) {
            runCatching { svc.closeAllConnections() }
            stateSync.resetConnectionsCache()
        }
    }

    override fun clearLogs() {
        val svc = client.service.value ?: return
        scope.launch { stateSync.clearLogs(svc) }
    }

    override fun setActivityScreenActive(active: Boolean) {
        stateSync.setActivityActive(active)
        if (active) { val svc = client.service.value ?: return; scope.launch { stateSync.pollActivityData(svc) } }
    }

    private fun persistReorder(kind: String, names: List<String>, optimistic: () -> Unit) =
        mutateConfig(needsReload = false, optimistic = optimistic) {
            it.reorderEntities(kind, JSONArray(names).toString())
        }

    override fun reorderProxyProviders(names: List<String>) = persistReorder("proxy-providers", names) {
        _proxyProviders.update { reorderByNames(it, names) { p -> p.name } }
    }
    override fun reorderProxyGroups(names: List<String>) = persistReorder("proxy-groups", names) {
        _proxyGroupConfigs.update { reorderByNames(it, names) { g -> g.name } }
        _proxyGroups.update { reorderByNames(it, names) { g -> g.name } }
    }
    override fun reorderCustomProxies(names: List<String>) = persistReorder("proxies", names) {
        _customProxies.update { reorderByNames(it, names) { p -> p.name } }
    }
    override fun reorderRuleProviders(names: List<String>) = persistReorder("rule-providers", names) {
        _ruleProviders.update { reorderByNames(it, names) { p -> p.name } }
    }

    override fun updateSettings(transform: (MihomoSettingsState) -> MihomoSettingsState) {
        val prev = _settings.value
        val next = transform(prev)
        _settings.value = next

        if (next.appearance != prev.appearance) {
            _appearance.value = next.appearance
            appearancePrefs.save(next.appearance)
        }

        val coreChanged = next.copy(appearance = prev.appearance) != prev
        if (!coreChanged) return

        val rebuildTun = next.tun != prev.tun || next.general.ipv6 != prev.general.ipv6
        val svc = client.service.value ?: return
        val ver = stateSync.bumpVersion()
        scope.launch(configDispatcher) {
            val payload = ConfigJsonCodec.settingsToJson(next).toString()
            val err = runCatching { svc.patchSettingsJson(payload, rebuildTun) }
                .getOrElse { it.message ?: "error" }
            if (err.isNotEmpty()) {
                _errorMessage.value = err
                val before = _settings.value
                stateSync.refreshConfigState(svc)
                if (_settings.value == before) {
                    _settings.value = prev
                }
                if (stateSync.isCurrentVersion(ver)) {
                    stateSync.flushPendingSyncIfNeeded()
                }
            } else {
                _errorMessage.value = null
                stateSync.scheduleRuntimeSync(
                    needsReload = true,
                    rebuildTun = rebuildTun,
                    dispatchNow = stateSync.isCurrentVersion(ver)
                )
            }
        }
    }

    private suspend fun runImport(action: (IEpeiusService) -> String): String {
        val svc = client.service.value ?: return "service disconnected"
        val ver = stateSync.bumpVersion()
        return withContext(configDispatcher) {
            val err = runCatching { action(svc) }.getOrElse { it.message ?: "error" }
            _errorMessage.value = err.ifEmpty { null }
            val isCurrent = stateSync.isCurrentVersion(ver)
            if (err.isEmpty()) {
                if (isCurrent) {
                    stateSync.refreshConfigState(svc, ver)
                }
                stateSync.scheduleRuntimeSync(
                    needsReload = true,
                    rebuildTun = true,
                    dispatchNow = isCurrent
                )
            } else if (isCurrent) {
                stateSync.flushPendingSyncIfNeeded()
            }
            err
        }
    }

    override suspend fun importRawConfig(rawYaml: String): String = runImport { it.importRawConfig(rawYaml) }

    override suspend fun importConfigFile(stagedPath: String): String = runImport { it.importConfigFile(stagedPath) }

    override suspend fun exportRawConfig(): String = withContext(Dispatchers.IO) {
        val svc = client.service.value ?: return@withContext ""
        runCatching { svc.exportRawConfig() }.getOrDefault("")
    }

    override suspend fun getConfigMeta(): Pair<Long, Long> = withContext(Dispatchers.IO) {
        val svc = client.service.value ?: return@withContext (0L to 0L)
        runCatching {
            val obj = JSONObject(svc.configMetaJson)
            obj.optLong("sizeBytes", 0L) to obj.optLong("lastModifiedEpochMs", 0L)
        }.getOrDefault(0L to 0L)
    }

    override fun release() {
        stateSync.close()
        client.unbind()
    }
}
