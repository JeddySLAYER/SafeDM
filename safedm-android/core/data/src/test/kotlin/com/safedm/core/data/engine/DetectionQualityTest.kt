package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.ThreatAssessment
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mesure la qualité de détection sur `detection_corpus.tsv` (messages rédigés à la main, pas des messages réels).
 * Une ligne sur deux sert à régler les règles (« réglage ») ; l'autre (« contrôle ») dit si le réglage se généralise :
 * ne pas ajuster une règle pour une ligne de contrôle précise, sinon ce chiffre ne veut plus rien dire.
 *
 * « Alerté » = gravité Moyenne ou plus, le seuil à partir duquel l'app envoie une notification.
 */
class DetectionQualityTest {
    private data class Case(val scam: Boolean, val source: MessageSource, val text: String)

    private data class Rates(val scams: Int, val alerted: Int, val missed: Int, val legit: Int, val falseAlerts: Int, val doubts: Int) {
        val recall get() = alerted.toDouble() / scams
        val falseAlertRate get() = falseAlerts.toDouble() / legit
    }

    private val engine = EngineModule.threatEngine(IntelSource.None)

    private val cases = javaClass.getResource("/detection_corpus.tsv")!!.readText().lines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { line -> line.split('\t').let { (label, source, text) -> Case(label == "scam", MessageSource.valueOf(source), text) } }

    private fun half(tuning: Boolean) = cases.groupBy { it.scam }.values.flatMap { same -> same.filterIndexed { i, _ -> (i % 2 == 0) == tuning } }

    private fun analyze(c: Case) = engine.analyze(AnalysisInput(c.text, c.source))

    private fun rates(set: List<Case>): Rates {
        val (scams, legit) = set.map { it to analyze(it).severity }.partition { it.first.scam }
        return Rates(
            scams.size, scams.count { it.second >= Severity.MEDIUM }, scams.count { it.second == Severity.SAFE },
            legit.size, legit.count { it.second >= Severity.MEDIUM }, legit.count { it.second == Severity.UNCERTAIN },
        )
    }

    private fun describe(c: Case, a: ThreatAssessment) =
        "${if (c.scam) "ARNAQUE" else "normal "} ${a.severity} ${a.riskScore} ${a.signals.map { "${it.type}:${it.weight}" }} | ${c.text}"

    @Test
    fun `réglage et contrôle`() {
        val tuning = rates(half(tuning = true))
        val control = rates(half(tuning = false))
        println("QUALITE réglage  : $tuning rappel=${"%.0f".format(tuning.recall * 100)} % fausses alertes=${"%.0f".format(tuning.falseAlertRate * 100)} %")
        println("QUALITE contrôle : $control rappel=${"%.0f".format(control.recall * 100)} % fausses alertes=${"%.0f".format(control.falseAlertRate * 100)} %")
        half(tuning = true).forEach { c ->
            val a = analyze(c)
            // Pour régler : lancer avec -i et lire les lignes ERREUR.
            if (if (c.scam) a.severity < Severity.MEDIUM else a.severity != Severity.SAFE) println("ERREUR ${describe(c, a)}")
        }
        // Planchers : à remonter quand la détection progresse, jamais à baisser sans raison écrite.
        assertTrue("$tuning", tuning.recall >= 0.9 && tuning.falseAlertRate <= 0.03)
        assertTrue("$control", control.recall >= 0.5 && control.falseAlertRate <= 0.03)
    }
}
