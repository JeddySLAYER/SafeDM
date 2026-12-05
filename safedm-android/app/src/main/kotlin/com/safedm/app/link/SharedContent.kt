package com.safedm.app.link

import android.content.Intent
import androidx.navigation.NavController
import com.safedm.feature.linkguard.navigation.LinkGateRoute
import com.safedm.feature.verify.navigation.AnalyzingRoute

/** Ce que l'on confie à SafeDM depuis une autre application. */
sealed interface SharedContent {
    /** Un lien seul : l'écran du lien, qui dit où il mène et s'il est sûr. */
    data class Link(val url: String) : SharedContent

    /** Un message : vérifié aussitôt, comme s'il était collé dans « Vérifier ». */
    data class Message(val text: String) : SharedContent

    companion object {
        /** Assez pour un long SMS ou un e-mail ; au-delà, l'état de navigation deviendrait lourd. */
        private const val MAX_CHARS = 5_000
        private val LoneUrl = Regex("""^(https?://)?[\w.-]+\.[a-z]{2,}(/\S*)?$""", RegexOption.IGNORE_CASE)

        fun from(intent: Intent?): SharedContent? {
            val text = when (intent?.action) {
                Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
                Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
                else -> null
            }?.toString()?.trim()?.take(MAX_CHARS)
            if (text.isNullOrEmpty()) return null
            return if (LoneUrl.matches(text)) Link(text) else Message(text)
        }
    }
}

fun NavController.open(content: SharedContent) = when (content) {
    is SharedContent.Link -> navigate(LinkGateRoute(content.url))
    is SharedContent.Message -> navigate(AnalyzingRoute(content.text))
}
