package com.safedm.core.designsystem.token

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.safedm.core.designsystem.R

/** Archivo SemiCondensed ExtraBold (largeur 87,5 %, graisse 800) : titres d'affichage uniquement. */
internal val ArchivoDisplay = FontFamily(
    Font(R.font.archivo_semicondensed_extrabold, FontWeight.ExtraBold),
)

/** Inter : tout le texte courant. */
internal val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val TrimNone = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun display(size: Int, line: Int) = TextStyle(
    fontFamily = ArchivoDisplay,
    fontWeight = FontWeight.ExtraBold,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = (-0.01).em,
    lineHeightStyle = TrimNone,
)

private fun inter(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
    lineHeightStyle = TrimNone,
)

/** Rôles typographiques (DESIGN.md, Plateforme et navigation). Tout en sp, testé à 130 %. */
@Immutable
data class SafeDmTypography(
    /** Promesse d'ouverture (« Vous êtes protégé. »). */
    val displayLarge: TextStyle = display(44, 44),
    /** Titre de verdict et d'écran de premier niveau. */
    val display: TextStyle = display(40, 40),
    /** Grand titre d'un écran de premier niveau (« Alertes »). */
    val screenTitle: TextStyle = display(36, 38),
    val headline: TextStyle = display(32, 34),
    val title: TextStyle = display(26, 28),
    /** Titre de barre supérieure. */
    val topBar: TextStyle = inter(18, 24, FontWeight.SemiBold),
    /** Titre de section (« Dernières alertes »). */
    val section: TextStyle = inter(17, 24, FontWeight.SemiBold, -0.01),
    /** Titre d'une ligne de liste. */
    val itemTitle: TextStyle = inter(16, 22, FontWeight.SemiBold, -0.01),
    val bodyLarge: TextStyle = inter(16, 24),
    val body: TextStyle = inter(15, 22),
    val bodySmall: TextStyle = inter(14, 20),
    val label: TextStyle = inter(16, 20, FontWeight.SemiBold, -0.01),
    val labelSmall: TextStyle = inter(14, 18, FontWeight.SemiBold),
    val caption: TextStyle = inter(13, 18),
    val badge: TextStyle = inter(12, 16, FontWeight.SemiBold),
    val navLabel: TextStyle = inter(12, 16, FontWeight.Medium),
    val mono: TextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 20.sp),
)
