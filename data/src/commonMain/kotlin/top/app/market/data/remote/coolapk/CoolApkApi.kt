package top.app.market.data.remote.coolapk

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.market.SearchPage
import kotlin.time.Clock

private const val COOLAPK_BASE_URL = "https://api.coolapk.com/v6"
private const val COOLAPK_USER_AGENT =
    "Dalvik/2.1.0 (Linux; U; Android 14; Pixel 8) (#Build; Google; Pixel 8; UP1A; 14) +CoolMarket/11.4.7-2112231"
private const val PAGE_THRESHOLD = 15

internal class CoolApkApi(
    private val client: HttpClient,
) {
    private val deviceId: String = randomCoolApkDeviceId()
    private val noRedirectClient: HttpClient by lazy {
        client.config {
            followRedirects = false
        }
    }

    suspend fun search(keyword: String, page: Int): SearchPage {
        val query = keyword.trim()
        if (query.isEmpty()) return SearchPage(emptyList(), hasMore = false)
        val url = "$COOLAPK_BASE_URL/search?type=apk&searchValue=${query.encodeURLParameter()}&page=${page + 1}"
        val response = client.get(url) { applyCoolApkHeaders() }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw MarketException(extractCoolApkErrorMessage(body) ?: "酷安搜索失败：HTTP ${response.status.value}")
        }
        val items = parseCoolApkList(body)
        return SearchPage(items = items, hasMore = items.size >= PAGE_THRESHOLD)
    }

    suspend fun rankList(games: Boolean, page: Int): SearchPage {
        val apkType = if (games) 2 else 1
        val url = "$COOLAPK_BASE_URL/apk/rankList?apkType=$apkType&rankType=default&page=${page + 1}"
        val response = client.get(url) { applyCoolApkHeaders() }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw MarketException(extractCoolApkErrorMessage(body) ?: "酷安榜单加载失败：HTTP ${response.status.value}")
        }
        val items = parseCoolApkList(body)
        return SearchPage(items = items, hasMore = items.size >= PAGE_THRESHOLD)
    }

    suspend fun detail(idOrPackage: String): CoolApkDetail {
        val target = idOrPackage.trim()
        if (target.isEmpty()) throw MarketException("缺少酷安应用标识")
        val url = "$COOLAPK_BASE_URL/apk/detail?id=${target.encodeURLParameter()}"
        val response = client.get(url) { applyCoolApkHeaders() }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw MarketException(extractCoolApkErrorMessage(body) ?: "酷安详情加载失败：HTTP ${response.status.value}")
        }
        return parseCoolApkDetail(body)
    }

    suspend fun resolveDownloadUrl(packageName: String, appId: Long, versionCode: Long): String {
        val url =
            "$COOLAPK_BASE_URL/apk/download?pn=${packageName.encodeURLParameter()}&aid=$appId&version=$versionCode&from=click"
        val response = noRedirectClient.get(url) { applyCoolApkHeaders() }
        val location = response.headers[HttpHeaders.Location]?.trim().orEmpty()
        if (location.isNotBlank()) return httpsOf(location)
        val body = runCatching { response.bodyAsText() }.getOrDefault("")
        throw MarketException(
            extractCoolApkErrorMessage(body) ?: "酷安暂无法获取下载链接（HTTP ${response.status.value}）",
        )
    }

    private fun HttpRequestBuilder.applyCoolApkHeaders() {
        val nowSeconds = Clock.System.now().epochSeconds
        header(HttpHeaders.UserAgent, COOLAPK_USER_AGENT)
        header("X-Requested-With", "XMLHttpRequest")
        header("X-Sdk-Int", "34")
        header("X-Sdk-Locale", "zh-CN")
        header("X-App-Id", "com.coolapk.market")
        header("X-App-Token", generateCoolApkToken(deviceId, nowSeconds))
        header("X-App-Version", "11.4.7")
        header("X-App-Code", "2112231")
        header("X-Api-Version", "11")
    }
}
