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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.InstrumentCardShape
import com.epeius.app.ui.components.MonospaceBadge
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
    val entries = remember(policyMap) { policyMap.entries.toList() }
    val availablePolicies = remember(groupConfigs, proxyGroups) {
        (groupConfigs.map { it.name } + proxyGroups.map { it.name }).distinct()
    }

    var query by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filtered = remember(entries, query) {
        val q = query.trim()
        if (q.isEmpty()) entries else entries.filter {
            it.key.contains(q, ignoreCase = true) || it.value.contains(q, ignoreCase = true)
        }
    }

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

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.key }) { (domain, value) ->
                        val parsedServers = remember(value) {
                            value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                                .map { DnsUrlCodec.parse(it) }
                        }
                        Surface(
                            onClick = { editingEntry = domain to value },
                            shape = InstrumentCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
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
                    item { Spacer(modifier = Modifier.navigationBarsPadding()) }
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
                saveMap(LinkedHashMap(policyMap).apply {
                    if (k != oldKey) remove(oldKey)
                    put(k, v)
                })
                editingEntry = null
            },
            onDelete = {
                saveMap(LinkedHashMap(policyMap).apply { remove(oldKey) })
                editingEntry = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DnsPolicyEditorSheet(
    initialKey: String,
    initialValue: String,
    availablePolicies: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var domain by remember(initialKey) { mutableStateOf(initialKey) }
    val servers = remember(initialValue) {
        mutableStateListOf<String>().apply {
            addAll(initialValue.split(',').map { it.trim() }.filter { it.isNotEmpty() })
        }
    }
    var editingServerIndex by remember { mutableStateOf<Int?>(null) }
    var showAddServer by remember { mutableStateOf(false) }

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

            servers.forEachIndexed { idx, url ->
                DnsServerCard(
                    rawUrl = url,
                    onClick = { editingServerIndex = idx }
                )
            }

            Button(
                enabled = canSave,
                onClick = { onSave(domain.trim(), servers.joinToString(",")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存")
            }

            if (initialKey.isNotEmpty() && onDelete != null) {
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("删除")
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
                servers.add(url)
                showAddServer = false
            }
        )
    }

    editingServerIndex?.let { idx ->
        val current = servers.getOrNull(idx) ?: return@let
        DnsEditorSheet(
            initialUrl = current,
            availablePolicies = availablePolicies,
            onDismiss = { editingServerIndex = null },
            onSave = { url ->
                if (idx in servers.indices) servers[idx] = url
                editingServerIndex = null
            },
            onDelete = {
                if (idx in servers.indices) servers.removeAt(idx)
                editingServerIndex = null
            }
        )
    }
}
