package com.safedm.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

/**
 * Gabarit des états vide, erreur et succès : disque, titre, texte, actions.
 * Une erreur nomme toujours la cause et propose une action (« Réessayer »).
 */
@Composable
fun StatusScreen(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Neutral,
    actions: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = SpacingTokens.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconDisc(icon, tone = tone, size = DiscSize.Hero)
        Spacer(Modifier.height(SpacingTokens.xxl))
        DisplayTitle(title, style = SafeDmTheme.type.headline.copy(textAlign = TextAlign.Center))
        Spacer(Modifier.height(SpacingTokens.md))
        Text(
            body,
            style = SafeDmTheme.type.bodyLarge.copy(textAlign = TextAlign.Center),
            color = SafeDmTheme.colors.textBody,
        )
        Spacer(Modifier.height(SpacingTokens.xxxl))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm), content = actions)
    }
}
