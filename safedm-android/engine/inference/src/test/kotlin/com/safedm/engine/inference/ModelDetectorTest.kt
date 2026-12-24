package com.safedm.engine.inference

import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.PreparedText
import com.safedm.engine.api.SignalType
import com.safedm.core.model.MessageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelDetectorTest {
    private fun input(text: String) = PreparedInput(AnalysisInput(text, MessageSource.SMS), PreparedText(text, text.lowercase(), IntArray(text.length) { it }, emptyList(), false))
    private val long = "Cher client, votre compte sera bloqué dans deux heures, confirmez vos informations."

    private fun detector(p: Float?, threshold: Float = 0.8f) = ModelDetector { TextModel({ p }, threshold) }

    @Test fun `sans modele le detecteur se tait`() {
        assertTrue(ModelDetector { null }.detect(input(long)).isEmpty())
    }

    @Test fun `sous le seuil aucun indice`() {
        assertTrue(detector(0.79f).detect(input(long)).isEmpty())
    }

    @Test fun `au dessus du seuil un indice faible dont le poids reste borne`() {
        val low = detector(0.8f).detect(input(long)).single()
        val high = detector(1.0f).detect(input(long)).single()
        assertEquals(SignalType.SCAM_MODEL, low.type)
        assertEquals(15, low.weight)
        assertEquals(25, high.weight)
    }

    @Test fun `une erreur du modele est ignoree`() {
        assertTrue(ModelDetector { TextModel({ error("boom") }, 0.5f) }.detect(input(long)).isEmpty())
    }

    @Test fun `un texte trop court n est pas note`() {
        assertTrue(detector(0.99f).detect(input("ok merci")).isEmpty())
    }
}
