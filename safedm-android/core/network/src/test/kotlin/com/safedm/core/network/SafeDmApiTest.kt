package com.safedm.core.network

import com.safedm.core.network.api.SafeDmApi
import com.safedm.core.network.dto.FingerprintReportDto
import com.safedm.core.network.dto.LoginRequestDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Verrouille les noms de champs JSON échangés avec le backend. */
class SafeDmApiTest {
    private val server = MockWebServer()
    private lateinit var api: SafeDmApi

    @Before fun setUp() {
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true; explicitNulls = false }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SafeDmApi::class.java)
    }

    @After fun tearDown() = server.close()

    @Test fun `connexion`() = runTest {
        server.enqueue(MockResponse.Builder().body("""{"access_token":"jwt","token_type":"bearer","user":{"id":3,"username":"ama","is_admin":false,"created_at":"2026-01-01T00:00:00","updated_at":"2026-01-01T00:00:00"}}""").build())
        val res = api.login(LoginRequestDto("ama", "secret"))
        assertEquals("jwt", res.accessToken)
        assertEquals("ama", res.user.username)
        val req = server.takeRequest()
        assertEquals("/api/v1/auth/login", req.url.encodedPath)
        assertEquals("""{"username":"ama","password":"secret"}""", req.body?.utf8())
    }

    @Test fun `seuls les signalements portent le jeton du compte`() {
        val base = server.url("/api/v1/")
        listOf("reports/fingerprint", "reports/fingerprint/envelope", "reports/12").forEach { assertTrue(it, needsAccount(base.resolve(it)!!)) }
        listOf("links/check", "files/check", "intel/latest", "bulletins", "threats/trends", "auth/login").forEach { assertTrue(it, !needsAccount(base.resolve(it)!!)) }
    }

    @Test fun `empreinte sans champ nul`() = runTest {
        server.enqueue(MockResponse.Builder().code(201).body("""{"report":{"id":12,"threat_id":7,"user_id":3,"source":"NOTIFICATION","status":"ACTIVE","created_at":"2026-01-01T00:00:00"},"threat_id":7,"created_threat":true,"content_stored":false}""").build())
        assertEquals(12, api.reportFingerprint(FingerprintReportDto("43672ef9b9ededd9", "NOTIFICATION", "HIGH")).report.id)
        val body = server.takeRequest().body!!.utf8()
        assertTrue(body.contains("\"similarity_hash\":\"43672ef9b9ededd9\""))
        assertTrue(!body.contains("observed_at"))
    }
}
