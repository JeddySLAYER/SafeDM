package com.safedm.core.designsystem.token

import androidx.compose.ui.graphics.Color

/**
 * Palette brute (niveau 1). Interne au design system : les écrans n'utilisent jamais
 * ces valeurs, seulement les rôles de [SafeDmColors]. Source : DESIGN.md (V2).
 */
internal object Palette {
    val White = Color(0xFFFFFFFF)

    // Bleu SafeDM : seule couleur de marque
    val Ink = Color(0xFF0B2545)
    val Blue600 = Color(0xFF1D6FD1)
    val Blue800 = Color(0xFF14549E)
    val BlueSignal = Color(0xFF2F8AF2)
    val Sky = Color(0xFFDCEBFD)
    val Mist = Color(0xFFEFF5FC)

    // Neutres
    val Body = Color(0xFF3D4A5C)
    val Sub = Color(0xFF5B6676)
    val Muted = Color(0xFF98A2B3)
    val Rule = Color(0xFFE3E8EF)
    val Slate700 = Color(0xFF344054)
    val Slate100 = Color(0xFFF2F4F7)

    // Rouge : réservé au niveau Critique et aux actions destructrices
    val Red700 = Color(0xFFB42318)
    val Red800 = Color(0xFF912018)
    val RedField = Color(0xFFFEF3F2)
    val RedSoft = Color(0xFFFEE4E2)
    val RedInk = Color(0xFF7A271A)

    // Vert sémantique : uniquement le verdict « Sûr », jamais la marque
    val Green700 = Color(0xFF027A48)
    val GreenField = Color(0xFFECFDF3)
    val GreenSoft = Color(0xFFE3F5EA)
    val GreenInk = Color(0xFF05603A)

    // Ambre : avertissements de couverture (batterie, accès retiré)
    val Amber700 = Color(0xFFB54708)
    val AmberField = Color(0xFFFFFAEB)
    val AmberSoft = Color(0xFFFEF0C7)
    val AmberInk = Color(0xFF93370D)

    // Ombre unique : 0 6 20 rgba(11,37,69,0.08)
    val Shadow = Color(0x140B2545)
}
