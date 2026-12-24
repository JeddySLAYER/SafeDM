package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens

/**
 * Surligne les passages suspects d'un message (fond rouge pâle, texte rouge foncé).
 * [highlights] sont des plages [start, end) dans [text].
 */
@Composable
fun highlighted(text: String, highlights: List<IntRange>): AnnotatedString {
    val critical = SafeDmTheme.colors.severity.critical
    return remember(text, highlights, critical) {
        buildAnnotatedString {
            var cursor = 0
            highlights.sortedBy { it.first }.forEach { range ->
                val start = range.first.coerceIn(cursor, text.length)
                val end = (range.last + 1).coerceIn(start, text.length)
                append(text.substring(cursor, start))
                withStyle(SpanStyle(background = critical.disc, color = critical.onDisc)) { append(text.substring(start, end)) }
                cursor = end
            }
            append(text.substring(cursor))
        }
    }
}

/** Plages de chaque occurrence de [phrases] dans [text] (pour surligner par passage, pas par position). */
fun rangesOf(text: String, phrases: List<String>): List<IntRange> = phrases.flatMap { phrase ->
    if (phrase.isEmpty()) {
        emptyList()
    } else {
        generateSequence(text.indexOf(phrase)) { prev -> text.indexOf(phrase, prev + phrase.length).takeIf { it >= 0 } }
            .takeWhile { it >= 0 }
            .map { it until it + phrase.length }
            .toList()
    }
}

/** Le message analysé, tel qu'il a été reçu, avec ses passages suspects surlignés. */
@Composable
fun MessageQuote(text: String, modifier: Modifier = Modifier, highlights: List<IntRange> = emptyList()) {
    Text(
        highlighted(text, highlights),
        modifier = modifier,
        style = SafeDmTheme.type.bodyLarge.copy(lineHeight = SafeDmTheme.type.bodyLarge.lineHeight),
        color = SafeDmTheme.colors.textPrimary,
    )
}

/** Bulle de conversation (défi, leçon, aperçu de notification). Coin bas-gauche serré = message reçu. */
@Composable
fun ChatBubble(
    text: String,
    modifier: Modifier = Modifier,
    sender: String? = null,
    highlights: List<IntRange> = emptyList(),
) {
    val c = SafeDmTheme.colors
    Column(
        modifier
            .widthIn(max = 300.dp)
            .background(c.surfaceMist, RoundedCornerShape(24.dp, 24.dp, 24.dp, 6.dp))
            .padding(horizontal = SpacingTokens.lg, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (sender != null) Text(sender, style = SafeDmTheme.type.labelSmall.copy(fontSize = SafeDmTheme.type.caption.fontSize), color = c.textSecondary)
        Text(highlighted(text, highlights), style = SafeDmTheme.type.bodyLarge, color = c.textPrimary)
    }
}
