package com.safedm.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Contrats de `/api/v1`, inchangés (schémas Pydantic de safedm-backend). Jamais exposés au domaine. */

@Serializable
data class LoginRequestDto(val username: String, val password: String)

@Serializable
data class FirebaseLoginRequestDto(@SerialName("id_token") val idToken: String)

@Serializable
data class UserDto(val id: Int, val username: String)

@Serializable
data class AuthResponseDto(@SerialName("access_token") val accessToken: String, val user: UserDto)

@Serializable
data class FingerprintReportDto(
    @SerialName("similarity_hash") val similarityHash: String,
    val source: String,
    val severity: String,
    @SerialName("observed_at") val observedAt: String? = null,
    @SerialName("application_package") val applicationPackage: String? = null,
    /** Ignoré par le serveur actuel ; conservé pour la modération quand l'API l'acceptera. */
    val category: String? = null,
)

@Serializable
data class FingerprintEnvelopeDto(
    @SerialName("encrypted_key") val encryptedKey: String,
    val nonce: String,
    val ciphertext: String,
)

@Serializable
data class ReportResponseDto(val id: Int, val status: String)

@Serializable
data class ReportCreatedDto(
    val report: ReportResponseDto,
    @SerialName("threat_id") val threatId: Int,
    @SerialName("created_threat") val createdThreat: Boolean,
)

@Serializable
data class LegalDocumentDto(val slug: String, val title: String, val body: String, val version: Int)

@Serializable
data class FirebasePasswordSignInDto(val email: String, val password: String, val returnSecureToken: Boolean = true)

@Serializable
data class FirebaseSignInResponseDto(val idToken: String)

@Serializable
data class IntelManifestDto(
    val schema: Int,
    val version: Int,
    val size: Long,
    val sha256: String,
    val signature: String,
    @SerialName("min_app_version") val minAppVersion: Int = 1,
)

@Serializable
data class BulletinDto(
    val id: Int,
    val title: String,
    val body: String,
    val level: String,
    val category: String? = null,
    val action: String? = null,
    @SerialName("source_name") val sourceName: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("published_at") val publishedAt: String,
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class CommunityTrendDto(
    val category: String,
    val reports: Int,
    @SerialName("change_percent") val changePercent: Int? = null,
)

@Serializable
data class CommunityTrendsDto(
    @SerialName("window_days") val windowDays: Int = 7,
    val trends: List<CommunityTrendDto> = emptyList(),
)

@Serializable
data class LinkCheckRequestDto(val url: String)

@Serializable
data class LinkSourceDto(val name: String, val status: String, val detail: String? = null)

@Serializable
data class LinkReasonDto(val code: String, val title: String, val detail: String)

@Serializable
data class LinkCheckDto(
    val url: String,
    @SerialName("final_url") val finalUrl: String? = null,
    val verdict: String,
    val confidence: Int = 0,
    val headline: String,
    val reasons: List<LinkReasonDto> = emptyList(),
    val sources: List<LinkSourceDto> = emptyList(),
    @SerialName("page_inspected") val pageInspected: Boolean = false,
)

@Serializable
data class FileCheckRequestDto(val sha256: String, val size: Long? = null)

@Serializable
data class FileCheckDto(
    val sha256: String,
    val verdict: String,
    val confidence: Int = 0,
    val headline: String,
    val reasons: List<LinkReasonDto> = emptyList(),
    val sources: List<LinkSourceDto> = emptyList(),
)
