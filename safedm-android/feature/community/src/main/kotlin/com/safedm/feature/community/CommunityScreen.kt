package com.safedm.feature.community

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens

/** Tendance agrégée : jamais de message ni de numéro (GET /threats/community à l'étape 4). */
internal data class Trend(val title: String, val icon: ImageVector, val reports: Int, val changePercent: Int)

private val SampleTrends = listOf(
    Trend("Faux messages Mobile Money", SafeDmIcons.Money, 214, 38),
    Trend("Faux concours", SafeDmIcons.Sparkle, 126, 12),
    Trend("Proche qui a « changé de numéro »", SafeDmIcons.User, 71, 5),
    Trend("Faux liens de livraison", SafeDmIcons.Link, 40, -8),
)

@Composable
internal fun CommunityRoute(onBack: () -> Unit) = CommunityScreen(SampleTrends, isSample = true, onBack = onBack)

@Composable
internal fun CommunityScreen(trends: List<Trend>, isSample: Boolean, onBack: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.community_bar), Modifier.statusBarsPadding(), onNavigate = onBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        ) {
            DisplayTitle(stringResource(R.string.community_title), style = SafeDmTheme.type.headline)
            Text(
                stringResource(R.string.community_body) + if (isSample) " " + stringResource(R.string.community_sample) else "",
                style = SafeDmTheme.type.bodySmall,
                color = c.textBody,
            )
            Column {
                trends.forEachIndexed { i, t ->
                    RuleRow(t.title, text = pluralStringResource(R.plurals.community_reports, t.reports, t.reports), icon = t.icon, showRule = i > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(SafeDmIcons.Trend, null, Modifier.size(SizeTokens.iconTiny), tint = c.textPrimary)
                            Text(
                                (if (t.changePercent >= 0) " +" else " −") + "${kotlin.math.abs(t.changePercent)} %",
                                style = SafeDmTheme.type.labelSmall,
                                color = c.textPrimary,
                            )
                        }
                    }
                }
            }
            InfoNote(stringResource(R.string.community_privacy), icon = SafeDmIcons.Lock)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun CommunityPreview() = SafeDmTheme { CommunityScreen(SampleTrends, true) {} }
