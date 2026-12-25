package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.KeyValueEntryDialog
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.segmentedItems

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostsConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val entries = settings.hosts.entries.toList()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("静态 Hosts") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.navigationBarsPadding()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
    ) { innerPadding ->
        if (entries.isEmpty()) {
            EmptyStateIcon(
                icon = Icons.Rounded.Public,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp)
            ) {
                segmentedItems(
                    items = entries,
                    key = { it.key },
                    contentType = "host_item"
                ) { index, count, entry ->
                    val (domain, ip) = entry
                    NavSegmentedItem(
                        index = index,
                        count = count,
                        title = domain,
                        valueText = ip,
                        onClick = { editingPair = domain to ip }
                    )
                }
                item { Spacer(modifier = Modifier.navigationBarsPadding()) }
            }
        }
    }

    if (showAddDialog) {
        KeyValueEntryDialog(
            title = "静态 Hosts",
            keyLabel = "域名",
            valueLabel = "地址",
            onDismiss = { showAddDialog = false },
            onConfirm = { k, v ->
                viewModel.updateSettings { state ->
                    val next = LinkedHashMap(state.hosts)
                    next[k] = v
                    state.copy(hosts = next)
                }
                showAddDialog = false
            }
        )
    }

    editingPair?.let { (oldKey, oldValue) ->
        KeyValueEntryDialog(
            title = "静态 Hosts",
            keyLabel = "域名",
            valueLabel = "地址",
            initialKey = oldKey,
            initialValue = oldValue,
            onDismiss = { editingPair = null },
            onConfirm = { k, v ->
                viewModel.updateSettings { state ->
                    val next = LinkedHashMap(state.hosts)
                    if (k != oldKey) next.remove(oldKey)
                    next[k] = v
                    state.copy(hosts = next)
                }
                editingPair = null
            },
            onDelete = {
                viewModel.updateSettings { state ->
                    val next = LinkedHashMap(state.hosts)
                    next.remove(oldKey)
                    state.copy(hosts = next)
                }
                editingPair = null
            }
        )
    }
}
