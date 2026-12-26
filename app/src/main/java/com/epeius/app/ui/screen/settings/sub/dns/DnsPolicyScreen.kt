package com.epeius.app.ui.screen.settings.sub.dns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.DnsUrlCodec
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.DragHandle
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.ErrorSnackbarEffect
import com.epeius.app.ui.components.InstrumentCardShape
import com.epeius.app.ui.components.MonospaceBadge
import com.epeius.app.ui.components.dragReorderModifier
import com.epeius.app.ui.components.rememberLazyListDragReorderState
import com.epeius.app.ui.components.swapByIndex
import com.epeius.app.ui.theme.TabularTextStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DnsPolicyScreen(
    viewModel: EpeiusViewModel,
    isProxyPolicy: Boolean,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val groupConfigs by viewModel.proxyGroupConfigs.collectAsStateWithLifecycle()
    val proxyGroups by viewModel.proxyGroups.collectAsStateWithLifecycle()

    val policyMap = if (isProxyPolicy) settings.dns.proxyServerNameserverPolicy else settings.dns.nameserverPolicy
    val entries = remember(policyMap) { policyMap.entries.map { it.key to it.value } }
    val availablePolicies = remember(groupConfigs, proxyGroups) {
        (groupConfigs.map { it.name } + proxyGroups.map { it.name }).distinct()
    }

    var query by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<Pair<String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val working = remember { mutableStateListOf<Pair<String, String>>() }

    ErrorSnackbarEffect(viewModel, snackbarHostState)

    val saveMap: (Map<String, String>) -> Unit = { next ->
        viewModel.updateSettings { state ->
            val dns = if (isProxyPolicy) {
                state.dns.copy(proxyServerNameserverPolicy = next)
            } else {
                state.dns.copy(nameserverPolicy = next)
            }
            state.copy(dns = dns)
        }
    }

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
            saveMap(ordered)
        }
    )

    LaunchedEffect(entries, dragState.draggingKey) {
        if (dragState.draggingKey == null) {
            working.clear()
            working.addAll(entries)
        }
    }

    val trimmed = query.trim()
    val canDrag = trimmed.isEmpty() && working.size > 1
    val filtered = remember(working.toList(), trimmed) {
        if (trimmed.isEmpty()) working.toList() else working.filter {
            it.first.contains(trimmed, ignoreCase = true) || it.second.contains(trimmed, ignoreCase = true)
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(if (isProxyPolicy) "节点 DNS 策略" else "分流策略") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "${filtered.size}",
                            style = TabularTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier.navigationBarsPadding()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CompactSearchPill(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (filtered.isEmpty()) {
                EmptyStateIcon(icon = Icons.Rounded.Dns)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.first }) { (domain, value) ->
                        val parsedServers = remember(value) {
                            value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                                .map { DnsUrlCodec.parse(it) }
                        }
                        Surface(
                            onClick = { editingEntry = domain to value },
                            shape = InstrumentCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = dragReorderModifier(
                                state = dragState,
                                itemKey = domain,
                                modifier = Modifier.fillMaxWidth()
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (canDrag) 6.dp else 14.dp,
                                        end = 14.dp,
                                        top = 11.dp,
                                        bottom = 11.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (canDrag) {
                                    DragHandle(state = dragState, itemKey = domain)
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = domain,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        parsedServers.forEach { spec ->
                                            MonospaceBadge(
                                                text = "${spec.protocol.label} ${spec.host}",
                                                accent = spec.h3
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "bottom_spacer") { Spacer(modifier = Modifier.navigationBarsPadding()) }
                }
            }
        }
    }

    if (showAddSheet) {
        DnsPolicyEditorSheet(
            initialKey = "",
            initialValue = "",
            availablePolicies = availablePolicies,
            onDismiss = { showAddSheet = false },
            onSave = { k, v ->
                saveMap(LinkedHashMap(policyMap).apply { put(k, v) })
                showAddSheet = false
            }
        )
    }

    editingEntry?.let { (oldKey, oldValue) ->
        DnsPolicyEditorSheet(
            initialKey = oldKey,
            initialValue = oldValue,
            availablePolicies = availablePolicies,
            onDismiss = { editingEntry = null },
            onSave = { k, v ->
                val next = LinkedHashMap<String, String>()
                policyMap.forEach { (ek, ev) ->
                    if (ek == oldKey) next[k] = v else if (ek != k) next[ek] = ev
                }
                saveMap(next)
                editingEntry = null
            },
            onDelete = {
                saveMap(LinkedHashMap(policyMap).apply { remove(oldKey) })
                editingEntry = null
            }
        )
    }
}
