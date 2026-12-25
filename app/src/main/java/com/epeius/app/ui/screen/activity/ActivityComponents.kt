package com.epeius.app.ui.screen.activity

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.ConnectionUi
import com.epeius.app.data.model.LogEntryUi
import com.epeius.app.data.model.LogLevel
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.formatBytes
import com.epeius.app.ui.theme.LatencyHigh
import com.epeius.app.ui.theme.LatencyLow
import com.epeius.app.ui.theme.LatencyMedium
import com.epeius.app.ui.theme.TabularTextStyle

private val AppIconShape = RoundedCornerShape(10.dp)
private val ConnectionCardShape = RoundedCornerShape(16.dp)
private val LogCardShape = RoundedCornerShape(12.dp)

@Composable
internal fun ConnectionRow(
    conn: ConnectionUi,
    appLabel: String?,
    viewModel: EpeiusViewModel,
    onClick: () -> Unit
) {
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = if (conn.process.isNotBlank()) viewModel.getCachedAppIcon(conn.process) else null,
        key1 = conn.process
    ) {
        if (value == null && conn.process.isNotBlank()) {
            value = viewModel.loadAppIcon(conn.process)
        }
    }

    val subText = buildString {
        if (!appLabel.isNullOrBlank()) {
            append(appLabel)
            append(" · ")
        }
        append(conn.rule)
        append(" · ")
        append(conn.chain.joinToString(" → "))
    }

    Surface(
        onClick = onClick,
        shape = ConnectionCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bmp = iconBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(AppIconShape)
                )
            } else {
                Surface(
                    shape = AppIconShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = conn.network,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${conn.host}:${conn.port}",
                    style = TabularTextStyle,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = conn.network,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "↑${formatBytes(conn.uploadBytes)} ↓${formatBytes(conn.downloadBytes)}",
                    style = TabularTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun LogRow(
    entry: LogEntryUi,
    onClick: () -> Unit
) {
    val levelColor = when (entry.level) {
        LogLevel.DEBUG -> MaterialTheme.colorScheme.onSurfaceVariant
        LogLevel.INFO -> LatencyLow
        LogLevel.WARNING -> LatencyMedium
        LogLevel.ERROR -> LatencyHigh
    }
    Surface(
        onClick = onClick,
        shape = LogCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.timestamp,
                    style = TabularTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.level.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = levelColor
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.payload,
                style = TabularTextStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConnectionDetailSheet(
    conn: ConnectionUi,
    onDismiss: () -> Unit,
    onCloseConnection: () -> Unit,
    onAddDomainRule: (() -> Unit)? = null,
    onAddAppRule: (() -> Unit)? = null
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${conn.host}:${conn.port}",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider()
            DetailRow("ID", conn.id)
            DetailRow("目标地址", conn.destinationIp)
            DetailRow("协议", conn.network)
            DetailRow("进程", conn.process)
            DetailRow("匹配规则", conn.rule)
            DetailRow("代理链", conn.chain.joinToString(" → "))
            DetailRow("上传", formatBytes(conn.uploadBytes))
            DetailRow("下载", formatBytes(conn.downloadBytes))
            DetailRow("开始时间", conn.startTime)
            if (onAddDomainRule != null || onAddAppRule != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onAddDomainRule != null) {
                        FilledTonalButton(
                            onClick = onAddDomainRule,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("添加域名规则", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onAddAppRule != null) {
                        FilledTonalButton(
                            onClick = onAddAppRule,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("添加应用规则", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onCloseConnection,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("断开连接")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = TabularTextStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = TabularTextStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
