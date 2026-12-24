package com.safedm.feature.alerts

import com.safedm.core.ui.bottomBarInset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.Capsule
import com.safedm.core.designsystem.component.CapsuleSurface
import com.safedm.core.designsystem.component.FilterChipItem
import com.safedm.core.designsystem.component.FilterChipRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.ScreenTitle
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.Severity
import com.safedm.core.ui.AlertRow
import com.safedm.core.ui.labelRes
import com.safedm.core.ui.sourceMeta
import com.safedm.core.ui.tone

@Composable
internal fun AlertsRoute(
    onOpenAlert: (String) -> Unit,
    onVerify: () -> Unit,
    onOpenSources: () -> Unit,
    onManageHistory: () -> Unit,
    viewModel: AlertsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlertsScreen(state, viewModel::onAction, onOpenAlert, onVerify, onOpenSources, onManageHistory)
}

@Composable
internal fun AlertsScreen(
    state: AlertsUiState,
    onAction: (AlertsAction) -> Unit,
    onOpenAlert: (String) -> Unit,
    onVerify: () -> Unit,
    onOpenSources: () -> Unit,
    onManageHistory: () -> Unit,
) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).bottomBarInset().statusBarsPadding()) {
        ScreenTitle(stringResource(R.string.alerts_title))
        when (state) {
            AlertsUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.actionPrimary) }
            AlertsUiState.Empty -> StatusScreen(
                icon = SafeDmIcons.ShieldCheck,
                title = stringResource(R.string.alerts_empty_title),
                body = stringResource(R.string.alerts_empty_body),
                tone = Tone.Safe,
            ) {
                SafeDmButton(stringResource(R.string.alerts_empty_verify), onVerify)
                SafeDmButton(stringResource(R.string.alerts_empty_sources), onOpenSources, variant = ButtonVariant.Text)
            }
            is AlertsUiState.Content -> AlertsList(state, onAction, onOpenAlert, onManageHistory)
        }
    }
}

private val FilterOrder = listOf(Severity.CRITICAL, Severity.HIGH, Severity.UNCERTAIN, Severity.MEDIUM)

@Composable
private fun AlertsList(
    state: AlertsUiState.Content,
    onAction: (AlertsAction) -> Unit,
    onOpenAlert: (String) -> Unit,
    onManageHistory: () -> Unit,
) {
    val c = SafeDmTheme.colors
    val chips = buildList {
        add(FilterChipItem(stringResource(R.string.alerts_filter_all), state.filter == null, { onAction(AlertsAction.FilterChanged(null)) }))
        FilterOrder.forEach { s ->
            val n = state.counts[s] ?: 0
            if (n > 0) add(FilterChipItem(stringResource(s.labelRes), state.filter == s, { onAction(AlertsAction.FilterChanged(s)) }, n))
        }
    }
    LazyColumn(contentPadding = PaddingValues(bottom = SpacingTokens.xxl)) {
        item { FilterChipRow(chips, Modifier.padding(vertical = SpacingTokens.sm)) }
        if (state.groups.isEmpty()) {
            item { Text(stringResource(R.string.alerts_filter_empty), Modifier.padding(SpacingTokens.screen), style = SafeDmTheme.type.body, color = c.textSecondary) }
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
                    extra = when {
                        alert.similarCount > 0 -> {
                            {
                                Capsule(
                                    pluralStringResource(R.plurals.alerts_similar, alert.similarCount, alert.similarCount),
                                    SafeDmIcons.List,
                                    Modifier.padding(top = SpacingTokens.sm),
                                    surface = CapsuleSurface.Mist,
                                )
                            }
                        }
                        alert.note != null -> {
                            { Text(alert.note!!, Modifier.padding(top = SpacingTokens.xs), style = SafeDmTheme.type.bodySmall, color = c.textPrimary) }
                        }
                        else -> null
                    },
                )
            }
        }
        item {
            Column(Modifier.padding(SpacingTokens.screen), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.alerts_retention), style = SafeDmTheme.type.caption, color = c.textSecondary)
                SafeDmButton(stringResource(R.string.alerts_manage), onManageHistory, variant = ButtonVariant.Text, fullWidth = false, small = true)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun AlertsEmptyPreview() = SafeDmTheme { AlertsScreen(AlertsUiState.Empty, {}, {}, {}, {}, {}) }
