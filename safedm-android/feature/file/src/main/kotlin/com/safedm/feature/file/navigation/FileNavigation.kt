package com.safedm.feature.file.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.safedm.feature.file.FileRoute as FileScreenRoute
import kotlinx.serialization.Serializable

/** [uri] : le document choisi dans le sélecteur d'Android (jamais copié ni envoyé). */
@Serializable data class FileRoute(val uri: String)

fun NavController.navigateToFile(uri: String) = navigate(FileRoute(uri))

fun NavGraphBuilder.fileScreen(onClose: () -> Unit) {
    composable<FileRoute> { FileScreenRoute(onClose) }
}
