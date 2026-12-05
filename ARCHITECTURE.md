# AppMarket 架构设计文档

AppMarket 采用 **Clean Architecture + Kotlin Multiplatform** 分层架构，依赖方向严格单向收敛至 `domain`：

```text
app:android  ---> app:shared ---> domain
     \----------> data ---------> domain
app:desktop  ---> app:shared ---> domain
     \----------> data ---------> domain
     \----------> compat:coui-shader (Desktop dependency substitution)
```

---

## 1. 模块划分

| 模块 | 职责与边界 |
| :--- | :--- |
| `:domain` | 纯平台无关的领域模型（`AppSource`、`SourceCapabilities`、`MarketAppInfo`、`AppDetail`、`MarketLink`、`InstallerMode`、`InstallerFallbackMode`、`InstallerAttributionMode`、`ThemeColor*` 等）、策略解析器（如 `InstallerFallbackResolver`）与 Repository 契约。不依赖 Android、Compose、Ktor、DataStore 或 Koin。 |
| `:data` | Repository 实现、本地持久化（DataStore Preferences + 文件缓存）、13 个应用源协议适配、纯客户端增量补丁合成引擎，以及 Android / Desktop 平台实现。通过 `dataModules` 暴露 Koin 装配图。 |
| `:compat:coui-shader` | Desktop 端 Skiko `0.150.1` 兼容垫片，通过 Gradle `dependencySubstitution` 仅在 Desktop 配置下替换 `io.github.suqi8.coui.kmp:coui-shader(-desktop)`，桥接 COUI `RuntimeShader` / `RenderEffect` 与新版 Skiko API，Android 端不受影响。 |
| `:app:shared` | 跨平台 Compose Multiplatform UI（基于 COUI 2.1.0）、页面导航（`NavDisplay`）、全部 ViewModel、Compose Resources 多语言资源与 `UiPlatform` 应用壳契约。 |
| `:app:android` | Android `Application` / `MainActivity`、Manifest 商店链接 Intent Filter、前台安装服务（`InstallForegroundService`）、安装结果广播接收器与 Android Koin 组合根。 |
| `:app:desktop` | JVM Desktop 窗口入口、原生分发打包配置（MSI / DEB / DMG + ProGuard 7.9.1）与 Desktop Koin 组合根。 |

---

## 2. 依赖注入（Koin）

- 所有有状态服务与 Repository 均通过构造器注入由 Koin 管理。
- 应用入口（`app:android` / `app:desktop`）仅注册平台原生依赖（如 Android `Context`），再依次加载 `dataModules`、`uiPlatformModule` 与 `viewModelModule`。
- 跨页面共享的状态（如 `AppUpdateViewModel`、主标签页各 ViewModel）由根组合层（`App.kt` / `AppNavigation.kt`）统一持有并向下透传，避免在 `NavDisplay` 子路由内重复创建独立实例。

---

## 3. 多应用源体系（13 源）

`AppSource` 配合 `SourceCapabilities` 声明每个来源的能力矩阵（搜索/详情、更新检查、增量补丁、今日精选、原生分区、评论、同开发者应用、过滤净化、后台预加载）：

- **国内厂商与综合源**：Xiaomi、vivo、OPPO、Huawei、Honor、Samsung、Tencent（应用宝）、Wandoujia（豌豆荚）、TapTap、7723、CoolApk（酷安）。
- **开源与海外源**：F-Droid（支持 NJU / TUNA / Official 镜像切换与索引 SHA-256 校验）、Google Play（实验性，通过 Aurora 镜像 API 获取匿名会话并支持 Split APK 下载）。
- **通用能力聚合**：
  - **历史版本**：全来源详情页统一提供「历史版本」入口，非豌豆荚来源按包名自动匹配豌豆荚历史版本库。
  - **商店链接识别**：`MarketLinkParser` 统一解析 `appmarket://`、`coolmarket://`、`mimarket://`、`taptap://` 等 Scheme 及主流商店网页链接，并联网展开华为短链（`url.cloud.huawei.com`）。
  - **详情预加载**：列表可见项通过 `AppDetailPreloadManager` 做有界后台预取，结合列表占位数据即时进入详情页。
  - **应用内更新**：`AppUpdateRepository` 请求 GitHub Releases API 比较版本，区分网络/限流异常与「已是最新」，弹窗提供镜像加速与官方直连双通道。

---

## 4. 更新发现机制

- 默认更新源（小米）在一次 `/apm/updateinfo/v2` 批量请求中携带所有真实已安装应用及 `com.miui.core` 标记；若设备本身暴露该包则保留真实元数据，否则附加 `com.miui.core@0` 以触发服务端 `miuiApp` 匹配而不伪造已装版本，并保证所有并行字段索引严格对齐。
- 响应回传后会与本机真实已安装应用映射表对账，合成标记或未安装应用绝不会出现在更新列表中；`listApp` 与 `miuiApp` 一并解析，系统应用显隐交由 UI 偏好控制。
- F-Droid 与应用宝在本地索引或签名维度校验更新，仅推荐与本机已装包签名一致的版本。

---

## 5. Android 安装与增量补丁管线

安装管线仅存在于 Android 端；`domain.repository.InstallRepository` 定义平台无关的请求与事件契约，`data/androidMain` 负责完整执行链路，Desktop 端不注册安装器实现：

- **安装后端**：
  - `STANDARD`：系统原生 `PackageInstaller` 会话与确认界面（支持配置 `requireUserAction` 与自动拉起确认页）。
  - `SHIZUKU`：通过 [Shizuku](https://github.com/HSSkyBoy/Shizuku) Binder 免 Root 静默安装。
  - `ROOT`：通过 `RootBinderBridge` 调用 `su` 特权静默安装；检测 `su` 提前退出时立即快速失败，避免阻塞等待超时。
  - `THIRD_PARTY`：将安装包发布至系统 `Download`（MediaStore）后显式交接给指定第三方安装器。
- **特权安装器自动回退**：由领域层 `InstallerFallbackResolver` 决策；当 Shizuku 未连接/授权被拒或 Root 权限失效时，按用户策略（`STANDARD` / `THIRD_PARTY` / `NONE`）临时回退执行，不覆盖已保存的主安装方式；回退第三方安装器时直接复用已暂存 APK，且确认超时时间随实际生效模式动态切换。
- **安装器来源归因伪装**：特权模式支持向系统声明来源包名（`AUTO_BY_SOURCE` / `GOOGLE_PLAY` / `CUSTOM` / `NONE`）。
- **纯客户端增量更新**：`data/jvmMain/kotlin/top/app/market/patch/` 内置 `HDiffCore`、`OppoDeltaPatchEngine`、`VcdiffPatchEngine`、`JojoPatchEngine` 与 `ZstdPure` 还原引擎。单 APK 增量请求携带补丁元数据与完整包回退地址；补丁在临时工作区校验并本地合成为完整 APK 后，复用与全量包完全一致的安装与保存输出通道；任一环节失败则自动回退完整包下载并经 `DeltaFallbackBus` 提示用户。Split APK 始终使用完整分发包。
- **状态与通知边界**：任务阶段持久化保存，失败详情、弹窗与权限引导仅保留在进程内瞬态状态，由 Compose 根组件展示可复制/可滚动弹窗并经 `UiPlatform` 跳转系统设置；前台服务通知仅展示下载与安装进度，不承载错误弹窗或权限动作。

---

## 6. UI 架构与跨平台渲染

- **设计体系**：全面采用 **COUI 2.1.0（ColorOS 17）** 组件规范、实时材质模糊（`TopAppBarGlow`、`couiViewBlur`、`couiMaterialBlur`）与物理弹簧动效，详细组件与间距规则见 [CLAUDE.md](CLAUDE.md)。
- **桌面端兼容**：`app:shared` 与 `app:desktop` 共用同一套 Compose UI 与 COUI 渲染，通过 `rememberIsWideScreen()` 自动切换 `NavigationRail` + `SmallTopAppBar`（宽屏）与底部导航 + 可折叠大标题 `TopAppBar`（窄屏），并为长列表提供 `CouiVerticalScrollBar`。
- **可选悬浮液态底栏**：保留独立实现的 `FloatingBottomBar`（`ui/component/liquid/*`、`ui/component/animation/*`），默认关闭，可于主题设置按需启用。
