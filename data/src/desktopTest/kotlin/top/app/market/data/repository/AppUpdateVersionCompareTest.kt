package top.app.market.data.repository

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateVersionCompareTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun testIsNewerVersion() {
        // 遠端更新
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.1.0", "1.0.9"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.2.0", "v1.1.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("v1.2.0", "v1.1.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.2.3.4", "1.2.3"))

        // 相同版本
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0", "1.0.0"))

        // 本地更新 (例如本地開發版)
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0.0", "1.0.1"))
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0.0", "2.0.0"))
    }

    @Test
    fun parseLatestReleaseReturnsApkAssetAndMirrorUrlForNewerVersion() {
        val payload = """
            {
              "tag_name": "v2.4.2",
              "html_url": "https://github.com/HSSkyBoy/AppMarket/releases/tag/v2.4.2",
              "body": "Release notes",
              "assets": [
                {
                  "name": "AppMarket-2.4.2.msi",
                  "browser_download_url": "https://github.com/HSSkyBoy/AppMarket/releases/download/v2.4.2/AppMarket-2.4.2.msi"
                },
                {
                  "name": "AppMarket-v2.4.2.284.apk",
                  "browser_download_url": "https://github.com/HSSkyBoy/AppMarket/releases/download/v2.4.2/AppMarket-v2.4.2.284.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateRepositoryImpl.parseLatestRelease(payload, "2.4.1", json)

        assertNotNull(release)
        assertEquals("2.4.2", release.versionName)
        assertEquals("Release notes", release.releaseNotes)
        assertEquals(
            "https://github.com/HSSkyBoy/AppMarket/releases/download/v2.4.2/AppMarket-v2.4.2.284.apk",
            release.downloadUrl,
        )
        assertEquals(
            "https://gh-proxy.com/https://github.com/HSSkyBoy/AppMarket/releases/download/v2.4.2/AppMarket-v2.4.2.284.apk",
            release.mirrorDownloadUrl,
        )
        assertEquals("https://github.com/HSSkyBoy/AppMarket/releases/tag/v2.4.2", release.htmlUrl)
    }

    @Test
    fun parseLatestReleaseReturnsNullWhenAlreadyLatest() {
        val payload = """
            {
              "tag_name": "v2.4.2",
              "html_url": "https://github.com/HSSkyBoy/AppMarket/releases/tag/v2.4.2",
              "body": null,
              "assets": []
            }
        """.trimIndent()

        assertNull(AppUpdateRepositoryImpl.parseLatestRelease(payload, "2.4.2", json))
    }

    @Test
    fun parseLatestReleaseFallsBackToHtmlUrlWhenNoApkAssetOrNullFields() {
        val payload = """
            {
              "tag_name": "v2.5.0",
              "html_url": "https://github.com/HSSkyBoy/AppMarket/releases/tag/v2.5.0",
              "body": null,
              "assets": null
            }
        """.trimIndent()

        val release = AppUpdateRepositoryImpl.parseLatestRelease(payload, "2.4.2", json)

        assertNotNull(release)
        assertEquals("2.5.0", release.versionName)
        assertEquals("", release.releaseNotes)
        assertEquals("https://github.com/HSSkyBoy/AppMarket/releases/tag/v2.5.0", release.downloadUrl)
        assertEquals(
            "https://gh-proxy.com/https://github.com/HSSkyBoy/AppMarket/releases/tag/v2.5.0",
            release.mirrorDownloadUrl,
        )
    }
}
