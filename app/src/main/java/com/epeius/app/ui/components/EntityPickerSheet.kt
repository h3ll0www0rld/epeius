package com.epeius.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.ui.theme.TabularTextStyle

private val PickerRowShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiEntityPickerSheet(
    title: String,
    candidates: List<String>,
    selected: List<String>,
    reorderable: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val candidateSet = remember(candidates) { candidates.toSet() }
    val staleSelected = remember(selected, candidateSet) {
        selected.filter { it !in candidateSet }.distinct()
    }
    val chosen = remember(selected) {
        mutableStateListOf<String>().apply { addAll(selected.distinct()) }
    }
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val canDrag = reorderable && query.isBlank() && chosen.size > 1
    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        canSwap = { fromKey, toKey ->
            fromKey.toString().startsWith("sel|") && toKey.toString().startsWith("sel|")
        },
        onMove = { fromKey, toKey ->
            val fromItem = fromKey.toString().removePrefix("sel|")
            val toItem = toKey.toString().removePrefix("sel|")
            chosen.swapByIndex(chosen.indexOf(fromItem), chosen.indexOf(toItem))
        },
        onDragEnd = {}
    )

    val filteredAll = remember(candidates, staleSelected, query) {
        val all = (staleSelected + candidates).distinct()
        val q = query.trim()
        if (q.isEmpty()) all else all.filter { it.contains(q, ignoreCase = true) }
    }
    val unselected = remember(candidates, chosen.toList(), query) {
        val chosenSet = chosen.toSet()
        candidates.distinct().filter { it !in chosenSet }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "${chosen.size}",
                        style = TabularTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            CompactSearchPill(query = query, onQueryChange = { query = it })

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (reorderable && query.isBlank()) {
                    items(chosen, key = { "sel|$it" }) { item ->
                        val itemKey = "sel|$item"
                        PickerRow(
                            label = item,
                            selected = true,
                            isStale = item !in candidateSet,
                            dragHandle = if (canDrag) {
                                { DragHandle(state = dragState, itemKey = itemKey) }
                            } else null,
                            onClick = { chosen.remove(item) },
                            modifier = dragReorderModifier(dragState, itemKey)
                        )
                    }
                    items(unselected, key = { "uns|$it" }) { item ->
                        PickerRow(
                            label = item,
                            selected = false,
                            isStale = false,
                            onClick = { chosen.add(item) }
                        )
                    }
                } else {
                    items(filteredAll, key = { "flt|$it" }) { item ->
                        val isSelected = item in chosen
                        PickerRow(
                            label = item,
                            selected = isSelected,
                            isStale = item !in candidateSet,
                            onClick = {
                                if (isSelected) chosen.remove(item) else chosen.add(item)
                            }
                        )
                    }
                }
            }

            Button(
                onClick = { onConfirm(chosen.toList()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("完成")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleEntityPickerSheet(
    title: String,
    candidates: List<String>,
    selected: String,
    emptyLabel: String? = null,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val candidateSet = remember(candidates) { candidates.toSet() }
    var query by remember { mutableStateOf("") }

    val filtered = remember(candidates, query, emptyLabel) {
        val q = query.trim()
        val base = candidates.distinct()
        val matched = if (q.isEmpty()) base else base.filter { it.contains(q, ignoreCase = true) }
        if (emptyLabel != null && (q.isEmpty() || emptyLabel.contains(q, ignoreCase = true))) {
            listOf("") + matched
        } else {
            matched
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            CompactSearchPill(query = query, onQueryChange = { query = it })

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp, max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.ifEmpty { "__empty__" } }) { item ->
                    val label = if (item.isEmpty()) (emptyLabel ?: "") else item
                    val isSelected = selected == item
                    val isStale = item.isNotEmpty() && item !in candidateSet
                    PickerRow(
                        label = label,
                        selected = isSelected,
                        isStale = isStale,
                        onClick = {
                            onSelect(item)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerRow(
    label: String,
    selected: Boolean,
    isStale: Boolean,
    dragHandle: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isStale && selected -> MaterialTheme.colorScheme.errorContainer
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = when {
        isStale && selected -> MaterialTheme.colorScheme.onErrorContainer
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        isStale && selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        else -> null
    }

    Surface(
        onClick = onClick,
        shape = PickerRowShape,
        color = bg,
        border = border,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (dragHandle != null) 6.dp else 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dragHandle != null) {
                dragHandle()
                Spacer(modifier = Modifier.width(4.dp))
            }
            if (isStale) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = TabularTextStyle.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
