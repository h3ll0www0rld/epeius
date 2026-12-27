package com.epeius.app.ui.screen.activity

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import com.epeius.app.ui.components.TooltipIconButton

internal enum class ConnectionSort(val label: String) {
    TIME("时间"),
    DOWNLOAD("下载"),
    UPLOAD("上传")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActivityTopBar(
    scrollBehavior: TopAppBarScrollBehavior,
    tabIndex: Int,
    paused: Boolean,
    searchVisible: Boolean,
    connSort: ConnectionSort,
    sortMenuExpanded: Boolean,
    onTogglePause: () -> Unit,
    onSortMenuExpandedChange: (Boolean) -> Unit,
    onSelectSort: (ConnectionSort) -> Unit,
    onToggleSearch: () -> Unit,
    onClear: () -> Unit
) {
    MediumFlexibleTopAppBar(
        scrollBehavior = scrollBehavior,
        title = { Text("活动") },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        actions = {
            val pauseLabel = if (paused) "继续刷新" else "暂停刷新"
            TooltipIconButton(tooltip = pauseLabel, onClick = onTogglePause) {
                Icon(
                    imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = pauseLabel
                )
            }
            if (tabIndex == 0) {
                Box {
                    TooltipIconButton(
                        tooltip = "排序方式",
                        onClick = { onSortMenuExpandedChange(true) }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "排序方式")
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { onSortMenuExpandedChange(false) }
                    ) {
                        ConnectionSort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = { Text(sort.label) },
                                leadingIcon = {
                                    if (connSort == sort) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                    }
                                },
                                onClick = {
                                    onSelectSort(sort)
                                    onSortMenuExpandedChange(false)
                                }
                            )
                        }
                    }
                }
            }
            val searchLabel = if (searchVisible) "关闭搜索" else "搜索"
            TooltipIconButton(tooltip = searchLabel, onClick = onToggleSearch) {
                Icon(
                    imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = searchLabel
                )
            }
            val clearLabel = if (tabIndex == 0) "关闭全部连接" else "清空日志"
            TooltipIconButton(tooltip = clearLabel, onClick = onClear) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = clearLabel)
            }
        }
    )
}
