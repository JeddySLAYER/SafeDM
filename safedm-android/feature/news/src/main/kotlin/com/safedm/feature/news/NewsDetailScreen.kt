package com.safedm.feature.news

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.model.Bulletin
import com.safedm.core.ui.relativeTime

@Composable
internal fun NewsDetailRoute(onBack: () -> Unit, onOpenSource: (String) -> Unit, viewModel: NewsDetailViewModel = hiltViewModel()) {
    val bulletin by viewModel.bulletin.collectAsStateWithLifecycle()
    NewsDetailScreen(bulletin, onBack, onOpenSource)
}

@Composable
internal fun NewsDetailScreen(bulletin: Bulletin?, onBack: () -> Unit, onOpenSource: (String) -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.news_bar), Modifier.statusBarsPadding(), onNavigate = onBack)
        if (bulletin == null) {
            Column(Modifier.weight(1f)) {
                StatusScreen(SafeDmIcons.Bell, stringResource(R.string.news_missing_title), stringResource(R.string.news_missing_body))
            }
            return@Column
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        ) {
            Text(
                stringResource(bulletin.level.labelRes) + " · " + relativeTime(bulletin.publishedAtEpochMillis),
                style = SafeDmTheme.type.caption,
                color = c.textSecondary,
            )
            DisplayTitle(bulletin.title, style = SafeDmTheme.type.headline)
            bulletin.action?.let {
                InfoNote(it, title = stringResource(R.string.news_action), icon = bulletin.level.icon, tone = bulletin.level.tone)
            }
            Text(bulletin.body, style = SafeDmTheme.type.body, color = c.textBody)
            if (bulletin.sourceName != null || bulletin.sourceUrl != null) {
                RuleRow(
                    title = stringResource(R.string.news_source),
                    text = bulletin.sourceName ?: bulletin.sourceUrl,
                    icon = SafeDmIcons.Link,
                    onClick = bulletin.sourceUrl?.let { url -> { onOpenSource(url) } },
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun NewsDetailPreview() = SafeDmTheme { NewsDetailScreen(PreviewBulletins.first(), {}, {}) }
