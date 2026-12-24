package com.safedm.engine.inference

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Le téléphone doit découper le texte comme l'entraînement (Python). `tokenizer_golden.json` est produit par
 * `safedm-backend/app/ml/text_tokenizer.py` : un seul entier de différence fausserait toutes les prédictions.
 */
class TextTokenizerParityTest {
    @Serializable
    private data class Case(val text: String, val ids: List<Int>)

    @Test fun `les entiers sont identiques a ceux de l entrainement`() {
        val cases = Json.decodeFromString<List<Case>>(javaClass.getResource("/tokenizer_golden.json")!!.readText())
        assertEquals(true, cases.size >= 20)
        cases.forEach { assertArrayEquals("« ${it.text} »", it.ids.toIntArray(), TextTokenizer.tokenize(it.text)) }
    }

    @Test fun `valeurs de reference de FNV-1a`() {
        assertEquals(0x811C9DC5L, TextTokenizer.fnv1a32(ByteArray(0)))
        assertEquals(0xE40C292CL, TextTokenizer.fnv1a32("a".toByteArray()))
        assertEquals(0xBF9CF968L, TextTokenizer.fnv1a32("foobar".toByteArray()))
    }
}
