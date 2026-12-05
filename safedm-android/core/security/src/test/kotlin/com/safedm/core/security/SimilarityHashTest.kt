package com.safedm.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Valeurs calculées par une réimplémentation Python indépendante : garantit la parité avec l'app RN. */
class SimilarityHashTest {
    @Test fun `parité avec l'algorithme RN`() {
        assertEquals(
            "43672ef9b9ededd9",
            SimilarityHash.compute("Cher client, votre compte Flooz sera bloqué dans 2h. Confirmez votre code secret ici : https://flooz-secure.verif-tg.com"),
        )
        assertEquals("bd79ed9777fdfb5f", SimilarityHash.compute("Félicitations ! Vous avez gagné 500 000 FCFA"))
        assertEquals("15ec841b43b1b42c", SimilarityHash.compute("bonjour"))
    }

    @Test fun `texte vide`() = assertEquals("0000000000000000", SimilarityHash.compute("   "))

    @Test fun `le lien exact ne change pas l'empreinte`() {
        assertEquals(
            SimilarityHash.compute("Réclamez votre gain ici https://a.example/x"),
            SimilarityHash.compute("Réclamez votre gain ici https://b.example/y"),
        )
        assertNotEquals(SimilarityHash.compute("Réclamez votre gain ici"), SimilarityHash.compute("Votre colis arrive demain"))
    }
}
