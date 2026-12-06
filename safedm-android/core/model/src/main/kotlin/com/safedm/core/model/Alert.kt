package com.safedm.core.model

/** Application d'où vient un message. */
/** [OTHER] : toute autre application choisie par l'utilisateur (protection de base). */
enum class MessageSource { WHATSAPP, WHATSAPP_BUSINESS, SMS, TELEGRAM, GMAIL, OTHER, MANUAL }

/** Famille de menace (distincte de la gravité). */
enum class ThreatCategory {
    MOBILE_MONEY,
    FAKE_CONTEST,
    JOB_OFFER,
    INVESTMENT,
    IMPERSONATION,
    SHORT_LINK,
    PHISHING_LINK,
    /** Fichier ou application dangereux (analyse d'un fichier). */
    RISKY_FILE,
    UNKNOWN,
    NONE,
}

/** Nature d'un indice : décide de l'icône et du ton affichés. */
enum class ReasonKind { SECRET_CODE, MONEY_REQUEST, LOOKALIKE_LINK, SHORT_LINK, URGENCY, PERSONAL_NUMBER, ALREADY_REPORTED, CHECK_OK, RISKY_FILE }

/** Information pratique tirée du message : ce qu'il demande concrètement. */
enum class FactKind { AMOUNT, PHONE, USSD, OPERATOR, LINK, DEADLINE }

/** « 50 000 F », « +228 90 12 34 56 », « *145*1*…# », « Flooz », « dans 2h ». [value] est cité tel qu'écrit. */
data class Fact(val kind: FactKind, val value: String)

/** Un indice lisible (« Il demande votre code secret »), produit par le moteur. */
data class Reason(val kind: ReasonKind, val title: String, val detail: String? = null)

/**
 * Une analyse conservée dans l'historique (7 jours). Le texte reste sur le téléphone.
 * [highlights] sont les passages suspects tels qu'ils apparaissent dans [message].
 */
data class Alert(
    val id: String,
    val source: MessageSource,
    val severity: Severity,
    val category: ThreatCategory,
    val receivedAtEpochMillis: Long,
    val preview: String,
    val message: String,
    val decision: String,
    val summary: String,
    val highlights: List<String> = emptyList(),
    val sender: String? = null,
    val senderNote: String? = null,
    val url: String? = null,
    val urlEmphasis: String? = null,
    val reasons: List<Reason> = emptyList(),
    val advice: List<String> = emptyList(),
    val note: String? = null,
    val riskScore: Int = 0,
    val similarCount: Int = 0,
    /** Paquet et nom de l'application d'origine, surtout utiles pour [MessageSource.OTHER]. */
    val sourcePackage: String? = null,
    val sourceLabel: String? = null,
    /** Montants, numéros, codes, opérateurs, liens et délais repérés dans le message. */
    val facts: List<Fact> = emptyList(),
)

/** Résultat d'une vérification manuelle (texte collé, lien, QR). */
sealed interface CheckOutcome {
    data class Done(val alertId: String) : CheckOutcome
    data class Failed(val cause: CheckFailure) : CheckOutcome
}

enum class CheckFailure { EMPTY_OR_UNREADABLE, NO_NETWORK_FOR_LINK, INTERNAL }

/** Étape visible pendant une vérification. */
enum class CheckStep { READING, KNOWN_TRAPS, LINK, CONCLUSION }
