package com.safedm.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.Capsule
import com.safedm.core.designsystem.component.CapsuleSurface
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReportDoneViewModel @Inject constructor(private val reports: ReportRepository) : ViewModel() {
    suspend fun withdraw(reportId: Int) = reports.withdraw(reportId)
}

private enum class Withdraw { IDLE, RUNNING, DONE, FAILED }

@Composable
internal fun ReportDoneRoute(reportId: Int, onHome: () -> Unit, viewModel: ReportDoneViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    var withdraw by rememberSaveable { mutableStateOf(Withdraw.IDLE) }
    ReportDoneScreen(
        withdrawn = withdraw == Withdraw.DONE,
        withdrawing = withdraw == Withdraw.RUNNING,
        withdrawFailed = withdraw == Withdraw.FAILED,
        onHome = onHome,
        onCancel = {
            withdraw = Withdraw.RUNNING
            scope.launch { withdraw = if (viewModel.withdraw(reportId)) Withdraw.DONE else Withdraw.FAILED }
        },
    )
}

@Composable
internal fun ReportDoneScreen(withdrawn: Boolean, withdrawing: Boolean, withdrawFailed: Boolean, onHome: () -> Unit, onCancel: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier
                .weight(1f)
                .statusBarsPadding()
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.Center,
        ) {
            IconDisc(if (withdrawn) SafeDmIcons.Close else SafeDmIcons.Check, size = DiscSize.Hero, tone = if (withdrawn) Tone.Neutral else Tone.Safe)
            Spacer(Modifier.height(SpacingTokens.xxl))
            DisplayTitle(stringResource(if (withdrawn) R.string.done_withdrawn_title else R.string.done_title))
            Spacer(Modifier.height(SpacingTokens.md))
            Text(stringResource(if (withdrawn) R.string.done_withdrawn_body else R.string.done_body), style = SafeDmTheme.type.bodyLarge, color = c.textBody)
            if (!withdrawn) {
                Spacer(Modifier.height(SpacingTokens.xl))
                Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                    Capsule(stringResource(R.string.done_fingerprint), SafeDmIcons.Lock, surface = CapsuleSurface.Mist)
                    Capsule(stringResource(R.string.done_no_text), SafeDmIcons.Close, surface = CapsuleSurface.Mist)
                }
            }
            if (withdrawFailed) {
                Spacer(Modifier.height(SpacingTokens.lg))
                InfoNote(stringResource(R.string.done_withdraw_failed), icon = SafeDmIcons.Info, tone = Tone.Caution)
            }
        }
        BottomActionBar {
            SafeDmButton(stringResource(R.string.done_home), onHome)
            if (!withdrawn) SafeDmButton(stringResource(R.string.done_cancel), onCancel, variant = ButtonVariant.Text, loading = withdrawing)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ReportDonePreview() = SafeDmTheme { ReportDoneScreen(false, false, false, {}, {}) }
