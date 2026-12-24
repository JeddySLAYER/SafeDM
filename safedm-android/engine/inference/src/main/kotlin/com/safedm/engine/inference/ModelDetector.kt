package com.safedm.engine.inference

import com.safedm.engine.api.Detector
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.Signal
import com.safedm.engine.api.SignalType

/** Note un texte déjà découpé : probabilité (0 à 1) que ce soit une arnaque, ou null si le modèle ne peut pas répondre. */
fun interface TextScorer {
    fun score(ids: IntArray): Float?
}

/**
 * Le modèle choisi. À partir de [threshold], il donne un indice faible ; à partir de [alertThreshold] (bien plus
 * strict, presque aucun faux positif à la validation), un indice qui suffit pour alerter. Par défaut : jamais.
 */
class TextModel(val scorer: TextScorer, val threshold: Float, val alertThreshold: Float = Float.MAX_VALUE)

/**
 * Détecteur du petit modèle de texte, en plus des règles. Indice faible (poids 15 à 25) : seul, « Incertain » au plus.
 * Presque certain (poids 40) : seul, « Moyen » au plus. Il ne peut jamais effacer un piège trouvé par les règles ni déclarer « Sûr ».
 */
class ModelDetector(private val model: () -> TextModel?) : Detector {
    override fun detect(input: PreparedInput): List<Signal> {
        val m = model() ?: return emptyList()
        if (input.input.text.length < MIN_CHARS) return emptyList()
        val p = runCatching { m.scorer.score(TextTokenizer.tokenize(input.input.text)) }.getOrNull() ?: return emptyList()
        if (p < m.threshold) return emptyList()
        if (p >= m.alertThreshold) return listOf(signal(p, ALERT_WEIGHT))
        val span = (1f - m.threshold).coerceAtLeast(0.01f)
        val weight = (MIN_WEIGHT + ((p - m.threshold) / span * (MAX_WEIGHT - MIN_WEIGHT))).toInt().coerceIn(MIN_WEIGHT, MAX_WEIGHT)
        return listOf(signal(p, weight))
    }

    private fun signal(p: Float, weight: Int) = Signal(SignalType.SCAM_MODEL, weight, detail = "%.2f".format(java.util.Locale.ROOT, p))

    private companion object {
        const val MIN_CHARS = 20
        const val MIN_WEIGHT = 15
        const val MAX_WEIGHT = 25
        const val ALERT_WEIGHT = 40
    }
}
