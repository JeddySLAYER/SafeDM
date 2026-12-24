package com.safedm.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusEvent
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.CheckRow
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTextField
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.domain.InstalledApp
import com.safedm.core.model.MessageSource
import com.safedm.core.ui.SourceIcon
import com.safedm.core.ui.labelRes

@Composable
internal fun SourcesRoute(fromSettings: Boolean, onBack: () -> Unit, onContinue: () -> Unit, onLater: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.loadApps() }
    SourcesScreen(
        fromSettings = fromSettings,
        state = state,
        onToggle = viewModel::toggle,
        onToggleOther = viewModel::toggleOther,
        onSearch = viewModel::search,
        onBack = onBack,
        onLater = onLater,
        onContinue = if (fromSettings) onBack else onContinue,
    )
}

/**
 * Étape 2 : les messageries recommandées (cochées par défaut), puis toutes les autres applications
 * du téléphone en protection de base. Chaque choix est enregistré immédiatement.
 */
@Composable
internal fun SourcesScreen(
    fromSettings: Boolean,
    state: OnboardingUiState,
    onToggle: (MessageSource, Boolean) -> Unit,
    onToggleOther: (String, Boolean) -> Unit,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
    onLater: () -> Unit,
    onContinue: () -> Unit,
) {
    val c = SafeDmTheme.colors
    val others = state.visibleOtherApps
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // En-tête, messageries recommandées, titre « Autres applications », puis la recherche.
    val searchIndex = state.sources.size + 2
    // Pendant une recherche, la liste rétrécit : on garde le champ en haut, au-dessus du clavier.
    LaunchedEffect(state.query) {
        if (state.query.isNotEmpty() && listState.firstVisibleItemIndex != searchIndex) listState.scrollToItem(searchIndex)
    }
    Column(Modifier.fillMaxSize().background(c.background)) {
        if (fromSettings) {
            SafeDmTopBar(stringResource(R.string.sources_settings_title), Modifier.statusBarsPadding(), onNavigate = onBack)
        } else {
            Column(Modifier.statusBarsPadding().padding(top = SpacingTokens.sm)) { OnboardingStepHeader(2, ONBOARDING_STEPS, onLater) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = SpacingTokens.screen)) {
            item {
                Column {
                    if (!fromSettings) {
                        DisplayTitle(stringResource(R.string.sources_title), Modifier.padding(top = SpacingTokens.xxl, bottom = SpacingTokens.md), style = SafeDmTheme.type.headline)
                    }
                    Text(stringResource(R.string.sources_body), style = SafeDmTheme.type.body, color = c.textBody)
                    SectionHeader(stringResource(R.string.sources_recommended), Modifier.padding(top = SpacingTokens.lg))
                    if (state.sources.isEmpty()) {
                        InfoNote(stringResource(R.string.sources_none_installed), Modifier.padding(vertical = SpacingTokens.md), icon = SafeDmIcons.Info)
                    }
                }
            }
            items(state.sources, key = { it.source.name }) { option ->
                val (subtitle, warning) = when (option.source) {
                    MessageSource.WHATSAPP -> stringResource(R.string.sources_whatsapp_sub) to null
                    MessageSource.WHATSAPP_BUSINESS -> stringResource(R.string.sources_whatsapp_business_sub) to null
                    MessageSource.SMS -> stringResource(R.string.sources_sms_sub) to null
                    MessageSource.TELEGRAM -> stringResource(R.string.sources_telegram_sub) to null
                    MessageSource.GMAIL -> null to stringResource(R.string.sources_gmail_warning)
                    MessageSource.OTHER, MessageSource.MANUAL -> null to null
                }
                CheckRow(
                    title = if (option.source == MessageSource.SMS) stringResource(R.string.sources_sms) else stringResource(option.source.labelRes),
                    checked = option.checked,
                    onCheckedChange = { onToggle(option.source, it) },
                    subtitle = subtitle,
                    warning = warning,
                    leading = { SourceIcon(option.source, option.packageName) },
                    showRule = option != state.sources.first(),
                )
            }
            item(key = "others-header") {
                Column {
                    SectionHeader(stringResource(R.string.sources_others), Modifier.padding(top = SpacingTokens.xl))
                    Text(stringResource(R.string.sources_others_body), style = SafeDmTheme.type.bodySmall, color = c.textBody)
                }
            }
            stickyHeader(key = "search") {
                Column(
                    Modifier.fillMaxWidth().background(c.background).onFocusEvent { focus ->
                        if (focus.hasFocus) scope.launch { listState.animateScrollToItem(searchIndex) }
                    },
                ) {
                    SafeDmTextField(
                        state.query,
                        onSearch,
                        stringResource(R.string.sources_search),
                        Modifier.padding(vertical = SpacingTokens.md),
                        leadingIcon = SafeDmIcons.Search,
                        placeholder = stringResource(R.string.sources_search_hint),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    )
                    when {
                        state.otherApps == null -> Box(Modifier.fillMaxWidth().padding(SpacingTokens.lg), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = c.actionPrimary)
                        }
                        others.isEmpty() -> Text(stringResource(R.string.sources_search_empty), style = SafeDmTheme.type.bodySmall, color = c.textSecondary)
                    }
                }
            }
            items(others, key = { it.app.packageName }) { option ->
                CheckRow(
                    title = option.app.label,
                    checked = option.checked,
                    onCheckedChange = { onToggleOther(option.app.packageName, it) },
                    subtitle = stringResource(R.string.sources_basic),
                    leading = { SourceIcon(MessageSource.OTHER, option.app.packageName) },
                    showRule = option != others.first(),
                )
            }
            if (state.query.isNotEmpty()) {
                // Laisse assez de place pour que le champ de recherche reste en haut, même avec peu de résultats.
                item(key = "search-room") { Spacer(Modifier.fillParentMaxHeight(0.8f)) }
            }
            item { InfoNote(stringResource(R.string.sources_editable), Modifier.padding(vertical = SpacingTokens.lg), icon = SafeDmIcons.Info, plain = true) }
        }
        BottomActionBar {
            SafeDmButton(
                if (fromSettings) {
                    stringResource(R.string.sources_done)
                } else {
                    pluralStringResource(R.plurals.sources_continue, state.checkedCount, state.checkedCount)
                },
                onContinue,
                enabled = fromSettings || state.checkedCount > 0,
            )
        }
    }
}

private val PreviewState = OnboardingUiState(
    sources = listOf(
        SourceOption(MessageSource.WHATSAPP, "com.whatsapp", true),
        SourceOption(MessageSource.SMS, "com.google.android.apps.messaging", true),
        SourceOption(MessageSource.GMAIL, "com.google.android.gm", false),
    ),
    otherApps = listOf(
        OtherAppOption(InstalledApp("com.facebook.orca", "Messenger"), true),
        OtherAppOption(InstalledApp("com.instagram.android", "Instagram"), false),
    ),
)

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun SourcesPreview() = SafeDmTheme { SourcesScreen(false, PreviewState, { _, _ -> }, { _, _ -> }, {}, {}, {}, {}) }
