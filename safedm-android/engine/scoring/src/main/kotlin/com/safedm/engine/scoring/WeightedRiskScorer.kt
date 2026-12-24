package com.safedm.engine.scoring

import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.RiskScorer
import com.safedm.engine.api.Score
import com.safedm.engine.api.Signal
import com.safedm.engine.api.SignalType
import com.safedm.engine.api.SignalType.ACCOUNT_THREAT
import com.safedm.engine.api.SignalType.ADVANCE_FEE
import com.safedm.engine.api.SignalType.APK_LINK
import com.safedm.engine.api.SignalType.AUTHORITY_CLAIM
import com.safedm.engine.api.SignalType.BRAND_IN_LINK
import com.safedm.engine.api.SignalType.CREDENTIALS
import com.safedm.engine.api.SignalType.FAMILY_EMERGENCY
import com.safedm.engine.api.SignalType.INSECURE_LINK
import com.safedm.engine.api.SignalType.INVESTMENT
import com.safedm.engine.api.SignalType.IP_LINK
import com.safedm.engine.api.SignalType.JOB_OFFER
import com.safedm.engine.api.SignalType.KNOWN_BAD_LINK
import com.safedm.engine.api.SignalType.LEGIT_OTP
import com.safedm.engine.api.SignalType.LOOKALIKE_DOMAIN
import com.safedm.engine.api.SignalType.MOBILE_MONEY_CONTEXT
import com.safedm.engine.api.SignalType.MONEY_REQUEST
import com.safedm.engine.api.SignalType.NEW_NUMBER
import com.safedm.engine.api.SignalType.OBFUSCATION
import com.safedm.engine.api.SignalType.PRIZE
import com.safedm.engine.api.SignalType.PUNYCODE
import com.safedm.engine.api.SignalType.DECEPTIVE_URL
import com.safedm.engine.api.SignalType.CREDENTIAL_BAIT
import com.safedm.engine.api.SignalType.SECRET_CODE_REQUEST
import com.safedm.engine.api.SignalType.SERVICE_LURE
import com.safedm.engine.api.SignalType.SHORT_LINK
import com.safedm.engine.api.SignalType.SUSPICIOUS_TLD
import com.safedm.engine.api.SignalType.URGENCY
import com.safedm.engine.api.SignalType.USSD_TRANSFER

/**
 * Note de 0 à 100 = somme des poids + bonus quand des indices se renforcent (un code demandé
 * *et* une menace de blocage). La confiance dépend du nombre de familles d'indices
 * indépendantes : un seul indice moyen donne « Incertain », jamais « Moyen » (cahier V2).
 */
class WeightedRiskScorer : RiskScorer {
    override fun score(input: PreparedInput, signals: List<Signal>): Score {
        // Un simple mot du thème (« cadeau », « trading ») pèse un peu, sans compter comme un indice à part entière.
        val types = signals.filter { it.weight >= MIN_CLUE_WEIGHT || it.type in Context }.map { it.type }.toSet()
        fun has(vararg t: SignalType) = t.any { it in types }
        val riskyLink = has(SHORT_LINK, LOOKALIKE_DOMAIN, BRAND_IN_LINK, IP_LINK, PUNYCODE, APK_LINK, SUSPICIOUS_TLD, KNOWN_BAD_LINK, DECEPTIVE_URL, CREDENTIAL_BAIT)

        var score = signals.groupBy { it.type }.values.sumOf { same -> same.maxOf { it.weight } }
        if (has(SECRET_CODE_REQUEST) && has(MOBILE_MONEY_CONTEXT, AUTHORITY_CLAIM, ACCOUNT_THREAT)) score += 15
        if (riskyLink && has(CREDENTIALS, SERVICE_LURE, SECRET_CODE_REQUEST, PRIZE, ACCOUNT_THREAT, MONEY_REQUEST, JOB_OFFER, INVESTMENT)) score += 15
        if (has(PRIZE) && (has(ADVANCE_FEE, MONEY_REQUEST, USSD_TRANSFER) || riskyLink)) score += 10
        if (has(JOB_OFFER, INVESTMENT) && has(ADVANCE_FEE, MONEY_REQUEST)) score += 15
        if (has(NEW_NUMBER, FAMILY_EMERGENCY) && has(MONEY_REQUEST, USSD_TRANSFER, SECRET_CODE_REQUEST)) score += 20
        if (has(JOB_OFFER, INVESTMENT) && has(URGENCY)) score += 5
        if (has(ACCOUNT_THREAT) && has(URGENCY) && has(MOBILE_MONEY_CONTEXT, AUTHORITY_CLAIM)) score += 5
        // Autres applications (banque, réseaux sociaux…) : protection de base, on exige plus d'indices.
        if (input.input.source == MessageSource.OTHER) score -= 10
        score = score.coerceIn(0, 100)

        val families = types.count { it !in Context }
        val strong = signals.any { it.weight >= 30 }
        val confidence = (0.3f + 0.2f * families + if (strong) 0.15f else 0f).coerceIn(0f, 1f)
        val severity = when {
            score < 20 -> Severity.SAFE
            confidence < 0.55f -> Severity.UNCERTAIN
            score >= 80 -> Severity.CRITICAL
            score >= 60 -> Severity.HIGH
            score >= 40 -> Severity.MEDIUM
            else -> Severity.UNCERTAIN
        }
        return Score(score, confidence, severity, if (severity == Severity.SAFE) ThreatCategory.NONE else category(types, riskyLink))
    }

    private fun category(t: Set<SignalType>, riskyLink: Boolean): ThreatCategory = when {
        SECRET_CODE_REQUEST in t || USSD_TRANSFER in t -> ThreatCategory.MOBILE_MONEY
        NEW_NUMBER in t || FAMILY_EMERGENCY in t -> ThreatCategory.IMPERSONATION
        MOBILE_MONEY_CONTEXT in t && (MONEY_REQUEST in t || ACCOUNT_THREAT in t) -> ThreatCategory.MOBILE_MONEY
        PRIZE in t -> ThreatCategory.FAKE_CONTEST
        JOB_OFFER in t -> ThreatCategory.JOB_OFFER
        INVESTMENT in t -> ThreatCategory.INVESTMENT
        KNOWN_BAD_LINK in t || LOOKALIKE_DOMAIN in t || BRAND_IN_LINK in t || IP_LINK in t || PUNYCODE in t || APK_LINK in t || DECEPTIVE_URL in t || CREDENTIAL_BAIT in t -> ThreatCategory.PHISHING_LINK
        SERVICE_LURE in t || CREDENTIALS in t && riskyLink -> ThreatCategory.PHISHING_LINK
        SHORT_LINK in t -> ThreatCategory.SHORT_LINK
        AUTHORITY_CLAIM in t && (CREDENTIALS in t || ACCOUNT_THREAT in t) -> ThreatCategory.IMPERSONATION
        else -> ThreatCategory.UNKNOWN
    }

    private companion object {
        const val MIN_CLUE_WEIGHT = 15

        /** Indices de contexte : ils renforcent mais ne comptent pas comme une famille à part. */
        val Context = setOf(MOBILE_MONEY_CONTEXT, URGENCY, AUTHORITY_CLAIM, LEGIT_OTP, INSECURE_LINK, OBFUSCATION)
    }
}
