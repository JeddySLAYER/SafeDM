package com.safedm.core.network

import com.safedm.core.security.SecretStore
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/** Ajoute le jeton (déchiffré à la volée) aux appels vers l'API SafeDM uniquement. */
class AuthInterceptor @Inject constructor(private val secrets: SecretStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = secrets.get(SecretStore.ACCESS_TOKEN) ?: return chain.proceed(chain.request())
        return chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
    }
}
