package com.safedm.feature.news

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.Bulletin
import com.safedm.core.model.BulletinLevel
import com.safedm.core.ui.relativeTime

@Composable
internal fun NewsRoute(onBack: () -> Unit, onOpen: (Int) -> Unit, viewModel: NewsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val problem by viewModel.problem.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    NewsScreen(state, problem, refreshing, onBack, onOpen, viewModel::refresh)
}

@Composable
internal fun NewsScreen(
    state: NewsUiState,
    problem: NewsProblem?,
    refreshing: Boolean,
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.news_bar), Modifier.statusBarsPadding(), onNavigate = onBack)
        PullToRefreshBox(refreshing, onRetry, Modifier.weight(1f)) {
            NewsBody(state, problem, refreshing, onOpen, onRetry)
        }
    }
}

@Composable
private fun NewsBody(state: NewsUiState, problem: NewsProblem?, refreshing: Boolean, onOpen: (Int) -> Unit, onRetry: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize()) {
        if (!state.loading && state.items.isEmpty()) {
            // Défilable : le geste « tirer pour actualiser » fonctionne aussi quand la liste est vide.
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                StatusScreen(
                    SafeDmIcons.Bell,
                    stringResource(when (problem) { NewsProblem.OFFLINE -> R.string.news_empty_offline_title; NewsProblem.SERVER -> R.string.news_empty_failed_title; null -> R.string.news_empty_title }),
                    stringResource(when (problem) { NewsProblem.OFFLINE -> R.string.news_empty_offline_body; NewsProblem.SERVER -> R.string.news_empty_failed_body; null -> R.string.news_empty_body }),
                ) {
                    if (problem != null) SafeDmButton(stringResource(R.string.news_retry), onRetry, variant = ButtonVariant.Ink, loading = refreshing)
                }
            }
            return@Column
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        ) {
            DisplayTitle(stringResource(R.string.news_title), style = SafeDmTheme.type.headline)
            Text(stringResource(R.string.news_intro), style = SafeDmTheme.type.bodySmall, color = c.textBody)
            if (problem != null) {
                val offline = problem == NewsProblem.OFFLINE
                InfoNote(stringResource(if (offline) R.string.news_offline_note else R.string.news_failed_note), icon = if (offline) SafeDmIcons.Wifi else SafeDmIcons.Info)
            }
            Column {
                state.items.forEachIndexed { i, b ->
                    RuleRow(
                        title = b.title,
                        text = stringResource(b.level.labelRes) + " · " + relativeTime(b.publishedAtEpochMillis) +
                            if (!b.read) " · " + stringResource(R.string.news_unread) else "",
                        icon = b.level.icon,
                        tone = b.level.tone,
                        showRule = i > 0,
                        onClick = { onOpen(b.id) },
                    )
                }
            }
            InfoNote(stringResource(R.string.news_privacy), icon = SafeDmIcons.Lock)
        }
    }
}

internal val BulletinLevel.labelRes get() = when (this) {
    BulletinLevel.INFO -> R.string.news_level_info
    BulletinLevel.WARNING -> R.string.news_level_warning
    BulletinLevel.URGENT -> R.string.news_level_urgent
}

internal val BulletinLevel.tone get() = when (this) {
    BulletinLevel.INFO -> Tone.Brand
    BulletinLevel.WARNING -> Tone.High
    BulletinLevel.URGENT -> Tone.Critical
}

internal val BulletinLevel.icon get() = when (this) {
    BulletinLevel.INFO -> SafeDmIcons.Info
    BulletinLevel.WARNING -> SafeDmIcons.Warning
    BulletinLevel.URGENT -> SafeDmIcons.ShieldAlert
}

internal val PreviewBulletins = listOf(
    Bulletin(
        2, "Faille déjà exploitée dans WhatsApp : mettez à jour",
        "Une faille de WhatsApp est déjà utilisée par des pirates. La mise à jour la corrige.",
        BulletinLevel.URGENT, System.currentTimeMillis() - 3_600_000, action = "Ouvrez le Play Store et mettez WhatsApp à jour.",
        sourceName = "CISA (États-Unis)",
    ),
    Bulletin(
        1, "Faux agents Flooz : ils demandent votre code",
        "Depuis lundi, des escrocs appellent en se présentant comme agents Flooz et demandent le code reçu par SMS.",
        BulletinLevel.WARNING, System.currentTimeMillis() - 86_400_000 * 2, action = "Raccrochez. Un agent ne demande jamais votre code.",
        read = true,
    ),
)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun NewsPreview() = SafeDmTheme { NewsScreen(NewsUiState(false, PreviewBulletins), null, false, {}, {}, {}) }
