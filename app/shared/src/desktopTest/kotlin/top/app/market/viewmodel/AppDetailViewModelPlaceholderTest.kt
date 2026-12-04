package top.app.market.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.download.DownloadTaskKey
import top.app.market.domain.model.install.DeltaFallback
import top.app.market.domain.model.install.InstallUserAction
import top.app.market.domain.model.installed.PackageChange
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
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.ImageSaveResult
import top.app.market.platform.UiPlatform
import top.app.market.ui.navigation.AppDetailPreloadManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppDetailViewModelPlaceholderTest {

    @Test
    fun prefetchedCachePopulatesImmediatelyWithoutNetworkCall() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val sources = ScriptedMarketSources { _, _, _, _ -> error("Should not fetch") }
            val prefs = StubPreferences()
            val preloadManager = AppDetailPreloadManager(sources, prefs, scope = backgroundScope)
            val fullDetail = sampleDetail(appId = 42L, packageName = "com.example.prefetched", intro = "Full Intro")
            preloadManager.putDetail(fullDetail)

            val viewModel = AppDetailViewModel(
                sources = sources,
                packages = StubPackages(),
                downloads = StubDownloads(),
                prefs = prefs,
                uiPlatform = RecordingUiPlatform(),
                preloadManager = preloadManager,
            )

            viewModel.load(appId = 42L, packageName = "com.example.prefetched", source = AppSource.XIAOMI)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.loading)
            assertFalse(state.isPlaceholder)
            assertEquals(fullDetail, state.detail)
            assertEquals(0, sources.appDetailRequests)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun rememberedPreviewShowsPlaceholderOnFrameOneThenUpgradesToFullDetail() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val gate = CompletableDeferred<AppDetail>()
            val sources = ScriptedMarketSources { _, _, _, _ -> gate.await() }
            val prefs = StubPreferences()
            val preloadManager = AppDetailPreloadManager(sources, prefs, scope = backgroundScope)
            val preview = sampleApp(appId = 77L, packageName = "com.example.preview")
            preloadManager.rememberPreview(preview)

            val viewModel = AppDetailViewModel(
                sources = sources,
                packages = StubPackages(),
                downloads = StubDownloads(),
                prefs = prefs,
                uiPlatform = RecordingUiPlatform(),
                preloadManager = preloadManager,
            )

            viewModel.load(appId = 77L, packageName = "com.example.preview", source = AppSource.XIAOMI)

            // Synchronous frame-1 state before background coroutine completes
            val initial = viewModel.uiState.value
            assertTrue(initial.isPlaceholder)
            assertTrue(initial.loading)
            assertEquals(preview, initial.detail?.app)

            val fullDetail = sampleDetail(appId = 77L, packageName = "com.example.preview", intro = "Loaded Intro")
            gate.complete(fullDetail)
            advanceUntilIdle()

            val loaded = viewModel.uiState.value
            assertFalse(loaded.isPlaceholder)
            assertFalse(loaded.loading)
            assertEquals(fullDetail, loaded.detail)
            assertEquals(fullDetail, preloadManager.getPrefetched(AppSource.XIAOMI, "com.example.preview", 77L))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun networkFailureDuringPlaceholderKeepsPreviewVisibleAndShowsToast() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val sources = ScriptedMarketSources { _, _, _, _ -> error("Network error") }
            val prefs = StubPreferences()
            val preloadManager = AppDetailPreloadManager(sources, prefs, scope = backgroundScope)
            val preview = sampleApp(appId = 88L, packageName = "com.example.offline")
            preloadManager.rememberPreview(preview)
            val uiPlatform = RecordingUiPlatform()

            val viewModel = AppDetailViewModel(
                sources = sources,
                packages = StubPackages(),
                downloads = StubDownloads(),
                prefs = prefs,
                uiPlatform = uiPlatform,
                preloadManager = preloadManager,
            )

            viewModel.load(appId = 88L, packageName = "com.example.offline", source = AppSource.XIAOMI)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.loading)
            assertTrue(state.isPlaceholder)
            assertEquals("", state.errorMessage)
            val detail = assertNotNull(state.detail)
            assertEquals(preview, detail.app)
            assertEquals(listOf("Network error"), uiPlatform.toasts)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class ScriptedMarketSources(
        private val onDetail: suspend (AppSource, Long, String, String?) -> AppDetail,
    ) : MarketSourceRepository {
        var appDetailRequests = 0
            private set

        override suspend fun appDetail(
            source: AppSource,
            appId: Long,
            packageName: String,
            externalQuery: String?,
        ): AppDetail {
            appDetailRequests++
            return onDetail(source, appId, packageName, externalQuery)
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
        override suspend fun appComments(source: AppSource, app: MarketAppInfo): AppComments = AppComments(emptyList(), 0L)
        override suspend fun sameDeveloperApps(source: AppSource, app: MarketAppInfo): List<MarketAppInfo> = emptyList()
        override suspend fun downloadMeta(source: AppSource, app: MarketAppInfo, keyword: String): DownloadMeta = error("Not used")
        override suspend fun downloadUpdateMeta(source: AppSource, app: MarketAppInfo): DownloadMeta = error("Not used")
        override suspend fun loadReconciledCachedUpdates(): List<MarketAppInfo> = emptyList()
        override fun checkUpdatesFlow(source: AppSource): Flow<List<MarketAppInfo>> = emptyFlow()
        override suspend fun checkManualUpdate(source: AppSource, request: ManualUpdateRequest): ManualUpdateResult = error("Not used")
        override suspend fun goldMiFeed(source: AppSource, page: Int, pageSize: Int): TodayFeedPage = error("Not used")
        override suspend fun todayArticle(source: AppSource, rId: String): TodayArticle = error("Not used")
    }

    private class StubPackages : PackageRepository {
        override val selfPackageName = "top.app.market.test"
        override val changes: SharedFlow<PackageChange> = MutableSharedFlow()
        override suspend fun installedVersionCodes(packageNames: Collection<String>): Map<String, Long> = emptyMap()
        override suspend fun installedVersionName(packageName: String): String? = null
        override suspend fun freshInstalledVersionCode(packageName: String): Long? = null
        override fun openApp(packageName: String): Boolean = false
        override fun openLink(link: String): Boolean = false
    }

    private class StubDownloads : DownloadRepository {
        override val states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
        override val taskStates = MutableStateFlow<Map<DownloadTaskKey, DownloadState>>(emptyMap())
        override val installedPackages = MutableSharedFlow<String>()
        override val deltaFallbacks = MutableSharedFlow<DeltaFallback>()
        override val pendingUserAction = MutableStateFlow<InstallUserAction?>(null)
        override fun start(meta: DownloadMeta, installAfterDownload: Boolean) = Unit
        override fun install(packageName: String) = Unit
        override fun cancel(packageName: String) = Unit
        override fun cancel(packageName: String, versionCode: Long) = Unit
        override fun clear(packageName: String) = Unit
        override fun consumePendingUserAction() = Unit
    }

    private class RecordingUiPlatform : UiPlatform {
        val toasts = mutableListOf<String>()
        override val packageInstallationSupported: Boolean = false
        override fun showToast(message: String) {
            toasts += message
        }
        override fun openAppSettings(): Boolean = false
        override fun openUnknownSourcesSettings(): Boolean = false
        override fun requestInstalledAppsPermission(onResult: (Boolean) -> Unit): Boolean = false
        override fun requestPostNotificationsPermission(onResult: () -> Unit): Boolean = false
        override suspend fun saveImageToPictures(url: String, fileName: String): ImageSaveResult = ImageSaveResult.Unsupported
    }

    private class StubPreferences : UpdatePreferencesRepository {
        override val initialized = MutableStateFlow(true)
        override val showSystemUpdates = MutableStateFlow(true)
        override val removeSearchAds = MutableStateFlow(false)
        override val filterQuickGames = MutableStateFlow(false)
        override val filterReservationApps = MutableStateFlow(false)
        override val showAppComments = MutableStateFlow(false)
        override val showSameDeveloper = MutableStateFlow(false)
        override val showPromotions = MutableStateFlow(false)
        override val detectClipboardLinks = MutableStateFlow(true)
        override val prefetchAppDetails = MutableStateFlow(true)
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
        override suspend fun setPrefetchAppDetails(value: Boolean) = Unit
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
        )

        private fun sampleDetail(
            appId: Long,
            packageName: String,
            intro: String = "",
        ) = AppDetail(
            app = sampleApp(appId, packageName),
            brief = "Brief",
            introduction = intro,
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
