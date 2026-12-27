package com.epeius.app.ui.screen.settings.sub.rules

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.RuleCodec
import com.epeius.app.data.model.InstalledAppUi
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.ConnectedModeSelector
import com.epeius.app.ui.theme.TabularTextStyle

private val DefaultRuleTypes = listOf(
    "DOMAIN-SUFFIX",
    "DOMAIN",
    "DOMAIN-KEYWORD",
    "IP-CIDR",
    "PROCESS-NAME",
    "RULE-SET",
    "MATCH"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RuleEditorSheet(
    initialType: String = "DOMAIN-SUFFIX",
    initialPayload: String = "",
    initialProxy: String = "DIRECT",
    initialNoResolve: Boolean = false,
    isEditMode: Boolean,
    availablePolicies: List<String>,
    ruleProviderNames: List<String>,
    installedApps: List<InstalledAppUi>,
    appsLoading: Boolean,
    onEnsureAppsLoaded: () -> Unit,
    getCachedAppIcon: (String) -> ImageBitmap?,
    loadAppIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onSave: (ruleString: String, insertTop: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val normInitialType = initialType.uppercase().ifBlank { "DOMAIN-SUFFIX" }
    var ruleType by remember(normInitialType) { mutableStateOf(normInitialType) }
    var payload by remember(initialPayload) { mutableStateOf(initialPayload) }
    var proxy by remember(initialProxy, availablePolicies) {
        mutableStateOf(
            initialProxy.ifBlank { availablePolicies.firstOrNull() ?: "DIRECT" }
        )
    }
    var noResolve by remember(initialNoResolve) { mutableStateOf(initialNoResolve) }
    var insertPos by remember { mutableIntStateOf(0) }
    var showAppPicker by remember { mutableStateOf(false) }

    val typeOptions = remember(normInitialType) {
        if (normInitialType in DefaultRuleTypes) DefaultRuleTypes else listOf(normInitialType) + DefaultRuleTypes
    }
    val policyOptions = remember(availablePolicies, proxy) {
        (listOf("DIRECT", "REJECT") + availablePolicies + listOf(proxy))
            .filter { it.isNotBlank() }
            .distinct()
    }
    val isMatch = ruleType == "MATCH"
    val showNoResolve = RuleCodec.supportsNoResolve(ruleType)
    val canSave = proxy.isNotBlank() && (isMatch || payload.isNotBlank())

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
                text = if (isEditMode) "编辑规则" else "添加规则",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(typeOptions, key = { it }) { t ->
                    FilterChip(
                        selected = ruleType == t,
                        onClick = { ruleType = t },
                        label = { Text(t, maxLines = 1) }
                    )
                }
            }

            if (!isMatch) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = payload,
                        onValueChange = { payload = it },
                        label = { Text("匹配值") },
                        singleLine = true,
                        textStyle = TabularTextStyle,
                        modifier = Modifier.weight(1f)
                    )
                    if (ruleType == "PROCESS-NAME") {
                        FilledTonalButton(
                            onClick = {
                                onEnsureAppsLoaded()
                                showAppPicker = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("选择应用", maxLines = 1)
                        }
                    }
                }
            }

            if (ruleType == "RULE-SET" && ruleProviderNames.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ruleProviderNames, key = { it }) { rpName ->
                        FilterChip(
                            selected = payload == rpName,
                            onClick = { payload = rpName },
                            label = { Text(rpName, maxLines = 1) }
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(policyOptions, key = { it }) { p ->
                    FilterChip(
                        selected = proxy == p,
                        onClick = { proxy = p },
                        label = { Text(p, maxLines = 1) }
                    )
                }
            }

            if (showNoResolve) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = { noResolve = !noResolve },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("no-resolve", style = TabularTextStyle)
                        Switch(checked = noResolve, onCheckedChange = { noResolve = it })
                    }
                }
            }

            if (!isEditMode) {
                ConnectedModeSelector(
                    options = listOf("顶部", "MATCH 之前"),
                    selectedIndex = insertPos,
                    onSelect = { insertPos = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isEditMode && onDelete != null) {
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
                    onClick = {
                        val ruleStr = RuleCodec.formatRuleString(
                            type = ruleType,
                            payload = payload,
                            proxy = proxy,
                            noResolve = showNoResolve && noResolve
                        )
                        onSave(ruleStr, insertPos == 0)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("保存")
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            apps = installedApps,
            loading = appsLoading,
            onEnsureLoaded = onEnsureAppsLoaded,
            getCachedAppIcon = getCachedAppIcon,
            loadAppIcon = loadAppIcon,
            onDismiss = { showAppPicker = false },
            onSelect = { pkg ->
                payload = pkg
                showAppPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppPickerDialog(
    apps: List<InstalledAppUi>,
    loading: Boolean,
    onEnsureLoaded: () -> Unit,
    getCachedAppIcon: (String) -> ImageBitmap?,
    loadAppIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onEnsureLoaded() }

    val filtered = remember(apps, query, showSystem) {
        val q = query.trim()
        apps.filter { app ->
            (showSystem || !app.isSystemApp) && (
                q.isEmpty() ||
                    app.label.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true)
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择应用", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSearchPill(query = query, onQueryChange = { query = it })
                FilterChip(
                    selected = showSystem,
                    onClick = { showSystem = !showSystem },
                    label = { Text("系统应用") }
                )
                if (loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val icon by produceState(
                                initialValue = getCachedAppIcon(app.packageName),
                                key1 = app.packageName
                            ) {
                                if (value == null) value = loadAppIcon(app.packageName)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelect(app.packageName) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bmp = icon
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = TabularTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
