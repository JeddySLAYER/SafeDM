package com.safedm.engine.api

import com.safedm.core.model.Fact
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Reason
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory

/** Ce que l'on analyse : un message reçu (notification) ou collé par l'utilisateur. */
data class AnalysisInput(
    val text: String,
    val source: MessageSource,
    val sourcePackage: String? = null,
    /** Titre de la notification ou numéro, quand Android le donne. */
    val sender: String? = null,
    val receivedAtEpochMillis: Long = System.currentTimeMillis(),
)

/** Un lien trouvé dans le texte, avec sa position dans le texte d'origine. */
data class FoundUrl(
    val raw: String,
    val range: IntRange,
    /** Nom d'hôte en minuscules, sans port ni identifiants. */
    val host: String,
    /** Chemin et requête (« /a3?x=1 »), ou « » . */
    val path: String,
    val explicitScheme: String?,
) {
    /** Domaine enregistrable (« verif-tg.com » pour « flooz-secure.verif-tg.com »). */
    val registrableDomain: String get() = registrable(host)
}

private val SecondLevel = setOf("co", "com", "net", "org", "gov", "gouv", "ac", "edu")

fun registrable(host: String): String {
    val labels = host.trimEnd('.').split('.').filter { it.isNotEmpty() }
    if (labels.size <= 2) return labels.joinToString(".")
    val keep = if (labels[labels.size - 2] in SecondLevel && labels.last().length == 2) 3 else 2
    return labels.takeLast(keep).joinToString(".")
}

/**
 * Texte préparé une seule fois pour tous les détecteurs. [folded] est en minuscules, sans
 * accents, sans caractères invisibles, avec les sosies cyrilliques ramenés au latin.
 * [originalIndex] fait correspondre chaque caractère de [folded] à sa position d'origine :
 * les passages surlignés sont donc toujours exactement ceux du message reçu.
 */
class PreparedText(
    val original: String,
    val folded: String,
    private val originalIndex: IntArray,
    val urls: List<FoundUrl>,
    /** Caractères invisibles ou sosies trouvés : signe de camouflage. */
    val obfuscated: Boolean,
) {
    /** Passage d'origine correspondant à [range] dans [folded]. */
    fun originalSpan(range: IntRange): IntRange {
        if (range.isEmpty()) return range
        val start = originalIndex[range.first]
        val end = originalIndex[range.last]
        // « 𝑻 » ou « 😂 » occupent deux unités : les couper en deux rendrait le texte illisible une fois enregistré.
        return start..if (original[end].isHighSurrogate() && end < original.lastIndex) end + 1 else end
    }

    fun originalText(range: IntRange): String = originalSpan(range).let { original.substring(it.first, it.last + 1) }
}

data class PreparedInput(val input: AnalysisInput, val text: PreparedText)

/** Familles d'indices. Le poids et l'explication dépendent de la famille. */
enum class SignalType {
    SECRET_CODE_REQUEST,
    USSD_TRANSFER,
    MONEY_REQUEST,
    ADVANCE_FEE,
    ACCOUNT_THREAT,
    CREDENTIALS,
    /** Colis bloqué, paiement refusé, amende, remboursement : un « problème » inattendu à régler par un lien. */
    SERVICE_LURE,
    PRIZE,
    JOB_OFFER,
    INVESTMENT,
    NEW_NUMBER,
    FAMILY_EMERGENCY,
    AUTHORITY_CLAIM,
    URGENCY,
    SHORT_LINK,
    LOOKALIKE_DOMAIN,
    BRAND_IN_LINK,
    IP_LINK,
    PUNYCODE,
    SUSPICIOUS_TLD,
    APK_LINK,
    /** Adresse construite pour tromper : identifiants avant « @ », pile de sous-domaines, hébergement gratuit. */
    DECEPTIVE_URL,
    /** Adresse d'un site inconnu qui parle de connexion, de vérification ou de compte. */
    CREDENTIAL_BAIT,
    /** Domaine déjà signalé comme dangereux (liste du paquet de détection signé). */
    KNOWN_BAD_LINK,
    INSECURE_LINK,
    /** Le petit modèle de texte reconnaît le style d'un message d'arnaque (indice faible, jamais seul décisif). */
    SCAM_MODEL,
    OBFUSCATION,
    MOBILE_MONEY_CONTEXT,
    /** Contre-indice : un code reçu avec la consigne de ne pas le partager (vrai SMS de banque). */
    LEGIT_OTP,
}

/**
 * Un indice relevé par un détecteur. [weight] peut être négatif (contre-indice).
 * [evidence] : positions dans le texte d'origine, pour le surlignage. [detail] : par ex. le domaine.
 */
data class Signal(
    val type: SignalType,
    val weight: Int,
    val evidence: List<IntRange> = emptyList(),
    val detail: String? = null,
)

/** Un détecteur indépendant. En ajouter un = une classe de plus dans la liste du moteur. */
fun interface Detector {
    fun detect(input: PreparedInput): List<Signal>
}

/** Verdict complet, prêt à être affiché ou enregistré. */
data class ThreatAssessment(
    val category: ThreatCategory,
    val severity: Severity,
    /** 0 à 100. */
    val riskScore: Int,
    /** 0 à 1 : quand elle est basse, la gravité est toujours « Incertain ». */
    val confidence: Float,
    val signals: List<Signal>,
    val reasons: List<Reason>,
    val advice: List<String>,
    /** Consigne courte en titre (« N'ouvrez pas le lien. »). */
    val decision: String,
    val summary: String,
    /** Passages suspects, tels qu'ils apparaissent dans le message. */
    val highlights: List<String>,
    val url: String?,
    /** Partie trompeuse du lien, à mettre en évidence. */
    val urlEmphasis: String?,
    val note: String?,
    val engineVersion: String,
    /** Informations pratiques du message (montants, numéros…), indépendantes du verdict. */
    val facts: List<Fact> = emptyList(),
)

/** Point d'entrée du moteur : rapide, sans réseau ni stockage, appelable hors du thread principal. */
interface ThreatEngine {
    fun analyze(input: AnalysisInput): ThreatAssessment
}

/** Gravité, confiance et famille calculées à partir des indices. */
data class Score(val riskScore: Int, val confidence: Float, val severity: Severity, val category: ThreatCategory)

fun interface TextPreparer {
    fun prepare(text: String): PreparedText
}

fun interface RiskScorer {
    fun score(input: PreparedInput, signals: List<Signal>): Score
}

fun interface FactExtractor {
    fun extract(text: PreparedText): List<Fact>
}

fun interface Explainer {
    fun explain(input: PreparedInput, signals: List<Signal>, score: Score): ThreatAssessment
}

/**
 * Le moteur : préparer le texte, faire passer chaque détecteur, noter, expliquer.
 * Les briques ne se connaissent pas entre elles ; l'app les assemble (core:data).
 * Un détecteur qui plante est ignoré : il ne doit jamais empêcher les autres de protéger.
 */
class ThreatAnalyzer(
    private val preparer: TextPreparer,
    private val detectors: List<Detector>,
    private val scorer: RiskScorer,
    private val explainer: Explainer,
    private val facts: FactExtractor = FactExtractor { emptyList() },
) : ThreatEngine {
    override fun analyze(input: AnalysisInput): ThreatAssessment {
        val prepared = PreparedInput(input, preparer.prepare(input.text))
        val signals = detectors.flatMap { detector -> runCatching { detector.detect(prepared) }.getOrDefault(emptyList()) }
        val assessment = explainer.explain(prepared, signals, scorer.score(prepared, signals))
        return assessment.copy(facts = runCatching { facts.extract(prepared.text) }.getOrDefault(emptyList()))
    }
}

/** Recherche dans le texte replié ; renvoie les positions dans le texte d'origine. */
fun PreparedText.spans(regex: Regex): List<IntRange> = regex.findAll(folded).map { originalSpan(it.range) }.toList()

/**
 * Motif « mot entier » sur le texte replié. Dans [alternatives], « » vaut un ou plusieurs blancs,
 * « ?» zéro ou plusieurs, et chaque alternative est une expression régulière.
 */
fun words(vararg alternatives: String): Regex =
    Regex("(?<![a-z0-9])(?:" + alternatives.joinToString("|") { it.replace(" ?", "\\s*").replace(" ", "\\s+") } + ")(?![a-z0-9])")

/** Marque connue : domaines officiels et mots qui la désignent dans une adresse. */
data class BrandSpec(val name: String, val domains: List<String>, val keywords: List<String>)

/** Règle de phrase ajoutée par une mise à jour : motif sur le texte replié, poids borné. */
data class PhraseRule(val type: SignalType, val pattern: Regex, val weight: Int)

/**
 * Connaissances mises à jour sans nouvelle version de l'app (paquet signé, vérifié par le
 * module `update`). Elles s'ajoutent aux règles embarquées, sans jamais les retirer.
 */
data class IntelPack(
    val version: Int = 0,
    val blockedDomains: Set<String> = emptySet(),
    val brands: List<BrandSpec> = emptyList(),
    val phrases: List<PhraseRule> = emptyList(),
) {
    companion object {
        val Empty = IntelPack()
    }
}

/** Paquet actif, relu à chaque analyse (il peut changer pendant que l'app tourne). */
fun interface IntelSource {
    fun current(): IntelPack

    companion object {
        val None = IntelSource { IntelPack.Empty }
    }
}
