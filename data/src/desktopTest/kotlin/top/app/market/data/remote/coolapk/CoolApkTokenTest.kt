package top.app.market.data.remote.coolapk

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoolApkTokenTest {

    @Test
    fun generatesDeterministicValidV6TokenFormat() {
        val deviceId = "12345678-1234-4123-8123-123456789abc"
        val ts = 1700000000L

        val actual = generateCoolApkToken(deviceId, ts)

        // Independent JDK reference calculation
        val md5Ts = jdkMd5Hex(ts.toString())
        val raw = "token://com.coolapk.market/c67ef5943784d09750dcfbb31020f0ab?$md5Ts$$deviceId&com.coolapk.market"
        val b64 = Base64.getEncoder().encodeToString(raw.toByteArray(StandardCharsets.UTF_8))
        val expected = jdkMd5Hex(b64) + deviceId + "0x" + ts.toString(16)

        assertEquals(expected, actual)
        assertTrue(actual.endsWith("${deviceId}0x${ts.toString(16)}"))
        assertEquals(32 + deviceId.length + 2 + ts.toString(16).length, actual.length)
    }

    @Test
    fun randomDeviceIdHasUuidV4Shape() {
        val id = randomCoolApkDeviceId()
        assertTrue(
            Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$").matches(id),
            "Unexpected UUID format: $id",
        )
    }

    private fun jdkMd5Hex(input: String): String =
        MessageDigest.getInstance("MD5")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
