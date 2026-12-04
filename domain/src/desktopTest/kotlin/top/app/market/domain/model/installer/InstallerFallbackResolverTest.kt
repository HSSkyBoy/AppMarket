package top.app.market.domain.model.installer

import top.app.market.domain.model.install.InstallFailureCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InstallerFallbackResolverTest {

    @Test
    fun shizukuFailuresFallBackToStandardOrThirdParty() {
        val codes = listOf(
            InstallFailureCode.SHIZUKU_UNAVAILABLE,
            InstallFailureCode.SHIZUKU_PERMISSION_DENIED,
        )
        for (code in codes) {
            assertEquals(
                InstallerFallbackTarget.Standard,
                InstallerFallbackResolver.resolve(
                    primaryMode = InstallerMode.SHIZUKU,
                    failureCode = code,
                    fallbackMode = InstallerFallbackMode.STANDARD,
                    fallbackThirdPartyPackage = "",
                    isThirdPartyAvailable = { false },
                ),
            )
            assertEquals(
                InstallerFallbackTarget.ThirdParty("com.rosan.installer.x"),
                InstallerFallbackResolver.resolve(
                    primaryMode = InstallerMode.SHIZUKU,
                    failureCode = code,
                    fallbackMode = InstallerFallbackMode.THIRD_PARTY,
                    fallbackThirdPartyPackage = "com.rosan.installer.x",
                    isThirdPartyAvailable = { it == "com.rosan.installer.x" },
                ),
            )
            assertNull(
                InstallerFallbackResolver.resolve(
                    primaryMode = InstallerMode.SHIZUKU,
                    failureCode = code,
                    fallbackMode = InstallerFallbackMode.NONE,
                    fallbackThirdPartyPackage = "com.rosan.installer.x",
                    isThirdPartyAvailable = { true },
                ),
            )
        }
    }

    @Test
    fun rootUnavailableFallsBackAccordingToPreference() {
        assertEquals(
            InstallerFallbackTarget.Standard,
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.ROOT,
                failureCode = InstallFailureCode.ROOT_UNAVAILABLE,
                fallbackMode = InstallerFallbackMode.STANDARD,
                fallbackThirdPartyPackage = "",
                isThirdPartyAvailable = { false },
            ),
        )
        assertEquals(
            InstallerFallbackTarget.ThirdParty("com.example.installer"),
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.ROOT,
                failureCode = InstallFailureCode.ROOT_UNAVAILABLE,
                fallbackMode = InstallerFallbackMode.THIRD_PARTY,
                fallbackThirdPartyPackage = "com.example.installer",
                isThirdPartyAvailable = { true },
            ),
        )
        assertNull(
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.ROOT,
                failureCode = InstallFailureCode.ROOT_UNAVAILABLE,
                fallbackMode = InstallerFallbackMode.NONE,
                fallbackThirdPartyPackage = "com.example.installer",
                isThirdPartyAvailable = { true },
            ),
        )
    }

    @Test
    fun unavailableThirdPartyFallbackDegradesToStandard() {
        assertEquals(
            InstallerFallbackTarget.Standard,
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.ROOT,
                failureCode = InstallFailureCode.ROOT_UNAVAILABLE,
                fallbackMode = InstallerFallbackMode.THIRD_PARTY,
                fallbackThirdPartyPackage = "com.removed.installer",
                isThirdPartyAvailable = { false },
            ),
        )
        assertEquals(
            InstallerFallbackTarget.Standard,
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.SHIZUKU,
                failureCode = InstallFailureCode.SHIZUKU_UNAVAILABLE,
                fallbackMode = InstallerFallbackMode.THIRD_PARTY,
                fallbackThirdPartyPackage = "",
                isThirdPartyAvailable = { true },
            ),
        )
    }

    @Test
    fun nonPrivilegedErrorsOrModesNeverTriggerFallback() {
        assertNull(
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.SHIZUKU,
                failureCode = InstallFailureCode.NETWORK,
                fallbackMode = InstallerFallbackMode.STANDARD,
                fallbackThirdPartyPackage = "",
                isThirdPartyAvailable = { false },
            ),
        )
        assertNull(
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.ROOT,
                failureCode = InstallFailureCode.INTEGRITY,
                fallbackMode = InstallerFallbackMode.STANDARD,
                fallbackThirdPartyPackage = "",
                isThirdPartyAvailable = { false },
            ),
        )
        assertNull(
            InstallerFallbackResolver.resolve(
                primaryMode = InstallerMode.STANDARD,
                failureCode = InstallFailureCode.UNKNOWN_SOURCES_PERMISSION,
                fallbackMode = InstallerFallbackMode.THIRD_PARTY,
                fallbackThirdPartyPackage = "com.example.installer",
                isThirdPartyAvailable = { true },
            ),
        )
    }

    @Test
    fun fallbackModeFromKeyDefaultsToStandard() {
        assertEquals(InstallerFallbackMode.STANDARD, InstallerFallbackMode.fromKey(null))
        assertEquals(InstallerFallbackMode.STANDARD, InstallerFallbackMode.fromKey("unknown"))
        assertEquals(InstallerFallbackMode.NONE, InstallerFallbackMode.fromKey("none"))
        assertEquals(InstallerFallbackMode.STANDARD, InstallerFallbackMode.fromKey("standard"))
        assertEquals(InstallerFallbackMode.THIRD_PARTY, InstallerFallbackMode.fromKey("third_party"))
    }
}
