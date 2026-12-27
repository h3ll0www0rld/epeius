package com.epeius.app.data

import com.epeius.app.data.model.AppearanceSettings
import com.epeius.app.data.model.MihomoSettingsState
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderUi
import org.json.JSONObject

internal data class ParsedConfigModel(
    val settings: MihomoSettingsState,
    val customProxies: List<ProxyNodeConfig>,
    val proxyProviders: List<ProxyProviderUi>,
    val proxyGroupConfigs: List<ProxyGroupConfig>
)

internal object ConfigJsonCodec {
    fun parseConfigModel(jsonStr: String, appearance: AppearanceSettings): ParsedConfigModel? =
        parseConfigModelJson(jsonStr, appearance)

    fun settingsToJson(state: MihomoSettingsState): JSONObject =
        serializeSettingsToJson(state)
}
