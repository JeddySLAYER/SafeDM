package com.safedm.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.OnlineCheckResult
import com.safedm.core.domain.OnlineLinkCheck
import com.safedm.core.domain.OnlineVerdict
import com.safedm.core.domain.SourceState

sealed interface OnlineCheckState {
    data object Idle : OnlineCheckState
    data object Checking : OnlineCheckState
    data class Done(val check: OnlineLinkCheck) : OnlineCheckState
    data object Offline : OnlineCheckState
    data object Failed : OnlineCheckState
}

fun OnlineCheckResult.toCheckState(): OnlineCheckState = when (this) {
    is OnlineCheckResult.Ready -> OnlineCheckState.Done(check)
    OnlineCheckResult.Offline -> OnlineCheckState.Offline
    OnlineCheckResult.Failed -> OnlineCheckState.Failed
}

/** Vérification en ligne : demandée par la personne (seul le lien ou l'empreinte part), jamais automatique. */
@Composable
fun OnlineCheckSection(online: OnlineCheckState, onCheck: () -> Unit, idleText: String, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Column(modifier.padding(top = SpacingTokens.lg), verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
        SectionHeader(stringResource(R.string.online_title))
        when (online) {
            OnlineCheckState.Idle -> {
                Text(idleText, style = SafeDmTheme.type.bodySmall, color = c.textBody)
                SafeDmButton(stringResource(R.string.online_action), onCheck, variant = ButtonVariant.Outline, leadingIcon = SafeDmIcons.Search)
            }
            OnlineCheckState.Checking -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = c.actionPrimary)
                Text(stringResource(R.string.online_checking), style = SafeDmTheme.type.body, color = c.textPrimary)
            }
            OnlineCheckState.Offline, OnlineCheckState.Failed -> {
                Text(
                    stringResource(if (online == OnlineCheckState.Offline) R.string.online_offline else R.string.online_failed),
                    style = SafeDmTheme.type.bodySmall,
                    color = c.textBody,
                )
                SafeDmButton(stringResource(R.string.online_retry), onCheck, variant = ButtonVariant.Outline, leadingIcon = SafeDmIcons.Refresh)
            }
            is OnlineCheckState.Done -> {
                Text(online.check.headline, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = SafeDmTheme.type.title, color = c.textPrimary)
                online.check.sources.forEachIndexed { i, src ->
                    RuleRow(
                        src.name,
                        text = src.detail ?: stringResource(src.state.labelRes()),
                        icon = when (src.state) {
                            SourceState.MALICIOUS, SourceState.SUSPICIOUS -> SafeDmIcons.ShieldAlert
                            SourceState.CLEAN -> SafeDmIcons.ShieldCheck
                            SourceState.UNAVAILABLE -> SafeDmIcons.Cloud
                        },
                        tone = when (src.state) {
                            SourceState.MALICIOUS -> Tone.Critical
                            SourceState.SUSPICIOUS -> Tone.Caution
                            SourceState.CLEAN -> Tone.Safe
                            SourceState.UNAVAILABLE -> Tone.Neutral
                        },
                        showRule = i > 0,
                    )
                }
                Text(
                    stringResource(if (online.check.pageInspected) R.string.online_page_read else R.string.online_page_unread),
                    style = SafeDmTheme.type.caption,
                    color = c.textSecondary,
                )
                if (online.check.verdict == OnlineVerdict.NO_SIGNAL || online.check.verdict == OnlineVerdict.UNKNOWN) {
                    Text(stringResource(R.string.online_no_guarantee), style = SafeDmTheme.type.caption, color = c.textSecondary)
                }
            }
        }
    }
}

private fun SourceState.labelRes() = when (this) {
    SourceState.MALICIOUS -> R.string.online_source_malicious
    SourceState.SUSPICIOUS -> R.string.online_source_suspicious
    SourceState.CLEAN -> R.string.online_source_clean
    SourceState.UNAVAILABLE -> R.string.online_source_unavailable
}
