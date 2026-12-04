package top.app.market.data.remote.xiaomi

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class XiaomiApiCategoryTest {

    @Test
    fun webCategoryApkSizeConvertsDecimalKbToBytes() {
        val response = Json.parseToJsonElement(
            """
            {
              "hasNext": true,
              "data": [
                {
                  "appId": 1,
                  "packageName": "com.tencent.tmgp.sgame",
                  "displayName": "王者荣耀",
                  "publisherName": "腾讯",
                  "icon": "http://file.market.xiaomi.com/icon.png",
                  "apkSize": 1748020,
                  "ratingScore": 9.0,
                  "level1CategoryName": "游戏",
                  "level2CategoryName": "MOBA"
                },
                {
                  "appId": 2,
                  "packageName": "com.example.tool",
                  "displayName": "小工具",
                  "publisherName": "开发者",
                  "icon": "https://file.market.xiaomi.com/tool.png",
                  "apkSize": 38624,
                  "ratingScore": 8.0,
                  "level1CategoryName": "实用工具"
                }
              ]
            }
            """.trimIndent()
        ).jsonObject

        val page = parseXiaomiCategoryApps(response)

        assertTrue(page.hasMore)
        assertEquals(2, page.items.size)
        assertEquals(1_748_020_000L, page.items[0].apkSize)
        assertEquals("https://file.market.xiaomi.com/icon.png", page.items[0].icon)
        assertEquals(4.5, page.items[0].ratingScore)
        assertEquals(38_624_000L, page.items[1].apkSize)
    }

    @Test
    fun nonPositiveApkSizeClampsToZero() {
        val response = Json.parseToJsonElement(
            """
            {
              "hasNext": false,
              "data": [
                {"appId": 1, "packageName": "com.example.zero", "apkSize": 0},
                {"appId": 2, "packageName": "com.example.neg", "apkSize": -50}
              ]
            }
            """.trimIndent()
        ).jsonObject

        val page = parseXiaomiCategoryApps(response)

        assertFalse(page.hasMore)
        assertEquals(listOf(0L, 0L), page.items.map { it.apkSize })
    }
}
