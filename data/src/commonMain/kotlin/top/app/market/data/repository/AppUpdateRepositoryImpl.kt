package top.app.market.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.update.AppReleaseInfo
import top.app.market.domain.repository.AppUpdateRepository

class AppUpdateRepositoryImpl(
    private val client: HttpClient,
    private val json: Json,
) : AppUpdateRepository {

    override suspend fun checkForUpdate(currentVersionName: String): AppReleaseInfo? = withContext(Dispatchers.IO) {
        val response = client.get(GITHUB_API_URL) {
            header("Accept", "application/vnd.github+json")
            header("User-Agent", "AppMarket-App")
        }
        if (!response.status.isSuccess()) {
            throw MarketException("GitHub API HTTP ${response.status.value}")
        }
        val bodyText = response.bodyAsText()
        parseLatestRelease(bodyText, currentVersionName, json)
    }

    companion object {
        private const val GITHUB_API_URL = "https://api.github.com/repos/HSSkyBoy/AppMarket/releases/latest"
        private const val MIRROR_PREFIX = "https://gh-proxy.com/"

        internal fun parseLatestRelease(
            bodyText: String,
            currentVersionName: String,
            json: Json,
        ): AppReleaseInfo? {
            val root = json.parseToJsonElement(bodyText) as? JsonObject
                ?: throw MarketException("Invalid GitHub API response")

            val tagName = (root["tag_name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val cleanRemoteVersion = tagName.trimStart('v', 'V')
            val cleanLocalVersion = currentVersionName.trimStart('v', 'V')

            if (cleanRemoteVersion.isBlank() || !isNewerVersion(cleanRemoteVersion, cleanLocalVersion)) {
                return null
            }

            val htmlUrl = (root["html_url"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            var apkUrl = htmlUrl
            val assets = root["assets"] as? JsonArray
            if (assets != null) {
                for (element in assets) {
                    val asset = element as? JsonObject ?: continue
                    val name = (asset["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val downloadUrl = (asset["browser_download_url"] as? JsonPrimitive)?.contentOrNull
                        if (!downloadUrl.isNullOrBlank()) {
                            apkUrl = downloadUrl
                            break
                        }
                    }
                }
            }

            val mirrorDownloadUrl = if (apkUrl.startsWith("http://") || apkUrl.startsWith("https://")) {
                "$MIRROR_PREFIX$apkUrl"
            } else {
                apkUrl
            }

            return AppReleaseInfo(
                versionName = cleanRemoteVersion,
                releaseNotes = (root["body"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                downloadUrl = apkUrl,
                mirrorDownloadUrl = mirrorDownloadUrl,
                htmlUrl = htmlUrl,
            )
        }

        internal fun isNewerVersion(remote: String, local: String): Boolean {
            val remoteParts = remote.trimStart('v', 'V').split(".").mapNotNull { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull()
            }
            val localParts = local.trimStart('v', 'V').split(".").mapNotNull { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull()
            }
            val maxLength = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLength) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }
}
