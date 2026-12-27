package com.epeius.app.ui.screen.settings.sub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.model.InstalledAppUi
import com.epeius.app.data.model.PackageFilterMode
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.components.CompactSearchPill
import com.epeius.app.ui.components.ConnectedModeSelector
import com.epeius.app.ui.components.EmptyStateIcon
import com.epeius.app.ui.components.NavSegmentedItem
import com.epeius.app.ui.components.SegmentedGroup
import com.epeius.app.ui.components.TooltipIconButton
import com.epeius.app.ui.theme.TabularTextStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppProxyScreen(
    viewModel: EpeiusViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val loading by viewModel.appsLoading.collectAsStateWithLifecycle()

    val mode = settings.tun.packageFilterMode
    val selectedPackages = when (mode) {
        PackageFilterMode.INCLUDE -> settings.tun.includePackages
        PackageFilterMode.EXCLUDE -> settings.tun.excludePackages
        PackageFilterMode.ALL -> emptySet()
    }

    var searchVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.ensureInstalledAppsLoaded()
    }

    val filteredApps = remember(apps, query, showSystem, selectedPackages, mode) {
        val q = query.trim()
        apps
            .filter { app ->
                val matchSystem = showSystem || !app.isSystemApp || app.packageName in selectedPackages
                val matchQuery = q.isEmpty() ||
                    app.label.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true)
                matchSystem && matchQuery
            }
            .sortedWith(
                compareByDescending<InstalledAppUi> { it.packageName in selectedPackages }
                    .thenBy { it.isSystemApp }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
            )
    }

    val togglePackage: (String) -> Unit = { pkg ->
        viewModel.updateSettings { state ->
            when (mode) {
                PackageFilterMode.INCLUDE -> {
                    val next = state.tun.includePackages.toMutableSet()
                    if (!next.add(pkg)) next.remove(pkg)
                    state.copy(tun = state.tun.copy(includePackages = next))
                }
                PackageFilterMode.EXCLUDE -> {
                    val next = state.tun.excludePackages.toMutableSet()
                    if (!next.add(pkg)) next.remove(pkg)
                    state.copy(tun = state.tun.copy(excludePackages = next))
                }
                PackageFilterMode.ALL -> state
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MediumFlexibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("分应用代理") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                navigationIcon = {
                    TooltipIconButton(tooltip = "返回", onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (mode != PackageFilterMode.ALL) {
                        val searchLabel = if (searchVisible) "关闭搜索" else "搜索应用"
                        TooltipIconButton(
                            tooltip = searchLabel,
                            onClick = {
                                searchVisible = !searchVisible
                                if (!searchVisible) query = ""
                            }
                        ) {
                            Icon(
                                imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = searchLabel
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ConnectedModeSelector(
                options = PackageFilterMode.entries.map { it.label },
                selectedIndex = PackageFilterMode.entries.indexOf(mode),
                onSelect = { idx ->
                    val nextMode = PackageFilterMode.entries[idx]
                    viewModel.updateSettings { it.copy(tun = it.tun.copy(packageFilterMode = nextMode)) }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (mode == PackageFilterMode.ALL) {
                Box(modifier = Modifier.padding(16.dp)) {
                    SegmentedGroup(count = 1) { index, _ ->
                        NavSegmentedItem(
                            index = index,
                            count = 1,
                            title = "已安装应用",
                            valueText = "${apps.size} 个",
                            trailingContent = {},
                            onClick = {}
                        )
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = searchVisible,
                    enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                ) {
                    CompactSearchPill(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "筛选应用",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showSystem,
                        onClick = { showSystem = !showSystem },
                        label = { Text("系统应用") }
                    )
                    Text(
                        text = "${selectedPackages.size} / ${filteredApps.size}",
                        style = TabularTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (loading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                } else if (filteredApps.isEmpty()) {
                    EmptyStateIcon(icon = Icons.Rounded.Search, label = "无匹配项")
                } else {
                    val placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        item(key = "top_anchor", contentType = "anchor") {
                            Spacer(modifier = Modifier.height(0.dp))
                        }
                        itemsIndexed(
                            items = filteredApps,
                            key = { _, app -> app.packageName },
                            contentType = { _, _ -> "app_item" }
                        ) { index, app ->
                            val checked = app.packageName in selectedPackages
                            val shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = filteredApps.size
                            )
                            val iconBitmap by produceState<ImageBitmap?>(
                                initialValue = viewModel.getCachedAppIcon(app.packageName),
                                key1 = app.packageName
                            ) {
                                if (value == null) {
                                    value = viewModel.loadAppIcon(app.packageName)
                                }
                            }
                            SegmentedListItem(
                                checked = checked,
                                onCheckedChange = { togglePackage(app.packageName) },
                                shapes = shapes,
                                colors = ListItemDefaults.segmentedColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                modifier = Modifier.animateItem(
                                    fadeInSpec = effectsSpec,
                                    placementSpec = placementSpec,
                                    fadeOutSpec = effectsSpec
                                ),
                                leadingContent = {
                                    val bmp = iconBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(MaterialTheme.shapes.small)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        text = app.packageName,
                                        style = TabularTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingContent = {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null
                                    )
                                }
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        item(key = "bottom_spacer", contentType = "spacer") {
                            Spacer(modifier = Modifier.navigationBarsPadding())
                        }
                    }
                }
            }
        }
    }
}
