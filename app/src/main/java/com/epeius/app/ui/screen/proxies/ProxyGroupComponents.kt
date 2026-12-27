package com.epeius.app.ui.screen.proxies

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.ProxyGroupUi
import com.epeius.app.ui.components.ProxyGroupIcon
import com.epeius.app.ui.components.TooltipIconButton
import com.epeius.app.ui.components.formatDelay
import com.epeius.app.ui.theme.TabularTextStyle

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
