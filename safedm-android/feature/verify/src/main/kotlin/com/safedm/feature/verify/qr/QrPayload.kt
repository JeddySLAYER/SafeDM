package com.safedm.feature.verify.qr

/** Ce que contient un QR code. Rien n'est exécuté : le contenu part seulement à l'analyse. */
internal enum class QrPayloadType { URL, WIFI, SMS, PHONE, CONTACT, PAYMENT, TEXT }

internal data class QrPayload(val type: QrPayloadType, val raw: String, val url: String? = null) {
    /** Ce qui est envoyé à l'analyse : le lien normalisé quand c'en est un, sinon le texte brut. */
    val content: String get() = url ?: raw

    companion object {
        /** Portage de `classifyQrPayload` (safedm-mobile/src/services/qrPayload.js). */
        fun classify(value: String): QrPayload? {
            val raw = value.trim()
            if (raw.isEmpty()) return null
            normalizeUrl(raw)?.let { return QrPayload(QrPayloadType.URL, raw, it) }
            val type = when {
                raw.startsWith("WIFI:", ignoreCase = true) -> QrPayloadType.WIFI
                raw.startsWith("SMSTO:", ignoreCase = true) || raw.startsWith("SMS:", ignoreCase = true) -> QrPayloadType.SMS
                raw.startsWith("TEL:", ignoreCase = true) -> QrPayloadType.PHONE
                raw.startsWith("BEGIN:VCARD", ignoreCase = true) -> QrPayloadType.CONTACT
                raw.startsWith("bitcoin:", ignoreCase = true) || raw.startsWith("ethereum:", ignoreCase = true) -> QrPayloadType.PAYMENT
                else -> QrPayloadType.TEXT
            }
            return QrPayload(type, raw)
        }

        private fun normalizeUrl(text: String): String? = when {
            Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(text) -> text
            text.startsWith("www.", ignoreCase = true) -> "https://$text"
            else -> null
        }
    }
}
