package top.app.market.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.update.AppReleaseInfo
import top.app.market.domain.repository.AppUpdateRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdateViewModelTest {

    @Test
    fun manualCheckEmitsCheckFailedOnErrorInsteadOfAlreadyLatest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = AppUpdateViewModel(
                appUpdateRepository = object : AppUpdateRepository {
                    override suspend fun checkForUpdate(currentVersionName: String): AppReleaseInfo? {
                        throw MarketException("GitHub API HTTP 403")
                    }
                },
            )
            val events = mutableListOf<AppUpdateEvent>()
            val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.events.collect(events::add)
            }

            viewModel.checkForUpdate("2.4.0", manual = true)
            advanceUntilIdle()

            assertEquals(listOf<AppUpdateEvent>(AppUpdateEvent.CheckFailed("GitHub API HTTP 403")), events)
            assertNull(viewModel.newRelease.value)
            assertFalse(viewModel.isChecking.value)
            collector.cancel()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun silentCheckIgnoresErrorsWithoutEmittingEvents() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = AppUpdateViewModel(
                appUpdateRepository = object : AppUpdateRepository {
                    override suspend fun checkForUpdate(currentVersionName: String): AppReleaseInfo? {
                        throw MarketException("Network error")
                    }
                },
            )
            val events = mutableListOf<AppUpdateEvent>()
            val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.events.collect(events::add)
            }

            viewModel.checkForUpdate("2.4.0", manual = false)
            advanceUntilIdle()

            assertTrue(events.isEmpty())
            assertNull(viewModel.newRelease.value)
            assertFalse(viewModel.isChecking.value)
            collector.cancel()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun manualCheckPublishesReleaseAndDismissClearsIt() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val release = AppReleaseInfo(
                versionName = "2.5.0",
                releaseNotes = "Fixes",
                downloadUrl = "https://example.com/app.apk",
                mirrorDownloadUrl = "https://gh-proxy.com/https://example.com/app.apk",
                htmlUrl = "https://example.com/release",
            )
            val viewModel = AppUpdateViewModel(
                appUpdateRepository = object : AppUpdateRepository {
                    override suspend fun checkForUpdate(currentVersionName: String): AppReleaseInfo = release
                },
            )

            viewModel.checkForUpdate("2.4.0", manual = true)
            advanceUntilIdle()
            assertEquals(release, viewModel.newRelease.value)

            viewModel.dismissUpdate()
            assertNull(viewModel.newRelease.value)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
