package com.safedm.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.MistCard
import com.safedm.core.designsystem.component.RadioOption
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTextField
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.ReportCategory

/**
 * [sendNow] : vrai au retour de la connexion lancée par « Se connecter et envoyer » ;
 * l'envoi part alors tout seul, sans second appui.
 */
@Composable
internal fun ReportRoute(
    sendNow: Boolean,
    onSendNowConsumed: () -> Unit,
    onBack: () -> Unit,
    onNeedLogin: () -> Unit,
    onSent: (reportId: Int) -> Unit,
    viewModel: ReportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnSent by rememberUpdatedState(onSent)
    val latestOnNeedLogin by rememberUpdatedState(onNeedLogin)
    LaunchedEffect(viewModel) {
        viewModel.effect.collect {
            when (it) {
                is ReportEffect.Sent -> latestOnSent(it.reportId)
                ReportEffect.NeedsSignIn -> latestOnNeedLogin()
            }
        }
    }
    LaunchedEffect(sendNow, state.signedIn) {
        if (sendNow && state.signedIn) {
            onSendNowConsumed()
            viewModel.send()
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    ReportScreen(state, viewModel::select, viewModel::editText, onBack, onSubmit = {
        keyboard?.hide()
        if (state.signedIn) viewModel.send() else onNeedLogin()
    })
}

@Composable
internal fun ReportScreen(
    state: ReportUiState,
    onSelect: (ReportCategory) -> Unit,
    onText: (String) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
) {
    val c = SafeDmTheme.colors
    val options = listOf(
        ReportCategory.MOBILE_MONEY to R.string.report_type_money,
        ReportCategory.CONTEST to R.string.report_type_contest,
        ReportCategory.JOB to R.string.report_type_job,
        ReportCategory.UNKNOWN to R.string.report_type_unknown,
    )
    Column(Modifier.fillMaxSize().background(c.background).imePadding()) {
        SafeDmTopBar(stringResource(R.string.report_bar), Modifier.statusBarsPadding(), onNavigate = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        ) {
            DisplayTitle(stringResource(R.string.report_title), style = SafeDmTheme.type.headline)
            if (!state.fromAlert) {
                SafeDmTextField(
                    state.text,
                    onText,
                    stringResource(R.string.report_text_label),
                    placeholder = stringResource(R.string.report_text_placeholder),
                    singleLine = false,
                    minLines = 4,
                    error = if (state.error == ReportError.EMPTY_TEXT) stringResource(R.string.report_text_empty) else null,
                )
            }
            Text(stringResource(R.string.report_type_question), style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                options.forEach { (type, label) -> RadioOption(stringResource(label), state.category == type, { onSelect(type) }) }
            }
            MistCard {
                Text(stringResource(R.string.report_sent_title), style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
                InfoNote(stringResource(R.string.report_sent_type), icon = SafeDmIcons.Check, tone = Tone.Safe, plain = true)
                InfoNote(stringResource(R.string.report_sent_fingerprint), icon = SafeDmIcons.Check, tone = Tone.Safe, plain = true)
                InfoNote(stringResource(R.string.report_sent_never), icon = SafeDmIcons.Close, tone = Tone.Critical, plain = true)
            }
            when (state.error) {
                ReportError.OFFLINE -> InfoNote(stringResource(R.string.report_error_offline), icon = SafeDmIcons.Info, tone = Tone.Caution)
                ReportError.FAILED -> InfoNote(stringResource(R.string.report_error_failed), icon = SafeDmIcons.Info, tone = Tone.Caution)
                else -> if (!state.signedIn) InfoNote(stringResource(R.string.report_account_note), icon = SafeDmIcons.User, plain = true)
            }
        }
        BottomActionBar {
            SafeDmButton(
                stringResource(if (state.signedIn) R.string.report_send_signed_in else R.string.report_send_sign_in),
                onSubmit,
                loading = state.sending,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ReportPreview() = SafeDmTheme { ReportScreen(ReportUiState(fromAlert = false), {}, {}, {}, {}) }
