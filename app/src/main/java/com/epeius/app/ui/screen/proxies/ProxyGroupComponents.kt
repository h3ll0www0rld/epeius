package com.epeius.app.ui.screen.proxies

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.ui.components.ProxyGroupIcon
import com.epeius.app.ui.components.formatDelay
import com.epeius.app.ui.theme.LatencyHigh
import com.epeius.app.ui.theme.LatencyLow
import com.epeius.app.ui.theme.LatencyMedium
import com.epeius.app.ui.theme.TabularTextStyle

private val BadgeShape = RoundedCornerShape(6.dp)
private val NodeTileShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyGroupHeader(
    group: ProxyGroupUi,
    shape: RoundedCornerShape,
    expanded: Boolean,
    canLocate: Boolean,
    onToggleExpand: () -> Unit,
    onLocate: () -> Unit,
    onTestGroup: () -> Unit
) {
    val selectedDelay = group.nodes.firstOrNull { it.name == group.selected }?.delayMs

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProxyGroupIcon(
                iconUrl = group.icon,
                fallbackName = group.name,
                size = 36.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = BadgeShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = group.type,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${group.selected} · ${formatDelay(selectedDelay)}",
                    style = TabularTextStyle,
                    color = delayColor(selectedDelay),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canLocate) {
                IconButton(onClick = onLocate) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(onClick = onTestGroup, enabled = !group.testing) {
                if (group.testing) {
                    LoadingIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyNodeTile(
    node: ProxyNodeUi,
    selected: Boolean,
    onClick: () -> Unit,
    onDelayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasDelay = node.delayMs != null && node.delayMs > 0
    val dColor = delayColor(node.delayMs)

    Surface(
        onClick = onClick,
        shape = NodeTileShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = node.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = node.protocol,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
                Box(
                    modifier = Modifier.clickable(onClick = onDelayClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (node.testing) {
                        LoadingIndicator(modifier = Modifier.size(14.dp))
                    } else if (hasDelay) {
                        Surface(
                            shape = BadgeShape,
                            color = dColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = formatDelay(node.delayMs),
                                style = TabularTextStyle.copy(
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = dColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    } else {
                        Text(
                            text = formatDelay(node.delayMs),
                            style = TabularTextStyle.copy(
                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                fontWeight = FontWeight.Medium
                            ),
                            color = dColor,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyNodeSingleRowTile(
    node: ProxyNodeUi,
    selected: Boolean,
    onClick: () -> Unit,
    onDelayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = NodeTileShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = node.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = node.protocol,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
            NodeDelayBadge(
                delayMs = node.delayMs,
                testing = node.testing,
                onClick = onDelayClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NodeDelayBadge(
    delayMs: Int?,
    testing: Boolean,
    onClick: () -> Unit
) {
    val hasDelay = delayMs != null && delayMs > 0
    val dColor = delayColor(delayMs)
    Box(
        modifier = Modifier.clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (testing) {
            LoadingIndicator(modifier = Modifier.size(14.dp))
        } else if (hasDelay) {
            Surface(
                shape = BadgeShape,
                color = dColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = formatDelay(delayMs),
                    style = TabularTextStyle.copy(
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        fontWeight = FontWeight.Medium
                    ),
                    color = dColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        } else {
            Text(
                text = formatDelay(delayMs),
                style = TabularTextStyle.copy(
                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                    fontWeight = FontWeight.Medium
                ),
                color = dColor,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
internal fun delayColor(delayMs: Int?) = when {
    delayMs == null -> MaterialTheme.colorScheme.onSurfaceVariant
    delayMs <= 0 -> LatencyHigh
    delayMs < 100 -> LatencyLow
    delayMs < 220 -> LatencyMedium
    else -> LatencyHigh
}
