package com.safedm.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.HeroField
import com.safedm.core.designsystem.component.LocalFieldContentColor
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.model.Severity

/**
 * En-tête d'un verdict : la décision d'abord (« Ne répondez pas. »), puis pourquoi en une phrase.
 * Rouge seulement pour Critique ; [topBar] se pose sur le champ.
 */
@Composable
fun VerdictHeader(
    severity: Severity,
    category: String,
    decision: String,
    summary: String,
    modifier: Modifier = Modifier,
    topBar: @Composable ColumnScope.() -> Unit = {},
) {
    HeroField(
        modifier = modifier,
        tone = severity.tone,
        contentPadding = PaddingValues(start = SpacingTokens.screen, end = SpacingTokens.screen, bottom = 28.dp),
    ) {
        topBar()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SeverityBadge(severity)
            Text(category, style = SafeDmTheme.type.labelSmall, color = LocalFieldContentColor.current ?: SafeDmTheme.colors.textPrimary)
        }
        DisplayTitle(decision)
        Text(summary, style = SafeDmTheme.type.bodyLarge, color = LocalFieldContentColor.current ?: SafeDmTheme.colors.textBody)
    }
}
