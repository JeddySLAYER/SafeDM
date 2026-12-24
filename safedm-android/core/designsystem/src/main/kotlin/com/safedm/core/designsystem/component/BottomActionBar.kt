package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens

/** Barre d'actions collée en bas (résultats, signaler, onboarding). Gère l'inset de navigation. */
@Composable
fun BottomActionBar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(SafeDmTheme.colors.surface),
    ) {
        Rule()
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(start = SpacingTokens.screen, end = SpacingTokens.screen, top = SpacingTokens.md, bottom = SpacingTokens.lg),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
            content = content,
        )
    }
}

/** Carte « brume » sans bordure (rayon 28), avec l'ombre unique en option pour l'objet flottant. */
@Composable
fun MistCard(
    modifier: Modifier = Modifier,
    floating: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = SafeDmTheme.colors
    Column(
        modifier
            .then(if (floating) Modifier.floatingShadow() else Modifier)
            .background(if (floating) c.surface else c.surfaceMist, ShapeTokens.card)
            .padding(SpacingTokens.xl),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        content = content,
    )
}

/** L'ombre unique du système : 0 6 20, encre à 8 %. */
@Composable
fun Modifier.floatingShadow(): Modifier = this.dropShadow(
        shape = ShapeTokens.card,
        shadow = Shadow(
            radius = 20.dp,
            offset = DpOffset(0.dp, 6.dp),
            color = SafeDmTheme.colors.shadow,
        ),
)
