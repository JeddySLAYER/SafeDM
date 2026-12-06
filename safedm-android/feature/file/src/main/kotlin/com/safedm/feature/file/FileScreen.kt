package com.safedm.feature.file

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.HeroField
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.component.TopBarNavigation
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.FileReport
import com.safedm.core.model.Reason
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.core.ui.OnlineCheckSection
import com.safedm.core.ui.OnlineCheckState
import com.safedm.core.ui.icon
import com.safedm.core.ui.tone

@Composable
internal fun FileRoute(onClose: () -> Unit, viewModel: FileViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val online by viewModel.online.collectAsStateWithLifecycle()
    FileScreen(state, online, onClose, viewModel::checkOnline)
}

@Composable
internal fun FileScreen(state: FileUiState, online: OnlineCheckState, onClose: () -> Unit, onCheckOnline: () -> Unit) {
    val c = SafeDmTheme.colors
    when (state) {
        FileUiState.Loading -> Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
            SafeDmTopBar("", navigation = TopBarNavigation.Close, navigationLabel = stringResource(R.string.file_close), onNavigate = onClose)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SpacingTokens.md)) {
                    CircularProgressIndicator(color = c.actionPrimary)
                    Text(stringResource(R.string.file_analysing), style = SafeDmTheme.type.body, color = c.textBody)
                }
            }
        }
        FileUiState.Unreadable, is FileUiState.TooLarge -> Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
            SafeDmTopBar("", navigation = TopBarNavigation.Close, navigationLabel = stringResource(R.string.file_close), onNavigate = onClose)
            StatusScreen(
                icon = SafeDmIcons.File,
                title = stringResource(if (state is FileUiState.TooLarge) R.string.file_toolarge_title else R.string.file_unreadable_title),
                body = stringResource(if (state is FileUiState.TooLarge) R.string.file_toolarge_body else R.string.file_unreadable_body),
                tone = Tone.Caution,
            )
        }
        is FileUiState.Done -> Report(state.report, online, onClose, onCheckOnline)
    }
}

@Composable
private fun Report(report: FileReport, online: OnlineCheckState, onClose: () -> Unit, onCheckOnline: () -> Unit) {
    val c = SafeDmTheme.colors
    val danger = report.severity >= Severity.MEDIUM
    val tone = when {
        danger -> report.severity.tone
        report.severity == Severity.UNCERTAIN -> Tone.Caution
        else -> Tone.Safe
    }
    Column(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HeroField(tone = tone) {
                SafeDmTopBar("", Modifier.statusBarsPadding(), navigation = TopBarNavigation.Close, navigationLabel = stringResource(R.string.file_close), onNavigate = onClose)
                IconDisc(if (danger) SafeDmIcons.ShieldAlert else SafeDmIcons.ShieldCheck, size = DiscSize.XLarge, container = c.surface, content = if (danger) c.severity.critical.badge else c.severity.safe.badge)
                DisplayTitle(
                    stringResource(
                        when {
                            danger -> R.string.file_title_danger
                            report.severity == Severity.UNCERTAIN -> R.string.file_title_unsure
                            else -> R.string.file_title_safe
                        },
                    ),
                )
                Text(report.summary, style = SafeDmTheme.type.bodyLarge)
            }
            Column(Modifier.padding(SpacingTokens.screen), verticalArrangement = Arrangement.spacedBy(SpacingTokens.md)) {
                SectionHeader(stringResource(R.string.file_about))
                Column(
                    Modifier.fillMaxWidth().background(c.surfaceMist, ShapeTokens.field).padding(SpacingTokens.lg),
                    verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
                ) {
                    Fact(stringResource(R.string.file_name), report.name)
                    Fact(stringResource(R.string.file_type), report.typeLabel)
                    Fact(stringResource(R.string.file_size), sizeLabel(report.sizeBytes))
                    Fact(stringResource(R.string.file_fingerprint), report.sha256.take(16) + "…")
                }
                SectionHeader(stringResource(R.string.file_why))
                Column {
                    report.reasons.forEachIndexed { i, r -> RuleRow(r.title, text = r.detail, icon = r.kind.icon, tone = r.kind.tone, showRule = i > 0) }
                }
                if (report.advice.isNotEmpty()) {
                    SectionHeader(stringResource(R.string.file_what_to_do))
                    Column {
                        report.advice.forEachIndexed { i, a -> RuleRow(a, icon = SafeDmIcons.Check, tone = Tone.Brand, showRule = i > 0) }
                    }
                }
                OnlineCheckSection(online, onCheckOnline, stringResource(R.string.file_online_idle))
            }
        }
        BottomActionBar {
            SafeDmButton(stringResource(if (danger) R.string.file_dont_open else R.string.file_done), onClose, variant = ButtonVariant.Ink)
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    val c = SafeDmTheme.colors
    Column {
        Text(label, style = SafeDmTheme.type.caption, color = c.textSecondary)
        Text(value, style = SafeDmTheme.type.body, color = c.textPrimary)
    }
}

@Composable
private fun sizeLabel(bytes: Long): String = when {
    bytes < 1_000_000 -> stringResource(R.string.file_size_kb, ((bytes + 999) / 1000).toInt())
    else -> stringResource(R.string.file_size_mb, bytes / 1_000_000.0)
}

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun FilePreview() = SafeDmTheme {
    FileScreen(
        FileUiState.Done(
            FileReport(
                "1", "facture.pdf", 482_113, "Programme Windows", "ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12", Severity.CRITICAL,
                "Ce fichier peut installer un programme ou voler vos informations.",
                listOf(Reason(ReasonKind.RISKY_FILE, "Le fichier n’est pas ce qu’il prétend être", "Il se présente comme « .pdf » mais son contenu est : programme windows.")),
                listOf("Ne l’ouvrez pas et ne l’installez pas."),
            ),
        ),
        OnlineCheckState.Idle, {}, {},
    )
}
