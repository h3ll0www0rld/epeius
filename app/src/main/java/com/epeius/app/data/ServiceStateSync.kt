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
import com.epeius.app.data.model.SpeedPoint
import com.epeius.app.data.model.TunnelState
import com.epeius.service.IEpeiusService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

internal fun <T> upsertByName(
    list: List<T>,
    oldName: String?,
    item: T,
    nameOf: (T) -> String
): List<T> {
    val newName = nameOf(item)
    val targetName = if (!oldName.isNullOrEmpty()) oldName else newName
    val idx = list.indexOfFirst { nameOf(it) == targetName }
    if (idx < 0) {
        val dupIdx = list.indexOfFirst { nameOf(it) == newName }
        return if (dupIdx >= 0) {
            list.toMutableList().apply { set(dupIdx, item) }
        } else {
            list + item
        }
    }
    return list.mapIndexedNotNull { i, existing ->
        when {
            i == idx -> item
            nameOf(existing) == newName -> null
            else -> existing
        }
    }
}

internal fun <T> deleteByName(
    list: List<T>,
    name: String,
    nameOf: (T) -> String
): List<T> = list.filterNot { nameOf(it) == name }

internal fun mergeCustomProxies(
    parsed: List<ProxyNodeConfig>,
    prev: List<ProxyNodeConfig>
): List<ProxyNodeConfig> {
    val prevByName = prev.associateBy { it.name }
    return parsed.map { node ->
        val existing = prevByName[node.name]
        if (existing != null) {
            node.copy(delayMs = existing.delayMs, testing = existing.testing)
        } else {
            node
        }
    }
}

internal fun mergeProxyProviders(
    parsed: List<ProxyProviderUi>,
    prev: List<ProxyProviderUi>,
    updating: Set<String>
): List<ProxyProviderUi> {
    val prevByName = prev.associateBy { it.name }
    return parsed.map { provider ->
        val existing = prevByName[provider.name]
        val sameSource = existing != null &&
            existing.vehicleType == provider.vehicleType &&
            existing.url == provider.url &&
            existing.path == provider.path
        if (sameSource) {
            provider.copy(
                nodeCount = existing.nodeCount,
                updatedAt = existing.updatedAt,
                updating = provider.name in updating,
                nodes = existing.nodes,
                testing = existing.testing
            )
        } else {
            provider.copy(updating = provider.name in updating)
        }
    }
}

internal fun mergeRuleProviders(
    parsed: List<RuleProviderUi>,
    prev: List<RuleProviderUi>,
    updating: Set<String>
): List<RuleProviderUi> {
    val prevByName = prev.associateBy { it.name }
    return parsed.map { provider ->
        val existing = prevByName[provider.name]
        val sameSource = existing != null &&
            existing.vehicleType == provider.vehicleType &&
            existing.url == provider.url &&
            existing.path == provider.path
        if (sameSource) {
            provider.copy(
                ruleCount = if (provider.ruleCount == 0) existing.ruleCount else provider.ruleCount,
                updatedAt = if (provider.updatedAt == "--:--") existing.updatedAt else provider.updatedAt,
                updating = provider.name in updating
            )
        } else {
            provider.copy(updating = provider.name in updating)
        }
    }
}

internal class ServiceStateSync(
    private val serviceProvider: () -> IEpeiusService?,
    scope: CoroutineScope,
    private val appearance: StateFlow<AppearanceSettings>,
    private val settings: MutableStateFlow<MihomoSettingsState>,
    private val customProxies: MutableStateFlow<List<ProxyNodeConfig>>,
    private val proxyGroupConfigs: MutableStateFlow<List<ProxyGroupConfig>>,
    private val proxyGroups: MutableStateFlow<List<ProxyGroupUi>>,
    private val proxyProviders: MutableStateFlow<List<ProxyProviderUi>>,
    private val rules: MutableStateFlow<List<RuleUi>>,
    private val ruleProviders: MutableStateFlow<List<RuleProviderUi>>,
    private val tunnelState: MutableStateFlow<TunnelState>,
    private val connections: MutableStateFlow<List<ConnectionUi>>,
    private val logs: MutableStateFlow<List<LogEntryUi>>,
    private val errorMessage: MutableStateFlow<String?>,
    private val updatingProxyProviders: Set<String>,
    private val updatingRuleProviders: Set<String>
) {
    private val configVersion = AtomicLong(0L)
    private val syncLock = Any()
    private var pendingReload = false
    private var pendingRebuildTun = false
    private var pendingSync = false
    private val runtimeSyncTrigger = Channel<Unit>(Channel.CONFLATED)

    @Volatile private var lastConnectionsJson: String = ""
    @Volatile private var activityActive: Boolean = false
    @Volatile private var lastLogId: Long = 0L
    @Volatile private var lastLogEpoch: Long = -1L
    private val logMutex = Mutex()

    init {
        scope.launch(Dispatchers.IO) {
            for (ignored in runtimeSyncTrigger) {
                val svc = serviceProvider() ?: continue
                val capturedVersion = configVersion.get()
                val doReload: Boolean
                val doRebuildTun: Boolean
                synchronized(syncLock) {
                    doReload = pendingReload
                    doRebuildTun = pendingRebuildTun
                    pendingReload = false
                    pendingRebuildTun = false
                    pendingSync = false
                }
                if (doReload && runCatching { svc.isRunning }.getOrDefault(false)) {
                    val err = runCatching { svc.reloadTunnel(doRebuildTun) }
                        .getOrElse { it.message ?: "error" }
                    if (err.isNotEmpty()) {
                        errorMessage.value = err
                    }
                }
                refreshRuntimeViews(svc, capturedVersion)
            }
        }
    }

    fun bumpVersion(): Long = configVersion.incrementAndGet()

    fun isCurrentVersion(version: Long): Boolean = configVersion.get() == version

    fun clearPendingReload() {
        synchronized(syncLock) {
            pendingReload = false
            pendingRebuildTun = false
        }
    }

    fun scheduleRuntimeSync(
        needsReload: Boolean,
        rebuildTun: Boolean,
        dispatchNow: Boolean = true
    ) {
        synchronized(syncLock) {
            pendingSync = true
            if (needsReload) pendingReload = true
            if (rebuildTun) pendingRebuildTun = true
        }
        if (dispatchNow) {
            runtimeSyncTrigger.trySend(Unit)
        }
    }

    fun flushPendingSyncIfNeeded() {
        val shouldDispatch = synchronized(syncLock) { pendingSync || pendingReload }
        if (shouldDispatch) {
            runtimeSyncTrigger.trySend(Unit)
        }
    }

    suspend fun refreshConfigState(svc: IEpeiusService, expectedVersion: Long? = null) =
        withContext(Dispatchers.IO) {
            val shouldApply = { expectedVersion == null || configVersion.get() == expectedVersion }
            runCatching {
                val parsed = ConfigJsonCodec.parseConfigModel(svc.readConfigModelJson(), appearance.value)
                if (parsed != null && shouldApply()) {
                    settings.value = parsed.settings
                    customProxies.value = mergeCustomProxies(parsed.customProxies, customProxies.value)
                    proxyGroupConfigs.value = parsed.proxyGroupConfigs
                    proxyProviders.value = mergeProxyProviders(
                        parsed.proxyProviders,
                        proxyProviders.value,
                        updatingProxyProviders
                    )
                }
            }
            runCatching {
                val parsedRules = RuntimeJsonCodec.parseRules(svc.rulesJson)
                if (shouldApply()) {
                    rules.value = parsedRules
                }
            }
            runCatching {
                val parsedRuleProviders = RuntimeJsonCodec.parseRuleProviders(svc.ruleProvidersJson)
                if (shouldApply()) {
                    ruleProviders.value = mergeRuleProviders(
                        parsedRuleProviders,
                        ruleProviders.value,
                        updatingRuleProviders
                    )
                }
            }
        }

    private fun refreshRuntimeViews(svc: IEpeiusService, capturedVersion: Long) {
        runCatching {
            val parsedGroups = RuntimeJsonCodec.parseGroups(svc.proxyGroupsJson)
            if (isCurrentVersion(capturedVersion)) {
                proxyGroups.value = parsedGroups
            }
        }
        runCatching {
            val parsedProviders = RuntimeJsonCodec.parseProviders(svc.proxyProvidersJson)
            if (isCurrentVersion(capturedVersion)) {
                val prevByName = proxyProviders.value.associateBy { it.name }
                proxyProviders.value = parsedProviders.map { p ->
                    val prev = prevByName[p.name]
                    p.copy(
                        updating = p.name in updatingProxyProviders,
                        testing = prev?.testing == true
                    )
                }
            }
        }
        runCatching {
            val parsedRuleProviders = RuntimeJsonCodec.parseRuleProviders(svc.ruleProvidersJson)
            if (isCurrentVersion(capturedVersion)) {
                ruleProviders.value = parsedRuleProviders.map {
                    it.copy(updating = it.name in updatingRuleProviders)
                }
            }
        }
    }

    suspend fun pollRuntime(svc: IEpeiusService) = withContext(Dispatchers.IO) {
        runCatching {
            val snap = JSONObject(svc.tunnelSnapshotJson)
            val up = snap.optLong("upSpeedBps", 0)
            val down = snap.optLong("downSpeedBps", 0)
            val running = snap.optBoolean("running", false)
            tunnelState.update { prev ->
                val history = if (running) (prev.speedHistory + SpeedPoint(up, down)).takeLast(30) else prev.speedHistory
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
            if (activityActive) pollActivityData(svc)
        }
    }

    suspend fun pollActivityData(svc: IEpeiusService) = withContext(Dispatchers.IO) {
        runCatching {
            val connJson = svc.connectionsJson
            if (connJson != lastConnectionsJson) {
                lastConnectionsJson = connJson
                connections.value = RuntimeJsonCodec.parseConnections(connJson)
            }
            logMutex.withLock {
                val delta = RuntimeJsonCodec.parseLogsDelta(svc.getLogsSinceJson(lastLogId, lastLogEpoch))
                if (delta.reset) logs.value = delta.entries.takeLast(500)
                else if (delta.entries.isNotEmpty()) logs.update { (it + delta.entries).takeLast(500) }
                lastLogEpoch = delta.epoch
                lastLogId = delta.latestId
            }
        }
    }

    fun setActivityActive(active: Boolean) {
        activityActive = active
    }

    fun resetConnectionsCache() {
        lastConnectionsJson = "[]"
        connections.value = emptyList()
    }

    suspend fun clearLogs(svc: IEpeiusService) = withContext(Dispatchers.IO) {
        logMutex.withLock {
            runCatching { svc.clearLogs() }
            lastLogId = 0L
            lastLogEpoch = -1L
            logs.value = emptyList()
        }
    }

    fun close() {
        runtimeSyncTrigger.close()
    }
}
