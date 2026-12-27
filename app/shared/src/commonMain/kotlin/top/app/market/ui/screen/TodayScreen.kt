package top.app.market.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.today.TodayArticle
import top.app.market.domain.model.today.TodayFeaturedItem
import top.app.market.resources.Res
import top.app.market.resources.golden_award
import top.app.market.resources.nav_today
import top.app.market.resources.num_updates_pending
import top.app.market.resources.view
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CouiVerticalScrollBar
import top.app.market.ui.component.HidingMainTabScaffold
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.theme.LocalEnableFloatingBottomBar
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.todayAwardLabel
import top.app.market.ui.util.todayAppSummary
import top.app.market.viewmodel.TodayViewModel
import top.app.market.viewmodel.UpdatesViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import top.app.market.ui.component.liquid.GlassCard as Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlin.math.ceil

private val PaperCardRadius = CardDefaults.CornerRadius
private val TodayGridMinCellWidth = 320.dp

/** 中等宽度下切换为两列的网格可用宽度（已扣除页面水平边距）。 */
private val TodayGridTwoColumnMinWidth = 400.dp

/** 卡片宽度低于该值（今日页两列布局）时，卡内文案改用更紧凑的字号与内距。 */
private val TodayCardCompactMaxWidth = 300.dp

/** 超过该可用宽度后交回 [GridCells.Adaptive]，保持平板 / 桌面原有的自适应列数。 */
private val TodayGridAdaptiveMinWidth = 960.dp

/**
 * 今日页卡片网格的列数策略。
 *
 * 折叠屏展开后窗口宽度已经越过 `rememberIsWideScreen()` 的 600dp 宽屏阈值，页面因此切到侧边
 * 导航栏布局，但导航栏会吃掉一截宽度，真正的网格区往往只剩 450dp～600dp，
 * `GridCells.Adaptive(320.dp)` 在这段宽度里只能排出一列。这里改为按实际可用宽度显式定列：
 * 中等宽度两列，够宽时再交回 `Adaptive` 保持平板三列及更宽屏幕的自适应表现，手机竖屏仍为单列。
 */
internal fun todayGridColumns(availableWidth: Dp): GridCells = when {
    availableWidth >= TodayGridAdaptiveMinWidth -> GridCells.Adaptive(TodayGridMinCellWidth)
    availableWidth >= TodayGridTwoColumnMinWidth -> GridCells.Fixed(2)
    else -> GridCells.Fixed(1)
}

@Composable
fun TodayTab(
    viewModel: TodayViewModel,
    bottomPadding: Dp,
    onClickArticle: (TodayArticle) -> Unit,
    updatesViewModel: UpdatesViewModel? = null,
    onClickViewUpdates: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState = updatesViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val listState = rememberLazyGridState()
    val currentState by rememberUpdatedState(state)
    val pendingUpdates =
        if (updateState != null && !updateState.loading) updateState.updates else emptyList()
    val showUpdatesCard = pendingUpdates.isNotEmpty()
    val enableFloatingBottomBar = LocalEnableFloatingBottomBar.current

    LaunchedEffect(showUpdatesCard) {
        if (listState.firstVisibleItemIndex <= 1 && listState.firstVisibleItemScrollOffset == 0) {
            listState.requestScrollToItem(0)
        }
    }

    LaunchedEffect(listState, viewModel) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val nearEnd = lastVisible >= 0 &&
                    layoutInfo.totalItemsCount > 0 &&
                    lastVisible >= layoutInfo.totalItemsCount - 3
            nearEnd &&
                    !currentState.feedLoading &&
                    !currentState.feedLoadingMore &&
                    currentState.feed.hasMore &&
                    currentState.feedError.isBlank()
        }
            .distinctUntilChanged()
            .collect { shouldLoadMore -> if (shouldLoadMore) viewModel.loadMore() }
    }

    HidingMainTabScaffold(
        title = stringResource(Res.string.nav_today),
        bottomTransitionHeight = if (enableFloatingBottomBar) {
            bottomPadding + PageVerticalPadding
        } else {
            0.dp
        },
    ) { topPadding, backdropModifier, scrollBehavior ->
        val initialLoading = state.feedLoading && state.feed.items.isEmpty()
        Crossfade(
            targetState = initialLoading,
            modifier = Modifier
                .fillMaxSize()
                .background(COUITheme.colorScheme.backgroundWithCard)
                .then(backdropModifier),
            label = "today",
        ) { loading ->
            if (loading) {
                LoadingBox(
                    Modifier.fillMaxSize().padding(
                        top = topPadding + PageVerticalPadding,
                        bottom = bottomPadding + PageVerticalPadding,
                    ),
                )
                return@Crossfade
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val gridColumns = todayGridColumns(
                    (maxWidth - PageHorizontalPadding * 2).coerceAtLeast(0.dp),
                )
                LazyVerticalGrid(
                    columns = gridColumns,
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = PageHorizontalPadding,
                        end = PageHorizontalPadding,
                        top = topPadding + PageVerticalPadding,
                        bottom = bottomPadding + PageVerticalPadding,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    flingBehavior = rememberCOUIFlingBehavior(),
                ) {
                    if (showUpdatesCard) {
                        item(
                            key = "updates",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            var pendingCardVisible by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { pendingCardVisible = true }
                            AnimatedVisibility(
                                visible = pendingCardVisible,
                                enter = fadeIn(tween(220)) +
                                        expandVertically(tween(300), expandFrom = Alignment.Top),
                            ) {
                                PendingUpdatesCard(
                                    updates = pendingUpdates,
                                    onClick = onClickViewUpdates,
                                    modifier = Modifier.padding(bottom = 20.dp),
                                )
                            }
                        }
                    }
                    items(state.feed.items, key = { "feed-${it.rId.ifBlank { it.articleLink }}" }) { item ->
                        FeaturedArticleCard(
                            item = item,
                            fullCoverOverlay = state.source.capabilities.todayFullCoverOverlay,
                            modifier = Modifier
                                .animateItem(placementSpec = null)
                                .padding(bottom = 20.dp),
                        ) {
                            openArticle(item, onClickArticle)
                        }
                    }
                    if (state.feedLoading || state.feedLoadingMore) {
                        item(
                            key = "feed-loading",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                InfiniteProgressIndicator(size = 24.dp)
                            }
                        }
                    }
                    if (state.feedError.isNotBlank()) {
                        item(
                            key = "feed-error",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Text(
                                text = state.feedError,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = viewModel::retryFeed)
                                    .padding(16.dp),
                                color = COUITheme.colorScheme.labelSecondaryVariant,
                                style = COUITheme.textStyles.bodyM.copy(lineHeight = 18.sp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                CouiVerticalScrollBar(
                    gridState = listState,
                    trackPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
                )
            }
        }
    }
}

private fun openArticle(item: TodayFeaturedItem, onClickArticle: (TodayArticle) -> Unit) {
    val articleId = item.rId.ifBlank { return }
    onClickArticle(
        TodayArticle(
            rId = articleId,
            title = item.title,
            awardName = item.awardName,
            headerImage = item.coverImage,
            richTextHtml = item.summary,
            app = item.app ?: item.apps.singleOrNull(),
            apps = item.apps,
            showTitleLabel = item.showTitleLabel,
            showCoverText = item.showCoverText,
        ),
    )
}

@Composable
private fun PendingUpdatesCard(
    updates: List<MarketAppInfo>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstRow = remember(updates) { updates.filterIndexed { index, _ -> index % 2 == 0 } }
    val secondRow = remember(updates) { updates.filterIndexed { index, _ -> index % 2 == 1 } }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val rowCapacity = ((maxWidth - 8.dp) / 80.dp).toInt().coerceAtLeast(1)
        val fitsOneRow = updates.size <= rowCapacity
        val singleRowLayout = updates.size <= rowCapacity * 2

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = PaperCardRadius,
            insideMargin = PaddingValues(0.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.num_updates_pending, updates.size),
                        color = COUITheme.colorScheme.labelPrimary,
                        style = COUITheme.textStyles.headlineM.copy(lineHeight = 24.sp),
                    )
                    AppButton(
                        text = stringResource(Res.string.view),
                        onClick = onClick,
                        minHeight = 34.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    )
                }
                Spacer(Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    when {
                        fitsOneRow -> StaticIconRow(updates)
                        singleRowLayout -> ScrollingIconRow(updates, moveLeft = true)
                        else -> Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            ScrollingIconRow(firstRow, moveLeft = true)
                            ScrollingIconRow(secondRow, moveLeft = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaticIconRow(
    apps: List<MarketAppInfo>,
    modifier: Modifier = Modifier,
    iconSize: Dp = 64.dp,
    itemWidth: Dp = 80.dp,
    rowHeight: Dp = 64.dp,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight)
            .padding(start = 16.dp - (itemWidth - iconSize) / 2),
        horizontalArrangement = Arrangement.Start,
    ) {
        apps.forEach { app ->
            Box(
                modifier = Modifier.size(width = itemWidth, height = rowHeight),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    url = app.icon,
                    contentDescription = appDisplayName(app.displayName, app.source),
                    size = iconSize,
                )
            }
        }
    }
}

@Composable
internal fun ScrollingIconRow(
    apps: List<MarketAppInfo>,
    moveLeft: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 64.dp,
    itemWidth: Dp = 80.dp,
    rowHeight: Dp = 64.dp,
) {
    if (apps.isEmpty()) {
        Box(modifier.fillMaxWidth().height(rowHeight))
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight)
    ) {
        val minLoopItems = ceil(maxWidth / itemWidth).toInt().coerceAtLeast(1)
        val loopApps = remember(apps, minLoopItems) {
            if (apps.size >= minLoopItems) {
                apps
            } else {
                List(minLoopItems) { index -> apps[index % apps.size] }
            }
        }

        val transition = rememberInfiniteTransition(label = if (moveLeft) "left" else "right")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (loopApps.size * 2500).coerceAtLeast(12_000), // 调整速度
                    easing = LinearEasing,
                ),
            ),
            label = "progress",
        )

        val cycleWidth = itemWidth * loopApps.size
        val cycleWidthPx = with(LocalDensity.current) { cycleWidth.toPx() }

        repeat(2) { copyIndex ->
            Row(
                modifier = Modifier
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
                    .width(cycleWidth)
                    .graphicsLayer {
                        translationX = if (moveLeft) {
                            copyIndex * cycleWidthPx - progress * cycleWidthPx
                        } else {
                            (copyIndex - 1) * cycleWidthPx + progress * cycleWidthPx
                        }
                    },
            ) {
                loopApps.forEachIndexed { index, app ->
                    Box(
                        modifier = Modifier.size(width = itemWidth, height = rowHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(
                            url = app.icon,
                            contentDescription = if (copyIndex == 0 && index < apps.size) {
                                appDisplayName(app.displayName, app.source)
                            } else {
                                null
                            },
                            size = iconSize,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdaptiveAppIconRow(
    apps: List<MarketAppInfo>,
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    itemSpacing: Dp = 16.dp,
) {
    BoxWithConstraints(modifier = modifier.height(iconSize)) {
        val requiredWidth = if (apps.isEmpty()) {
            0.dp
        } else {
            iconSize * apps.size + itemSpacing * (apps.size - 1)
        }
        if (requiredWidth > maxWidth) {
            ScrollingIconRow(
                apps = apps,
                moveLeft = true,
                iconSize = iconSize,
                itemWidth = iconSize + itemSpacing,
                rowHeight = iconSize,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(iconSize),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                apps.forEach { app ->
                    AppIcon(
                        url = app.icon,
                        contentDescription = appDisplayName(app.displayName, app.source),
                        size = iconSize,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedArticleCard(
    item: TodayFeaturedItem,
    modifier: Modifier = Modifier,
    fullCoverOverlay: Boolean = false,
    onClick: () -> Unit,
) {
    val fallbackColor = COUITheme.colorScheme.primary
    var gradientColor by remember(item.coverImage, fallbackColor) { mutableStateOf(fallbackColor) }
    var coverRatio by remember(item.coverImage) { mutableStateOf<Float?>(null) }
    val app = item.app ?: item.apps.singleOrNull()
    val hasCover = item.coverImage.isNotBlank()
    val coverSizeModifier = Modifier
        .fillMaxWidth()
        .then(
            if (coverRatio != null) {
                Modifier.aspectRatio(coverRatio!!)
            } else {
                Modifier.height(330.dp)
            }
        )

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = PaperCardRadius,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = gradientColor,
            contentColor = COUITheme.colorScheme.onPrimary,
        ),
        onClick = onClick,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < TodayCardCompactMaxWidth
            // 小米今日整卡覆盖：两行文案与应用行都叠加在封面上；其余来源保持两行文案覆盖 + 应用行附加
            if (fullCoverOverlay && hasCover) {
                Box(coverSizeModifier) {
                    FeaturedCoverImage(
                        item = item,
                        modifier = Modifier.fillMaxSize(),
                        onGradientColor = { gradientColor = it },
                        onCoverSize = { width, height -> coverRatio = width.toFloat() / height },
                    )
                    if (item.showCoverText) {
                        CoverScrim(gradientColor)
                        Column(Modifier.fillMaxWidth().align(Alignment.BottomStart)) {
                            EditorialFeatureContent(item, compact = compact)
                            if (app != null) AppFeatureContent(app, compact = compact)
                        }
                    } else if (app != null) {
                        AppFeatureContent(app, appBarColor = gradientColor, compact = compact)
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    if (hasCover) {
                        Box(coverSizeModifier) {
                            FeaturedCoverImage(
                                item = item,
                                modifier = Modifier.fillMaxSize(),
                                onGradientColor = { gradientColor = it },
                                onCoverSize = { width, height -> coverRatio = width.toFloat() / height },
                            )
                            if (item.showCoverText) {
                                CoverScrim(gradientColor)
                                EditorialFeatureContent(
                                    item = item,
                                    modifier = Modifier.align(Alignment.BottomStart),
                                    compact = compact,
                                )
                            }
                        }
                    }
                    if (app != null) {
                        AppFeatureContent(
                            app = app,
                            appBarColor = gradientColor.takeUnless { hasCover && item.showCoverText },
                            compact = compact,
                        )
                    } else if (item.showCoverText) {
                        EditorialFeatureContent(item, compact = compact)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedCoverImage(
    item: TodayFeaturedItem,
    modifier: Modifier = Modifier,
    onGradientColor: (Color) -> Unit,
    onCoverSize: (width: Int, height: Int) -> Unit,
) {
    AppAsyncImage(
        url = item.coverImage,
        contentDescription = item.title,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        onDominantColor = onGradientColor,
        onLoaded = { image ->
            if (image.width > 0 && image.height > 0) {
                onCoverSize(image.width, image.height)
            }
        },
        showLoadingIndicator = true,
        loadingIndicatorAlignment = BiasAlignment(0f, -0.25f),
        loadingIndicatorColor = COUITheme.colorScheme.onPrimary,
    )
}

@Composable
private fun CoverScrim(color: Color) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to color.copy(alpha = 0f),
                    0.54f to color.copy(alpha = 0f),
                    0.76f to color,
                    1f to color,
                ),
            ),
    )
}

@Composable
private fun EditorialFeatureContent(
    item: TodayFeaturedItem,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val label = item.awardName.ifBlank { stringResource(Res.string.golden_award) }
    val appName = (item.app ?: item.apps.singleOrNull())?.displayName
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(if (compact) 12.dp else 16.dp),
    ) {
        if (item.showTitleLabel) {
            FeatureLabel(todayAwardLabel(label, item.title, appName), compact = compact)
        }
        FeatureTitle(item.summary.ifBlank { item.title }, compact = compact)
    }
}


@Composable
private fun AppFeatureContent(
    app: MarketAppInfo,
    appBarColor: Color? = null,
    compact: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(appBarColor ?: COUITheme.colorScheme.labelPrimary.copy(alpha = 0.10f))
            .padding(if (compact) 12.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            url = app.icon,
            contentDescription = appDisplayName(app.displayName, app.source),
            size = if (compact) 40.dp else 48.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = appDisplayName(app.displayName, app.source),
                color = COUITheme.colorScheme.onPrimary,
                style = if (compact) {
                    COUITheme.textStyles.bodyL.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 19.sp,
                    )
                } else {
                    COUITheme.textStyles.headlineXS.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 22.sp,
                    )
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FeatureSummary(app.todayAppSummary(), compact = compact)
        }
    }
}

@Composable
private fun FeatureLabel(text: String, compact: Boolean = false) {
    Text(
        text = text,
        color = COUITheme.colorScheme.onPrimary.copy(alpha = 0.6f),
        style = if (compact) {
            COUITheme.textStyles.bodyS.copy(lineHeight = 16.sp)
        } else {
            COUITheme.textStyles.bodyM.copy(lineHeight = 16.sp)
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.graphicsLayer {
            blendMode = BlendMode.Plus
        }
    )
}

@Composable
private fun FeatureTitle(text: String, compact: Boolean = false) {
    Text(
        text = text,
        color = COUITheme.colorScheme.onPrimary,
        style = if (compact) {
            COUITheme.textStyles.headlineXS.copy(lineHeight = 20.sp)
        } else {
            COUITheme.textStyles.headlineM.copy(lineHeight = 24.sp)
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FeatureSummary(text: String, compact: Boolean = false) {
    Text(
        text = text,
        color = COUITheme.colorScheme.onPrimary.copy(alpha = 0.4f),
        style = if (compact) {
            COUITheme.textStyles.bodyS.copy(lineHeight = 16.sp)
        } else {
            COUITheme.textStyles.bodyM.copy(lineHeight = 18.sp)
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.graphicsLayer {
            blendMode = BlendMode.Plus
        }
    )
}
