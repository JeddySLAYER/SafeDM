package com.safedm.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens

/** Titre de section (« Dernières alertes ») avec une action facultative à droite (« Tout voir »). */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    trailingText: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = SizeTokens.minTouch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier
                .weight(1f)
                .semantics { heading() },
            style = SafeDmTheme.type.section,
            color = SafeDmTheme.colors.textPrimary,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, style = SafeDmTheme.type.labelSmall, color = SafeDmTheme.colors.textLink) }
        } else if (trailingText != null) {
            Text(trailingText, style = SafeDmTheme.type.caption, color = SafeDmTheme.colors.textSecondary)
        }
    }
}

/** Grand titre d'un écran de premier niveau (Alertes, Guide, Réglages), aligné à gauche. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = SpacingTokens.screen, end = SpacingTokens.md, top = SpacingTokens.lg, bottom = SpacingTokens.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DisplayTitle(title, Modifier.weight(1f), style = SafeDmTheme.type.screenTitle)
        trailing?.invoke()
    }
}
