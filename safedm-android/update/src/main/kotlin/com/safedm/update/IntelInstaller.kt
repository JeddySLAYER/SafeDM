package com.safedm.update

import com.safedm.engine.api.IntelPack
import java.io.File
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import kotlin.io.encoding.Base64

/** Index publié par le serveur : il n'est pas digne de confiance, seul le paquet signé l'est. */
data class IntelManifest(val schema: Int, val version: Int, val size: Long, val sha256: String, val signature: String, val minAppVersion: Int)

/** Paquet installé, relu et revérifié. */
internal data class LoadedIntel(val bundle: IntelBundle, val pack: IntelPack, val installedAt: Long, val rolledBack: Boolean)

/**
 * Vérifie, installe et recharge les paquets de détection, dans le stockage privé de l'app :
 * `active.json` + `active.sig`, `previous.*` pour revenir en arrière, `highest` contre le retour
 * à une version plus ancienne (même signée). Tout est vérifié avant d'être lu, à l'installation
 * comme à chaque démarrage.
 */
internal class IntelInstaller(
    private val dir: File,
    private val publicKeySpki: String?,
    private val appVersion: Long,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val enabled: Boolean get() = publicKeySpki != null

    fun highestVersion(): Int = runCatching { File(dir, "highest").readText().trim().toInt() }.getOrDefault(0)

    fun isNewer(manifest: IntelManifest) = manifest.version > highestVersion()

    /** Installe le paquet, ou lève [IntelRejected] sans rien changer à l'actif. */
    fun install(manifest: IntelManifest, bytes: ByteArray): LoadedIntel {
        val key = publicKeySpki ?: throw IntelRejected("mises à jour désactivées dans ce build")
        if (manifest.schema != IntelBundle.SCHEMA) throw IntelRejected("schéma inconnu")
        if (bytes.size.toLong() != manifest.size || bytes.size > MAX_BYTES) throw IntelRejected("taille inattendue")
        if (sha256(bytes) != manifest.sha256.lowercase()) throw IntelRejected("empreinte SHA-256 différente")
        if (!verify(bytes, manifest.signature, key)) throw IntelRejected("signature invalide")
        val bundle = runCatching { IntelBundle.parse(bytes) }.getOrElse { throw IntelRejected("paquet illisible") }
        if (bundle.version != manifest.version) throw IntelRejected("version du paquet différente du manifeste")
        if (bundle.version <= highestVersion()) throw IntelRejected("version ${bundle.version} déjà dépassée")
        if (bundle.minAppVersion > appVersion) throw IntelRejected("demande une version plus récente de l'app")
        val pack = IntelValidation.toPack(bundle)

        // Écrire à côté, puis basculer : un arrêt brutal laisse soit l'ancien, soit le nouveau.
        dir.mkdirs()
        write("pending.json", bytes)
        write("pending.sig", manifest.signature.toByteArray())
        if (file("active.json").exists()) {
            file("active.json").renameTo(file("previous.json"))
            file("active.sig").renameTo(file("previous.sig"))
        }
        file("pending.json").renameTo(file("active.json"))
        file("pending.sig").renameTo(file("active.sig"))
        write("highest", bundle.version.toString().toByteArray())
        return LoadedIntel(bundle, pack, file("active.json").lastModified().takeIf { it > 0 } ?: clock(), rolledBack = false)
    }

    /** Paquet actif revérifié ; s'il est abîmé, retour au précédent (et l'actif est retiré). */
    fun load(): LoadedIntel? {
        val key = publicKeySpki ?: return null
        loadSlot("active", key)?.let { return it }
        val previous = loadSlot("previous", key) ?: return null
        file("active.json").delete()
        file("active.sig").delete()
        file("previous.json").renameTo(file("active.json"))
        file("previous.sig").renameTo(file("active.sig"))
        return previous.copy(rolledBack = true)
    }

    private fun loadSlot(name: String, key: String): LoadedIntel? = runCatching {
        val bytes = file("$name.json").readBytes()
        val signature = file("$name.sig").readText()
        if (!verify(bytes, signature, key)) return null
        val bundle = IntelBundle.parse(bytes)
        LoadedIntel(bundle, IntelValidation.toPack(bundle), file("$name.json").lastModified(), rolledBack = false)
    }.getOrNull()

    private fun file(name: String) = File(dir, name)

    private fun write(name: String, data: ByteArray) {
        val tmp = File(dir, "$name.tmp")
        tmp.outputStream().use { it.write(data); it.fd.sync() }
        if (!tmp.renameTo(file(name))) throw IntelRejected("écriture impossible")
    }

    companion object {
        const val MAX_BYTES = 2 * 1024 * 1024

        fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        /** ECDSA P-256 / SHA-256, signature DER (format de `cryptography` côté Python). */
        fun verify(bytes: ByteArray, signatureB64: String, publicKeySpkiB64: String): Boolean = runCatching {
            val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.decode(publicKeySpkiB64.trim())))
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(key)
                update(bytes)
                verify(Base64.decode(signatureB64.trim()))
            }
        }.getOrDefault(false)
    }
}
