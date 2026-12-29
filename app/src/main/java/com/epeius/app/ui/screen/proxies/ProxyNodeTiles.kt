package com.epeius.app.ui.screen.proxies

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.ProxyNodeUi
import com.epeius.app.ui.components.formatDelay
import com.epeius.app.ui.theme.TabularTextStyle
import com.epeius.app.ui.theme.epeiusColors

private data class NodeTileStyle(
    val containerColor: Color,
    val cornerRadius: Dp,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ProxyNodeTile(
    node: ProxyNodeUi,
    selected: Boolean,
    onClick: () -> Unit,
    onDelayClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectable: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val style = rememberNodeTileStyle(selected)
    val clickModifier = if (selectable) {
        Modifier.combinedClickable(
            onClick = onClick,
            onClickLabel = "选择节点",
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDelayClick()
            },
            onLongClickLabel = "测试延迟"
        )
    } else {
        Modifier.clickable(
            onClick = onClick,
            onClickLabel = "测试延迟"
        )
    }

    Surface(
        shape = RoundedCornerShape(style.cornerRadius),
        color = style.containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickModifier)
                .padding(12.dp)
        ) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = node.protocol,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                DelayPill(
                    delayMs = node.delayMs,
                    testing = node.testing
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ProxyNodeSingleRowTile(
    node: ProxyNodeUi,
    selected: Boolean,
    onClick: () -> Unit,
    onDelayClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectable: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val style = rememberNodeTileStyle(selected)
    val clickModifier = if (selectable) {
        Modifier.combinedClickable(
            onClick = onClick,
            onClickLabel = "选择节点",
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDelayClick()
            },
            onLongClickLabel = "测试延迟"
        )
    } else {
        Modifier.clickable(
            onClick = onClick,
            onClickLabel = "测试延迟"
        )
    }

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
                    .then(clickModifier)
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
                modifier = Modifier
                    .padding(end = 4.dp)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            )
        }
    }
}

@Composable
private fun NodeDelayBadge(
    delayMs: Int?,
    testing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick, onClickLabel = "测试延迟")
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        DelayPill(delayMs = delayMs, testing = testing)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DelayPill(
    delayMs: Int?,
    testing: Boolean
) {
    val isTimeout = delayMs != null && delayMs <= 0
    val hasDelay = delayMs != null && delayMs > 0
    val (fg, bg) = delayColors(delayMs)
    when {
        testing -> LoadingIndicator(modifier = Modifier.size(16.dp))
        isTimeout -> Surface(shape = CircleShape, color = bg) {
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
        hasDelay -> Surface(shape = CircleShape, color = bg) {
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
