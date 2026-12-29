package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.lazy.LazyListScope
import com.epeius.app.data.model.ProxyNodeConfig
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedSection

internal fun LazyListScope.sudokuNodeSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit,
    onSpecial: (String) -> Unit
) {
    val s = draft.sudoku
    val isV2 = s.serverKey.isNotBlank()

    segmentedSection(keyPrefix = "su_auth", title = "认证", count = 2) { index, count ->
        when (index) {
            0 -> NavSegmentedItem(index, count, "密钥", if (s.key.isEmpty()) "--" else "••••••") { onText("sudokuKey") }
            else -> NavSegmentedItem(index, count, "服务端公钥 (v2)", if (s.serverKey.isEmpty()) "--" else "••••••") { onText("sudokuServerKey") }
        }
    }

    val paramKeys = buildList {
        add("sudokuTableType")
        add("sudokuPaddingRate")
        if (isV2) {
            add("sudokuUdpMode")
            add("sudokuConns")
        } else {
            add("sudokuAeadMethod")
            add("sudokuMultiplex")
            add("sudokuEnablePureDownlink")
            add("sudokuCustomTable")
            add("sudokuCustomTables")
        }
    }
    segmentedSection(keyPrefix = "su_params_${if (isV2) "v2" else "v1"}", title = "Sudoku", count = paramKeys.size) { index, count ->
        when (paramKeys[index]) {
            "sudokuTableType" -> NavSegmentedItem(index, count, "表类型", s.tableType.ifEmpty { "默认" }) { onChoice("sudokuTableType") }
            "sudokuPaddingRate" -> NavSegmentedItem(index, count, "填充率", s.paddingRate.ifEmpty { "默认" }) { onText("sudokuPaddingRate") }
            "sudokuUdpMode" -> NavSegmentedItem(index, count, "UDP 模式", s.udpMode.ifEmpty { "默认" }) { onChoice("sudokuUdpMode") }
            "sudokuConns" -> NavSegmentedItem(index, count, "连接池大小", if (s.conns > 0) "${s.conns}" else "默认") { onText("sudokuConns") }
            "sudokuAeadMethod" -> NavSegmentedItem(index, count, "AEAD 加密", s.aeadMethod.ifEmpty { "默认" }) { onChoice("sudokuAeadMethod") }
            "sudokuMultiplex" -> NavSegmentedItem(index, count, "多路复用", s.multiplex.ifEmpty { "默认" }) { onChoice("sudokuMultiplex") }
            "sudokuEnablePureDownlink" -> SwitchSegmentedItem(index, count, "纯 Sudoku 下行", s.enablePureDownlink) {
                onDraftChange(draft.copy(sudoku = s.copy(enablePureDownlink = it)))
            }
            "sudokuCustomTable" -> NavSegmentedItem(index, count, "自定义表", s.customTable.ifEmpty { "--" }) { onText("sudokuCustomTable") }
            else -> NavSegmentedItem(index, count, "自定义表列表", if (s.customTables.isEmpty()) "--" else "${s.customTables.size} 项") {
                onSpecial("sudokuCustomTables")
            }
        }
    }

    val hm = s.httpMask
    val maskKeys = buildList {
        add("sudokuHttpMaskEnable")
        if (hm.enable) {
            if (!isV2) add("sudokuHttpMaskMode")
            add("sudokuHttpMaskTls")
            add("sudokuHttpMaskHost")
            if (!isV2) add("sudokuHttpMaskPathRoot")
        }
    }
    segmentedSection(keyPrefix = "su_mask_${if (isV2) "v2" else "v1"}_${maskKeys.size}", title = "HTTPMask", count = maskKeys.size) { index, count ->
        when (maskKeys[index]) {
            "sudokuHttpMaskEnable" -> SwitchSegmentedItem(index, count, "HTTPMask", hm.enable) {
                onDraftChange(draft.copy(sudoku = s.copy(httpMask = hm.copy(enable = it))))
            }
            "sudokuHttpMaskMode" -> NavSegmentedItem(index, count, "伪装模式", hm.mode.ifEmpty { "默认" }) { onChoice("sudokuHttpMaskMode") }
            "sudokuHttpMaskTls" -> SwitchSegmentedItem(index, count, "TLS", hm.tls) {
                onDraftChange(draft.copy(sudoku = s.copy(httpMask = hm.copy(tls = it))))
            }
            "sudokuHttpMaskHost" -> NavSegmentedItem(index, count, "Host", hm.host.ifEmpty { "--" }) { onText("sudokuHttpMaskHost") }
            else -> NavSegmentedItem(index, count, "路径前缀", hm.pathRoot.ifEmpty { "--" }) { onText("sudokuHttpMaskPathRoot") }
        }
    }
}

internal fun LazyListScope.naiveNodeSections(
    draft: ProxyNodeConfig,
    onDraftChange: (ProxyNodeConfig) -> Unit,
    onChoice: (String) -> Unit,
    onText: (String) -> Unit
) {
    val n = draft.naive
    val isHttp = n.protocol.equals("http", ignoreCase = true)

    val naiveKeys = buildList {
        add("naiveProtocol")
        add("naiveUdpOverTcp")
        if (n.udpOverTcp) add("naiveUotVersion")
        add("naiveConcurrency")
        add("naiveIdleTimeout")
        add("naiveTunnelTimeout")
        add("naiveExtraHeaders")
    }
    segmentedSection(keyPrefix = "nv_params_${naiveKeys.size}", title = "Naive", count = naiveKeys.size) { index, count ->
        when (naiveKeys[index]) {
            "naiveProtocol" -> NavSegmentedItem(index, count, "传输协议", n.protocol.ifEmpty { "默认" }) { onChoice("naiveProtocol") }
            "naiveUdpOverTcp" -> SwitchSegmentedItem(index, count, "UDP over TCP", n.udpOverTcp) {
                onDraftChange(draft.copy(naive = n.copy(udpOverTcp = it)))
            }
            "naiveUotVersion" -> NavSegmentedItem(index, count, "UoT 版本", if (n.udpOverTcpVersion > 0) "${n.udpOverTcpVersion}" else "默认") {
                onChoice("naiveUotVersion")
            }
            "naiveConcurrency" -> NavSegmentedItem(index, count, "并发连接数", if (n.insecureConcurrency > 0) "${n.insecureConcurrency}" else "默认") {
                onText("naiveConcurrency")
            }
            "naiveIdleTimeout" -> NavSegmentedItem(index, count, "空闲超时", if (n.idleTimeout > 0) "${n.idleTimeout} s" else "默认") {
                onText("naiveIdleTimeout")
            }
            "naiveTunnelTimeout" -> NavSegmentedItem(index, count, "隧道超时", if (n.tunnelTimeout > 0) "${n.tunnelTimeout} s" else "默认") {
                onText("naiveTunnelTimeout")
            }
            else -> NavSegmentedItem(index, count, "附加请求头", if (n.extraHeaders.isEmpty()) "--" else "已配置") {
                onText("naiveExtraHeaders")
            }
        }
    }

    if (!isHttp) {
        val tlsKeys = buildList {
            add("sni")
            add("naiveCa")
            add("naiveEchEnable")
            if (n.ech.enable) {
                add("naiveEchConfig")
                add("naiveEchQueryServerName")
            }
        }
        segmentedSection(keyPrefix = "nv_tls_${tlsKeys.size}", title = "TLS", count = tlsKeys.size) { index, count ->
            when (tlsKeys[index]) {
                "sni" -> NavSegmentedItem(index, count, "SNI", draft.sni.ifEmpty { "--" }) { onText("sni") }
                "naiveCa" -> NavSegmentedItem(index, count, "自定义 CA", if (n.ca.isEmpty()) "--" else "已配置") { onText("naiveCa") }
                "naiveEchEnable" -> SwitchSegmentedItem(index, count, "ECH", n.ech.enable) {
                    onDraftChange(draft.copy(naive = n.copy(ech = n.ech.copy(enable = it))))
                }
                "naiveEchConfig" -> NavSegmentedItem(index, count, "ECH 配置", if (n.ech.config.isEmpty()) "--" else "已配置") { onText("naiveEchConfig") }
                else -> NavSegmentedItem(index, count, "ECH 查询域名", n.ech.queryServerName.ifEmpty { "--" }) { onText("naiveEchQueryServerName") }
            }
        }
    }
}
