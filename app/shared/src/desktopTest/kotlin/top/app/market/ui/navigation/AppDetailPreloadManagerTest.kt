package top.app.market.ui.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppSubCategory
import top.app.market.domain.model.market.CategoryOption
import top.app.market.domain.model.market.GameRanking
import top.app.market.domain.model.market.GameSubCategory
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.model.preference.FDroidMirror
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.model.today.TodayArticle
import top.app.market.domain.model.today.TodayFeedPage
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.domain.model.update.ManualUpdateRequest
import top.app.market.domain.model.update.ManualUpdateResult
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppDetailPreloadManagerTest {

    @Test
    fun rememberAndPeekPreviewSupportsFallbackAndEviction() = runTest {
        val manager = AppDetailPreloadManager(
            sources = FakePreloadSources(),
            prefs = FakePreloadPreferences(),
            scope = this,
        )

        repeat(26) { index ->
            manager.rememberPreview(sampleApp(appId = (index + 1).toLong(), packageName = "com.example.app$index"))
        }

        // First 2 entries should have been evicted (cap = 24), later entries present by exact or package fallback
        assertNull(manager.peekPreview(AppSource.XIAOMI, "com.example.app0", 1L))
        assertNull(manager.peekPreview(AppSource.XIAOMI, "com.example.app1", 2L))
        val exact = manager.peekPreview(AppSource.XIAOMI, "com.example.app25", 26L)
        val packageFallback = manager.peekPreview(AppSource.XIAOMI, "com.example.app25", 0L)
        assertNotNull(exact)
        assertEquals(exact, packageFallback)
    }

    @Test
    fun getPrefetchedExpiresAfterTtl() = runTest {
        var nowMs = 1_000_000L
        val manager = AppDetailPreloadManager(
            sources = FakePreloadSources(),
            prefs = FakePreloadPreferences(),
            scope = this,
            nowMs = { nowMs },
        )
        val detail = sampleDetail(appId = 100L, packageName = "com.example.cached")

        manager.putDetail(detail)
        assertEquals(detail, manager.getPrefetched(AppSource.XIAOMI, "com.example.cached", 100L))

        nowMs += 3 * 60 * 1000L
        assertEquals(detail, manager.getPrefetched(AppSource.XIAOMI, "com.example.cached", 100L))

        nowMs += 1L
        assertNull(manager.getPrefetched(AppSource.XIAOMI, "com.example.cached", 100L))
    }

    @Test
    fun prefetchVisibleRespectsPreferenceCapabilityAndBatchLimit() = runTest {
        val sources = FakePreloadSources()
        val prefs = FakePreloadPreferences(prefetchEnabled = false)
        val manager = AppDetailPreloadManager(
            sources = sources,
            prefs = prefs,
            scope = this,
        )

        val playApp = sampleApp(
            appId = 1L,
            packageName = "com.example.play",
            source = AppSource.GOOGLE_PLAY,
        )
        val xiaomiApps = (1..8).map {
            sampleApp(appId = it.toLong() + 10L, packageName = "com.example.mi$it", source = AppSource.XIAOMI)
        }

        // Disabled preference skips all prefetching
        manager.prefetchVisible(listOf(playApp) + xiaomiApps)
        advanceUntilIdle()
        assertTrue(sources.requestedPackages.isEmpty())

        // Enabled preference skips Google Play and caps batch to 6 visible items
        prefs.prefetchAppDetails.value = true
        manager.prefetchVisible(listOf(playApp) + xiaomiApps)
        advanceUntilIdle()

        assertEquals(6, sources.requestedPackages.size)
        assertTrue("com.example.play" !in sources.requestedPackages)
        assertNotNull(manager.getPrefetched(AppSource.XIAOMI, "com.example.mi1", 11L))
        assertNull(manager.getPrefetched(AppSource.XIAOMI, "com.example.mi7", 17L))
    }

    private class FakePreloadSources : MarketSourceRepository {
        val requestedPackages = mutableListOf<String>()

        override suspend fun appDetail(
            source: AppSource,
            appId: Long,
            packageName: String,
            externalQuery: String?,
        ): AppDetail {
            requestedPackages += packageName
            return sampleDetail(appId, packageName, source)
        }

        override suspend fun search(source: AppSource, keyword: String, page: Int): SearchPage = error("Not used")
        override suspend fun categoryApps(
            source: AppSource,
            category: AppCategory,
            subCategory: AppSubCategory,
            ranking: GameRanking,
            gameSubCategory: GameSubCategory,
            optionId: String?,
            page: Int,
        ): SearchPage = error("Not used")
        override suspend fun categoryOptions(source: AppSource, category: AppCategory): List<CategoryOption> = emptyList()
        override suspend fun appComments(source: AppSource, app: MarketAppInfo): AppComments = error("Not used")
        override suspend fun sameDeveloperApps(source: AppSource, app: MarketAppInfo): List<MarketAppInfo> = emptyList()
        override suspend fun downloadMeta(source: AppSource, app: MarketAppInfo, keyword: String): DownloadMeta = error("Not used")
        override suspend fun downloadUpdateMeta(source: AppSource, app: MarketAppInfo): DownloadMeta = error("Not used")
        override suspend fun loadReconciledCachedUpdates(): List<MarketAppInfo> = emptyList()
        override fun checkUpdatesFlow(source: AppSource): Flow<List<MarketAppInfo>> = emptyFlow()
        override suspend fun checkManualUpdate(source: AppSource, request: ManualUpdateRequest): ManualUpdateResult = error("Not used")
        override suspend fun goldMiFeed(source: AppSource, page: Int, pageSize: Int): TodayFeedPage = error("Not used")
        override suspend fun todayArticle(source: AppSource, rId: String): TodayArticle = error("Not used")
    }

    private class FakePreloadPreferences(
        prefetchEnabled: Boolean = true,
    ) : UpdatePreferencesRepository {
        override val initialized = MutableStateFlow(true)
        override val showSystemUpdates = MutableStateFlow(true)
        override val removeSearchAds = MutableStateFlow(false)
        override val filterQuickGames = MutableStateFlow(false)
        override val filterReservationApps = MutableStateFlow(false)
        override val showAppComments = MutableStateFlow(false)
        override val showSameDeveloper = MutableStateFlow(false)
        override val showPromotions = MutableStateFlow(false)
        override val detectClipboardLinks = MutableStateFlow(true)
        override val prefetchAppDetails = MutableStateFlow(prefetchEnabled)
        override val stripAppNameSubtitle = MutableStateFlow(false)
        override val homePage = MutableStateFlow(HomePage.TODAY)
        override val searchSources = MutableStateFlow(setOf(AppSource.XIAOMI))
        override val todaySource = MutableStateFlow(AppSource.XIAOMI)
        override val categorySource = MutableStateFlow(AppSource.XIAOMI)
        override val updateSource = MutableStateFlow(AppSource.XIAOMI)
        override val fdroidMirror = MutableStateFlow(FDroidMirror.Default)
        override val permanentIgnores: StateFlow<List<IgnoredUpdate>> = MutableStateFlow(emptyList())
        override val onceIgnores: StateFlow<List<IgnoredUpdate>> = MutableStateFlow(emptyList())

        override suspend fun setFDroidMirror(value: FDroidMirror) = Unit
        override suspend fun setShowSystemUpdates(value: Boolean) = Unit
        override suspend fun setRemoveSearchAds(value: Boolean) = Unit
        override suspend fun setFilterQuickGames(value: Boolean) = Unit
        override suspend fun setFilterReservationApps(value: Boolean) = Unit
        override suspend fun setShowAppComments(value: Boolean) = Unit
        override suspend fun setShowSameDeveloper(value: Boolean) = Unit
        override suspend fun setDetectClipboardLinks(value: Boolean) = Unit
        override suspend fun setPrefetchAppDetails(value: Boolean) {
            prefetchAppDetails.value = value
        }
        override suspend fun lastClipboardLink(): String = ""
        override suspend fun setLastClipboardLink(value: String) = Unit
        override suspend fun setShowPromotions(value: Boolean) = Unit
        override suspend fun setStripAppNameSubtitle(value: Boolean) = Unit
        override suspend fun setHomePage(value: HomePage) = Unit
        override suspend fun setSearchSources(value: Set<AppSource>) = Unit
        override suspend fun setCategorySource(value: AppSource) = Unit
        override suspend fun setTodaySource(value: AppSource) = Unit
        override suspend fun setUpdateSource(value: AppSource) = Unit
        override fun isIgnored(app: MarketAppInfo): Boolean = false
        override suspend fun ignoreOnce(app: MarketAppInfo) = Unit
        override suspend fun ignorePermanently(app: MarketAppInfo) = Unit
        override suspend fun removePermanent(packageName: String) = Unit
        override suspend fun removeOnce(packageName: String) = Unit
        override suspend fun currentRemoveSearchAds(): Boolean = false
        override suspend fun currentFilterQuickGames(): Boolean = false
        override suspend fun currentFilterReservationApps(): Boolean = false
        override suspend fun loadCachedUpdates(): List<MarketAppInfo> = emptyList()
        override suspend fun saveCachedUpdates(updates: List<MarketAppInfo>) = Unit
    }

    companion object {
        private fun sampleApp(
            appId: Long,
            packageName: String,
            source: AppSource = AppSource.XIAOMI,
        ) = MarketAppInfo(
            appId = appId,
            packageName = packageName,
            displayName = "App $appId",
            publisherName = "Dev",
            versionName = "1.0",
            versionCode = 1L,
            icon = "",
            apkSize = 1024L,
            ratingScore = 4.5,
            source = source,
        )

        private fun sampleDetail(
            appId: Long,
            packageName: String,
            source: AppSource = AppSource.XIAOMI,
        ) = AppDetail(
            app = sampleApp(appId, packageName, source),
            brief = "Brief",
            introduction = "Intro",
            changeLog = "",
            category = "Tools",
            ageClassification = "",
            downloadCount = 100L,
            registrationNum = "",
            privacyUrl = "",
            screenshots = emptyList(),
            comments = emptyList(),
            sameDeveloperApps = emptyList(),
        )
    }
}
