package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.domain.model.installer.InstallerAttributionMode
import top.app.market.domain.model.installer.InstallerFallbackMode
import top.app.market.domain.model.installer.InstallerMode
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.installer_attribution
import top.app.market.resources.installer_attribution_auto
import top.app.market.resources.installer_attribution_auto_summary
import top.app.market.resources.installer_attribution_custom
import top.app.market.resources.installer_attribution_custom_hint
import top.app.market.resources.installer_attribution_custom_summary
import top.app.market.resources.installer_attribution_custom_title
import top.app.market.resources.installer_attribution_google_play
import top.app.market.resources.installer_attribution_google_play_summary
import top.app.market.resources.installer_attribution_none
import top.app.market.resources.installer_attribution_none_summary
import top.app.market.resources.installer_delete_after_install
import top.app.market.resources.installer_delete_after_install_summary
import top.app.market.resources.installer_fallback
import top.app.market.resources.installer_fallback_none
import top.app.market.resources.installer_fallback_none_summary
import top.app.market.resources.installer_fallback_standard
import top.app.market.resources.installer_fallback_standard_summary
import top.app.market.resources.installer_fallback_third_party
import top.app.market.resources.installer_fallback_third_party_pick_hint
import top.app.market.resources.installer_fallback_third_party_pick_title
import top.app.market.resources.installer_fallback_third_party_summary
import top.app.market.resources.installer_mode_default
import top.app.market.resources.installer_mode_default_summary
import top.app.market.resources.installer_mode_root
import top.app.market.resources.installer_mode_root_summary
import top.app.market.resources.installer_mode_shizuku
import top.app.market.resources.installer_mode_shizuku_summary
import top.app.market.resources.installer_mode_third_party
import top.app.market.resources.installer_mode_third_party_summary
import top.app.market.resources.installer_auto_launch_confirm
import top.app.market.resources.installer_auto_launch_confirm_summary
import top.app.market.resources.installer_no_user_action
import top.app.market.resources.installer_no_user_action_summary
import top.app.market.resources.installer_none
import top.app.market.resources.installer_pick
import top.app.market.resources.installer_save_to_downloads
import top.app.market.resources.installer_save_to_downloads_summary
import top.app.market.resources.installer_section
import top.app.market.resources.save
import top.app.market.ui.component.CouiVerticalScrollBar
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.panelBlur
import top.app.market.viewmodel.InstallerPickerTarget
import top.app.market.viewmodel.InstallerSettingsViewModel
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.layout.ListDialogItem
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.overlay.OverlayInputDialog
import io.github.suqi8.coui.kmp.overlay.OverlaySingleChoiceDialog
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.github.suqi8.coui.kmp.preference.RadioButtonLocation
import io.github.suqi8.coui.kmp.preference.RadioButtonPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun InstallerSettingsScreen(
    viewModel: InstallerSettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    MarketScaffold(
        title = stringResource(Res.string.installer_section),
        onBack = onBack,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
        val listState = rememberLazyListState()
        val contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
            end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
            top = innerPadding.calculateTopPadding() + PageVerticalPadding,
            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
        )
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropModifier)
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                flingBehavior = rememberCOUIFlingBehavior(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = contentPadding,
            ) {
                item(key = "mode") {
                    val selectedInstaller = state.installerCandidates.firstOrNull {
                        it.packageName == state.thirdPartyInstallerPackage
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        CardListGroup {
                            item(key = "mode-standard") {
                                InstallerModeRow(
                                    label = stringResource(Res.string.installer_mode_default),
                                    summary = stringResource(Res.string.installer_mode_default_summary),
                                    selected = state.mode == InstallerMode.STANDARD,
                                    onClick = { viewModel.setMode(InstallerMode.STANDARD) },
                                )
                            }
                            item(key = "mode-root") {
                                InstallerModeRow(
                                    label = stringResource(Res.string.installer_mode_root),
                                    summary = stringResource(Res.string.installer_mode_root_summary),
                                    selected = state.mode == InstallerMode.ROOT,
                                    onClick = { viewModel.setMode(InstallerMode.ROOT) },
                                )
                            }
                            item(key = "mode-shizuku") {
                                InstallerModeRow(
                                    label = stringResource(Res.string.installer_mode_shizuku),
                                    summary = stringResource(Res.string.installer_mode_shizuku_summary),
                                    selected = state.mode == InstallerMode.SHIZUKU,
                                    onClick = { viewModel.setMode(InstallerMode.SHIZUKU) },
                                )
                            }
                            item(key = "mode-third-party") {
                                InstallerModeRow(
                                    label = stringResource(Res.string.installer_mode_third_party),
                                    summary = selectedInstaller?.label
                                        ?: stringResource(Res.string.installer_mode_third_party_summary),
                                    selected = state.mode == InstallerMode.THIRD_PARTY,
                                    onClick = viewModel::showThirdPartyInstallerPicker,
                                )
                            }
                        }
                    }
                }

                if (state.mode == InstallerMode.ROOT || state.mode == InstallerMode.SHIZUKU) {
                    item(key = "fallback") {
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
                        val selectedFallbackInstaller = state.installerCandidates.firstOrNull {
                            it.packageName == state.fallbackThirdPartyPackage
                        }
                        val fallbackSummary = when (state.fallbackMode) {
                            InstallerFallbackMode.NONE ->
                                stringResource(Res.string.installer_fallback_none_summary)
                            InstallerFallbackMode.STANDARD ->
                                stringResource(Res.string.installer_fallback_standard_summary)
                            InstallerFallbackMode.THIRD_PARTY -> {
                                val label = selectedFallbackInstaller?.label
                                    ?: state.fallbackThirdPartyPackage.takeIf { it.isNotBlank() }
                                if (label != null) {
                                    stringResource(Res.string.installer_fallback_third_party_summary, label)
                                } else {
                                    stringResource(Res.string.installer_fallback_third_party_pick_hint)
                                }
                            }
                        }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            CardListGroup {
                                item(key = "fallback-mode") {
                                    OverlayDropdownPreference(
                                        title = stringResource(Res.string.installer_fallback),
                                        summary = fallbackSummary,
                                        items = fallbackItems,
                                        selectedIndex = fallbackModes.indexOf(state.fallbackMode).coerceAtLeast(0),
                                        onSelectedIndexChange = { index ->
                                            fallbackModes.getOrNull(index)?.let(viewModel::setFallbackMode)
                                        },
                                    )
                                }
                                if (state.fallbackMode == InstallerFallbackMode.THIRD_PARTY) {
                                    item(key = "fallback-third-party-pick") {
                                        ArrowPreference(
                                            title = stringResource(Res.string.installer_fallback_third_party_pick_title),
                                            summary = selectedFallbackInstaller?.label
                                                ?: state.fallbackThirdPartyPackage.ifBlank {
                                                    stringResource(Res.string.installer_fallback_third_party_pick_hint)
                                                },
                                            onClick = viewModel::showFallbackThirdPartyInstallerPicker,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "attribution") {
                        val attributionModes = listOf(
                            InstallerAttributionMode.AUTO_BY_SOURCE,
                            InstallerAttributionMode.GOOGLE_PLAY,
                            InstallerAttributionMode.CUSTOM,
                            InstallerAttributionMode.NONE,
                        )
                        val attributionItems = listOf(
                            stringResource(Res.string.installer_attribution_auto),
                            stringResource(Res.string.installer_attribution_google_play),
                            stringResource(Res.string.installer_attribution_custom),
                            stringResource(Res.string.installer_attribution_none),
                        )
                        val attributionSummary = when (state.attributionMode) {
                            InstallerAttributionMode.AUTO_BY_SOURCE ->
                                stringResource(Res.string.installer_attribution_auto_summary)
                            InstallerAttributionMode.GOOGLE_PLAY ->
                                stringResource(Res.string.installer_attribution_google_play_summary)
                            InstallerAttributionMode.CUSTOM -> {
                                if (state.attributionCustomPackage.isNotBlank()) {
                                    stringResource(
                                        Res.string.installer_attribution_custom_summary,
                                        state.attributionCustomPackage,
                                    )
                                } else {
                                    stringResource(Res.string.installer_attribution_custom_hint)
                                }
                            }
                            InstallerAttributionMode.NONE ->
                                stringResource(Res.string.installer_attribution_none_summary)
                        }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            CardListGroup {
                                item(key = "attribution-mode") {
                                    OverlayDropdownPreference(
                                        title = stringResource(Res.string.installer_attribution),
                                        summary = attributionSummary,
                                        items = attributionItems,
                                        selectedIndex = attributionModes.indexOf(state.attributionMode).coerceAtLeast(0),
                                        onSelectedIndexChange = { index ->
                                            attributionModes.getOrNull(index)?.let(viewModel::setAttributionMode)
                                        },
                                    )
                                }
                                if (state.attributionMode == InstallerAttributionMode.CUSTOM) {
                                    item(key = "attribution-custom-pick") {
                                        ArrowPreference(
                                            title = stringResource(Res.string.installer_attribution_custom_title),
                                            summary = state.attributionCustomPackage.ifBlank {
                                                stringResource(Res.string.installer_attribution_custom_hint)
                                            },
                                            onClick = viewModel::showCustomAttributionDialog,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "save") {
                    val deleteAfterInstall = state.mode == InstallerMode.THIRD_PARTY
                    Card(modifier = Modifier.fillMaxWidth()) {
                        CardListGroup {
                            item(key = "save-downloads") {
                                SwitchPreference(
                                    title = stringResource(
                                        if (deleteAfterInstall) {
                                            Res.string.installer_delete_after_install
                                        } else {
                                            Res.string.installer_save_to_downloads
                                        },
                                    ),
                                    summary = stringResource(
                                        if (deleteAfterInstall) {
                                            Res.string.installer_delete_after_install_summary
                                        } else {
                                            Res.string.installer_save_to_downloads_summary
                                        },
                                    ),
                                    checked = if (deleteAfterInstall) !state.saveToDownloads else state.saveToDownloads,
                                    onCheckedChange = { checked ->
                                        viewModel.setSaveToDownloads(if (deleteAfterInstall) !checked else checked)
                                    },
                                )
                            }
                            if (state.mode == InstallerMode.STANDARD) {
                                item(key = "auto-launch-confirm") {
                                    SwitchPreference(
                                        title = stringResource(Res.string.installer_auto_launch_confirm),
                                        summary = stringResource(Res.string.installer_auto_launch_confirm_summary),
                                        checked = state.autoLaunchConfirmUi,
                                        onCheckedChange = viewModel::setAutoLaunchConfirmUi,
                                    )
                                }
                                if (state.userActionNotRequiredConfigurable) {
                                    item(key = "user-action-not-required") {
                                        SwitchPreference(
                                            title = stringResource(Res.string.installer_no_user_action),
                                            summary = stringResource(Res.string.installer_no_user_action_summary),
                                            checked = state.userActionNotRequiredEnabled,
                                            onCheckedChange = viewModel::setUserActionNotRequiredEnabled,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            CouiVerticalScrollBar(
                listState = listState,
                trackPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding(),
                ),
            )
        }

        val blur = panelBlur(MaterialBlurDefaults::dialog)
        val isPickingFallback = state.installerPickerTarget == InstallerPickerTarget.FALLBACK
        val pickerTitle = stringResource(
            if (isPickingFallback) Res.string.installer_fallback_third_party_pick_title else Res.string.installer_pick,
        )
        val selectedPickerPackage = if (isPickingFallback) {
            state.fallbackThirdPartyPackage
        } else {
            state.thirdPartyInstallerPackage
        }
        val pickerItems = remember(state.installerCandidates) {
            state.installerCandidates.map { candidate ->
                ListDialogItem(text = candidate.label, summary = candidate.packageName)
            }
        }
        if (state.installerCandidates.isNotEmpty()) {
            val selectedIndex = state.installerCandidates.indexOfFirst {
                it.packageName == selectedPickerPackage
            }
            OverlaySingleChoiceDialog(
                show = state.showInstallerPicker,
                items = pickerItems,
                selectedIndex = selectedIndex,
                onSelectedIndexChange = { index ->
                    state.installerCandidates.getOrNull(index)?.let(viewModel::selectThirdPartyInstaller)
                },
                backgroundModifier = blur?.backgroundModifier ?: Modifier,
                backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
                materialStroke = blur != null,
                title = pickerTitle,
                negative = DialogButtonBarAction(
                    text = stringResource(Res.string.cancel),
                    onClick = viewModel::dismissThirdPartyInstallerPicker,
                ),
                onDismissRequest = viewModel::dismissThirdPartyInstallerPicker,
            )
        } else {
            OverlayDialog(
                show = state.showInstallerPicker,
                title = pickerTitle,
                backgroundModifier = blur?.backgroundModifier ?: Modifier,
                backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
                materialStroke = blur != null,
                onDismissRequest = viewModel::dismissThirdPartyInstallerPicker,
            ) {
                Text(
                    text = stringResource(Res.string.installer_none),
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                DialogButtonBar(
                    negative = null,
                    positive = DialogButtonBarAction(
                        text = stringResource(Res.string.cancel),
                        recommended = true,
                        onClick = viewModel::dismissThirdPartyInstallerPicker,
                    ),
                )
            }
        }

        var customInput by remember(state.showCustomAttributionDialog, state.attributionCustomPackage) {
            mutableStateOf(state.attributionCustomPackage)
        }
        OverlayInputDialog(
            show = state.showCustomAttributionDialog,
            value = customInput,
            onValueChange = { customInput = it },
            backgroundModifier = blur?.backgroundModifier ?: Modifier,
            backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
            materialStroke = blur != null,
            title = stringResource(Res.string.installer_attribution_custom_title),
            label = stringResource(Res.string.installer_attribution_custom_title),
            negative = DialogButtonBarAction(
                text = stringResource(Res.string.cancel),
                onClick = viewModel::dismissCustomAttributionDialog,
            ),
            positive = DialogButtonBarAction(
                text = stringResource(Res.string.save),
                enabled = customInput.isNotBlank(),
                recommended = true,
                onClick = { viewModel.setAttributionCustomPackage(customInput) },
            ),
            onDismissRequest = viewModel::dismissCustomAttributionDialog,
        )
    }
}

@Composable
private fun InstallerModeRow(
    label: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    RadioButtonPreference(
        title = label,
        summary = summary,
        selected = selected,
        onClick = onClick,
        radioButtonLocation = RadioButtonLocation.End,
    )
}
