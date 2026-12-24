package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

/** Fond de la capsule : blanc sur champ coloré, brume sur fond blanc (sinon elle disparaît). */
enum class CapsuleSurface { White, Mist }

/** Pilule de résultat : disque de 28 dp et un fait court (« 3 applications surveillées »). */
@Composable
fun Capsule(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Neutral,
    surface: CapsuleSurface = CapsuleSurface.White,
    onClick: (() -> Unit)? = null,
) {
    val c = SafeDmTheme.colors
    val bg = if (surface == CapsuleSurface.White) c.surface else c.surfaceMist
    val discContainer = if (tone == Tone.Neutral && surface == CapsuleSurface.Mist) c.surface else null
    Row(
        modifier = modifier
            .clip(ShapeTokens.pill)
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(PaddingValues(start = 6.dp, top = 6.dp, end = 14.dp, bottom = 6.dp)),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDisc(icon, tone = tone, size = DiscSize.Tiny, container = discContainer)
        Text(text, style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
    }
}
