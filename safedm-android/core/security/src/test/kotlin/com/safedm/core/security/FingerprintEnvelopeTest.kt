package com.safedm.core.security

import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.spec.MGF1ParameterSpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

/** Déchiffre comme le serveur (OAEP SHA-256 / MGF1 SHA-256, AES-GCM + AAD) pour verrouiller le format. */
class FingerprintEnvelopeTest {
    @Test fun `le serveur peut relire l'enveloppe`() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val payload = """{"similarity_hash":"43672ef9b9ededd9","source":"NOTIFICATION"}"""
        val envelope = FingerprintEnvelope.encrypt(payload, Base64.getEncoder().encodeToString(pair.public.encoded))

        val dec = Base64.getDecoder()
        val rsa = Cipher.getInstance("RSA/ECB/OAEPPadding")
        rsa.init(Cipher.DECRYPT_MODE, pair.private, OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT))
        val key = rsa.doFinal(dec.decode(envelope.encryptedKey))
        val nonce = dec.decode(envelope.nonce)
        assertEquals(32, key.size)
        assertEquals(12, nonce.size)

        val aes = Cipher.getInstance("AES/GCM/NoPadding")
        aes.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        aes.updateAAD("SafeDM-Fingerprint-v1".toByteArray())
        assertEquals(payload, String(aes.doFinal(dec.decode(envelope.ciphertext))))
    }
}
