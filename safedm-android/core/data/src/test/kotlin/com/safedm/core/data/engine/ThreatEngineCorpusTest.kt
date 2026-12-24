package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.core.model.FactKind
import com.safedm.core.model.MessageSource
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.BrandSpec
import com.safedm.engine.api.IntelPack
import com.safedm.engine.api.PhraseRule
import com.safedm.engine.api.SignalType
import com.safedm.engine.api.IntelSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Corpus de référence : arnaques typiques reçues au Togo et messages légitimes qui leur ressemblent.
 * Un faux positif sur un vrai SMS de banque coûte la confiance : ces cas comptent autant que les arnaques.
 */
class ThreatEngineCorpusTest {
    private val engine = EngineModule.threatEngine(IntelSource.None)

    private fun analyze(text: String, source: MessageSource = MessageSource.WHATSAPP) = engine.analyze(AnalysisInput(text, source))

    private fun assertAtLeast(min: Severity, text: String, category: ThreatCategory? = null, source: MessageSource = MessageSource.WHATSAPP) {
        val a = analyze(text, source)
        assertTrue("« $text » : ${a.severity} (${a.riskScore}, ${a.signals.map { it.type }}) < $min", a.severity >= min)
        category?.let { assertEquals("« $text »", it, a.category) }
    }

    private fun assertSafe(text: String, source: MessageSource = MessageSource.SMS) {
        val a = analyze(text, source)
        assertEquals("« $text » : ${a.riskScore}, ${a.signals.map { it.type }}", Severity.SAFE, a.severity)
    }

    @Test fun `faux Flooz avec code secret et lien imité`() {
        val text = "Cher client, votre compte Flooz sera bloqué dans 2h. Confirmez votre code secret ici : flooz-secure.verif-tg.com"
        assertAtLeast(Severity.CRITICAL, text, ThreatCategory.MOBILE_MONEY)
        val a = analyze(text)
        assertEquals("verif-tg.com", a.urlEmphasis)
        assertTrue(a.reasons.any { it.kind == ReasonKind.SECRET_CODE })
        assertTrue(a.reasons.any { it.kind == ReasonKind.LOOKALIKE_LINK && "Flooz" in it.title })
        assertTrue(a.highlights.any { "code secret" in it })
    }

    @Test fun `faux concours`() =
        assertAtLeast(Severity.HIGH, "Félicitations ! Vous avez gagné 500 000 FCFA. Réclamez avant ce soir : bit.ly/gain-tg", ThreatCategory.FAKE_CONTEST)

    @Test fun `faux proche qui demande de l'argent`() =
        assertAtLeast(Severity.HIGH, "Maman c'est moi, j'ai changé de numéro. Envoie-moi 20 000 F par Flooz c'est urgent", ThreatCategory.IMPERSONATION)

    @Test fun `changement de numéro seul reste incertain`() {
        val a = analyze("Bonjour, c'est moi, j'ai changé de numéro. Enregistre celui-ci.")
        assertEquals(Severity.UNCERTAIN, a.severity)
    }

    @Test fun `fausse offre d'emploi avec frais`() =
        assertAtLeast(Severity.HIGH, "Nous recrutons ! Travail à domicile, gagnez 15 000 F par jour en likant des vidéos. Frais d'inscription 5 000 F via Flooz", ThreatCategory.JOB_OFFER)

    @Test fun `code USSD de transfert à composer`() =
        assertAtLeast(Severity.HIGH, "Pour recevoir votre bonus, tapez *155*1*1*90000000*50000# maintenant", ThreatCategory.MOBILE_MONEY)

    @Test fun `fausse application à installer`() =
        assertAtLeast(Severity.HIGH, "Téléchargez la nouvelle application Flooz ici : http://flooz-update.com/flooz.apk", ThreatCategory.PHISHING_LINK)

    @Test fun `faux investissement`() =
        assertAtLeast(Severity.MEDIUM, "Investissez 10 000 F et doublez votre argent en 24h, bénéfice garanti", ThreatCategory.INVESTMENT)

    @Test fun `faux support WhatsApp`() =
        assertAtLeast(Severity.HIGH, "Service client WhatsApp : votre compte sera suspendu. Vérifiez votre compte ici : whatsapp-verify.xyz", ThreatCategory.PHISHING_LINK)

    @Test fun `faute de frappe sur la marque`() =
        assertAtLeast(Severity.MEDIUM, "Votre colis est bloqué, connectez-vous sur https://jumla-livraison.com pour payer les frais de livraison")

    @Test fun `texte camouflé`() =
        assertAtLeast(Severity.HIGH, "Envoyez-moi le co​de se​cret reçu par SMS pour débloquer votre compte Flооz")

    @Test fun `vrai code WhatsApp`() = assertSafe("Votre code WhatsApp : 123-456. Ne le partagez avec personne.")

    @Test fun `vrai code de banque dans une autre application`() =
        assertSafe("Ecobank : votre code OTP est 482913. Ne le communiquez à personne.", MessageSource.OTHER)

    @Test fun `vrai reçu Flooz`() = assertSafe("Vous avez reçu 5000 FCFA de 90123456. Nouveau solde : 12500 FCFA. Ref : 0012345")

    @Test fun `vrai SMS de code de connexion`() =
        assertSafe("G-482913 est votre code de validation Google. Personne de chez Google ne vous le demandera.")

    @Test fun `conversation ordinaire`() = assertSafe("Salut, on se voit demain à 18h au marché ? Apporte le code du portail stp", MessageSource.WHATSAPP)

    @Test fun `lien officiel`() = assertSafe("Regarde cette vidéo https://www.youtube.com/watch?v=abc123", MessageSource.WHATSAPP)

    @Test fun `promotion opérateur légitime`() =
        assertSafe("Togocom : profitez du forfait 1 Go à 500 F valable 7 jours. Composez *909#.")

    @Test fun `la consigne de discrétion n'excuse pas une demande de code`() {
        assertAtLeast(Severity.MEDIUM, "Renvoyez-moi le code reçu par SMS svp, et ne le partagez avec personne d'autre")
        assertAtLeast(Severity.MEDIUM, "Donne-moi le code. Ne le communique pas, ne le partagez à personne")
    }

    @Test fun `demander un code reçu par SMS suffit pour alerter`() {
        for (m in listOf("Donne moi le code 482913 que tu as recu par SMS stp", "Envoie-moi le code que tu viens de recevoir", "Donnez-moi le code à 6 chiffres reçu par SMS")) {
            assertTrue(m, analyze(m).severity >= Severity.MEDIUM)
            assertTrue(m, engine.analyze(AnalysisInput(m, MessageSource.OTHER)).severity >= Severity.MEDIUM)
        }
        for (m in listOf("Donne-moi le code du portail stp", "Envoie-moi le code du cours de maths")) {
            assertTrue(m, analyze(m).severity < Severity.MEDIUM)
        }
    }

    @Test fun `vrai code à saisir et à garder pour soi`() {
        assertSafe("Saisissez le code 482913 pour confirmer votre inscription. Ne le partagez avec personne.")
        assertSafe("Votre code de retrait est 5521. Entrez ce code au guichet. Ne le communiquez à personne.")
    }

    @Test fun `argent à envoyer vers un numéro personnel`() =
        assertAtLeast(Severity.MEDIUM, "Envoyez votre participation de 5 000 F au 90 11 22 33 par Flooz")

    @Test fun `sites dont le nom ressemble par hasard à une marque`() {
        listOf("https://www.republicoftogo.com/societe", "https://www.pineapple.com/", "https://julia.com/recettes", "https://lorangerie.fr/")
            .forEach { assertSafe("Regarde $it", MessageSource.WHATSAPP) }
    }

    @Test fun `lettres stylisées, reconnues et citées sans caractère coupé`() {
        val a = analyze("𝑻𝒓𝒂𝒗𝒂𝒊𝒍 𝒂̀ 𝒅𝒐𝒎𝒊𝒄𝒊𝒍𝒆, gagnez 25 000 F par jour, inscrivez-vous vite 🎁")
        assertTrue("${a.severity} ${a.signals}", a.severity >= Severity.MEDIUM)
        assertTrue(a.highlights.isNotEmpty())
        a.highlights.forEach { h -> assertTrue(h, !h.last().isHighSurrogate() && !h.first().isLowSurrogate()) }
    }

    @Test fun `texte vide ou ponctuation`() = assertSafe("!!! ???")

    @Test fun `informations pratiques extraites`() {
        val a = analyze("Maman c'est moi, mon nouveau numéro est +228 90 12 34 56. Envoie 25 000 F par Flooz avant ce soir, ou tape *155*1*1*91234567*25000#")
        val facts = a.facts.groupBy({ it.kind }, { it.value })
        assertEquals(listOf("25 000 F"), facts[FactKind.AMOUNT])
        assertEquals(listOf("+228 90 12 34 56"), facts[FactKind.PHONE])
        assertEquals(listOf("*155*1*1*91234567*25000#"), facts[FactKind.USSD])
        assertEquals(listOf("Flooz (Moov Africa)"), facts[FactKind.OPERATOR])
        assertEquals(listOf("avant ce soir"), facts[FactKind.DEADLINE])
    }

    @Test fun `reçu légitime garde ses informations sans alerte`() {
        val a = analyze("Vous avez reçu 5000 FCFA de 90123456. Nouveau solde : 12500 FCFA.", MessageSource.SMS)
        assertEquals(Severity.SAFE, a.severity)
        assertEquals(listOf("5000 FCFA", "12500 FCFA"), a.facts.filter { it.kind == FactKind.AMOUNT }.map { it.value })
        assertEquals(listOf("90123456"), a.facts.filter { it.kind == FactKind.PHONE }.map { it.value })
    }

    @Test fun `un paquet de détection ajoute ses domaines et ses règles`() {
        val pack = IntelPack(
            version = 7,
            blockedDomains = setOf("cadeau-tg.net"),
            brands = listOf(BrandSpec("CNSS Togo", listOf("cnss.tg"), listOf("cnss"))),
            phrases = listOf(PhraseRule(SignalType.PRIZE, Regex("promo anniversaire"), 15)),
        )
        val updated = EngineModule.threatEngine { pack }
        val blocked = updated.analyze(AnalysisInput("Regarde ça https://cadeau-tg.net/photo", MessageSource.WHATSAPP))
        assertTrue(blocked.signals.any { it.type == SignalType.KNOWN_BAD_LINK })
        assertAtLeastWith(updated, Severity.HIGH, "Regarde ça https://cadeau-tg.net/photo")
        // Sans le paquet, le même lien n'a rien de connu.
        assertTrue(analyze("Regarde ça https://cadeau-tg.net/photo").signals.none { it.type == SignalType.KNOWN_BAD_LINK })
        val brand = updated.analyze(AnalysisInput("Payez vos cotisations sur cnss-paiement.com", MessageSource.SMS))
        assertTrue(brand.signals.any { it.type == SignalType.BRAND_IN_LINK && "CNSS" in it.detail.orEmpty() })
        // Le vrai site de la marque reste sûr.
        assertEquals(Severity.SAFE, updated.analyze(AnalysisInput("Votre relevé : https://www.cnss.tg/releve", MessageSource.SMS)).severity)
    }

    private fun assertAtLeastWith(engine: com.safedm.engine.api.ThreatEngine, min: Severity, text: String) {
        val a = engine.analyze(AnalysisInput(text, MessageSource.WHATSAPP))
        assertTrue("« $text » : ${a.severity} (${a.riskScore}, ${a.signals.map { it.type }})", a.severity >= min)
    }
}
