package top.app.market.data.repository

import top.app.market.data.remote.wandoujia.WandoujiaApi
import top.app.market.data.remote.wandoujia.wandoujiaDownloadMeta
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.domain.repository.WandoujiaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class WandoujiaRepositoryImpl(
    private val api: WandoujiaApi,
    private val installedPackages: InstalledPackagesRepository,
) : WandoujiaRepository {
    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.search(keyword, page)
    }

    override suspend fun appDetail(appId: Long): AppDetail = withContext(Dispatchers.Default) {
        api.appDetail(appId)
    }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        api.downloadMeta(app)
    }

    override suspend fun checkUpdates(): List<MarketAppInfo> = withContext(Dispatchers.Default) {
        api.checkUpdates(installedPackages.installed())
    }

    override suspend fun historicalVersions(
        appId: Long,
        packageName: String,
        offset: Int,
    ): HistoricalVersionPage = withContext(Dispatchers.Default) {
        val resolvedId = resolveWandoujiaHistoryAppId(appId, packageName) { query ->
            api.search(query, 0)
        }
        api.historicalVersions(resolvedId, packageName, offset)
    }

    override fun historicalDownloadMeta(version: HistoricalVersion): DownloadMeta =
        wandoujiaDownloadMeta(
            appId = version.appId,
            packageName = version.packageName,
            displayName = version.displayName,
            versionName = version.versionName,
            versionCode = version.versionCode,
            icon = version.icon,
            changeLog = "",
            downloadUrl = version.downloadUrl,
            fallbackSize = version.size,
        )
}

internal suspend fun resolveWandoujiaHistoryAppId(
    appId: Long,
    packageName: String,
    searchByPackage: suspend (String) -> SearchPage,
): Long {
    if (appId > 0L) return appId
    val normalized = packageName.trim()
    if (normalized.isEmpty()) throw MarketException("豌豆荚未收录该应用")
    return searchByPackage(normalized).items
        .firstOrNull { it.packageName.equals(normalized, ignoreCase = true) }
        ?.appId
        ?.takeIf { it > 0L }
        ?: throw MarketException("豌豆荚未收录该应用")
}
