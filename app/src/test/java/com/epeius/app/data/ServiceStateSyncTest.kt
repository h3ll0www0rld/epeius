package com.epeius.app.data

import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.data.model.RuleProviderUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceStateSyncTest {

    @Test
    fun upsertByName_insertsUpdatesRenamesAndHandlesDuplicate() {
        val initial = listOf("a" to 1, "b" to 2, "c" to 3)

        val inserted = upsertByName(initial, null, "d" to 4) { it.first }
        assertEquals(listOf("a" to 1, "b" to 2, "c" to 3, "d" to 4), inserted)

        val updated = upsertByName(initial, "b", "b" to 20) { it.first }
        assertEquals(listOf("a" to 1, "b" to 20, "c" to 3), updated)

        val updatedWithoutOld = upsertByName(initial, null, "b" to 22) { it.first }
        assertEquals(listOf("a" to 1, "b" to 22, "c" to 3), updatedWithoutOld)

        val renamed = upsertByName(initial, "b", "x" to 9) { it.first }
        assertEquals(listOf("a" to 1, "x" to 9, "c" to 3), renamed)

        val renamedOntoDup = upsertByName(initial, "a", "c" to 99) { it.first }
        assertEquals(listOf("c" to 99, "b" to 2), renamedOntoDup)
    }

    @Test
    fun deleteByName_removesMatchingEntry() {
        val initial = listOf("a", "b", "c")
        assertEquals(listOf("a", "c"), deleteByName(initial, "b") { it })
        assertEquals(initial, deleteByName(initial, "missing") { it })
    }

    @Test
    fun mergeCustomProxies_preservesDelayAndTestingByName() {
        val prev = listOf(
            ProxyNodeConfig(name = "HK-1", server = "old.example.com", delayMs = 42, testing = true),
            ProxyNodeConfig(name = "US-1", server = "us.example.com", delayMs = 180, testing = false)
        )
        val parsed = listOf(
            ProxyNodeConfig(name = "HK-1", server = "new.example.com"),
            ProxyNodeConfig(name = "JP-1", server = "jp.example.com")
        )
        val merged = mergeCustomProxies(parsed, prev)
        assertEquals(2, merged.size)
        assertEquals("new.example.com", merged[0].server)
        assertEquals(42, merged[0].delayMs)
        assertTrue(merged[0].testing)
        assertNull(merged[1].delayMs)
        assertFalse(merged[1].testing)
    }

    @Test
    fun mergeProxyProviders_preservesStatsWhenSourceUnchangedAndResetsWhenChanged() {
        val nodes = listOf(ProxyNodeUi(name = "N1", protocol = "ss", delayMs = 55))
        val prev = listOf(
            ProxyProviderUi(
                name = "MESL",
                vehicleType = "http",
                url = "https://sub.example.com/a",
                path = "./proxy_providers/MESL.yaml",
                nodeCount = 12,
                updatedAt = "10:05",
                nodes = nodes,
                testing = true
            ),
            ProxyProviderUi(
                name = "ALT",
                vehicleType = "http",
                url = "https://sub.example.com/old",
                path = "./proxy_providers/ALT.yaml",
                nodeCount = 5,
                updatedAt = "09:00",
                nodes = nodes,
                testing = true
            )
        )
        val parsed = listOf(
            ProxyProviderUi(
                name = "MESL",
                vehicleType = "http",
                url = "https://sub.example.com/a",
                path = "./proxy_providers/MESL.yaml",
                interval = 1800
            ),
            ProxyProviderUi(
                name = "ALT",
                vehicleType = "http",
                url = "https://sub.example.com/new",
                path = "./proxy_providers/ALT.yaml"
            )
        )
        val merged = mergeProxyProviders(parsed, prev, updating = setOf("MESL"))
        assertEquals(1800, merged[0].interval)
        assertEquals(12, merged[0].nodeCount)
        assertEquals("10:05", merged[0].updatedAt)
        assertEquals(nodes, merged[0].nodes)
        assertTrue(merged[0].testing)
        assertTrue(merged[0].updating)

        assertEquals(0, merged[1].nodeCount)
        assertEquals("--:--", merged[1].updatedAt)
        assertTrue(merged[1].nodes.isEmpty())
        assertFalse(merged[1].testing)
        assertFalse(merged[1].updating)
    }

    @Test
    fun mergeRuleProviders_preservesStatsAndAppliesUpdatingFlag() {
        val prev = listOf(
            RuleProviderUi(
                name = "ads",
                vehicleType = "http",
                url = "https://example.com/ads.mrs",
                path = "./rules/ads.mrs",
                ruleCount = 500,
                updatedAt = "08:30"
            ),
            RuleProviderUi(
                name = "cn",
                vehicleType = "http",
                url = "https://example.com/cn-old.mrs",
                path = "./rules/cn.mrs",
                ruleCount = 300,
                updatedAt = "08:31"
            )
        )
        val parsed = listOf(
            RuleProviderUi(
                name = "ads",
                vehicleType = "http",
                url = "https://example.com/ads.mrs",
                path = "./rules/ads.mrs",
                ruleCount = 0,
                updatedAt = "--:--"
            ),
            RuleProviderUi(
                name = "cn",
                vehicleType = "http",
                url = "https://example.com/cn-new.mrs",
                path = "./rules/cn.mrs",
                ruleCount = 0,
                updatedAt = "--:--"
            )
        )
        val merged = mergeRuleProviders(parsed, prev, updating = setOf("cn"))
        assertEquals(500, merged[0].ruleCount)
        assertEquals("08:30", merged[0].updatedAt)
        assertFalse(merged[0].updating)

        assertEquals(0, merged[1].ruleCount)
        assertEquals("--:--", merged[1].updatedAt)
        assertTrue(merged[1].updating)
    }
}
