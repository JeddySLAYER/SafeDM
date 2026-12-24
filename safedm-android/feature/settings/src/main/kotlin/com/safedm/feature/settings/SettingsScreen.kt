package com.safedm.feature.settings

import com.safedm.core.ui.bottomBarInset
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.LogoVariant
import com.safedm.core.designsystem.component.SafeDmLogo
import com.safedm.core.designsystem.component.ScreenTitle
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.component.SettingRow
import com.safedm.core.designsystem.component.SettingTrailing
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.model.MessageSource
import com.safedm.core.ui.labelRes
import com.safedm.core.ui.rememberLinkGuardToggle
import com.safedm.feature.settings.navigation.SettingsNavigation


@Composable
internal fun SettingsRoute(nav: SettingsNavigation, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toggleLinkGuard = rememberLinkGuardToggle(state.status.linkGuard, viewModel::refreshStatus)
    SettingsScreen(state, nav, viewModel::onAction, toggleLinkGuard)
}

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    nav: SettingsNavigation,
    onAction: (SettingsAction) -> Unit,
    onToggleLinkGuard: () -> Unit = {},
) {
    val c = SafeDmTheme.colors
    val prefs = state.prefs
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .bottomBarInset()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenTitle(stringResource(R.string.settings_title))
        AccountCard(prefs.accountName, nav.onSignIn, { onAction(SettingsAction.SignOut) }, Modifier.padding(horizontal = SpacingTokens.screen))
        Column(Modifier.padding(horizontal = SpacingTokens.screen)) {
            SectionHeader(stringResource(R.string.settings_protection), Modifier.padding(top = SpacingTokens.lg))
            SettingRow(stringResource(R.string.settings_sources), subtitle = sourcesSummary(state.monitored, state.prefs.otherApps.size), icon = SafeDmIcons.ShieldCheck, showRule = false, onClick = nav.onOpenSources)
            SettingRow(
                stringResource(R.string.settings_link_check),
                subtitle = stringResource(if (state.status.linkGuard) R.string.settings_link_check_on else R.string.settings_link_check_off),
                icon = SafeDmIcons.Link,
                trailing = SettingTrailing.Toggle(state.status.linkGuard) { onToggleLinkGuard() },
            )
            SettingRow(
                stringResource(R.string.settings_online),
                subtitle = stringResource(R.string.settings_online_sub),
                icon = SafeDmIcons.Cloud,
                trailing = SettingTrailing.Toggle(prefs.onlineCheck) { onAction(SettingsAction.OnlineCheck(it)) },
            )
            SettingRow(
                stringResource(R.string.settings_news),
                subtitle = stringResource(R.string.settings_news_sub),
                icon = SafeDmIcons.Bell,
                trailing = SettingTrailing.Toggle(prefs.newsNotifications) { onAction(SettingsAction.NewsNotifications(it)) },
            )
            SettingRow(stringResource(R.string.settings_battery), subtitle = stringResource(if (state.status.batteryUnrestricted) R.string.settings_battery_ok else R.string.settings_battery_sub), icon = SafeDmIcons.Battery, onClick = nav.onOpenBattery)

            SectionHeader(stringResource(R.string.settings_privacy), Modifier.padding(top = SpacingTokens.lg))
            SettingRow(
                stringResource(R.string.settings_hide_text),
                icon = SafeDmIcons.Eye,
                showRule = false,
                trailing = SettingTrailing.Toggle(prefs.hideAlertText) { onAction(SettingsAction.HideText(it)) },
            )
            SettingRow(stringResource(R.string.settings_clear), icon = SafeDmIcons.Trash, danger = true, trailing = SettingTrailing.None, onClick = { confirmClear = true })

            SectionHeader(stringResource(R.string.settings_help), Modifier.padding(top = SpacingTokens.lg))
            SettingRow(stringResource(R.string.settings_report), icon = SafeDmIcons.Flag, showRule = false, onClick = nav.onReport)
            SettingRow(stringResource(R.string.settings_news_open), icon = SafeDmIcons.Bell, onClick = nav.onOpenNews)
            SettingRow(stringResource(R.string.settings_community), icon = SafeDmIcons.Community, onClick = nav.onOpenCommunity)
            SettingRow(stringResource(R.string.settings_status), subtitle = statusSummary(state.status.issueCount), icon = SafeDmIcons.Activity, onClick = nav.onOpenStatus)
            SettingRow(stringResource(R.string.settings_privacy_policy), icon = SafeDmIcons.Lock, onClick = { nav.onOpenLegal("privacy") })
            SettingRow(stringResource(R.string.settings_terms), icon = SafeDmIcons.Book, onClick = { nav.onOpenLegal("terms") })

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = SpacingTokens.xxl),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpacingTokens.md),
            ) {
                SafeDmLogo(variant = LogoVariant.Icon, height = 40.dp, decorative = true)
                Text(
                    if (state.rules.version > 0) {
                        stringResource(R.string.settings_version_rules, appVersion(), state.rules.version)
                    } else {
                        stringResource(R.string.settings_version_builtin, appVersion())
                    },
                    style = SafeDmTheme.type.caption,
                    color = c.textSecondary,
                )
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
            text = { Text(stringResource(R.string.settings_clear_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onAction(SettingsAction.ClearHistory)
                }) { Text(stringResource(R.string.settings_clear_confirm), color = c.severity.critical.badge) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.settings_cancel)) } },
            containerColor = c.surface,
        )
    }
}

/** « WhatsApp, Messages, Telegram » d'après les choix réels, ou « Aucune ». */
@Composable
internal fun sourcesSummary(sources: List<MessageSource>, others: Int = 0): String {
    val names = sources.map { stringResource(it.labelRes) } + if (others > 0) listOf(pluralStringResource(R.plurals.settings_sources_others, others, others)) else emptyList()
    return if (names.isEmpty()) stringResource(R.string.settings_sources_none) else names.joinToString(", ")
}

@Composable
internal fun statusSummary(issues: Int): String =
    if (issues == 0) stringResource(R.string.settings_status_ok) else pluralStringResource(R.plurals.settings_status_issues, issues, issues)

/** Compte facultatif. Connecté : l'e-mail et la déconnexion ; sinon une invitation discrète. */
@Composable
private fun AccountCard(email: String?, onSignIn: () -> Unit, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(ShapeTokens.card)
            .background(c.fieldHero)
            .clickable(enabled = email == null, role = Role.Button, onClick = onSignIn)
            .padding(SpacingTokens.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.md),
    ) {
        if (email == null) {
            IconDisc(SafeDmIcons.User, size = DiscSize.Large, container = c.surface)
        } else {
            Box(Modifier.size(DiscSize.Large.disc).background(c.actionInk, CircleShape), contentAlignment = Alignment.Center) {
                Text(email.take(1).uppercase(), style = SafeDmTheme.type.section, color = c.onActionInk)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(email ?: stringResource(R.string.settings_sign_in), style = SafeDmTheme.type.itemTitle, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(if (email != null) R.string.settings_signed_in_sub else R.string.settings_sign_in_sub), style = SafeDmTheme.type.bodySmall, color = c.textBody)
        }
        if (email == null) {
            Icon(SafeDmIcons.ChevronRight, null, Modifier.size(SizeTokens.iconSmall), tint = c.textPrimary)
        } else {
            TextButton(onClick = onSignOut) { Text(stringResource(R.string.settings_sign_out), style = SafeDmTheme.type.labelSmall, color = c.textLink) }
        }
    }
}

@Preview(widthDp = 390, heightDp = 1200)
@Composable
private fun SettingsPreview() = SafeDmTheme {
    SettingsScreen(SettingsUiState(), SettingsNavigation({}, {}, {}, {}, {}, {}, {}, {}), {})
}

/** Version réelle de l'app installée (pas une constante à oublier de mettre à jour). */
@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
}
