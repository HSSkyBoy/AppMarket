package top.app.market.data.remote.googleplay

import kotlinx.coroutines.runBlocking
import top.app.market.data.platform.createHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GooglePlayProtocolTest {

    @Test
    fun liveSearchAndDetailWhenEnabled() {
        if (System.getenv("LIVE_GOOGLE_PLAY") != "true" && System.getProperty("liveGooglePlay") != "true") return
        val client = createHttpClient()
        try {
            val config = GooglePlayConfig()
            val sessions = GooglePlaySessionProvider(client, config)
            val api = GooglePlayApi(client, sessions, config)
            runBlocking {
                val page = api.search("telegram", 0)
                println("LIVE search(telegram): count=${page.items.size}, first=${page.items.firstOrNull()}")
                assertTrue(page.items.isNotEmpty(), "Expected non-empty Google Play search results")
                assertTrue(page.items.any { it.icon.isNotBlank() }, "Expected non-blank icons")

                val page2 = api.search("微信", 0)
                println("LIVE search(微信): count=${page2.items.size}, first=${page2.items.firstOrNull()}")
                assertTrue(page2.items.isNotEmpty(), "Expected non-empty Chinese search results")

                val detail = api.appDetail("com.tencent.mm")
                println("LIVE appDetail(com.tencent.mm): title=${detail.app.displayName}, vn=${detail.app.versionName}, vc=${detail.app.versionCode}, size=${detail.app.apkSize}, icon=${detail.app.icon.take(40)}, screenshots=${detail.screenshots.size}")
                assertEquals("com.tencent.mm", detail.app.packageName)
                assertTrue(detail.app.icon.isNotBlank(), "Expected detail icon")
                assertTrue(detail.screenshots.isNotEmpty(), "Expected detail screenshots")
            }
        } finally {
            client.close()
        }
    }

    @Test
    fun parseSkipsProto2GroupWireTypesInsideImageMessage() {
        // Image { imageType = 4; group Dimension(2) { width(3)=512; height(4)=512 }; imageUrl(5) = "https://..." }
        val imageBytes = buildList<Byte> {
            // field 1 (varint) = 4
            add(0x08); add(0x04)
            // field 2 START_GROUP (tag = (2 << 3) | 3 = 0x13)
            add(0x13)
            // field 3 (varint) = 512 (0x80, 0x04)
            add(0x18); add(0x80.toByte()); add(0x04)
            // field 4 (varint) = 512 (0x80, 0x04)
            add(0x20); add(0x80.toByte()); add(0x04)
            // field 2 END_GROUP (tag = (2 << 3) | 4 = 0x14)
            add(0x14)
            // field 5 (string) = "https://play-lh.googleusercontent.com/icon"
            val url = "https://play-lh.googleusercontent.com/icon".encodeToByteArray()
            add(0x2A); add(url.size.toByte())
            addAll(url.toList())
        }.toByteArray()

        val parsed = PbMessage.parse(imageBytes)
        assertEquals(4L, parsed.long(1))
        assertEquals("https://play-lh.googleusercontent.com/icon", parsed.str(5))
    }

    @Test
    fun parsePlayWebSearchPackagesExtractsUniqueOrderedPackageNames() {
        val html = """
            <a href="/store/apps/details?id=com.tencent.mm">WeChat</a>
            <a href="/store/apps/details?id=com.tencent.mm">WeChat duplicate</a>
            <a href="/store/apps/details?id=org.telegram.messenger">Telegram</a>
            <a href="/store/apps/details?id=invalid">Invalid</a>
            <a href="/store/apps/details?id=com.spotify.music">Spotify</a>
        """.trimIndent()

        assertEquals(
            listOf("com.tencent.mm", "org.telegram.messenger", "com.spotify.music"),
            parsePlayWebSearchPackages(html),
        )
    }

    @Test
    fun parseGooglePlayDetailDocReadsPayloadField1DetailsField2DocField4() {
        val iconWithGroup = buildList<Byte> {
            add(0x08); add(0x04)
            add(0x13); add(0x18); add(0x40); add(0x14)
            val url = "https://example.com/icon.png".encodeToByteArray()
            add(0x2A); add(url.size.toByte())
            addAll(url.toList())
        }.toByteArray()

        val appDetails = PbWriter().apply {
            string(1, "WeChat")
            varint(3, 3204L)
            string(4, "8.0.80")
            varint(9, 397_345_841L)
            string(14, "com.tencent.mm")
            string(15, "新特性：<br>- 修复问题")
            varint(53, 100_000_000L)
        }.toByteArray()

        val detailsContainer = PbWriter().apply {
            bytes(1, appDetails)
        }.toByteArray()

        val docBytes = PbWriter().apply {
            string(1, "com.tencent.mm")
            string(5, "WeChat")
            string(6, "WeChat")
            string(7, "Desc")
            bytes(10, iconWithGroup)
            bytes(13, detailsContainer)
        }.toByteArray()

        val detailsResponse = PbWriter().apply {
            bytes(4, docBytes)
        }.toByteArray()

        val payload = PbWriter().apply {
            bytes(2, detailsResponse)
        }.toByteArray()

        val wrapper = PbWriter().apply {
            bytes(1, payload)
        }.toByteArray()

        val doc = parseGooglePlayDetailDoc(PbMessage.parse(wrapper))
        assertNotNull(doc)
        assertEquals("com.tencent.mm", doc.packageName)
        assertEquals("WeChat", doc.title)
        assertEquals(3204L, doc.versionCode)
        assertEquals("8.0.80", doc.versionName)
        assertEquals("https://example.com/icon.png", doc.icon)
        assertEquals(397_345_841L, doc.size)
        assertEquals(100_000_000L, doc.downloadCount)
        assertEquals("新特性：\n- 修复问题", doc.changeLog)
    }

    @Test
    fun parseGooglePlayDeliveryResponseUsesSplitField5UrlInsteadOfField4Sha1() {
        val splitWithSha1AndUrl = PbWriter().apply {
            string(1, "config.arm64_v8a")
            varint(2, 12_345_678L)
            string(4, "abc123sha1base64value")
            string(5, "https://play-fe.googleapis.com/download/split-arm64.apk")
            string(9, "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef")
        }.toByteArray()

        val splitMissingUrl = PbWriter().apply {
            string(1, "config.missing_url")
            varint(2, 1_000L)
            string(4, "onlySha1PresentNoUrl")
        }.toByteArray()

        val cookie = PbWriter().apply {
            string(1, "MarketDA")
            string(2, "token123")
        }.toByteArray()

        val deliveryData = PbWriter().apply {
            varint(1, 50_000_000L)
            string(3, "https://play-fe.googleapis.com/download/base.apk")
            bytes(5, cookie)
            bytes(15, splitWithSha1AndUrl)
            bytes(15, splitMissingUrl)
            string(19, "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210")
        }.toByteArray()

        val deliveryResponse = PbWriter().apply {
            varint(1, 1L)
            bytes(2, deliveryData)
        }.toByteArray()

        val payload = PbWriter().apply {
            bytes(21, deliveryResponse)
        }.toByteArray()

        val wrapper = PbWriter().apply {
            bytes(1, payload)
        }.toByteArray()

        val parsed = parseGooglePlayDeliveryResponse(PbMessage.parse(wrapper))
        assertNotNull(parsed)
        assertEquals(1L, parsed.status)
        val delivery = parsed.delivery
        assertNotNull(delivery)
        assertEquals("https://play-fe.googleapis.com/download/base.apk", delivery.baseUrl)
        assertEquals(50_000_000L, delivery.baseSize)
        assertEquals("fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210", delivery.sha256)
        assertEquals(1, delivery.splits.size)
        assertEquals("config.arm64_v8a", delivery.splits[0].name)
        assertEquals("https://play-fe.googleapis.com/download/split-arm64.apk", delivery.splits[0].url)
        assertEquals(12_345_678L, delivery.splits[0].size)
        assertEquals("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", delivery.splits[0].sha256)
        assertEquals(listOf("MarketDA" to "token123"), delivery.cookies)
    }

    @Test
    fun parseGooglePlayBuyDeliveryTokenExtractsField55() {
        val buyResponse = PbWriter().apply {
            string(55, "encoded-dtok-value")
        }.toByteArray()
        val payload = PbWriter().apply {
            bytes(4, buyResponse)
        }.toByteArray()
        val wrapper = PbWriter().apply {
            bytes(1, payload)
        }.toByteArray()

        assertEquals("encoded-dtok-value", parseGooglePlayBuyDeliveryToken(PbMessage.parse(wrapper)))
    }
}
