package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.DragHandle
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.KeyValueEntryDialog
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.dragReorderModifier
import com.epeius.app.ui.components.rememberLazyListDragReorderState
import com.epeius.app.ui.components.swapByIndex

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HostsConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val entries = remember(settings.hosts) { settings.hosts.entries.map { it.key to it.value } }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val working = remember { mutableStateListOf<Pair<String, String>>() }

    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val dragState = rememberLazyListDragReorderState(
        listState = listState,
        onMove = { fromKey, toKey ->
            val fromIdx = working.indexOfFirst { it.first == fromKey }
            val toIdx = working.indexOfFirst { it.first == toKey }
            working.swapByIndex(fromIdx, toIdx)
        },
        onDragEnd = {
            val ordered = LinkedHashMap<String, String>(working.size)
            working.forEach { (k, v) -> ordered[k] = v }
            viewModel.updateSettings { it.copy(hosts = ordered) }
        }
    )

    LaunchedEffect(entries, dragState.draggingKey) {
        if (dragState.draggingKey == null) {
            working.clear()
            working.addAll(entries)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
        if (working.isEmpty()) {
            EmptyStateIcon(
                icon = Icons.Rounded.Public,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp)
            ) {
                itemsIndexed(
                    items = working,
                    key = { _, e -> e.first },
                    contentType = { _, _ -> "host_item" }
                ) { index, (domain, ip) ->
                    Box(
                        modifier = dragReorderModifier(dragState, domain)
                            .then(if (index > 0) Modifier.padding(top = ListItemDefaults.SegmentedGap) else Modifier)
                    ) {
                        NavSegmentedItem(
                            index = index,
                            count = working.size,
                            title = domain,
                            valueText = ip,
                            leadingIcon = if (working.size > 1) {
                                { DragHandle(state = dragState, itemKey = domain) }
                            } else null,
                            onClick = { editingPair = domain to ip }
                        )
                    }
                }
                item(key = "bottom_spacer") { Spacer(modifier = Modifier.navigationBarsPadding()) }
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
                    val next = LinkedHashMap<String, String>()
                    state.hosts.forEach { (ek, ev) ->
                        if (ek == oldKey) next[k] = v else if (ek != k) next[ek] = ev
                    }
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
