package top.app.market.platform

import coil3.PlatformContext
import coil3.asImage
import coil3.disk.DiskCache

internal actual fun imageDiskCache(context: PlatformContext): DiskCache? = null

internal actual fun coil3.ComponentRegistry.Builder.registerPlatformImageFetchers() {
    add(InstalledAppIconFetcherFactory())
}

private class InstalledAppIconFetcherFactory : coil3.fetch.Fetcher.Factory<coil3.Uri> {
    override fun create(
        data: coil3.Uri,
        options: coil3.request.Options,
        imageLoader: coil3.ImageLoader,
    ): coil3.fetch.Fetcher? {
        if (data.scheme != INSTALLED_APP_ICON_SCHEME) return null
        val packageName = data.authority?.takeIf { it.isNotBlank() }
            ?: data.path?.trimStart('/')?.takeIf { it.isNotBlank() }
            ?: return null
        return InstalledAppIconFetcher(
            appContext = options.context.applicationContext,
            packageName = packageName,
        )
    }
}

private class InstalledAppIconFetcher(
    private val appContext: android.content.Context,
    private val packageName: String,
) : coil3.fetch.Fetcher {
    override suspend fun fetch(): coil3.fetch.FetchResult? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val drawable = runCatching { appContext.packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return@withContext null
        coil3.fetch.ImageFetchResult(
            image = drawable.asImage(),
            isSampled = false,
            dataSource = coil3.decode.DataSource.DISK,
        )
    }
}
