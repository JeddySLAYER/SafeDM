package com.safedm.feature.home

import com.safedm.core.ui.relativeTime
import com.safedm.core.domain.MonitoringActivity
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.safedm.core.ui.bottomBarInset
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.Capsule
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.HeroField
import com.safedm.core.designsystem.component.LogoVariant
import com.safedm.core.designsystem.component.MistCard
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmLogo
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.model.BulletinLevel
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.floatingShadow
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.ui.AlertRow
import com.safedm.core.ui.labelRes
import com.safedm.core.ui.sourceMeta
import com.safedm.feature.home.navigation.HomeNavigation

@Composable
internal fun HomeRoute(navigation: HomeNavigation, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    HomeScreen(state, navigation, refreshing, viewModel::refresh)
}

/**
 * Accueil : la promesse sur le champ ciel, la boîte Vérifier flottante (l'objet de travail),
 * les dernières alertes, puis le défi du jour.
 */
@Composable
internal fun HomeScreen(state: HomeUiState, nav: HomeNavigation, refreshing: Boolean = false, onRefresh: () -> Unit = {}) {
    val c = SafeDmTheme.colors
    PullToRefreshBox(refreshing, onRefresh, Modifier.fillMaxSize().background(c.background)) {
    Column(
        Modifier
            .fillMaxSize()
            .bottomBarInset()
            .verticalScroll(rememberScrollState()),
    ) {
        HeroField(contentPadding = PaddingValues(start = SpacingTokens.screen, end = SpacingTokens.screen, bottom = 92.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = SpacingTokens.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SafeDmLogo(variant = LogoVariant.Full, height = 28.dp)
                AccountButton(state.accountInitial, onClick = if (state.accountInitial == null) nav.onSignIn else nav.onOpenSettings)
            }
            val (title, body) = when (state.level) {
                ProtectionLevel.NO_ACCESS -> R.string.home_title_paused to R.string.home_body_paused
                else -> R.string.home_title to R.string.home_body
            }
            DisplayTitle(stringResource(title), Modifier.padding(top = SpacingTokens.md), style = SafeDmTheme.type.displayLarge)
            Text(stringResource(body), style = SafeDmTheme.type.body, color = c.textPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm), verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                when (state.level) {
                    ProtectionLevel.NO_ACCESS ->
                        Capsule(stringResource(R.string.home_fix_access), SafeDmIcons.Bell, tone = Tone.Caution, onClick = nav.onFixAccess)
                    else -> {
                        Capsule(
                            pluralStringResource(R.plurals.home_sources_count, state.monitoredCount, state.monitoredCount),
                            SafeDmIcons.Check,
                            tone = Tone.Safe,
                            onClick = nav.onOpenStatus,
                        )
                        Capsule(activityLabel(state.activity), SafeDmIcons.Activity, tone = Tone.Neutral, onClick = nav.onOpenChecked)
                        if (state.level == ProtectionLevel.BATTERY_RISK) {
                            Capsule(stringResource(R.string.home_battery_risk), SafeDmIcons.Battery, tone = Tone.Caution, onClick = nav.onOpenStatus)
                        }
                        if (state.gmailPartial) {
                            Capsule(stringResource(R.string.home_gmail_partial), SafeDmIcons.Info, tone = Tone.Caution, onClick = nav.onOpenStatus)
                        }
                    }
                }
            }
        }
        VerifyBox(nav, Modifier.offset(y = (-72).dp).padding(horizontal = SpacingTokens.md))
        Column(
            Modifier
                .offset(y = (-48).dp)
                .padding(horizontal = SpacingTokens.screen),
        ) {
            SectionHeader(stringResource(R.string.home_latest), actionLabel = stringResource(R.string.home_see_all), onAction = nav.onSeeAllAlerts)
            if (state.latestAlerts.isEmpty()) {
                Text(stringResource(R.string.home_no_alerts), Modifier.padding(vertical = SpacingTokens.lg), style = SafeDmTheme.type.body, color = c.textSecondary)
            }
            state.latestAlerts.forEachIndexed { i, alert ->
                AlertRow(
                    title = stringResource(alert.category.labelRes),
                    severity = alert.severity,
                    preview = alert.preview,
                    meta = sourceMeta(alert.source, alert.receivedAtEpochMillis, alert.sourceLabel),
                    source = alert.source,
                    sourcePackage = alert.sourcePackage ?: state.sourcePackages[alert.source],
                    onClick = { nav.onOpenAlert(alert.id) },
                    showRule = i > 0,
                )
            }
            state.latestNews?.let { news ->
                Spacer(Modifier.height(SpacingTokens.xl))
                SectionHeader(stringResource(R.string.home_news), actionLabel = stringResource(R.string.home_see_all), onAction = nav.onOpenNews)
                RuleRow(
                    title = news.title,
                    text = news.action ?: news.body,
                    icon = if (news.level == BulletinLevel.INFO) SafeDmIcons.Info else SafeDmIcons.Warning,
                    tone = when (news.level) {
                        BulletinLevel.INFO -> Tone.Brand
                        BulletinLevel.WARNING -> Tone.High
                        BulletinLevel.URGENT -> Tone.Critical
                    },
                    showRule = false,
                    onClick = nav.onOpenNews,
                )
            }
            Spacer(Modifier.height(SpacingTokens.xxl))
            MistCard {
                Text(
                    when {
                        state.challengeDoneToday && state.streakDays > 1 ->
                            pluralStringResource(R.plurals.home_challenge_streak, state.streakDays, state.streakDays)
                        state.challengeDoneToday -> stringResource(R.string.home_challenge_done)
                        else -> stringResource(R.string.home_challenge_meta)
                    },
                    style = SafeDmTheme.type.caption,
                    color = c.textSecondary,
                )
                DisplayTitle(stringResource(R.string.home_challenge_title), style = SafeDmTheme.type.title)
                Text(stringResource(R.string.home_challenge_body), style = SafeDmTheme.type.body, color = c.textBody)
                SafeDmButton(
                    stringResource(if (state.challengeDoneToday) R.string.home_challenge_again else R.string.home_challenge_start),
                    nav.onStartChallenge,
                    variant = ButtonVariant.Ink,
                    leadingIcon = SafeDmIcons.Play,
                    fullWidth = false,
                    small = true,
                )
            }
        }
    }
    }
}

/** « 14 messages vérifiés aujourd'hui », sinon l'heure du dernier, sinon l'attente du premier. */
@Composable
private fun activityLabel(a: MonitoringActivity): String {
    val last = a.lastCheckedAtEpochMillis
    return when {
        a.checkedToday > 0 -> pluralStringResource(R.plurals.home_checked_today, a.checkedToday, a.checkedToday)
        last != null -> stringResource(R.string.home_checked_last, relativeTime(last))
        else -> stringResource(R.string.home_checked_none)
    }
}

/**
 * Compte facultatif, aligné sur la marge droite comme le logo à gauche.
 * Non connecté : silhouette sur blanc. Connecté : l'initiale de l'e-mail sur encre.
 */
@Composable
private fun AccountButton(initial: String?, onClick: () -> Unit) {
    val c = SafeDmTheme.colors
    val label = stringResource(if (initial == null) R.string.home_account else R.string.home_account_signed_in)
    Box(
        Modifier
            .size(SizeTokens.minTouch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(if (initial == null) c.surface else c.actionInk, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (initial == null) {
                Icon(SafeDmIcons.User, null, Modifier.size(SizeTokens.iconSmall), tint = c.textPrimary)
            } else {
                Text(initial, style = SafeDmTheme.type.label, color = c.onActionInk)
            }
        }
    }
}

/** La boîte Vérifier : champ factice qui ouvre la feuille de vérification, plus QR et fichier. */
@Composable
private fun VerifyBox(nav: HomeNavigation, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .floatingShadow()
            .background(c.surface, ShapeTokens.card)
            .padding(SpacingTokens.xl),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
    ) {
        Text(stringResource(R.string.home_check_title), style = SafeDmTheme.type.section, color = c.textPrimary)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(ShapeTokens.pill)
                .border(1.5.dp, c.textDisabled, ShapeTokens.pill)
                .clickable(role = Role.Button, onClick = nav.onVerify)
                .padding(start = SpacingTokens.lg, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
        ) {
            Icon(SafeDmIcons.Search, null, Modifier.size(SizeTokens.iconSmall), tint = c.textSecondary)
            Text(stringResource(R.string.home_check_placeholder), Modifier.weight(1f), style = SafeDmTheme.type.body, color = c.textSecondary)
            SafeDmButton(stringResource(R.string.home_check_action), nav.onVerify, fullWidth = false, small = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
            SafeDmButton(stringResource(R.string.home_scan_qr), nav.onScanQr, Modifier.weight(1f), variant = ButtonVariant.Tonal, leadingIcon = SafeDmIcons.QrCode, small = true)
            // Pas de bouton tant que l'analyse de fichiers n'existe pas (aucun élément d'interface sans effet).
            nav.onPickFile?.let { SafeDmButton(stringResource(R.string.home_file), it, Modifier.weight(1f), variant = ButtonVariant.Tonal, leadingIcon = SafeDmIcons.File, small = true) }
        }
    }
}

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomePreview() = SafeDmTheme {
    HomeScreen(HomeUiState(monitoredCount = 3), HomeNavigation({}, {}, {}, {}, {}, {}, {}, {}, {}, {}))
}
