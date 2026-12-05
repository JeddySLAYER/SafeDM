package com.safedm.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.R
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens

/**
 * Progression d'un parcours en plusieurs étapes (onboarding, défi).
 * [onClose] affiche une croix à gauche ; le compteur « 1/3 » est à droite.
 */
@Composable
fun ProgressHeader(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    closeLabel: String = stringResource(R.string.ds_close),
    isQuiz: Boolean = false,
) {
    val c = SafeDmTheme.colors
    val a11y = stringResource(if (isQuiz) R.string.ds_question_of else R.string.ds_step_of, current, total)
    Row(
        modifier
            .fillMaxWidth()
            .height(SizeTokens.topBarHeight)
            .padding(start = if (onClose != null) 4.dp else 20.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onClose != null) {
            IconButton(onClick = onClose) { Icon(SafeDmIcons.Close, closeLabel, tint = c.textPrimary) }
        }
        LinearProgressIndicator(
            progress = { current.toFloat() / total },
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(ShapeTokens.pill)
                .semantics { contentDescription = a11y },
            color = c.actionPrimary,
            trackColor = c.surfaceMist,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            "$current/$total",
            Modifier.clearAndSetSemantics {},
            style = SafeDmTheme.type.labelSmall,
            color = c.textSecondary,
        )
    }
}
