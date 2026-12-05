package com.safedm.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

/** Filet de 1 dp entre deux lignes (listes à filets, pas de cartes bordées). */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = SizeTokens.ruleWidth, color = SafeDmTheme.colors.rule)
}

/**
 * Ligne de liste : disque, titre, texte, élément de fin. Filet au-dessus sauf pour la première.
 * Sert aux raisons d'un verdict, aux étapes d'une leçon, à l'état de la protection.
 */
@Composable
fun RuleRow(
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: ImageVector? = null,
    tone: Tone = Tone.Neutral,
    discSize: DiscSize = DiscSize.Medium,
    showRule: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        if (showRule) Rule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .heightIn(min = SizeTokens.minTouch)
                .padding(vertical = SpacingTokens.lg),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = if (text == null) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (icon != null) IconDisc(icon, tone = tone, size = discSize)
            Column(
                Modifier
                    .weight(1f)
                    .padding(top = if (text != null && icon != null) 2.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(title, style = SafeDmTheme.type.itemTitle, color = SafeDmTheme.colors.textPrimary)
                if (text != null) Text(text, style = SafeDmTheme.type.body, color = SafeDmTheme.colors.textBody)
            }
            trailing?.invoke(this)
        }
    }
}
