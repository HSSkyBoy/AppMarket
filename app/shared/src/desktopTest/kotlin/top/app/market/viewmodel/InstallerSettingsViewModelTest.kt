package top.app.market.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import top.app.market.domain.model.installer.InstallerAttributionMode
import top.app.market.domain.model.installer.InstallerCandidate
import top.app.market.domain.model.installer.InstallerFallbackMode
import top.app.market.domain.model.installer.InstallerMode
import top.app.market.domain.repository.InstallerDiscoveryRepository
import top.app.market.domain.repository.InstallerPreferencesRepository
import top.app.market.platform.ImageSaveResult
import top.app.market.platform.UiPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InstallerSettingsViewModelTest {

    @Test
    fun selectingFallbackThirdPartyInstallerPreservesPrimaryPrivilegedMode() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val prefs = FakeInstallerPrefs(initialMode = InstallerMode.SHIZUKU)
            val installerX = InstallerCandidate("com.rosan.installer.x", "InstallerX")
            val viewModel = InstallerSettingsViewModel(
                controller = prefs,
                discovery = object : InstallerDiscoveryRepository {
                    override suspend fun listCandidates() = listOf(installerX)
                },
                platform = FakeAndroidUiPlatform(),
            )
            advanceUntilIdle()

            assertEquals(InstallerMode.SHIZUKU, viewModel.uiState.value.mode)
            assertEquals(InstallerFallbackMode.STANDARD, viewModel.uiState.value.fallbackMode)

            // 未配置回退第三方安装器时切换为 THIRD_PARTY，应打开选择器而不立刻修改偏好
            viewModel.setFallbackMode(InstallerFallbackMode.THIRD_PARTY)
            advanceUntilIdle()
            assertEquals(InstallerPickerTarget.FALLBACK, viewModel.uiState.value.installerPickerTarget)
            assertTrue(viewModel.uiState.value.showInstallerPicker)

            viewModel.selectThirdPartyInstaller(installerX)
            advanceUntilIdle()

            assertEquals(InstallerMode.SHIZUKU, viewModel.uiState.value.mode)
            assertEquals(InstallerMode.SHIZUKU, prefs.currentMode)
            assertEquals(InstallerFallbackMode.THIRD_PARTY, viewModel.uiState.value.fallbackMode)
            assertEquals(InstallerFallbackMode.THIRD_PARTY, prefs.currentFallbackMode)
            assertEquals("com.rosan.installer.x", viewModel.uiState.value.fallbackThirdPartyPackage)
            assertEquals("com.rosan.installer.x", prefs.currentFallbackPackage)
            assertNull(viewModel.uiState.value.installerPickerTarget)
            assertFalse(viewModel.uiState.value.showInstallerPicker)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun uninstalledFallbackInstallerResetsFallbackModeToStandardOnLoad() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val prefs = FakeInstallerPrefs(
                initialMode = InstallerMode.ROOT,
                initialFallbackMode = InstallerFallbackMode.THIRD_PARTY,
                initialFallbackPackage = "com.removed.installer",
            )
            val viewModel = InstallerSettingsViewModel(
                controller = prefs,
                discovery = object : InstallerDiscoveryRepository {
                    override suspend fun listCandidates() = emptyList<InstallerCandidate>()
                },
                platform = FakeAndroidUiPlatform(),
            )
            advanceUntilIdle()

            assertEquals(InstallerMode.ROOT, viewModel.uiState.value.mode)
            assertEquals(InstallerFallbackMode.STANDARD, viewModel.uiState.value.fallbackMode)
            assertEquals("", viewModel.uiState.value.fallbackThirdPartyPackage)
            assertEquals(InstallerFallbackMode.STANDARD, prefs.currentFallbackMode)
            assertEquals("", prefs.currentFallbackPackage)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeInstallerPrefs(
        initialMode: InstallerMode = InstallerMode.STANDARD,
        initialFallbackMode: InstallerFallbackMode = InstallerFallbackMode.Default,
        initialFallbackPackage: String = "",
    ) : InstallerPreferencesRepository {
        var currentMode = initialMode
        var currentThirdPartyPackage = ""
        var currentFallbackMode = initialFallbackMode
        var currentFallbackPackage = initialFallbackPackage

        override suspend fun mode() = currentMode
        override suspend fun setMode(mode: InstallerMode) { currentMode = mode }
        override suspend fun thirdPartyInstallerPackage() = currentThirdPartyPackage
        override suspend fun setThirdPartyInstallerPackage(packageName: String) { currentThirdPartyPackage = packageName }
        override suspend fun fallbackMode() = currentFallbackMode
        override suspend fun setFallbackMode(mode: InstallerFallbackMode) { currentFallbackMode = mode }
        override suspend fun fallbackThirdPartyPackage() = currentFallbackPackage
        override suspend fun setFallbackThirdPartyPackage(packageName: String) { currentFallbackPackage = packageName }
        override suspend fun saveToDownloads() = false
        override suspend fun setSaveToDownloads(enabled: Boolean) {}
        override suspend fun autoLaunchConfirmUi() = true
        override suspend fun setAutoLaunchConfirmUi(enabled: Boolean) {}
        override fun userActionNotRequiredConfigurable() = false
        override suspend fun userActionNotRequiredEnabled() = false
        override suspend fun setUserActionNotRequiredEnabled(enabled: Boolean) {}
        override fun deltaUpdateSupported() = true
        override suspend fun deltaUpdateEnabled() = true
        override suspend fun setDeltaUpdateEnabled(enabled: Boolean) {}
        override suspend fun deltaFallbackNoticeEnabled() = true
        override suspend fun setDeltaFallbackNoticeEnabled(enabled: Boolean) {}
        override fun focusNotificationSupported() = false
        override fun xiaomiIslandSupported() = false
        override suspend fun xiaomiIslandOptimizationEnabled() = false
        override suspend fun setXiaomiIslandOptimizationEnabled(enabled: Boolean) {}
        override suspend fun attributionMode() = InstallerAttributionMode.AUTO_BY_SOURCE
        override suspend fun setAttributionMode(mode: InstallerAttributionMode) {}
        override suspend fun attributionCustomPackage() = ""
        override suspend fun setAttributionCustomPackage(packageName: String) {}
    }

    private class FakeAndroidUiPlatform : UiPlatform {
        override val packageInstallationSupported = true
        override fun showToast(message: String) {}
        override fun openAppSettings() = false
        override fun openUnknownSourcesSettings() = false
        override fun requestInstalledAppsPermission(onResult: (Boolean) -> Unit) = false
        override fun requestPostNotificationsPermission(onResult: () -> Unit) = false
        override suspend fun saveImageToPictures(url: String, fileName: String) = ImageSaveResult.Unsupported
    }
}
