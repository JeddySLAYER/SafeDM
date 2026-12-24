package com.safedm.core.network

import com.safedm.core.security.SecretStore
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Ajoute le jeton (déchiffré à la volée) aux seuls appels faits au nom du compte : les signalements.
 * Les liens et fichiers vérifiés partent sans jeton, pour ne jamais être rattachés à une personne.
 */
class AuthInterceptor @Inject constructor(private val secrets: SecretStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (!needsAccount(chain.request().url)) return chain.proceed(chain.request())
        val token = secrets.get(SecretStore.ACCESS_TOKEN) ?: return chain.proceed(chain.request())
        return chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
    }
}

internal fun needsAccount(url: HttpUrl): Boolean = "reports" in url.pathSegments
