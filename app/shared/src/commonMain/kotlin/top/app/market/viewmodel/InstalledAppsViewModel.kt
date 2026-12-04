package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.app.market.domain.exception.InstalledPackagesUnavailableException
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.UiPlatform

@Immutable
data class InstalledAppsUiState(
    val loading: Boolean = true,
    val appListPermissionRequired: Boolean = false,
    val loadFailed: Boolean = false,
    val query: String = "",
    val showSystemApps: Boolean = false,
    val preferredSource: AppSource = AppSource.XIAOMI,
    val totalCount: Int = 0,
    val apps: List<InstalledPackage> = emptyList(),
)

private data class RawInstalledApps(
    val loading: Boolean = true,
    val appListPermissionRequired: Boolean = false,
    val loadFailed: Boolean = false,
    val all: List<InstalledPackage> = emptyList(),
)

class InstalledAppsViewModel(
    private val installedPackages: InstalledPackagesRepository,
    private val packages: PackageRepository,
    private val uiPlatform: UiPlatform,
    private val prefs: UpdatePreferencesRepository,
) : ViewModel() {

    private val _raw = MutableStateFlow(RawInstalledApps())
    private val _query = MutableStateFlow("")
    private val _showSystemApps = MutableStateFlow(false)
    private var loadJob: Job? = null

    val uiState: StateFlow<InstalledAppsUiState> =
        combine(
            _raw,
            _query,
            _showSystemApps,
            prefs.updateSource,
        ) { raw, query, showSystemApps, updateSource ->
            val trimmed = query.trim()
            val visibleByType = if (showSystemApps) raw.all else raw.all.filterNot { it.isSystemApp }
            val filtered = if (trimmed.isEmpty()) {
                visibleByType
            } else {
                visibleByType.filter { pkg ->
                    pkg.displayName.contains(trimmed, ignoreCase = true) ||
                        pkg.packageName.contains(trimmed, ignoreCase = true)
                }
            }
            InstalledAppsUiState(
                loading = raw.loading,
                appListPermissionRequired = raw.appListPermissionRequired,
                loadFailed = raw.loadFailed,
                query = query,
                showSystemApps = showSystemApps,
                preferredSource = updateSource,
                totalCount = visibleByType.size,
                apps = filtered,
            )
        }
            .stateIn(viewModelScope, SharingStarted.Eagerly, InstalledAppsUiState())

    init {
        reload(showLoading = true)
        viewModelScope.launch {
            packages.changes.collect {
                reload(showLoading = false)
            }
        }
    }

    fun reload(showLoading: Boolean = true) {
        loadJob?.cancel()
        if (showLoading) {
            _raw.update { it.copy(loading = true, appListPermissionRequired = false, loadFailed = false) }
        }
        loadJob = viewModelScope.launch {
            try {
                val sorted = installedPackages.installed().sortedWith(
                    compareBy<InstalledPackage>(
                        { it.displayName.ifBlank { it.packageName }.lowercase() },
                        { it.packageName },
                    )
                )
                _raw.value = RawInstalledApps(
                    loading = false,
                    appListPermissionRequired = false,
                    loadFailed = false,
                    all = sorted,
                )
            } catch (_: InstalledPackagesUnavailableException) {
                _raw.value = RawInstalledApps(
                    loading = false,
                    appListPermissionRequired = true,
                    loadFailed = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _raw.value = RawInstalledApps(
                    loading = false,
                    appListPermissionRequired = false,
                    loadFailed = true,
                )
            }
        }
    }

    fun setQuery(query: String) {
        _query.value = query
    }

    fun setShowSystemApps(show: Boolean) {
        _showSystemApps.value = show
    }

    fun openApp(pkg: InstalledPackage): Boolean = packages.openApp(pkg.packageName)

    fun copyPackageName(pkg: InstalledPackage, copiedToast: String): Boolean {
        val copied = uiPlatform.copyToClipboard(pkg.packageName)
        if (copied) uiPlatform.showToast(copiedToast)
        return copied
    }

    fun uninstallApp(pkg: InstalledPackage): Boolean = uiPlatform.uninstallApp(pkg.packageName)
}
