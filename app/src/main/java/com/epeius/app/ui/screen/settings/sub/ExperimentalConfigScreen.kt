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
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.StringListEditorDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentalConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val exp = settings.experimental
    var showFingerprintsDialog by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("实验性") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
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
            segmentedSection(keyPrefix = "exp", count = 4) { index, count ->
                when (index) {
                    0 -> SwitchSegmentedItem(index, count, "禁用 QUIC GSO", exp.quicGoDisableGso) { checked ->
                        viewModel.updateSettings {
                            it.copy(experimental = it.experimental.copy(quicGoDisableGso = checked))
                        }
                    }
                    1 -> SwitchSegmentedItem(index, count, "禁用 QUIC ECN", exp.quicGoDisableEcn) { checked ->
                        viewModel.updateSettings {
                            it.copy(experimental = it.experimental.copy(quicGoDisableEcn = checked))
                        }
                    }
                    2 -> SwitchSegmentedItem(index, count, "IP4P 转换", exp.dialerIp4pConvert) { checked ->
                        viewModel.updateSettings {
                            it.copy(experimental = it.experimental.copy(dialerIp4pConvert = checked))
                        }
                    }
                    else -> NavSegmentedItem(
                        index = index,
                        count = count,
                        title = "自定义指纹列表",
                        valueText = "${exp.fingerprints.size} 项",
                        onClick = { showFingerprintsDialog = true }
                    )
                }
            }
            item { Spacer(modifier = Modifier.navigationBarsPadding()) }
        }
    }

    if (showFingerprintsDialog) {
        StringListEditorDialog(
            title = "自定义指纹列表",
            items = exp.fingerprints,
            onDismiss = { showFingerprintsDialog = false },
            onConfirm = { list ->
                viewModel.updateSettings { it.copy(experimental = it.experimental.copy(fingerprints = list)) }
                showFingerprintsDialog = false
            }
        )
    }
}
