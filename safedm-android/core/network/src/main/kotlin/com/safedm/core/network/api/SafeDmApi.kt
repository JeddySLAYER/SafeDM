package com.safedm.core.network.api

import com.safedm.core.network.dto.AuthResponseDto
import com.safedm.core.network.dto.FingerprintEnvelopeDto
import com.safedm.core.network.dto.FingerprintReportDto
import com.safedm.core.network.dto.FirebaseLoginRequestDto
import com.safedm.core.network.dto.LegalDocumentDto
import com.safedm.core.network.dto.LoginRequestDto
import com.safedm.core.network.dto.ReportCreatedDto
import com.safedm.core.network.dto.ReportResponseDto
import com.safedm.core.network.dto.BulletinDto
import com.safedm.core.network.dto.CommunityTrendsDto
import com.safedm.core.network.dto.IntelManifestDto
import com.safedm.core.network.dto.FileCheckDto
import com.safedm.core.network.dto.FileCheckRequestDto
import com.safedm.core.network.dto.LinkCheckDto
import com.safedm.core.network.dto.LinkCheckRequestDto
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Path
import retrofit2.http.GET
import retrofit2.http.POST

/** API SafeDM v1. Les chemins sont relatifs à `API_BASE_URL` (qui finit par `/api/v1/`). */
interface SafeDmApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @POST("auth/register")
    suspend fun register(@Body body: LoginRequestDto): AuthResponseDto

    @POST("auth/firebase")
    suspend fun loginFirebase(@Body body: FirebaseLoginRequestDto): AuthResponseDto

    /** Empreinte en clair (aucun contenu) : utilisée quand la clé publique n'est pas configurée. */
    @POST("reports/fingerprint")
    suspend fun reportFingerprint(@Body body: FingerprintReportDto): ReportCreatedDto

    @POST("reports/fingerprint/envelope")
    suspend fun reportFingerprintEnvelope(@Body body: FingerprintEnvelopeDto): ReportCreatedDto

    @DELETE("reports/{id}")
    suspend fun withdrawReport(@Path("id") id: Int): ReportResponseDto

    @GET("legal/documents")
    suspend fun legalDocuments(): List<LegalDocumentDto>

    /** Mises à jour de détection : publiques, sans jeton ni donnée de l'utilisateur. */
    @GET("intel/latest")
    suspend fun intelManifest(): IntelManifestDto

    /** Octets exacts du paquet : la signature porte sur eux, ils ne doivent pas être relus avant vérification. */
    @GET("intel/bundles/{version}")
    suspend fun intelBundle(@Path("version") version: Int): ResponseBody

    /** Actualités publiées et en cours (50 au plus). Public : aucun jeton n'est utile. */
    @GET("bulletins")
    suspend fun bulletins(): List<BulletinDto>

    /** Vérification d'un lien par plusieurs sources et lecture de la page. Public ; seul le lien est envoyé. */
    @POST("links/check")
    suspend fun checkLink(@Body body: LinkCheckRequestDto): LinkCheckDto

    /** Recherche de l'empreinte d'un fichier. Seule l'empreinte est envoyée, jamais le fichier. */
    @POST("files/check")
    suspend fun checkFile(@Body body: FileCheckRequestDto): FileCheckDto

    /** Tendances agrégées des signalements, par famille d'arnaque. Public. */
    @GET("threats/trends")
    suspend fun communityTrends(): CommunityTrendsDto
}
