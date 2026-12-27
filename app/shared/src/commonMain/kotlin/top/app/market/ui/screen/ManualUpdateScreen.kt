package top.app.market.ui.screen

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.resources.Res
import top.app.market.resources.manual_update
import top.app.market.resources.manual_update_available
import top.app.market.resources.manual_update_check
import top.app.market.resources.manual_update_current
import top.app.market.resources.manual_update_no_apk
import top.app.market.resources.manual_update_package
import top.app.market.resources.manual_update_recognized_no_update
import top.app.market.resources.manual_update_version_code
import top.app.market.resources.update
import top.app.market.ui.component.AppActionButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CouiVerticalScrollBar
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.formatSize
import top.app.market.viewmodel.ManualUpdateViewModel
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import top.app.market.ui.component.liquid.GlassCard as Card
import io.github.suqi8.coui.kmp.basic.LoadingButton
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun ManualUpdateScreen(
    viewModel: ManualUpdateViewModel,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val updateText = stringResource(Res.string.update)
    val listState = rememberLazyListState()

    MarketScaffold(
        title = stringResource(Res.string.manual_update),
        onBack = onBack,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                    end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                    top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                ),
            ) {
                item(key = "package") {
                    TextField(
                        value = state.packageName,
                        onValueChange = viewModel::setPackageName,
                        label = stringResource(Res.string.manual_update_package),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item(key = "version") {
                    TextField(
                        value = state.versionCode,
                        onValueChange = viewModel::setVersionCode,
                        label = stringResource(Res.string.manual_update_version_code),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "check") {
                    LoadingButton(
                        text = stringResource(Res.string.manual_update_check),
                        onClick = viewModel::check,
                        isLoading = state.loading,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (state.errorMessage.isNotBlank()) {
                    item(key = "error") {
                        Text(
                            text = state.errorMessage,
                            color = COUITheme.colorScheme.error,
                            style = COUITheme.textStyles.bodyXL,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                if (state.noApk) {
                    item(key = "no_apk") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.manual_update_no_apk),
                                color = COUITheme.colorScheme.labelPrimary,
                                style = COUITheme.textStyles.bodyXL,
                            )
                            if (state.recognizedNoUpdate) {
                                Text(
                                    text = stringResource(Res.string.manual_update_recognized_no_update),
                                    color = COUITheme.colorScheme.labelSecondaryVariant,
                                    style = COUITheme.textStyles.bodyM,
                                )
                            }
                        }
                    }
                }

                state.result?.let { app ->
                    item(key = "result") {
                        val packageName = app.packageName
                        val downloadState by remember(packageName) {
                            derivedStateOf { downloadStates.value[packageName] }
                        }
                        ManualUpdateResultCard(
                            app = app,
                            currentVersionCode = state.versionCode,
                            actionText = updateText,
                            downloadState = downloadState,
                            onOpenDetail = { onOpenDetail(app) },
                            onDownload = { viewModel.download(app) },
                            onInstallDownloaded = viewModel::installDownloaded,
                            onCancel = viewModel::cancelDownload,
                        )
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
    }
}

@Composable
private fun ManualUpdateResultCard(
    app: MarketAppInfo,
    currentVersionCode: String,
    actionText: String,
    downloadState: DownloadState?,
    onOpenDetail: () -> Unit,
    onDownload: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenDetail,
        showIndication = true,
        insideMargin = PaddingValues(16.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppIcon(
                url = app.icon,
                contentDescription = appDisplayName(app.displayName, app.source),
                size = 58.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = appDisplayName(app.displayName, app.source),
                    style = COUITheme.textStyles.headlineXS,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    app.packageName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                )
                Text(
                    stringResource(
                        Res.string.manual_update_current,
                        "-",
                        currentVersionCode,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                )
                Text(
                    stringResource(Res.string.manual_update_available, app.versionName, app.versionCode.toString()),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                )
                Text(
                    text = formatSize(app.apkSize),
                    style = COUITheme.textStyles.bodyM,
                    maxLines = 1,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                )
            }
            AppActionButton(
                packageName = app.packageName,
                actionText = actionText,
                actionKind = AppActionKind.UPDATE,
                downloadState = downloadState,
                onAction = onDownload,
                onResumeDownload = onDownload,
                onInstallDownloaded = onInstallDownloaded,
                onCancel = onCancel,
                modifier = Modifier.widthIn(min = 70.dp),
            )
        }
    }
}
