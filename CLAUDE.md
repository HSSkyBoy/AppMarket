# AppMarket 设计与开发规范

Kotlin Multiplatform（Android + Desktop）跨平台应用商店客户端，包名根路径为 `top.app.market`，UI 基于 **Compose Multiplatform 1.12.0 + COUI 2.1.0（ColorOS 17 设计体系，`io.github.suqi8.coui.kmp.*`）**。

项目架构、模块边界与安装管线说明见 [ARCHITECTURE.md](ARCHITECTURE.md)。

---

## 一、UI 设计规范：布局与间距

全局布局常量定义在 [MarketScaffold.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/MarketScaffold.kt)：

- **页面水平边距 `PageHorizontalPadding = 16.dp`**：对齐 COUI `COUILayoutGrid.CardMarginHorizontal`，所有卡片与独立区块的左右外距一律引用该常量，不写字面量。
- **页面垂直出入距 `PageVerticalPadding = 12.dp`**：所有滚动页面「顶栏底部 → 内容顶部」「内容末尾 → 页面底部」的额外留白一律引用该常量。
  - 出入距统一通过列表 `contentPadding` 实现（顶部 `顶栏 padding + PageVerticalPadding`、底部 `innerPadding/bottomPadding + PageVerticalPadding`），不用首 / 末 `Spacer` item 承载。
  - `bottomPadding: Dp` 参数只出现在主 Tab 页签名里（外层 `MainPage` 持有底栏，需透传其高度）；二级推入页一律使用自身脚手架的 `innerPadding`，签名不带 `bottomPadding`。
- **卡片 / 区块垂直间距**：普通列表 / 卡片间距为 `12.dp`～`20.dp`（设置卡片区块与详情主列表为 `16.dp`～`20.dp`），卡片自身不携带外部垂直边距，垂直节奏统一由列表 `verticalArrangement` 或分节标题控制。
- **分组标题与对齐规则**：
  - **设置 / 偏好页面**：使用 COUI 原生 `PreferenceCategory`（内置 `TitleMarginStartLarge = 32.dp`）搭配 `Card { CardListGroup { ... } }`；此时 `LazyColumn` 的 `contentPadding` **不要叠加 `PageHorizontalPadding`**，而是给每张 `Card` 加 `.padding(horizontal = PageHorizontalPadding)`，避免 `PreferenceCategory` 产生双重缩排（`16dp + 32dp`）。非首个分节使用 `Modifier.padding(top = PreferenceCategoryDefaults.TopMarginLarge)`。
  - **常规内容页**：使用 `SectionTitle`（封装 COUI `SmallTitle`，水平内边距 `32.dp` = `16.dp` 卡片外距 + `16.dp` 卡片内距；上方默认 `20.dp`，紧贴顶栏时传 `topPadding = 0.dp`；标题与下方内容间距 `8.dp`）。
- **视觉连续分段列表**：`LazyColumn` 禁止单 item 内塞入整卡多行；动态长列表统一拆成独立 item，并用 [SegmentedCard.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/SegmentedCard.kt) 的 `CardSegmentContainer(isFirst, isLast, dividerStartPadding)` 无缝拼接（列表 `spacedBy(0.dp)`），保证回收性能与 COUI `HorizontalDivider` 一致性。
- **特例页面**：关于页（视差背景）、今日文章页（沉浸式卡片）、悬浮液态玻璃底栏（`FloatingBottomBar.kt`、`ui/component/liquid/*`、`ui/component/animation/*` 为独立保留特效，未经明确要求不改动）。

---

## 二、UI 设计规范：COUI 17 组件与材质模糊

### 1. 原生组件优先

- **全面使用 COUI 2.1.0 组件**（`io.github.suqi8.coui.kmp.*`）：`Scaffold`、`TopAppBar` / `SmallTopAppBar`、`NavigationBar` / `NavigationRail`、`Card`、`CardListGroup`、`PreferenceCategory`、`ArrowPreference` / `SwitchPreference` / `RadioButtonPreference` / `OverlayDropdownPreference`、`Slider`、`TextField`、`SearchBar` / `TopAppBarSearchBar`、`SearchHistory`、`TagView`、`EmptyState`、`HorizontalDivider`、`VerticalScrollBar` 等。
- **圆角与形状**：
  - 卡片统一 `CardDefaults.CornerRadius`（`24.dp`），按钮统一 `ButtonDefaults.CornerRadius`，弹窗统一 `DialogDefaults.CornerRadius`（`45.dp`）。
  - 自定义形状禁止 `clip(RoundedCornerShape)`，一律改用 `io.github.suqi8.coui.kmp.squircle.*`（`SquircleShape`、`squircleBackground`、`squircleClip`、`squircleBorder`、`squircleSurface`）。
- **图标**：统一使用 `COUIIcons`（如 `COUIIcons.Back`、`COUIIcons.More`、`COUIIcons.Search` 等），返回图标需根据 `LocalLayoutDirection` 做 RTL 镜像。
- **`CardListGroup` 条件条目**：`CardListGroupScope.item` 签名为 `item(key, showDivider, content)`，没有 `visible` 参数；条件显示条目直接用 Kotlin `if (cond) { item(...) { ... } }` 包裹。
- **空态与错误态**：统一使用 [AppComponents.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/AppComponents.kt) 中的 `MarketEmptyState`（封装 COUI `EmptyState`），加载态使用 `LoadingBox`。
- **渐变遮罩与半透明卡片**：在半透明 `cardBackground` 上绘制文字渐隐遮罩时，必须使用 `COUITheme.colorScheme.cardBackground.compositeOver(COUITheme.colorScheme.backgroundWithCard)` 计算合成底色，避免浅/深色或 AMOLED 模式下出现色差。

### 2. 滚动物理与桌面端滚动条

- **滚动容器标准配置**：
  - 修饰符三件套：`.scrollEndHaptic().overScrollVertical().nestedScroll(scrollBehavior.nestedScrollConnection)`（无折叠行为的页面可省 `nestedScroll`）。
  - 惯性曲线：`flingBehavior = rememberCOUIFlingBehavior()`。
  - **垂直滚动条**：长列表与桌面可滚动区域在 `Box` 中叠加 [MarketScaffold.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/MarketScaffold.kt) 封装的 `CouiVerticalScrollBar(listState / gridState, trackPadding)`。

### 3. 实时材质模糊（Backdrop & Material Blur）

模糊桥接统一封装在 [BlurExt.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/blur/BlurExt.kt) 与 [MarketScaffold.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/MarketScaffold.kt) 中，新页面优先复用 `MarketScaffold` / `MainTabScaffold` / `CollapsibleMarketScaffold`：

- 顶栏磨砂与发光：`AdaptiveTopAppBar` 在宽屏使用固定 `SmallTopAppBar`、窄屏使用可折叠 `TopAppBar`，并接入 `TopAppBarGlow`；宽屏判定统一使用 `rememberIsWideScreen()`。
- **关键约束 1（`LocalPopupMaterialBlur` 注入位置）**：`LocalMaterialBackdrop`、`LocalPageBackdrop`、`LocalPopupMaterialBlur` 必须分别注入在 `Scaffold` 的 `topBar = { ... }` 与 `content = { ... }` 内部，**严禁包在 `Scaffold(...)` 外层**——否则 COUI `Scaffold` 会将 `LocalRootPopupHostInsideBackdrop` 置为 `true` 从而禁用弹窗模糊。
- **关键约束 2（`backdropModifier` 单一挂载）**：每个页面的 `backdropModifier`（`Modifier.layerBackdrop(backdrop)`）只能挂载在**一个**外层容器上，禁止同时挂到多个并存列表（如主列表 + 搜索结果列表）或多个 `HorizontalPager` 子页上。

### 4. 顶栏搜索模式

- **页面内嵌搜索**（如设置页、已安装应用页）：使用 `TopAppBarSearchBar` + `rememberTopAppBarSearchState` + `topAppBarSearchContent` / `topAppBarSearchResults` + `NavigationBackHandler`，通过脚手架的 `searchState` 与 `bottomContent` 接入；设置首页使用 `settingsHomeStyle = true`。
- **独立搜索 Tab**（[SearchScreen.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/screen/SearchScreen.kt)）：使用 `SearchBar` + `InputField` + `CancelButton` + COUI `SearchHistory`（置于已有水平边距的列表中时，为 `SearchHistory` 传入仅含上下的 `insideMargin` 以免双重水平留白）。

### 5. 弹窗与底部抽屉（Dialog & BottomSheet）

- **页内弹窗（位于 Scaffold 内）**：统一使用 `OverlayDialog` / `OverlayInputDialog` / `OverlaySingleChoiceDialog` / `OverlayLoadingDialog`，并传入 `panelBlur(MaterialBlurDefaults::dialog)` 提供的 `backgroundModifier`、`backgroundColor` 与 `materialStroke = blur != null`。
- **全局根弹窗（位于 Scaffold 外）**：[App.kt](app/shared/src/commonMain/kotlin/top/app/market/App.kt)、[AppUpdateDialog.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/AppUpdateDialog.kt)、[ClipboardLinkPrompt.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/navigation/ClipboardLinkPrompt.kt) 使用 `WindowDialog`。
- **底部抽屉**：使用 `OverlayBottomSheet` 搭配 `panelBlur(MaterialBlurDefaults::bottomSheet)`（图片沉浸式抽屉除外）。
- **插槽与按钮栏规范**：
  - 纯提示正文优先使用原生 `summary` 参数；可滚动文本、输入框或自定义视图放入 `customContent = { ... }`，不要手塞在 `DialogButtonBar` 上方。
  - 底部操作栏统一使用 `DialogButtonBar`（置于 `content` 槽位）。`neutral` 槽位默认红色，仅用于删除 / 清空等破坏性操作；若用于非破坏性第三按钮，显式传入 `neutralColors = DialogButtonBarDefaults.buttonColors()`（开启模糊时为 `materialButtonColors()`）。
  - 弹窗关闭时需保留最后一次非空展示数据并用 `show = data != null` 驱动，禁止在数据置空时直接 `return` 导致退场动画被截断。

---

## 三、UI 设计规范：按钮

- 常规操作按钮统一使用 [AppButton.kt](app/shared/src/commonMain/kotlin/top/app/market/ui/component/AppButton.kt) 中的 `AppButton` / `AppTextButton` / `AppCompactButton` / `AppActionButton`（异步提交按钮可使用 COUI `LoadingButton`），避免在业务页直接散写原生 `Button`。
- `AppActionButton` 的下载 / 安装进度态使用 COUI 原生 `InstallLoadProgress`，同时保留莫奈取色下的 WCAG 对比度自适应（`contrastColor` / `contrastRatio`）。
- 按钮文字经由 `AppButtonText`：默认采用 `ButtonDefaults.textStyleSmall()`，窄按钮超宽时按 `0.5.sp` 步进自动缩字至最小 `8.sp` 再省略号。
- 按钮样式调整集中在 `AppButton.kt` 一处完成，不通过覆盖主题 `textStyles` 实现。

---

## 四、通用编码约束

- **用户反馈**：轻量提示统一调用 `uiPlatform.showToast(message)`。
- **国际化（i18n）**：所有用户可见字符串必须定义在四份 Compose Resources `strings.xml`（`values`、`values-zh`、`values-zh-rTW`、`values-zh-rHK`）并通过 `stringResource(Res.string.xxx)` 引用，禁止硬编码；日志用英文，代码注释用中文。
- **状态收集**：Composable 中收集 `Flow` 一律使用 `collectAsStateWithLifecycle()`，禁止 `collectAsState()`。
- **可复用组件 API**：`ui/component/*` 中的可复用 Composable 将 `modifier: Modifier = Modifier` 暴露为首个可选参数并应用到根节点。
- **主色与深色模式**：AMOLED 纯黑仅覆写底层与顶/底栏背景为 `Color.Black`，保留 COUI 原生浮层与半透明卡片层次；禁止按 `amoledDark` 手动把弹窗或卡片背景强改成不透明纯色。

---

## 五、构建与测试验证

构建不绑定单一 JDK 版本，本机（JDK 21–25）与 CI（Microsoft Build of OpenJDK 25）均可直接编译；所有模块的字节码输出目标固定为 `ProjectConfig.JVM_TARGET = 21`（Desktop 端额外启用 `-Xjdk-release=21`），避免 Android 产物出现 D8/R8 不兼容的高版本字节码。Android 最低支持版本为 Android 9.0（`ProjectConfig.Android.MIN_SDK = 28`），APK 签名统一采用 v3（并保留 v4 `.idsig` 增量校验，禁用 v1/v2）。

修改代码后，至少执行受影响模块的测试与双平台编译；涉及 UI / COUI 变更时需同步验证 Desktop ProGuard：

```bash
# 全套测试 + Android / Desktop 编译 + Desktop ProGuard（Linux / macOS）
./gradlew :domain:desktopTest :data:desktopTest :app:shared:desktopTest \
  :app:shared:compileAndroidMain :app:shared:compileKotlinDesktop \
  :app:android:compileDebugKotlin :app:desktop:proguardReleaseJars

# Windows PowerShell
.\gradlew.bat :app:shared:compileKotlinDesktop :app:shared:compileAndroidMain :app:shared:desktopTest
```
