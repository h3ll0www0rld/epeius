package com.epeius.app.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HmFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

fun formatSpeed(bps: Long): String = "${formatBytes(bps)}/s"

fun formatUptime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatDelay(delayMs: Int?): String = when {
    delayMs == null -> "--"
    delayMs <= 0 -> "Timeout"
    else -> "$delayMs ms"
}

fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "--:--"
    return Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(HmFormatter)
}
