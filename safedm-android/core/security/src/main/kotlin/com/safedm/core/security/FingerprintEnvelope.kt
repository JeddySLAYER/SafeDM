package com.safedm.core.security

import java.security.KeyFactory
import java.security.SecureRandom
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import kotlin.io.encoding.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/** Enveloppe envoyée à `POST /reports/fingerprint/envelope` (champs en base64 standard). */
data class Envelope(val encryptedKey: String, val nonce: String, val ciphertext: String)

/**
 * Chiffrement hybride du signalement, même format que `fingerprintEnvelope.js` et que le
 * déchiffrement serveur (`app/services/fingerprint_envelope.py`) :
 * clé AES-256-GCM aléatoire (nonce 12 octets, AAD « SafeDM-Fingerprint-v1 »), elle-même chiffrée
 * en RSA-OAEP SHA-256 avec MGF1 **SHA-256** (le défaut Java serait MGF1 SHA-1 : incompatible).
 */
object FingerprintEnvelope {
    private val Aad = "SafeDM-Fingerprint-v1".toByteArray(Charsets.UTF_8)
    private val Oaep = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT)
    private val random = SecureRandom()

    /** [publicKeySpkiBase64] : clé publique RSA du serveur, au format SPKI DER en base64. */
    fun encrypt(payloadJson: String, publicKeySpkiBase64: String): Envelope {
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(publicKeySpkiBase64.trim())))
        val aesKey = KeyGenerator.getInstance("AES").apply { init(256, random) }.generateKey()
        val nonce = ByteArray(12).also(random::nextBytes)

        val aes = Cipher.getInstance("AES/GCM/NoPadding")
        aes.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(128, nonce))
        aes.updateAAD(Aad)
        val ciphertext = aes.doFinal(payloadJson.toByteArray(Charsets.UTF_8))

        val rsa = Cipher.getInstance("RSA/ECB/OAEPPadding")
        rsa.init(Cipher.ENCRYPT_MODE, publicKey, Oaep)
        val encryptedKey = rsa.doFinal(aesKey.encoded)

        // Base64 de Kotlin : java.util.Base64 n'existe qu'à partir d'Android 8 (API 26).
        return Envelope(Base64.encode(encryptedKey), Base64.encode(nonce), Base64.encode(ciphertext))
    }
}
