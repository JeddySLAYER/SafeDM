package com.safedm.feature.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.MessageQuote
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.component.UrlPill
import com.safedm.core.designsystem.component.rangesOf
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.Alert
import com.safedm.core.model.FactKind
import com.safedm.core.model.Severity
import com.safedm.core.ui.VerdictHeader
import com.safedm.core.ui.icon
import com.safedm.core.ui.labelRes
import com.safedm.core.ui.lessonId
import com.safedm.core.ui.sourceMeta
import com.safedm.core.ui.tone

@Composable
internal fun ResultRoute(
    onBack: () -> Unit,
    onReport: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    onLearn: (String) -> Unit = {},
    viewModel: ResultViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ResultScreen(
        state = state,
        onBack = onBack,
        onDelete = { viewModel.delete(onBack) },
        onNotScam = { viewModel.markNotScam(onBack) },
        onReport = onReport,
        onOpenLink = onOpenLink,
        onLearn = onLearn,
    )
}

@Composable
internal fun ResultScreen(
    state: ResultUiState,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onNotScam: () -> Unit,
    onReport: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    onLearn: (String) -> Unit = {},
) {
    val c = SafeDmTheme.colors
    when (state) {
        ResultUiState.Loading -> Box(Modifier.fillMaxSize().background(c.background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = c.actionPrimary)
        }
        ResultUiState.Missing -> Column(Modifier.fillMaxSize().background(c.background)) {
            SafeDmTopBar("", Modifier.statusBarsPadding(), onNavigate = onBack)
            StatusScreen(SafeDmIcons.Clock, stringResource(R.string.result_missing_title), stringResource(R.string.result_missing_body)) {
                SafeDmButton(stringResource(R.string.result_back), onBack)
            }
        }
        is ResultUiState.Content -> if (state.alert.severity == Severity.SAFE) {
            SafeResult(state.alert, onBack, onReport)
        } else {
            ThreatResult(state.alert, onBack, onDelete, onNotScam, onReport, onOpenLink, onLearn)
        }
    }
}

/** Verdict menaçant ou incertain : la décision, le message surligné, pourquoi, quoi faire. */
@Composable
private fun ThreatResult(
    alert: Alert,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onNotScam: () -> Unit,
    onReport: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    onLearn: (String) -> Unit,
) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            VerdictHeader(
                severity = alert.severity,
                category = stringResource(alert.category.labelRes),
                decision = alert.decision,
                summary = alert.summary,
                topBar = {
                    SafeDmTopBar(
                        "",
                        Modifier.statusBarsPadding(),
                        onNavigate = onBack,
                        actions = {
                            IconButton(onClick = onDelete) { Icon(SafeDmIcons.Trash, stringResource(R.string.result_delete)) }
                        },
                    )
                },
            )
            Column(
                Modifier.padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.lg),
                verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
            ) {
                SectionHeader(stringResource(R.string.result_message), trailingText = sourceMeta(alert.source, alert.receivedAtEpochMillis, alert.sourceLabel))
                if (alert.sender != null && alert.senderNote != null) {
                    SenderNote(alert.sender!!, alert.senderNote!!)
                }
                MessageQuote(alert.message, highlights = rangesOf(alert.message, alert.highlights))
                alert.url?.let { url ->
                    UrlPill(url, tone = if (alert.severity == Severity.CRITICAL) Tone.Critical else alert.severity.tone, emphasis = alert.urlEmphasis, onClick = { onOpenLink(url) })
                }
                alert.note?.let { InfoNote(it, icon = SafeDmIcons.Info) }
            }
            if (alert.reasons.isNotEmpty()) {
                Column(Modifier.padding(horizontal = SpacingTokens.screen)) {
                    SectionHeader(
                        stringResource(if (alert.severity.isThreat) R.string.result_why_threat else R.string.result_why_uncertain),
                    )
                    alert.reasons.forEachIndexed { i, reason ->
                        RuleRow(reason.title, text = reason.detail, icon = reason.kind.icon, tone = reason.kind.tone, showRule = i > 0)
                    }
                }
            }
            if (alert.facts.isNotEmpty()) {
                Column(Modifier.padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.md)) {
                    SectionHeader(stringResource(R.string.result_facts))
                    alert.facts.forEachIndexed { i, fact ->
                        RuleRow(fact.value, text = stringResource(fact.kind.labelRes), icon = fact.kind.icon, tone = Tone.Brand, discSize = DiscSize.Small, showRule = i > 0)
                    }
                }
            }
            if (alert.advice.isNotEmpty()) {
                Column(Modifier.padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.md)) {
                    SectionHeader(stringResource(R.string.result_what_to_do))
                    alert.advice.forEachIndexed { i, advice ->
                        RuleRow(advice, icon = SafeDmIcons.Check, tone = Tone.Safe, discSize = DiscSize.Small, showRule = i > 0)
                    }
                }
            }
            alert.category.lessonId?.let { lessonId ->
                // Le bon moment pour apprendre : juste après avoir vu le piège en vrai.
                RuleRow(
                    stringResource(R.string.result_learn),
                    text = stringResource(R.string.result_learn_sub),
                    icon = SafeDmIcons.Book,
                    modifier = Modifier.padding(horizontal = SpacingTokens.screen),
                    onClick = { onLearn(lessonId) },
                )
            }
            Text(
                stringResource(R.string.result_footer, alert.riskScore),
                Modifier.padding(SpacingTokens.screen),
                style = SafeDmTheme.type.caption,
                color = c.textSecondary,
            )
        }
        BottomActionBar {
            Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                SafeDmButton(stringResource(R.string.result_not_scam), onNotScam, Modifier.weight(1f), variant = ButtonVariant.Outline)
                SafeDmButton(stringResource(R.string.result_report), { onReport(alert.id) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SenderNote(sender: String, note: String) {
    val c = SafeDmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surfaceMist, ShapeTokens.field)
            .padding(SpacingTokens.md),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDisc(SafeDmIcons.Phone, size = DiscSize.Small, container = c.surface)
        val template = stringResource(R.string.result_sender, "\u0000", note)
        val (before, after) = template.split("\u0000").let { it[0] to it.getOrElse(1) { "" } }
        Text(
            buildAnnotatedString {
                append(before)
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = c.textPrimary)) { append(sender) }
                append(after)
            },
            style = SafeDmTheme.type.bodySmall,
            color = c.textBody,
        )
    }
}

/** Verdict « Sûr » : rassurer, montrer ce qui a été vérifié, garder une porte ouverte. */
@Composable
private fun SafeResult(alert: Alert, onBack: () -> Unit, onReport: (String) -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            VerdictHeader(
                severity = alert.severity,
                category = sourceMeta(alert.source, alert.receivedAtEpochMillis, alert.sourceLabel),
                decision = alert.decision,
                summary = alert.summary,
                topBar = { SafeDmTopBar("", Modifier.statusBarsPadding(), onNavigate = onBack) },
            )
            Column(Modifier.padding(SpacingTokens.screen)) {
                SectionHeader(stringResource(R.string.result_checked))
                alert.reasons.forEachIndexed { i, reason ->
                    RuleRow(reason.title, icon = SafeDmIcons.Check, tone = Tone.Safe, discSize = DiscSize.Small, showRule = i > 0)
                }
                Spacer(Modifier.height(SpacingTokens.lg))
                alert.note?.let { InfoNote(it, icon = SafeDmIcons.Info) }
            }
        }
        BottomActionBar {
            SafeDmButton(stringResource(R.string.result_done), onBack)
            SafeDmButton(stringResource(R.string.result_think_scam), { onReport(alert.id) }, variant = ButtonVariant.Text)
        }
    }
}

@Preview(widthDp = 390, heightDp = 1400)
@Composable
private fun ResultPreview() = SafeDmTheme {
    ResultScreen(
        ResultUiState.Content(
            Alert(
                id = "p", source = com.safedm.core.model.MessageSource.WHATSAPP, severity = Severity.CRITICAL,
                category = com.safedm.core.model.ThreatCategory.MOBILE_MONEY, receivedAtEpochMillis = 0, preview = "",
                message = "Cher client, votre compte Flooz sera bloqué dans 2h.", decision = "Ne répondez pas.",
                summary = "Ce message se fait passer pour Flooz.", highlights = listOf("Flooz sera bloqué dans 2h"),
                url = "flooz-secure.verif-tg.com", urlEmphasis = "verif-tg.com", riskScore = 87,
            ),
        ),
        {}, {}, {}, {}, {},
    )
}

private val FactKind.labelRes: Int
    get() = when (this) {
        FactKind.AMOUNT -> R.string.fact_amount
        FactKind.PHONE -> R.string.fact_phone
        FactKind.USSD -> R.string.fact_ussd
        FactKind.OPERATOR -> R.string.fact_operator
        FactKind.LINK -> R.string.fact_link
        FactKind.DEADLINE -> R.string.fact_deadline
    }

private val FactKind.icon: ImageVector
    get() = when (this) {
        FactKind.AMOUNT, FactKind.OPERATOR -> SafeDmIcons.Money
        FactKind.PHONE, FactKind.USSD -> SafeDmIcons.Phone
        FactKind.LINK -> SafeDmIcons.Link
        FactKind.DEADLINE -> SafeDmIcons.Clock
    }
