package com.safedm.core.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.Capsule
import com.safedm.core.designsystem.component.CapsuleSurface
import com.safedm.core.designsystem.component.ChatBubble
import com.safedm.core.designsystem.component.ChoiceButton
import com.safedm.core.designsystem.component.ChoiceState
import com.safedm.core.designsystem.component.DiscSize
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.FilterChipItem
import com.safedm.core.designsystem.component.FilterChipRow
import com.safedm.core.designsystem.component.HeroField
import com.safedm.core.designsystem.component.IconDisc
import com.safedm.core.designsystem.component.LogoVariant
import com.safedm.core.designsystem.component.MessageQuote
import com.safedm.core.designsystem.component.MistCard
import com.safedm.core.designsystem.component.NavDestinationItem
import com.safedm.core.designsystem.component.ProgressHeader
import com.safedm.core.designsystem.component.ProgressStep
import com.safedm.core.designsystem.component.rangesOf
import com.safedm.core.designsystem.component.RiskBadge
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmLogo
import com.safedm.core.designsystem.component.SafeDmNavigationBar
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.SettingRow
import com.safedm.core.designsystem.component.SettingTrailing
import com.safedm.core.designsystem.component.SourceAvatar
import com.safedm.core.designsystem.component.StatusScreen
import com.safedm.core.designsystem.component.StepProgress
import com.safedm.core.designsystem.component.StepState
import com.safedm.core.designsystem.component.UrlPill
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone

/**
 * Planche de composants : previews Android Studio ET source des tests de capture (Roborazzi).
 * Les textes reprennent ceux des maquettes validées.
 */
@Composable
private fun CatalogPage(content: @Composable ColumnScope.() -> Unit) {
    SafeDmTheme {
        Column(
            Modifier
                .fillMaxWidth()
                .background(SafeDmTheme.colors.background),
            content = content,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.lg),
        verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
    ) {
        Text(title, style = SafeDmTheme.type.section, color = SafeDmTheme.colors.textPrimary)
        content()
    }
}

@Preview(name = "Boutons", widthDp = 390, showBackground = true)
@Composable
fun CatalogButtons() = CatalogPage {
    Section("Boutons") {
        SafeDmButton("Vérifier un message", {}, leadingIcon = SafeDmIcons.Search)
        SafeDmButton("Supprimer le message", {}, variant = ButtonVariant.Ink)
        SafeDmButton("Signaler l’arnaque", {}, variant = ButtonVariant.Outline, leadingIcon = SafeDmIcons.Flag)
        SafeDmButton("Scanner un QR code", {}, variant = ButtonVariant.Tonal, leadingIcon = SafeDmIcons.QrCode)
        SafeDmButton("Ouvrir quand même", {}, variant = ButtonVariant.Text)
        SafeDmButton("Tout effacer", {}, variant = ButtonVariant.Danger, leadingIcon = SafeDmIcons.Trash)
        SafeDmButton("Envoi en cours", {}, loading = true)
        SafeDmButton("Indisponible hors ligne", {}, enabled = false)
    }
}

@Preview(name = "Badges, capsules, disques", widthDp = 390, showBackground = true)
@Composable
fun CatalogBadges() = CatalogPage {
    Section("Niveaux") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RiskBadge("Sûr", Tone.Safe)
            RiskBadge("Incertain", Tone.Uncertain)
            RiskBadge("Moyen", Tone.Medium)
            RiskBadge("Élevé", Tone.High)
            RiskBadge("Critique", Tone.Critical)
        }
    }
    HeroField(Modifier.padding(top = 8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Text("Capsules sur ciel", style = SafeDmTheme.type.section)
        Capsule("3 applications surveillées", SafeDmIcons.ShieldCheck, tone = Tone.Safe)
        Capsule("Gmail\u202F: accès limité", SafeDmIcons.Warning, tone = Tone.Caution)
    }
    Section("Capsules sur blanc") {
        Capsule("Empreinte chiffrée", SafeDmIcons.Lock, surface = CapsuleSurface.Mist)
        Capsule("+5 messages similaires", SafeDmIcons.List, surface = CapsuleSurface.Mist)
    }
    Section("Disques et sources") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconDisc(SafeDmIcons.Bell, size = DiscSize.Large)
            IconDisc(SafeDmIcons.ShieldCheck, tone = Tone.Safe, size = DiscSize.Large)
            IconDisc(SafeDmIcons.Money, tone = Tone.Critical, size = DiscSize.Large)
            IconDisc(SafeDmIcons.Battery, tone = Tone.Caution, size = DiscSize.Large)
            SourceAvatar("W", Tone.Safe)
            SourceAvatar("S", Tone.Brand)
            SourceAvatar("G", Tone.Caution)
        }
    }
    Section("Logo") {
        SafeDmLogo(variant = LogoVariant.Full, height = 28.dp)
        SafeDmLogo(variant = LogoVariant.Icon, height = 40.dp)
    }
}

@Preview(name = "Listes et réglages", widthDp = 390, showBackground = true)
@Composable
fun CatalogRows() = CatalogPage {
    FilterChipRow(
        listOf(
            FilterChipItem("Toutes", true, {}, 12),
            FilterChipItem("Critiques", false, {}, 2),
            FilterChipItem("À vérifier", false, {}, 4),
            FilterChipItem("Signalées", false, {}),
        ),
        Modifier.padding(vertical = 12.dp),
    )
    Section("Pourquoi c’est une arnaque") {
        Column {
            RuleRow("Il demande votre code secret", text = "Aucun opérateur ne le demande, ni par message ni par appel.", icon = SafeDmIcons.Money, tone = Tone.Critical, showRule = false)
            RuleRow("Le lien imite Flooz", text = "«\u202Fverif-tg.com\u202F» n’appartient pas à Moov Africa.", icon = SafeDmIcons.Link, tone = Tone.Critical)
            RuleRow("Il vous presse", text = "«\u202FBloqué dans 2h\u202F» sert à vous faire agir sans réfléchir.", icon = SafeDmIcons.Clock, tone = Tone.Caution)
        }
    }
    Section("Réglages") {
        Column {
            val checked = remember { mutableStateOf(true) }
            SettingRow("Masquer le texte des alertes", subtitle = "Sur l’écran verrouillé", icon = SafeDmIcons.Eye, trailing = SettingTrailing.Toggle(checked.value) { checked.value = it }, showRule = false)
            SettingRow("Applications protégées", icon = SafeDmIcons.Phone, trailing = SettingTrailing.Value("3"))
            SettingRow("État de la protection", icon = SafeDmIcons.Activity)
            SettingRow("Effacer l’historique", icon = SafeDmIcons.Trash, danger = true, trailing = SettingTrailing.None)
        }
    }
}

@Preview(name = "Verdict et message", widthDp = 390, showBackground = true)
@Composable
fun CatalogVerdict() = CatalogPage {
    HeroField(tone = Tone.Critical) {
        SafeDmTopBar("", onNavigate = {})
        RiskBadge("Critique", Tone.Critical)
        DisplayTitle("Ne répondez pas.\nN’ouvrez pas le lien.")
        Text("Ce message se fait passer pour Flooz afin d’obtenir votre code secret.", style = SafeDmTheme.type.bodyLarge)
    }
    Section("Le message") {
        val msg = "Cher client, votre compte Flooz sera bloqué dans 2h. Confirmez votre code secret ici\u202F:"
        MessageQuote(msg, highlights = rangesOf(msg, listOf("Flooz sera bloqué dans 2h", "Confirmez votre code secret")))
        UrlPill("flooz-secure.verif-tg.com/auth?id=88", emphasis = "verif-tg.com", onClick = {})
    }
    Section("Bulle") {
        ChatBubble("Vous avez reçu 25\u202F000\u202FFCFA. Nouveau solde\u202F: 31\u202F450\u202FFCFA. Réf. 8F2K91.", sender = "T-Money")
    }
    MistCard(Modifier.padding(horizontal = 20.dp), floating = true) {
        Text("Que voulez-vous vérifier\u202F?", style = SafeDmTheme.type.section, color = SafeDmTheme.colors.textPrimary)
        SafeDmButton("Coller un message", {}, leadingIcon = SafeDmIcons.Paste)
    }
    BottomActionBar(Modifier.padding(top = 24.dp)) {
        SafeDmButton("Supprimer le message", {})
        SafeDmButton("Ce n’est pas une arnaque", {}, variant = ButtonVariant.Text)
    }
}

@Preview(name = "Progression et défi", widthDp = 390, showBackground = true)
@Composable
fun CatalogProgress() = CatalogPage {
    ProgressHeader(1, 3, onClose = {}, isQuiz = true)
    Section("Vérification en cours") {
        StepProgress(
            listOf(
                ProgressStep("Lecture du message", StepState.Done),
                ProgressStep("Recherche de pièges connus", StepState.Done),
                ProgressStep("Vérification du lien", StepState.Running),
                ProgressStep("Conclusion", StepState.Todo),
            ),
        )
    }
    Section("Défi") {
        ChoiceButton("C’est une arnaque", ChoiceState.Dimmed, {})
        ChoiceButton("C’est un vrai message", ChoiceState.Correct, {})
        ChoiceButton("Je ne sais pas", ChoiceState.Idle, {})
        ChoiceButton("Mauvais choix (exemple)", ChoiceState.Wrong, {})
    }
}

@Preview(name = "État et navigation", widthDp = 390, heightDp = 640, showBackground = true)
@Composable
fun CatalogStatus() = CatalogPage {
    Column(Modifier.weight(1f)) {
        StatusScreen(
            icon = SafeDmIcons.Wifi,
            title = "Vérification impossible.",
            body = "Le lien n’a pas pu être vérifié sans connexion. L’analyse locale du texte, elle, est faite.",
            tone = Tone.Caution,
        ) {
            SafeDmButton("Réessayer", {}, leadingIcon = SafeDmIcons.Refresh)
            SafeDmButton("Voir l’analyse locale", {}, variant = ButtonVariant.Text)
        }
    }
    SafeDmNavigationBar(
        listOf(
            NavDestinationItem("Accueil", SafeDmIcons.Home, true, {}),
            NavDestinationItem("Alertes", SafeDmIcons.Bell, false, {}, badgeCount = 2),
            NavDestinationItem("Guide", SafeDmIcons.Book, false, {}),
            NavDestinationItem("Réglages", SafeDmIcons.Settings, false, {}),
        ),
    )
}
