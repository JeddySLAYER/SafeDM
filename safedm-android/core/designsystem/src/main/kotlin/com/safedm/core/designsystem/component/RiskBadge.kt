package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

/**
 * Badge de niveau. Toujours un libellé texte (jamais la couleur seule).
 * « Incertain » est blanc cerclé : un doute n'est pas une menace.
 */
@Composable
fun RiskBadge(label: String, tone: Tone, modifier: Modifier = Modifier) {
    val colors = tone.colors()
    Text(
        text = label,
        style = SafeDmTheme.type.badge,
        color = colors.onBadge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(colors.badge, ShapeTokens.pill)
            .then(
                if (tone == Tone.Uncertain) {
                    Modifier.border(1.dp, SafeDmTheme.colors.textDisabled, ShapeTokens.pill)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
