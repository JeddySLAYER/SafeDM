package com.safedm.feature.community.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.safedm.feature.community.CommunityRoute as CommunityScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object CommunityRoute

fun NavGraphBuilder.communityScreen(onBack: () -> Unit) {
    composable<CommunityRoute> { CommunityScreenRoute(onBack) }
}
