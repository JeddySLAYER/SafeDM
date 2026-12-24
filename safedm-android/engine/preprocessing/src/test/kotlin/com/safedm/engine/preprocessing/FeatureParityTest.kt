package com.safedm.engine.preprocessing

import com.safedm.engine.preprocessing.features.FeatureExtraction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Parité bit à bit avec le backend : les vecteurs dorés viennent de
 * safedm-backend/tests/fixtures/feature_vectors.json (copie à resynchroniser si le contrat change).
 */
class FeatureParityTest {
    @Test fun `les 50 caractéristiques sont identiques à Python`() {
        val json = Json.parseToJsonElement(javaClass.getResource("/feature_vectors.json")!!.readText()).jsonObject
        assertEquals(FeatureExtraction.FEATURE_NAMES, json["feature_names"]!!.jsonArray.map { it.jsonPrimitive.content })
        val cases = json["cases"]!!.jsonArray.map { it.jsonObject }
        val failures = cases.mapNotNull { case ->
            val expected = case["features"]!!.jsonArray.map { it.jsonPrimitive.int }
            val actual = FeatureExtraction.extract(text(case), knownBadUrl = case["known_bad_url"]?.jsonPrimitive?.booleanOrNull).toList()
            if (actual == expected) null else "${case["name"]!!.jsonPrimitive.content}: attendu $expected, obtenu $actual"
        }
        assertEquals(failures.joinToString("\n"), 0, failures.size)
        assertEquals(21, cases.size)
    }

    private fun text(case: JsonObject): String =
        case["text"]?.jsonPrimitive?.content ?: case["text_repeat"]!!.jsonObject.let {
            it["unit"]!!.jsonPrimitive.content.repeat(it["count"]!!.jsonPrimitive.int)
        }
}
