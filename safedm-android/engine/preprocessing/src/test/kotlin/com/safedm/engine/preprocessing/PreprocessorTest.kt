package com.safedm.engine.preprocessing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreprocessorTest {
    @Test fun `replie accents et majuscules en gardant les positions d'origine`() {
        val p = Preprocessor.prepare("Félicitations ! Vous avez GAGNÉ")
        assertEquals("felicitations ! vous avez gagne", p.folded)
        val i = p.folded.indexOf("gagne")
        assertEquals("GAGNÉ", p.originalText(i until i + 5))
    }

    @Test fun `retire les caractères invisibles et signale le camouflage`() {
        val p = Preprocessor.prepare("co​de se‌cret")
        assertEquals("code secret", p.folded)
        assertTrue(p.obfuscated)
        assertEquals("co​de se‌cret", p.originalText(0 until p.folded.length))
    }

    @Test fun `ramène les sosies cyrilliques`() {
        val p = Preprocessor.prepare("Flооz") // deux « о » cyrilliques
        assertEquals("flooz", p.folded)
        assertTrue(p.obfuscated)
    }

    @Test fun `trouve les liens avec ou sans schéma`() {
        val urls = Preprocessor.findUrls("Allez sur bit.ly/gain-tg. Ou https://flooz-secure.verif-tg.com/login, merci")
        assertEquals(listOf("bit.ly", "flooz-secure.verif-tg.com"), urls.map { it.host })
        assertEquals("bit.ly/gain-tg", urls[0].raw)
        assertEquals("verif-tg.com", urls[1].registrableDomain)
        assertEquals("https", urls[1].explicitScheme)
    }

    @Test fun `ignore ce qui ressemble à un lien sans en être`() {
        assertTrue(Preprocessor.findUrls("Bonjour M.Koffi, fin.Merci, écrivez à moi@exemple.com").isEmpty())
        assertFalse(Preprocessor.findUrls("http://192.168.1.10/promo").isEmpty())
    }
}
