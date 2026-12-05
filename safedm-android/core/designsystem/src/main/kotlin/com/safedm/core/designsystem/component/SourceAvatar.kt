package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

/** Initiale de la source (W, S, T, G) sur disque teinté. Décoratif : le nom est lu ailleurs. */
@Composable
fun SourceAvatar(initial: String, tone: Tone, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val colors = tone.colors()
    Box(
        modifier
            .size(size)
            .background(colors.disc, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initial.take(1).uppercase(),
            style = SafeDmTheme.type.label.copy(fontWeight = FontWeight.Bold),
            color = colors.onDisc,
        )
    }
}
