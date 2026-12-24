package com.safedm.feature.linkguard.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.safedm.feature.linkguard.LinkGateRoute as LinkGateScreenRoute
import kotlinx.serialization.Serializable

/** Porte d'un lien jugé dangereux (ouvert depuis un résultat, un QR ou un lien partagé). */
@Serializable data class LinkGateRoute(val url: String)

fun NavGraphBuilder.linkGateScreen(onClose: () -> Unit, onOpenAnyway: (String) -> Unit, onReport: (String) -> Unit) {
    composable<LinkGateRoute> { entry ->
        val url = entry.toRoute<LinkGateRoute>().url
        LinkGateScreenRoute(onClose, { onOpenAnyway(url) }, { onReport(url) })
    }
}
