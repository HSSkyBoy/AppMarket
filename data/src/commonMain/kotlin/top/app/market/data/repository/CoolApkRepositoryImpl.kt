package top.app.market.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.app.market.data.remote.coolapk.CoolApkApi
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.CoolApkRepository
import top.app.market.domain.repository.InstalledPackagesRepository

internal class CoolApkRepositoryImpl(
    private val api: CoolApkApi,
    private val installedPackages: InstalledPackagesRepository,
) : CoolApkRepository {

    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.search(keyword, page)
    }

    override suspend fun rankedApps(games: Boolean, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.rankList(games, page)
    }

    override suspend fun appDetail(appId: Long, packageName: String): AppDetail = withContext(Dispatchers.Default) {
        val idOrPackage = packageName.trim().ifBlank {
            appId.takeIf { it > 0L }?.toString().orEmpty()
        }
        val detail = api.detail(idOrPackage)
        val installed = runCatching {
            installedPackages.installedPackage(detail.info.packageName)
        }.getOrNull()
        val app = if (installed == null) detail.info else detail.info.withInstalled(installed)
        AppDetail(
            app = app,
            brief = detail.brief,
            introduction = detail.introduction,
            changeLog = detail.changeLog,
            category = detail.info.category,
            ageClassification = "",
            downloadCount = detail.info.downloadCount,
            registrationNum = "",
            updateTime = detail.updateTimeMillis,
            privacyUrl = "",
            screenshots = detail.screenshots,
            commentCount = detail.commentCount,
            comments = emptyList(),
            sameDeveloperApps = emptyList(),
        )
    }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        val lookupKey = app.packageName.trim().ifBlank { app.appId.toString() }
        val detail = api.detail(lookupKey)
        if (!detail.downloadable) {
            throw MarketException(detail.info.downloadBlockReason.ifBlank { "酷安暂不提供该应用的下载" })
        }
        val resolvedInfo = detail.info
        val appId = resolvedInfo.appId.takeIf { it > 0L } ?: app.appId
        val versionCode = resolvedInfo.versionCode.takeIf { it > 0L } ?: app.versionCode
        if (appId <= 0L || versionCode <= 0L) {
            throw MarketException("酷安下载参数不完整")
        }
        val downloadUrl = api.resolveDownloadUrl(
            packageName = resolvedInfo.packageName,
            appId = appId,
            versionCode = versionCode,
        )
        DownloadMeta(
            appId = appId,
            packageName = resolvedInfo.packageName,
            displayName = resolvedInfo.displayName,
            versionName = resolvedInfo.versionName,
            versionCode = versionCode,
            url = downloadUrl,
            size = resolvedInfo.apkSize,
            parts = listOf(
                DownloadPart("", "base", downloadUrl, resolvedInfo.apkSize, detail.apkMd5),
            ),
            icon = resolvedInfo.icon,
            changeLog = resolvedInfo.changeLog,
            source = AppSource.COOLAPK,
        )
    }
}

private fun MarketAppInfo.withInstalled(installed: InstalledPackage): MarketAppInfo = copy(
    isSystemApp = installed.isSystemApp,
    installedVersionName = installed.versionName,
    installedVersionCode = installed.versionCode,
    installedOldApkHash = installed.oldApkHash,
    installedBaseApkPath = installed.baseApkPath,
    installedSplits = installed.splits,
)
