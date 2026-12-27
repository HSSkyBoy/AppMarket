package top.app.market

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.domain.model.install.InstallUserAction
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemeColorSource
import top.app.market.domain.model.theme.ThemeColorSpec
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.InstallerPreferencesRepository
import top.app.market.domain.repository.ProfileRepository
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.ApplyPredictiveBackPreference
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.confirm
import top.app.market.resources.go_to_settings
import top.app.market.resources.install_failed_title
import top.app.market.resources.install_permission_message
import top.app.market.resources.install_permission_settings_unavailable
import top.app.market.resources.install_permission_title
import top.app.market.resources.installer_delta_fallback_toast
import top.app.market.ui.component.AppUpdateDialog
import top.app.market.ui.component.liquid.LiquidGlassBackdrop
import top.app.market.ui.navigation.AppNavigation
import top.app.market.ui.theme.LocalEnableBlur
import top.app.market.ui.theme.LocalEnableFloatingBottomBar
import top.app.market.ui.theme.LocalEnableFloatingBottomBarBlur
import top.app.market.ui.theme.LocalEnableLiquidGlass
import top.app.market.ui.theme.LocalEnableNavigationBadge
import top.app.market.ui.theme.LocalLiquidGlassBackdrop
import top.app.market.ui.theme.LocalLiquidGlassStrength
import top.app.market.ui.util.AppLocaleProvider
import top.app.market.ui.util.LocalStripAppNameSubtitle
import top.app.market.viewmodel.AppUpdateViewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.theme.ThemeColorSpec as COUIColorSpec
import io.github.suqi8.coui.kmp.theme.ThemePaletteStyle as COUIPaletteStyle
import io.github.suqi8.coui.kmp.window.WindowDialog

@Composable
fun App(
    externalDetailLink: MarketLink? = null,
    externalDetailQuery: String? = null,
    onExternalDetailConsumed: (MarketLink) -> Unit = {},
    externalSearchKeyword: String? = null,
    onExternalSearchConsumed: (String) -> Unit = {},
    externalOpenDownloads: Boolean = false,
    onExternalDownloadsConsumed: () -> Unit = {},
) {
    val profileStore = koinInject<ProfileRepository>()
    val downloads = koinInject<DownloadRepository>()
    val uiPlatform = koinInject<UiPlatform>()
    val updatePrefs = koinInject<UpdatePreferencesRepository>()
    val themePrefs = koinInject<ThemePreferencesRepository>()
    val appLanguage by themePrefs.appLanguage.collectAsStateWithLifecycle()
    val themeColorMode by themePrefs.colorMode.collectAsStateWithLifecycle()
    val themeColorSource by themePrefs.colorSource.collectAsStateWithLifecycle()
    val themeSeedColor by themePrefs.seedColor.collectAsStateWithLifecycle()
    val themePaletteStyle by themePrefs.paletteStyle.collectAsStateWithLifecycle()
    val themeColorSpec by themePrefs.colorSpec.collectAsStateWithLifecycle()
    val amoledDark by themePrefs.amoledDark.collectAsStateWithLifecycle()
    val enableBlur by themePrefs.enableBlur.collectAsStateWithLifecycle()
    val enableFloatingBottomBar by themePrefs.enableFloatingBottomBar.collectAsStateWithLifecycle()
    val enableFloatingBottomBarBlur by themePrefs.enableFloatingBottomBarBlur.collectAsStateWithLifecycle()
    val enableLiquidGlass by themePrefs.enableLiquidGlass.collectAsStateWithLifecycle()
    val liquidGlassStrength by themePrefs.liquidGlassStrength.collectAsStateWithLifecycle()
    val liquidGlassBackground by themePrefs.liquidGlassBackground.collectAsStateWithLifecycle()
    val enableNavigationBadge by themePrefs.enableNavigationBadge.collectAsStateWithLifecycle()
    val enablePredictiveBack by themePrefs.enablePredictiveBack.collectAsStateWithLifecycle()
    val pageScale by themePrefs.pageScale.collectAsStateWithLifecycle()
    val stripAppNameSubtitle by updatePrefs.stripAppNameSubtitle.collectAsStateWithLifecycle()
    val pendingUserAction by downloads.pendingUserAction.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val failureMessage = (pendingUserAction as? InstallUserAction.InstallationFailed)?.message
    var retainedFailureMessage by remember { mutableStateOf("") }
    LaunchedEffect(failureMessage) {
        if (failureMessage != null) retainedFailureMessage = failureMessage
    }
    val settingsUnavailableMessage = stringResource(Res.string.install_permission_settings_unavailable)
    val installerPrefs = koinInject<InstallerPreferencesRepository>()
    val appUpdateViewModel = koinViewModel<AppUpdateViewModel>()
    val newRelease by appUpdateViewModel.newRelease.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(Unit) {
        appUpdateViewModel.checkForUpdate(misc.VersionInfo.VERSION_NAME, manual = false)
    }
    LaunchedEffect(Unit) {
        downloads.deltaFallbacks.collect { fallback ->
            if (!installerPrefs.deltaFallbackNoticeEnabled()) return@collect
            uiPlatform.showToast(
                getString(Res.string.installer_delta_fallback_toast, fallback.artifactName, fallback.reason)
            )
        }
    }
    LaunchedEffect(Unit) { runCatching { profileStore.syncFromServerIfDue() } }
    val controller = remember(themeColorMode, themeColorSource, themeSeedColor, themePaletteStyle, themeColorSpec) {
        val darkMode = when (themeColorMode) {
            ThemeColorMode.SYSTEM -> ColorSchemeMode.System
            ThemeColorMode.LIGHT -> ColorSchemeMode.Light
            ThemeColorMode.DARK -> ColorSchemeMode.Dark
        }
        val monetMode = when (themeColorMode) {
            ThemeColorMode.SYSTEM -> ColorSchemeMode.MonetSystem
            ThemeColorMode.LIGHT -> ColorSchemeMode.MonetLight
            ThemeColorMode.DARK -> ColorSchemeMode.MonetDark
        }
        val paletteStyle = when (themePaletteStyle) {
            ThemePaletteStyle.TONAL_SPOT -> COUIPaletteStyle.TonalSpot
            ThemePaletteStyle.NEUTRAL -> COUIPaletteStyle.Neutral
            ThemePaletteStyle.VIBRANT -> COUIPaletteStyle.Vibrant
            ThemePaletteStyle.EXPRESSIVE -> COUIPaletteStyle.Expressive
            ThemePaletteStyle.RAINBOW -> COUIPaletteStyle.Rainbow
            ThemePaletteStyle.FRUIT_SALAD -> COUIPaletteStyle.FruitSalad
            ThemePaletteStyle.MONOCHROME -> COUIPaletteStyle.Monochrome
            ThemePaletteStyle.FIDELITY -> COUIPaletteStyle.Fidelity
            ThemePaletteStyle.CONTENT -> COUIPaletteStyle.Content
        }
        val colorSpec = when (themeColorSpec) {
            ThemeColorSpec.SPEC_2021 -> COUIColorSpec.Spec2021
            ThemeColorSpec.SPEC_2025 -> COUIColorSpec.Spec2025
        }
        return@remember when (themeColorSource) {
            ThemeColorSource.DEFAULT -> ThemeController(
                colorSchemeMode = darkMode,
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
            )

            else -> ThemeController(
                colorSchemeMode = monetMode,
                keyColor = Color(themeSeedColor ?: DEFAULT_SEED_COLOR),
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
            )
        }
    }
    ApplyPredictiveBackPreference(enablePredictiveBack)
    AppLocaleProvider(localeTag = appLanguage) {
        val systemDark = isSystemInDarkTheme()
        val themeIsDark = when (controller.colorSchemeMode) {
            ColorSchemeMode.Dark, ColorSchemeMode.MonetDark -> true
            ColorSchemeMode.Light, ColorSchemeMode.MonetLight -> false
            ColorSchemeMode.System, ColorSchemeMode.MonetSystem -> systemDark
        }
        val baseColors = controller.currentColors()
        val themeColors = when {
            // 液态玻璃开启时让页面底色透明，露出根部的液态玻璃装饰背景，卡片/底栏/弹层在上方折射它
            enableLiquidGlass -> baseColors.copy(
                background = Color.Transparent,
                backgroundWithCard = Color.Transparent,
            )

            amoledDark && themeIsDark -> baseColors.copy(
                // 只將底層與頂/底欄背景設為純黑，保留 COUI 原生浮層與半透明卡片層次
                background = Color.Black,
                backgroundWithCard = Color.Black,
                backgroundElevated = Color.Black,
                backgroundElevatedWithCard = Color.Black,
                bar = Color.Black,
                bottomBar = Color.Black,
            )

            else -> baseColors
        }
        COUITheme(colors = themeColors) {
            val systemDensity = LocalDensity.current
            val scaledDensity = remember(systemDensity, pageScale) {
                Density(systemDensity.density * pageScale, systemDensity.fontScale)
            }
            val liquidGlassBackdrop = rememberLayerBackdrop()
            Box(modifier = Modifier.fillMaxSize()) {
                if (enableLiquidGlass) {
                    LiquidGlassBackdrop(
                        background = liquidGlassBackground,
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(liquidGlassBackdrop),
                    )
                }
                CompositionLocalProvider(
                    LocalContentColor provides COUITheme.colorScheme.labelPrimary,
                    LocalStripAppNameSubtitle provides stripAppNameSubtitle,
                    LocalDensity provides scaledDensity,
                    LocalEnableBlur provides enableBlur,
                    LocalEnableFloatingBottomBar provides enableFloatingBottomBar,
                    LocalEnableFloatingBottomBarBlur provides enableFloatingBottomBarBlur,
                    LocalEnableNavigationBadge provides enableNavigationBadge,
                    LocalEnableLiquidGlass provides enableLiquidGlass,
                    LocalLiquidGlassStrength provides liquidGlassStrength,
                    LocalLiquidGlassBackdrop provides liquidGlassBackdrop.takeIf { enableLiquidGlass },
                ) {
                    AppNavigation(
                        appUpdateViewModel = appUpdateViewModel,
                        externalDetailLink = externalDetailLink,
                        externalDetailQuery = externalDetailQuery,
                        onExternalDetailConsumed = onExternalDetailConsumed,
                        externalSearchKeyword = externalSearchKeyword,
                        onExternalSearchConsumed = onExternalSearchConsumed,
                        externalOpenDownloads = externalOpenDownloads,
                        onExternalDownloadsConsumed = onExternalDownloadsConsumed,
                    )
                    InstallFailureDialog(
                        show = failureMessage != null,
                        message = failureMessage ?: retainedFailureMessage,
                        onDismiss = downloads::consumePendingUserAction,
                    )
                    UnknownSourcesPermissionDialog(
                        show = pendingUserAction == InstallUserAction.GrantUnknownSourcesPermission,
                        onDismiss = downloads::consumePendingUserAction,
                        onOpenSettings = {
                            downloads.consumePendingUserAction()
                            if (!uiPlatform.openUnknownSourcesSettings()) {
                                uiPlatform.showToast(settingsUnavailableMessage)
                            }
                        },
                    )
                    AppUpdateDialog(
                        releaseInfo = newRelease,
                        onDownload = { uriHandler.openUri(it) },
                        onDismiss = appUpdateViewModel::dismissUpdate,
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallFailureDialog(
    show: Boolean,
    message: String,
    onDismiss: () -> Unit,
) {
    WindowDialog(
        show = show,
        title = stringResource(Res.string.install_failed_title),
        onDismissRequest = onDismiss,
        customContent = {
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = message,
                    color = COUITheme.colorScheme.labelPrimary,
                    style = COUITheme.textStyles.bodyM,
                )
            }
        },
    ) {
        DialogButtonBar(
            negative = null,
            positive = DialogButtonBarAction(
                text = stringResource(Res.string.confirm),
                recommended = true,
                onClick = onDismiss,
            ),
        )
    }
}

@Composable
private fun UnknownSourcesPermissionDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    WindowDialog(
        show = show,
        title = stringResource(Res.string.install_permission_title),
        summary = stringResource(Res.string.install_permission_message),
        onDismissRequest = onDismiss,
    ) {
        DialogButtonBar(
            negative = DialogButtonBarAction(
                text = stringResource(Res.string.cancel),
                onClick = onDismiss,
            ),
            positive = DialogButtonBarAction(
                text = stringResource(Res.string.go_to_settings),
                recommended = true,
                onClick = onOpenSettings,
            ),
        )
    }
}

private const val DEFAULT_SEED_COLOR = 0xFF5B7CFFL
