package com.epeius.app.data

import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import com.epeius.service.IEpeiusService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

internal class ServiceProxyActions(
    private val serviceProvider: () -> IEpeiusService?,
    private val scope: CoroutineScope,
    private val proxyGroups: MutableStateFlow<List<ProxyGroupUi>>,
    private val proxyProviders: MutableStateFlow<List<ProxyProviderUi>>,
    private val customProxies: MutableStateFlow<List<ProxyNodeConfig>>,
    private val ruleProviders: MutableStateFlow<List<RuleProviderUi>>,
    private val errorMessage: MutableStateFlow<String?>,
    private val updatingProxyProviders: MutableSet<String>,
    private val updatingRuleProviders: MutableSet<String>
) {

    private fun applyDelayResults(nodes: List<ProxyNodeUi>, result: JSONObject): List<ProxyNodeUi> =
        nodes.map { n ->
            val nextDelay = if (result.has(n.name)) {
                val d = result.optInt(n.name, -1)
                if (d > 0) d else -1
            } else {
                n.delayMs
            }
            n.copy(testing = false, delayMs = nextDelay)
        }

    fun selectProxy(groupName: String, nodeName: String) {
        val svc = serviceProvider() ?: return
        proxyGroups.update { list ->
            list.map { if (it.name == groupName) it.copy(selected = nodeName) else it }
        }
        scope.launch(Dispatchers.IO) {
            runCatching { svc.selectProxy(groupName, nodeName) }
        }
    }

    fun testGroupDelay(groupName: String) {
        val svc = serviceProvider() ?: return
        scope.launch(Dispatchers.IO) {
            proxyGroups.update { list ->
                list.map { g ->
                    if (g.name == groupName) g.copy(testing = true, nodes = g.nodes.map { it.copy(testing = true) }) else g
                }
            }
            val result = runCatching { JSONObject(svc.testGroupDelayJson(groupName)) }.getOrDefault(JSONObject())
            proxyGroups.update { list ->
                list.map { g ->
                    if (g.name != groupName) g else g.copy(testing = false, nodes = applyDelayResults(g.nodes, result))
                }
            }
        }
    }

    fun testAllGroupsDelay() {
        proxyGroups.value.forEach { testGroupDelay(it.name) }
    }

    fun testNodeDelay(groupName: String, nodeName: String) {
        val svc = serviceProvider() ?: return
        scope.launch(Dispatchers.IO) {
            proxyGroups.update { list ->
                list.map { g ->
                    if (g.name != groupName) g else g.copy(
                        nodes = g.nodes.map { if (it.name == nodeName) it.copy(testing = true) else it }
                    )
                }
            }
            val delay = runCatching { svc.testNodeDelay(nodeName) }.getOrDefault(-1)
            proxyGroups.update { list ->
                list.map { g ->
                    if (g.name != groupName) g else g.copy(
                        nodes = g.nodes.map {
                            if (it.name == nodeName) it.copy(testing = false, delayMs = if (delay > 0) delay else -1) else it
                        }
                    )
                }
            }
        }
    }

    fun refreshProxyProvider(name: String) {
        val svc = serviceProvider() ?: return
        if (!updatingProxyProviders.add(name)) return
        proxyProviders.update { list -> list.map { if (it.name == name) it.copy(updating = true) else it } }
        scope.launch(Dispatchers.IO) {
            try {
                val err = runCatching { svc.updateProxyProvider(name) }
                    .getOrElse { it.message ?: "error" }
                if (err.isNotEmpty()) errorMessage.value = err
            } finally {
                updatingProxyProviders.remove(name)
            }
            runCatching {
                proxyProviders.value = RuntimeJsonCodec.parseProviders(svc.proxyProvidersJson)
                    .map { it.copy(updating = it.name in updatingProxyProviders) }
                proxyGroups.value = RuntimeJsonCodec.parseGroups(svc.proxyGroupsJson)
            }
        }
    }

    fun refreshAllProxyProviders() {
        proxyProviders.value.forEach { refreshProxyProvider(it.name) }
    }

    fun testProxyProviderDelay(name: String) {
        val svc = serviceProvider() ?: return
        scope.launch(Dispatchers.IO) {
            proxyProviders.update { list ->
                list.map { p ->
                    if (p.name == name) p.copy(testing = true, nodes = p.nodes.map { it.copy(testing = true) }) else p
                }
            }
            val result = runCatching { JSONObject(svc.testProxyProviderDelayJson(name)) }.getOrDefault(JSONObject())
            proxyProviders.update { list ->
                list.map { p ->
                    if (p.name != name) p else p.copy(testing = false, nodes = applyDelayResults(p.nodes, result))
                }
            }
        }
    }

    fun testProviderNodeDelay(providerName: String, nodeName: String) {
        val svc = serviceProvider() ?: return
        scope.launch(Dispatchers.IO) {
            proxyProviders.update { list ->
                list.map { p ->
                    if (p.name != providerName) p else p.copy(
                        nodes = p.nodes.map { if (it.name == nodeName) it.copy(testing = true) else it }
                    )
                }
            }
            val delay = runCatching { svc.testNodeDelay(nodeName) }.getOrDefault(-1)
            proxyProviders.update { list ->
                list.map { p ->
                    if (p.name != providerName) p else p.copy(
                        nodes = p.nodes.map {
                            if (it.name == nodeName) it.copy(testing = false, delayMs = if (delay > 0) delay else -1) else it
                        }
                    )
                }
            }
        }
    }

    fun testCustomProxyDelay(name: String) {
        val svc = serviceProvider() ?: return
        scope.launch(Dispatchers.IO) {
            customProxies.update { list -> list.map { if (it.name == name) it.copy(testing = true) else it } }
            val delay = runCatching { svc.testNodeDelay(name) }.getOrDefault(-1)
            customProxies.update { list ->
                list.map { if (it.name == name) it.copy(testing = false, delayMs = if (delay > 0) delay else -1) else it }
            }
        }
    }

    fun refreshRuleProvider(name: String) {
        val svc = serviceProvider() ?: return
        if (!updatingRuleProviders.add(name)) return
        ruleProviders.update { list -> list.map { if (it.name == name) it.copy(updating = true) else it } }
        scope.launch(Dispatchers.IO) {
            try {
                val err = runCatching { svc.updateRuleProvider(name) }
                    .getOrElse { it.message ?: "error" }
                if (err.isNotEmpty()) errorMessage.value = err
            } finally {
                updatingRuleProviders.remove(name)
            }
            runCatching {
                ruleProviders.value = RuntimeJsonCodec.parseRuleProviders(svc.ruleProvidersJson)
                    .map { it.copy(updating = it.name in updatingRuleProviders) }
            }
        }
    }

    fun refreshAllRuleProviders() {
        ruleProviders.value.forEach { refreshRuleProvider(it.name) }
    }
}
