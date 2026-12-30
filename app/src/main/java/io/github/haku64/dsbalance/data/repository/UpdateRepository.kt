package io.github.haku64.dsbalance.data.repository

import io.github.haku64.dsbalance.data.local.UpdatePreferences
import io.github.haku64.dsbalance.data.remote.GitHubApi
import io.github.haku64.dsbalance.domain.model.UpdateCheckResult
import io.github.haku64.dsbalance.domain.model.UpdateInfo
import io.github.haku64.dsbalance.domain.model.VersionComparer
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

class UpdateRepository(
    private val api: GitHubApi,
    private val preferences: UpdatePreferences,
    private val currentVersion: String,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val autoCheckEnabled: Flow<Boolean> = preferences.autoCheckEnabled
    val ignoredVersion: Flow<String?> = preferences.ignoredVersion

    /** 自动检查每天最多触发一次（无论上次成功还是失败），避免每次回到前台都请求。 */
    suspend fun shouldAutoCheck(): Boolean {
        if (!preferences.autoCheckEnabled.first()) return false
        val last = preferences.lastCheckAt.first()
        return clock() - last >= AUTO_CHECK_INTERVAL_MS
    }

    suspend fun checkForUpdate(): UpdateCheckResult {
        val release = try {
            api.getLatestRelease()
        } catch (e: Exception) {
            // 失败也记录尝试时间，避免离线时每次回到前台都重复请求
            preferences.setLastCheckAt(clock())
            return UpdateCheckResult.Failure(mapError(e))
        }
        preferences.setLastCheckAt(clock())

        if (release.draft || release.prerelease || release.tagName.isBlank()) {
            return UpdateCheckResult.UpToDate
        }
        val latestVersion = VersionComparer.normalize(release.tagName)
        if (!VersionComparer.isNewer(latestVersion, currentVersion)) {
            return UpdateCheckResult.UpToDate
        }
        val apkAsset = release.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) && asset.browserDownloadUrl.isNotBlank()
        }
        return UpdateCheckResult.UpdateAvailable(
            UpdateInfo(
                version = latestVersion,
                tagName = release.tagName,
                title = release.name.ifBlank { "v$latestVersion" },
                notes = release.body.trim(),
                releaseUrl = release.htmlUrl.ifBlank { FALLBACK_RELEASE_URL },
                apkUrl = apkAsset?.browserDownloadUrl,
                apkSize = apkAsset?.size?.takeIf { it > 0 },
                publishedAt = release.publishedAt,
            ),
        )
    }

    suspend fun ignoreVersion(version: String) {
        preferences.setIgnoredVersion(version)
    }

    suspend fun setAutoCheckEnabled(enabled: Boolean) {
        preferences.setAutoCheckEnabled(enabled)
    }

    private fun mapError(e: Throwable): String = when (e) {
        is HttpException -> when (e.code()) {
            404 -> "暂未找到可用的发布版本"
            403, 429 -> "请求过于频繁，请稍后再试"
            in 500..599 -> "GitHub 服务暂时不可用，请稍后再试"
            else -> "检查更新失败（HTTP ${e.code()}）"
        }
        is SerializationException -> "更新信息格式异常"
        is IOException -> "网络异常，请检查网络后重试"
        else -> "检查更新失败，请稍后重试"
    }

    companion object {
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
        const val FALLBACK_RELEASE_URL = "https://github.com/Haku64/ds-balance/releases/latest"
    }
}
