package com.safedm.core.designsystem.token

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.safedm.core.designsystem.theme.SafeDmTheme

/**
 * Ton sémantique d'un composant. Le design system ne connaît pas le domaine :
 * `core:ui` traduit une gravité métier en [Tone].
 */
enum class Tone { Neutral, Brand, Safe, Uncertain, Medium, High, Critical, Caution }

@Composable
@ReadOnlyComposable
fun Tone.colors(): ToneColors {
    val c = SafeDmTheme.colors
    return when (this) {
        Tone.Neutral -> ToneColors(
            badge = c.actionInk, onBadge = c.onActionInk,
            field = c.surfaceMist, onField = c.textPrimary,
            disc = c.surfaceMist, onDisc = c.textPrimary,
        )
        Tone.Brand -> ToneColors(
            badge = c.actionPrimary, onBadge = c.onActionPrimary,
            field = c.fieldHero, onField = c.textPrimary,
            disc = c.fieldHero, onDisc = c.textPrimary,
        )
        Tone.Safe -> c.severity.safe
        Tone.Uncertain -> c.severity.uncertain
        Tone.Medium -> c.severity.medium
        Tone.High -> c.severity.high
        Tone.Critical -> c.severity.critical
        Tone.Caution -> c.severity.caution
    }
}
