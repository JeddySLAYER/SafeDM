package com.safedm.core.designsystem.token

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Couleurs d'un ton (badge, champ d'en-tête, disque d'icône). */
@Immutable
data class ToneColors(
    /** Fond plein d'un badge. */
    val badge: Color,
    val onBadge: Color,
    /** Grand aplat d'en-tête (verdict). */
    val field: Color,
    val onField: Color,
    /** Disque pâle derrière une icône, et l'icône elle-même. */
    val disc: Color,
    val onDisc: Color,
)

/** Les cinq niveaux affichés à l'utilisateur, toujours accompagnés d'un libellé. */
@Immutable
data class SeverityColors(
    val safe: ToneColors,
    val uncertain: ToneColors,
    val medium: ToneColors,
    val high: ToneColors,
    val critical: ToneColors,
    /** Avertissement de couverture (pas une menace) : batterie, permission retirée. */
    val caution: ToneColors,
)

/**
 * Rôles de couleur (niveau 2). C'est la seule API de couleur que voient les écrans.
 * Un thème sombre futur = une seconde instance, sans toucher aux écrans.
 */
@Immutable
data class SafeDmColors(
    val background: Color,
    val surface: Color,
    /** Aplat « brume » des cartes sans bordure. */
    val surfaceMist: Color,
    /** Champ « ciel » d'ouverture d'écran. Texte toujours [textPrimary] dessus. */
    val fieldHero: Color,
    val rule: Color,
    val scrim: Color,
    val shadow: Color,

    val textPrimary: Color,
    val textBody: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val textLink: Color,

    val actionPrimary: Color,
    val onActionPrimary: Color,
    val actionPrimaryPressed: Color,
    val actionInk: Color,
    val onActionInk: Color,
    val actionTonal: Color,
    val onActionTonal: Color,
    val actionDanger: Color,
    val onActionDanger: Color,

    val focus: Color,
    val selectionIndicator: Color,

    val severity: SeverityColors,
)

internal val LightSafeDmColors = SafeDmColors(
    background = Palette.White,
    surface = Palette.White,
    surfaceMist = Palette.Mist,
    fieldHero = Palette.Sky,
    rule = Palette.Rule,
    scrim = Palette.Ink.copy(alpha = 0.4f),
    shadow = Palette.Shadow,

    textPrimary = Palette.Ink,
    textBody = Palette.Body,
    textSecondary = Palette.Sub,
    textDisabled = Palette.Muted,
    textLink = Palette.Blue600,

    actionPrimary = Palette.Blue600,
    onActionPrimary = Palette.White,
    actionPrimaryPressed = Palette.Blue800,
    actionInk = Palette.Ink,
    onActionInk = Palette.White,
    actionTonal = Palette.Sky,
    onActionTonal = Palette.Ink,
    actionDanger = Palette.Red700,
    onActionDanger = Palette.White,

    focus = Palette.Blue600,
    selectionIndicator = Palette.Sky,

    severity = SeverityColors(
        safe = ToneColors(
            badge = Palette.Green700, onBadge = Palette.White,
            field = Palette.GreenField, onField = Palette.GreenInk,
            disc = Palette.GreenSoft, onDisc = Palette.GreenInk,
        ),
        uncertain = ToneColors(
            badge = Palette.White, onBadge = Palette.Slate700,
            field = Palette.Slate100, onField = Palette.Ink,
            disc = Palette.Slate100, onDisc = Palette.Slate700,
        ),
        medium = ToneColors(
            badge = Palette.Blue600, onBadge = Palette.White,
            field = Palette.Sky, onField = Palette.Ink,
            disc = Palette.Sky, onDisc = Palette.Ink,
        ),
        high = ToneColors(
            badge = Palette.Slate700, onBadge = Palette.White,
            field = Palette.Slate100, onField = Palette.Ink,
            disc = Palette.Slate100, onDisc = Palette.Slate700,
        ),
        critical = ToneColors(
            badge = Palette.Red700, onBadge = Palette.White,
            field = Palette.RedField, onField = Palette.RedInk,
            disc = Palette.RedSoft, onDisc = Palette.Red800,
        ),
        caution = ToneColors(
            badge = Palette.Amber700, onBadge = Palette.White,
            field = Palette.AmberField, onField = Palette.AmberInk,
            disc = Palette.AmberSoft, onDisc = Palette.AmberInk,
        ),
    ),
)
