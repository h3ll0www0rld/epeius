package com.epeius.app.ui.screen.settings.sub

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
import com.epeius.app.data.model.ProxyGroupConfig
import com.epeius.app.data.model.ProxyNameReplaceRule
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.data.model.ProxyProviderUi
import com.epeius.app.ui.components.DragHandle
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SingleEntityPickerSheet
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.dragReorderModifier
import com.epeius.app.ui.components.rememberLazyListDragReorderState
import com.epeius.app.ui.components.swapByIndex
import com.epeius.app.ui.theme.TabularTextStyle

private val TriStateOptions = listOf("不覆写", "开启", "关闭")
private val IpVersionOptions = listOf("不覆写", "dual", "ipv4", "ipv6", "ipv4-prefer", "ipv6-prefer")
private val ReplaceRowShape = RoundedCornerShape(8.dp)

internal fun triStateLabel(value: Boolean?): String = when (value) {
    true -> "开启"
    false -> "关闭"
    null -> "不覆写"
}

private fun parseTriState(label: String): Boolean? = when (label) {
    "开启" -> true
    "关闭" -> false
    else -> null
}

@Composable
internal fun ProxyProviderEditorDialogs(
    draft: ProxyProviderUi,
    groupConfigs: List<ProxyGroupConfig>,
    customProxies: List<ProxyNodeConfig>,
    activeChoice: String?,
    activeText: String?,
    activeSpecial: String?,
    onDraftChange: (ProxyProviderUi) -> Unit,
    onDismissChoice: () -> Unit,
    onDismissText: () -> Unit,
    onDismissSpecial: () -> Unit
) {
    val ov = draft.override

    when (activeChoice) {
        "type" -> SingleChoiceDialog("类型", listOf("http", "file"), draft.vehicleType, onDismissChoice) {
            onDraftChange(draft.copy(vehicleType = it))
        }
        "ipVersion" -> SingleChoiceDialog("IP 版本", IpVersionOptions, ov.ipVersion.ifEmpty { "不覆写" }, onDismissChoice) {
            onDraftChange(draft.copy(override = ov.copy(ipVersion = if (it == "不覆写") "" else it)))
        }
        "udp" -> SingleChoiceDialog("UDP", TriStateOptions, triStateLabel(ov.udp), onDismissChoice) {
            onDraftChange(draft.copy(override = ov.copy(udp = parseTriState(it))))
        }
        "udpOverTcp" -> SingleChoiceDialog("UDP over TCP", TriStateOptions, triStateLabel(ov.udpOverTcp), onDismissChoice) {
            onDraftChange(draft.copy(override = ov.copy(udpOverTcp = parseTriState(it))))
        }
        "tfo" -> SingleChoiceDialog("TCP Fast Open", TriStateOptions, triStateLabel(ov.tfo), onDismissChoice) {
            onDraftChange(draft.copy(override = ov.copy(tfo = parseTriState(it))))
        }
        "skipCertVerify" -> SingleChoiceDialog("跳过证书校验", TriStateOptions, triStateLabel(ov.skipCertVerify), onDismissChoice) {
            onDraftChange(draft.copy(override = ov.copy(skipCertVerify = parseTriState(it))))
        }
    }

    when (activeText) {
        "name" -> TextValueDialog("名称", draft.name, onDismiss = onDismissText) {
            onDraftChange(draft.copy(name = it)); onDismissText()
        }
        "url" -> TextValueDialog("订阅地址", draft.url, onDismiss = onDismissText) {
            onDraftChange(draft.copy(url = it)); onDismissText()
        }
        "path" -> TextValueDialog("文件路径", draft.path, onDismiss = onDismissText) {
            onDraftChange(draft.copy(path = it)); onDismissText()
        }
        "interval" -> TextValueDialog("更新间隔", draft.interval.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(interval = it)) }
            onDismissText()
        }
        "healthCheckUrl" -> TextValueDialog("检测地址", draft.healthCheckUrl, onDismiss = onDismissText) {
            onDraftChange(draft.copy(healthCheckUrl = it)); onDismissText()
        }
        "healthCheckInterval" -> TextValueDialog("检测间隔", draft.healthCheckInterval.toString(), isNumber = true, onDismiss = onDismissText) { v ->
            v.toIntOrNull()?.takeIf { it > 0 }?.let { onDraftChange(draft.copy(healthCheckInterval = it)) }
            onDismissText()
        }
        "filter" -> TextValueDialog("包含正则", draft.filter, onDismiss = onDismissText) {
            onDraftChange(draft.copy(filter = it)); onDismissText()
        }
        "excludeFilter" -> TextValueDialog("排除正则", draft.excludeFilter, onDismiss = onDismissText) {
            onDraftChange(draft.copy(excludeFilter = it)); onDismissText()
        }
        "additionalPrefix" -> TextValueDialog("节点名前缀", ov.additionalPrefix, onDismiss = onDismissText) {
            onDraftChange(draft.copy(override = ov.copy(additionalPrefix = it))); onDismissText()
        }
        "additionalSuffix" -> TextValueDialog("节点名后缀", ov.additionalSuffix, onDismiss = onDismissText) {
            onDraftChange(draft.copy(override = ov.copy(additionalSuffix = it))); onDismissText()
        }
        "nameCertVerify" -> TextValueDialog("证书校验域名", ov.nameCertVerify, onDismiss = onDismissText) {
            onDraftChange(draft.copy(override = ov.copy(nameCertVerify = it))); onDismissText()
        }
        "up" -> TextValueDialog("上行带宽", ov.up, onDismiss = onDismissText) {
            onDraftChange(draft.copy(override = ov.copy(up = it))); onDismissText()
        }
        "down" -> TextValueDialog("下行带宽", ov.down, onDismiss = onDismissText) {
            onDraftChange(draft.copy(override = ov.copy(down = it))); onDismissText()
        }
    }

    when (activeSpecial) {
        "proxy" -> {
            val candidates = remember(groupConfigs, customProxies) {
                (listOf("DIRECT") + groupConfigs.map { it.name } + customProxies.map { it.name }).distinct()
            }
            SingleEntityPickerSheet(
                title = "下载代理",
                candidates = candidates,
                selected = draft.proxy,
                emptyLabel = "默认",
                onDismiss = onDismissSpecial,
                onSelect = { onDraftChange(draft.copy(proxy = it)) }
            )
        }
        "dialerProxy" -> {
            val candidates = remember(customProxies, groupConfigs) {
                (customProxies.map { it.name } + groupConfigs.map { it.name }).distinct()
            }
            SingleEntityPickerSheet(
                title = "前置代理",
                candidates = candidates,
                selected = ov.dialerProxy,
                emptyLabel = "不覆写",
                onDismiss = onDismissSpecial,
                onSelect = { onDraftChange(draft.copy(override = ov.copy(dialerProxy = it))) }
            )
        }
        "proxyName" -> ProxyNameReplaceDialog(
            rules = ov.proxyName,
            onDismiss = onDismissSpecial,
            onConfirm = {
                onDraftChange(draft.copy(override = ov.copy(proxyName = it)))
                onDismissSpecial()
            }
        )
        "overrideExpr" -> StringListEditorDialog(
            title = "覆写表达式",
            items = ov.overrideExpr,
            onDismiss = onDismissSpecial,
            onConfirm = {
                onDraftChange(draft.copy(override = ov.copy(overrideExpr = it)))
                onDismissSpecial()
            }
        )
    }
}

private data class EditableReplaceRow(val id: Long, val pattern: String, val target: String)

@Composable
private fun ProxyNameReplaceDialog(
    rules: List<ProxyNameReplaceRule>,
    onDismiss: () -> Unit,
    onConfirm: (List<ProxyNameReplaceRule>) -> Unit
) {
    val nextId = remember(rules) { longArrayOf(0L) }
    val items = remember(rules) {
        mutableStateListOf<EditableReplaceRow>().apply {
            rules.forEach { add(EditableReplaceRow(nextId[0]++, it.pattern, it.target)) }
        }
    }
    var patternDraft by remember { mutableStateOf("") }
    var targetDraft by remember { mutableStateOf("") }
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
        val pat = patternDraft
        if (pat.isNotBlank()) {
            val id = editingId
            val idx = if (id != null) items.indexOfFirst { it.id == id } else -1
            if (idx >= 0) {
                items[idx] = items[idx].copy(pattern = pat, target = targetDraft)
            } else {
                items.add(EditableReplaceRow(nextId[0]++, pat, targetDraft))
            }
            patternDraft = ""
            targetDraft = ""
            editingId = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "节点名替换", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = patternDraft,
                    onValueChange = { patternDraft = it },
                    label = { Text("正则") },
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
                        value = targetDraft,
                        onValueChange = { targetDraft = it },
                        label = { Text("替换为") },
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
                            patternDraft = row.pattern
                            targetDraft = row.target
                        }
                        Row(
                            modifier = dragReorderModifier(
                                state = dragState,
                                itemKey = row.id,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ReplaceRowShape)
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
                                    text = row.pattern,
                                    style = TabularTextStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (row.target.isEmpty()) "删除" else row.target,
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
                                        patternDraft = ""
                                        targetDraft = ""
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
                    onConfirm(items.map { ProxyNameReplaceRule(it.pattern, it.target) })
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
