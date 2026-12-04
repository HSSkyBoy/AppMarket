package top.app.market.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.WandoujiaRepository
import top.app.market.platform.ImageSaveResult
import top.app.market.platform.UiPlatform
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class HistoricalVersionsViewModelTest {

    @Test
    fun loadCachesResolvedAppIdAndReusesItInLoadMore() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val recordedCalls = mutableListOf<Triple<Long, String, Int>>()
            val wandoujia = object : WandoujiaRepository {
                override suspend fun search(keyword: String, page: Int): SearchPage = error("Not used")
                override suspend fun appDetail(appId: Long): AppDetail = error("Not used")
                override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = error("Not used")
                override suspend fun checkUpdates(): List<MarketAppInfo> = error("Not used")
                override fun historicalDownloadMeta(version: HistoricalVersion): DownloadMeta = error("Not used")
                override suspend fun historicalVersions(
                    appId: Long,
                    packageName: String,
                    offset: Int,
                ): HistoricalVersionPage {
                    recordedCalls += Triple(appId, packageName, offset)
                    return if (offset == 0) {
                        HistoricalVersionPage(
                            items = listOf(version(appId = 555666L, versionId = 1L, packageName = packageName)),
                            nextOffset = 20,
                        )
                    } else {
                        HistoricalVersionPage(
                            items = listOf(version(appId = 555666L, versionId = 2L, packageName = packageName)),
                            nextOffset = null,
                        )
                    }
                }
            }

            val viewModel = HistoricalVersionsViewModel(
                wandoujia = wandoujia,
                downloads = EmptyDownloads(),
                uiPlatform = NoOpUiPlatform(),
            )

            viewModel.load(appId = 0L, packageName = "com.example.multi")
            advanceUntilIdle()
            viewModel.loadMore(appId = 0L, packageName = "com.example.multi")
            advanceUntilIdle()

            assertEquals(
                listOf(
                    Triple(0L, "com.example.multi", 0),
                    Triple(555666L, "com.example.multi", 20),
                ),
                recordedCalls,
            )
            assertEquals(2, viewModel.uiState.value.items.size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class EmptyDownloads : DownloadRepository {
        override val states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
        override val taskStates = MutableStateFlow<Map<DownloadTaskKey, DownloadState>>(emptyMap())
        override val installedPackages: SharedFlow<String> = MutableSharedFlow()
        override val deltaFallbacks: SharedFlow<DeltaFallback> = MutableSharedFlow()
        override val pendingUserAction = MutableStateFlow<InstallUserAction?>(null)
        override fun start(meta: DownloadMeta, installAfterDownload: Boolean) = Unit
        override fun install(packageName: String) = Unit
        override fun cancel(packageName: String) = Unit
        override fun cancel(packageName: String, versionCode: Long) = Unit
        override fun clear(packageName: String) = Unit
        override fun consumePendingUserAction() = Unit
    }

    private class NoOpUiPlatform : UiPlatform {
        override val packageInstallationSupported: Boolean = false
        override fun showToast(message: String) = Unit
        override fun openAppSettings(): Boolean = false
        override fun openUnknownSourcesSettings(): Boolean = false
        override fun requestInstalledAppsPermission(onResult: (Boolean) -> Unit): Boolean = false
        override fun requestPostNotificationsPermission(onResult: () -> Unit): Boolean = false
        override suspend fun saveImageToPictures(url: String, fileName: String): ImageSaveResult = ImageSaveResult.Unsupported
    }

    private fun version(appId: Long, versionId: Long, packageName: String) = HistoricalVersion(
        appId = appId,
        packageName = packageName,
        displayName = "Sample",
        icon = "",
        versionId = versionId,
        versionName = "1.$versionId",
        versionCode = versionId,
        minSdkVersion = 24,
        downloadUrl = "https://example.invalid/$versionId.apk",
        size = 1024L,
        createdAt = 1L,
        updatedAt = 2L,
    )
}
