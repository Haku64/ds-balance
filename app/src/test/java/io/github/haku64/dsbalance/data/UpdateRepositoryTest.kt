package io.github.haku64.dsbalance.data

import io.github.haku64.dsbalance.data.remote.GitHubAssetDto
import io.github.haku64.dsbalance.data.repository.UpdateRepository
import io.github.haku64.dsbalance.domain.model.UpdateCheckResult
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class UpdateRepositoryTest {

    private class Fixture(currentVersion: String = "1.0.0") {
        var now = 1_000_000_000L
        val api = FakeGitHubApi()
        val prefs = FakeUpdatePreferences()
        val repository = UpdateRepository(api, prefs, currentVersion) { now }
    }

    @Test
    fun newerRelease_returnsInfoWithApkAsset_andRecordsCheckTime() = runTest {
        val fixture = Fixture()

        val result = fixture.repository.checkForUpdate()

        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val info = (result as UpdateCheckResult.UpdateAvailable).info
        assertEquals("1.2.0", info.version)
        assertEquals("v1.2.0", info.tagName)
        assertEquals("DS Balance v1.2.0", info.title)
        assertEquals("https://github.com/Haku64/ds-balance/releases/download/v1.2.0/DSBalance-v1.2.0.apk", info.apkUrl)
        assertEquals(2_100_000L, info.apkSize)
        assertTrue(info.notes.contains("新增功能"))
        assertEquals(fixture.now, fixture.prefs.lastCheck.value)
    }

    @Test
    fun releaseWithoutApkAsset_leavesApkUrlNull() = runTest {
        val fixture = Fixture()
        fixture.api.handler = {
            FakeGitHubApi.sampleRelease(
                assets = listOf(
                    GitHubAssetDto(name = "source.zip", browserDownloadUrl = "https://example.com/source.zip", size = 10),
                ),
            )
        }

        val result = fixture.repository.checkForUpdate() as UpdateCheckResult.UpdateAvailable

        assertNull(result.info.apkUrl)
        assertNull(result.info.apkSize)
        assertEquals("https://github.com/Haku64/ds-balance/releases/tag/v1.2.0", result.info.releaseUrl)
    }

    @Test
    fun sameVersion_isUpToDate() = runTest {
        val fixture = Fixture(currentVersion = "1.2.0")
        val result = fixture.repository.checkForUpdate()
        assertEquals(UpdateCheckResult.UpToDate, result)
    }

    @Test
    fun draftOrPrerelease_isUpToDate() = runTest {
        val fixture = Fixture()
        fixture.api.handler = { FakeGitHubApi.sampleRelease(tagName = "v9.0.0", draft = true) }
        assertEquals(UpdateCheckResult.UpToDate, fixture.repository.checkForUpdate())

        fixture.api.handler = { FakeGitHubApi.sampleRelease(tagName = "v9.0.0", prerelease = true) }
        assertEquals(UpdateCheckResult.UpToDate, fixture.repository.checkForUpdate())
    }

    @Test
    fun networkFailure_returnsFriendlyMessage_andStillRecordsAttemptTime() = runTest {
        val fixture = Fixture()
        fixture.api.handler = { throw IOException("offline") }

        val result = fixture.repository.checkForUpdate()

        assertEquals(UpdateCheckResult.Failure("网络异常，请检查网络后重试"), result)
        assertEquals(fixture.now, fixture.prefs.lastCheck.value)
    }

    @Test
    fun httpErrors_areMappedToFriendlyMessages() = runTest {
        val fixture = Fixture()
        fixture.api.handler = { throw httpError(404) }
        assertEquals(UpdateCheckResult.Failure("暂未找到可用的发布版本"), fixture.repository.checkForUpdate())

        fixture.api.handler = { throw httpError(429) }
        assertEquals(UpdateCheckResult.Failure("请求过于频繁，请稍后再试"), fixture.repository.checkForUpdate())

        fixture.api.handler = { throw httpError(503) }
        assertEquals(UpdateCheckResult.Failure("GitHub 服务暂时不可用，请稍后再试"), fixture.repository.checkForUpdate())
    }

    @Test
    fun shouldAutoCheck_respectsIntervalAndToggle() = runTest {
        val fixture = Fixture()
        // 从未检查过 → 应该检查
        assertTrue(fixture.repository.shouldAutoCheck())

        // 刚检查过 → 24 小时内不再检查
        fixture.repository.checkForUpdate()
        assertFalse(fixture.repository.shouldAutoCheck())

        // 超过 24 小时 → 再次允许
        fixture.now += UpdateRepository.AUTO_CHECK_INTERVAL_MS + 1
        assertTrue(fixture.repository.shouldAutoCheck())

        // 关闭自动检查 → 始终不允许
        fixture.repository.setAutoCheckEnabled(false)
        assertFalse(fixture.repository.shouldAutoCheck())
    }

    @Test
    fun ignoreVersion_persistsIgnoredVersion() = runTest {
        val fixture = Fixture()
        fixture.repository.ignoreVersion("1.2.0")
        assertEquals("1.2.0", fixture.prefs.ignored.value)
    }

    private fun httpError(code: Int): HttpException =
        HttpException(Response.error<Any>(code, "{}".toResponseBody("application/json".toMediaType())))
}
