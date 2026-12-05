package com.safedm.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Hauteur de la barre d'onglets, posée par-dessus le contenu. Les écrans d'onglet la réservent
 * eux-mêmes : la zone d'affichage ne change jamais de taille quand la barre apparaît ou disparaît,
 * donc aucun écran ne « saute » pendant une transition.
 */
val LocalBottomBarInset = staticCompositionLocalOf { 0.dp }

/** À appliquer à la racine d'un écran d'onglet (Accueil, Alertes, Guide, Réglages). */
@Composable
fun Modifier.bottomBarInset(): Modifier = padding(bottom = LocalBottomBarInset.current)

