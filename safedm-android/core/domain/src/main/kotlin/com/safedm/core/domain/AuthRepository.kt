package com.safedm.core.domain

/** Issue d'une connexion ou d'une création de compte, traduite en message clair par l'écran. */
sealed interface AuthResult {
    data object Success : AuthResult
    data object InvalidCredentials : AuthResult
    data object NameTaken : AuthResult
    /** Identifiant refusé par le serveur (3 à 64 lettres, chiffres ou « _ »). */
    data object InvalidName : AuthResult
    data object RateLimited : AuthResult
    data object Offline : AuthResult
    data object ServerError : AuthResult
}

/**
 * Compte facultatif, utile seulement pour signaler. Deux voies (décision §11.3) :
 * un e-mail passe par Firebase (`/auth/firebase`) quand il est configuré, sinon `/auth/login`.
 */
interface AuthRepository {
    /** Vrai si la connexion par e-mail (Firebase) est disponible dans ce build. */
    val emailSignInAvailable: Boolean
    suspend fun signIn(identifier: String, password: String): AuthResult
    suspend fun register(username: String, password: String): AuthResult
    suspend fun signOut()

    /**
     * Le jeton (chiffré) fait foi : un nom de compte sans jeton lisible (clé Keystore perdue,
     * données effacées à moitié) n'affiche plus « connecté ». Appelé au démarrage.
     */
    suspend fun reconcileSession()
}
