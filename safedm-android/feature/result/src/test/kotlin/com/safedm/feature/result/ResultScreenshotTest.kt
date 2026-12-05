package com.safedm.feature.result

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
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
class ResultScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    // L'heure s'affiche en heure locale : fuseau fixe pour une capture identique partout.
    @Before
    fun utc() = TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent { SafeDmTheme { content() } }
        compose.onRoot().captureRoboImage("src/test/snapshots/$name.png")
    }

    @Composable
    private fun Screen() {
        ResultScreen(
            ResultUiState.Content(
                Alert(
                    id = "p", source = MessageSource.WHATSAPP, severity = Severity.CRITICAL,
                    category = ThreatCategory.MOBILE_MONEY, receivedAtEpochMillis = 0, preview = "",
                    message = "Cher client, votre compte Flooz sera bloqué dans 2h. Confirmez votre code secret ici : flooz-secure.verif-tg.com",
                    decision = "Ne répondez pas.", summary = "Ce message se fait passer pour Flooz.",
                    highlights = listOf("Flooz sera bloqué dans 2h"), url = "flooz-secure.verif-tg.com", urlEmphasis = "verif-tg.com", riskScore = 87,
                ),
            ),
            {}, {}, {}, {}, {},
        )
    }

    @Test fun normal() = snap("result") { Screen() }

    @Config(qualifiers = "+w390dp-h1400dp-xxhdpi", fontScale = 1.3f)
    @Test
    fun font130() = snap("result_font130") { Screen() }
}
