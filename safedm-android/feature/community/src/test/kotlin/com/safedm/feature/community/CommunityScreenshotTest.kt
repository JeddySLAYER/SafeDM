package com.safedm.feature.community

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.domain.CommunityTrend
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Écran de référence, à taille normale et à 130 % (texte qui déborde, boutons coupés). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1400dp-xxhdpi")
class CommunityScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent { SafeDmTheme { content() } }
        compose.onRoot().captureRoboImage("src/test/snapshots/$name.png")
    }

    @Composable
    private fun Screen() {
        CommunityScreen(
            CommunityUiState.Content(listOf(CommunityTrend("MOBILE_MONEY", 214, 38), CommunityTrend("CONTEST", 126, null), CommunityTrend("JOB", 40, -8))),
            false, {}, {},
        )
    }

    @Test fun normal() = snap("community") { Screen() }

    @Config(qualifiers = "+w390dp-h1400dp-xxhdpi", fontScale = 1.3f)
    @Test
    fun font130() = snap("community_font130") { Screen() }
}
