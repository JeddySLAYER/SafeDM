package com.safedm.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.component.Rule
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity

/**
 * Ligne d'alerte : source, titre de la menace, gravité, aperçu sur une ligne, méta (« WhatsApp · 14:02 »).
 * Toute la ligne est une seule cible, lue d'un trait par TalkBack.
 */
@Composable
fun AlertRow(
    title: String,
    severity: Severity,
    preview: String,
    meta: String,
    source: MessageSource,
    sourcePackage: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showRule: Boolean = true,
    extra: (@Composable () -> Unit)? = null,
) {
    val c = SafeDmTheme.colors
    Column(modifier.fillMaxWidth()) {
        if (showRule) Rule()
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .padding(vertical = SpacingTokens.lg),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SourceIcon(source, sourcePackage)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        Modifier.weight(1f),
                        style = SafeDmTheme.type.itemTitle,
                        color = c.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SeverityBadge(severity)
                }
                Text(preview, style = SafeDmTheme.type.body, color = c.textBody, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(meta, style = SafeDmTheme.type.caption, color = c.textSecondary)
                extra?.invoke()
            }
        }
    }
}
