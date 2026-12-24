package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.ThreatEngine
import com.safedm.engine.inference.TextModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Mesure le moteur complet (règles seules, puis règles + modèle) sur les jeux de contrôle, avant de livrer un modèle.
 * Ignoré par défaut ; `SAFEDM_EVAL_DIR` =
 * dossier de .jsonl produit par `safedm-backend/scripts/score_text_model.py`.
 */
class TextModelBenchmarkTest {
    @Serializable
    private data class Row(val message: String, val label: String, val p: Float, val thr: Float, val alert: Float = Float.MAX_VALUE)

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `règles seules contre règles et modèle`() {
        val dir = System.getenv("SAFEDM_EVAL_DIR")
        assumeTrue("SAFEDM_EVAL_DIR absent", dir != null)
        File(dir!!).listFiles { f -> f.extension == "jsonl" }!!.sorted().forEach { file ->
            val rows = file.readLines().filter { it.isNotBlank() }.map { json.decodeFromString<Row>(it) }
            if (System.getenv("SAFEDM_EVAL_ERRORS") != null) printErrors(rows)
            var p = 0f
            val withModel = EngineModule.threatEngineWith(IntelSource.None) { TextModel({ p }, rows.first().thr, rows.first().alert) }
            println("BENCH ${file.nameWithoutExtension} règles        ${summary(rows, EngineModule.threatEngine(IntelSource.None)) {}}")
            println("BENCH ${file.nameWithoutExtension} règles+modèle ${summary(rows, withModel) { p = it.p }}")
        }
    }

    /** Pour régler les règles : à lancer sur des données d'entraînement, jamais sur les jeux de contrôle. */
    private fun printErrors(rows: List<Row>) {
        val engine = EngineModule.threatEngine(IntelSource.None)
        rows.forEach { r ->
            val a = engine.analyze(AnalysisInput(r.message, MessageSource.SMS))
            val wrong = if (r.label == "malicious") a.severity < Severity.MEDIUM else a.severity != Severity.SAFE
            if (wrong) println("ERR ${r.label} ${a.severity} ${a.signals.map { "${it.type}:${it.weight}" }} | ${r.message.replace('\n', ' ')}")
        }
    }

    private fun summary(rows: List<Row>, engine: ThreatEngine, before: (Row) -> Unit): String {
        fun rate(scam: Boolean, hit: (Severity) -> Boolean): String {
            val set = rows.filter { (it.label == "malicious") == scam }
            val n = set.count { before(it); hit(engine.analyze(AnalysisInput(it.message, MessageSource.SMS)).severity) }
            return if (set.isEmpty()) "-" else "$n/${set.size} (${"%.1f".format(100.0 * n / set.size)} %)"
        }
        return "arnaques alertées ${rate(true) { it >= Severity.MEDIUM }}, au moins incertaines ${rate(true) { it != Severity.SAFE }} ; " +
            "normaux alertés ${rate(false) { it >= Severity.MEDIUM }}, au moins incertains ${rate(false) { it != Severity.SAFE }}"
    }
}
