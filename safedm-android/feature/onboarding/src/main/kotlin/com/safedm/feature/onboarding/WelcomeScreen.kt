package com.safedm.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.Capsule
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.LogoVariant
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmLogo
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens

@Composable
internal fun WelcomeRoute(onStart: () -> Unit, onOpenLegal: (terms: Boolean) -> Unit) {
    WelcomeScreen(onStart = onStart, onOpenLegal = onOpenLegal)
}

/** Bienvenue : la promesse sur le champ ciel, trois faits rassurants, une seule action. */
@Composable
internal fun WelcomeScreen(onStart: () -> Unit, onOpenLegal: (terms: Boolean) -> Unit) {
    val c = SafeDmTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.fieldHero)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = SpacingTokens.screen),
    ) {
        SafeDmLogo(Modifier.padding(top = SpacingTokens.lg), variant = LogoVariant.Full, height = 36.dp)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(SpacingTokens.xxl))
            DisplayTitle(stringResource(R.string.welcome_title), style = SafeDmTheme.type.displayLarge)
            Spacer(Modifier.height(SpacingTokens.lg))
            Text(stringResource(R.string.welcome_body), style = SafeDmTheme.type.bodyLarge.copy(fontSize = SafeDmTheme.type.section.fontSize), color = c.textPrimary)
            Spacer(Modifier.height(SpacingTokens.xxl))
            Column(verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                Capsule(stringResource(R.string.welcome_fact_local), SafeDmIcons.Lock)
                Capsule(stringResource(R.string.welcome_fact_offline), SafeDmIcons.Wifi)
                Capsule(stringResource(R.string.welcome_fact_account), SafeDmIcons.User)
            }
        }
        SafeDmButton(stringResource(R.string.welcome_start), onStart, Modifier.padding(top = SpacingTokens.lg), variant = ButtonVariant.Ink)
        LegalText(onOpenLegal, Modifier.padding(vertical = SpacingTokens.md))
    }
}

@Composable
private fun LegalText(onOpenLegal: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    val linkStyle = TextLinkStyles(SpanStyle(color = c.textPrimary, textDecoration = TextDecoration.Underline))
    val terms = stringResource(R.string.welcome_legal_terms)
    val privacy = stringResource(R.string.welcome_legal_privacy)
    val template = stringResource(R.string.welcome_legal, "\u0001", "\u0002")
    val text = buildAnnotatedString {
        template.forEach { ch ->
            when (ch) {
                '\u0001' -> withLink(LinkAnnotation.Clickable("terms", linkStyle) { onOpenLegal(true) }) { append(terms) }
                '\u0002' -> withLink(LinkAnnotation.Clickable("privacy", linkStyle) { onOpenLegal(false) }) { append(privacy) }
                else -> append(ch)
            }
        }
    }
    Text(text, modifier.fillMaxWidth(), style = SafeDmTheme.type.caption.copy(textAlign = TextAlign.Center), color = c.textBody)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun WelcomePreview() = SafeDmTheme { WelcomeScreen({}, {}) }
