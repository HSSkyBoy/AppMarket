package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppSource
import top.app.market.platform.UiPlatform
import top.app.market.platform.installedAppIconUri
import top.app.market.resources.Res
import top.app.market.resources.app_list_permission_refresh_hint
import top.app.market.resources.app_list_permission_required
import top.app.market.resources.copy_package_name
import top.app.market.resources.go_to_settings
import top.app.market.resources.installed_apps
import top.app.market.resources.installed_apps_count
import top.app.market.resources.installed_apps_empty
import top.app.market.resources.installed_apps_search_hint
import top.app.market.resources.more_options
import top.app.market.resources.open
import top.app.market.resources.package_name_copied
import top.app.market.resources.retry
import top.app.market.resources.show_system_apps
import top.app.market.resources.system_app_tag
import top.app.market.resources.uninstall
import top.app.market.resources.update_check_failed
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.viewmodel.InstalledAppsViewModel
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InputField
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.More
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

private enum class InstalledAppsContent { Loading, PermissionRequired, Error, List }

@Composable
fun InstalledAppsScreen(
    viewModel: InstalledAppsViewModel,
    onOpenDetail: (InstalledPackage, AppSource) -> Unit,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val copiedToast = stringResource(Res.string.package_name_copied)
    var searchExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    MarketScaffold(
        title = stringResource(Res.string.installed_apps),
        onBack = onBack,
        bottomContent = {
            if (!state.appListPermissionRequired) {
                InputField(
                    query = state.query,
                    onQueryChange = viewModel::setQuery,
                    onSearch = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    expanded = searchExpanded,
                    onExpandedChange = { searchExpanded = it },
                    label = stringResource(Res.string.installed_apps_search_hint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 8.dp),
                )
            }
        },
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection),
            end = innerPadding.calculateEndPadding(layoutDirection),
            top = innerPadding.calculateTopPadding() + PageVerticalPadding,
            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
        )
        val contentState = when {
            state.loading -> InstalledAppsContent.Loading
            state.appListPermissionRequired -> InstalledAppsContent.PermissionRequired
            state.loadFailed -> InstalledAppsContent.Error
            else -> InstalledAppsContent.List
        }
        Crossfade(
            targetState = contentState,
            modifier = Modifier
                .fillMaxSize()
                .background(COUITheme.colorScheme.backgroundWithCard)
                .then(backdropModifier),
            label = "installed-apps",
        ) { target ->
            when (target) {
                InstalledAppsContent.Loading -> LoadingBox(Modifier.fillMaxSize().padding(contentPadding))
                InstalledAppsContent.PermissionRequired -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.app_list_permission_required),
                        color = COUITheme.colorScheme.labelSecondaryVariant,
                        textAlign = TextAlign.Center,
                        style = COUITheme.textStyles.bodyXL,
                    )
                    Text(
                        text = stringResource(Res.string.app_list_permission_refresh_hint),
                        color = COUITheme.colorScheme.labelSecondaryVariant,
                        textAlign = TextAlign.Center,
                        style = COUITheme.textStyles.bodyM,
                    )
                    AppButton(
                        text = stringResource(Res.string.go_to_settings),
                        onClick = { uiPlatform.openAppSettings() },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 100.dp,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    )
                    AppButton(
                        text = stringResource(Res.string.retry),
                        onClick = { viewModel.reload() },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 100.dp,
                    )
                }

                InstalledAppsContent.Error -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.update_check_failed),
                        color = COUITheme.colorScheme.labelSecondaryVariant,
                        textAlign = TextAlign.Center,
                        style = COUITheme.textStyles.bodyXL,
                    )
                    AppButton(
                        text = stringResource(Res.string.retry),
                        onClick = { viewModel.reload() },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 100.dp,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    )
                }

                InstalledAppsContent.List -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = contentPadding,
                    flingBehavior = rememberCOUIFlingBehavior(),
                ) {
                    item(key = "filter") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            SwitchPreference(
                                title = stringResource(Res.string.show_system_apps),
                                summary = stringResource(Res.string.installed_apps_count, state.apps.size),
                                checked = state.showSystemApps,
                                onCheckedChange = viewModel::setShowSystemApps,
                            )
                        }
                    }
                    if (state.apps.isEmpty()) {
                        item(key = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 72.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(Res.string.installed_apps_empty),
                                    color = COUITheme.colorScheme.labelSecondaryVariant,
                                    style = COUITheme.textStyles.bodyXL,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = state.apps,
                            key = { _, pkg -> pkg.packageName },
                        ) { index, pkg ->
                            CardSegmentContainer(
                                isFirst = index == 0,
                                isLast = index == state.apps.lastIndex,
                                modifier = Modifier.animateItem(placementSpec = null),
                            ) {
                                InstalledAppRow(
                                    pkg = pkg,
                                    onOpenDetail = { onOpenDetail(pkg, state.preferredSource) },
                                    onOpenApp = { viewModel.openApp(pkg) },
                                    onCopyPackageName = { viewModel.copyPackageName(pkg, copiedToast) },
                                    onUninstall = { viewModel.uninstallApp(pkg) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    pkg: InstalledPackage,
    onOpenDetail: () -> Unit,
    onOpenApp: () -> Unit,
    onCopyPackageName: () -> Unit,
    onUninstall: () -> Unit,
) {
    val label = pkg.displayName.ifBlank { pkg.packageName }
    val versionLine = buildString {
        if (pkg.versionName.isNotBlank()) {
            append(pkg.versionName)
            append(" (")
            append(pkg.versionCode)
            append(')')
        } else {
            append(pkg.versionCode)
        }
        if (pkg.isSystemApp) {
            append(" · ")
            append(stringResource(Res.string.system_app_tag))
        }
    }
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            url = installedAppIconUri(pkg.packageName),
            contentDescription = label,
            size = 48.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = COUITheme.textStyles.headlineXS,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pkg.packageName,
                style = COUITheme.textStyles.bodyM,
                color = COUITheme.colorScheme.labelSecondaryVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = versionLine,
                style = COUITheme.textStyles.bodyS,
                color = COUITheme.colorScheme.labelSecondaryVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(
                onClick = { showMenu = true },
                holdDownState = showMenu,
                minHeight = 36.dp,
                minWidth = 36.dp,
            ) {
                Icon(
                    imageVector = COUIIcons.More,
                    contentDescription = stringResource(Res.string.more_options),
                    tint = COUITheme.colorScheme.labelTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
            OverlayListPopup(
                show = showMenu,
                alignment = PopupPositionProvider.Align.End,
                onDismissRequest = { showMenu = false },
            ) {
                ListPopupColumn {
                    DropdownImpl(
                        text = stringResource(Res.string.open),
                        optionSize = 3,
                        isSelected = false,
                        index = 0,
                        onSelectedIndexChange = {
                            showMenu = false
                            onOpenApp()
                        },
                    )
                    DropdownImpl(
                        text = stringResource(Res.string.copy_package_name),
                        optionSize = 3,
                        isSelected = false,
                        index = 1,
                        onSelectedIndexChange = {
                            showMenu = false
                            onCopyPackageName()
                        },
                    )
                    DropdownImpl(
                        text = stringResource(Res.string.uninstall),
                        optionSize = 3,
                        isSelected = false,
                        index = 2,
                        onSelectedIndexChange = {
                            showMenu = false
                            onUninstall()
                        },
                    )
                }
            }
        }
    }
}
