package com.epeius.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.os.Process
import android.util.LruCache
import com.epeius.core.MihomoBridge
import org.json.JSONObject
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

object CoreHost {

    @Volatile
    private var initialized = false

    @Volatile
    private var appContext: Context? = null

    private val vpnServiceRef = AtomicReference<EpeiusVpnService?>(null)
    private val uidPackageCache = LruCache<Int, String>(256)
    private val tunnelLock = Any()
    private val networkSyncExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "epeius-net-sync").apply { isDaemon = true }
    }
    private val networkChangedPending = AtomicBoolean(false)

    @Volatile
    var isTunnelRunning: Boolean = false
        private set

    fun ensureInitialized(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val configFile = getConfigFile(ctx)
            if (!configFile.exists()) {
                configFile.writeText(DEFAULT_CONFIG, Charsets.UTF_8)
            }
            val cm = ctx.getSystemService(ConnectivityManager::class.java)
            val pm = ctx.packageManager
            MihomoBridge.nativeInit(
                homeDir = ctx.filesDir.absolutePath,
                configPath = configFile.absolutePath,
                callback = object : MihomoBridge.PlatformCallback {
                    override fun protectFd(fd: Int): Boolean {
                        val vpn = vpnServiceRef.get() ?: return true
                        return vpn.protect(fd)
                    }

                    override fun resolvePackageName(
                        protocol: Int,
                        srcIp: String,
                        srcPort: Int,
                        dstIp: String,
                        dstPort: Int
                    ): String {
                        if (cm == null || srcIp.isEmpty() || dstIp.isEmpty()) return ""
                        return runCatching {
                            val uid = cm.getConnectionOwnerUid(
                                protocol,
                                InetSocketAddress(srcIp, srcPort),
                                InetSocketAddress(dstIp, dstPort)
                            )
                            if (uid == Process.INVALID_UID || uid < 0) return ""
                            uidPackageCache.get(uid)?.let { return it }
                            val pkg = pm.getPackagesForUid(uid)?.firstOrNull().orEmpty()
                            if (pkg.isNotEmpty()) {
                                uidPackageCache.put(uid, pkg)
                            }
                            pkg
                        }.getOrDefault("")
                    }
                }
            )
            initialized = true
        }
        syncSystemDnsFromConnectivity(ctx)
    }

    fun attachVpnService(service: EpeiusVpnService?) {
        vpnServiceRef.set(service)
    }

    fun updateSystemDns(serversCsv: String) {
        if (!initialized) return
        runCatching { MihomoBridge.nativeUpdateSystemDns(serversCsv) }
    }

    fun updateSystemDnsFromLinkProperties(lp: LinkProperties?): Boolean {
        val csv = SystemDnsSync.formatDnsServersCsv(lp)
        if (csv.isEmpty()) return false
        updateSystemDns(csv)
        return true
    }

    fun updateSystemDnsFromLinkPropertiesAsync(lp: LinkProperties?): Boolean {
        val csv = SystemDnsSync.formatDnsServersCsv(lp)
        if (csv.isEmpty()) return false
        networkSyncExecutor.execute { updateSystemDns(csv) }
        return true
    }

    fun syncSystemDnsFromConnectivity(context: Context) {
        val csv = SystemDnsSync.resolveActiveDnsCsv(context)
        if (csv.isNotEmpty()) updateSystemDns(csv)
    }

    fun syncSystemDnsFromConnectivityAsync(context: Context) {
        val appCtx = context.applicationContext
        networkSyncExecutor.execute { syncSystemDnsFromConnectivity(appCtx) }
    }

    fun notifyNetworkChanged() {
        if (!initialized || !isTunnelRunning) return
        if (!networkChangedPending.compareAndSet(false, true)) return
        networkSyncExecutor.execute {
            networkChangedPending.set(false)
            if (!initialized || !isTunnelRunning) return@execute
            runCatching { MihomoBridge.nativeNotifyNetworkChanged() }
        }
    }

    fun getConfigFile(context: Context): File = File(context.filesDir, "config.yaml")

    private inline fun <T> withCore(default: T, block: () -> T): T {
        val ctx = appContext ?: return default
        ensureInitialized(ctx)
        return block()
    }

    private inline fun mutateConfig(block: () -> String): String {
        val ctx = appContext ?: return "context null"
        ensureInitialized(ctx)
        return block()
    }

    fun getCoreVersion(): String = withCore("") { MihomoBridge.nativeGetVersion() }

    fun startTunnel(): String = synchronized(tunnelLock) {
        val ctx = appContext ?: return "context null"
        ensureInitialized(ctx)
        if (isTunnelRunning) return ""

        syncSystemDnsFromConnectivity(ctx)
        val (tunFd, establishErr) = EpeiusVpnService.establishAndGetTunFd(ctx)
        if (tunFd == null) {
            return establishErr.ifEmpty { "tun establish failed" }
        }
        val startErr = MihomoBridge.nativeStart(tunFd)
        if (startErr.isNotEmpty()) {
            stopTunnelLocked(ctx)
            return startErr
        }
        isTunnelRunning = true
        return ""
    }

    fun stopTunnel() = synchronized(tunnelLock) {
        val ctx = appContext ?: return
        ensureInitialized(ctx)
        stopTunnelLocked(ctx)
    }

    private fun stopTunnelLocked(ctx: Context) {
        isTunnelRunning = false
        MihomoBridge.nativeStop()
        vpnServiceRef.get()?.closeActiveTun()
        EpeiusVpnService.stop(ctx)
    }

    fun reloadTunnel(rebuildTun: Boolean): String = synchronized(tunnelLock) {
        val ctx = appContext ?: return "context null"
        ensureInitialized(ctx)
        if (!isTunnelRunning) return ""
        val vpn = vpnServiceRef.get() ?: return stopAndReturnLocked(ctx, "vpn stopped")
        return if (rebuildTun) {
            val dupFd = vpn.rebuildTunAndDupFd() ?: return stopAndReturnLocked(ctx, "tun establish failed")
            MihomoBridge.nativeReload(dupFd)
        } else {
            val dupFd = vpn.dupActiveFd() ?: return stopAndReturnLocked(ctx, "tun fd null")
            MihomoBridge.nativeReload(dupFd)
        }
    }

    private fun stopAndReturnLocked(ctx: Context, msg: String): String {
        stopTunnelLocked(ctx)
        return msg
    }

    fun getTunnelSnapshotJson(): String = withCore("{}") { MihomoBridge.nativeGetTunnelSnapshotJson() }
    fun getProxyGroupsJson(): String = withCore("[]") { MihomoBridge.nativeGetProxyGroupsJson() }
    fun selectProxy(groupName: String, nodeName: String): Boolean =
        withCore(false) { MihomoBridge.nativeSelectProxy(groupName, nodeName) }
    fun testGroupDelayJson(groupName: String): String =
        withCore("{}") { MihomoBridge.nativeTestGroupDelayJson(groupName) }
    fun testNodeDelay(nodeName: String): Int =
        withCore(-1) { MihomoBridge.nativeTestNodeDelay(nodeName) }
    fun getProxyProvidersJson(): String = withCore("[]") { MihomoBridge.nativeGetProxyProvidersJson() }
    fun updateProxyProvider(name: String): String =
        withCore("context null") { MihomoBridge.nativeUpdateProxyProvider(name) }
    fun testProxyProviderDelayJson(name: String): String =
        withCore("{}") { MihomoBridge.nativeTestProxyProviderDelayJson(name) }
    fun getRulesJson(): String = withCore("[]") { MihomoBridge.nativeGetRulesJson() }
    fun getRuleProvidersJson(): String = withCore("[]") { MihomoBridge.nativeGetRuleProvidersJson() }
    fun updateRuleProvider(name: String): String =
        withCore("context null") { MihomoBridge.nativeUpdateRuleProvider(name) }
    fun getConnectionsJson(): String = withCore("[]") { MihomoBridge.nativeGetConnectionsJson() }
    fun closeConnection(id: String) = withCore(Unit) { MihomoBridge.nativeCloseConnection(id) }
    fun closeAllConnections() = withCore(Unit) { MihomoBridge.nativeCloseAllConnections() }
    fun getLogsSinceJson(afterId: Long, epoch: Long): String =
        withCore("{\"epoch\":0,\"latestId\":0,\"reset\":true,\"entries\":[]}") {
            MihomoBridge.nativeGetLogsSinceJson(afterId, epoch)
        }
    fun clearLogs() = withCore(Unit) { MihomoBridge.nativeClearLogs() }
    fun setMode(mode: String): Boolean = withCore(false) { MihomoBridge.nativeSetMode(mode) }
    fun readConfigModelJson(): String = withCore("{}") { MihomoBridge.nativeReadConfigModelJson() }
    fun readTunBootConfigJson(): String = withCore("{}") { MihomoBridge.nativeReadTunBootConfigJson() }

    @Suppress("UNUSED_PARAMETER")
    fun patchSettingsJson(settingsJson: String, rebuildTun: Boolean): String =
        mutateConfig { MihomoBridge.nativePatchSettingsJson(settingsJson) }

    fun upsertProxyJson(oldName: String, proxyJson: String): String =
        mutateConfig { MihomoBridge.nativeUpsertProxyJson(oldName, proxyJson) }

    fun deleteProxy(name: String): String =
        mutateConfig { MihomoBridge.nativeDeleteProxy(name) }

    fun upsertProxyProviderJson(oldName: String, providerJson: String): String =
        mutateConfig { MihomoBridge.nativeUpsertProxyProviderJson(oldName, providerJson) }

    fun deleteProxyProvider(name: String): String =
        mutateConfig { MihomoBridge.nativeDeleteProxyProvider(name) }

    fun upsertProxyGroupJson(oldName: String, groupJson: String): String =
        mutateConfig { MihomoBridge.nativeUpsertProxyGroupJson(oldName, groupJson) }

    fun deleteProxyGroup(name: String): String =
        mutateConfig { MihomoBridge.nativeDeleteProxyGroup(name) }

    fun saveRulesJson(rulesJson: String): String =
        mutateConfig { MihomoBridge.nativeSaveRulesJson(rulesJson) }

    fun upsertRuleProviderJson(oldName: String, providerJson: String): String =
        mutateConfig { MihomoBridge.nativeUpsertRuleProviderJson(oldName, providerJson) }

    fun deleteRuleProvider(name: String): String =
        mutateConfig { MihomoBridge.nativeDeleteRuleProvider(name) }

    fun reorderEntities(kind: String, namesJson: String): String =
        withCore("context null") { MihomoBridge.nativeReorderEntities(kind, namesJson) }

    fun importRawConfig(rawYaml: String): String =
        mutateConfig { MihomoBridge.nativeImportRawConfig(rawYaml) }

    fun importConfigFile(stagedPath: String): String {
        val file = File(stagedPath)
        return try {
            if (!file.exists()) return "file missing"
            importRawConfig(file.readText(Charsets.UTF_8))
        } catch (t: Throwable) {
            t.message ?: "import failed"
        } finally {
            runCatching { file.delete() }
        }
    }

    fun exportRawConfig(): String = withCore("") {
        val ctx = appContext ?: return@withCore ""
        val f = getConfigFile(ctx)
        if (f.exists()) f.readText(Charsets.UTF_8) else ""
    }

    fun getConfigMetaJson(): String = withCore("{}") {
        val ctx = appContext ?: return@withCore "{}"
        val f = getConfigFile(ctx)
        JSONObject().apply {
            put("sizeBytes", if (f.exists()) f.length() else 0L)
            put("lastModifiedEpochMs", if (f.exists()) f.lastModified() else 0L)
        }.toString()
    }
}
