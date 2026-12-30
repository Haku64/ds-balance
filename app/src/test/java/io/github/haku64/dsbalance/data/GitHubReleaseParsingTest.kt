package io.github.haku64.dsbalance.data

import io.github.haku64.dsbalance.data.remote.GitHubReleaseDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseParsingTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    @Test
    fun parsesLatestReleaseResponse() {
        val raw = """
            {
              "url": "https://api.github.com/repos/Haku64/ds-balance/releases/1",
              "tag_name": "v1.1.0",
              "name": "DS Balance v1.1.0",
              "body": "## 更新内容\n- 页面转场动画优化\n- 新增检测更新",
              "html_url": "https://github.com/Haku64/ds-balance/releases/tag/v1.1.0",
              "published_at": "2026-12-31T03:00:00Z",
              "draft": false,
              "prerelease": false,
              "author": { "login": "Haku64" },
              "assets": [
                {
                  "name": "DSBalance-v1.1.0.apk",
                  "browser_download_url": "https://github.com/Haku64/ds-balance/releases/download/v1.1.0/DSBalance-v1.1.0.apk",
                  "size": 2074437,
                  "content_type": "application/vnd.android.package-archive"
                }
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<GitHubReleaseDto>(raw)

        assertEquals("v1.1.0", parsed.tagName)
        assertEquals("DS Balance v1.1.0", parsed.name)
        assertTrue(parsed.body.contains("新增检测更新"))
        assertFalse(parsed.draft)
        assertFalse(parsed.prerelease)
        assertEquals(1, parsed.assets.size)
        assertEquals("DSBalance-v1.1.0.apk", parsed.assets.single().name)
        assertEquals(2074437L, parsed.assets.single().size)
    }

    @Test
    fun missingAssets_fallBackToEmptyList() {
        val parsed = json.decodeFromString<GitHubReleaseDto>("""{ "tag_name": "v1.0.0" }""")
        assertEquals("v1.0.0", parsed.tagName)
        assertTrue(parsed.assets.isEmpty())
        assertEquals("", parsed.body)
    }
}
