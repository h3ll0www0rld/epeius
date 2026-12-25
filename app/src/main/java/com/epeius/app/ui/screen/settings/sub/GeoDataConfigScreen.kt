package com.epeius.app.ui.screen.settings.sub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import com.epeius.app.ui.components.SingleChoiceDialog
import com.epeius.app.ui.components.SwitchSegmentedItem
import com.epeius.app.ui.components.TextValueDialog
import com.epeius.app.ui.components.segmentedSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeoDataConfigScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val geo = settings.geodata

    var activeChoice by remember { mutableStateOf<String?>(null) }
    var activeText by remember { mutableStateOf<String?>(null) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("地理数据") },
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            val baseKeys = buildList {
                add("geodata-mode")
                add("geodata-loader")
                add("geosite-matcher")
                add("geo-auto-update")
                if (geo.geoAutoUpdate) add("geo-update-interval")
            }
            segmentedSection(keyPrefix = "geo_base_${baseKeys.size}", title = "基础", count = baseKeys.size) { index, count ->
                when (baseKeys[index]) {
                    "geodata-mode" -> SwitchSegmentedItem(index, count, "DAT 格式", geo.geodataMode) { v ->
                        viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geodataMode = v)) }
                    }
                    "geodata-loader" -> NavSegmentedItem(index, count, "加载器", geo.geodataLoader) { activeChoice = "geodata-loader" }
                    "geosite-matcher" -> NavSegmentedItem(index, count, "GeoSite 匹配器", geo.geositeMatcher.ifEmpty { "默认" }) { activeChoice = "geosite-matcher" }
                    "geo-auto-update" -> SwitchSegmentedItem(index, count, "自动更新", geo.geoAutoUpdate) { v ->
                        viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geoAutoUpdate = v)) }
                    }
                    else -> NavSegmentedItem(index, count, "更新间隔", "${geo.geoUpdateInterval} h") { activeText = "geo-update-interval" }
                }
            }

            val urlKeys = buildList {
                if (geo.geodataMode) add("geoip") else add("mmdb")
                add("geosite")
                add("asn")
            }
            segmentedSection(keyPrefix = "geo_urls_${geo.geodataMode}", title = "数据源地址", count = urlKeys.size) { index, count ->
                when (urlKeys[index]) {
                    "geoip" -> NavSegmentedItem(index, count, "GeoIP", geo.geoipUrl) { activeText = "geoip" }
                    "geosite" -> NavSegmentedItem(index, count, "GeoSite", geo.geositeUrl) { activeText = "geosite" }
                    "mmdb" -> NavSegmentedItem(index, count, "MMDB", geo.mmdbUrl) { activeText = "mmdb" }
                    else -> NavSegmentedItem(index, count, "ASN", geo.asnUrl) { activeText = "asn" }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    when (activeChoice) {
        "geodata-loader" -> SingleChoiceDialog("加载器", listOf("standard", "memconservative"), geo.geodataLoader, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geodataLoader = v)) }
        }
        "geosite-matcher" -> SingleChoiceDialog("GeoSite 匹配器", listOf("succinct", "mph"), geo.geositeMatcher, { activeChoice = null }) { v ->
            viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geositeMatcher = v)) }
        }
    }

    when (activeText) {
        "geo-update-interval" -> TextValueDialog("更新间隔", geo.geoUpdateInterval.toString(), true, { activeText = null }) { v ->
            v.toIntOrNull()?.takeIf { it > 0 }?.let { h -> viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geoUpdateInterval = h)) } }
            activeText = null
        }
        "geoip" -> TextValueDialog("GeoIP", geo.geoipUrl, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geoipUrl = v)) }; activeText = null
        }
        "geosite" -> TextValueDialog("GeoSite", geo.geositeUrl, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(geodata = it.geodata.copy(geositeUrl = v)) }; activeText = null
        }
        "mmdb" -> TextValueDialog("MMDB", geo.mmdbUrl, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(geodata = it.geodata.copy(mmdbUrl = v)) }; activeText = null
        }
        "asn" -> TextValueDialog("ASN", geo.asnUrl, false, { activeText = null }) { v ->
            viewModel.updateSettings { it.copy(geodata = it.geodata.copy(asnUrl = v)) }; activeText = null
        }
    }
}
