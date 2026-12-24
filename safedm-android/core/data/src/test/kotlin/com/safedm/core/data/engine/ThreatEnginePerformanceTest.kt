package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.core.model.MessageSource
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.IntelSource
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Garde-fou de performance (étape 10) : chaque notification est analysée sur le téléphone, souvent
 * un modèle d'entrée de gamme. Objectif sur appareil : médiane < 500 ms. Sur la JVM de test, bien
 * plus rapide, on exige 20 ms : une régression d'un ordre de grandeur se verra ici avant le téléphone.
 */
class ThreatEnginePerformanceTest {
    private val engine = EngineModule.threatEngine(IntelSource.None)

    private val messages = listOf(
        "Cher client, votre compte Flooz sera bloqué dans 2h. Confirmez votre code secret ici : flooz-secure.verif-tg.com",
        "Félicitations ! Vous avez gagné 500 000 FCFA. Réclamez avant ce soir : bit.ly/gain-tg",
        "Maman c'est moi, j'ai changé de numéro. Envoie-moi 20 000 F par Flooz c'est urgent",
        "Vous avez reçu 25 000 FCFA de 90 12 34 56. Nouveau solde : 31 450 FCFA. Réf. 8F2K91.",
        "On se retrouve à 18h devant le marché ? Apporte les papiers stp",
        // Long message : le pire cas réaliste (un e-mail transféré, une chaîne WhatsApp).
        "Bonjour à tous, ".repeat(200) + "cliquez sur https://exemple-promo.tg/gagner pour recevoir votre lot",
    )

    @Test
    fun `analyse rapide, médiane et pire cas`() {
        repeat(30) { messages.forEach { engine.analyze(AnalysisInput(it, MessageSource.WHATSAPP)) } } // chauffe de la JVM
        val times = (1..50).flatMap {
            messages.map { text ->
                val start = System.nanoTime()
                engine.analyze(AnalysisInput(text, MessageSource.WHATSAPP))
                (System.nanoTime() - start) / 1_000_000.0
            }
        }.sorted()
        val median = times[times.size / 2]
        val p95 = times[(times.size * 95) / 100]
        println("Analyse : médiane ${"%.2f".format(median)} ms, p95 ${"%.2f".format(p95)} ms, max ${"%.2f".format(times.last())} ms")
        assertTrue("médiane $median ms", median < 20.0)
        assertTrue("p95 $p95 ms", p95 < 100.0)
    }
}
