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

internal val EditingRowShape = RoundedCornerShape(8.dp)

private data class EditableStringRow(val id: Long, val value: String)

@Composable
fun StringListEditorDialog(
    title: String,
    items: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val nextId = remember(items) { longArrayOf(0L) }
    val editable = remember(items) {
        mutableStateListOf<EditableStringRow>().apply {
            items.forEach { add(EditableStringRow(nextId[0]++, it)) }
        }
    }
    var draft by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()

    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        onMove = { fromKey, toKey ->
            val fromIdx = editable.indexOfFirst { it.id == fromKey }
            val toIdx = editable.indexOfFirst { it.id == toKey }
            editable.swapByIndex(fromIdx, toIdx)
        },
        onDragEnd = {}
    )

    val commitDraft: () -> Unit = {
        val trimmed = draft.trim()
        val id = editingId
        if (trimmed.isNotEmpty()) {
            val idx = if (id != null) editable.indexOfFirst { it.id == id } else -1
            if (idx >= 0) {
                editable[idx] = editable[idx].copy(value = trimmed)
            } else {
                editable.add(EditableStringRow(nextId[0]++, trimmed))
            }
            draft = ""
            editingId = null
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
                            imageVector = if (editingId != null) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.heightIn(max = 240.dp)
                ) {
                    itemsIndexed(editable, key = { _, row -> row.id }) { idx, row ->
                        val isEditing = editingId == row.id
                        val startEdit: () -> Unit = {
                            editingId = row.id
                            draft = row.value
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
                                    .padding(start = 2.dp, top = 2.dp, bottom = 2.dp)
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (editable.size > 1) {
                                DragHandle(state = dragState, itemKey = row.id)
                            }
                            Text(
                                text = row.value,
                                style = TabularTextStyle,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = if (editable.size > 1) 2.dp else 6.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = startEdit) {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            }
                            IconButton(
                                onClick = {
                                    editable.removeAt(idx)
                                    if (editingId == row.id) {
                                        draft = ""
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
                    onConfirm(editable.map { it.value })
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
