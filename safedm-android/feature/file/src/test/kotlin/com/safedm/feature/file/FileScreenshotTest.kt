package com.safedm.feature.file

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.domain.FileReport
import com.safedm.core.model.Reason
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.core.ui.OnlineCheckState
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
class FileScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent { SafeDmTheme { content() } }
        compose.onRoot().captureRoboImage("src/test/snapshots/$name.png")
    }

    private val danger = FileReport(
        "1", "facture-octobre.pdf", 482_113, "Programme Windows",
        "ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12cd34ef56ab12", Severity.CRITICAL,
        "Ce fichier peut installer un programme ou voler vos informations.",
        listOf(
            Reason(ReasonKind.RISKY_FILE, "Le fichier n’est pas ce qu’il prétend être", "Il se présente comme « .pdf » mais son contenu est : programme windows."),
            Reason(ReasonKind.RISKY_FILE, "Ce fichier est un programme", "L’ouvrir peut installer ou lancer quelque chose sur votre appareil."),
        ),
        listOf("Ne l’ouvrez pas et ne l’installez pas.", "Supprimez le fichier et le message qui l’accompagnait."),
    )

    @Test fun danger() = snap("file_danger") { FileScreen(FileUiState.Done(danger), OnlineCheckState.Idle, {}, {}) }

    @Config(qualifiers = "+w390dp-h1400dp-xxhdpi", fontScale = 1.3f)
    @Test
    fun font130() = snap("file_danger_font130") { FileScreen(FileUiState.Done(danger), OnlineCheckState.Idle, {}, {}) }
}
