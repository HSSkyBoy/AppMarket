package top.app.market.domain.model.installer

/** 特权安装器（Root / Shizuku）不可用或权限撤销时的自动回退策略。 */
enum class InstallerFallbackMode(val key: String) {
    NONE("none"),
    STANDARD("standard"),
    THIRD_PARTY("third_party");

    companion object {
        val Default: InstallerFallbackMode = STANDARD

        fun fromKey(key: String?): InstallerFallbackMode = when (key) {
            NONE.key -> NONE
            STANDARD.key -> STANDARD
            THIRD_PARTY.key -> THIRD_PARTY
            else -> Default
        }
    }
}
