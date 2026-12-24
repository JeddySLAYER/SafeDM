package com.safedm.engine.explain

import com.safedm.core.model.Reason
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import com.safedm.engine.api.Explainer
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.Score
import com.safedm.engine.api.Signal
import com.safedm.engine.api.SignalType
import com.safedm.engine.api.ThreatAssessment

/**
 * Transforme les indices en phrases courtes, en français courant, pour des personnes qui
 * doivent décider vite. Une raison = un indice réellement trouvé, cité tel qu'il est écrit.
 */
class FrenchExplainer(private val engineVersion: String = ENGINE_VERSION) : Explainer {
    override fun explain(input: PreparedInput, signals: List<Signal>, score: Score): ThreatAssessment {
        val text = input.text
        val positive = signals.filter { it.weight > 0 }
            .groupBy { it.type }
            .map { (_, same) -> same.maxBy { it.weight }.copy(evidence = same.flatMap { it.evidence }) }
            .sortedByDescending { it.weight }
        val safe = score.severity == Severity.SAFE
        val reasons = if (safe) safeReasons(signals) else positive.mapNotNull { reason(it, text.original) }.distinctBy { it.title }.take(4)
        val riskyUrl = positive.firstOrNull { it.type in LinkTypes }
        val url = riskyUrl?.evidence?.firstOrNull()?.let { text.original.substring(it.first, it.last + 1) }
            ?: text.urls.firstOrNull()?.raw
        val urlEmphasis = riskyUrl?.let { s ->
            when (s.type) {
                SignalType.LOOKALIKE_DOMAIN, SignalType.BRAND_IN_LINK -> s.detail?.substringAfter('|')
                SignalType.KNOWN_BAD_LINK -> s.detail
                SignalType.SUSPICIOUS_TLD -> s.detail?.let { ".$it" }
                else -> s.detail
            }
        }?.takeIf { url != null && it in url.lowercase() }
        val highlights = if (safe) {
            emptyList()
        } else {
            positive.filter { it.type !in LinkTypes && it.type != SignalType.MOBILE_MONEY_CONTEXT }
                .flatMap { it.evidence }
                .sortedBy { it.first }
                .map { text.original.substring(it.first, it.last + 1).trim() }
                .filter { it.length >= 3 }
                .distinct()
                .take(4)
        }
        val types = positive.map { it.type }.toSet()
        return ThreatAssessment(
            category = score.category,
            severity = score.severity,
            riskScore = score.riskScore,
            confidence = score.confidence,
            signals = signals,
            reasons = reasons,
            advice = advice(score, types),
            decision = decision(score, types, url != null),
            summary = summary(score, types),
            highlights = highlights,
            url = url,
            urlEmphasis = urlEmphasis,
            note = when (score.severity) {
                Severity.UNCERTAIN -> "Pas assez d’indices pour conclure. Vérifiez auprès de la personne ou du service par un autre moyen avant d’agir."
                else -> null
            },
            engineVersion = engineVersion,
        )
    }

    private fun quote(s: String) = "« ${s.trim()} »"

    private fun reason(s: Signal, original: String): Reason? {
        val first = s.evidence.firstOrNull()?.let { original.substring(it.first, it.last + 1).trim().take(60) }
        val brand = s.detail?.substringBefore('|')
        val domain = s.detail?.substringAfter('|')
        return when (s.type) {
            SignalType.SECRET_CODE_REQUEST -> Reason(ReasonKind.SECRET_CODE, "Il demande votre code secret", "Aucun opérateur ni aucune banque ne le demande, ni par message ni par appel.")
            SignalType.USSD_TRANSFER -> Reason(ReasonKind.MONEY_REQUEST, "Il vous fait composer un code", "${first?.let(::quote) ?: "Ce code"} peut envoyer votre argent directement à l’escroc.")
            SignalType.MONEY_REQUEST -> Reason(ReasonKind.MONEY_REQUEST, "Il demande de l’argent", "Avant tout envoi, appelez la personne sur un numéro que vous connaissez déjà.")
            SignalType.ADVANCE_FEE -> Reason(ReasonKind.MONEY_REQUEST, "Il demande des frais d’avance", "Un vrai gain ou un vrai emploi ne se paie jamais à l’avance.")
            SignalType.ACCOUNT_THREAT -> Reason(ReasonKind.URGENCY, "Il menace de bloquer votre compte", "La menace sert à vous faire agir sans réfléchir.")
            SignalType.CREDENTIALS -> Reason(ReasonKind.SECRET_CODE, "Il demande vos identifiants", "Ne saisissez jamais vos informations depuis un lien reçu par message.")
            SignalType.SERVICE_LURE -> Reason(ReasonKind.URGENCY, "Un colis, un paiement ou une amende à régler", "Vérifiez dans l’application ou sur le site officiel, jamais avec le lien du message.")
            SignalType.PRIZE -> Reason(ReasonKind.MONEY_REQUEST, "Un gain que vous n’attendiez pas", "Personne n’offre une grosse somme à un inconnu, et vous n’avez participé à aucun concours.")
            SignalType.JOB_OFFER -> Reason(ReasonKind.MONEY_REQUEST, "Un emploi trop facile", "Gagner beaucoup sans effort ni entretien est un piège classique.")
            SignalType.INVESTMENT -> Reason(ReasonKind.MONEY_REQUEST, "Un gain garanti", "Aucun placement honnête ne promet de doubler votre argent.")
            SignalType.NEW_NUMBER -> Reason(ReasonKind.PERSONAL_NUMBER, "« J’ai changé de numéro »", "Appelez la personne sur son ancien numéro avant de répondre.")
            SignalType.FAMILY_EMERGENCY -> Reason(ReasonKind.PERSONAL_NUMBER, "Un proche en difficulté", "Les escrocs se font passer pour un proche. Rappelez-le directement.")
            SignalType.AUTHORITY_CLAIM -> Reason(ReasonKind.PERSONAL_NUMBER, "Il se présente comme un service officiel", "Un vrai service ne vous demande jamais d’argent ni de code par message.")
            SignalType.URGENCY -> Reason(ReasonKind.URGENCY, "Il vous presse", "${first?.let(::quote) ?: "L’urgence"} sert à vous faire agir sans réfléchir.")
            SignalType.SHORT_LINK -> Reason(ReasonKind.SHORT_LINK, "Adresse cachée", "Le lien raccourci masque la vraie destination.")
            SignalType.LOOKALIKE_DOMAIN -> Reason(ReasonKind.LOOKALIKE_LINK, "Le lien imite $brand", "${quote(domain.orEmpty())} est écrit pour ressembler au vrai site, mais n’appartient pas à $brand.")
            SignalType.BRAND_IN_LINK -> Reason(ReasonKind.LOOKALIKE_LINK, "Le lien imite $brand", "Le vrai site est ${quote(domain.orEmpty())}, qui n’appartient pas à $brand.")
            SignalType.IP_LINK -> Reason(ReasonKind.LOOKALIKE_LINK, "Le lien n’a pas de nom de site", "Une adresse en chiffres cache qui se trouve derrière.")
            SignalType.PUNYCODE -> Reason(ReasonKind.LOOKALIKE_LINK, "Le lien utilise des lettres déguisées", "Certaines lettres ressemblent aux nôtres mais n’en sont pas : le site n’est pas celui qu’il paraît.")
            SignalType.SUSPICIOUS_TLD -> Reason(ReasonKind.LOOKALIKE_LINK, "Adresse de site inhabituelle", "Les adresses en ${quote(".${s.detail}")} sont très utilisées par les arnaques.")
            SignalType.KNOWN_BAD_LINK -> Reason(ReasonKind.LOOKALIKE_LINK, "Lien déjà signalé comme dangereux", "${quote(s.detail.orEmpty())} figure dans la liste des sites d’arnaque connus de SafeDM.")
            SignalType.APK_LINK -> Reason(ReasonKind.LOOKALIKE_LINK, "Le lien fait installer une application", "Une application installée depuis un lien peut lire vos codes et vider votre compte.")
            SignalType.DECEPTIVE_URL -> Reason(ReasonKind.LOOKALIKE_LINK, "L’adresse est construite pour tromper", when (s.detail) {
                "userinfo" -> "Ce qui précède le « @ » n’est pas le site : le vrai site est écrit après."
                "depth" -> "Beaucoup de sous-domaines servent à cacher le vrai nom du site, tout à la fin."
                else -> "Ce lien est hébergé sur un service gratuit où n’importe qui peut publier une fausse page."
            })
            SignalType.CREDENTIAL_BAIT -> Reason(ReasonKind.LOOKALIKE_LINK, "Le lien parle de connexion ou de vérification", "Un site inconnu qui demande de « confirmer » ou « débloquer » un compte est un piège classique.")
            SignalType.SCAM_MODEL -> Reason(ReasonKind.ALREADY_REPORTED, "Ce message ressemble à des arnaques connues", "SafeDM reconnaît le style de messages d’arnaque, sans avoir trouvé de piège précis. Restez prudent.")
            SignalType.OBFUSCATION -> Reason(ReasonKind.URGENCY, "Le texte est camouflé", "Des caractères invisibles ou déguisés servent à tromper les protections.")
            SignalType.INSECURE_LINK, SignalType.MOBILE_MONEY_CONTEXT, SignalType.LEGIT_OTP -> null
        }
    }

    private fun safeReasons(signals: List<Signal>): List<Reason> =
        if (signals.any { it.type == SignalType.LEGIT_OTP }) {
            listOf(Reason(ReasonKind.CHECK_OK, "Un code à garder pour vous", "Ce message vous donne un code et vous demande de ne pas le partager : c’est le bon réflexe."))
        } else {
            listOf(Reason(ReasonKind.CHECK_OK, "Aucun piège connu repéré", "Restez prudent si quelqu’un vous demande ensuite de l’argent ou un code."))
        }

    private fun decision(score: Score, t: Set<SignalType>, hasUrl: Boolean): String = when {
        score.severity == Severity.SAFE -> "Rien de suspect."
        score.severity == Severity.UNCERTAIN -> "Vérifiez avant de répondre."
        SignalType.SECRET_CODE_REQUEST in t || SignalType.CREDENTIALS in t -> "Ne donnez pas votre code.\nNe répondez pas."
        SignalType.USSD_TRANSFER in t -> "Ne composez pas ce code."
        SignalType.APK_LINK in t -> "N’installez rien."
        hasUrl && t.any { it in LinkTypes } -> "N’ouvrez pas le lien."
        score.category == ThreatCategory.IMPERSONATION -> "Appelez la personne avant de répondre."
        SignalType.MONEY_REQUEST in t || SignalType.ADVANCE_FEE in t -> "N’envoyez pas d’argent."
        hasUrl -> "N’ouvrez pas le lien."
        else -> "Ne répondez pas."
    }

    private fun summary(score: Score, t: Set<SignalType>): String = when (score.category) {
        ThreatCategory.NONE -> "SafeDM n’a repéré aucun piège connu dans ce message."
        ThreatCategory.MOBILE_MONEY ->
            if (SignalType.SECRET_CODE_REQUEST in t) {
                "Ce message cherche à obtenir votre code secret pour vider votre compte Mobile Money."
            } else {
                "Ce message cherche à vous faire envoyer de l’argent Mobile Money."
            }
        ThreatCategory.FAKE_CONTEST -> "Un faux concours vous promet un gain pour obtenir vos informations ou un paiement."
        ThreatCategory.JOB_OFFER -> "Une fausse offre d’emploi pour vous faire payer ou travailler pour rien."
        ThreatCategory.INVESTMENT -> "Une promesse de gain facile pour vous faire envoyer de l’argent."
        ThreatCategory.IMPERSONATION -> "Quelqu’un se fait passer pour un proche ou un service officiel."
        ThreatCategory.PHISHING_LINK -> "Le lien mène vers une page qui peut voler vos identifiants ou votre argent."
        ThreatCategory.SHORT_LINK -> "Le lien cache sa vraie destination."
        ThreatCategory.RISKY_FILE -> "Ce fichier peut installer un programme ou voler vos informations."
        ThreatCategory.UNKNOWN -> "Quelques indices, mais pas assez pour conclure."
    }

    private fun advice(score: Score, t: Set<SignalType>): List<String> {
        if (score.severity == Severity.SAFE) return listOf("Si quelqu’un vous demande ensuite un code ou de l’argent, vérifiez à nouveau.")
        val list = mutableListOf<String>()
        if (SignalType.SECRET_CODE_REQUEST in t || SignalType.CREDENTIALS in t) list += "Ne donnez votre code secret à personne, même à un « agent »."
        if (SignalType.USSD_TRANSFER in t) list += "Ne composez jamais un code reçu par message."
        if (t.any { it in LinkTypes }) list += "N’ouvrez pas le lien. Passez par l’application officielle."
        if (SignalType.APK_LINK in t) list += "N’installez que des applications du Play Store."
        when (score.category) {
            ThreatCategory.MOBILE_MONEY -> list += "En cas de doute, appelez le service client officiel de votre opérateur."
            ThreatCategory.FAKE_CONTEST -> list += "Ne payez aucuns « frais » pour recevoir un gain."
            ThreatCategory.JOB_OFFER, ThreatCategory.INVESTMENT -> list += "Ne versez jamais d’argent pour obtenir un travail ou un gain."
            ThreatCategory.IMPERSONATION -> list += "Appelez la personne sur le numéro que vous connaissez déjà."
            else -> Unit
        }
        if (score.severity != Severity.UNCERTAIN) list += "Supprimez le message sans répondre."
        return list.distinct().take(4)
    }

    companion object {
        const val ENGINE_VERSION = "2.1.0-rules"
        private val LinkTypes = setOf(
            SignalType.SHORT_LINK, SignalType.LOOKALIKE_DOMAIN, SignalType.BRAND_IN_LINK, SignalType.IP_LINK,
            SignalType.PUNYCODE, SignalType.SUSPICIOUS_TLD, SignalType.APK_LINK, SignalType.KNOWN_BAD_LINK,
            SignalType.DECEPTIVE_URL, SignalType.CREDENTIAL_BAIT,
        )
    }
}
