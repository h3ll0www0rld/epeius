package com.epeius.app.ui.screen.settings.sub.dns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.epeius.app.ui.components.ColumnDragHandle
import com.epeius.app.ui.components.columnDragReorderItem
import com.epeius.app.ui.components.rememberColumnDragReorderState
import com.epeius.app.ui.components.swapByIndex
import com.epeius.app.ui.theme.TabularTextStyle

private data class KeyedServerUrl(val id: Long, val url: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DnsPolicyEditorSheet(
    initialKey: String,
    initialValue: String,
    availablePolicies: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var domain by remember(initialKey) { mutableStateOf(initialKey) }
    val nextId = remember(initialValue) { longArrayOf(0L) }
    val servers = remember(initialValue) {
        mutableStateListOf<KeyedServerUrl>().apply {
            initialValue.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { add(KeyedServerUrl(nextId[0]++, it)) }
        }
    }
    var editingServerIndex by remember { mutableStateOf<Int?>(null) }
    var showAddServer by remember { mutableStateOf(false) }

    val dragState = rememberColumnDragReorderState { fromKey, toKey ->
        val fromIdx = servers.indexOfFirst { it.id == fromKey }
        val toIdx = servers.indexOfFirst { it.id == toKey }
        servers.swapByIndex(fromIdx, toIdx)
    }

    val canSave = domain.isNotBlank() && servers.isNotEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialKey.isEmpty()) "添加策略" else "编辑策略",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = domain,
                onValueChange = { domain = it },
                label = { Text("域名 / GeoSite") },
                singleLine = true,
                textStyle = TabularTextStyle,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DNS 服务器",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalIconButton(
                    onClick = { showAddServer = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                servers.forEachIndexed { idx, entry ->
                    DnsServerCard(
                        rawUrl = entry.url,
                        onClick = { editingServerIndex = idx },
                        dragHandle = if (servers.size > 1) {
                            { ColumnDragHandle(state = dragState, itemKey = entry.id) }
                        } else null,
                        modifier = Modifier.columnDragReorderItem(dragState, entry.id)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (initialKey.isNotEmpty() && onDelete != null) {
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("删除")
                    }
                }
                Button(
                    enabled = canSave,
                    onClick = { onSave(domain.trim(), servers.joinToString(",") { it.url }) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("保存")
                }
            }
        }
    }

    if (showAddServer) {
        DnsEditorSheet(
            initialUrl = null,
            availablePolicies = availablePolicies,
            onDismiss = { showAddServer = false },
            onSave = { url ->
                servers.add(KeyedServerUrl(nextId[0]++, url))
                showAddServer = false
            }
        )
    }

    editingServerIndex?.let { idx ->
        val current = servers.getOrNull(idx) ?: return@let
        DnsEditorSheet(
            initialUrl = current.url,
            availablePolicies = availablePolicies,
            onDismiss = { editingServerIndex = null },
            onSave = { url ->
                if (idx in servers.indices) servers[idx] = current.copy(url = url)
                editingServerIndex = null
            },
            onDelete = {
                if (idx in servers.indices) servers.removeAt(idx)
                editingServerIndex = null
            }
        )
    }
}
