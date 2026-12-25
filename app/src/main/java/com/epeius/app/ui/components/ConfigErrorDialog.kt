package com.epeius.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.data.ConfigIssue
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.theme.TabularTextStyle

@Composable
fun ConfigErrorIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(32.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ConfigIssuesAction(
    title: String,
    issues: List<ConfigIssue>,
    modifier: Modifier = Modifier
) {
    if (issues.isEmpty()) return
    var showDialog by remember { mutableStateOf(false) }
    ConfigErrorIconButton(
        onClick = { showDialog = true },
        modifier = modifier
    )
    if (showDialog) {
        ConfigIssuesDialog(
            title = title,
            issues = issues,
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun RouteConfigIssuesAction(
    viewModel: EpeiusViewModel,
    route: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val report by viewModel.validationReport.collectAsStateWithLifecycle()
    val issues = remember(report, route) { report.issuesForRoute(route) }
    ConfigIssuesAction(title = title, issues = issues, modifier = modifier)
}

@Composable
fun ConfigIssuesDialog(
    title: String,
    issues: List<ConfigIssue>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                issues.forEach { issue ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = issue.message,
                            style = TabularTextStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("确定") }
        }
    )
}
