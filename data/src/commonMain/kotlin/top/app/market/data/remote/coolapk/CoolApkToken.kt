package top.app.market.data.remote.coolapk

import top.app.market.data.platform.md5
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random

private const val COOLAPK_APP_ID = "com.coolapk.market"
private const val COOLAPK_APP_SALT = "c67ef5943784d09750dcfbb31020f0ab"
private const val HEX_DIGITS = "0123456789abcdef"

@OptIn(ExperimentalEncodingApi::class)
internal fun generateCoolApkToken(deviceId: String, timestampSeconds: Long): String {
    val md5Ts = md5Hex(timestampSeconds.toString())
    val raw = "token://$COOLAPK_APP_ID/$COOLAPK_APP_SALT?$md5Ts${'$'}$deviceId&$COOLAPK_APP_ID"
    val encoded = Base64.encode(raw.encodeToByteArray())
    val digest = md5Hex(encoded)
    return "$digest${deviceId}0x${timestampSeconds.toString(16)}"
}

internal fun randomCoolApkDeviceId(): String {
    val bytes = Random.Default.nextBytes(16)
    bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x40).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
    val hex = bytes.toLowerHex()
    return buildString(36) {
        append(hex, 0, 8)
        append('-')
        append(hex, 8, 12)
        append('-')
        append(hex, 12, 16)
        append('-')
        append(hex, 16, 20)
        append('-')
        append(hex, 20, 32)
    }
}

internal fun md5Hex(text: String): String = md5(text.encodeToByteArray()).toLowerHex()

private fun ByteArray.toLowerHex(): String {
    val chars = CharArray(size * 2)
    for (i in indices) {
        val value = this[i].toInt() and 0xFF
        chars[i * 2] = HEX_DIGITS[value ushr 4]
        chars[i * 2 + 1] = HEX_DIGITS[value and 0x0F]
    }
    return chars.concatToString()
}
