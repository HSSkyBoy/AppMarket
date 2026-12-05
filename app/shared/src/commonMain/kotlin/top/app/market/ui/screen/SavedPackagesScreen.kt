package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.domain.model.installer.SavedPackage
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.confirm
import top.app.market.resources.delete
import top.app.market.resources.install
import top.app.market.resources.install_success_message
import top.app.market.resources.install_success_title
import top.app.market.resources.install_waiting_message
import top.app.market.resources.installing_short
import top.app.market.resources.no_saved_packages
import top.app.market.resources.saved_package_delete_confirm
import top.app.market.resources.saved_packages
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.CouiVerticalScrollBar
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.panelBlur
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.formatTimeHm
import top.app.market.viewmodel.SavedPackagesViewModel
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.overlay.OverlayLoadingDialog
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun SavedPackagesScreen(
    viewModel: SavedPackagesViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deletingPackage by remember { mutableStateOf<SavedPackage?>(null) }
    var retainedDeletingName by remember { mutableStateOf("") }
    var retainedInstallingName by remember { mutableStateOf("") }
    var retainedInstalledName by remember { mutableStateOf("") }
    LaunchedEffect(deletingPackage?.fileName) {
        deletingPackage?.fileName?.let { retainedDeletingName = it }
    }
    LaunchedEffect(state.installingPackage?.displayName) {
        state.installingPackage?.displayName?.let { retainedInstallingName = it }
    }
    LaunchedEffect(state.installedPackage?.displayName) {
        state.installedPackage?.displayName?.let { retainedInstalledName = it }
    }

    MarketScaffold(
        title = stringResource(Res.string.saved_packages),
        onBack = onBack,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
        val listState = rememberLazyListState()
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
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                ),
            ) {
                when {
                    state.loading -> item(key = "loading") { LoadingBox(Modifier.fillParentMaxSize()) }
                    state.packages.isEmpty() -> item(key = "empty") {
                        MarketEmptyState(
                            title = stringResource(Res.string.no_saved_packages),
                            modifier = Modifier.fillParentMaxSize(),
                        )
                    }
                }
                itemsIndexed(
                    state.packages,
                    key = { _, pkg -> pkg.id },
                ) { index, pkg ->
                    CardSegmentContainer(
                        isFirst = index == 0,
                        isLast = index == state.packages.lastIndex,
                        dividerStartPadding = if (pkg.icon.isNotBlank()) 80.dp else 16.dp,
                        modifier = Modifier.animateItem(placementSpec = null),
                    ) {
                        SavedPackageRow(
                            pkg = pkg,
                            onInstall = { viewModel.install(pkg) },
                            onDelete = { deletingPackage = pkg },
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

        DeleteSavedPackageDialog(
            show = deletingPackage != null,
            packageName = deletingPackage?.fileName ?: retainedDeletingName,
            onDismiss = { deletingPackage = null },
            onDelete = {
                deletingPackage?.let(viewModel::delete)
                deletingPackage = null
            },
        )
        InstallWaitingDialog(
            show = state.installingPackage != null,
            packageName = state.installingPackage?.displayName ?: retainedInstallingName,
        )
        InstallSuccessDialog(
            show = state.installedPackage != null,
            packageName = state.installedPackage?.displayName ?: retainedInstalledName,
            onDismiss = viewModel::dismissInstallSuccess,
        )
    }
}

@Composable
private fun InstallWaitingDialog(
    show: Boolean,
    packageName: String,
) {
    val blur = panelBlur(MaterialBlurDefaults::dialog)
    OverlayLoadingDialog(
        show = show,
        title = stringResource(Res.string.installing_short),
        text = stringResource(Res.string.install_waiting_message, packageName),
        backgroundModifier = blur?.backgroundModifier ?: Modifier,
        backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
        materialStroke = blur != null,
        onDismissRequest = {},
    )
}

@Composable
private fun InstallSuccessDialog(
    show: Boolean,
    packageName: String,
    onDismiss: () -> Unit,
) {
    val blur = panelBlur(MaterialBlurDefaults::dialog)
    OverlayDialog(
        show = show,
        title = stringResource(Res.string.install_success_title),
        backgroundModifier = blur?.backgroundModifier ?: Modifier,
        backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
        materialStroke = blur != null,
        onDismissRequest = onDismiss,
    ) {
        Text(
            text = stringResource(Res.string.install_success_message, packageName),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            style = COUITheme.textStyles.bodyM,
            color = COUITheme.colorScheme.labelPrimary,
        )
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
private fun DeleteSavedPackageDialog(
    show: Boolean,
    packageName: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    val blur = panelBlur(MaterialBlurDefaults::dialog)
    OverlayDialog(
        show = show,
        title = stringResource(Res.string.delete),
        backgroundModifier = blur?.backgroundModifier ?: Modifier,
        backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
        materialStroke = blur != null,
        onDismissRequest = onDismiss,
    ) {
        Text(
            text = stringResource(Res.string.saved_package_delete_confirm, packageName),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = COUITheme.textStyles.bodyM,
            color = COUITheme.colorScheme.labelPrimary,
        )
        DialogButtonBar(
            negative = DialogButtonBarAction(
                text = stringResource(Res.string.cancel),
                onClick = onDismiss,
            ),
            positive = null,
            neutral = DialogButtonBarAction(
                text = stringResource(Res.string.confirm),
                onClick = onDelete,
            ),
        )
    }
}

@Composable
private fun SavedPackageRow(
    pkg: SavedPackage,
    onInstall: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pkg.icon.isNotBlank()) {
                AppIcon(
                    url = pkg.icon,
                    contentDescription = pkg.displayName,
                    size = 48.dp,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    pkg.displayName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    pkg.packageName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                )
                Text(
                    packageSummary(pkg),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = COUITheme.textStyles.bodyM,
                    color = COUITheme.colorScheme.labelSecondaryVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppCompactButton(
                text = stringResource(Res.string.install),
                onClick = onInstall,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            AppCompactButton(
                text = stringResource(Res.string.delete),
                onClick = onDelete,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun packageSummary(pkg: SavedPackage): String {
    val parts = listOfNotNull(
        pkg.versionName.takeIf { it.isNotBlank() },
        formatSize(pkg.size).takeIf { it.isNotBlank() },
        formatTimeHm(pkg.modifiedAt),
    )
    return parts.joinToString("  ")
}
