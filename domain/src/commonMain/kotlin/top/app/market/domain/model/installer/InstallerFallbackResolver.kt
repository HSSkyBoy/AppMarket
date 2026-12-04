package top.app.market.domain.model.installer

import top.app.market.domain.model.install.InstallFailureCode

sealed interface InstallerFallbackTarget {
    data object Standard : InstallerFallbackTarget
    data class ThirdParty(val packageName: String) : InstallerFallbackTarget
}

/**
 * 决定 Root / Shizuku 不可用或权限被撤销时的回退目标。
 * 非特权模式或非权限类错误（如网络/存储/校验失败）不会触发回退；
 * 当配置的第三方回退安装器已不可用时，兜底回退到系统安装器。
 */
object InstallerFallbackResolver {
    fun isEligibleFailure(primaryMode: InstallerMode, failureCode: InstallFailureCode): Boolean = when (primaryMode) {
        InstallerMode.SHIZUKU ->
            failureCode == InstallFailureCode.SHIZUKU_UNAVAILABLE ||
                failureCode == InstallFailureCode.SHIZUKU_PERMISSION_DENIED

        InstallerMode.ROOT -> failureCode == InstallFailureCode.ROOT_UNAVAILABLE
        InstallerMode.STANDARD, InstallerMode.THIRD_PARTY -> false
    }

    fun resolve(
        primaryMode: InstallerMode,
        failureCode: InstallFailureCode,
        fallbackMode: InstallerFallbackMode,
        fallbackThirdPartyPackage: String,
        isThirdPartyAvailable: (String) -> Boolean,
    ): InstallerFallbackTarget? {
        if (!isEligibleFailure(primaryMode, failureCode)) return null
        return when (fallbackMode) {
            InstallerFallbackMode.NONE -> null
            InstallerFallbackMode.STANDARD -> InstallerFallbackTarget.Standard
            InstallerFallbackMode.THIRD_PARTY -> {
                val targetPackage = fallbackThirdPartyPackage.trim()
                if (targetPackage.isNotBlank() && isThirdPartyAvailable(targetPackage)) {
                    InstallerFallbackTarget.ThirdParty(targetPackage)
                } else {
                    InstallerFallbackTarget.Standard
                }
            }
        }
    }
}
