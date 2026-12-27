package com.epeius.app.ui.screen.settings.sub.dns

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epeius.app.data.DnsPresets
import com.epeius.app.data.DnsProtocol
import com.epeius.app.data.DnsServerSpec
import com.epeius.app.data.DnsUrlCodec
import com.epeius.app.ui.theme.TabularTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DnsEditorSheet(
    initialUrl: String?,
    availablePolicies: List<String>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val initialSpec = remember(initialUrl) {
        if (initialUrl.isNullOrBlank()) {
            DnsServerSpec(DnsProtocol.DOH, "", path = "/dns-query")
        } else {
            DnsUrlCodec.parse(initialUrl)
        }
    }

    var rawMode by remember { mutableStateOf(false) }
    var rawText by remember(initialUrl) { mutableStateOf(initialUrl.orEmpty()) }
    var protocol by remember(initialUrl) { mutableStateOf(initialSpec.protocol) }
    var host by remember(initialUrl) { mutableStateOf(initialSpec.host) }
    var path by remember(initialUrl) { mutableStateOf(initialSpec.path) }
    var policy by remember(initialUrl) { mutableStateOf(initialSpec.policy) }
    var h3 by remember(initialUrl) { mutableStateOf(initialSpec.h3) }
    var ecs by remember(initialUrl) { mutableStateOf(initialSpec.ecs) }
    var skipCertVerify by remember(initialUrl) { mutableStateOf(initialSpec.skipCertVerify) }
    var extraParams by remember(initialUrl) { mutableStateOf(initialSpec.extraParams) }
    var advancedExpanded by remember {
        mutableStateOf(
            initialSpec.ecs.isNotBlank() ||
                initialSpec.skipCertVerify ||
                (initialSpec.protocol == DnsProtocol.DOH && initialSpec.path.isNotBlank() && initialSpec.path != "/dns-query")
        )
    }

    val currentSpec = DnsServerSpec(
        protocol = protocol,
        host = host,
        path = if (protocol == DnsProtocol.DOH) path else "",
        policy = policy,
        h3 = protocol == DnsProtocol.DOH && h3,
        ecs = ecs,
        skipCertVerify = skipCertVerify,
        extraParams = extraParams
    )
    val assembledUrl = if (rawMode) rawText.trim() else DnsUrlCodec.build(currentSpec)
    val canSave = assembledUrl.isNotBlank()

    val policyOptions = remember(availablePolicies, policy) {
        (listOf("", "DIRECT", "PROXY") + availablePolicies + listOf(policy))
            .distinct()
    }
    val supportsTls = protocol in setOf(DnsProtocol.DOH, DnsProtocol.DOT, DnsProtocol.DOQ)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialUrl == null) "添加 DNS" else "编辑 DNS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FilterChip(
                    selected = rawMode,
                    onClick = {
                        if (rawMode) {
                            val parsed = DnsUrlCodec.parse(rawText)
                            protocol = parsed.protocol
                            host = parsed.host
                            path = parsed.path
                            policy = parsed.policy
                            h3 = parsed.h3
                            ecs = parsed.ecs
                            skipCertVerify = parsed.skipCertVerify
                            extraParams = parsed.extraParams
                            rawMode = false
                        } else {
                            rawText = DnsUrlCodec.build(currentSpec)
                            rawMode = true
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("原始 URL") }
                )
            }

            if (rawMode) {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("DNS URL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = TabularTextStyle.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DnsPresets, key = { it.label }) { preset ->
                        FilterChip(
                            selected = protocol == preset.spec.protocol && host == preset.spec.host,
                            onClick = {
                                protocol = preset.spec.protocol
                                host = preset.spec.host
                                path = preset.spec.path
                                h3 = preset.spec.h3
                                skipCertVerify = false
                                extraParams = emptyMap()
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DnsProtocol.entries, key = { it.name }) { proto ->
                        FilterChip(
                            selected = protocol == proto,
                            onClick = {
                                protocol = proto
                                if (proto == DnsProtocol.DOH && path.isBlank()) {
                                    path = "/dns-query"
                                }
                                if (proto == DnsProtocol.DHCP && host.isBlank()) {
                                    host = "system"
                                }
                            },
                            label = { Text(proto.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("主机 / IP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = TabularTextStyle.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(policyOptions, key = { it.ifEmpty { "__default__" } }) { p ->
                        FilterChip(
                            selected = policy == p,
                            onClick = { policy = p },
                            label = { Text(if (p.isEmpty()) "默认" else p, maxLines = 1) }
                        )
                    }
                }

                if (protocol == DnsProtocol.DOH) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        onClick = { h3 = !h3 },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("HTTP/3 (h3=true)", style = TabularTextStyle)
                            Switch(checked = h3, onCheckedChange = { h3 = it })
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { advancedExpanded = !advancedExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("高级", style = MaterialTheme.typography.labelLarge)
                        Icon(
                            imageVector = if (advancedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }
                }

                AnimatedVisibility(visible = advancedExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (protocol == DnsProtocol.DOH) {
                            OutlinedTextField(
                                value = path,
                                onValueChange = { path = it },
                                label = { Text("path") },
                                singleLine = true,
                                textStyle = TabularTextStyle.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = ecs,
                            onValueChange = { ecs = it },
                            label = { Text("ecs") },
                            singleLine = true,
                            textStyle = TabularTextStyle.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (supportsTls) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                onClick = { skipCertVerify = !skipCertVerify },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("skip-cert-verify", style = TabularTextStyle)
                                    Switch(checked = skipCertVerify, onCheckedChange = { skipCertVerify = it })
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = assembledUrl.ifEmpty { "--" },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (initialUrl != null && onDelete != null) {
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
                    onClick = { onSave(assembledUrl) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("保存")
                }
            }
        }
    }
}
