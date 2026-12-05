package com.safedm.core.model

/**
 * Paquets Android de chaque source surveillée, par ordre de préférence.
 * Les SMS n'ont pas de paquet fixe : c'est l'application SMS par défaut du téléphone.
 */
val MessageSource.packageNames: List<String>
    get() = when (this) {
        MessageSource.WHATSAPP -> listOf("com.whatsapp")
        MessageSource.WHATSAPP_BUSINESS -> listOf("com.whatsapp.w4b")
        MessageSource.TELEGRAM -> listOf("org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram")
        MessageSource.GMAIL -> listOf("com.google.android.gm")
        MessageSource.SMS, MessageSource.OTHER, MessageSource.MANUAL -> emptyList()
    }

/** Sources proposées dans l'écran « Applications surveillées », dans l'ordre d'affichage. */
val MonitorableSources = listOf(
    MessageSource.WHATSAPP,
    MessageSource.WHATSAPP_BUSINESS,
    MessageSource.SMS,
    MessageSource.TELEGRAM,
    MessageSource.GMAIL,
)

/** Sources cochées par défaut (Gmail est partiel : l'utilisateur l'active lui-même). */
val DefaultMonitoredSources = setOf(
    MessageSource.WHATSAPP,
    MessageSource.WHATSAPP_BUSINESS,
    MessageSource.SMS,
    MessageSource.TELEGRAM,
)
