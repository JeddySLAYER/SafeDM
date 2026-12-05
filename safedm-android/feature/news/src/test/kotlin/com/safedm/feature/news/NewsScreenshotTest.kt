package com.safedm.feature.news

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.safedm.core.designsystem.theme.SafeDmTheme

import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/** Écran de référence, à taille normale et à 130 % (texte qui déborde, boutons coupés). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1400dp-xxhdpi")
class NewsScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    // Les dates s'affichent en heure locale : fuseau fixe pour une capture identique partout.
    @Before
    fun utc() = TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent { SafeDmTheme { content() } }
        compose.onRoot().captureRoboImage("src/test/snapshots/$name.png")
    }

    @Composable
    private fun Screen() {
        NewsScreen(NewsUiState(false, PreviewBulletins.map { it.copy(publishedAtEpochMillis = 0) }), false, false, {}, {}, {})
    }

    @Test fun normal() = snap("news") { Screen() }

    @Config(qualifiers = "+w390dp-h1400dp-xxhdpi", fontScale = 1.3f)
    @Test
    fun font130() = snap("news_font130") { Screen() }
}
