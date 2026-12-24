package com.safedm.feature.community

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.StatusScreen
import androidx.compose.material3.CircularProgressIndicator
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.domain.CommunityTrend
import kotlin.math.abs

@Composable
internal fun CommunityRoute(onBack: () -> Unit, viewModel: CommunityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    CommunityScreen(state, refreshing, onBack, viewModel::refresh)
}

@Composable
internal fun CommunityScreen(state: CommunityUiState, refreshing: Boolean, onBack: () -> Unit, onRefresh: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.community_bar), Modifier.statusBarsPadding(), onNavigate = onBack)
        PullToRefreshBox(refreshing, onRefresh, Modifier.weight(1f)) {
            when (state) {
                CommunityUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SafeDmTheme.colors.textPrimary) }
                CommunityUiState.Offline, CommunityUiState.Failed -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    StatusScreen(
                        SafeDmIcons.Wifi,
                        stringResource(if (state == CommunityUiState.Offline) R.string.community_offline_title else R.string.community_failed_title),
                        stringResource(if (state is CommunityUiState.Failed) R.string.community_failed_body else R.string.community_offline_body),
                    ) {
                        SafeDmButton(stringResource(R.string.community_retry), onRefresh, variant = ButtonVariant.Ink, loading = refreshing)
                    }
                }
                is CommunityUiState.Content -> Trends(state.trends)
            }
        }
    }
}

@Composable
private fun Trends(trends: List<CommunityTrend>) {
    val c = SafeDmTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SpacingTokens.screen),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
    ) {
        DisplayTitle(stringResource(R.string.community_title), style = SafeDmTheme.type.headline)
        Text(stringResource(R.string.community_body), style = SafeDmTheme.type.bodySmall, color = c.textBody)
        if (trends.isEmpty()) {
            InfoNote(stringResource(R.string.community_empty), icon = SafeDmIcons.Info)
        }
        Column {
            trends.forEachIndexed { i, t ->
                val (title, icon) = t.category.display()
                RuleRow(title, text = pluralStringResource(R.plurals.community_reports, t.reports, t.reports), icon = icon, showRule = i > 0) {
                    t.changePercent?.let { change ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(SafeDmIcons.Trend, null, Modifier.size(SizeTokens.iconTiny), tint = c.textPrimary)
                            Text(
                                (if (change >= 0) " +" else " −") + "${abs(change)} %",
                                style = SafeDmTheme.type.labelSmall,
                                color = c.textPrimary,
                            )
                        }
                    }
                }
            }
        }
        InfoNote(stringResource(R.string.community_privacy), icon = SafeDmIcons.Lock)
    }
}

@Composable
private fun String.display(): Pair<String, ImageVector> = when (this) {
    "MOBILE_MONEY" -> stringResource(R.string.community_cat_money) to SafeDmIcons.Money
    "CONTEST" -> stringResource(R.string.community_cat_contest) to SafeDmIcons.Sparkle
    "JOB" -> stringResource(R.string.community_cat_job) to SafeDmIcons.User
    else -> stringResource(R.string.community_cat_other) to SafeDmIcons.Warning
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun CommunityPreview() = SafeDmTheme {
    CommunityScreen(
        CommunityUiState.Content(listOf(CommunityTrend("MOBILE_MONEY", 214, 38), CommunityTrend("CONTEST", 126, null), CommunityTrend("JOB", 40, -8))),
        false,
        {},
        {},
    )
}
