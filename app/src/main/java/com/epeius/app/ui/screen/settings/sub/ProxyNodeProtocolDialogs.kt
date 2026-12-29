package com.epeius.app.ui.screen.settings.sub

import androidx.compose.runtime.Composable
import com.epeius.app.data.model.EchOptions
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.components.MultilineTextValueDialog
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.TextValueDialog

private val SudokuTableTypesV1 = listOf(
    "默认", "prefer_ascii", "prefer_entropy", "up_ascii_down_entropy", "up_entropy_down_ascii"
)
private val SudokuTableTypesV2 = listOf("默认", "prefer_ascii", "prefer_entropy")
private val SudokuDirectionalTables = setOf("up_ascii_down_entropy", "up_entropy_down_ascii")
private val SudokuAeadMethods = listOf("默认", "chacha20-poly1305", "aes-128-gcm", "none")
private val SudokuMultiplexModes = listOf("默认", "off", "auto", "on")
private val SudokuUdpModes = listOf("默认", "on", "off", "force")
private val SudokuHttpMaskModes = listOf("默认", "legacy", "stream", "poll", "auto", "ws")
private val NaiveProtocols = listOf("默认", "https", "quic", "http")
private val NaiveUotVersions = listOf("默认", "1", "2")

@Composable
internal fun SudokuNaiveNodeDialogs(
    draft: ProxyNodeConfig,
    activeChoice: String?,
    activeText: String?,
    activeSpecial: String?,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onDismissChoice: () -> Unit,
    onDismissText: () -> Unit,
    onDismissSpecial: () -> Unit
) {
    val s = draft.sudoku
    val isV2 = s.serverKey.isNotBlank()
    val n = draft.naive

    when (activeChoice) {
        "sudokuTableType" -> SingleChoiceDialog(
            "表类型",
            if (isV2) SudokuTableTypesV2 else SudokuTableTypesV1,
            s.tableType.ifEmpty { "默认" },
            onDismissChoice
        ) { onDraftChange(draft.copy(sudoku = s.copy(tableType = if (it == "默认") "" else it))) }
        "sudokuAeadMethod" -> SingleChoiceDialog(
            "AEAD 加密",
            SudokuAeadMethods,
            s.aeadMethod.ifEmpty { "默认" },
            onDismissChoice
        ) { onDraftChange(draft.copy(sudoku = s.copy(aeadMethod = if (it == "默认") "" else it))) }
        "sudokuMultiplex" -> SingleChoiceDialog(
            "多路复用",
            SudokuMultiplexModes,
            s.multiplex.ifEmpty { "默认" },
            onDismissChoice
        ) { onDraftChange(draft.copy(sudoku = s.copy(multiplex = if (it == "默认") "" else it))) }
        "sudokuUdpMode" -> SingleChoiceDialog(
            "UDP 模式",
            SudokuUdpModes,
            s.udpMode.ifEmpty { "默认" },
            onDismissChoice
        ) { onDraftChange(draft.copy(sudoku = s.copy(udpMode = if (it == "默认") "" else it))) }
        "sudokuHttpMaskMode" -> SingleChoiceDialog(
            "伪装模式",
            SudokuHttpMaskModes,
            s.httpMask.mode.ifEmpty { "默认" },
            onDismissChoice
        ) { onDraftChange(draft.copy(sudoku = s.copy(httpMask = s.httpMask.copy(mode = if (it == "默认") "" else it)))) }
        "naiveProtocol" -> SingleChoiceDialog(
            "传输协议",
            NaiveProtocols,
            n.protocol.ifEmpty { "默认" },
            onDismissChoice
        ) {
            val proto = if (it == "默认") "" else it
            val nextNaive = if (proto == "http") n.copy(protocol = proto, ech = EchOptions()) else n.copy(protocol = proto)
            onDraftChange(draft.copy(naive = nextNaive))
        }
        "naiveUotVersion" -> SingleChoiceDialog(
            "UoT 版本",
            NaiveUotVersions,
            if (n.udpOverTcpVersion > 0) "${n.udpOverTcpVersion}" else "默认",
            onDismissChoice
        ) {
            onDraftChange(draft.copy(naive = n.copy(udpOverTcpVersion = it.toIntOrNull() ?: 0)))
        }
    }

    when (activeText) {
        "sudokuKey" -> TextValueDialog("密钥", s.key, onDismiss = onDismissText) {
            onDraftChange(draft.copy(sudoku = s.copy(key = it))); onDismissText()
        }
        "sudokuServerKey" -> TextValueDialog("服务端公钥 (v2)", s.serverKey, onDismiss = onDismissText) { v ->
            val wasV2 = s.serverKey.isNotBlank()
            val nowV2 = v.isNotBlank()
            val nextSudoku = when {
                !wasV2 && nowV2 -> {
                    val nextTable = if (s.tableType in SudokuDirectionalTables) "" else s.tableType
                    val nextMask = if (!s.httpMask.tls && s.httpMask.host.isBlank()) {
                        s.httpMask.copy(enable = false, mode = "", pathRoot = "")
                    } else {
                        s.httpMask.copy(mode = "", pathRoot = "")
                    }
                    s.copy(serverKey = v, tableType = nextTable, httpMask = nextMask)
                }
                wasV2 && !nowV2 -> s.copy(serverKey = "", udpMode = "", conns = 0)
                else -> s.copy(serverKey = v)
            }
            onDraftChange(draft.copy(sudoku = nextSudoku))
            onDismissText()
        }
        "sudokuPaddingRate" -> TextValueDialog("填充率", s.paddingRate, onDismiss = onDismissText) { v ->
            if (v.isEmpty()) {
                onDraftChange(draft.copy(sudoku = s.copy(paddingRate = "")))
            } else {
                v.toDoubleOrNull()?.takeIf { !it.isNaN() && it in 0.0..1.0 }?.let {
                    onDraftChange(draft.copy(sudoku = s.copy(paddingRate = v)))
                }
            }
            onDismissText()
        }
        "sudokuConns" -> TextValueDialog("连接池大小", if (s.conns > 0) "${s.conns}" else "", isNumber = true, onDismiss = onDismissText) { v ->
            if (v.isEmpty()) onDraftChange(draft.copy(sudoku = s.copy(conns = 0)))
            else v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(sudoku = s.copy(conns = it))) }
            onDismissText()
        }
        "sudokuCustomTable" -> TextValueDialog("自定义表", s.customTable, onDismiss = onDismissText) {
            onDraftChange(draft.copy(sudoku = s.copy(customTable = it))); onDismissText()
        }
        "sudokuHttpMaskHost" -> TextValueDialog("Host", s.httpMask.host, onDismiss = onDismissText) {
            onDraftChange(draft.copy(sudoku = s.copy(httpMask = s.httpMask.copy(host = it)))); onDismissText()
        }
        "sudokuHttpMaskPathRoot" -> TextValueDialog("路径前缀", s.httpMask.pathRoot, onDismiss = onDismissText) {
            onDraftChange(draft.copy(sudoku = s.copy(httpMask = s.httpMask.copy(pathRoot = it)))); onDismissText()
        }
        "naiveConcurrency" -> TextValueDialog("并发连接数", if (n.insecureConcurrency > 0) "${n.insecureConcurrency}" else "", isNumber = true, onDismiss = onDismissText) { v ->
            if (v.isEmpty()) onDraftChange(draft.copy(naive = n.copy(insecureConcurrency = 0)))
            else v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(naive = n.copy(insecureConcurrency = it))) }
            onDismissText()
        }
        "naiveIdleTimeout" -> TextValueDialog("空闲超时", if (n.idleTimeout > 0) "${n.idleTimeout}" else "", isNumber = true, onDismiss = onDismissText) { v ->
            if (v.isEmpty()) onDraftChange(draft.copy(naive = n.copy(idleTimeout = 0)))
            else v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(naive = n.copy(idleTimeout = it))) }
            onDismissText()
        }
        "naiveTunnelTimeout" -> TextValueDialog("隧道超时", if (n.tunnelTimeout > 0) "${n.tunnelTimeout}" else "", isNumber = true, onDismiss = onDismissText) { v ->
            if (v.isEmpty()) onDraftChange(draft.copy(naive = n.copy(tunnelTimeout = 0)))
            else v.toIntOrNull()?.takeIf { it >= 0 }?.let { onDraftChange(draft.copy(naive = n.copy(tunnelTimeout = it))) }
            onDismissText()
        }
        "naiveExtraHeaders" -> MultilineTextValueDialog("附加请求头", n.extraHeaders, onDismiss = onDismissText) {
            onDraftChange(draft.copy(naive = n.copy(extraHeaders = it))); onDismissText()
        }
        "naiveCa" -> MultilineTextValueDialog("自定义 CA", n.ca, onDismiss = onDismissText) {
            onDraftChange(draft.copy(naive = n.copy(ca = it))); onDismissText()
        }
        "naiveEchConfig" -> TextValueDialog("ECH 配置", n.ech.config, onDismiss = onDismissText) {
            onDraftChange(draft.copy(naive = n.copy(ech = n.ech.copy(config = it)))); onDismissText()
        }
        "naiveEchQueryServerName" -> TextValueDialog("ECH 查询域名", n.ech.queryServerName, onDismiss = onDismissText) {
            onDraftChange(draft.copy(naive = n.copy(ech = n.ech.copy(queryServerName = it)))); onDismissText()
        }
    }

    if (activeSpecial == "sudokuCustomTables") {
        StringListEditorDialog(
            title = "自定义表列表",
            items = s.customTables,
            onDismiss = onDismissSpecial,
            onConfirm = {
                onDraftChange(draft.copy(sudoku = s.copy(customTables = it)))
                onDismissSpecial()
            }
        )
    }
}
