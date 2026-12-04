package top.app.market.ui.navigation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val MAX_PREVIEW_ENTRIES = 24
private const val MAX_DETAIL_ENTRIES = 32
private const val DETAIL_CACHE_TTL_MS = 3 * 60 * 1000L
private const val MAX_PREFETCH_BATCH = 6
private const val PREFETCH_CONCURRENCY = 2

private data class DetailCacheKey(
    val source: AppSource,
    val packageName: String,
    val appId: Long,
)

private data class CachedDetailEntry(
    val detail: AppDetail,
    val storedAtMs: Long,
)

/**
 * Coordinates two detail-open optimizations:
 * 1. Instant preview handoff: keeps the [MarketAppInfo] already available in list rows so
 *    [AppDetailViewModel] can render the header and metadata on frame 1 without waiting on network.
 * 2. Bounded background prefetch: warms full [AppDetail] payloads for currently visible list items
 *    with concurrency limits, TTL expiry, and source capability gating.
 */
@OptIn(ExperimentalTime::class)
class AppDetailPreloadManager(
    private val sources: MarketSourceRepository,
    private val prefs: UpdatePreferencesRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val lock = Any()
    private val previewCache = LinkedHashMap<DetailCacheKey, MarketAppInfo>(MAX_PREVIEW_ENTRIES, 0.75f, true)
    private val detailCache = LinkedHashMap<DetailCacheKey, CachedDetailEntry>(MAX_DETAIL_ENTRIES, 0.75f, true)
    private val inFlight = HashSet<DetailCacheKey>()
    private val semaphore = Semaphore(PREFETCH_CONCURRENCY)

    fun rememberPreview(app: MarketAppInfo) {
        val key = keyOf(app.source, app.packageName, app.appId) ?: return
        synchronized(lock) {
            previewCache[key] = app
            trimToCapacity(previewCache, MAX_PREVIEW_ENTRIES)
        }
    }

    fun peekPreview(source: AppSource, packageName: String, appId: Long): MarketAppInfo? = synchronized(lock) {
        lookupKey(previewCache, source, packageName, appId)?.let { previewCache[it] }
    }

    fun getPrefetched(source: AppSource, packageName: String, appId: Long): AppDetail? = synchronized(lock) {
        val key = lookupKey(detailCache, source, packageName, appId) ?: return@synchronized null
        val entry = detailCache[key] ?: return@synchronized null
        if (nowMs() - entry.storedAtMs > DETAIL_CACHE_TTL_MS) {
            detailCache.remove(key)
            return@synchronized null
        }
        entry.detail
    }

    fun putDetail(detail: AppDetail) {
        val app = detail.app
        val key = keyOf(app.source, app.packageName, app.appId) ?: return
        synchronized(lock) {
            detailCache[key] = CachedDetailEntry(detail, nowMs())
            trimToCapacity(detailCache, MAX_DETAIL_ENTRIES)
        }
    }

    fun prefetchVisible(apps: List<MarketAppInfo>) {
        if (!prefs.prefetchAppDetails.value || apps.isEmpty()) return
        val candidates = apps.asSequence()
            .filter { it.source.capabilities.supportsBackgroundPrefetch }
            .filter { it.packageName.isNotBlank() || it.appId > 0L }
            .take(MAX_PREFETCH_BATCH)
            .toList()

        for (app in candidates) {
            val key = keyOf(app.source, app.packageName, app.appId) ?: continue
            val shouldFetch = synchronized(lock) {
                val existing = detailCache[key]
                val fresh = existing != null && (nowMs() - existing.storedAtMs <= DETAIL_CACHE_TTL_MS)
                if (fresh) false else inFlight.add(key)
            }
            if (!shouldFetch) continue
            rememberPreview(app)

            scope.launch {
                try {
                    semaphore.withPermit {
                        if (!prefs.prefetchAppDetails.value) return@withPermit
                        val detail = sources.appDetail(
                            source = app.source,
                            appId = app.appId,
                            packageName = app.packageName,
                            externalQuery = null,
                        )
                        putDetail(detail)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Best-effort prefetch must never surface errors or disturb foreground flows.
                } finally {
                    synchronized(lock) { inFlight.remove(key) }
                }
            }
        }
    }

    private fun keyOf(source: AppSource, packageName: String, appId: Long): DetailCacheKey? {
        val normalizedPkg = packageName.trim().lowercase()
        if (normalizedPkg.isBlank() && appId <= 0L) return null
        return DetailCacheKey(source, normalizedPkg, appId.coerceAtLeast(0L))
    }

    private fun <V> lookupKey(
        map: Map<DetailCacheKey, V>,
        source: AppSource,
        packageName: String,
        appId: Long,
    ): DetailCacheKey? {
        val exact = keyOf(source, packageName, appId)
        if (exact != null && map.containsKey(exact)) return exact
        val normalizedPkg = packageName.trim().lowercase()
        if (normalizedPkg.isNotBlank()) {
            map.keys.lastOrNull { it.source == source && it.packageName == normalizedPkg }?.let { return it }
        }
        if (appId > 0L) {
            map.keys.lastOrNull { it.source == source && it.appId == appId }?.let { return it }
        }
        return null
    }

    private fun <K, V> trimToCapacity(map: LinkedHashMap<K, V>, maxEntries: Int) {
        while (map.size > maxEntries) {
            val eldestKey = map.entries.firstOrNull()?.key ?: break
            map.remove(eldestKey)
        }
    }
}
