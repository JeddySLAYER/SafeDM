package com.safedm.engine.inference

import java.text.Normalizer
import java.util.Locale

/**
 * Découpage du texte pour le petit modèle : n-grammes de caractères (3 à 5) hachés dans 16 384 cases.
 * Doit rester identique, au bit près, à `safedm-backend/app/ml/text_tokenizer.py` (qui entraîne le modèle) :
 * le test de parité compare les entiers produits ici à ceux de `golden.json`. Toute modification change
 * [VERSION] des deux côtés, et un modèle d'une autre version n'est pas chargé.
 */
object TextTokenizer {
    const val VERSION = 1
    const val BUCKETS = 16_384
    const val MAX_NGRAMS = 512
    private val Sizes = intArrayOf(3, 4, 5)
    private val Spaces = java.util.regex.Pattern.compile("\\s+", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS)

    fun normalize(text: String): String {
        val lowered = Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        val digits = StringBuilder(lowered.length)
        lowered.codePoints().forEach { cp -> digits.appendCodePoint(if (Character.isDigit(cp)) '0'.code else cp) }
        return Spaces.matcher(digits).replaceAll(" ").trim()
    }

    fun fnv1a32(bytes: ByteArray): Long {
        var h = 0x811C9DC5L
        for (b in bytes) {
            h = h xor (b.toLong() and 0xFF)
            h = (h * 0x01000193L) and 0xFFFFFFFFL
        }
        return h
    }

    fun tokenize(text: String): IntArray {
        val points = " ${normalize(text)} ".codePoints().toArray()
        val ids = IntArray(MAX_NGRAMS)
        var count = 0
        for (n in Sizes) {
            for (i in 0..points.size - n) {
                val gram = String(points, i, n).toByteArray(Charsets.UTF_8)
                ids[count++] = 1 + (fnv1a32(gram) % (BUCKETS - 1)).toInt()
                if (count >= MAX_NGRAMS) return ids
            }
        }
        return ids // le reste est déjà à 0 : remplissage
    }
}
