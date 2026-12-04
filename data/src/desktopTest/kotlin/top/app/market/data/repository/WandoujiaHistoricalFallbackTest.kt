package top.app.market.data.repository

import kotlinx.coroutines.runBlocking
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WandoujiaHistoricalFallbackTest {

    @Test
    fun keepsExistingPositiveAppIdWithoutSearching() = runBlocking {
        var searched = false
        val resolved = resolveWandoujiaHistoryAppId(281291L, "tv.danmaku.bili") {
            searched = true
            SearchPage(emptyList(), hasMore = false)
        }

        assertEquals(281291L, resolved)
        assertEquals(false, searched)
    }

    @Test
    fun resolvesMatchingPackageIgnoreCaseWhenAppIdMissing() = runBlocking {
        val resolved = resolveWandoujiaHistoryAppId(0L, "Com.Example.App") { query ->
            assertEquals("Com.Example.App", query)
            SearchPage(
                items = listOf(
                    app(111L, "com.other.app"),
                    app(999L, "com.example.app"),
                ),
                hasMore = false,
            )
        }

        assertEquals(999L, resolved)
    }

    @Test
    fun throwsWhenPackageIsUnlistedOnWandoujia() = runBlocking {
        val error = assertFailsWith<MarketException> {
            resolveWandoujiaHistoryAppId(0L, "com.example.unlisted") {
                SearchPage(items = listOf(app(111L, "com.other.app")), hasMore = false)
            }
        }

        assertEquals("豌豆荚未收录该应用", error.message)
    }

    private fun app(id: Long, packageName: String) = MarketAppInfo(
        appId = id,
        packageName = packageName,
        displayName = packageName,
        publisherName = "Dev",
        versionName = "1.0",
        versionCode = 1L,
        icon = "",
        apkSize = 1024L,
        ratingScore = 4.5,
        source = AppSource.WANDOUJIA,
    )
}
