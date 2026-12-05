package com.safedm.core.network.di

import com.safedm.core.network.AuthInterceptor
import com.safedm.core.network.BuildConfig
import com.safedm.core.network.NetworkConfig
import com.safedm.core.network.api.FirebaseAuthApi
import com.safedm.core.network.api.SafeDmApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun okHttp(auth: AuthInterceptor): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(auth)
        .apply {
            // En debug seulement, et sans les corps : ni jeton ni contenu dans les journaux.
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC; redactHeader("Authorization") })
            }
        }
        .build()

    @Provides
    @Singleton
    fun safeDmApi(client: OkHttpClient): SafeDmApi = Retrofit.Builder()
        .baseUrl(NetworkConfig.apiBaseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SafeDmApi::class.java)

    /** Client séparé : le jeton SafeDM ne doit jamais partir chez Google. */
    @Provides
    @Singleton
    fun firebaseAuthApi(): FirebaseAuthApi = Retrofit.Builder()
        .baseUrl("https://identitytoolkit.googleapis.com/")
        .client(OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).build())
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(FirebaseAuthApi::class.java)
}
