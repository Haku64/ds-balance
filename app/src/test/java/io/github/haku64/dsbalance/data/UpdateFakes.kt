package io.github.haku64.dsbalance.data

import io.github.haku64.dsbalance.data.local.UpdatePreferences
import io.github.haku64.dsbalance.data.remote.GitHubApi
import io.github.haku64.dsbalance.data.remote.GitHubAssetDto
import io.github.haku64.dsbalance.data.remote.GitHubReleaseDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGitHubApi : GitHubApi {
    var handler: suspend () -> GitHubReleaseDto = { sampleRelease() }
    var calls: Int = 0
        private set

    override suspend fun getLatestRelease(accept: String): GitHubReleaseDto {
        calls++
        return handler()
    }

    companion object {
        fun sampleRelease(
            tagName: String = "v1.2.0",
            name: String = "DS Balance v1.2.0",
            body: String = "### 更新内容\n- 新增功能",
            draft: Boolean = false,
            prerelease: Boolean = false,
            assets: List<GitHubAssetDto> = listOf(
                GitHubAssetDto(
                    name = "DSBalance-v1.2.0.apk",
                    browserDownloadUrl = "https://github.com/Haku64/ds-balance/releases/download/v1.2.0/DSBalance-v1.2.0.apk",
                    size = 2_100_000,
                    contentType = "application/vnd.android.package-archive",
                ),
                GitHubAssetDto(
                    name = "THIRD-PARTY-NOTICES.md",
                    browserDownloadUrl = "https://github.com/Haku64/ds-balance/releases/download/v1.2.0/THIRD-PARTY-NOTICES.md",
                    size = 30_000,
                    contentType = "text/markdown",
                ),
            ),
        ) = GitHubReleaseDto(
            tagName = tagName,
            name = name,
            body = body,
            htmlUrl = "https://github.com/Haku64/ds-balance/releases/tag/$tagName",
            publishedAt = "2026-12-31T03:00:00Z",
            draft = draft,
            prerelease = prerelease,
            assets = assets,
        )
    }
}

class FakeUpdatePreferences : UpdatePreferences {
    val autoCheck = MutableStateFlow(true)
    val lastCheck = MutableStateFlow(0L)
    val ignored = MutableStateFlow<String?>(null)

    override val autoCheckEnabled: Flow<Boolean> = autoCheck
    override val lastCheckAt: Flow<Long> = lastCheck
    override val ignoredVersion: Flow<String?> = ignored

    override suspend fun setAutoCheckEnabled(enabled: Boolean) {
        autoCheck.value = enabled
    }

    override suspend fun setLastCheckAt(time: Long) {
        lastCheck.value = time
    }

    override suspend fun setIgnoredVersion(version: String?) {
        ignored.value = version
    }
}
