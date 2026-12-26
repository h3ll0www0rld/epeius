package com.epeius.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.ui.theme.TabularTextStyle

private data class EditableKvRow(val id: Long, val key: String, val value: String)

@Composable
fun KeyValueMapEditorDialog(
    title: String,
    keyLabel: String,
    valueLabel: String,
    entries: Map<String, String>,
    onDismiss: () -> Unit,
    onConfirm: (Map<String, String>) -> Unit
) {
    val nextId = remember(entries) { longArrayOf(0L) }
    val items = remember(entries) {
        mutableStateListOf<EditableKvRow>().apply {
            entries.forEach { (k, v) -> add(EditableKvRow(nextId[0]++, k, v)) }
        }
    }
    var keyDraft by remember { mutableStateOf("") }
    var valueDraft by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()

    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        onMove = { fromKey, toKey ->
            val fromIdx = items.indexOfFirst { it.id == fromKey }
            val toIdx = items.indexOfFirst { it.id == toKey }
            items.swapByIndex(fromIdx, toIdx)
        },
        onDragEnd = {}
    )

    val commitDraft: () -> Unit = {
        val k = keyDraft.trim()
        val v = valueDraft.trim()
        val id = editingId
        if (k.isNotEmpty() && v.isNotEmpty()) {
            val idx = if (id != null) items.indexOfFirst { it.id == id } else -1
            if (idx >= 0) {
                items[idx] = items[idx].copy(key = k, value = v)
                for (i in items.lastIndex downTo 0) {
                    if (i != idx && items[i].key == k) items.removeAt(i)
                }
            } else {
                val existingIdx = items.indexOfFirst { it.key == k }
                if (existingIdx >= 0) {
                    items[existingIdx] = items[existingIdx].copy(value = v)
                } else {
                    items.add(EditableKvRow(nextId[0]++, k, v))
                }
            }
            keyDraft = ""
            valueDraft = ""
            editingId = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text(keyLabel) },
                    singleLine = true,
                    textStyle = TabularTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = valueDraft,
                        onValueChange = { valueDraft = it },
                        label = { Text(valueLabel) },
                        singleLine = true,
                        textStyle = TabularTextStyle,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = commitDraft) {
                        Icon(
                            imageVector = if (editingId != null) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.heightIn(max = 220.dp)
                ) {
                    itemsIndexed(items, key = { _, row -> row.id }) { idx, row ->
                        val isEditing = editingId == row.id
                        val startEdit: () -> Unit = {
                            editingId = row.id
                            keyDraft = row.key
                            valueDraft = row.value
                        }
                        Row(
                            modifier = dragReorderModifier(
                                state = dragState,
                                itemKey = row.id,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(EditingRowShape)
                                    .background(
                                        if (isEditing) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else Color.Transparent
                                    )
                                    .clickable(onClick = startEdit)
                                    .padding(start = 2.dp, top = 4.dp, bottom = 4.dp)
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (items.size > 1) {
                                DragHandle(state = dragState, itemKey = row.id)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = if (items.size > 1) 2.dp else 6.dp)
                            ) {
                                Text(
                                    text = row.key,
                                    style = TabularTextStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = row.value,
                                    style = TabularTextStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = startEdit) {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            }
                            IconButton(
                                onClick = {
                                    items.removeAt(idx)
                                    if (editingId == row.id) {
                                        keyDraft = ""
                                        valueDraft = ""
                                        editingId = null
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    commitDraft()
                    val map = LinkedHashMap<String, String>(items.size)
                    items.forEach { map[it.key] = it.value }
                    onConfirm(map)
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
