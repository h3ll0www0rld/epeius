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
import androidx.compose.foundation.shape.RoundedCornerShape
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

private val EditingRowShape = RoundedCornerShape(8.dp)

@Composable
fun StringListEditorDialog(
    title: String,
    items: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val editable = remember(items) { mutableStateListOf<String>().apply { addAll(items) } }
    var draft by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    val commitDraft: () -> Unit = {
        val trimmed = draft.trim()
        val idx = editingIndex
        if (trimmed.isNotEmpty()) {
            if (idx != null && idx in editable.indices) {
                editable[idx] = trimmed
            } else {
                editable.add(trimmed)
            }
            draft = ""
            editingIndex = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = TabularTextStyle,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = commitDraft) {
                        Icon(
                            imageVector = if (editingIndex != null) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null
                        )
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    itemsIndexed(editable) { idx, entry ->
                        val isEditing = editingIndex == idx
                        val startEdit: () -> Unit = {
                            editingIndex = idx
                            draft = entry
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(EditingRowShape)
                                .background(
                                    if (isEditing) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable(onClick = startEdit)
                                .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry,
                                style = TabularTextStyle,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = startEdit) {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            }
                            IconButton(
                                onClick = {
                                    editable.removeAt(idx)
                                    val cur = editingIndex
                                    if (cur != null) {
                                        editingIndex = when {
                                            cur == idx -> {
                                                draft = ""
                                                null
                                            }
                                            cur > idx -> cur - 1
                                            else -> cur
                                        }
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
                    onConfirm(editable.toList())
                }
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
fun KeyValueMapEditorDialog(
    title: String,
    keyLabel: String,
    valueLabel: String,
    entries: Map<String, String>,
    onDismiss: () -> Unit,
    onConfirm: (Map<String, String>) -> Unit
) {
    val items = remember(entries) {
        mutableStateListOf<Pair<String, String>>().apply {
            entries.forEach { (k, v) -> add(k to v) }
        }
    }
    var keyDraft by remember { mutableStateOf("") }
    var valueDraft by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    val commitDraft: () -> Unit = {
        val k = keyDraft.trim()
        val v = valueDraft.trim()
        val idx = editingIndex
        if (k.isNotEmpty() && v.isNotEmpty()) {
            if (idx != null && idx in items.indices) {
                items[idx] = k to v
                for (i in items.lastIndex downTo 0) {
                    if (i != idx && items[i].first == k) {
                        items.removeAt(i)
                    }
                }
            } else {
                val existingIdx = items.indexOfFirst { it.first == k }
                if (existingIdx >= 0) items[existingIdx] = k to v else items.add(k to v)
            }
            keyDraft = ""
            valueDraft = ""
            editingIndex = null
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
                            imageVector = if (editingIndex != null) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null
                        )
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    itemsIndexed(items) { idx, pair ->
                        val isEditing = editingIndex == idx
                        val startEdit: () -> Unit = {
                            editingIndex = idx
                            keyDraft = pair.first
                            valueDraft = pair.second
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(EditingRowShape)
                                .background(
                                    if (isEditing) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable(onClick = startEdit)
                                .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pair.first,
                                    style = TabularTextStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pair.second,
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
                                    val cur = editingIndex
                                    if (cur != null) {
                                        editingIndex = when {
                                            cur == idx -> {
                                                keyDraft = ""
                                                valueDraft = ""
                                                null
                                            }
                                            cur > idx -> cur - 1
                                            else -> cur
                                        }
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
                    val map = linkedMapOf<String, String>()
                    items.forEach { (k, v) -> map[k] = v }
                    onConfirm(map)
                }
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
