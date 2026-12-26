package com.epeius.app.ui.screen.settings.sub.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.epeius.app.data.model.RuleUi
import com.epeius.app.ui.components.ConfigErrorIconButton
import com.epeius.app.ui.components.InstrumentCardShape
import com.epeius.app.ui.components.MonospaceBadge
import com.epeius.app.ui.components.PolicyPill
import com.epeius.app.ui.theme.TabularTextStyle

@Composable
internal fun RuleRowItem(
    rule: RuleUi,
    displayIndex: Int,
    dragHandle: (@Composable () -> Unit)? = null,
    hasError: Boolean = false,
    onErrorClick: () -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = InstrumentCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (dragHandle != null) 6.dp else 14.dp,
                    end = 14.dp,
                    top = 11.dp,
                    bottom = 11.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dragHandle != null) {
                dragHandle()
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = (displayIndex + 1).toString().padStart(2, '0'),
                style = TabularTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(min = 24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.payload.ifEmpty { rule.type },
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonospaceBadge(text = rule.type)
                    if (rule.noResolve) {
                        MonospaceBadge(text = "no-resolve", accent = true)
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (hasError) {
                ConfigErrorIconButton(onClick = onErrorClick)
                Spacer(modifier = Modifier.width(4.dp))
            }
            PolicyPill(policy = rule.proxy)
        }
    }
}
