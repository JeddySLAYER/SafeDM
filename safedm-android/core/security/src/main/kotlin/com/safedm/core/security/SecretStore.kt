package com.safedm.core.security

import android.content.Context
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Petits secrets chiffrés par [KeystoreCipher], rangés dans un fichier privé à l'app.
 * Le fichier est exclu des sauvegardes : la clé Keystore ne suit pas sur un autre téléphone.
 */
@Singleton
class SecretStore @Inject constructor(
    @ApplicationContext context: Context,
    private val cipher: KeystoreCipher,
) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun get(name: String): String? =
        prefs.getString(name, null)?.let { cipher.decrypt(Base64.decode(it, Base64.NO_WRAP)) }?.toString(Charsets.UTF_8)

    fun put(name: String, value: String?) {
        prefs.edit().apply {
            if (value == null) remove(name) else putString(name, Base64.encodeToString(cipher.encrypt(value.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP))
        }.apply()
    }

    /** Phrase de passe de la base : 32 octets aléatoires créés au premier lancement. */
    fun databasePassphrase(): ByteArray {
        // Le Keystore échoue parfois un instant (téléphone chargé, démarrage) : une nouvelle clé rendrait
        // l'historique illisible, on insiste donc un peu avant de conclure que l'ancienne est perdue.
        for (attempt in 0 until if (prefs.contains(DB_KEY)) DB_KEY_ATTEMPTS else 0) {
            if (attempt > 0) Thread.sleep(100)
            get(DB_KEY)?.let { return Base64.decode(it, Base64.NO_WRAP) }
        }
        val fresh = ByteArray(32).also(SecureRandom()::nextBytes)
        val stored = Base64.encodeToString(cipher.encrypt(Base64.encode(fresh, Base64.NO_WRAP)), Base64.NO_WRAP)
        // commit : la clé doit être sur le disque avant la base qu'elle chiffre.
        prefs.edit().putString(DB_KEY, stored).commit()
        return fresh
    }

    companion object {
        const val FILE = "safedm_secrets"
        const val ACCESS_TOKEN = "access_token"
        private const val DB_KEY = "database_passphrase"
        private const val DB_KEY_ATTEMPTS = 3
    }
}
