package top.app.market.data.remote.coolapk

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.ScreenshotOrientation

private const val COOLAPK_APK_WEB_URL = "https://www.coolapk.com/apk/"
private const val COOLAPK_DOWNLOAD_BLOCKED_REASON = "酷安未提供此应用下载"
private val SCREENSHOT_DIMENSION_REGEX = Regex("""@(\d+)x(\d+)(?:$|[.?])""")
private val json = Json { ignoreUnknownKeys = true }

internal data class CoolApkDetail(
    val info: MarketAppInfo,
    val brief: String,
    val introduction: String,
    val changeLog: String,
    val updateTimeMillis: Long,
    val commentCount: Long,
    val apkMd5: String,
    val screenshots: List<AppScreenshot>,
    val downloadable: Boolean,
)

internal fun extractCoolApkErrorMessage(body: String): String? {
    val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
    val status = root.intValue("status") ?: return null
    if (status >= 0) return null
    return root.text("message").ifBlank { "酷安接口返回错误 ($status)" }
}

internal fun parseCoolApkList(body: String): List<MarketAppInfo> {
    val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        ?: throw MarketException("酷安列表解析失败")
    ensureSuccessStatus(root)
    val data = root["data"] as? JsonArray ?: return emptyList()
    val seen = HashSet<String>()
    return data.filterIsInstance<JsonObject>()
        .mapNotNull(::parseApkEntry)
        .filter { seen.add(it.packageName.lowercase()) }
}

internal fun parseCoolApkDetail(body: String): CoolApkDetail {
    val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        ?: throw MarketException("酷安详情解析失败")
    ensureSuccessStatus(root)
    val item = root["data"] as? JsonObject ?: throw MarketException("酷安未收录该应用")
    val info = parseApkEntry(item) ?: throw MarketException("酷安应用信息不完整")
    val intro = item.text("introduce").trim().ifBlank { item.text("description").trim() }
    val brief = item.text("shorttitle").trim().ifBlank { item.text("subtitle").trim() }
    val screenshots = parseScreenshots(item)
    return CoolApkDetail(
        info = info,
        brief = brief,
        introduction = intro.ifBlank { brief },
        changeLog = info.changeLog,
        updateTimeMillis = (item.text("lastupdate").toLongOrNull() ?: 0L) * 1000L,
        commentCount = item.text("commentnum").toLongOrNull() ?: 0L,
        apkMd5 = item.text("apkmd5").lowercase(),
        screenshots = screenshots,
        downloadable = info.downloadBlockReason.isBlank(),
    )
}

private fun ensureSuccessStatus(root: JsonObject) {
    val status = root.intValue("status")
    if (status != null && status < 0) {
        throw MarketException(root.text("message").ifBlank { "酷安接口异常 ($status)" })
    }
}

private fun parseApkEntry(item: JsonObject): MarketAppInfo? {
    val entityType = item.text("entityType")
    if (entityType.isNotBlank() && entityType != "apk") return null
    val packageName = item.text("apkname").trim().ifBlank { return null }
    val appId = item.text("id").toLongOrNull() ?: packageName.hashCode().toLong()
    val title = item.text("title").trim().ifBlank { packageName }
    val publisher = item.text("developername").trim()
    val versionName = item.text("apkversionname").trim()
    val versionCode = item.text("apkversioncode").toLongOrNull() ?: 0L
    val icon = httpsOf(item.text("logo").ifBlank { item.text("cover") })
    val apkSize = item.text("apklength").toLongOrNull() ?: 0L
    val rawScore = item.text("score").toDoubleOrNull() ?: 0.0
    val ratingScore = (if (rawScore > 5.0) rawScore / 2.0 else rawScore).coerceIn(0.0, 5.0)
    val changeLog = item.text("changelog").trim()
    val category = item.text("catName").trim().ifBlank { item.text("catDir").trim() }
    val downloadCount = item.text("downnum").toLongOrNull() ?: 0L
    val downloadable = item.text("is_download_app").let { it != "0" && !it.equals("false", ignoreCase = true) }

    return MarketAppInfo(
        appId = appId,
        packageName = packageName,
        displayName = title,
        publisherName = publisher,
        versionName = versionName,
        versionCode = versionCode,
        icon = icon,
        apkSize = apkSize,
        ratingScore = ratingScore,
        changeLog = changeLog,
        openLink = "$COOLAPK_APK_WEB_URL$packageName",
        source = AppSource.COOLAPK,
        category = category,
        downloadCount = downloadCount,
        downloadBlockReason = if (downloadable) "" else COOLAPK_DOWNLOAD_BLOCKED_REASON,
    )
}

private fun parseScreenshots(item: JsonObject): List<AppScreenshot> {
    val rawUrls = when (val element = item["screenList"]) {
        is JsonArray -> element.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
        is JsonPrimitive -> element.contentOrNull.orEmpty().split(',').map { it.trim() }
        else -> emptyList()
    }
    return rawUrls
        .filter { it.isNotBlank() }
        .map { raw ->
            val url = httpsOf(raw)
            val dims = SCREENSHOT_DIMENSION_REGEX.find(url)
            val w = dims?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val h = dims?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            val orientation = if (w > 0 && h > 0 && w > h) {
                ScreenshotOrientation.LANDSCAPE
            } else {
                ScreenshotOrientation.PORTRAIT
            }
            AppScreenshot(url = url, orientation = orientation)
        }
}

internal fun httpsOf(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.startsWith("http://")) "https://${trimmed.substring(7)}" else trimmed
}

private fun JsonObject.text(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

private fun JsonObject.intValue(key: String): Int? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
