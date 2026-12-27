package com.epeius.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.ConfigIssue
import com.epeius.app.data.model.SpeedPoint
import com.epeius.app.ui.theme.TabularTextStyle

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun LazyListScope.segmentedSection(
    keyPrefix: String,
    title: String? = null,
    count: Int,
    contentType: Any = "segmented_item",
    itemContent: @Composable (index: Int, count: Int) -> Unit
) {
    if (title != null) {
        item(key = "${keyPrefix}_hdr", contentType = "section_header") {
            SectionHeader(title = title, modifier = Modifier.padding(horizontal = 0.dp))
        }
    }
    items(
        count = count,
        key = { index -> "${keyPrefix}_$index" },
        contentType = { contentType }
    ) { index ->
        Box(
            modifier = if (index > 0) {
                Modifier.padding(top = ListItemDefaults.SegmentedGap)
            } else {
                Modifier
            }
        ) {
            itemContent(index, count)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun <T> LazyListScope.segmentedItems(
    items: List<T>,
    key: (T) -> Any,
    contentType: Any = "segmented_item",
    itemContent: @Composable (index: Int, count: Int, item: T) -> Unit
) {
    val count = items.size
    itemsIndexed(
        items = items,
        key = { _, item -> key(item) },
        contentType = { _, _ -> contentType }
    ) { index, item ->
        Box(
            modifier = if (index > 0) {
                Modifier.padding(top = ListItemDefaults.SegmentedGap)
            } else {
                Modifier
            }
        ) {
            itemContent(index, count, item)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedGroup(
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable (index: Int, shapes: ListItemShapes) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        for (i in 0 until count) {
            content(i, ListItemDefaults.segmentedShapes(index = i, count = count))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NavSegmentedItem(
    index: Int,
    count: Int,
    title: String,
    valueText: String? = null,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    issues: List<ConfigIssue> = emptyList(),
    issuesTitle: String = title,
    onClick: () -> Unit
) {
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    SegmentedListItem(
        onClick = onClick,
        modifier = modifier,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = leadingIcon,
        supportingContent = if (!valueText.isNullOrEmpty()) {
            {
                Text(
                    text = valueText,
                    style = TabularTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else null,
        trailingContent = trailingContent ?: {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConfigIssuesAction(title = issuesTitle, issues = issues)
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RotatingRefreshIcon(
    updating: Boolean,
    contentDescription: String? = null,
    modifier: Modifier = Modifier.size(24.dp)
) {
    if (updating) {
        LoadingIndicator(modifier = modifier)
    } else {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = contentDescription,
            modifier = modifier
        )
    }
}

@Composable
fun EmptyStateIcon(
    icon: ImageVector,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.size(44.dp)
            )
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwitchSegmentedItem(
    index: Int,
    count: Int,
    title: String,
    checked: Boolean,
    valueText: String? = null,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    SegmentedListItem(
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        },
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent = if (!valueText.isNullOrEmpty()) {
            {
                Text(
                    text = valueText,
                    style = TabularTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else null,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null
            )
        }
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectedModeSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, label ->
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            FilledTonalToggleButton(
                checked = selectedIndex == index,
                onCheckedChange = {
                    if (selectedIndex != index) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(index)
                    }
                },
                shapes = shapes,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TrafficSparkline(
    history: List<SpeedPoint>,
    upColor: Color,
    downColor: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                if (history.size < 2) {
                    return@drawWithCache onDrawBehind {}
                }
                val maxVal = history.maxOf { maxOf(it.downBps, it.upBps) }.coerceAtLeast(1024L).toFloat()
                val stepX = size.width / (history.size - 1).toFloat()
                val chartHeight = size.height

                val downPath = Path()
                val downFill = Path()
                val upPath = Path()

                history.forEachIndexed { i, point ->
                    val x = i * stepX
                    val downY = chartHeight - (point.downBps / maxVal) * chartHeight * 0.92f
                    val upY = chartHeight - (point.upBps / maxVal) * chartHeight * 0.92f
                    if (i == 0) {
                        downPath.moveTo(x, downY)
                        downFill.moveTo(x, chartHeight)
                        downFill.lineTo(x, downY)
                        upPath.moveTo(x, upY)
                    } else {
                        val prevX = (i - 1) * stepX
                        val midX = (prevX + x) / 2f
                        val prevDownY = chartHeight - (history[i - 1].downBps / maxVal) * chartHeight * 0.92f
                        val prevUpY = chartHeight - (history[i - 1].upBps / maxVal) * chartHeight * 0.92f
                        downPath.cubicTo(midX, prevDownY, midX, downY, x, downY)
                        downFill.cubicTo(midX, prevDownY, midX, downY, x, downY)
                        upPath.cubicTo(midX, prevUpY, midX, upY, x, upY)
                    }
                }
                downFill.lineTo(size.width, chartHeight)
                downFill.close()

                val baselineColor = downColor.copy(alpha = 0.14f)
                val fillBrush = Brush.verticalGradient(
                    colors = listOf(downColor.copy(alpha = 0.24f), Color.Transparent)
                )
                val upStrokeColor = upColor.copy(alpha = 0.85f)
                val baselineStroke = 1.dp.toPx()
                val downStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val upStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                onDrawBehind {
                    drawLine(
                        color = baselineColor,
                        start = Offset(0f, chartHeight),
                        end = Offset(size.width, chartHeight),
                        strokeWidth = baselineStroke
                    )
                    drawPath(path = downFill, brush = fillBrush)
                    drawPath(path = downPath, color = downColor, style = downStroke)
                    drawPath(path = upPath, color = upStrokeColor, style = upStroke)
                }
            }
    )
}
