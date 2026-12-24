package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

private const val ZWSP = '​'

/** Autorise la coupure d'une URL seulement après `.`, `/`, `-`, `?`, `&`, `=` (jamais au milieu d'un mot). */
fun breakableUrl(url: String): String = buildString {
    url.forEach { ch ->
        append(ch)
        if (ch in "./-?&=") append(ZWSP)
    }
}

/**
 * Lien en pilule, police à chasse fixe. [emphasis] met en gras la partie trompeuse du domaine.
 * TalkBack lit l'URL brute, sans les caractères de coupure.
 */
@Composable
fun UrlPill(
    url: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Critical,
    emphasis: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = tone.colors()
    val text = buildAnnotatedString {
        val i = if (emphasis.isNullOrEmpty()) -1 else url.indexOf(emphasis)
        if (emphasis.isNullOrEmpty() || i < 0) {
            append(breakableUrl(url))
        } else {
            append(breakableUrl(url.substring(0, i)))
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.badge)) { append(breakableUrl(emphasis)) }
            append(breakableUrl(url.substring(i + emphasis.length)))
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(ShapeTokens.pill)
            .background(colors.field)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = SpacingTokens.sm, end = SpacingTokens.lg, top = SpacingTokens.sm, bottom = SpacingTokens.sm)
            .semantics(mergeDescendants = true) { contentDescription = url },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.md),
    ) {
        IconDisc(SafeDmIcons.Link, size = DiscSize.Small, container = SafeDmTheme.colors.surface, content = colors.badge)
        Text(text, Modifier.weight(1f), style = SafeDmTheme.type.mono, color = colors.onField)
        if (onClick != null) {
            Icon(SafeDmIcons.ChevronRight, null, Modifier.size(SizeTokens.iconSmall - 2.dp), tint = colors.badge)
        }
    }
}
