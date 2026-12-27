package com.epeius.app.ui.screen.proxies

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.ui.components.ProxyGroupIcon
import com.epeius.app.ui.components.TooltipIconButton
import com.epeius.app.ui.components.formatDelay
import com.epeius.app.ui.theme.TabularTextStyle
import com.epeius.app.ui.theme.epeiusColors

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProxyGroupHeader(
    group: ProxyGroupUi,
    expanded: Boolean,
    hasRows: Boolean,
    canLocate: Boolean,
    onToggleExpand: () -> Unit,
    onLocate: () -> Unit,
    onTestGroup: () -> Unit
) {
    val selectedDelay = group.nodes.firstOrNull { it.name == group.selected }?.delayMs
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "group_chevron"
    )
    val bottomCorner by animateDpAsState(
        targetValue = if (hasRows) 12.dp else 20.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "group_bottom_corner"
    )
    val headerShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = bottomCorner,
        bottomEnd = bottomCorner
    )
    val (delayFg, _) = delayColors(selectedDelay)
    val expandLabel = if (expanded) "收起节点" else "展开节点"

    Surface(
        shape = headerShape,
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
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = group.type,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${group.selected} · ${formatDelay(selectedDelay)}",
                    style = TabularTextStyle,
                    color = delayFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canLocate) {
                TooltipIconButton(
                    tooltip = "定位当前节点",
                    onClick = onLocate
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "定位当前节点",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            TooltipIconButton(
                tooltip = "测速策略组",
                onClick = onTestGroup,
                enabled = !group.testing
            ) {
                if (group.testing) {
                    LoadingIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "测速策略组",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            TooltipIconButton(
                tooltip = expandLabel,
                onClick = onToggleExpand
            ) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = expandLabel,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }
    }
}

private data class NodeTileStyle(
    val containerColor: Color,
    val cornerRadius: androidx.compose.ui.unit.Dp,
    val titleColor: Color,
    val subtitleColor: Color
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberNodeTileStyle(selected: Boolean): NodeTileStyle {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "node_tile_bg"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 20.dp else 14.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "node_tile_corner"
    )
    val titleColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    else MaterialTheme.colorScheme.onSurfaceVariant
    return NodeTileStyle(containerColor, cornerRadius, titleColor, subtitleColor)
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
    val style = rememberNodeTileStyle(selected)

    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(style.cornerRadius),
            color = style.containerColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "已选中",
                            tint = style.titleColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = style.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = node.protocol,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 64.dp)
                )
            }
        }
        NodeDelayBadge(
            delayMs = node.delayMs,
            testing = node.testing,
            onClick = onDelayClick,
            modifier = Modifier.align(Alignment.BottomEnd).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        )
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
    val style = rememberNodeTileStyle(selected)

    Surface(
        shape = RoundedCornerShape(style.cornerRadius),
        color = style.containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选中",
                        tint = style.titleColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = style.titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = node.protocol,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.subtitleColor,
                    maxLines = 1
                )
            }
            NodeDelayBadge(
                delayMs = node.delayMs,
                testing = node.testing,
                onClick = onDelayClick,
                modifier = Modifier.padding(end = 4.dp).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NodeDelayBadge(
    delayMs: Int?,
    testing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTimeout = delayMs != null && delayMs <= 0
    val hasDelay = delayMs != null && delayMs > 0
    val (fg, bg) = delayColors(delayMs)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick, onClickLabel = "测试延迟")
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            testing -> LoadingIndicator(modifier = Modifier.size(16.dp))
            isTimeout -> Surface(
                shape = CircleShape,
                color = bg
            ) {
                Text(
                    text = "× 超时",
                    style = TabularTextStyle.copy(
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        fontWeight = FontWeight.Medium
                    ),
                    color = fg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            hasDelay -> Surface(
                shape = CircleShape,
                color = bg
            ) {
                Text(
                    text = formatDelay(delayMs),
                    style = TabularTextStyle.copy(
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        fontWeight = FontWeight.Medium
                    ),
                    color = fg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            else -> Text(
                text = formatDelay(delayMs),
                style = TabularTextStyle.copy(
                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                    fontWeight = FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
internal fun delayColors(delayMs: Int?): Pair<Color, Color> {
    val semantic = MaterialTheme.epeiusColors
    return when {
        delayMs == null -> MaterialTheme.colorScheme.onSurfaceVariant to Color.Transparent
        delayMs <= 0 -> semantic.latencyHigh to semantic.latencyHighContainer
        delayMs < 100 -> semantic.latencyLow to semantic.latencyLowContainer
        delayMs < 220 -> semantic.latencyMedium to semantic.latencyMediumContainer
        else -> semantic.latencyHigh to semantic.latencyHighContainer
    }
}
