package top.app.market.data.remote.coolapk

import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.ScreenshotOrientation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CoolApkParserTest {

    @Test
    fun parsesSearchListAndRespectsDownloadBlockFlag() {
        val payload = """
            {
              "data": [
                {
                  "entityType": "apk",
                  "id": "12345",
                  "apkname": "com.example.allowed",
                  "title": "Allowed App",
                  "developername": "Dev Studio",
                  "apkversionname": "2.1.0",
                  "apkversioncode": "210",
                  "logo": "http://cdn.coolapk.com/logo1.png",
                  "apklength": "10485760",
                  "score": "8.6",
                  "changelog": "  Fixed crash  ",
                  "catName": "Tools",
                  "downnum": "50000",
                  "is_download_app": 1
                },
                {
                  "entityType": "apk",
                  "id": "67890",
                  "apkname": "com.example.blocked",
                  "title": "Blocked App",
                  "developername": "Other Dev",
                  "apkversionname": "1.0.0",
                  "apkversioncode": 100,
                  "logo": "https://cdn.coolapk.com/logo2.png",
                  "apklength": 2048000,
                  "score": 4.2,
                  "is_download_app": 0
                },
                {
                  "entityType": "feed",
                  "id": "999",
                  "title": "Non-APK Entry"
                }
              ]
            }
        """.trimIndent()

        val items = parseCoolApkList(payload)
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals(12345L, first.appId)
        assertEquals("com.example.allowed", first.packageName)
        assertEquals("Allowed App", first.displayName)
        assertEquals("Dev Studio", first.publisherName)
        assertEquals("2.1.0", first.versionName)
        assertEquals(210L, first.versionCode)
        assertEquals("https://cdn.coolapk.com/logo1.png", first.icon)
        assertEquals(10485760L, first.apkSize)
        assertEquals(4.3, first.ratingScore, 0.001)
        assertEquals("Fixed crash", first.changeLog)
        assertEquals(AppSource.COOLAPK, first.source)
        assertEquals("", first.downloadBlockReason)

        val second = items[1]
        assertEquals(4.2, second.ratingScore, 0.001)
        assertTrue(second.downloadBlockReason.isNotBlank())
    }

    @Test
    fun parsesDetailWithScreenshotsAndMetadata() {
        val payload = """
            {
              "data": {
                "entityType": "apk",
                "id": "54321",
                "apkname": "com.example.sample",
                "title": "Sample App",
                "shorttitle": "Brief intro",
                "introduce": "Full detailed intro",
                "developername": "Cool Dev",
                "apkversionname": "3.0.1",
                "apkversioncode": 301,
                "logo": "https://cdn.coolapk.com/icon.png",
                "apklength": 5242880,
                "score": 9.4,
                "changelog": "Added dark theme",
                "lastupdate": 1700000123,
                "commentnum": 420,
                "apkmd5": "ABCDEF123456",
                "is_download_app": 1,
                "screenList": [
                  "http://cdn.coolapk.com/shot1.jpg@1080x2400",
                  "https://cdn.coolapk.com/shot2.jpg@1920x1080"
                ]
              }
            }
        """.trimIndent()

        val detail = parseCoolApkDetail(payload)
        assertTrue(detail.downloadable)
        assertEquals("Brief intro", detail.brief)
        assertEquals("Full detailed intro", detail.introduction)
        assertEquals("Added dark theme", detail.changeLog)
        assertEquals(1700000123000L, detail.updateTimeMillis)
        assertEquals(420L, detail.commentCount)
        assertEquals("abcdef123456", detail.apkMd5)
        assertEquals(4.7, detail.info.ratingScore, 0.001)
        assertEquals(2, detail.screenshots.size)
        assertEquals("https://cdn.coolapk.com/shot1.jpg@1080x2400", detail.screenshots[0].url)
        assertEquals(ScreenshotOrientation.PORTRAIT, detail.screenshots[0].orientation)
        assertEquals(ScreenshotOrientation.LANDSCAPE, detail.screenshots[1].orientation)
    }

    @Test
    fun throwsMarketExceptionOnNegativeStatus() {
        val errorPayload = """{"status": -99, "message": "Request invalid"}"""
        val err = assertFailsWith<MarketException> { parseCoolApkList(errorPayload) }
        assertEquals("Request invalid", err.message)
        assertEquals("Request invalid", extractCoolApkErrorMessage(errorPayload))
        assertFalse(parseCoolApkDetail("""{"data":{"apkname":"com.a","is_download_app":0}}""").downloadable)
    }
}
