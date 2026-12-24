package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.IntelSource
import com.safedm.engine.inference.TextModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le modèle s'ajoute aux règles : il peut alerter faiblement, jamais effacer un piège ni imposer un verdict fort. */
class TextModelIntegrationTest {
    private fun engine(p: Float) = EngineModule.threatEngineWith(IntelSource.None) { TextModel({ p }, 0.5f) }
    private fun analyze(p: Float, text: String) = engine(p).analyze(AnalysisInput(text, MessageSource.WHATSAPP))

    private val plain = "Bonjour, je vous écris au sujet de la réunion de demain, pouvez-vous confirmer votre présence ?"
    private val scam = "Cher client, votre compte Flooz sera bloqué dans 2h. Confirmez votre code secret ici : flooz-secure.verif-tg.com"

    @Test fun `le modele seul ne depasse jamais Incertain`() {
        val a = analyze(1f, plain)
        assertTrue(a.severity <= Severity.UNCERTAIN)
    }

    @Test fun `un modele presque certain alerte seul, mais jamais plus que Moyen`() {
        val sure = EngineModule.threatEngineWith(IntelSource.None) { TextModel({ 0.99f }, 0.5f, alertThreshold = 0.98f) }
        assertEquals(Severity.MEDIUM, sure.analyze(AnalysisInput(plain, MessageSource.WHATSAPP)).severity)
    }

    @Test fun `un modele confiant ne rend pas un message innocent critique`() {
        assertTrue(analyze(1f, plain).riskScore <= 25)
    }

    @Test fun `un modele rassurant n efface pas un piege des regles`() {
        assertTrue(analyze(0f, scam).severity >= Severity.HIGH)
    }

    @Test fun `un modele muet laisse le verdict des regles inchange`() {
        val without = EngineModule.threatEngine(IntelSource.None).analyze(AnalysisInput(scam, MessageSource.WHATSAPP))
        assertEquals(without.riskScore, analyze(0f, scam).riskScore)
    }
}
