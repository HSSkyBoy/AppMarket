package top.app.market.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastFirst
import androidx.compose.ui.util.fastRoundToInt
import top.app.market.resources.Res
import top.app.market.resources.back
import top.app.market.ui.component.blur.BlurredBar
import top.app.market.ui.component.blur.LocalPageBackdrop
import top.app.market.ui.component.blur.progressiveBarBlur
import top.app.market.ui.component.blur.progressiveBottomBarBlur
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.component.blur.rememberMaterialBackdropProvider
import top.app.market.ui.component.blur.rememberPopupMaterialBlur
import top.app.market.ui.util.rememberIsWideScreen
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.anim.couiSpring
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopAppBarDefaults
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.VerticalScrollBar
import io.github.suqi8.coui.kmp.basic.glowScrollOffsetPx
import io.github.suqi8.coui.kmp.basic.rememberScrollBarAdapter
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.interfaces.ExperimentalScrollBarApi
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * Large collapsible top bar on phones; pinned [SmallTopAppBar] on wide screens where the side
 * navigation rail replaces the bottom bar and vertical space is scarce.
 */
@Composable
fun AdaptiveTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    color: Color = COUITheme.colorScheme.backgroundWithCard,
    backdrop: LayerBackdrop? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    searchState: TopAppBarSearchState? = null,
    settingsHomeStyle: Boolean = false,
    bottomContent: @Composable () -> Unit = {},
) {
    val glowContent: (@Composable BoxScope.() -> Unit)? = if (backdrop != null) {
        {
            TopAppBarGlow(
                backdrop = backdrop,
                scrollOffsetPx = scrollBehavior.glowScrollOffsetPx(),
                isDark = COUITheme.colorScheme.isDark,
                baseColor = COUITheme.colorScheme.backgroundWithCard,
                enabled = true,
            )
        }
    } else {
        null
    }
    if (rememberIsWideScreen()) {
        SmallTopAppBar(
            title = title,
            color = color,
            scrollBehavior = scrollBehavior,
            navigationIcon = navigationIcon,
            actions = actions,
            glow = glowContent,
            bottomContent = bottomContent,
        )
    } else {
        TopAppBar(
            title = title,
            color = color,
            scrollBehavior = scrollBehavior,
            navigationIcon = navigationIcon,
            actions = actions,
            expandedHeight = if (settingsHomeStyle) 116.dp else TopAppBarDefaults.ExpandedHeight,
            largeTitleFontSize = if (settingsHomeStyle) 40.sp else TopAppBarDefaults.largeTitleFontSize(),
            titlePadding = if (settingsHomeStyle) 24.dp else Dp.Unspecified,
            largeTitleBottomMargin = if (settingsHomeStyle) 18.dp else Dp.Unspecified,
            glow = glowContent,
            searchState = searchState,
            bottomContent = bottomContent,
        )
    }
}

/**
 * COUI top app bar variant whose expanded title area accepts arbitrary content. The measurement
 * and placement rules mirror TopAppBarLayout so the compact title stays centered while the
 * expanded content drives the collapse range.
 */
@Composable
fun CollapsibleContentTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    modifier: Modifier = Modifier,
    color: Color = COUITheme.colorScheme.backgroundWithCard,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedContentBehindToolbar: Boolean = false,
    applyWindowInsets: Boolean = true,
    expandedContent: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val toolbarHeightPx = with(density) { TopAppBarDefaults.CollapsedHeight.roundToPx() }
    val topInsetPx = if (expandedContentBehindToolbar && applyWindowInsets) {
        WindowInsets.systemBars.getTop(density)
    } else {
        0
    }
    val collapsedHeightPx = toolbarHeightPx + topInsetPx
    val heightOffset = remember(scrollBehavior) { { scrollBehavior.state.heightOffset } }
    val collapsedFraction = remember(scrollBehavior) { { scrollBehavior.state.collapsedFraction } }
    val expandedAlpha = remember(scrollBehavior) {
        { 1f - (collapsedFraction() * 3f).coerceIn(0f, 1f) }
    }
    val compactContentVisible by remember(scrollBehavior) {
        derivedStateOf { scrollBehavior.state.collapsedFraction * 3f >= 1f }
    }
    val compactTitleAlpha = remember { Animatable(if (compactContentVisible) 1f else 0f) }
    val compactTitleTranslationY = remember {
        Animatable(if (compactContentVisible) 0f else 20f)
    }

    LaunchedEffect(compactContentVisible) {
        if (compactContentVisible) {
            val showSpec = couiSpring<Float>(response = 0.3f, bounce = 0f)
            launch { compactTitleAlpha.animateTo(1f, showSpec) }
            launch { compactTitleTranslationY.animateTo(0f, showSpec) }
        } else {
            val hideSpec = couiSpring<Float>(response = 0.15f, bounce = 0f)
            launch { compactTitleAlpha.animateTo(0f, hideSpec) }
            launch { compactTitleTranslationY.animateTo(20f, hideSpec) }
        }
    }

    Layout(
        content = {
            Box(
                Modifier
                    .layoutId("navigationIcon")
                    .padding(start = TopAppBarDefaults.HorizontalPaddingCompact),
            ) {
                navigationIcon()
            }
            Box(
                Modifier
                    .layoutId("title")
                    .padding(horizontal = TopAppBarDefaults.HorizontalPaddingCompact)
                    .graphicsLayer {
                        alpha = compactTitleAlpha.value
                        translationY = compactTitleTranslationY.value
                    },
            ) {
                Text(
                    text = title,
                    color = COUITheme.colorScheme.labelPrimary,
                    fontSize = COUITheme.textStyles.headlineM.fontSize,
                    fontWeight = FontWeight.Medium,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Box(
                Modifier
                    .layoutId("actions")
                    .padding(end = TopAppBarDefaults.HorizontalPaddingCompact),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (compactContentVisible) actions()
                }
            }
            Box(
                Modifier
                    .layoutId("expandedContent")
                    .then(
                        if (expandedContentBehindToolbar) {
                            Modifier
                        } else {
                            Modifier.padding(top = TopAppBarDefaults.CollapsedHeight)
                        },
                    )
                    .graphicsLayer { alpha = expandedAlpha() },
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, heightOffset().fastRoundToInt()) }
                        .onSizeChanged { size ->
                            val expansionHeight = if (expandedContentBehindToolbar) {
                                (size.height - collapsedHeightPx).coerceAtLeast(0)
                            } else {
                                size.height
                            }
                            val limit = -expansionHeight.toFloat()
                            if (scrollBehavior.state.heightOffsetLimit != limit) {
                                scrollBehavior.state.heightOffsetLimit = limit
                            }
                        },
                ) {
                    expandedContent()
                }
            }
        },
        modifier = modifier
            .background(color)
            .then(
                if (!applyWindowInsets) {
                    Modifier
                } else {
                    Modifier
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                        )
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                        )
                        .then(
                            if (expandedContentBehindToolbar) {
                                Modifier
                            } else {
                                Modifier.windowInsetsPadding(
                                    WindowInsets.systemBars.only(WindowInsetsSides.Top),
                                )
                            },
                        )
                },
            )
            .clipToBounds()
            .pointerInput(Unit) { detectTapGestures { } },
    ) { measurables, constraints ->
        val navigation = measurables.fastFirst { it.layoutId == "navigationIcon" }
            .measure(constraints.copy(minWidth = 0, minHeight = 0))
        val actionIcons = measurables.fastFirst { it.layoutId == "actions" }
            .measure(constraints.copy(minWidth = 0, minHeight = 0))
        val availableTitleWidth = if (constraints.maxWidth == Constraints.Infinity) {
            constraints.maxWidth
        } else {
            (constraints.maxWidth - navigation.width - actionIcons.width).coerceAtLeast(0)
        }
        val title = measurables.fastFirst { it.layoutId == "title" }
            .measure(
                constraints.copy(
                    minWidth = 0,
                    maxWidth = if (availableTitleWidth == Constraints.Infinity) {
                        availableTitleWidth
                    } else {
                        (availableTitleWidth * 0.7f).fastRoundToInt()
                    },
                    minHeight = 0,
                ),
            )
        val expanded = measurables.fastFirst { it.layoutId == "expandedContent" }
            .measure(
                constraints.copy(
                    minWidth = 0,
                    minHeight = 0,
                    maxHeight = Constraints.Infinity,
                ),
            )
        val expansion = (expanded.height - collapsedHeightPx).coerceAtLeast(0)
        val barHeight = (collapsedHeightPx + expansion + heightOffset().fastRoundToInt())
            .coerceIn(collapsedHeightPx, collapsedHeightPx + expansion)
        val verticalCenter = topInsetPx + toolbarHeightPx / 2

        layout(constraints.maxWidth, barHeight) {
            expanded.placeRelative(x = 0, y = 0)
            navigation.placeRelative(
                x = 0,
                y = verticalCenter - navigation.height / 2,
            )
            var titleX = (constraints.maxWidth - title.width) / 2
            if (titleX < navigation.width) {
                titleX = navigation.width
            } else if (titleX + title.width > constraints.maxWidth - actionIcons.width) {
                titleX = constraints.maxWidth - actionIcons.width - title.width
            }
            title.placeRelative(
                x = titleX,
                y = verticalCenter - title.height / 2,
            )
            actionIcons.placeRelative(
                x = constraints.maxWidth - actionIcons.width,
                y = verticalCenter - actionIcons.height / 2,
            )
        }
    }
}

@Composable
fun CollapsibleMarketScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    expandedContentBehindToolbar: Boolean = false,
    expandedNavigationIconTint: Color = COUITheme.colorScheme.labelPrimary,
    showNavigationIcon: Boolean = true,
    applyWindowInsets: Boolean = true,
    expandedContent: @Composable () -> Unit,
    content: @Composable (
        innerPadding: PaddingValues,
        backdropModifier: Modifier,
        scrollBehavior: ScrollBehavior,
    ) -> Unit,
) {
    val scrollBehavior = COUIScrollBehavior()
    val backdrop = rememberBlurBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else COUITheme.colorScheme.backgroundWithCard
    val navigationIconTint = if (expandedContentBehindToolbar) {
        lerp(
            expandedNavigationIconTint,
            COUITheme.colorScheme.labelPrimary,
            (scrollBehavior.state.collapsedFraction * 3f).coerceIn(0f, 1f),
        )
    } else {
        COUITheme.colorScheme.labelPrimary
    }

    Scaffold(
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPageBackdrop provides backdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                BlurredBar(backdrop = backdrop, blurActive = blurActive) {
                    CollapsibleContentTopAppBar(
                        title = title,
                        color = barColor,
                        scrollBehavior = scrollBehavior,
                        navigationIcon = {
                            if (showNavigationIcon) {
                                val layoutDirection = LocalLayoutDirection.current
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = COUIIcons.Back,
                                        contentDescription = stringResource(Res.string.back),
                                        tint = navigationIconTint,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                                        },
                                    )
                                }
                            }
                        },
                        actions = actions,
                        expandedContentBehindToolbar = expandedContentBehindToolbar,
                        applyWindowInsets = applyWindowInsets,
                        expandedContent = expandedContent,
                    )
                }
            }
        },
        contentWindowInsets = if (applyWindowInsets) {
            WindowInsets.systemBars.union(WindowInsets.displayCutout)
        } else {
            WindowInsets(0)
        },
    ) { innerPadding ->
        val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        CompositionLocalProvider(
            LocalPageBackdrop provides backdrop,
            LocalPopupMaterialBlur provides popupBlur,
        ) {
            content(innerPadding, backdropModifier, scrollBehavior)
        }
    }
}

/**
 * 推進子頁面共用的可折疊磨砂頂欄腳手架。
 */
@Composable
fun MarketScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    searchState: TopAppBarSearchState? = null,
    bottomContent: @Composable (ScrollBehavior) -> Unit = {},
    content: @Composable (innerPadding: PaddingValues, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = COUIScrollBehavior()
    val backdrop = rememberBlurBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else COUITheme.colorScheme.backgroundWithCard

    Scaffold(
        modifier = modifier,
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPageBackdrop provides backdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                AdaptiveTopAppBar(
                    title = title,
                    color = barColor,
                    backdrop = backdrop.takeIf { blurActive },
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        val layoutDirection = LocalLayoutDirection.current
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = COUIIcons.Back,
                                contentDescription = stringResource(Res.string.back),
                                tint = COUITheme.colorScheme.labelPrimary,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                                },
                            )
                        }
                    },
                    actions = actions,
                    searchState = searchState,
                    bottomContent = { bottomContent(scrollBehavior) },
                )
            }
        },
    ) { innerPadding ->
        val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        CompositionLocalProvider(
            LocalPageBackdrop provides backdrop,
            LocalPopupMaterialBlur provides popupBlur,
        ) {
            content(innerPadding, backdropModifier, scrollBehavior)
        }
    }
}

/**
 * 底部導航各分頁共用的無返回鈕折疊頂欄腳手架。
 */
@Composable
fun MainTabScaffold(
    title: String,
    actions: @Composable RowScope.() -> Unit = {},
    searchState: TopAppBarSearchState? = null,
    settingsHomeStyle: Boolean = false,
    bottomContent: @Composable () -> Unit = {},
    content: @Composable (topPadding: Dp, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = COUIScrollBehavior()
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
                    title = title,
                    color = barColor,
                    backdrop = backdrop.takeIf { blurActive },
                    scrollBehavior = scrollBehavior,
                    actions = actions,
                    searchState = searchState,
                    settingsHomeStyle = settingsHomeStyle,
                    bottomContent = bottomContent,
                )
            }
        },
    ) { innerPadding ->
        val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        CompositionLocalProvider(
            LocalPageBackdrop provides backdrop,
            LocalPopupMaterialBlur provides popupBlur,
        ) {
            content(innerPadding.calculateTopPadding(), backdropModifier, scrollBehavior)
        }
    }
}

/** 動態頁專屬頂欄：只顯示折疊大標題，頂部與底部使用漸層模糊過渡。 */
@Composable
fun HidingMainTabScaffold(
    title: String,
    modifier: Modifier = Modifier,
    bottomTransitionHeight: Dp = 0.dp,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (topPadding: Dp, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = COUIScrollBehavior()
    val density = LocalDensity.current
    val surfaceColor = COUITheme.colorScheme.backgroundWithCard
    val statusBarGradientHeight = with(density) {
        (WindowInsets.statusBars.getTop(density).toDp() * 2).coerceAtLeast(56.dp)
    }
    val backdrop = rememberBlurBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val useProgressiveBlur = backdrop != null

    Scaffold(
        modifier = modifier,
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPageBackdrop provides backdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                Box {
                    TopAppBar(
                        title = "",
                        largeTitle = title,
                        color = Color.Transparent,
                        scrollBehavior = scrollBehavior,
                        actions = actions,
                    )
                    if (useProgressiveBlur) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(statusBarGradientHeight)
                                .graphicsLayer { alpha = scrollBehavior.state.collapsedFraction }
                                .progressiveBarBlur(backdrop),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(statusBarGradientHeight)
                                .graphicsLayer { alpha = scrollBehavior.state.collapsedFraction }
                                .background(
                                    Brush.verticalGradient(
                                        0f to surfaceColor.copy(alpha = 0.8f),
                                        1f to surfaceColor.copy(alpha = 0f),
                                    )
                                ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        CompositionLocalProvider(
            LocalPageBackdrop provides backdrop,
            LocalPopupMaterialBlur provides popupBlur,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                content(innerPadding.calculateTopPadding(), backdropModifier, scrollBehavior)
                if (bottomTransitionHeight > 0.dp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(bottomTransitionHeight)
                            .then(
                                if (useProgressiveBlur) {
                                    Modifier.progressiveBottomBarBlur(backdrop)
                                } else {
                                    Modifier.background(
                                        Brush.verticalGradient(
                                            0f to surfaceColor.copy(alpha = 0f),
                                            1f to surfaceColor.copy(alpha = 0.8f),
                                        ),
                                    )
                                },
                            ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun BoxScope.CouiVerticalScrollBar(
    listState: LazyListState,
    trackPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    VerticalScrollBar(
        adapter = rememberScrollBarAdapter(listState),
        modifier = modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        trackPadding = trackPadding,
    )
}

@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun BoxScope.CouiVerticalScrollBar(
    gridState: LazyGridState,
    trackPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    VerticalScrollBar(
        adapter = rememberScrollBarAdapter(gridState),
        modifier = modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        trackPadding = trackPadding,
    )
}

fun Modifier.deferredTopPadding(top: () -> Dp): Modifier = layout { measurable, constraints ->
    val topPx = top().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(
        Constraints(
            minWidth = constraints.minWidth,
            maxWidth = constraints.maxWidth,
            minHeight = (constraints.minHeight - topPx).coerceAtLeast(0),
            maxHeight = if (constraints.maxHeight == Constraints.Infinity) {
                Constraints.Infinity
            } else {
                (constraints.maxHeight - topPx).coerceAtLeast(0)
            },
        ),
    )
    val width = constraints.constrainWidth(placeable.width)
    val height = constraints.constrainHeight(placeable.height + topPx)
    layout(width, height) {
        placeable.place(0, topPx)
    }
}

/** COUI 17 標準頁面卡片外距（`COUILayoutGrid.CardMarginHorizontal`）。 */
val PageHorizontalPadding = 16.dp

/** 頁面與頂/底欄間的標準垂直間隙。 */
val PageVerticalPadding = 12.dp

/**
 * 全專案通用的分組標題。搭配 16.dp 頁邊距與 16.dp 卡片內邊距使用 32.dp 水平縮排
 * （對齊 COUI `PreferenceCategoryDefaults.TitleMarginStartLarge`）。
 */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 20.dp,
) {
    SmallTitle(
        text = text,
        modifier = modifier,
        insideMargin = PaddingValues(start = 32.dp, top = topPadding, end = 32.dp, bottom = 8.dp),
    )
}
