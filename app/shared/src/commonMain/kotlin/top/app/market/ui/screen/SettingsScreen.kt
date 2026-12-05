package top.app.market.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.installer.InstallerFallbackMode
import top.app.market.domain.model.installer.InstallerMode
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemeColorSource
import top.app.market.domain.model.theme.ThemeColorSpec
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.isBlurSettingSupported
import top.app.market.platform.isPredictiveBackSupported
import top.app.market.resources.Res
import top.app.market.resources.about
import top.app.market.resources.about_summary
import top.app.market.resources.app_detail
import top.app.market.resources.cancel
import top.app.market.resources.device_profile
import top.app.market.resources.device_profile_summary
import top.app.market.resources.downloading_apps
import top.app.market.resources.downloading_apps_summary
import top.app.market.resources.installed_apps
import top.app.market.resources.installed_apps_summary
import top.app.market.resources.filter_quick_games
import top.app.market.resources.filter_quick_games_summary
import top.app.market.resources.filter_reservation_apps
import top.app.market.resources.filter_reservation_apps_summary
import top.app.market.resources.category_source
import top.app.market.resources.category_source_summary
import top.app.market.resources.focus_notification_optimization
import top.app.market.resources.general
import top.app.market.resources.home_page
import top.app.market.resources.home_page_summary
import top.app.market.resources.ignored_apps
import top.app.market.resources.ignored_apps_summary
import top.app.market.resources.installer_delta_fallback_notice
import top.app.market.resources.installer_delta_fallback_notice_summary
import top.app.market.resources.installer_delta_update
import top.app.market.resources.installer_delta_update_summary
import top.app.market.resources.installer_fallback
import top.app.market.resources.installer_fallback_none
import top.app.market.resources.installer_fallback_standard
import top.app.market.resources.installer_fallback_standard_summary
import top.app.market.resources.installer_fallback_third_party
import top.app.market.resources.installer_section
import top.app.market.resources.installer_auto_launch_confirm
import top.app.market.resources.installer_auto_launch_confirm_summary
import top.app.market.resources.installer_mode_default
import top.app.market.resources.installer_mode_root
import top.app.market.resources.installer_mode_shizuku
import top.app.market.resources.installer_mode_third_party
import top.app.market.resources.installer_mode_third_party_summary
import top.app.market.resources.installer_no_user_action
import top.app.market.resources.installer_no_user_action_summary
import top.app.market.resources.installer_save_to_downloads
import top.app.market.resources.installer_save_to_downloads_summary
import top.app.market.resources.installer_section_summary
import top.app.market.resources.language
import top.app.market.resources.language_en
import top.app.market.resources.language_summary
import top.app.market.resources.language_system
import top.app.market.resources.language_zh_cn
import top.app.market.resources.language_zh_hk
import top.app.market.resources.language_zh_tw
import top.app.market.resources.manual_update
import top.app.market.resources.manual_update_summary
import top.app.market.resources.nav_search
import top.app.market.resources.nav_settings
import top.app.market.resources.nav_today
import top.app.market.resources.nav_updates
import top.app.market.resources.remove_search_ads
import top.app.market.resources.remove_search_ads_summary
import top.app.market.resources.saved_packages
import top.app.market.resources.saved_packages_summary
import top.app.market.resources.search_sources
import top.app.market.resources.search_sources_summary
import top.app.market.resources.settings_search
import top.app.market.resources.settings_search_no_results
import top.app.market.resources.settings_section_download_install
import top.app.market.resources.show_app_comments
import top.app.market.resources.show_app_comments_summary
import top.app.market.resources.clipboard_link_detect
import top.app.market.resources.clipboard_link_detect_summary
import top.app.market.resources.show_promotions
import top.app.market.resources.show_promotions_summary
import top.app.market.resources.prefetch_app_details
import top.app.market.resources.prefetch_app_details_summary
import top.app.market.resources.show_same_developer
import top.app.market.resources.show_same_developer_summary
import top.app.market.resources.show_system_apps
import top.app.market.resources.show_system_apps_summary
import top.app.market.resources.strip_name_subtitle
import top.app.market.resources.strip_name_subtitle_summary
import top.app.market.resources.theme_color_source
import top.app.market.resources.theme_color_source_custom
import top.app.market.resources.theme_color_source_default
import top.app.market.resources.theme_color_source_default_summary
import top.app.market.resources.theme_color_source_monet
import top.app.market.resources.theme_color_source_monet_summary
import top.app.market.resources.theme_color_source_custom_summary
import top.app.market.resources.theme_amoled
import top.app.market.resources.theme_accent_color
import top.app.market.resources.theme_color_spec
import top.app.market.resources.theme_color_spec_2021
import top.app.market.resources.theme_color_spec_2025
import top.app.market.resources.theme_color_spec_unsupported
import top.app.market.resources.theme_dark_mode
import top.app.market.resources.theme_dark_mode_dark
import top.app.market.resources.theme_dark_mode_light
import top.app.market.resources.theme_dark_mode_system
import top.app.market.resources.theme_use_monet
import top.app.market.resources.theme_enable_blur
import top.app.market.resources.theme_enable_blur_summary
import top.app.market.resources.theme_enable_glass
import top.app.market.resources.theme_enable_glass_summary
import top.app.market.resources.theme_floating_bottom_bar
import top.app.market.resources.theme_floating_bottom_bar_summary
import top.app.market.resources.theme_navigation_badge
import top.app.market.resources.theme_navigation_badge_summary
import top.app.market.resources.theme_page_scale
import top.app.market.resources.theme_page_scale_summary
import top.app.market.resources.theme_palette_content
import top.app.market.resources.theme_palette_expressive
import top.app.market.resources.theme_palette_fidelity
import top.app.market.resources.theme_palette_fruit_salad
import top.app.market.resources.theme_palette_monochrome
import top.app.market.resources.theme_palette_neutral
import top.app.market.resources.theme_palette_rainbow
import top.app.market.resources.theme_palette_style
import top.app.market.resources.theme_palette_tonal_spot
import top.app.market.resources.theme_palette_vibrant
import top.app.market.resources.theme_predictive_back
import top.app.market.resources.theme_predictive_back_summary
import top.app.market.resources.theme
import top.app.market.resources.theme_summary
import top.app.market.domain.model.preference.FDroidMirror
import top.app.market.resources.fdroid_mirror
import top.app.market.resources.fdroid_mirror_nju
import top.app.market.resources.fdroid_mirror_official
import top.app.market.resources.fdroid_mirror_summary
import top.app.market.resources.fdroid_mirror_tuna
import top.app.market.resources.category_source
import top.app.market.resources.category_source_summary
import top.app.market.resources.today_source
import top.app.market.resources.today_source_summary
import top.app.market.resources.update_history
import top.app.market.resources.update_history_summary
import top.app.market.resources.update_source
import top.app.market.resources.update_source_summary
import top.app.market.resources.xiaomi_island_optimization
import top.app.market.resources.xiaomi_island_optimization_summary
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.CouiVerticalScrollBar
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.appSourceLabel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.InstallerSettingsUiState
import top.app.market.viewmodel.UpdatesUiState
import top.app.market.viewmodel.UpdatesViewModel
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.topAppBarSearchContent
import io.github.suqi8.coui.kmp.basic.topAppBarSearchResults
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.PreferenceCategoryDefaults
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun SettingsTab(
    updatesViewModel: UpdatesViewModel,
    installerSettingsViewModel: InstallerSettingsViewModel,
    bottomPadding: Dp,
    appManagementSupported: Boolean = true,
    isCurrentPage: Boolean = true,
    onNavigateDeviceProfile: () -> Unit,
    onNavigateInstaller: () -> Unit,
    onNavigateIgnored: () -> Unit,
    onNavigateManualUpdate: () -> Unit,
    onNavigateUpdateHistory: () -> Unit,
    onNavigateSavedPackages: () -> Unit,
    onNavigateDownloadingApps: () -> Unit,
    onNavigateInstalledApps: () -> Unit = {},
    onNavigateAbout: () -> Unit,
    onNavigateTheme: () -> Unit,
) {
    val themePreferences = koinInject<ThemePreferencesRepository>()
    val enabledTabs by themePreferences.enabledTabs.collectAsStateWithLifecycle()
    val appLanguage by themePreferences.appLanguage.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val installerState by installerSettingsViewModel.uiState.collectAsStateWithLifecycle()
    val homePage by updatesViewModel.homePage.collectAsStateWithLifecycle()
    val searchSources by updatesViewModel.searchSources.collectAsStateWithLifecycle()
    val todaySource by updatesViewModel.todaySource.collectAsStateWithLifecycle()
    val categorySource by updatesViewModel.categorySource.collectAsStateWithLifecycle()
    val fdroidMirror by updatesViewModel.fdroidMirror.collectAsStateWithLifecycle()
    val showAppComments by updatesViewModel.showAppComments.collectAsStateWithLifecycle()
    val showSameDeveloper by updatesViewModel.showSameDeveloper.collectAsStateWithLifecycle()
    val showPromotions by updatesViewModel.showPromotions.collectAsStateWithLifecycle()
    val prefetchAppDetails by updatesViewModel.prefetchAppDetails.collectAsStateWithLifecycle()
    val stripAppNameSubtitle by updatesViewModel.stripAppNameSubtitle.collectAsStateWithLifecycle()
    val detectClipboardLinks by updatesViewModel.detectClipboardLinks.collectAsStateWithLifecycle()
    val themeColorMode by themePreferences.colorMode.collectAsStateWithLifecycle()
    val themeColorSource by themePreferences.colorSource.collectAsStateWithLifecycle()
    val themePaletteStyle by themePreferences.paletteStyle.collectAsStateWithLifecycle()
    val enableBlur by themePreferences.enableBlur.collectAsStateWithLifecycle()
    val enableFloatingBottomBar by themePreferences.enableFloatingBottomBar.collectAsStateWithLifecycle()
    val enableFloatingBottomBarBlur by themePreferences.enableFloatingBottomBarBlur.collectAsStateWithLifecycle()
    val enableNavigationBadge by themePreferences.enableNavigationBadge.collectAsStateWithLifecycle()
    val enablePredictiveBack by themePreferences.enablePredictiveBack.collectAsStateWithLifecycle()
    val themeColorSpec by themePreferences.colorSpec.collectAsStateWithLifecycle()
    val amoledDark by themePreferences.amoledDark.collectAsStateWithLifecycle()
    val themeSeedColor by themePreferences.seedColor.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val searchState = rememberTopAppBarSearchState(active = searchExpanded)
    val focusManager = LocalFocusManager.current
    val dismissSearch: () -> Unit = {
        searchExpanded = false
        searchQuery = ""
        focusManager.clearFocus()
    }
    val searchNavState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = searchNavState,
        isBackEnabled = isCurrentPage && searchExpanded,
        onBackCompleted = dismissSearch,
    )

    val pageListState = rememberLazyListState()
    val resultsListState = rememberLazyListState()
    val selectedSource = AppSource.entries.firstOrNull { it in searchSources } ?: AppSource.Default.first()
    val selectedUpdateSource by updatesViewModel.updateSource.collectAsStateWithLifecycle()
    val searchCapabilities = selectedSource.capabilities
    val showSearchFilters = searchCapabilities.supportsSearchAdsFilter ||
            searchCapabilities.supportsQuickAppFilter ||
            searchCapabilities.supportsReservationFilter

    val searchEntries = settingsSearchEntries(
        appManagementSupported = appManagementSupported,
        enabledTabs = enabledTabs,
        updatesViewModel = updatesViewModel,
        updatesState = updatesState,
        installerSettingsViewModel = installerSettingsViewModel,
        themePreferences = themePreferences,
        coroutineScope = coroutineScope,
        installerState = installerState,
        selectedSource = selectedSource,
        selectedUpdateSource = selectedUpdateSource,
        todaySource = todaySource,
        categorySource = categorySource,
        fdroidMirror = fdroidMirror,
        appLanguage = appLanguage,
        showPromotions = showPromotions,
        showAppComments = showAppComments,
        showSameDeveloper = showSameDeveloper,
        prefetchAppDetails = prefetchAppDetails,
        stripAppNameSubtitle = stripAppNameSubtitle,
        detectClipboardLinks = detectClipboardLinks,
        homePage = homePage,
        colorMode = themeColorMode,
        colorSource = themeColorSource,
        paletteStyle = themePaletteStyle,
        seedColor = themeSeedColor,
        colorSpec = themeColorSpec,
        amoledDark = amoledDark,
        enableBlur = enableBlur,
        enableFloatingBottomBar = enableFloatingBottomBar,
        enableFloatingBottomBarBlur = enableFloatingBottomBarBlur,
        enableNavigationBadge = enableNavigationBadge,
        enablePredictiveBack = enablePredictiveBack,
        onNavigateDeviceProfile = onNavigateDeviceProfile,
        onNavigateInstaller = onNavigateInstaller,
        onNavigateIgnored = onNavigateIgnored,
        onNavigateManualUpdate = onNavigateManualUpdate,
        onNavigateUpdateHistory = onNavigateUpdateHistory,
        onNavigateSavedPackages = onNavigateSavedPackages,
        onNavigateDownloadingApps = onNavigateDownloadingApps,
        onNavigateInstalledApps = onNavigateInstalledApps,
        onNavigateAbout = onNavigateAbout,
        onNavigateTheme = onNavigateTheme,
    )

    val cancelLabel = stringResource(Res.string.cancel)
    val searchLabel = stringResource(Res.string.settings_search)

    MainTabScaffold(
        title = stringResource(Res.string.nav_settings),
        searchState = searchState,
        settingsHomeStyle = true,
        bottomContent = {
            TopAppBarSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                expanded = searchExpanded,
                onExpandedChange = { expanded ->
                    if (expanded) searchExpanded = true else dismissSearch()
                },
                cancelText = cancelLabel,
                onSearch = { focusManager.clearFocus() },
                label = searchLabel,
            )
        },
    ) { topPadding, backdropModifier, scrollBehavior ->
        val scrollPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
        Box(modifier = Modifier.fillMaxSize()) {
            if (searchState.isContentVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .topAppBarSearchContent(searchState),
                ) {
                    LazyColumn(
                        state = pageListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(backdropModifier)
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            top = topPadding + PageVerticalPadding,
                            bottom = bottomPadding + PageVerticalPadding,
                        ),
                        flingBehavior = rememberCOUIFlingBehavior(),
                    ) {
                        item(key = "sources-card") {
                            val sourceOptions = AppSource.entries
                            val updateSourceOptions = AppSource.entries.filter { it.capabilities.supportsUpdates }
                            val todaySourceOptions = AppSource.entries.filter { it.capabilities.supportsTodayFeed }
                            val categorySourceOptions = AppSource.CategorySources
                            val mirrorOptions = FDroidMirror.entries
                            val mirrorLabels = listOf(
                                stringResource(Res.string.fdroid_mirror_nju),
                                stringResource(Res.string.fdroid_mirror_tuna),
                                stringResource(Res.string.fdroid_mirror_official),
                            )
                            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = PageHorizontalPadding)) {
                                CardListGroup {
                                    item(key = "today-source") {
                                        OverlayDropdownPreference(
                                            title = stringResource(Res.string.today_source),
                                            summary = stringResource(Res.string.today_source_summary),
                                            items = todaySourceOptions.map { appSourceLabel(it) },
                                            selectedIndex = todaySourceOptions.indexOf(todaySource).coerceAtLeast(0),
                                            onSelectedIndexChange = { updatesViewModel.setTodaySource(todaySourceOptions[it]) },
                                        )
                                    }
                                    item(key = "category-source") {
                                        OverlayDropdownPreference(
                                            title = stringResource(Res.string.category_source),
                                            summary = stringResource(Res.string.category_source_summary),
                                            items = categorySourceOptions.map { appSourceLabel(it) },
                                            selectedIndex = categorySourceOptions.indexOf(categorySource).coerceAtLeast(0),
                                            onSelectedIndexChange = { updatesViewModel.setCategorySource(categorySourceOptions[it]) },
                                        )
                                    }
                                    if (appManagementSupported) {
                                        item(key = "update-source") {
                                            OverlayDropdownPreference(
                                                title = stringResource(Res.string.update_source),
                                                summary = stringResource(Res.string.update_source_summary),
                                                items = updateSourceOptions.map { appSourceLabel(it) },
                                                selectedIndex = updateSourceOptions.indexOf(selectedUpdateSource).coerceAtLeast(0),
                                                onSelectedIndexChange = { updatesViewModel.setUpdateSource(updateSourceOptions[it]) },
                                            )
                                        }
                                    }
                                    item(key = "search-sources") {
                                        OverlayDropdownPreference(
                                            title = stringResource(Res.string.search_sources),
                                            summary = stringResource(Res.string.search_sources_summary),
                                            items = sourceOptions.map { appSourceLabel(it) },
                                            selectedIndex = sourceOptions.indexOf(selectedSource).coerceAtLeast(0),
                                            onSelectedIndexChange = { updatesViewModel.setSearchSource(sourceOptions[it]) },
                                        )
                                    }
                                    if (selectedSource == AppSource.FDROID) {
                                        item(key = "fdroid-mirror") {
                                            OverlayDropdownPreference(
                                                title = stringResource(Res.string.fdroid_mirror),
                                                summary = stringResource(Res.string.fdroid_mirror_summary),
                                                items = mirrorLabels,
                                                selectedIndex = mirrorOptions.indexOf(fdroidMirror).coerceAtLeast(0),
                                                onSelectedIndexChange = { updatesViewModel.setFDroidMirror(mirrorOptions[it]) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (appManagementSupported) {
                            item(key = "section-updates") {
                                PreferenceCategory(
                                    title = stringResource(Res.string.nav_updates),
                                    modifier = Modifier.padding(top = PreferenceCategoryDefaults.TopMarginLarge),
                                )
                            }
                            item(key = "updates-card") {
                                val deltaSupported = installerState.deltaUpdateSupported && selectedUpdateSource.capabilities.supportsDeltaUpdates
                                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = PageHorizontalPadding)) {
                                    CardListGroup {
                                        item(key = "show-system-apps") {
                                            SwitchPreference(
                                                title = stringResource(Res.string.show_system_apps),
                                                summary = stringResource(Res.string.show_system_apps_summary),
                                                checked = updatesState.showSystemUpdates,
                                                onCheckedChange = updatesViewModel::setShowSystemUpdates,
                                            )
                                        }
                                        if (deltaSupported) {
                                            item(key = "delta-update") {
                                                SwitchPreference(
                                                    title = stringResource(Res.string.installer_delta_update),
                                                    summary = stringResource(Res.string.installer_delta_update_summary),
                                                    checked = installerState.deltaUpdateEnabled,
                                                    onCheckedChange = installerSettingsViewModel::setDeltaUpdateEnabled,
                                                )
                                            }
                                            if (installerState.deltaUpdateEnabled) {
                                                item(key = "delta-fallback-notice") {
                                                    SwitchPreference(
                                                        title = stringResource(Res.string.installer_delta_fallback_notice),
                                                        summary = stringResource(Res.string.installer_delta_fallback_notice_summary),
                                                        checked = installerState.deltaFallbackNoticeEnabled,
                                                        onCheckedChange = installerSettingsViewModel::setDeltaFallbackNoticeEnabled,
                                                    )
                                                }
                                            }
                                        }
                                        item(key = "ignored-apps") {
                                            ArrowPreference(
                                                title = stringResource(Res.string.ignored_apps),
                                                summary = stringResource(Res.string.ignored_apps_summary),
                                                onClick = onNavigateIgnored,
                                            )
                                        }
                                        item(key = "manual-update") {
                                            ArrowPreference(
                                                title = stringResource(Res.string.manual_update),
                                                summary = stringResource(Res.string.manual_update_summary),
                                                onClick = onNavigateManualUpdate,
                                            )
                                        }
                                        item(key = "update-history") {
                                            ArrowPreference(
                                                title = stringResource(Res.string.update_history),
                                                summary = stringResource(Res.string.update_history_summary),
                                                onClick = onNavigateUpdateHistory,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showSearchFilters) {
                            item(key = "section-search-filters") {
                                PreferenceCategory(
                                    title = stringResource(Res.string.nav_search),
                                    modifier = Modifier.padding(top = PreferenceCategoryDefaults.TopMarginLarge),
                                )
                            }
                            item(key = "search-filters-card") {
                                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = PageHorizontalPadding)) {
                                    CardListGroup {
                                        if (searchCapabilities.supportsSearchAdsFilter) {
                                            item(key = "remove-search-ads") {
                                                SwitchPreference(
                                                    title = stringResource(Res.string.remove_search_ads),
                                                    summary = stringResource(Res.string.remove_search_ads_summary),
                                                    checked = updatesState.removeSearchAds,
                                                    onCheckedChange = updatesViewModel::setRemoveSearchAds,
                                                )
                                            }
                                        }
                                        if (searchCapabilities.supportsQuickAppFilter) {
                                            item(key = "filter-quick-games") {
                                                SwitchPreference(
                                                    title = stringResource(Res.string.filter_quick_games),
                                                    summary = stringResource(Res.string.filter_quick_games_summary),
                                                    checked = updatesState.filterQuickGames,
                                                    onCheckedChange = updatesViewModel::setFilterQuickGames,
                                                )
                                            }
                                        }
                                        if (searchCapabilities.supportsReservationFilter) {
                                            item(key = "filter-reservation-apps") {
                                                SwitchPreference(
                                                    title = stringResource(Res.string.filter_reservation_apps),
                                                    summary = stringResource(Res.string.filter_reservation_apps_summary),
                                                    checked = updatesState.filterReservationApps,
                                                    onCheckedChange = updatesViewModel::setFilterReservationApps,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "section-app-detail") {
                            PreferenceCategory(
                                title = stringResource(Res.string.app_detail),
                                modifier = Modifier.padding(top = PreferenceCategoryDefaults.TopMarginLarge),
                            )
                        }
                        item(key = "app-detail-card") {
                            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = PageHorizontalPadding)) {
                                CardListGroup {
                                    item(key = "prefetch-details") {
                                        SwitchPreference(
                                            title = stringResource(Res.string.prefetch_app_details),
                                            summary = stringResource(Res.string.prefetch_app_details_summary),
                                            checked = prefetchAppDetails,
                                            onCheckedChange = updatesViewModel::setPrefetchAppDetails,
                                        )
                                    }
                                    if (searchCapabilities.supportsPromotions) {
                                        item(key = "show-promotions") {
                                            SwitchPreference(
                                                title = stringResource(Res.string.show_promotions),
                                                summary = stringResource(Res.string.show_promotions_summary),
                                                checked = showPromotions,
                                                onCheckedChange = updatesViewModel::setShowPromotions,
                                            )
                                        }
                                    }
                                    if (searchCapabilities.supportsComments) {
                                        item(key = "show-comments") {
                                            SwitchPreference(
                                                title = stringResource(Res.string.show_app_comments),
                                                summary = stringResource(Res.string.show_app_comments_summary),
                                                checked = showAppComments,
                                                onCheckedChange = updatesViewModel::setShowAppComments,
                                            )
                                        }
                                    }
                                    if (searchCapabilities.supportsSameDeveloperApps) {
                                        item(key = "show-same-developer") {
                                            SwitchPreference(
                                                title = stringResource(Res.string.show_same_developer),
                                                summary = stringResource(Res.string.show_same_developer_summary),
                                                checked = showSameDeveloper,
                                                onCheckedChange = updatesViewModel::setShowSameDeveloper,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "section-download-install") {
                            PreferenceCategory(
                                title = stringResource(Res.string.settings_section_download_install),
                                modifier = Modifier.padding(top = PreferenceCategoryDefaults.TopMarginLarge),
                            )
                        }
                        item(key = "download-install-card") {
                            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = PageHorizontalPadding)) {
                                CardListGroup {
                                    item(key = "downloading-apps") {
                                        ArrowPreference(
                                            title = stringResource(Res.string.downloading_apps),
                                            summary = stringResource(Res.string.downloading_apps_summary),
                                            onClick = onNavigateDownloadingApps,
                                        )
                                    }
                                    if (appManagementSupported) {
                                        item(key = "installed-apps") {
                                            ArrowPreference(
                                                title = stringResource(Res.string.installed_apps),
                                                summary = stringResource(Res.string.installed_apps_summary),
                                                onClick = onNavigateInstalledApps,
                                            )
                                        }
                                    }
                                    if (installerState.installationSupported) {
                                        item(key = "saved-packages") {
                                            ArrowPreference(
                                                title = stringResource(Res.string.saved_packages),
                                                summary = stringResource(Res.string.saved_packages_summary),
                                                onClick = onNavigateSavedPackages,
                                            )
                                        }
                                        item(key = "installer-section") {
                                            ArrowPreference(
                                                title = stringResource(Res.string.installer_section),
                                                summary = stringResource(Res.string.installer_section_summary),
                                                onClick = onNavigateInstaller,
                                            )
                                        }
                                        if (installerState.focusNotificationSupported) {
                                            item(key = "xiaomi-island") {
                                                SwitchPreference(
                                                    // OS3 带岛胶囊称「超级岛」，OS2 仅焦点通知
                                                    title = stringResource(
                                                        if (installerState.xiaomiIslandSupported) {
                                                            Res.string.xiaomi_island_optimization
                                                        } else {
                                                            Res.string.focus_notification_optimization
                                                        },
                                                    ),
                                                    summary = stringResource(Res.string.xiaomi_island_optimization_summary),
                                                    checked = installerState.xiaomiIslandOptimizationEnabled,
                                                    onCheckedChange = installerSettingsViewModel::setXiaomiIslandOptimizationEnabled,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "section-general") {
                            PreferenceCategory(
                                title = stringResource(Res.string.general),
                                modifier = Modifier.padding(top = PreferenceCategoryDefaults.TopMarginLarge),
                            )
                        }
                        item(key = "general-card") {
                            // 桌面端无「更新」页，且根据用户启用的分頁相應剔除
                            val homePageOptions = remember(appManagementSupported, enabledTabs) {
                                buildList {
                                    if ("today" in enabledTabs) add(HomePage.TODAY)
                                    if (appManagementSupported && "updates" in enabledTabs) add(HomePage.UPDATES)
                                    if ("search" in enabledTabs) add(HomePage.SEARCH)
                                }.ifEmpty { listOf(HomePage.TODAY) }
                            }
                            val languageOptions = remember {
                                listOf(
                                    LanguageOption(null, Res.string.language_system),
                                    LanguageOption("zh-TW", Res.string.language_zh_tw),
                                    LanguageOption("zh-HK", Res.string.language_zh_hk),
                                    LanguageOption("zh-CN", Res.string.language_zh_cn),
                                    LanguageOption("en", Res.string.language_en),
                                )
                            }
                            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = PageHorizontalPadding)) {
                                CardListGroup {
                                    item(key = "home-page") {
                                        OverlayDropdownPreference(
                                            title = stringResource(Res.string.home_page),
                                            summary = stringResource(Res.string.home_page_summary),
                                            items = homePageOptions.map { stringResource(it.labelRes) },
                                            selectedIndex = homePageOptions.indexOf(homePage).coerceAtLeast(0),
                                            onSelectedIndexChange = { updatesViewModel.setHomePage(homePageOptions[it]) },
                                        )
                                    }
                                    item(key = "language") {
                                        OverlayDropdownPreference(
                                            title = stringResource(Res.string.language),
                                            summary = stringResource(Res.string.language_summary),
                                            items = languageOptions.map { stringResource(it.titleRes) },
                                            selectedIndex = languageOptions.indexOfFirst { it.code == appLanguage }.takeIf { it >= 0 } ?: 0,
                                            onSelectedIndexChange = { index ->
                                                coroutineScope.launch {
                                                    themePreferences.setAppLanguage(languageOptions[index].code)
                                                }
                                            },
                                        )
                                    }
                                    item(key = "strip-subtitle") {
                                        SwitchPreference(
                                            title = stringResource(Res.string.strip_name_subtitle),
                                            summary = stringResource(Res.string.strip_name_subtitle_summary),
                                            checked = stripAppNameSubtitle,
                                            onCheckedChange = updatesViewModel::setStripAppNameSubtitle,
                                        )
                                    }
                                    item(key = "clipboard-detect") {
                                        SwitchPreference(
                                            title = stringResource(Res.string.clipboard_link_detect),
                                            summary = stringResource(Res.string.clipboard_link_detect_summary),
                                            checked = detectClipboardLinks,
                                            onCheckedChange = updatesViewModel::setDetectClipboardLinks,
                                        )
                                    }
                                    item(key = "device-profile") {
                                        ArrowPreference(
                                            title = stringResource(Res.string.device_profile),
                                            summary = stringResource(Res.string.device_profile_summary),
                                            onClick = onNavigateDeviceProfile,
                                        )
                                    }
                                    item(key = "theme") {
                                        ArrowPreference(
                                            title = stringResource(Res.string.theme),
                                            summary = stringResource(Res.string.theme_summary),
                                            onClick = onNavigateTheme,
                                        )
                                    }
                                    item(key = "about") {
                                        ArrowPreference(
                                            title = stringResource(Res.string.about),
                                            summary = stringResource(Res.string.about_summary),
                                            onClick = onNavigateAbout,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    CouiVerticalScrollBar(
                        listState = pageListState,
                        trackPadding = scrollPadding,
                    )
                }
            }

            if (searchState.isResultsVisible) {
                val query = searchQuery.trim()
                val results = if (query.isBlank()) {
                    emptyList()
                } else {
                    searchEntries.filter { entry ->
                        entry.title.contains(query, ignoreCase = true) ||
                            entry.summary?.contains(query, ignoreCase = true) == true
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .topAppBarSearchResults(searchState),
                ) {
                    LazyColumn(
                        state = resultsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(backdropModifier)
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            top = topPadding + PageVerticalPadding,
                            bottom = bottomPadding + PageVerticalPadding,
                        ),
                        flingBehavior = rememberCOUIFlingBehavior(),
                    ) {
                        when {
                            query.isBlank() -> {
                                item(key = "settings-search-hint") {
                                    MarketEmptyState(
                                        title = searchLabel,
                                        modifier = Modifier.fillParentMaxHeight(0.75f),
                                    )
                                }
                            }
                            results.isEmpty() -> {
                                item(key = "settings-search-empty") {
                                    MarketEmptyState(
                                        title = stringResource(Res.string.settings_search_no_results),
                                        modifier = Modifier.fillParentMaxHeight(0.75f),
                                    )
                                }
                            }
                            else -> {
                                itemsIndexed(
                                    items = results,
                                    key = { index, entry -> "search-$index-${entry.title}" },
                                ) { index, entry ->
                                    CardSegmentContainer(isFirst = index == 0, isLast = index == results.lastIndex) {
                                        SettingsSearchRow(entry)
                                    }
                                }
                            }
                        }
                    }
                    CouiVerticalScrollBar(
                        listState = resultsListState,
                        trackPadding = scrollPadding,
                    )
                }
            }
        }
    }
}

private val HomePage.labelRes
    get() = when (this) {
        HomePage.TODAY -> Res.string.nav_today
        HomePage.UPDATES -> Res.string.nav_updates
        HomePage.SEARCH -> Res.string.nav_search
    }

private data class LanguageOption(
    val code: String?,
    val titleRes: StringResource,
)
private sealed interface SettingsSearchEntry {
    val title: String
    val summary: String?

    data class Switch(
        override val title: String,
        override val summary: String?,
        val checked: Boolean,
        val onChecked: (Boolean) -> Unit,
    ) : SettingsSearchEntry

    data class Dropdown(
        override val title: String,
        override val summary: String?,
        val items: List<String>,
        val selectedIndex: Int,
        val onSelect: (Int) -> Unit,
    ) : SettingsSearchEntry

    data class Link(
        override val title: String,
        override val summary: String?,
        val onClick: () -> Unit,
    ) : SettingsSearchEntry
}

@Composable
private fun SettingsSearchRow(entry: SettingsSearchEntry) {
    when (entry) {
        is SettingsSearchEntry.Switch -> SwitchPreference(
            title = entry.title,
            summary = entry.summary,
            checked = entry.checked,
            onCheckedChange = entry.onChecked,
        )

        is SettingsSearchEntry.Dropdown -> OverlayDropdownPreference(
            items = entry.items,
            selectedIndex = entry.selectedIndex.coerceAtLeast(0),
            title = entry.title,
            summary = entry.summary,
            onSelectedIndexChange = entry.onSelect,
        )

        is SettingsSearchEntry.Link -> ArrowPreference(
            title = entry.title,
            summary = entry.summary,
            onClick = entry.onClick,
        )
    }
}

private fun switchEntry(
    title: String,
    summary: String?,
    checked: Boolean,
    scope: CoroutineScope,
    onChecked: suspend (Boolean) -> Unit,
) = SettingsSearchEntry.Switch(title, summary, checked) { value ->
    scope.launch { onChecked(value) }
}

@Composable
private fun settingsSearchEntries(
    appManagementSupported: Boolean,
    enabledTabs: Set<String>,
    updatesViewModel: UpdatesViewModel,
    updatesState: UpdatesUiState,
    installerSettingsViewModel: InstallerSettingsViewModel,
    installerState: InstallerSettingsUiState,
    themePreferences: ThemePreferencesRepository,
    coroutineScope: CoroutineScope,
    selectedSource: AppSource,
    selectedUpdateSource: AppSource,
    todaySource: AppSource,
    categorySource: AppSource,
    fdroidMirror: FDroidMirror,
    appLanguage: String?,
    showPromotions: Boolean,
    showAppComments: Boolean,
    showSameDeveloper: Boolean,
    prefetchAppDetails: Boolean,
    stripAppNameSubtitle: Boolean,
    detectClipboardLinks: Boolean,
    homePage: HomePage,
    colorMode: ThemeColorMode,
    colorSource: ThemeColorSource,
    paletteStyle: ThemePaletteStyle,
    seedColor: Long?,
    colorSpec: ThemeColorSpec,
    amoledDark: Boolean,
    enableBlur: Boolean,
    enableFloatingBottomBar: Boolean,
    enableFloatingBottomBarBlur: Boolean,
    enableNavigationBadge: Boolean,
    enablePredictiveBack: Boolean,
    onNavigateDeviceProfile: () -> Unit,
    onNavigateInstaller: () -> Unit,
    onNavigateIgnored: () -> Unit,
    onNavigateManualUpdate: () -> Unit,
    onNavigateUpdateHistory: () -> Unit,
    onNavigateSavedPackages: () -> Unit,
    onNavigateDownloadingApps: () -> Unit,
    onNavigateInstalledApps: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigateTheme: () -> Unit,
): List<SettingsSearchEntry> {
    val sourceOptions = AppSource.entries
    val updateSourceOptions = AppSource.entries.filter { it.capabilities.supportsUpdates }
    val todaySourceOptions = AppSource.entries.filter { it.capabilities.supportsTodayFeed }
    val searchCapabilities = selectedSource.capabilities
    val homePageOptions = buildList {
        if ("today" in enabledTabs) add(HomePage.TODAY)
        if (appManagementSupported && "updates" in enabledTabs) add(HomePage.UPDATES)
        if ("search" in enabledTabs) add(HomePage.SEARCH)
    }.ifEmpty { listOf(HomePage.TODAY) }
    val languageOptions = listOf(
        LanguageOption(null, Res.string.language_system),
        LanguageOption("zh-TW", Res.string.language_zh_tw),
        LanguageOption("zh-HK", Res.string.language_zh_hk),
        LanguageOption("zh-CN", Res.string.language_zh_cn),
        LanguageOption("en", Res.string.language_en),
    )
    val installerModes = InstallerMode.entries
    val installerModeItems = listOf(
        stringResource(Res.string.installer_mode_default),
        stringResource(Res.string.installer_mode_root),
        stringResource(Res.string.installer_mode_shizuku),
        stringResource(Res.string.installer_mode_third_party),
    )
    val colorModeItems = listOf(
        stringResource(Res.string.theme_dark_mode_system),
        stringResource(Res.string.theme_dark_mode_light),
        stringResource(Res.string.theme_dark_mode_dark),
    )
    val paletteStyleItems = ThemePaletteStyle.entries.map { stringResource(paletteStyleRes(it)) }
    val blurSupported = isBlurSettingSupported()
    val predictiveBackSupported = isPredictiveBackSupported()

    return buildList {
        add(
            SettingsSearchEntry.Dropdown(
                title = stringResource(Res.string.today_source),
                summary = stringResource(Res.string.today_source_summary),
                items = todaySourceOptions.map { appSourceLabel(it) },
                selectedIndex = todaySourceOptions.indexOf(todaySource).coerceAtLeast(0),
                onSelect = { index -> updatesViewModel.setTodaySource(todaySourceOptions[index]) },
            )
        )
        add(
            SettingsSearchEntry.Dropdown(
                title = stringResource(Res.string.category_source),
                summary = stringResource(Res.string.category_source_summary),
                items = AppSource.CategorySources.map { appSourceLabel(it) },
                selectedIndex = AppSource.CategorySources.indexOf(categorySource).coerceAtLeast(0),
                onSelect = { index -> updatesViewModel.setCategorySource(AppSource.CategorySources[index]) },
            )
        )
        if (appManagementSupported) {
            add(
                SettingsSearchEntry.Dropdown(
                    title = stringResource(Res.string.update_source),
                    summary = stringResource(Res.string.update_source_summary),
                    items = updateSourceOptions.map { appSourceLabel(it) },
                    selectedIndex = updateSourceOptions.indexOf(selectedUpdateSource).coerceAtLeast(0),
                    onSelect = { index -> updatesViewModel.setUpdateSource(updateSourceOptions[index]) },
                )
            )
        }
        add(
            SettingsSearchEntry.Dropdown(
                title = stringResource(Res.string.search_sources),
                summary = stringResource(Res.string.search_sources_summary),
                items = sourceOptions.map { appSourceLabel(it) },
                selectedIndex = sourceOptions.indexOf(selectedSource).coerceAtLeast(0),
                onSelect = { index -> updatesViewModel.setSearchSource(sourceOptions[index]) },
            )
        )
        if (selectedSource == AppSource.FDROID) {
            val mirrorOptions = FDroidMirror.entries
            val mirrorLabels = listOf(
                stringResource(Res.string.fdroid_mirror_nju),
                stringResource(Res.string.fdroid_mirror_tuna),
                stringResource(Res.string.fdroid_mirror_official),
            )
            add(
                SettingsSearchEntry.Dropdown(
                    title = stringResource(Res.string.fdroid_mirror),
                    summary = stringResource(Res.string.fdroid_mirror_summary),
                    items = mirrorLabels,
                    selectedIndex = mirrorOptions.indexOf(fdroidMirror).coerceAtLeast(0),
                    onSelect = { index -> updatesViewModel.setFDroidMirror(mirrorOptions[index]) },
                )
            )
        }
        if (appManagementSupported) {
            add(
                switchEntry(
                    title = stringResource(Res.string.show_system_apps),
                    summary = stringResource(Res.string.show_system_apps_summary),
                    checked = updatesState.showSystemUpdates,
                    scope = coroutineScope,
                ) { updatesViewModel.setShowSystemUpdates(it) }
            )
            if (installerState.deltaUpdateSupported && selectedUpdateSource.capabilities.supportsDeltaUpdates) {
                add(
                    switchEntry(
                        title = stringResource(Res.string.installer_delta_update),
                        summary = stringResource(Res.string.installer_delta_update_summary),
                        checked = installerState.deltaUpdateEnabled,
                        scope = coroutineScope,
                    ) { installerSettingsViewModel.setDeltaUpdateEnabled(it) }
                )
                if (installerState.deltaUpdateEnabled) {
                    add(
                        switchEntry(
                            title = stringResource(Res.string.installer_delta_fallback_notice),
                            summary = stringResource(Res.string.installer_delta_fallback_notice_summary),
                            checked = installerState.deltaFallbackNoticeEnabled,
                            scope = coroutineScope,
                        ) { installerSettingsViewModel.setDeltaFallbackNoticeEnabled(it) }
                    )
                }
            }
            add(
                SettingsSearchEntry.Link(
                    title = stringResource(Res.string.ignored_apps),
                    summary = stringResource(Res.string.ignored_apps_summary),
                    onClick = onNavigateIgnored,
                )
            )
            add(
                SettingsSearchEntry.Link(
                    title = stringResource(Res.string.manual_update),
                    summary = stringResource(Res.string.manual_update_summary),
                    onClick = onNavigateManualUpdate,
                )
            )
            add(
                SettingsSearchEntry.Link(
                    title = stringResource(Res.string.update_history),
                    summary = stringResource(Res.string.update_history_summary),
                    onClick = onNavigateUpdateHistory,
                )
            )
        }
        if (searchCapabilities.supportsSearchAdsFilter) {
            add(
                switchEntry(
                    title = stringResource(Res.string.remove_search_ads),
                    summary = stringResource(Res.string.remove_search_ads_summary),
                    checked = updatesState.removeSearchAds,
                    scope = coroutineScope,
                ) { updatesViewModel.setRemoveSearchAds(it) }
            )
        }
        if (searchCapabilities.supportsQuickAppFilter) {
            add(
                switchEntry(
                    title = stringResource(Res.string.filter_quick_games),
                    summary = stringResource(Res.string.filter_quick_games_summary),
                    checked = updatesState.filterQuickGames,
                    scope = coroutineScope,
                ) { updatesViewModel.setFilterQuickGames(it) }
            )
        }
        if (searchCapabilities.supportsReservationFilter) {
            add(
                switchEntry(
                    title = stringResource(Res.string.filter_reservation_apps),
                    summary = stringResource(Res.string.filter_reservation_apps_summary),
                    checked = updatesState.filterReservationApps,
                    scope = coroutineScope,
                ) { updatesViewModel.setFilterReservationApps(it) }
            )
        }
        add(
            switchEntry(
                title = stringResource(Res.string.prefetch_app_details),
                summary = stringResource(Res.string.prefetch_app_details_summary),
                checked = prefetchAppDetails,
                scope = coroutineScope,
            ) { updatesViewModel.setPrefetchAppDetails(it) }
        )
        if (searchCapabilities.supportsPromotions) {
            add(
                switchEntry(
                    title = stringResource(Res.string.show_promotions),
                    summary = stringResource(Res.string.show_promotions_summary),
                    checked = showPromotions,
                    scope = coroutineScope,
                ) { updatesViewModel.setShowPromotions(it) }
            )
        }
        if (searchCapabilities.supportsComments) {
            add(
                switchEntry(
                    title = stringResource(Res.string.show_app_comments),
                    summary = stringResource(Res.string.show_app_comments_summary),
                    checked = showAppComments,
                    scope = coroutineScope,
                ) { updatesViewModel.setShowAppComments(it) }
            )
        }
        if (searchCapabilities.supportsSameDeveloperApps) {
            add(
                switchEntry(
                    title = stringResource(Res.string.show_same_developer),
                    summary = stringResource(Res.string.show_same_developer_summary),
                    checked = showSameDeveloper,
                    scope = coroutineScope,
                ) { updatesViewModel.setShowSameDeveloper(it) }
            )
        }
        add(
            SettingsSearchEntry.Link(
                title = stringResource(Res.string.downloading_apps),
                summary = stringResource(Res.string.downloading_apps_summary),
                onClick = onNavigateDownloadingApps,
            )
        )
        if (installerState.installationSupported) {
            add(
                SettingsSearchEntry.Link(
                    title = stringResource(Res.string.saved_packages),
                    summary = stringResource(Res.string.saved_packages_summary),
                    onClick = onNavigateSavedPackages,
                )
            )
            if (appManagementSupported) {
                add(
                    SettingsSearchEntry.Link(
                        title = stringResource(Res.string.installed_apps),
                        summary = stringResource(Res.string.installed_apps_summary),
                        onClick = onNavigateInstalledApps,
                    )
                )
            }
            add(
                SettingsSearchEntry.Link(
                    title = stringResource(Res.string.installer_section),
                    summary = stringResource(Res.string.installer_section_summary),
                    onClick = onNavigateInstaller,
                )
            )
            if (installerState.focusNotificationSupported) {
                add(
                    switchEntry(
                        title = stringResource(
                            if (installerState.xiaomiIslandSupported) {
                                Res.string.xiaomi_island_optimization
                            } else {
                                Res.string.focus_notification_optimization
                            }
                        ),
                        summary = stringResource(Res.string.xiaomi_island_optimization_summary),
                        checked = installerState.xiaomiIslandOptimizationEnabled,
                        scope = coroutineScope,
                    ) { installerSettingsViewModel.setXiaomiIslandOptimizationEnabled(it) }
                )
            }
            add(
                SettingsSearchEntry.Dropdown(
                    title = stringResource(Res.string.installer_section),
                    summary = stringResource(Res.string.installer_mode_third_party_summary),
                    items = installerModeItems,
                    selectedIndex = installerModes.indexOf(installerState.mode).coerceAtLeast(0),
                    onSelect = { index ->
                        when (installerModes.getOrNull(index)) {
                            InstallerMode.THIRD_PARTY -> onNavigateInstaller()
                            null -> Unit
                            else -> installerSettingsViewModel.setMode(installerModes[index])
                        }
                    },
                )
            )
            if (installerState.mode == InstallerMode.ROOT || installerState.mode == InstallerMode.SHIZUKU) {
                val fallbackModes = listOf(
                    InstallerFallbackMode.STANDARD,
                    InstallerFallbackMode.THIRD_PARTY,
                    InstallerFallbackMode.NONE,
                )
                val fallbackItems = listOf(
                    stringResource(Res.string.installer_fallback_standard),
                    stringResource(Res.string.installer_fallback_third_party),
                    stringResource(Res.string.installer_fallback_none),
                )
                add(
                    SettingsSearchEntry.Dropdown(
                        title = stringResource(Res.string.installer_fallback),
                        summary = stringResource(Res.string.installer_fallback_standard_summary),
                        items = fallbackItems,
                        selectedIndex = fallbackModes.indexOf(installerState.fallbackMode).coerceAtLeast(0),
                        onSelect = { index ->
                            when (val selected = fallbackModes.getOrNull(index)) {
                                InstallerFallbackMode.THIRD_PARTY -> {
                                    if (installerState.fallbackThirdPartyPackage.isBlank()) {
                                        onNavigateInstaller()
                                    } else {
                                        installerSettingsViewModel.setFallbackMode(selected)
                                    }
                                }
                                null -> Unit
                                else -> installerSettingsViewModel.setFallbackMode(selected)
                            }
                        },
                    )
                )
            }
            add(
                switchEntry(
                    title = stringResource(Res.string.installer_save_to_downloads),
                    summary = stringResource(Res.string.installer_save_to_downloads_summary),
                    checked = installerState.saveToDownloads,
                    scope = coroutineScope,
                ) { installerSettingsViewModel.setSaveToDownloads(it) }
            )
            add(
                switchEntry(
                    title = stringResource(Res.string.installer_auto_launch_confirm),
                    summary = stringResource(Res.string.installer_auto_launch_confirm_summary),
                    checked = installerState.autoLaunchConfirmUi,
                    scope = coroutineScope,
                ) { installerSettingsViewModel.setAutoLaunchConfirmUi(it) }
            )
            if (installerState.mode == InstallerMode.STANDARD && installerState.userActionNotRequiredConfigurable) {
                add(
                    switchEntry(
                        title = stringResource(Res.string.installer_no_user_action),
                        summary = stringResource(Res.string.installer_no_user_action_summary),
                        checked = installerState.userActionNotRequiredEnabled,
                        scope = coroutineScope,
                    ) { installerSettingsViewModel.setUserActionNotRequiredEnabled(it) }
                )
            }
        }
        add(
            SettingsSearchEntry.Dropdown(
                title = stringResource(Res.string.home_page),
                summary = stringResource(Res.string.home_page_summary),
                items = homePageOptions.map { stringResource(it.labelRes) },
                selectedIndex = homePageOptions.indexOf(homePage).coerceAtLeast(0),
                onSelect = { index -> updatesViewModel.setHomePage(homePageOptions[index]) },
            )
        )
        add(
            SettingsSearchEntry.Dropdown(
                title = stringResource(Res.string.language),
                summary = stringResource(Res.string.language_summary),
                items = languageOptions.map { stringResource(it.titleRes) },
                selectedIndex = languageOptions.indexOfFirst { it.code == appLanguage }.takeIf { it >= 0 } ?: 0,
                onSelect = { index ->
                    coroutineScope.launch { themePreferences.setAppLanguage(languageOptions[index].code) }
                },
            )
        )
        add(
            switchEntry(
                title = stringResource(Res.string.strip_name_subtitle),
                summary = stringResource(Res.string.strip_name_subtitle_summary),
                checked = stripAppNameSubtitle,
                scope = coroutineScope,
            ) { updatesViewModel.setStripAppNameSubtitle(it) }
        )
        add(
            switchEntry(
                title = stringResource(Res.string.clipboard_link_detect),
                summary = stringResource(Res.string.clipboard_link_detect_summary),
                checked = detectClipboardLinks,
                scope = coroutineScope,
            ) { updatesViewModel.setDetectClipboardLinks(it) }
        )
        add(
            SettingsSearchEntry.Link(
                title = stringResource(Res.string.device_profile),
                summary = stringResource(Res.string.device_profile_summary),
                onClick = onNavigateDeviceProfile,
            )
        )
        add(
            SettingsSearchEntry.Link(
                title = stringResource(Res.string.theme),
                summary = stringResource(Res.string.theme_summary),
                onClick = onNavigateTheme,
            )
        )
        add(
            SettingsSearchEntry.Link(
                title = stringResource(Res.string.about),
                summary = stringResource(Res.string.about_summary),
                onClick = onNavigateAbout,
            )
        )
        add(
            SettingsSearchEntry.Dropdown(
                title = stringResource(Res.string.theme_dark_mode),
                summary = null,
                items = colorModeItems,
                selectedIndex = colorModeIndex(colorMode),
                onSelect = { index ->
                    coroutineScope.launch { themePreferences.setColorMode(colorModeAt(index)) }
                },
            )
        )
        add(
            switchEntry(
                title = stringResource(Res.string.theme_use_monet),
                summary = null,
                checked = colorSource != ThemeColorSource.DEFAULT,
                scope = coroutineScope,
            ) { on ->
                themePreferences.setColorSource(
                    if (on) {
                        if (seedColor != null) ThemeColorSource.CUSTOM else ThemeColorSource.MONET
                    } else {
                        ThemeColorSource.DEFAULT
                    }
                )
            }
        )
        if (colorSource != ThemeColorSource.DEFAULT) {
            add(
                SettingsSearchEntry.Dropdown(
                    title = stringResource(Res.string.theme_palette_style),
                    summary = stringResource(paletteStyleRes(paletteStyle)),
                    items = paletteStyleItems,
                    selectedIndex = ThemePaletteStyle.entries.indexOf(paletteStyle),
                    onSelect = { index ->
                        ThemePaletteStyle.entries.getOrNull(index)?.let { style ->
                            coroutineScope.launch { themePreferences.setPaletteStyle(style) }
                        }
                    },
                )
            )
            add(
                SettingsSearchEntry.Dropdown(
                    title = stringResource(Res.string.theme_color_spec),
                    summary = if (paletteStyle.supportsSpec2025) null else stringResource(Res.string.theme_color_spec_unsupported),
                    items = listOf(
                        stringResource(Res.string.theme_color_spec_2021),
                        stringResource(Res.string.theme_color_spec_2025),
                    ),
                    selectedIndex = ThemeColorSpec.entries.indexOf(colorSpec),
                    onSelect = { index ->
                        if (!paletteStyle.supportsSpec2025) return@Dropdown
                        ThemeColorSpec.entries.getOrNull(index)?.let { spec ->
                            coroutineScope.launch { themePreferences.setColorSpec(spec) }
                        }
                    },
                )
            )
            add(
                SettingsSearchEntry.Link(
                    title = stringResource(Res.string.theme_accent_color),
                    summary = null,
                    onClick = onNavigateTheme,
                )
            )
        }
        add(
            switchEntry(
                title = stringResource(Res.string.theme_amoled),
                summary = null,
                checked = amoledDark,
                scope = coroutineScope,
            ) { themePreferences.setAmoledDark(it) }
        )
        if (blurSupported) {
            add(
                switchEntry(
                    title = stringResource(Res.string.theme_enable_blur),
                    summary = stringResource(Res.string.theme_enable_blur_summary),
                    checked = enableBlur,
                    scope = coroutineScope,
                ) { themePreferences.setEnableBlur(it) }
            )
        }
        add(
            switchEntry(
                title = stringResource(Res.string.theme_floating_bottom_bar),
                summary = stringResource(Res.string.theme_floating_bottom_bar_summary),
                checked = enableFloatingBottomBar,
                scope = coroutineScope,
            ) { themePreferences.setEnableFloatingBottomBar(it) }
        )
        if (blurSupported) {
            add(
                switchEntry(
                    title = stringResource(Res.string.theme_enable_glass),
                    summary = stringResource(Res.string.theme_enable_glass_summary),
                    checked = enableFloatingBottomBarBlur,
                    scope = coroutineScope,
                ) { themePreferences.setEnableFloatingBottomBarBlur(it) }
            )
        }
        add(
            switchEntry(
                title = stringResource(Res.string.theme_navigation_badge),
                summary = stringResource(Res.string.theme_navigation_badge_summary),
                checked = enableNavigationBadge,
                scope = coroutineScope,
            ) { themePreferences.setEnableNavigationBadge(it) }
        )
        if (predictiveBackSupported) {
            add(
                switchEntry(
                    title = stringResource(Res.string.theme_predictive_back),
                    summary = stringResource(Res.string.theme_predictive_back_summary),
                    checked = enablePredictiveBack,
                    scope = coroutineScope,
                ) { themePreferences.setEnablePredictiveBack(it) }
            )
        }
        add(
            SettingsSearchEntry.Link(
                title = stringResource(Res.string.theme_page_scale),
                summary = stringResource(Res.string.theme_page_scale_summary),
                onClick = onNavigateTheme,
            )
        )
    }
}
