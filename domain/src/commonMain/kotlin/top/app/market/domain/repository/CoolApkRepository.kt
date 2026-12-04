package top.app.market.domain.repository

import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage

/** CoolApk (酷安) store source: search, rankings, app detail, and direct APK download URL resolution. */
interface CoolApkRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage

    suspend fun rankedApps(games: Boolean, page: Int = 0): SearchPage

    suspend fun appDetail(appId: Long, packageName: String): AppDetail

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
}
