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

    @Volatile private var lastConnectionsJson: String = ""
    @Volatile private var activityActive: Boolean = false
    @Volatile private var lastLogId: Long = 0L
    @Volatile private var lastLogEpoch: Long = -1L
    private val logMutex = Mutex()

    private val updatingProxyProviders: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    private val updatingRuleProviders: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private val proxyActions = ServiceProxyActions(
        serviceProvider = { client.service.value }, scope = scope,
        proxyGroups = _proxyGroups, proxyProviders = _proxyProviders,
        customProxies = _customProxies, ruleProviders = _ruleProviders,
        errorMessage = _errorMessage,
        updatingProxyProviders = updatingProxyProviders,
        updatingRuleProviders = updatingRuleProviders
    )

    init {
        client.bind()
        scope.launch {
            client.service.collectLatest { svc ->
                if (svc == null) return@collectLatest
                refreshStaticState(svc)
                while (true) {
                    pollRuntime(svc)
                    delay(1_000)
                }
            }
        }
    }

    private suspend fun refreshStaticState(svc: IEpeiusService) = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = ConfigJsonCodec.parseConfigModel(svc.readConfigModelJson(), _appearance.value)
            if (parsed != null) {
                _settings.value = parsed.settings
                _customProxies.value = parsed.customProxies
                _proxyGroupConfigs.value = parsed.proxyGroupConfigs
            }
            _proxyGroups.value = RuntimeJsonCodec.parseGroups(svc.proxyGroupsJson)
            _proxyProviders.value = RuntimeJsonCodec.parseProviders(svc.proxyProvidersJson)
                .map { it.copy(updating = it.name in updatingProxyProviders) }
            _rules.value = RuntimeJsonCodec.parseRules(svc.rulesJson)
            _ruleProviders.value = RuntimeJsonCodec.parseRuleProviders(svc.ruleProvidersJson)
                .map { it.copy(updating = it.name in updatingRuleProviders) }
        }
    }

    private suspend fun pollRuntime(svc: IEpeiusService) = withContext(Dispatchers.IO) {
        runCatching {
            val snap = JSONObject(svc.tunnelSnapshotJson)
            val up = snap.optLong("upSpeedBps", 0)
            val down = snap.optLong("downSpeedBps", 0)
            val running = snap.optBoolean("running", false)
            _tunnelState.update { prev ->
                val history = if (running) {
                    (prev.speedHistory + SpeedPoint(up, down)).takeLast(30)
                } else {
                    prev.speedHistory
                }
                prev.copy(
                    running = running,
                    uptimeSeconds = snap.optLong("uptimeSeconds", 0),
                    mode = ProxyMode.fromYaml(snap.optString("mode", prev.mode.yamlValue)),
                    upSpeedBps = up,
                    downSpeedBps = down,
                    totalUpBytes = snap.optLong("totalUpBytes", 0),
                    totalDownBytes = snap.optLong("totalDownBytes", 0),
                    memoryBytes = snap.optLong("memoryBytes", 0),
                    activeConnections = snap.optInt("activeConnections", 0),
                    speedHistory = history
                )
            }
            if (activityActive) {
                pollActivityData(svc)
            }
        }
    }

    private suspend fun pollActivityData(svc: IEpeiusService) = withContext(Dispatchers.IO) {
        runCatching {
            val connJson = svc.connectionsJson
            if (connJson != lastConnectionsJson) {
                lastConnectionsJson = connJson
                _connections.value = RuntimeJsonCodec.parseConnections(connJson)
            }
            logMutex.withLock {
                val delta = RuntimeJsonCodec.parseLogsDelta(svc.getLogsSinceJson(lastLogId, lastLogEpoch))
                if (delta.reset) _logs.value = delta.entries.takeLast(500)
                else if (delta.entries.isNotEmpty()) _logs.update { (it + delta.entries).takeLast(500) }
                lastLogEpoch = delta.epoch
                lastLogId = delta.latestId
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
        scope.launch(configDispatcher) {
            runCatching {
                if (_tunnelState.value.running || svc.isRunning) {
                    svc.stopTunnel()
                    _errorMessage.value = null
                    _tunnelState.update {
                        it.copy(running = false, upSpeedBps = 0, downSpeedBps = 0, activeConnections = 0)
                    }
                } else {
                    val err = svc.startTunnel()
                    if (err.isNotEmpty()) {
                        _errorMessage.value = err
                    } else {
                        _errorMessage.value = null
                        refreshStaticState(svc)
                        pollRuntime(svc)
                    }
                }
            }.onFailure { _errorMessage.value = it.message ?: "error" }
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

    private fun mutateConfig(action: (IEpeiusService) -> String) {
        val svc = client.service.value ?: return
        scope.launch(configDispatcher) {
            val err = runCatching { action(svc) }.getOrDefault("error")
            _errorMessage.value = err.ifEmpty { null }
            refreshStaticState(svc)
        }
    }

    override fun upsertProxyProvider(oldName: String?, provider: ProxyProviderUi) = mutateConfig {
        it.upsertProxyProviderJson(oldName.orEmpty(), RuntimeJsonCodec.providerToJson(provider).toString())
    }
    override fun deleteProxyProvider(name: String) = mutateConfig { it.deleteProxyProvider(name) }
    override fun upsertCustomProxy(oldName: String?, proxy: ProxyNodeConfig) = mutateConfig {
        it.upsertProxyJson(oldName.orEmpty(), RuntimeJsonCodec.proxyToJson(proxy).toString())
    }
    override fun deleteCustomProxy(name: String) = mutateConfig { it.deleteProxy(name) }
    override fun upsertProxyGroup(oldName: String?, group: ProxyGroupConfig) = mutateConfig {
        it.upsertProxyGroupJson(oldName.orEmpty(), RuntimeJsonCodec.proxyGroupToJson(group).toString())
    }
    override fun deleteProxyGroup(name: String) = mutateConfig { it.deleteProxyGroup(name) }
    override fun saveRules(rules: List<String>) = mutateConfig {
        it.saveRulesJson(RuntimeJsonCodec.rulesToJsonArray(rules).toString())
    }
    override fun upsertRuleProvider(oldName: String?, provider: RuleProviderUi) = mutateConfig {
        it.upsertRuleProviderJson(oldName.orEmpty(), RuntimeJsonCodec.ruleProviderToJson(provider).toString())
    }
    override fun deleteRuleProvider(name: String) = mutateConfig { it.deleteRuleProvider(name) }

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
            lastConnectionsJson = "[]"
            _connections.value = emptyList()
        }
    }

    override fun clearLogs() {
        val svc = client.service.value ?: return
        scope.launch(Dispatchers.IO) {
            logMutex.withLock {
                runCatching { svc.clearLogs() }
                lastLogId = 0L
                lastLogEpoch = -1L
                _logs.value = emptyList()
            }
        }
    }

    override fun setActivityScreenActive(active: Boolean) {
        activityActive = active
        if (active) {
            val svc = client.service.value ?: return
            scope.launch { pollActivityData(svc) }
        }
    }

    private fun persistReorder(kind: String, names: List<String>) = mutateConfig {
        it.reorderEntities(kind, JSONArray(names).toString())
    }

    override fun reorderProxyProviders(names: List<String>) {
        _proxyProviders.update { reorderByNames(it, names) { p -> p.name } }
        persistReorder("proxy-providers", names)
    }

    override fun reorderProxyGroups(names: List<String>) {
        _proxyGroupConfigs.update { reorderByNames(it, names) { g -> g.name } }
        _proxyGroups.update { reorderByNames(it, names) { g -> g.name } }
        persistReorder("proxy-groups", names)
    }

    override fun reorderCustomProxies(names: List<String>) {
        _customProxies.update { reorderByNames(it, names) { p -> p.name } }
        persistReorder("proxies", names)
    }

    override fun reorderRuleProviders(names: List<String>) {
        _ruleProviders.update { reorderByNames(it, names) { p -> p.name } }
        persistReorder("rule-providers", names)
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
        scope.launch(configDispatcher) {
            val payload = ConfigJsonCodec.settingsToJson(next).toString()
            val err = runCatching { svc.patchSettingsJson(payload, rebuildTun) }
                .getOrElse { it.message ?: "error" }
            if (err.isNotEmpty()) {
                _errorMessage.value = err
                val before = _settings.value
                refreshStaticState(svc)
                if (_settings.value == before) {
                    _settings.value = prev
                }
            } else {
                _errorMessage.value = null
            }
        }
    }

    private suspend fun runImport(action: (IEpeiusService) -> String): String = withContext(configDispatcher) {
        val svc = client.service.value ?: return@withContext "service disconnected"
        val err = runCatching { action(svc) }.getOrElse { it.message ?: "error" }
        _errorMessage.value = err.ifEmpty { null }
        if (err.isEmpty()) refreshStaticState(svc)
        err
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
        client.unbind()
    }
}
