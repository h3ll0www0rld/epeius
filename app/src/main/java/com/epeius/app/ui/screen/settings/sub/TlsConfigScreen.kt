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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.epeius.app.ui.components.RouteConfigIssuesAction
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection
import com.epeius.app.ui.navigation.EpeiusRoutes

private val ClientAuthOptions = listOf("", "request", "require-any", "verify-if-given", "require-and-verify")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TlsConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tls = settings.tls

    var activeText by remember { mutableStateOf<String?>(null) }
    var showAuthChoice by remember { mutableStateOf(false) }
    var showCertsDialog by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("TLS") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    RouteConfigIssuesAction(viewModel, EpeiusRoutes.SETTINGS_TLS, "TLS 配置问题")
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp)
        ) {
            val tlsKeys = buildList {
                add("certificate")
                add("private-key")
                add("client-auth-type")
                if (tls.clientAuthType.isNotEmpty()) add("client-auth-cert")
                add("ech-key")
                add("custom-certifactes")
            }
            segmentedSection(keyPrefix = "tls_${tlsKeys.size}", count = tlsKeys.size) { index, count ->
                when (tlsKeys[index]) {
                    "certificate" -> NavSegmentedItem(index, count, "证书", tls.certificate.ifEmpty { "--" }) {
                        activeText = "certificate"
                    }
                    "private-key" -> NavSegmentedItem(index, count, "私钥", if (tls.privateKey.isEmpty()) "--" else "••••••") {
                        activeText = "private-key"
                    }
                    "client-auth-type" -> NavSegmentedItem(index, count, "客户端验证类型", tls.clientAuthType.ifEmpty { "关闭" }) {
                        showAuthChoice = true
                    }
                    "client-auth-cert" -> NavSegmentedItem(index, count, "客户端验证证书", tls.clientAuthCert.ifEmpty { "--" }) {
                        activeText = "client-auth-cert"
                    }
                    "ech-key" -> NavSegmentedItem(index, count, "ECH 密钥", if (tls.echKey.isEmpty()) "--" else "••••••") {
                        activeText = "ech-key"
                    }
                    else -> NavSegmentedItem(index, count, "自定义信任证书", "${tls.customCertificates.size} 项") {
                        showCertsDialog = true
                    }
                }
            }
            item { Spacer(modifier = Modifier.navigationBarsPadding()) }
        }
    }

    if (showAuthChoice) {
        val labels = ClientAuthOptions.map { if (it.isEmpty()) "关闭" else it }
        val currentLabel = tls.clientAuthType.ifEmpty { "关闭" }
        SingleChoiceDialog(
            title = "客户端验证类型",
            options = labels,
            selected = currentLabel,
            onDismiss = { showAuthChoice = false },
            onSelect = { chosen ->
                val raw = if (chosen == "关闭") "" else chosen
                viewModel.updateSettings { it.copy(tls = it.tls.copy(clientAuthType = raw)) }
            }
        )
    }

    when (activeText) {
        "certificate" -> TextValueDialog("证书", tls.certificate, onDismiss = { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(tls = it.tls.copy(certificate = v)) }
            activeText = null
        }
        "private-key" -> TextValueDialog("私钥", tls.privateKey, onDismiss = { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(tls = it.tls.copy(privateKey = v)) }
            activeText = null
        }
        "client-auth-cert" -> TextValueDialog("客户端验证证书", tls.clientAuthCert, onDismiss = { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(tls = it.tls.copy(clientAuthCert = v)) }
            activeText = null
        }
        "ech-key" -> TextValueDialog("ECH 密钥", tls.echKey, onDismiss = { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(tls = it.tls.copy(echKey = v)) }
            activeText = null
        }
    }

    if (showCertsDialog) {
        StringListEditorDialog(
            title = "自定义信任证书",
            items = tls.customCertificates,
            onDismiss = { showCertsDialog = false },
            onConfirm = { list ->
                viewModel.updateSettings { it.copy(tls = it.tls.copy(customCertificates = list)) }
                showCertsDialog = false
            }
        )
    }
}
