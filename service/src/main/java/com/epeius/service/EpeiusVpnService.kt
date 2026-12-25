package com.epeius.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class EpeiusVpnService : VpnService() {

    private var activePfd: ParcelFileDescriptor? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var underlyingNetwork: Network? = null

    override fun onCreate() {
        super.onCreate()
        CoreHost.ensureInitialized(this)
        CoreHost.attachVpnService(this)
        createNotificationChannel()
        registerPhysicalNetworkCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            CoreHost.stopTunnel()
            closeActivePfd()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val pending = pendingStartRef.getAndSet(null)
        if (pending != null) {
            val result = runCatching {
                val dupFd = rebuildTunAndDupFd()
                if (dupFd != null) {
                    underlyingNetwork?.let { net ->
                        runCatching { setUnderlyingNetworks(arrayOf(net)) }
                    }
                    dupFd to ""
                } else {
                    null to "tun establish failed"
                }
            }.getOrElse { null to (it.message ?: "vpn start error") }

            pending.tunFd = result.first
            pending.error = result.second
            pending.latch.countDown()

            if (result.first == null) {
                closeActivePfd()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    fun rebuildTunAndDupFd(): Int? {
        closeActivePfd()
        val pfd = buildTunInterface() ?: return null
        activePfd = pfd
        return runCatching {
            ParcelFileDescriptor.dup(pfd.fileDescriptor).detachFd()
        }.getOrNull()
    }

    fun dupActiveFd(): Int? {
        val pfd = activePfd ?: return rebuildTunAndDupFd()
        return runCatching {
            ParcelFileDescriptor.dup(pfd.fileDescriptor).detachFd()
        }.getOrNull()
    }

    fun closeActiveTun() {
        closeActivePfd()
    }

    private fun registerPhysicalNetworkCallback() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                underlyingNetwork = network
                runCatching { setUnderlyingNetworks(arrayOf(network)) }
                CoreHost.updateSystemDnsFromLinkProperties(
                    runCatching { cm.getLinkProperties(network) }.getOrNull()
                )
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                if (underlyingNetwork == null || underlyingNetwork == network) {
                    underlyingNetwork = network
                    runCatching { setUnderlyingNetworks(arrayOf(network)) }
                    CoreHost.updateSystemDnsFromLinkProperties(linkProperties)
                }
            }

            override fun onLost(network: Network) {
                if (underlyingNetwork == network) {
                    underlyingNetwork = null
                    CoreHost.syncSystemDnsFromConnectivity(this@EpeiusVpnService)
                    val fallback = cm.activeNetwork?.takeIf { net ->
                        val caps = cm.getNetworkCapabilities(net)
                        caps != null &&
                            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    }
                    underlyingNetwork = fallback
                    runCatching {
                        setUnderlyingNetworks(if (fallback != null) arrayOf(fallback) else null)
                    }
                }
            }
        }
        networkCallback = cb
        runCatching { cm.registerNetworkCallback(request, cb) }
    }

    private fun buildTunInterface(): ParcelFileDescriptor? {
        val cfg = runCatching { JSONObject(CoreHost.readTunBootConfigJson()) }
            .getOrDefault(JSONObject())
        val mtu = cfg.optInt("mtu", 9000).coerceIn(1280, 65535)
        val inet4Cidr = cfg.optString("inet4Address", "198.18.0.1/30").ifBlank { "198.18.0.1/30" }
        val ipv6Enabled = cfg.optBoolean("ipv6", true)

        val builder = Builder()
            .setSession("Epeius")
            .setMtu(mtu)
            .setMetered(false)

        val (v4Addr, v4Prefix) = parseCidr(inet4Cidr, "198.18.0.1", 30)
        builder.addAddress(v4Addr, v4Prefix)
        builder.addRoute("0.0.0.0", 0)
        nextIpv4(v4Addr)?.let { builder.addDnsServer(it) }

        if (ipv6Enabled) {
            val v6Array = cfg.optJSONArray("inet6Address")
            val firstV6 = if (v6Array != null && v6Array.length() > 0) v6Array.optString(0) else ""
            if (firstV6.isNotBlank() && firstV6.contains('/')) {
                val (v6Addr, v6Prefix) = parseCidr(firstV6, "fdfe:dcba:9876::1", 126)
                runCatching {
                    builder.addAddress(v6Addr, v6Prefix)
                    builder.addRoute("::", 0)
                }
            }
        }

        val includeArr = cfg.optJSONArray("includePackages")
        val excludeArr = cfg.optJSONArray("excludePackages")
        if (includeArr != null && includeArr.length() > 0) {
            for (i in 0 until includeArr.length()) {
                val pkg = includeArr.optString(i)
                if (pkg.isNotBlank() && pkg != packageName) {
                    runCatching { builder.addAllowedApplication(pkg) }
                }
            }
        } else {
            runCatching { builder.addDisallowedApplication(packageName) }
            if (excludeArr != null) {
                for (i in 0 until excludeArr.length()) {
                    val pkg = excludeArr.optString(i)
                    if (pkg.isNotBlank() && pkg != packageName) {
                        runCatching { builder.addDisallowedApplication(pkg) }
                    }
                }
            }
        }

        return builder.establish()
    }

    private fun parseCidr(cidr: String, defaultIp: String, defaultPrefix: Int): Pair<String, Int> {
        val parts = cidr.split('/', limit = 2)
        val ip = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: defaultIp
        val prefix = parts.getOrNull(1)?.toIntOrNull() ?: defaultPrefix
        return ip to prefix
    }

    private fun nextIpv4(ip: String): String? = runCatching {
        val addr = InetAddress.getByName(ip) as? Inet4Address ?: return null
        val b = addr.address
        val value = ((b[0].toInt() and 0xFF) shl 24) or
            ((b[1].toInt() and 0xFF) shl 16) or
            ((b[2].toInt() and 0xFF) shl 8) or
            (b[3].toInt() and 0xFF)
        val next = value + 1
        "${(next ushr 24) and 0xFF}.${(next ushr 16) and 0xFF}.${(next ushr 8) and 0xFF}.${next and 0xFF}"
    }.getOrNull()

    private fun closeActivePfd() {
        runCatching { activePfd?.close() }
        activePfd = null
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Epeius",
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, EpeiusVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val launchPi = packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
            PendingIntent.getActivity(
                this,
                1,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_epeius)
            .setContentTitle("Epeius")
            .setContentText("已连接")
            .setContentIntent(launchPi)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "停止", stopPi)
            .build()
    }

    override fun onRevoke() {
        CoreHost.stopTunnel()
        closeActivePfd()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        connectivityManager = null
        closeActivePfd()
        CoreHost.attachVpnService(null)
        super.onDestroy()
    }

    private class PendingStart {
        val latch = CountDownLatch(1)
        @Volatile
        var tunFd: Int? = null
        @Volatile
        var error: String = ""
    }

    companion object {
        private const val CHANNEL_ID = "epeius_vpn"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.epeius.service.ACTION_STOP"
        private val pendingStartRef = AtomicReference<PendingStart?>(null)

        fun establishAndGetTunFd(context: Context): Pair<Int?, String> {
            val pending = PendingStart()
            pendingStartRef.set(pending)
            val intent = Intent(context, EpeiusVpnService::class.java)
            ContextCompat.startForegroundService(context, intent)
            val completed = pending.latch.await(10, TimeUnit.SECONDS)
            if (!completed) {
                pendingStartRef.compareAndSet(pending, null)
                return null to "vpn start timeout"
            }
            return pending.tunFd to pending.error
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, EpeiusVpnService::class.java))
            }
        }
    }
}
