package com.safedm.engine.inference

import com.safedm.engine.api.Detector
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.Signal
import com.safedm.engine.api.SignalType

/** Note un texte déjà découpé : probabilité (0 à 1) que ce soit une arnaque, ou null si le modèle ne peut pas répondre. */
fun interface TextScorer {
    fun score(ids: IntArray): Float?
}

/** Le modèle choisi (poids et seuil) ; [scorer] null = aucun modèle utilisable, le détecteur se tait. */
class TextModel(val scorer: TextScorer, val threshold: Float)

/**
 * Détecteur du petit modèle de texte, en plus des règles. Il ne produit qu'un indice faible (poids 15 à 25) :
 * seul, il donne au plus « Incertain » ; il ne peut jamais effacer un piège trouvé par les règles ni déclarer « Sûr ».
 */
class ModelDetector(private val model: () -> TextModel?) : Detector {
    override fun detect(input: PreparedInput): List<Signal> {
        val m = model() ?: return emptyList()
        if (input.input.text.length < MIN_CHARS) return emptyList()
        val p = runCatching { m.scorer.score(TextTokenizer.tokenize(input.input.text)) }.getOrNull() ?: return emptyList()
        if (p < m.threshold) return emptyList()
        val span = (1f - m.threshold).coerceAtLeast(0.01f)
        val weight = (MIN_WEIGHT + ((p - m.threshold) / span * (MAX_WEIGHT - MIN_WEIGHT))).toInt().coerceIn(MIN_WEIGHT, MAX_WEIGHT)
        return listOf(Signal(SignalType.SCAM_MODEL, weight, detail = "%.2f".format(java.util.Locale.ROOT, p)))
    }

    private companion object {
        const val MIN_CHARS = 20
        const val MIN_WEIGHT = 15
        const val MAX_WEIGHT = 25
    }
}
