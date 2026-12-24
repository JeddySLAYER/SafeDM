package com.safedm.core.network.api

import com.safedm.core.network.dto.FirebasePasswordSignInDto
import com.safedm.core.network.dto.FirebaseSignInResponseDto
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Connexion e-mail Firebase par l'API REST Identity Toolkit : pas de SDK ni de services Google,
 * donc identique dans les saveurs Play et APK direct.
 */
interface FirebaseAuthApi {
    @POST("v1/accounts:signInWithPassword")
    suspend fun signInWithPassword(@Query("key") apiKey: String, @Body body: FirebasePasswordSignInDto): FirebaseSignInResponseDto
}
