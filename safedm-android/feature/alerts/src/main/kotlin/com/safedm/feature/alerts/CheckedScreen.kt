package com.safedm.feature.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.ui.AlertRow
import com.safedm.core.ui.labelRes
import com.safedm.core.ui.sourceMeta

@Composable
internal fun CheckedRoute(onBack: () -> Unit, onOpenAlert: (String) -> Unit, viewModel: CheckedViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CheckedScreen(state, onBack, onOpenAlert)
}

@Composable
internal fun CheckedScreen(state: CheckedUiState, onBack: () -> Unit, onOpenAlert: (String) -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        SafeDmTopBar(stringResource(R.string.checked_title), onNavigate = onBack)
        when (state) {
            CheckedUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.actionPrimary) }
            is CheckedUiState.Content -> if (state.total == 0) {
                StatusScreen(
                    icon = SafeDmIcons.Activity,
                    title = stringResource(R.string.checked_empty_title),
                    body = stringResource(R.string.checked_empty_body),
                    tone = Tone.Brand,
                )
            } else {
                CheckedList(state, onOpenAlert)
            }
        }
    }
}

@Composable
private fun CheckedList(state: CheckedUiState.Content, onOpenAlert: (String) -> Unit) {
    val c = SafeDmTheme.colors
    LazyColumn(contentPadding = PaddingValues(bottom = SpacingTokens.xxl)) {
        item {
            Column(Modifier.padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.md)) {
                Text(
                    pluralStringResource(R.plurals.checked_summary, state.today, state.today),
                    style = SafeDmTheme.type.title,
                    color = c.textPrimary,
                )
                Text(
                    stringResource(R.string.checked_summary_week, state.total, state.safe),
                    Modifier.padding(top = SpacingTokens.xs),
                    style = SafeDmTheme.type.bodySmall,
                    color = c.textSecondary,
                )
            }
        }
        state.groups.forEach { group ->
            item(key = "day-${group.day}") {
                Text(
                    stringResource(
                        when (group.day) {
                            DayBucket.TODAY -> R.string.alerts_today
                            DayBucket.YESTERDAY -> R.string.alerts_yesterday
                            DayBucket.EARLIER -> R.string.alerts_earlier
                        },
                    ),
                    Modifier
                        .padding(start = SpacingTokens.screen, top = SpacingTokens.lg, bottom = SpacingTokens.xs)
                        .semantics { heading() },
                    style = SafeDmTheme.type.bodySmall,
                    color = c.textSecondary,
                )
            }
            items(group.alerts.size, key = { group.alerts[it].id }) { i ->
                val alert = group.alerts[i]
                AlertRow(
                    title = stringResource(alert.category.labelRes),
                    severity = alert.severity,
                    preview = alert.preview,
                    meta = sourceMeta(alert.source, alert.receivedAtEpochMillis, alert.sourceLabel),
                    source = alert.source,
                    sourcePackage = alert.sourcePackage ?: state.sourcePackages[alert.source],
                    onClick = { onOpenAlert(alert.id) },
                    modifier = Modifier.padding(horizontal = SpacingTokens.screen),
                    showRule = i > 0,
                )
            }
        }
        item {
            Text(
                stringResource(R.string.checked_retention),
                Modifier.padding(SpacingTokens.screen),
                style = SafeDmTheme.type.caption,
                color = c.textSecondary,
            )
        }
    }
}
