package com.safedm.feature.verify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.TopBarNavigation
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.CheckFailure

@Composable
internal fun VerifyErrorRoute(cause: CheckFailure, onClose: () -> Unit, onRetry: () -> Unit, onReport: () -> Unit) {
    VerifyErrorScreen(cause, onClose, onRetry, onReport)
}

/** Une erreur nomme sa cause, garde un réflexe de sécurité et propose « Réessayer ». */
@Composable
internal fun VerifyErrorScreen(cause: CheckFailure, onClose: () -> Unit, onRetry: () -> Unit, onReport: () -> Unit) {
    val c = SafeDmTheme.colors
    val body = when (cause) {
        CheckFailure.EMPTY_OR_UNREADABLE -> R.string.error_empty
        CheckFailure.NO_NETWORK_FOR_LINK -> R.string.error_network
        CheckFailure.INTERNAL -> R.string.error_internal
    }
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.error_bar_title), Modifier.statusBarsPadding(), navigation = TopBarNavigation.Close, onNavigate = onClose)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
        ) {
            Spacer(Modifier.height(SpacingTokens.huge))
            IconDisc(if (cause == CheckFailure.NO_NETWORK_FOR_LINK) SafeDmIcons.Wifi else SafeDmIcons.Refresh, size = DiscSize.Hero, tone = Tone.Brand)
            Spacer(Modifier.height(SpacingTokens.xxl))
            DisplayTitle(stringResource(R.string.error_title), style = SafeDmTheme.type.headline)
            Spacer(Modifier.height(SpacingTokens.lg))
            Text(stringResource(body), style = SafeDmTheme.type.bodyLarge, color = c.textBody)
            Spacer(Modifier.height(SpacingTokens.xl))
            InfoNote(stringResource(R.string.error_reflex_text), title = stringResource(R.string.error_reflex_title))
        }
        BottomActionBar {
            SafeDmButton(stringResource(R.string.error_retry), onRetry, leadingIcon = SafeDmIcons.Refresh)
            SafeDmButton(stringResource(R.string.error_report), onReport, variant = ButtonVariant.Text)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun VerifyErrorPreview() = SafeDmTheme { VerifyErrorScreen(CheckFailure.EMPTY_OR_UNREADABLE, {}, {}, {}) }
