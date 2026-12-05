package com.safedm.core.data.repository

import com.safedm.core.datastore.PreferencesDataSource
import com.safedm.core.domain.AuthRepository
import com.safedm.core.domain.AuthResult
import com.safedm.core.network.NetworkConfig
import com.safedm.core.network.api.FirebaseAuthApi
import com.safedm.core.network.api.SafeDmApi
import com.safedm.core.network.dto.AuthResponseDto
import com.safedm.core.network.dto.FirebaseLoginRequestDto
import com.safedm.core.network.dto.FirebasePasswordSignInDto
import com.safedm.core.network.dto.LoginRequestDto
import com.safedm.core.security.SecretStore
import javax.inject.Inject
import javax.inject.Singleton

/** Jeton chiffré (Keystore) dans [SecretStore] ; seul le nom affiché va dans les préférences. */
@Singleton
internal class DefaultAuthRepository @Inject constructor(
    private val api: SafeDmApi,
    private val firebase: FirebaseAuthApi,
    private val secrets: SecretStore,
    private val prefs: PreferencesDataSource,
) : AuthRepository {
    override val emailSignInAvailable: Boolean get() = NetworkConfig.firebaseApiKey != null

    override suspend fun signIn(identifier: String, password: String): AuthResult {
        val id = identifier.trim()
        val firebaseKey = NetworkConfig.firebaseApiKey
        return if ('@' in id && firebaseKey != null) {
            when (val token = call { firebase.signInWithPassword(firebaseKey, FirebasePasswordSignInDto(id, password)).idToken }) {
                is Call.Ok -> complete(call { api.loginFirebase(FirebaseLoginRequestDto(token.value)) }, displayName = id)
                is Call.Http -> if (token.code == 400) AuthResult.InvalidCredentials else AuthResult.ServerError
                Call.Offline -> AuthResult.Offline
                Call.Broken -> AuthResult.ServerError
            }
        } else {
            complete(call { api.login(LoginRequestDto(id, password)) })
        }
    }

    override suspend fun register(username: String, password: String): AuthResult =
        complete(call { api.register(LoginRequestDto(username.trim(), password)) })

    override suspend fun signOut() {
        secrets.put(SecretStore.ACCESS_TOKEN, null)
        prefs.setAccountName(null)
    }

    private suspend fun complete(result: Call<AuthResponseDto>, displayName: String? = null): AuthResult = when (result) {
        is Call.Ok -> {
            secrets.put(SecretStore.ACCESS_TOKEN, result.value.accessToken)
            prefs.setAccountName(displayName ?: result.value.user.username)
            AuthResult.Success
        }
        is Call.Http -> when (result.code) {
            401 -> AuthResult.InvalidCredentials
            409 -> AuthResult.NameTaken
            422 -> AuthResult.InvalidName
            429 -> AuthResult.RateLimited
            else -> AuthResult.ServerError
        }
        Call.Offline -> AuthResult.Offline
        Call.Broken -> AuthResult.ServerError
    }
}
