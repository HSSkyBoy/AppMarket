package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.clear_history
import top.app.market.resources.nav_search
import top.app.market.resources.no_results
import top.app.market.resources.open
import top.app.market.resources.reserve
import top.app.market.resources.search_hint
import top.app.market.resources.search_history
import top.app.market.resources.update
import top.app.market.ui.component.AdaptiveTopAppBar
import top.app.market.ui.component.AppRow
import top.app.market.ui.component.CouiVerticalScrollBar
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.LocalPageBackdrop
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.component.blur.rememberMaterialBackdropProvider
import top.app.market.ui.component.blur.rememberPopupMaterialBlur
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.ui.util.installActionText
import top.app.market.ui.util.rememberIsWideScreen
import top.app.market.viewmodel.SearchUiState
import top.app.market.viewmodel.SearchViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.CancelButton
import io.github.suqi8.coui.kmp.basic.InputField
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.SearchBar
import io.github.suqi8.coui.kmp.basic.SearchHistory
import io.github.suqi8.coui.kmp.basic.SearchHistoryDefaults
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun SearchTab(
    viewModel: SearchViewModel,
    bottomPadding: Dp,
    onOpenDetail: (MarketAppInfo) -> Unit,
    isCurrentPage: Boolean = true,
    focusRequestId: Int = 0,
) {
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val itemsByKey = remember(state.results) { state.results.associate { it.app.packageName as Any to it.app } }
    LaunchedEffect(isCurrentPage, listState, itemsByKey) {
        if (!isCurrentPage || itemsByKey.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { itemsByKey[it.key] }
        }
            .distinctUntilChanged()
            .collectLatest { visibleApps ->
                if (visibleApps.isNotEmpty()) {
                    delay(250L)
                    preloadManager.prefetchVisible(visibleApps)
                }
            }
    }

    // Infinite scroll: fire on entering the bottom zone; distinctUntilChanged stops a stale "at bottom"
    // from re-firing after a new search.
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { atBottom -> if (atBottom) viewModel.loadMore() }
    }
    // Reset scroll to top on every completed search (epoch changes even for a same-keyword re-search).
    LaunchedEffect(state.searchEpoch) {
        if (state.searchEpoch > 0) listState.scrollToItem(0)
    }

    val scrollBehavior = COUIScrollBehavior()
    val isWideScreen = rememberIsWideScreen()
    // 大标题折叠时把搜索框上方 12dp 收到 0；宽屏顶栏不折叠，恒为 0
    val collapsingTopPadding = Modifier.collapsingTopPadding(
        max = if (isWideScreen) 0.dp else 12.dp,
        fraction = { scrollBehavior.state.collapsedFraction },
    )
    var searchExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var handledFocusRequestId by remember { mutableIntStateOf(focusRequestId) }

    LaunchedEffect(focusRequestId) {
        if (isCurrentPage && focusRequestId != handledFocusRequestId) {
            handledFocusRequestId = focusRequestId
            searchExpanded = true
            // Let InputField apply its expanded state before requesting focus. This is required by
            // its Android 8 focus workaround, which temporarily disables the collapsed text field.
            withFrameNanos { }
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    // A search is "active" when the field is actually focused or a keyword is present (e.g. searched
    // via a history chip, which does not focus the field). Using the real focus state (not the
    // sticky `searchExpanded`, which only flips true on focus gain) keeps the cancel button and the
    // Back gating from sticking after focus is lost.
    val searchActive = isFocused || state.keyword.isNotEmpty()
    val dismissSearchInput: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val cancelSearch: () -> Unit = {
        viewModel.clearSearch()
        searchExpanded = false
        dismissSearchInput()
    }

    // While a search is active, Back clears it first (taking priority over the pager's
    // back-to-home handler); only once there is no active search does Back fall through.
    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = isCurrentPage && searchActive,
        onBackCompleted = cancelSearch,
    )

    val backdrop = rememberBlurBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else COUITheme.colorScheme.backgroundWithCard

    Scaffold(
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPageBackdrop provides backdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                AdaptiveTopAppBar(
                    title = stringResource(Res.string.nav_search),
                    color = barColor,
                    backdrop = backdrop.takeIf { blurActive },
                    scrollBehavior = scrollBehavior,
                    bottomContent = {
                        SearchBar(
                            inputField = {
                                InputField(
                                    query = state.keyword,
                                    onQueryChange = viewModel::setKeyword,
                                    onSearch = {
                                        viewModel.runSearch()
                                        dismissSearchInput()
                                    },
                                    expanded = searchExpanded,
                                    onExpandedChange = { searchExpanded = it },
                                    label = stringResource(Res.string.search_hint),
                                    interactionSource = interactionSource,
                                    modifier = Modifier.focusRequester(focusRequester),
                                )
                            },
                            onExpandedChange = { expanded ->
                                if (expanded) searchExpanded = true else cancelSearch()
                            },
                            expanded = searchActive,
                            outsideEndAction = {
                                CancelButton(
                                    onClick = cancelSearch,
                                    text = stringResource(Res.string.cancel),
                                )
                            },
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .then(collapsingTopPadding),
                        ) {}
                    },
                )
            }
        },
    ) { innerPadding ->
        val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        val contentPadding = PaddingValues(
            start = PageHorizontalPadding,
            end = PageHorizontalPadding,
            top = innerPadding.calculateTopPadding() + PageVerticalPadding,
            bottom = bottomPadding + PageVerticalPadding,
        )
        val scrollPadding = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            bottom = bottomPadding,
        )
        CompositionLocalProvider(
            LocalPageBackdrop provides backdrop,
            LocalPopupMaterialBlur provides popupBlur,
        ) {
            Box(Modifier.fillMaxHeight()) {
                Crossfade(
                    targetState = state.loading && state.results.isEmpty(),
                    modifier = Modifier
                        .fillMaxSize()
                        .then(backdropModifier),
                    label = "search",
                ) { fullScreenLoading ->
                    if (fullScreenLoading) {
                        LoadingBox(Modifier.fillMaxSize().padding(contentPadding))
                    } else {
                        SearchResultsList(
                            state = state,
                            listState = listState,
                            downloadStates = downloadStates,
                            contentPadding = contentPadding,
                            scrollPadding = scrollPadding,
                            scrollBehavior = scrollBehavior,
                            viewModel = viewModel,
                            onSearchHistory = { item ->
                                viewModel.searchWith(item)
                                dismissSearchInput()
                            },
                            onOpenDetail = onOpenDetail,
                        )
                    }
                }
            }
        }
    }
}

/** 顶部留白按 [fraction] 从 [max] 收到 0，在布局阶段求值，组合不订阅折叠进度。 */
private fun Modifier.collapsingTopPadding(max: Dp, fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val extra = (max.toPx() * (1f - fraction())).roundToInt().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.offset(vertical = -extra))
    layout(placeable.width, placeable.height + extra) {
        placeable.place(0, extra)
    }
}

@Composable
private fun SearchResultsList(
    state: SearchUiState,
    listState: LazyListState,
    downloadStates: State<Map<String, DownloadState>>,
    contentPadding: PaddingValues,
    scrollPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    viewModel: SearchViewModel,
    onSearchHistory: (String) -> Unit,
    onOpenDetail: (MarketAppInfo) -> Unit,
) {
    val installText = installActionText()
    val updateText = stringResource(Res.string.update)
    val openText = stringResource(Res.string.open)
    val reserveText = stringResource(Res.string.reserve)
    val noResults = stringResource(Res.string.no_results)
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = contentPadding,
            flingBehavior = rememberCOUIFlingBehavior(),
        ) {
            // Compact spinner only for a re-search (results present) — a fresh search uses the centered
            // full-screen one; the gate also prevents a stray spinner mid-Crossfade (loading true, no results).
            if (state.loading && state.results.isNotEmpty()) item(key = "loading") { LoadingBox() }
            if (state.errorMessage.isNotEmpty()) {
                item(key = "error") {
                    MarketEmptyState(
                        title = state.errorMessage,
                        modifier = if (state.results.isEmpty()) {
                            Modifier.fillParentMaxHeight(0.75f)
                        } else {
                            Modifier.fillMaxWidth().padding(vertical = 16.dp)
                        },
                    )
                }
            } else if (state.showNoResults) {
                item(key = "empty") {
                    MarketEmptyState(
                        title = noResults,
                        modifier = Modifier.fillParentMaxHeight(0.75f),
                    )
                }
            }

            if (state.results.isEmpty() && state.keyword.isBlank() && state.history.isNotEmpty()) {
                item(key = "history") {
                    SearchHistory(
                        title = stringResource(Res.string.search_history),
                        items = state.history,
                        onItemClick = onSearchHistory,
                        onClear = viewModel::clearHistory,
                        maxLinesFolded = 2,
                        clearContentDescription = stringResource(Res.string.clear_history),
                        insideMargin = PaddingValues(
                            top = SearchHistoryDefaults.TopPadding,
                            bottom = SearchHistoryDefaults.BottomPadding,
                        ),
                    )
                }
            }

        items(state.results, key = { it.app.packageName }) { item ->
            val app = item.app
            val packageName = app.packageName
            val downloadState by remember(packageName) {
                derivedStateOf { downloadStates.value[packageName] }
            }
            AppRow(
                app = app,
                modifier = Modifier.animateItem(placementSpec = null),
                actionText = when (item.actionKind) {
                    AppActionKind.INSTALL -> installText
                    AppActionKind.UPDATE -> updateText
                    AppActionKind.OPEN -> openText
                    AppActionKind.RESERVE -> reserveText
                },
                actionKind = item.actionKind,
                downloadState = downloadState,
                onOpenDetail = { onOpenDetail(app) },
                onAction = { viewModel.onAction(item) },
                onResumeDownload = { viewModel.download(app, item.actionKind == AppActionKind.UPDATE) },
                onInstallDownloaded = viewModel::installDownloaded,
                onCancel = viewModel::cancelDownload,
                showSearchTags = true,
                showSourceTag = state.sources.size > 1,
            )
        }

            if (state.loadingMore) {
                item(key = "loadmore") { LoadingBox() }
            }
        }
        CouiVerticalScrollBar(
            listState = listState,
            trackPadding = scrollPadding,
        )
    }
}
