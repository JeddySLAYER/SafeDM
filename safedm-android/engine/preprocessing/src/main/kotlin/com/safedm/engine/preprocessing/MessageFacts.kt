package com.safedm.engine.preprocessing

import com.safedm.core.model.Fact
import com.safedm.core.model.FactKind
import com.safedm.engine.api.FactExtractor
import com.safedm.engine.api.PreparedText

/**
 * Ce que le message demande concrètement, cité tel qu'il est écrit : montants, numéros de
 * téléphone, codes à composer, opérateurs, liens et délais. Hors ligne, sur le texte seul.
 * Sert à l'écran de résultat (« Ce que contient le message ») et ne change pas le verdict.
 */
object MessageFacts : FactExtractor {
    private const val MAX_PER_KIND = 3

    override fun extract(text: PreparedText): List<Fact> {
        val original = text.original
        val out = mutableListOf<Fact>()
        fun add(kind: FactKind, values: Sequence<String>) {
            values.map { it.trim().trimEnd('.', ',', ';', ':') }
                .filter { it.isNotEmpty() }
                .distinctBy { it.filter(Char::isLetterOrDigit).lowercase() }
                .take(MAX_PER_KIND)
                .forEach { out += Fact(kind, it) }
        }

        val ussd = Ussd.findAll(original).map { it.value }.toList()
        add(FactKind.AMOUNT, Amount.findAll(original).map { it.value })
        // Un numéro qui fait partie d'un code USSD n'est pas un numéro à appeler.
        add(FactKind.PHONE, Phone.findAll(original).filter { m -> ussd.none { m.value.filter(Char::isDigit) in it } }.map { it.value })
        add(FactKind.USSD, ussd.asSequence())
        add(FactKind.OPERATOR, Operator.findAll(text.folded).map { OperatorNames.getValue(canonical(it.value)) })
        add(FactKind.LINK, text.urls.asSequence().map { it.raw })
        add(FactKind.DEADLINE, Deadline.findAll(text.folded).map { text.originalText(it.range) })
        return out
    }

    /** Montant avec sa devise : « 50 000 F », « 25.000 FCFA », « 10000f », « 20k ». */
    private val Amount = Regex(
        """(?<![\w*#])\d{1,3}(?:[  .,]\d{3})+\s?(?:f\s?cfa|fcfa|cfa|xof|francs?|f)(?![\p{L}\d])|(?<![\w*#])\d{3,9}\s?(?:f\s?cfa|fcfa|cfa|xof|francs?|f|k)(?![\p{L}\d])""",
        RegexOption.IGNORE_CASE,
    )

    /** Numéros d'Afrique de l'Ouest : « +228 90 12 34 56 », « 0022890123456 », « 90123456 ». */
    private val Phone = Regex("""(?<![\w*#])(?:(?:\+|00)\d{3}[\s.-]?)?(?:\d{2}[\s.-]?){3}\d{2}(?![\w#])""")

    private val Ussd = Regex("""\*\d{2,4}(?:\*[\d*#]+)*#?""")

    private val Operator = Regex(
        """(?<![a-z0-9])(?:flooz|t-?money|moov(?: africa| money)?|mixx(?: by yas)?|togocom|yas|mtn(?: mobile)?(?: money| momo)?|momo|orange money|wave|airtel money|free money|wizall|celtiis(?: cash)?)(?![a-z0-9])""",
    )

    private fun canonical(raw: String) = when {
        raw.startsWith("flooz") || raw.startsWith("moov") -> "moov"
        raw.startsWith("t") && "money" in raw -> "tmoney"
        raw.startsWith("mixx") || raw == "yas" || raw == "togocom" -> "togocom"
        raw.startsWith("mtn") || raw == "momo" -> "mtn"
        raw.startsWith("orange") -> "orange"
        raw.startsWith("wave") -> "wave"
        raw.startsWith("airtel") -> "airtel"
        raw.startsWith("free") -> "free"
        raw.startsWith("wizall") -> "wizall"
        else -> "celtiis"
    }

    private val OperatorNames = mapOf(
        "moov" to "Flooz (Moov Africa)",
        "tmoney" to "T-Money (Togocom)",
        "togocom" to "Togocom / Mixx by Yas",
        "mtn" to "MTN Mobile Money",
        "orange" to "Orange Money",
        "wave" to "Wave",
        "airtel" to "Airtel Money",
        "free" to "Free Money",
        "wizall" to "Wizall",
        "celtiis" to "Celtiis Cash",
    )

    /** Délais imposés : « dans 2h », « avant ce soir », « sous 24 heures », « aujourd'hui seulement ». */
    private val Deadline = Regex(
        """(?<![a-z0-9])(?:(?:dans|en|sous) (?:les )?\d+ ?(?:h|heures?|min|minutes?|jours?)|avant (?:ce soir|demain|minuit|la fin de la journee|\d{1,2} ?h(?:\d{2})?)|aujourd'hui (?:seulement|meme)|immediatement|sans delai)(?![a-z0-9])""",
    )
}
