package com.safedm.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.safedm.core.designsystem.component.RiskBadge
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.Severity

/** Seul pont entre la gravité métier et le design system. */
val Severity.tone: Tone
    get() = when (this) {
        Severity.SAFE -> Tone.Safe
        Severity.UNCERTAIN -> Tone.Uncertain
        Severity.MEDIUM -> Tone.Medium
        Severity.HIGH -> Tone.High
        Severity.CRITICAL -> Tone.Critical
    }

@get:StringRes
val Severity.labelRes: Int
    get() = when (this) {
        Severity.SAFE -> R.string.severity_safe
        Severity.UNCERTAIN -> R.string.severity_uncertain
        Severity.MEDIUM -> R.string.severity_medium
        Severity.HIGH -> R.string.severity_high
        Severity.CRITICAL -> R.string.severity_critical
    }

/** Badge de gravité avec son libellé : jamais la couleur seule. */
@Composable
fun SeverityBadge(severity: Severity, modifier: Modifier = Modifier) {
    RiskBadge(label = stringResource(severity.labelRes), tone = severity.tone, modifier = modifier)
}
