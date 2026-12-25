package com.epeius.app.ui.screen.settings.sub.dns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epeius.app.data.DnsProtocol
import com.epeius.app.data.DnsUrlCodec
import com.epeius.app.ui.components.InstrumentCardShape
import com.epeius.app.ui.components.MonospaceBadge
import com.epeius.app.ui.components.PolicyPill
import com.epeius.app.ui.theme.TabularTextStyle

@Composable
internal fun DnsSlotHeader(
    title: String,
    count: Int,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "$count",
                    style = TabularTextStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
        FilledTonalIconButton(
            onClick = onAdd,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun DnsServerCard(
    rawUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = remember(rawUrl) { DnsUrlCodec.parse(rawUrl) }
    val showCustomPath = spec.protocol == DnsProtocol.DOH &&
        spec.path.isNotBlank() &&
        spec.path != "/dns-query"

    Surface(
        onClick = onClick,
        shape = InstrumentCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.host.ifEmpty { rawUrl },
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonospaceBadge(text = spec.protocol.label)
                    if (spec.h3) {
                        MonospaceBadge(text = "H3", accent = true)
                    }
                    if (spec.ecs.isNotBlank()) {
                        MonospaceBadge(text = "ECS", accent = true)
                    }
                    if (showCustomPath) {
                        MonospaceBadge(text = spec.path)
                    }
                    if (spec.skipCertVerify) {
                        MonospaceBadge(text = "no-verify")
                    }
                }
            }
            if (spec.policy.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                PolicyPill(policy = spec.policy)
            }
        }
    }
}
