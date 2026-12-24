package com.safedm.core.datastore

import com.safedm.core.model.MessageSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonPrimitive

/** Réglages repris de l'app React Native (décision §11.2 : on migre les préférences, pas l'historique). */
data class LegacyRnPreferences(
    val onboardingDone: Boolean,
    val onlineCheck: Boolean,
    val hideAlertText: Boolean,
    /** Null : l'utilisateur n'avait jamais choisi, on garde les valeurs par défaut. */
    val monitoredSources: Set<MessageSource>?,
    /** Paquets RN qui ne correspondent à aucune source connue : repris en « Autres applications ». */
    val otherApps: Set<String> = emptySet(),
)

/**
 * Traduit les clés AsyncStorage de l'app RN (utils/storage.js, services/notificationBridge.js).
 * Le jeton n'est pas repris : il était dans expo-secure-store, illisible ici ; on se reconnecte.
 */
object LegacyRnMapping {
    val Keys = listOf(
        "safedm_intro_v3",
        "safedm_setup_v2",
        "safedm_cloud_consent",
        "safedm_hide_sensitive_preview",
        "safedm_monitored_packages",
        "safedm_monitoring_configured",
    )

    fun map(values: Map<String, String>): LegacyRnPreferences? {
        if (values.isEmpty()) return null
        return LegacyRnPreferences(
            onboardingDone = values["safedm_intro_v3"].isTruthy() || values["safedm_setup_v2"].isTruthy(),
            onlineCheck = values["safedm_cloud_consent"] == "true",
            hideAlertText = values["safedm_hide_sensitive_preview"] == "true",
            monitoredSources = monitored(values["safedm_monitored_packages"], values["safedm_monitoring_configured"] == "1"),
            otherApps = packages(values["safedm_monitored_packages"]).orEmpty().filter { sourceOf(it) == null }.toSet(),
        )
    }

    private fun monitored(raw: String?, configured: Boolean): Set<MessageSource>? {
        val packages = packages(raw) ?: return if (configured) emptySet() else null
        if (packages.isEmpty()) return emptySet()
        val sources = packages.mapNotNull(::sourceOf).toMutableSet()
        // Telegram n'existait pas dans l'app RN : nouvelle source, active par défaut.
        sources += MessageSource.TELEGRAM
        return sources
    }

    private fun packages(raw: String?): List<String>? =
        raw?.let { runCatching { (Json.parseToJsonElement(it) as JsonArray).map { e -> e.jsonPrimitive.content } }.getOrNull() }

    private fun sourceOf(pkg: String): MessageSource? = when {
        pkg == "com.whatsapp" -> MessageSource.WHATSAPP
        pkg == "com.whatsapp.w4b" -> MessageSource.WHATSAPP_BUSINESS
        pkg == "com.google.android.gm" -> MessageSource.GMAIL
        "messaging" in pkg || pkg == "com.android.mms" -> MessageSource.SMS
        else -> null
    }

    private fun String?.isTruthy() = this != null && this != "0" && this != "false" && this.isNotBlank()
}
