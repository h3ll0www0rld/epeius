package com.epeius.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.epeius.app.data.ConfigValidationReport
import com.epeius.app.data.ConfigValidator
import com.epeius.app.data.CoreRuntimeRepository
import com.epeius.app.data.InstalledAppsRepository
import com.epeius.app.data.ServiceCoreRuntimeRepository
import com.epeius.app.data.model.InstalledAppUi
import com.epeius.app.data.model.MihomoSettingsState
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyMode
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ConfigFileMeta(
    val sizeBytes: Long = 0,
    val lastModifiedEpochMs: Long = 0
)

class EpeiusViewModel(application: Application) : AndroidViewModel(application) {

    private val runtime: CoreRuntimeRepository =
        ServiceCoreRuntimeRepository(application.applicationContext, viewModelScope)
    private val appsRepo = InstalledAppsRepository(application.applicationContext)

    val tunnelState = runtime.tunnelState
    val proxyGroups = runtime.proxyGroups
    val proxyGroupConfigs = runtime.proxyGroupConfigs
    val proxyProviders = runtime.proxyProviders
    val customProxies = runtime.customProxies
    val connections = runtime.connections
    val logs = runtime.logs
    val rules = runtime.rules
    val ruleProviders = runtime.ruleProviders
    val settings = runtime.settings
    val appearance = runtime.appearance
    val errorMessage = runtime.errorMessage

    @Suppress("UNCHECKED_CAST")
    val validationReport: StateFlow<ConfigValidationReport> = combine(
        listOf(settings, customProxies, proxyProviders, proxyGroupConfigs, rules, ruleProviders)
    ) { arr ->
        ConfigValidator.validate(
            settings = arr[0] as MihomoSettingsState,
            customProxies = arr[1] as List<ProxyNodeConfig>,
            proxyProviders = arr[2] as List<ProxyProviderUi>,
            proxyGroups = arr[3] as List<ProxyGroupConfig>,
            rules = arr[4] as List<com.epeius.app.data.model.RuleUi>,
            ruleProviders = arr[5] as List<RuleProviderUi>
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfigValidationReport())

    private val _configMeta = MutableStateFlow(ConfigFileMeta())
    val configMeta: StateFlow<ConfigFileMeta> = _configMeta.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppUi>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppUi>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    init {
        refreshConfigMeta()
    }

    fun clearError(expected: String? = null) = runtime.clearError(expected)
    fun toggleTunnel() = runtime.toggleTunnel()
    fun setMode(mode: ProxyMode) = runtime.setMode(mode)
    fun selectProxy(groupName: String, nodeName: String) = runtime.selectProxy(groupName, nodeName)
    fun testGroupDelay(groupName: String) = runtime.testGroupDelay(groupName)
    fun testAllGroupsDelay() = runtime.testAllGroupsDelay()
    fun testNodeDelay(groupName: String, nodeName: String) = runtime.testNodeDelay(groupName, nodeName)
    fun refreshProxyProvider(name: String) = runtime.refreshProxyProvider(name)
    fun refreshAllProxyProviders() = runtime.refreshAllProxyProviders()
    fun testProxyProviderDelay(name: String) = runtime.testProxyProviderDelay(name)
    fun testProviderNodeDelay(providerName: String, nodeName: String) =
        runtime.testProviderNodeDelay(providerName, nodeName)
    fun upsertProxyProvider(oldName: String?, provider: ProxyProviderUi) =
        runtime.upsertProxyProvider(oldName, provider)
    fun deleteProxyProvider(name: String) = runtime.deleteProxyProvider(name)
    fun upsertCustomProxy(oldName: String?, proxy: ProxyNodeConfig) =
        runtime.upsertCustomProxy(oldName, proxy)
    fun deleteCustomProxy(name: String) = runtime.deleteCustomProxy(name)
    fun testCustomProxyDelay(name: String) = runtime.testCustomProxyDelay(name)
    fun upsertProxyGroup(oldName: String?, group: ProxyGroupConfig) =
        runtime.upsertProxyGroup(oldName, group)
    fun deleteProxyGroup(name: String) = runtime.deleteProxyGroup(name)
    fun refreshRuleProvider(name: String) = runtime.refreshRuleProvider(name)
    fun refreshAllRuleProviders() = runtime.refreshAllRuleProviders()
    fun saveRules(rules: List<String>) = runtime.saveRules(rules)
    fun upsertRuleProvider(oldName: String?, provider: RuleProviderUi) =
        runtime.upsertRuleProvider(oldName, provider)
    fun deleteRuleProvider(name: String) = runtime.deleteRuleProvider(name)
    fun closeConnection(id: String) = runtime.closeConnection(id)
    fun closeAllConnections() = runtime.closeAllConnections()
    fun clearLogs() = runtime.clearLogs()
    fun setActivityScreenActive(active: Boolean) = runtime.setActivityScreenActive(active)
    fun reorderProxyProviders(names: List<String>) = runtime.reorderProxyProviders(names)
    fun reorderProxyGroups(names: List<String>) = runtime.reorderProxyGroups(names)
    fun reorderCustomProxies(names: List<String>) = runtime.reorderCustomProxies(names)
    fun reorderRuleProviders(names: List<String>) = runtime.reorderRuleProviders(names)
    fun updateSettings(transform: (MihomoSettingsState) -> MihomoSettingsState) =
        runtime.updateSettings(transform)

    fun refreshConfigMeta() {
        viewModelScope.launch {
            val (size, modified) = runtime.getConfigMeta()
            _configMeta.value = ConfigFileMeta(sizeBytes = size, lastModifiedEpochMs = modified)
        }
    }

    fun importConfig(uri: Uri, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            var stageFile: File? = null
            val stageErr = withContext(Dispatchers.IO) {
                runCatching {
                    val temp = File.createTempFile("import_stage_", ".yaml", app.cacheDir)
                    stageFile = temp
                    val input = app.contentResolver.openInputStream(uri)
                        ?: return@runCatching "读取失败"
                    input.use { src ->
                        temp.outputStream().use { dst -> src.copyTo(dst) }
                    }
                    ""
                }.getOrElse { it.message ?: "读取失败" }
            }
            val file = stageFile
            if (stageErr.isNotEmpty() || file == null) {
                runCatching { file?.delete() }
                onDone(stageErr.ifEmpty { "读取失败" })
                return@launch
            }
            val err = try {
                runtime.importConfigFile(file.absolutePath)
            } finally {
                runCatching { if (file.exists()) file.delete() }
            }
            refreshConfigMeta()
            onDone(err)
        }
    }

    fun exportConfig(uri: Uri, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val content = runtime.exportRawConfig()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use {
                        it.write(content.toByteArray(Charsets.UTF_8))
                        it.flush()
                    } != null
                }.getOrDefault(false)
            }
            onDone(ok)
        }
    }

    fun ensureInstalledAppsLoaded() {
        if (_installedApps.value.isNotEmpty() || _appsLoading.value) return
        viewModelScope.launch {
            _appsLoading.value = true
            _installedApps.value = appsRepo.loadInstalledApps()
            _appsLoading.value = false
        }
    }

    fun getCachedAppIcon(packageName: String): ImageBitmap? = appsRepo.getCachedIcon(packageName)

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = appsRepo.loadAppIcon(packageName)

    override fun onCleared() {
        runtime.release()
        super.onCleared()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EpeiusViewModel(application) as T
        }
    }
}
