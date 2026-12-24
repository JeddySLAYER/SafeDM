package com.safedm.feature.linkguard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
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
import com.safedm.core.designsystem.component.TopBarNavigation
import com.safedm.core.designsystem.component.breakableUrl
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import com.safedm.core.domain.LinkCheck
import com.safedm.core.domain.LinkInspector
import com.safedm.core.domain.LinkReputationRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.domain.OnlineLinkCheck
import com.safedm.core.domain.OnlineVerdict
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.safedm.core.model.Reason
import com.safedm.feature.linkguard.navigation.LinkGateRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.safedm.core.model.ReasonKind
import com.safedm.core.ui.icon
import com.safedm.core.ui.OnlineCheckSection
import com.safedm.core.ui.OnlineCheckState
import com.safedm.core.ui.toCheckState
import com.safedm.core.ui.tone

/** Analyse d'un lien par LinkGuard (moteur local), prête à afficher. */
internal data class LinkVerdict(
    val summary: String,
    val finalHost: String,
    val deceptivePart: String,
    val path: String,
    val shortener: String?,
    val redirects: Int,
    val reasons: List<Reason>,
    val dangerous: Boolean = true,
)

internal fun LinkCheck.toVerdict() = LinkVerdict(
    summary = summary,
    finalHost = host,
    deceptivePart = deceptivePart.orEmpty(),
    path = path,
    shortener = if (shortened) host + path else null,
    // Hors ligne, on sait seulement qu'un raccourcisseur redirige au moins une fois.
    redirects = if (shortened) 1 else 0,
    reasons = reasons,
    dangerous = dangerous,
)

@HiltViewModel
internal class LinkGateViewModel @Inject constructor(
    savedState: SavedStateHandle,
    inspector: LinkInspector,
    private val reputation: LinkReputationRepository,
    prefs: UserPreferencesRepository,
) : ViewModel() {
    private val url = savedState.toRoute<LinkGateRoute>().url
    private val local: LinkVerdict = inspector.inspect(url).toVerdict()
    private val online = MutableStateFlow<OnlineCheckState>(OnlineCheckState.Idle)

    val state: StateFlow<LinkGateState> = online
        .map { LinkGateState(local.mergedWith(it), it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LinkGateState(local, OnlineCheckState.Idle))

    init {
        // Réglage « Vérification en ligne » : sans attendre le bouton. Désactivé par défaut.
        viewModelScope.launch { if (prefs.preferences.first().onlineCheck) checkOnline() }
    }

    fun checkOnline() {
        if (online.value == OnlineCheckState.Checking) return
        online.value = OnlineCheckState.Checking
        viewModelScope.launch {
            online.value = reputation.check(url).toCheckState()
        }
    }
}

internal data class LinkGateState(val verdict: LinkVerdict, val online: OnlineCheckState)

/** Le verdict local ne peut qu'être aggravé par la vérification en ligne, jamais adouci. */
internal fun LinkVerdict.mergedWith(online: OnlineCheckState): LinkVerdict {
    val check = (online as? OnlineCheckState.Done)?.check ?: return this
    val worse = check.verdict == OnlineVerdict.DANGEROUS || check.verdict == OnlineVerdict.SUSPICIOUS
    if (!worse) return this
    return copy(
        dangerous = true,
        summary = if (dangerous) summary else check.headline,
        reasons = reasons + check.reasons.map { Reason(ReasonKind.LOOKALIKE_LINK, it.title, it.detail) },
    )
}

@Composable
internal fun LinkGateRoute(onClose: () -> Unit, onOpenAnyway: () -> Unit, onReport: () -> Unit, viewModel: LinkGateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LinkGateScreen(state.verdict, onClose, onOpenAnyway, onReport, state.online, viewModel::checkOnline)
}

/** Action sûre en bouton plein ; « ouvrir quand même » en petit lien, après avoir compris. */
@Composable
internal fun LinkGateScreen(
    verdict: LinkVerdict,
    onClose: () -> Unit,
    onOpenAnyway: () -> Unit,
    onReport: () -> Unit,
    online: OnlineCheckState = OnlineCheckState.Idle,
    onCheckOnline: () -> Unit = {},
) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HeroField(tone = if (verdict.dangerous) Tone.Critical else Tone.Safe) {
                SafeDmTopBar(
                    "",
                    Modifier.statusBarsPadding(),
                    navigation = TopBarNavigation.Close,
                    navigationLabel = stringResource(R.string.link_close),
                    onNavigate = onClose,
                )
                if (verdict.dangerous) {
                    IconDisc(SafeDmIcons.ShieldAlert, size = DiscSize.XLarge, container = c.surface, content = c.severity.critical.badge)
                } else {
                    IconDisc(SafeDmIcons.ShieldCheck, size = DiscSize.XLarge, container = c.surface, content = c.severity.safe.badge)
                }
                DisplayTitle(stringResource(if (verdict.dangerous) R.string.link_title else R.string.link_title_ok))
                Text(verdict.summary, style = SafeDmTheme.type.bodyLarge)
            }
            Column(Modifier.padding(SpacingTokens.screen), verticalArrangement = Arrangement.spacedBy(SpacingTokens.md)) {
                SectionHeader(stringResource(R.string.link_where))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(c.surfaceMist, ShapeTokens.field)
                        .padding(SpacingTokens.lg),
                    verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
                ) {
                    val i = verdict.finalHost.indexOf(verdict.deceptivePart)
                    Text(
                        buildAnnotatedString {
                            append(breakableUrl(verdict.finalHost.substring(0, i.coerceAtLeast(0))))
                            if (i >= 0) {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.severity.critical.badge)) {
                                    append(breakableUrl(verdict.deceptivePart))
                                }
                            }
                            append(breakableUrl(verdict.path))
                        },
                        style = SafeDmTheme.type.mono,
                        color = c.textPrimary,
                    )
                    verdict.shortener?.let {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpacingTokens.xs)) {
                            Icon(SafeDmIcons.Redirect, null, Modifier.size(SizeTokens.iconTiny), tint = c.textBody)
                            Text(pluralStringResource(R.plurals.link_hidden_behind, verdict.redirects, it, verdict.redirects), style = SafeDmTheme.type.bodySmall, color = c.textBody)
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = SpacingTokens.screen)) {
                SectionHeader(stringResource(R.string.link_why))
                verdict.reasons.forEachIndexed { i, r ->
                    RuleRow(r.title, text = r.detail, icon = r.kind.icon, tone = r.kind.tone, showRule = i > 0)
                }
                OnlineCheckSection(online, onCheckOnline, stringResource(R.string.link_online_idle))
                if (verdict.dangerous) {
                    SafeDmButton(stringResource(R.string.link_open_anyway), onOpenAnyway, Modifier.padding(vertical = SpacingTokens.md), variant = ButtonVariant.Text)
                }
            }
        }
        BottomActionBar {
            if (verdict.dangerous) {
                SafeDmButton(stringResource(R.string.link_dont_open), onClose, variant = ButtonVariant.Ink)
                SafeDmButton(stringResource(R.string.link_report), onReport, variant = ButtonVariant.Text)
            } else {
                SafeDmButton(stringResource(R.string.link_open), onOpenAnyway)
                SafeDmButton(stringResource(R.string.link_dont_open), onClose, variant = ButtonVariant.Text)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun LinkGatePreview() = SafeDmTheme {
    LinkGateScreen(
        LinkVerdict(
            summary = "Le lien mène vers une page qui peut voler vos identifiants ou votre argent.",
            finalHost = "flooz-secure.verif-tg.com",
            deceptivePart = "verif-tg.com",
            path = "/login",
            shortener = null,
            redirects = 0,
            reasons = listOf(Reason(ReasonKind.LOOKALIKE_LINK, "Le lien imite Flooz (Moov Africa)", "Le vrai site est «\u202Fverif-tg.com\u202F», qui n’appartient pas à Flooz.")),
        ),
        {}, {}, {},
    )
}
