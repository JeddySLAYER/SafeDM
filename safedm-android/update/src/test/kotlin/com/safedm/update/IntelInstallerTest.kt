package com.safedm.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Paquets signés par le code Python du serveur (clé de test jetable) : la compatibilité est réelle. */
class IntelInstallerTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun res(name: String) = javaClass.getResource("/intel/$name")!!.readBytes()
    private val publicKey = res("public_key.txt").decodeToString()

    private fun manifest(version: Int): IntelManifest {
        val o = Json.parseToJsonElement(res("manifest-$version.json").decodeToString()).jsonObject
        return IntelManifest(
            o["schema"]!!.jsonPrimitive.int, o["version"]!!.jsonPrimitive.int, o["size"]!!.jsonPrimitive.long,
            o["sha256"]!!.jsonPrimitive.content, o["signature"]!!.jsonPrimitive.content, o["min_app_version"]!!.jsonPrimitive.int,
        )
    }

    private fun installer(dir: File = tmp.root, key: String? = publicKey, app: Long = 20000) = IntelInstaller(dir, key, app)

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            fail("le paquet aurait dû être refusé")
        } catch (_: IntelRejected) {
        }
    }

    @Test fun `paquet signé par le serveur accepté puis rechargé`() {
        val loaded = installer().install(manifest(1), res("bundle-1.json"))
        assertEquals(1, loaded.pack.version)
        assertTrue("flooz-bonus-tg.com" in loaded.pack.blockedDomains)
        assertTrue(loaded.pack.brands.any { it.name == "CNSS Togo" })
        assertEquals(3, loaded.pack.phrases.size)
        assertEquals(6, loaded.bundle.quiz.size)
        assertEquals(1, installer().load()!!.pack.version)
    }

    @Test fun `un octet modifié est refusé et l'actif ne change pas`() {
        val i = installer()
        i.install(manifest(1), res("bundle-1.json"))
        val tampered = res("bundle-2.json").also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
        assertRejected { i.install(manifest(2), tampered) }
        assertEquals(1, i.load()!!.pack.version)
    }

    @Test fun `signature d'une autre clé refusée`() {
        val other = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEf8yBLMVEPKCz4LWTKmXzNdD7Tdjz1rjVb6R0dYbCyG8pYkd1Ad0eZvOFpeEdhhh7J6bVQ1sB9VULLPJUpQ0Tfg=="
        assertRejected { installer(key = other).install(manifest(1), res("bundle-1.json")) }
    }

    @Test fun `pas de retour à une version plus ancienne, même signée`() {
        val i = installer()
        i.install(manifest(2), res("bundle-2.json"))
        assertRejected { i.install(manifest(1), res("bundle-1.json")) }
        assertEquals(2, i.highestVersion())
    }

    @Test fun `manifeste qui ment sur la version refusé`() {
        assertRejected { installer().install(manifest(2).copy(sha256 = manifest(1).sha256, size = manifest(1).size, signature = manifest(1).signature), res("bundle-1.json")) }
    }

    @Test fun `actif abîmé sur le disque, retour au précédent`() {
        val i = installer()
        i.install(manifest(1), res("bundle-1.json"))
        i.install(manifest(2), res("bundle-2.json"))
        File(tmp.root, "active.json").writeText("{abîmé")
        val loaded = i.load()!!
        assertEquals(1, loaded.pack.version)
        assertTrue(loaded.rolledBack)
    }

    @Test fun `sans clé publique rien n est installé ni chargé`() {
        assertRejected { installer(key = null).install(manifest(1), res("bundle-1.json")) }
        assertNull(installer(key = null).load())
    }

    @Test fun `règle trop large refusée même signée`() {
        val bundle = IntelBundle(schema = 1, version = 3, phrases = listOf(IntelBundle.PhraseJson("URGENCY", "demain", 10)))
        assertRejected { IntelValidation.toPack(bundle) }
        val blocked = IntelBundle(schema = 1, version = 3, blockedDomains = listOf("www.google.com"))
        assertRejected { IntelValidation.toPack(blocked) }
    }
}
