package com.safedm.app.link

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.domain.LinkInspector
import com.safedm.feature.linkguard.navigation.LinkGateRoute
import com.safedm.feature.linkguard.navigation.linkGateScreen
import com.safedm.feature.report.navigation.navigateToReport
import com.safedm.feature.report.navigation.reportScreens
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Lien touché dans WhatsApp, un SMS, un e-mail… quand SafeDM ouvre les liens du téléphone.
 * Le lien est vérifié sur le téléphone (quelques millisecondes, sans réseau) :
 * - rien de suspect : il part directement dans le navigateur, sans écran ;
 * - suspect : l'écran « Lien bloqué » explique pourquoi, avant d'aller plus loin.
 * Activité séparée et transparente : le retour ramène dans l'application d'où vient le lien.
 */
@AndroidEntryPoint
class LinkCheckActivity : ComponentActivity() {
    @Inject lateinit var inspector: LinkInspector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent?.dataString
        if (url.isNullOrBlank()) {
            finish()
            return
        }
        val check = runCatching { inspector.inspect(url) }.getOrNull()
        if (savedInstanceState == null && check != null && !check.dangerous) {
            if (!ExternalBrowser.open(this, url)) showGate(url) else finish()
            return
        }
        showGate(url)
    }

    private fun showGate(url: String) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            SafeDmTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = LinkGateRoute(url)) {
                    linkGateScreen(
                        onClose = ::finish,
                        onOpenAnyway = { target ->
                            ExternalBrowser.open(this@LinkCheckActivity, target)
                            finish()
                        },
                        onReport = { nav.navigateToReport(null) },
                    )
                    reportScreens(nav, onGoHome = ::finish)
                }
            }
        }
    }
}
