package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

/** Couleur de texte imposée par le champ courant (null hors d'un [HeroField]). */
val LocalFieldContentColor = staticCompositionLocalOf<Color?> { null }

/**
 * Champ d'ouverture pleine largeur : ciel (Accueil, Guide), rouge (verdict Critique),
 * vert (verdict Sûr), ambre (couverture). Le texte prend la couleur `onField` du ton.
 */
@Composable
fun HeroField(
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Brand,
    contentPadding: PaddingValues = PaddingValues(
        start = SpacingTokens.screen,
        end = SpacingTokens.screen,
        bottom = 28.dp,
    ),
    verticalSpacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = tone.colors()
    CompositionLocalProvider(
        LocalContentColor provides colors.onField,
        LocalFieldContentColor provides colors.onField,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.field)
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content,
        )
    }
}

/** Titre d'affichage Archivo, en phrase normale avec un point final. Toujours un `heading`. */
@Composable
fun DisplayTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SafeDmTheme.type.display,
    color: Color = LocalFieldContentColor.current ?: SafeDmTheme.colors.textPrimary,
) {
    Text(text, modifier.semantics { heading() }, style = style, color = color)
}
