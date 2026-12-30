package io.github.haku64.dsbalance.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Header

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0,
    @SerialName("content_type") val contentType: String = "",
)

interface GitHubApi {
    @GET("repos/Haku64/ds-balance/releases/latest")
    suspend fun getLatestRelease(
        @Header("Accept") accept: String = "application/vnd.github+json",
    ): GitHubReleaseDto
}
