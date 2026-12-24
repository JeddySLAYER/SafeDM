package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.R
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

enum class ChoiceState {
    Idle,
    Correct,
    Wrong,

    /** Une autre réponse a été choisie : gris lisible (jamais par transparence). */
    Dimmed,
}

/** Réponse du défi « Arnaque ou pas ? ». */
@Composable
fun ChoiceButton(
    text: String,
    state: ChoiceState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = SafeDmTheme.colors
    val safe = Tone.Safe.colors()
    val critical = Tone.Critical.colors()
    val (bg, fg) = when (state) {
        ChoiceState.Idle -> c.surfaceMist to c.textPrimary
        ChoiceState.Correct -> safe.disc to safe.onDisc
        ChoiceState.Wrong -> critical.field to critical.onField
        ChoiceState.Dimmed -> c.surfaceMist to c.textSecondary
    }
    val stateLabel = when (state) {
        ChoiceState.Correct -> stringResource(R.string.ds_choice_correct)
        ChoiceState.Wrong -> stringResource(R.string.ds_choice_wrong)
        else -> null
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(ShapeTokens.pill)
            .background(bg)
            .clickable(enabled = state == ChoiceState.Idle, role = Role.Button, onClick = onClick)
            .semantics { if (stateLabel != null) stateDescription = stateLabel }
            .padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f).padding(vertical = 12.dp), style = SafeDmTheme.type.label, color = fg)
        when (state) {
            ChoiceState.Correct -> IconDisc(SafeDmIcons.Check, size = DiscSize.Medium, container = safe.badge, content = safe.onBadge)
            ChoiceState.Wrong -> IconDisc(SafeDmIcons.Close, size = DiscSize.Medium, container = critical.badge, content = critical.onBadge)
            else -> Unit
        }
    }
}
