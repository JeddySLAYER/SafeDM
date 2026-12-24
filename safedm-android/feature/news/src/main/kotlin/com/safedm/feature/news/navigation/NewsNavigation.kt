package com.safedm.feature.news.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.safedm.feature.news.NewsDetailRoute as NewsDetailScreenRoute
import com.safedm.feature.news.NewsRoute as NewsScreenRoute
import kotlinx.serialization.Serializable

@Serializable data object NewsRoute

/** Lien profond depuis une notification : `safedm://news/{bulletinId}`. */
@Serializable data class NewsDetailRoute(val bulletinId: Int)

/** Même valeur que NewsNotifier.NEWS_DEEP_LINK_BASE (core:notifications). */
const val NEWS_DEEP_LINK_BASE = "safedm://news"

fun NavController.navigateToNews() = navigate(NewsRoute)

fun NavGraphBuilder.newsScreens(navController: NavController, onOpenSource: (String) -> Unit) {
    composable<NewsRoute> {
        NewsScreenRoute(onBack = { navController.popBackStack() }, onOpen = { navController.navigate(NewsDetailRoute(it)) })
    }
    composable<NewsDetailRoute>(deepLinks = listOf(navDeepLink<NewsDetailRoute>(basePath = NEWS_DEEP_LINK_BASE))) {
        NewsDetailScreenRoute(onBack = { navController.popBackStack() }, onOpenSource = onOpenSource)
    }
}
