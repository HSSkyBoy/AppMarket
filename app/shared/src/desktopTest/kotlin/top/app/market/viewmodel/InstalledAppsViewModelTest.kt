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
import top.app.market.domain.exception.InstalledPackagesUnavailableException
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.installed.PackageChange
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.preference.FDroidMirror
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.ImageSaveResult
import top.app.market.platform.UiPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InstalledAppsViewModelTest {

    @Test
    fun hidesSystemAppsByDefaultAndSortsAlphabetically() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val vm = createViewModel(
                installed = listOf(
                    pkg("com.example.zeta", "Zeta"),
                    pkg("com.android.systemui", "System UI", isSystemApp = true),
                    pkg("com.example.alpha", "Alpha"),
                ),
            )
            advanceUntilIdle()

            val state = vm.uiState.value
            assertFalse(state.loading)
            assertEquals(listOf("com.example.alpha", "com.example.zeta"), state.apps.map { it.packageName })

            vm.setShowSystemApps(true)
            advanceUntilIdle()
            assertEquals(
                listOf("com.example.alpha", "com.android.systemui", "com.example.zeta"),
                vm.uiState.value.apps.map { it.packageName },
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun searchFiltersByDisplayNameOrPackageName() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val vm = createViewModel(
                installed = listOf(
                    pkg("org.mozilla.firefox", "Firefox"),
                    pkg("com.coolapk.market", "CoolApk"),
                    pkg("top.example.demo", "Demo"),
                ),
            )
            advanceUntilIdle()

            vm.setQuery("coolapk")
            advanceUntilIdle()
            assertEquals(listOf("com.coolapk.market"), vm.uiState.value.apps.map { it.packageName })

            vm.setQuery("fire")
            advanceUntilIdle()
            assertEquals(listOf("org.mozilla.firefox"), vm.uiState.value.apps.map { it.packageName })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun setsPermissionRequiredWhenInstalledPackagesUnavailable() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val vm = InstalledAppsViewModel(
                installedPackages = InstalledPackagesRepository { throw InstalledPackagesUnavailableException() },
                packages = FakePackages(),
                uiPlatform = RecordingUiPlatform(),
                prefs = StubUpdatePreferences(),
            )
            advanceUntilIdle()

            assertTrue(vm.uiState.value.appListPermissionRequired)
            assertFalse(vm.uiState.value.loading)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun delegatesOpenCopyAndUninstallAndRefreshesOnPackageChange() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var current = listOf(
                pkg("com.example.one", "One"),
                pkg("com.example.two", "Two"),
            )
            val packages = FakePackages()
            val platform = RecordingUiPlatform()
            val vm = InstalledAppsViewModel(
                installedPackages = InstalledPackagesRepository { current },
                packages = packages,
                uiPlatform = platform,
                prefs = StubUpdatePreferences(),
            )
            advanceUntilIdle()

            val target = vm.uiState.value.apps.first()
            assertTrue(vm.openApp(target))
            assertEquals(listOf("com.example.one"), packages.opened)

            assertTrue(vm.copyPackageName(target, "Copied!"))
            assertEquals(listOf("com.example.one"), platform.copied)
            assertEquals(listOf("Copied!"), platform.toasts)

            assertTrue(vm.uninstallApp(target))
            assertEquals(listOf("com.example.one"), platform.uninstalled)

            current = listOf(pkg("com.example.two", "Two"))
            packages.emitChange("com.example.one")
            advanceUntilIdle()
            assertEquals(listOf("com.example.two"), vm.uiState.value.apps.map { it.packageName })
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun createViewModel(installed: List<InstalledPackage>) = InstalledAppsViewModel(
        installedPackages = InstalledPackagesRepository { installed },
        packages = FakePackages(),
        uiPlatform = RecordingUiPlatform(),
        prefs = StubUpdatePreferences(),
    )

    private fun pkg(packageName: String, displayName: String, isSystemApp: Boolean = false) = InstalledPackage(
        packageName = packageName,
        versionCode = 100L,
        versionName = "1.0.0",
        isSystemApp = isSystemApp,
        installedBy = "0",
        displayName = displayName,
    )

    private class FakePackages : PackageRepository {
        override val selfPackageName: String = "top.app.market"
        private val _changes = MutableSharedFlow<PackageChange>(extraBufferCapacity = 4)
        override val changes: SharedFlow<PackageChange> = _changes
        val opened = mutableListOf<String>()

        override suspend fun installedVersionCodes(packageNames: Collection<String>): Map<String, Long> = emptyMap()
        override suspend fun installedVersionName(packageName: String): String? = null
        override suspend fun freshInstalledVersionCode(packageName: String): Long? = null
        override fun openApp(packageName: String): Boolean {
            opened += packageName
            return true
        }

        override fun openLink(link: String): Boolean = false

        suspend fun emitChange(packageName: String) {
            _changes.emit(PackageChange(packageName, null, ""))
        }
    }

    private class RecordingUiPlatform : UiPlatform {
        override val packageInstallationSupported: Boolean = true
        val copied = mutableListOf<String>()
        val toasts = mutableListOf<String>()
        val uninstalled = mutableListOf<String>()

        override fun showToast(message: String) {
            toasts += message
        }

        override fun copyToClipboard(text: String): Boolean {
            copied += text
            return true
        }

        override fun uninstallApp(packageName: String): Boolean {
            uninstalled += packageName
            return true
        }

        override fun openAppSettings(): Boolean = false
        override fun openUnknownSourcesSettings(): Boolean = false
        override fun requestInstalledAppsPermission(onResult: (Boolean) -> Unit): Boolean = false
        override fun requestPostNotificationsPermission(onResult: () -> Unit): Boolean = false
        override suspend fun saveImageToPictures(url: String, fileName: String): ImageSaveResult =
            ImageSaveResult.Unsupported
    }

    private class StubUpdatePreferences : UpdatePreferencesRepository {
        override val initialized = MutableStateFlow(true)
        override val showSystemUpdates = MutableStateFlow(true)
        override val removeSearchAds = MutableStateFlow(false)
        override val filterQuickGames = MutableStateFlow(false)
        override val filterReservationApps = MutableStateFlow(false)
        override val showAppComments = MutableStateFlow(true)
        override val showSameDeveloper = MutableStateFlow(true)
        override val showPromotions = MutableStateFlow(true)
        override val detectClipboardLinks = MutableStateFlow(true)
        override val prefetchAppDetails = MutableStateFlow(true)
        override val stripAppNameSubtitle = MutableStateFlow(true)
        override val homePage = MutableStateFlow(HomePage.TODAY)
        override val searchSources = MutableStateFlow(setOf(AppSource.XIAOMI))
        override val todaySource = MutableStateFlow(AppSource.XIAOMI)
        override val categorySource = MutableStateFlow(AppSource.XIAOMI)
        override val updateSource = MutableStateFlow(AppSource.XIAOMI)
        override val fdroidMirror = MutableStateFlow(FDroidMirror.OFFICIAL)
        override val permanentIgnores = MutableStateFlow<List<IgnoredUpdate>>(emptyList())
        override val onceIgnores = MutableStateFlow<List<IgnoredUpdate>>(emptyList())

        override suspend fun setShowSystemUpdates(value: Boolean) {}
        override suspend fun setRemoveSearchAds(value: Boolean) {}
        override suspend fun setFilterQuickGames(value: Boolean) {}
        override suspend fun setFilterReservationApps(value: Boolean) {}
        override suspend fun setShowAppComments(value: Boolean) {}
        override suspend fun setShowSameDeveloper(value: Boolean) {}
        override suspend fun setShowPromotions(value: Boolean) {}
        override suspend fun setDetectClipboardLinks(value: Boolean) {}
        override suspend fun setPrefetchAppDetails(value: Boolean) {}
        override suspend fun lastClipboardLink(): String = ""
        override suspend fun setLastClipboardLink(value: String) {}
        override suspend fun setStripAppNameSubtitle(value: Boolean) {}
        override suspend fun setHomePage(value: HomePage) {}
        override suspend fun setSearchSources(value: Set<AppSource>) {}
        override suspend fun setTodaySource(value: AppSource) {}
        override suspend fun setCategorySource(value: AppSource) {}
        override suspend fun setUpdateSource(value: AppSource) {}
        override suspend fun setFDroidMirror(value: FDroidMirror) {}
        override fun isIgnored(app: MarketAppInfo): Boolean = false
        override suspend fun ignoreOnce(app: MarketAppInfo) {}
        override suspend fun ignorePermanently(app: MarketAppInfo) {}
        override suspend fun removePermanent(packageName: String) {}
        override suspend fun removeOnce(packageName: String) {}
        override suspend fun currentRemoveSearchAds(): Boolean = false
        override suspend fun currentFilterQuickGames(): Boolean = false
        override suspend fun currentFilterReservationApps(): Boolean = false
        override suspend fun loadCachedUpdates(): List<MarketAppInfo> = emptyList()
        override suspend fun saveCachedUpdates(updates: List<MarketAppInfo>) {}
    }
}
