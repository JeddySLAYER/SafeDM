package com.safedm.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.safedm.core.designsystem.catalog.CatalogBadges
import com.safedm.core.designsystem.catalog.CatalogButtons
import com.safedm.core.designsystem.catalog.CatalogProgress
import com.safedm.core.designsystem.catalog.CatalogRows
import com.safedm.core.designsystem.catalog.CatalogStatus
import com.safedm.core.designsystem.catalog.CatalogVerdict
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner

/**
 * Captures de référence du design system. Un changement visuel non voulu fait échouer
 * `./gradlew verifyRoborazziDebug`. Après un changement voulu : `./gradlew recordRoborazziDebug`.
 * Le second jeu vérifie la lisibilité à 130 % de taille de police.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1400dp-xxhdpi")
class ComponentCatalogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent(content)
        compose.onRoot().captureRoboImage("src/test/snapshots/$name.png")
    }

    @Test fun buttons() = snap("buttons") { CatalogButtons() }

    @Test fun badges() = snap("badges") { CatalogBadges() }

    @Test fun rows() = snap("rows") { CatalogRows() }

    @Test fun verdict() = snap("verdict") { CatalogVerdict() }

    @Test fun progress() = snap("progress") { CatalogProgress() }

    @Test fun status() = snap("status") { CatalogStatus() }

    @Config(qualifiers = "+w390dp-h1400dp-xxhdpi", fontScale = 1.3f)
    @Test
    fun verdictLargeFont() = snap("verdict_font130") { CatalogVerdict() }
}
