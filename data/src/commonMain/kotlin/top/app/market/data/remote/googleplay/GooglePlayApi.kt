package top.app.market.data.remote.googleplay

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import top.app.market.data.platform.gunzip
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.ScreenshotOrientation
import top.app.market.domain.model.market.SearchPage
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val ApiHost = "https://play.googleapis.com/fdfe"
private const val WebSearchUrl = "https://play.google.com/store/search"
private val ProtobufContentType = ContentType("application", "x-protobuf")
private const val WebSearchUserAgent =
    "Mozilla/5.0 (Linux; Android 16; Pixel 10 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Mobile Safari/537.36"
private const val BulkBatchSize = 40
private const val DeliveryOk = 1L
private const val ImageTypeScreenshot = 1L
private const val ImageTypeIcon = 4L
private val PackagePattern = Regex("""^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$""")
private val WebSearchPackagePattern = Regex("""/store/apps/details\?id=([A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)+)""")
private val HtmlTag = Regex("<[^>]+>")

/** 从 Play 响应里提取出的应用文档。 */
internal data class GooglePlayDoc(
    val packageName: String,
    val title: String,
    val developer: String,
    val description: String,
    val versionCode: Long,
    val versionName: String,
    val icon: String,
    val screenshots: List<String>,
    val size: Long,
    val rating: Double,
    val downloadCount: Long,
    val changeLog: String,
    val availabilityRestriction: Long = 0L,
)

internal class GooglePlayDelivery(
    val baseUrl: String,
    val baseSize: Long,
    val sha256: String,
    val splits: List<Split>,
    val cookies: List<Pair<String, String>>,
) {
    class Split(val name: String, val url: String, val size: Long, val sha256: String = "")
}

/**
 * Google Play（匿名会话）数据层：网页搜索 + bulkDetails 元数据、详情、批量查版本、下载地址。
 */
internal class GooglePlayApi(
    private val client: HttpClient,
    private val sessions: GooglePlaySessionProvider,
    private val config: GooglePlayConfig,
) {
    suspend fun search(keyword: String, page: Int): SearchPage {
        val query = keyword.trim()
        if (query.isEmpty() || page > 0) return SearchPage(emptyList(), hasMore = false)

        val packageNames = webSearchPackages(query)
        if (packageNames.isEmpty()) return SearchPage(emptyList(), hasMore = false)

        val detailed = bulkDetails(packageNames.take(BulkBatchSize))
            .associateBy { it.packageName }
            .toMutableMap()

        // 若排在首位的包名被 bulkDetails 省略（例如特定设备/地区受限），单查一次详情补齐展示
        val firstPackage = packageNames.first()
        if (firstPackage !in detailed) {
            runCatching { fetchDetailDoc(firstPackage) }.getOrNull()?.let { doc ->
                detailed[doc.packageName] = doc
            }
        }

        val items = packageNames.mapNotNull { pkg -> detailed[pkg]?.toAppInfo() }
        return SearchPage(items = items, hasMore = false)
    }

    suspend fun appDetail(packageName: String): AppDetail {
        val pkg = packageName.trim()
        val doc = fetchDetailDoc(pkg)
            ?: throw MarketException("Google Play 未找到该应用：$pkg")
        val description = cleanHtml(doc.description)
        return AppDetail(
            app = doc.toAppInfo(),
            brief = description.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(),
            introduction = description,
            changeLog = doc.changeLog,
            category = "",
            ageClassification = "",
            downloadCount = doc.downloadCount,
            registrationNum = "",
            privacyUrl = "",
            screenshots = doc.screenshots.map { AppScreenshot(url = it, orientation = ScreenshotOrientation.PORTRAIT) },
            comments = emptyList(),
            sameDeveloperApps = emptyList(),
        )
    }

    private suspend fun webSearchPackages(query: String): List<String> {
        val response = client.get(WebSearchUrl) {
            parameter("q", query)
            parameter("c", "apps")
            parameter("hl", config.language)
            header(HttpHeaders.UserAgent, WebSearchUserAgent)
            header(HttpHeaders.AcceptLanguage, config.language)
        }
        if (!response.status.isSuccess()) {
            throw MarketException("Google Play 搜索失败（HTTP ${response.status.value}）")
        }
        val extracted = parsePlayWebSearchPackages(response.bodyAsText())
        return if (PackagePattern.matches(query) && query !in extracted) {
            listOf(query) + extracted
        } else {
            extracted
        }
    }

    private suspend fun fetchDetailDoc(packageName: String): GooglePlayDoc? {
        val root = fdfe("$ApiHost/details") { parameter("doc", packageName) }
        return parseGooglePlayDetailDoc(root)
    }

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta {
        val pkg = app.packageName.trim()
        val resolvedDoc = if (app.versionCode > 0L) {
            null
        } else {
            runCatching { fetchDetailDoc(pkg) }.getOrNull()
                ?: bulkDetails(listOf(pkg)).firstOrNull()
                ?: throw MarketException("Google Play 未找到该应用：$pkg")
        }
        val versionCode = app.versionCode.takeIf { it > 0L }
            ?: resolvedDoc?.versionCode?.takeIf { it > 0L }
            ?: throw MarketException(
                buildString {
                    append("Google Play 暂未提供该应用的可用版本：")
                    append(pkg)
                    val restriction = resolvedDoc?.availabilityRestriction ?: 0L
                    if (restriction > 0L) append("（restriction=").append(restriction).append("）")
                }
            )
        val delivery = delivery(pkg, versionCode)

        val headers = delivery.cookies.takeIf { it.isNotEmpty() }
            ?.let { mapOf(HttpHeaders.Cookie to it.joinToString("; ") { (name, value) -> "$name=$value" }) }
            .orEmpty()
        val parts = buildList {
            add(DownloadPart("base", "base", delivery.baseUrl, delivery.baseSize, delivery.sha256))
            delivery.splits.forEach { add(DownloadPart(it.name, "split", it.url, it.size, it.sha256)) }
        }
        return DownloadMeta(
            appId = app.appId,
            packageName = pkg,
            displayName = app.displayName,
            versionName = app.versionName.ifBlank { resolvedDoc?.versionName.orEmpty() },
            versionCode = versionCode,
            url = delivery.baseUrl,
            size = parts.sumOf(DownloadPart::size),
            parts = parts,
            icon = app.icon,
            changeLog = app.changeLog,
            requestHeaders = headers,
            source = AppSource.GOOGLE_PLAY,
        )
    }

    /** 已装应用里 Play 上版本号更高的，按批并行查询。 */
    suspend fun checkUpdates(installed: List<InstalledPackage>): List<MarketAppInfo> {
        if (installed.isEmpty()) return emptyList()
        val localByPackage = installed.associateBy(InstalledPackage::packageName)
        val remote = coroutineScope {
            localByPackage.keys.chunked(BulkBatchSize)
                .map { batch -> async { runCatching { bulkDetails(batch) }.getOrDefault(emptyList()) } }
                .awaitAll()
                .flatten()
        }
        return remote.mapNotNull { doc ->
            val local = localByPackage[doc.packageName] ?: return@mapNotNull null
            if (doc.versionCode <= local.versionCode) return@mapNotNull null
            doc.toAppInfo()
        }
    }

    private suspend fun bulkDetails(packages: List<String>): List<GooglePlayDoc> {
        if (packages.isEmpty()) return emptyList()
        val body = PbWriter().apply {
            packages.forEach { string(1, it) }
            bool(3, true)
        }.toByteArray()
        val root = fdfe("$ApiHost/bulkDetails", body)
        val response = root.msg(1)?.msg(19) ?: return emptyList()
        return response.msgs(1).mapNotNull { entry -> entry.msg(1)?.let(::toDoc) }
    }

    private suspend fun delivery(packageName: String, versionCode: Long): GooglePlayDelivery {
        val initial = fetchDelivery(packageName, versionCode, deliveryToken = null)
        val result = if (initial.status == DeliveryOk && initial.delivery != null) {
            initial
        } else {
            // 匿名账号尚未获取过该应用时，先调用 purchase 领取免费应用再带 dtok 重试 delivery
            val token = runCatching { purchase(packageName, versionCode) }.getOrDefault("")
            fetchDelivery(packageName, versionCode, deliveryToken = token.ifBlank { null })
        }
        if (result.status != DeliveryOk) throw MarketException("Google Play 未提供下载（status=${result.status}）")
        return result.delivery ?: throw MarketException("Google Play 未返回下载地址")
    }

    private suspend fun purchase(packageName: String, versionCode: Long): String {
        val root = fdfe("$ApiHost/purchase", ByteArray(0)) {
            parameter("doc", packageName)
            parameter("vc", versionCode)
            parameter("ot", 1)
        }
        return parseGooglePlayBuyDeliveryToken(root)
    }

    private suspend fun fetchDelivery(
        packageName: String,
        versionCode: Long,
        deliveryToken: String?,
    ): ParsedDeliveryResponse {
        val root = fdfe("$ApiHost/delivery") {
            parameter("doc", packageName)
            parameter("vc", versionCode)
            parameter("ot", 1)
            if (!deliveryToken.isNullOrBlank()) parameter("dtok", deliveryToken)
        }
        return parseGooglePlayDeliveryResponse(root)
            ?: throw MarketException("Google Play 未返回下载信息")
    }

    /** 请求 fdfe 接口并解出 ResponseWrapper；令牌失效（401）或限流（429）时刷新匿名会话重试一次。 */
    private suspend fun fdfe(
        url: String,
        body: ByteArray? = null,
        configure: HttpRequestBuilder.() -> Unit = {},
    ): PbMessage {
        var response = send(url, body, sessions.get(), configure)
        if (response.status == HttpStatusCode.Unauthorized || response.status == HttpStatusCode.TooManyRequests) {
            response = send(url, body, sessions.get(forceRefresh = true), configure)
        }
        if (!response.status.isSuccess()) throw MarketException("Google Play 请求失败（HTTP ${response.status.value}）")
        var bytes = response.readRawBytes()
        if (bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) bytes = gunzip(bytes)
        val root = PbMessage.tryParse(bytes) ?: throw MarketException("Google Play 返回了无法解析的响应")
        if (root.msg(1) == null) {
            val message = root.msg(2)?.str(2).orEmpty()
            throw MarketException(message.ifBlank { "Google Play 返回了空响应" })
        }
        return root
    }

    private suspend fun send(
        url: String,
        body: ByteArray?,
        session: GooglePlaySession,
        configure: HttpRequestBuilder.() -> Unit,
    ): HttpResponse {
        val applyHeaders: HttpRequestBuilder.() -> Unit = {
            header(HttpHeaders.Authorization, "Bearer ${session.authToken}")
            header(HttpHeaders.UserAgent, userAgent())
            header(HttpHeaders.AcceptLanguage, config.language)
            header("X-DFE-Device-Id", session.gsfId)
            header("X-DFE-Client-Id", "am-android-google")
            header("X-DFE-Network-Type", "4")
            header("X-DFE-Request-Params", "timeoutMs=4000")
            header("X-DFE-MCCMNC", GooglePlayDevice.Mccmnc)
            header("X-DFE-UserLanguages", config.language.replace('-', '_'))
            if (session.dfeCookie.isNotBlank()) header("X-DFE-Cookie", session.dfeCookie)
            if (session.deviceConfigToken.isNotBlank()) header("X-DFE-Device-Config-Token", session.deviceConfigToken)
            if (session.checkInConsistencyToken.isNotBlank()) {
                header("X-DFE-Device-Checkin-Consistency-Token", session.checkInConsistencyToken)
            }
            configure()
        }
        return if (body == null) {
            client.get(url, applyHeaders)
        } else {
            client.post(url) {
                applyHeaders()
                setBody(ByteArrayContent(body, ProtobufContentType))
            }
        }
    }

    private fun userAgent(): String =
        "Android-Finsky/${GooglePlayDevice.VendingVersionString} " +
            "(api=3,versionCode=${GooglePlayDevice.VendingVersionCode},sdk=${GooglePlayDevice.Sdk}," +
            "device=${GooglePlayDevice.Device},hardware=${GooglePlayDevice.Hardware}," +
            "product=${GooglePlayDevice.Product},platformVersionRelease=${GooglePlayDevice.Release}," +
            "model=${GooglePlayDevice.Model},buildId=${GooglePlayDevice.BuildId}," +
            "isWideScreen=0,supportedAbis=${GooglePlayDevice.UserAgentAbis})"

    private fun GooglePlayDoc.toAppInfo() = MarketAppInfo(
        appId = packageName.hashCode().toLong(),
        packageName = packageName,
        displayName = title.ifBlank { packageName },
        publisherName = developer,
        versionName = versionName,
        versionCode = versionCode,
        icon = icon,
        apkSize = size,
        ratingScore = rating.coerceIn(0.0, 5.0),
        changeLog = changeLog,
        openLink = "https://play.google.com/store/apps/details?id=$packageName",
        source = AppSource.GOOGLE_PLAY,
        downloadCount = downloadCount,
    )
}

internal data class ParsedDeliveryResponse(
    val status: Long,
    val delivery: GooglePlayDelivery?,
)

internal fun parseGooglePlayBuyDeliveryToken(root: PbMessage): String =
    root.msg(1)?.msg(4)?.str(55).orEmpty()

internal fun parseGooglePlayDeliveryResponse(root: PbMessage): ParsedDeliveryResponse? {
    val response = root.msg(1)?.msg(21) ?: return null
    val status = response.long(1)
    if (status != DeliveryOk) return ParsedDeliveryResponse(status = status, delivery = null)
    val data = response.msg(2) ?: return ParsedDeliveryResponse(status = status, delivery = null)
    val baseUrl = data.str(3)
    if (baseUrl.isBlank()) return ParsedDeliveryResponse(status = status, delivery = null)
    val delivery = GooglePlayDelivery(
        baseUrl = baseUrl,
        baseSize = data.long(1),
        sha256 = toHex(data.str(19)),
        splits = data.msgs(15).mapNotNull { split ->
            // SplitDeliveryData: 1=name, 2=size, 4=sha1, 5=downloadUrl, 9=sha256
            val url = split.str(5)
            if (url.isBlank()) null else GooglePlayDelivery.Split(
                name = split.str(1),
                url = url,
                size = split.long(2),
                sha256 = toHex(split.str(9)),
            )
        },
        cookies = data.msgs(5).map { it.str(1) to it.str(2) }.filter { it.first.isNotBlank() },
    )
    return ParsedDeliveryResponse(status = status, delivery = delivery)
}

/** Play 的校验值是 base64 编码；下载器按十六进制长度识别算法，所以统一转成十六进制。 */
@OptIn(ExperimentalEncodingApi::class)
private fun toHex(value: String): String {
    if (value.isBlank()) return ""
    val trimmed = value.trim()
    if (trimmed.length == 64 && trimmed.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
        return trimmed.lowercase()
    }
    val bytes = runCatching {
        Base64.UrlSafe.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL)
            .decode(trimmed.replace('+', '-').replace('/', '_'))
    }.getOrNull() ?: return ""
    if (bytes.size != 32) return ""
    return bytes.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
}

internal fun parsePlayWebSearchPackages(html: String): List<String> {
    val result = LinkedHashSet<String>()
    for (match in WebSearchPackagePattern.findAll(html)) {
        result.add(match.groupValues[1])
    }
    return result.toList()
}

internal fun parseGooglePlayDetailDoc(root: PbMessage): GooglePlayDoc? {
    val docMsg = root.msg(1)?.msg(2)?.msg(4) ?: root.msg(2)?.msg(4) ?: return null
    return toDoc(docMsg)
}

internal fun toDoc(doc: PbMessage): GooglePlayDoc? {
    val app = doc.msg(13)?.msg(1)
    val packageName = doc.str(1).ifBlank { app?.str(14).orEmpty() }
    if (packageName.isBlank()) return null
    val images = doc.msgs(10)
    val rating = doc.msg(14)?.float(2)?.toDouble() ?: 0.0
    val totalSize = app?.long(9)?.takeIf { it > 0L }
        ?: app?.msgs(17)?.sumOf { it.long(3) }
        ?: 0L
    val downloads = app?.long(53)?.takeIf { it > 0L }
        ?: app?.str(13)?.filter(Char::isDigit)?.toLongOrNull()
        ?: 0L
    return GooglePlayDoc(
        packageName = packageName,
        title = doc.str(5),
        developer = doc.str(6).ifBlank { app?.str(1).orEmpty() },
        description = doc.str(7),
        versionCode = app?.long(3) ?: 0L,
        versionName = app?.str(4).orEmpty(),
        icon = images.firstOrNull { it.long(1) == ImageTypeIcon }?.str(5).orEmpty(),
        screenshots = images.filter { it.long(1) == ImageTypeScreenshot }.map { it.str(5) }.filter(String::isNotBlank),
        size = totalSize,
        rating = rating,
        downloadCount = downloads,
        changeLog = cleanHtml(app?.str(15).orEmpty()),
        availabilityRestriction = doc.msg(9)?.long(5) ?: 0L,
    )
}

private fun cleanHtml(raw: String): String =
    raw.replace("<br>", "\n").replace("<br/>", "\n").replace("</li>", "\n").replace("<li>", "• ")
        .let { HtmlTag.replace(it, "") }
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'")
        .trim()
