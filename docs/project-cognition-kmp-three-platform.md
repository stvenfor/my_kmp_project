# My_kmp_project 三端 KMP 项目认知报告

> 分析时间：2026-10-04 · 分析方式：静态代码审查（构建脚本、源集、桥接层、ADR、OpenSpec 变更）
> 标注约定：**[推断]** 为基于代码证据的推断；**[待确认]** 为本仓无证据、需人工确认的事项。

---

## 一、项目概览

| 项 | 内容 |
|---|---|
| 1. 名称与定位 | `My_kmp_project`（包名 `com.example.my_kmp_project`）：将 Flutter 产品仓 `my_ai_project`（汽车销售/门店业务：首页服务、聊天、社区、我的，含二手车、新车跟进、记账、售后、商城、钱包、会员等）迁移为 **Kotlin Multiplatform 三端产品基座** |
| 2. 项目形态 | **混合**：KMP 共享层（`:composeApp` + `:core:network` / `:core:account` / `:core:design`）+ **三端原生壳 UI**（Android Jetpack Compose / iOS SwiftUI / HarmonyOS ArkTS）+ **Mine Compose Island**（仅「我的」二级及子页共享 CMP 像素）。见 ADR 0002 / 0003 |
| 3. 三端支持状态 | Android：壳+根页+岛全部可用，CI（assembleDebug + 单测）✅；iOS：SwiftUI 壳 + 岛可用，仅本地脚本运行，无 CI ✅；HarmonyOS：ArkTS 壳 + 岛可用（**仅 ohosArm64 真机**；ohosX64 模拟器链接被 Konan 工具链问题阻塞），DevEco 手动构建 ⚠️ |
| 4. 核心业务目标 | Flutter 全量页面迁移（Full Parity Phase）：以 Flutter 路由表为唯一待办真相源（Parity Inventory），当前处于 **Logic-first 阶段**（逻辑验收包为硬门禁，截图 Diff 门禁暂缓） |
| 5. 目标用户与角色 | 汽车门店销售/从业者（[推断]，来自业务页面：成交开票、二手车、售后、账本等）；开发角色：KMP 共享层工程师 + 三端 UI 工程师 |
| 6. UI 一致性策略 | **原生各画像素 + 共享设计 Token**（Shared Design Tokens 单一来源，SwiftUI `DesignTokens` 注明 "Synced from KMP — do not fork"）；视觉 SoT 为 Flutter 截图，还原门槛 ≤2%；Mine 岛内三端像素完全一致 |

### 架构总览

```mermaid
flowchart TB
    subgraph NativeShells["三端原生壳 (Native Shell UI)"]
        AND["Android Jetpack Compose<br/>nativeshell/NativeAndroidApp"]
        IOS["iOS SwiftUI<br/>ContentView + NativeTabRoots"]
        OH["Harmony ArkTS<br/>Index.ets + NativeShellShared"]
    end
    subgraph Island["Mine Compose Island（共享 CMP 像素）"]
        MI["MineIsland / SecondaryRouteIsland<br/>feature/mine + feature/shell"]
    end
    subgraph Shared["KMP 共享层（业务逻辑 + 表现逻辑）"]
        CA[":composeApp feature/*<br/>Router/Auth/Store 逻辑"]
        NET[":core:network<br/>Ktor ApiClient + BFF 信封"]
        ACC[":core:account<br/>AccountFacade/Session SoT"]
        DES[":core:design<br/>DesignTokens"]
    end
    AND -->|"同进程直接调用 + CMP 岛"| MI
    IOS -->|"static framework ComposeApp<br/>MainViewController.kt 导出"| MI
    OH -->|"libkn.so + NAPI(napi_init.cpp)<br/>libentry.so + @cpf-kmp-cmp/compose"| MI
    AND --> Shared
    IOS -->|"AuthBridge/DeepLink 导出函数"| Shared
    OH -->|"@CName Kn* 导出"| Shared
```

---

## 二、KMP 共享层认知（核心）

### 2.1 模块与源集结构

**模块划分**（`settings.gradle.kts`）：

| 模块 | 职责 |
|---|---|
| `:composeApp` | 主体模块：全部 feature 页面逻辑 + Mine 岛 CMP UI + platform actuals + 三端入口（既是 Android App 又是 KMP 库） |
| `:core:network` | Ktor ApiClient、BFF 信封（`{code,message,data}`）、`NetworkJson`、HttpClient 工厂 |
| `:core:account` | `AccountFacade`、`AccountSessionStore`（Session SoT）、`PrivacyConsentStore` |
| `:core:design` | `DesignTokens`（唯一 Token 源，有 SoT 单测 `DesignTokensSoTTest`） |
| `:ohosAggregate` | **占位模块**（Spike II OHOS fat-link 计划，当前无 target） |

**Targets**（`composeApp/build.gradle.kts` 的 `kotlin {}` 块）：

| Target | 产物 |
|---|---|
| `androidTarget`（JVM 17） | APK（application 插件） |
| `iosX64` / `iosArm64` / `iosSimulatorArm64` | static framework `ComposeApp` |
| `ohosArm64` / `ohosX64` | sharedLib `libkn.so`（自包含 KN runtime，`-PandroidOnly=true` 可跳过） |

**中间源集**（关键设计——规避无 OHOS 产物的依赖污染 commonMain）：

| 中间源集 | dependsOn | 挂靠平台 | 承载依赖/代码 |
|---|---|---|---|
| `networkKtorMain`（:core:network） | commonMain | android + ios + ohosArm64 | Ktor core/content-negotiation/logging |
| `accountSettingsMain`（:core:account） | commonMain | android + ios | `multiplatform-settings` 会话 KV |
| `chartsVicoMain`（:composeApp） | commonMain | android + ios | Vico 2.3.0 图表（`AnalyticsCharts.vico.kt`） |
| `imageCoilMain`（:composeApp） | commonMain | android + ios + ohosArm64 | CPF Coil（`PlatformNetworkImage.coil.kt`） |
| `uuidCpfMain`（:composeApp） | commonMain | android + ios + ohosArm64 | CPF uuid（`AppUuid.cpf.kt`） |

**依赖传递方式**：
- Android：同仓 Gradle 源码依赖，`MainActivity` 直接调用，无 JNI/AAR 封装；
- iOS：`ComposeApp` static framework 嵌入 `iosApp/`，Swift 经 `MainViewControllerKt.*` 调用；
- HarmonyOS：`libkn.so` + `libkn_api.h` 发布到 `harmonyApp/entry/libs/`，经 `napi_init.cpp` NAPI 包装为 `libentry.so` 供 ArkTS 调用；
- `:composeApp` 对 core 模块走 `projects.core.*`（TYPESAFE_PROJECT_ACCESSORS）。

### 2.2 expect/actual 清单

**`:composeApp` commonMain（18 个 expect 声明）**

| expect 声明 | Android actual | iOS actual | OHOS actual |
|---|---|---|---|
| `getPlatform(): Platform` | `Platform.android.kt` | `Platform.ios.kt` | `Platform.ohos.kt` |
| `AppUuid`（object） | `uuidCpfMain/AppUuid.cpf.kt` | 同左 | `uuidCpfMain`（ohosArm64）+ `ohosX64Main/AppUuid.ohosX64.kt`（stub） |
| `openUrl` / `copyToClipboard` / `showPlatformToast` / `openSystemNotificationSettings` | `PlatformOpen.android.kt` | `PlatformOpen.ios.kt` | `PlatformOpen.ohos.kt` |
| `PlatformWebView(...)`（Composable） | `PlatformWebView.android.kt`（framework WebView） | `PlatformWebView.ios.kt`（WKWebView） | `PlatformWebView.ohos.kt`（NAPI Web） |
| `PlatformBackHandler(...)` | `PlatformBackHandler.android.kt` | `.ios.kt` | `.ohos.kt` |
| `rememberCameraPermissionController` / `PlatformBarcodeScanner` | `PlatformCameraScan.android.kt`（CameraX + ML Kit） | `.ios.kt`（AVFoundation [推断]） | `.ohos.kt` |
| `loadStringList` / `saveStringList` / `loadString` / `saveString` / `platformTodayYmd` | `StringListStore.android.kt` | `.ios.kt`（NSUserDefaults [推断]） | `.ohos.kt` |
| `PlatformNetworkImage(...)` | `imageCoilMain/PlatformNetworkImage.coil.kt` | 同左 | ohosArm64 同左；`ohosX64Main` 占位 |
| `AnalyticsConversionRing` / `AnalyticsMiniBars` | `chartsVicoMain/AnalyticsCharts.vico.kt` | 同左 | `AnalyticsCharts.ohos.kt`（降级实现） |
| `createMediaPlayer()` | `MediaPlayer.android.kt` | `MediaPlayer.ios.kt` | `MediaPlayer.ohos.kt`（avplayer cinterop） |
| `PlatformPushSdk`（object） | `PlatformPushSdk.android.kt` | `.ios.kt` | `.ohos.kt` |
| `platformWeChatPayAdapterOrNull` / `platformAlipayPayAdapterOrNull` | `PlatformPayAdapters.android.kt` | `.ios.kt` | `.ohos.kt` |

**`:core:network` commonMain（7 个 expect 声明）**

| expect 声明 | actuals |
|---|---|
| `createPlatformApiClient(...)` | `HttpClientFactory.{android,ios,ohosArm64,ohosX64}.kt`（android=OkHttp / ios=Darwin / ohosArm64=CIO / ohosX64=net_http cinterop） |
| `remapBackendLocalhost(...)` | `BackendLocalhost.{android,ios,ohos}.kt` |
| `platformNetworkBootstrap()` / `platformClientType()` / `platformIsReleaseBuild()` / `platformClientVersion()` / `platformClientBuildNumber()` | `NetworkBootstrap.{android,ios,ohos}.kt` |

**`:core:account` commonMain（2 个 expect 声明）**

| expect 声明 | actuals |
|---|---|
| `createAccountSessionStore()` | android/ios → `accountSettingsMain`（multiplatform-settings）；ohos → `AccountSessionStore.ohos.kt`（**posix 文件存储，路径 `/tmp/demo_account_user_json`——非持久化，已知缺口**） |
| `createPrivacyConsentStore()` | 同上结构 |

**抽象粒度评估**：粒度适中偏细。平台能力以「小函数族」为单位（PlatformOpen 拆 4 个 expect fun），能力域聚合在单文件（StringListStore 承载 KV），未出现巨型 god-expect。OHOS 侧 actual **完整**（无缺失编译项），但存在三类降级实现：stub（uuid ohosX64）、占位（图片 ohosX64）、posix 文件（会话存储）。

**平台能力接口**：日志（print/HiLog 推断）、文件（posix on OHOS）、网络引擎（Ktor 引擎 per-target）、时间（`platformTodayYmd`）、UUID（CPF）、设备信息（`platformClientType` 等）、WebView/相机/播放器/推送/支付均走 expect/actual。

### 2.3 共享层技术栈

| 维度 | 选型 | 备注 |
|---|---|---|
| Kotlin | `2.2.21-0.3.0` | **CPF OHOS fork**（含 ohosArm64/ohosX64 target），非官方版本线 |
| Gradle | 8.9（wrapper，腾讯镜像） | configuration-cache + caching 开启 |
| AGP | 8.6.0 | compileSdk 36 / minSdk 26 / targetSdk 36 |
| Compose | CMP `1.9.2-0.3.0`（fork 线）+ androidx Compose 1.9.4 / Material3 1.4.0 | Android 壳用 Jetpack Compose，岛用 CMP（双栈） |
| 网络 | Ktor `3.3.3-0.3.0`（CPF）：OkHttp / Darwin / CIO(ohosArm64) / net_http cinterop(ohosX64) | |
| 序列化 | kotlinx-serialization `1.9.1-0.3.0`，BFF JSON 全部 Kotlin 侧编解码（ADR 0004） | |
| 存储 | `multiplatform-settings 1.3.0`（仅 android/ios）；OHOS posix 文件；**无数据库**（SQLDelight/Room 均未引入） | |
| DI | 手写 `AppContainer`（组合根 + 子组件分组），**Koin 迁移是计划项**（ADR 0001） | |
| 并发 | coroutines `1.10.2-0.3.0` + atomicfu；`AuthSessionState` Flow 为会话 SoT | |
| Maven 源 | `https://maven.eazytec-cloud.com/nexus/repository/maven-public/`（CPF fork 仓库） | |

**协程/线程约定**：跨语言导出层刻意避免暴露 Flow——iOS 用 Swift closure 回调（`AuthLoginWithPassword(onSuccess, onError)`），OHOS 用 `runBlocking` + `errBuf`（明确注释"call from NAPI async work only"）。[推断] 这是「回调而非流式」的有意取舍，桥接层无 Flow→响应式转换设施。

---

## 三、三端 UI 层认知

### 3.1 Android（Jetpack Compose 壳 + CMP 岛）

| 项 | 结论 |
|---|---|
| CMP 用途 | **双 Compose 栈分工**（CONTEXT.md 术语）：壳与四 Tab 根页用本端 Jetpack Compose（`androidMain/nativeshell/NativeAndroidApp.kt` 系列）；「我的」二级及子页用共享 CMP（与 iOS/Harmony 同一份岛） |
| 对接方式 | `MainActivity` → `AndroidAccountContext/AndroidActivityContext.install()`（全局 context）→ `platformNetworkBootstrap()` → `setContent { NativeAndroidApp() }`；ViewModel 无独立框架依赖（[推断] 状态在共享 UiState/StateFlow，androidx-lifecycle 依赖存在） |
| 导航/状态/主题 | 共享层：sealed `AppRoute` + `AppNavigator` + `DeepLinkRouter`（`myai://`/`xiaomao://`）；主题 = `DemoColors`/`DesignTokens`；壳侧 tab 切换在 Jetpack 层 |
| Android 能力接入点 | CameraX + ML Kit 扫码、系统 WebView、WeChat/Alipay 支付适配、推送 SDK（均 androidMain actual） |

### 3.2 iOS（SwiftUI 壳）

| 项 | 结论 |
|---|---|
| 消费方式 | KMP static framework `ComposeApp` 直接嵌入 `iosApp/` Xcode 工程（无 CocoaPods/SPM 发布；catalog 中 cocoapods 插件已声明但未使用 [推断]） |
| 类型映射 | 仅暴露「扁平导出函数」（`MainViewController.kt`）：suspend → closure 回调；无密封类/泛型跨边界；`AcceptDeepLinkFromIos(uri): String?` 处理深链 |
| 状态管理 | SwiftUI `@State` + `MainViewControllerKt.AuthIsLoggedIn()/AuthDisplayName()` 拉取；**无 ObservableObject 桥接层 / 无 Flow 暴露** |
| 绑定模式 | `MineIslandHost`/`MineSecondaryHost`（`UIViewControllerRepresentable`）包裹 `MineIslandViewController(route:)` / `SecondaryRouteViewController(routeOrLabel:)`；岛内返回栈自管，栈尽 dismiss 回壳 |
| iOS 能力接入点 | 原生登录页（`NativeAuthPages.swift`）、tab 根页（`NativeTabRoots.swift`）、`NativeFeatureCatalog.swift`（非 Mine 二级页原生实现） |

### 3.3 HarmonyOS（ArkTS 壳）

| 项 | 结论 |
|---|---|
| 消费链路 | **完整 Native 桥接链**：Kotlin `@CName` 导出 → `libkn_api.h` → `napi_init.cpp`（NAPI 包装为 `libentry.so`）→ `entry/oh-package.json5` 依赖 `libentry.so` + `@cpf-kmp-cmp/compose 1.9.2-0.3.0`（ArkTS 侧 Compose 宿主运行时）→ `Index.ets` `ArkUIViewController` |
| 类型映射 | 无自动 .d.ts 之外的类型系统：字符串用 `CPointer<ByteVar>` + UTF-8 拷贝（`copyUtf8`）；枚举退化为 int routeCode（`KnSetOhosHost(kind, routeCode)`）；错误用 `errBuf + int 返回码` |
| 状态管理 | ArkTS `@State` + `NativeShellShared.ets`（DesignTokens/MainTab 共享）；会话经 `KnApplyAuthSession` 从壳同步进 Kotlin `AccountFacade`（壳缓存→Kotlin SoT 方向）；`SessionStore.ets` 为 ArkTS 侧缓存（ADR 0004 要求退役平行权威） |
| Harmony 特有接入点 | 华为快捷登录（`HuaweiQuickLoginPane.ets`，Account Kit 授权码 → `KnAuthLoginWithHuaweiBlocking` 进 Kotlin BFF）、preferences（`@kit.ArkData`）、hilog、rawfile 资源 |

### 3.4 三端 UI 一致性策略

| 项 | 结论 |
|---|---|
| 业务逻辑收敛 | ✅ 路由解析（`DeepLinkRouter`/`ProductRouteDispatch`）、会话（`AuthBridge`/`AccountFacade`）、BFF JSON（ADR 0004）、校验（`MineContactValidators`）均在 Kotlin；三端壳只做像素与平台 SDK |
| 重复实现（收敛点） | ⚠️ **路由分发表三份**：Swift `NativeRouteResolver`/`mineIslandKey(for:)`、ArkTS `NativeFeatureCatalog`/`resolveNativePath`、Kotlin `ProductRouteDispatch` —— 路由→页面归属映射是最大重复面；⚠️ ArkTS `AuthApiClient.ets` 平行 BFF 解析（ADR 0004 明确待退役）；⚠️ 设计 Token 手工同步到 Swift/ArkTS（有 `DesignTokensSoTTest` 防漂移，但同步靠人工） |
| 文案/主题/路由命名 | 统一 Flutter 路由路径（`/home/search`、`/mine/profile`…）+ 中文标签（`搜索`）双键；Token 单源 `:core:design` |

---

## 四、平台桥接与互操作

| 边界 | 机制 | 文件位置 |
|---|---|---|
| Android ↔ KMP | 同进程直接调用；无 JNI/AAR 封装；Activity context 经全局安装器传递 | `androidMain/core/platform/Android{Activity,Account}Context.kt` |
| iOS ↔ KMP | 互操作层 = `MainViewController.kt`（唯一职责：导出函数 + Compose 容器工厂）；Swift 侧 `MainViewControllerKt.` 前缀调用 | `composeApp/src/iosMain/.../MainViewController.kt` ↔ `iosApp/iosApp/*.swift` |
| OHOS ↔ KMP | Kotlin `@CName`（`MainArkUIViewController`、`KnSetOhosHost`、`KnSetOhosSecondaryRoute`、`KnAuth*`、`KnApplyAuthSession`）→ C 头 → NAPI 包装（`napi_init.cpp` 中 `NapiMainArkUIViewController` 等）→ ArkTS | `composeApp/src/ohosMain/.../MainArkUIViewController.kt` ↔ `harmonyApp/entry/src/main/cpp/napi_init.cpp` ↔ `entry/ets/pages/Index.ets` |
| 回调/事件流 | iOS：Swift closure（`onSuccess`/`onError`）；OHOS：blocking + errBuf（NAPI async work 内调用）；**Flow 未跨语言暴露** [推断：有意设计] | 同上 |
| 异常传递 | Kotlin `Result` 折叠为：iOS `onError(String)`（message 文案）；OHOS `Int` 返回码 + `errBuf` UTF-8 拷贝（0=成功，1=失败）；BFF 非标准信封（OAuth 401）仅 Kotlin 侧 Envelope Fallback | `MainArkUIViewController.kt` `copyUtf8` |

**桥接脆弱点**：`@CName` 符号名即 ABI——`MainArkUIViewController` 等改名需同步 `napi_init.cpp` 与 `libkn_api.h`（AGENTS.md 已有此约束）；OHOS 登录为 `runBlocking`，若在 ArkTS 主线程直接调用会卡 UI（注释要求 NAPI async work）。

---

## 五、构建与产物

| 端 | 产物 | 命令 / 路径 |
|---|---|---|
| Android | debug APK | `./scripts/run-android.sh` / `./gradlew :composeApp:assembleDebug` → `composeApp/build/outputs/apk/` |
| iOS | static framework `ComposeApp` → .app | `./scripts/run-ios.sh`（Xcode 运行 `iosApp/`） |
| OHOS | `libkn.so` + `libkn_api.h` + composeResources → HAP | `./gradlew :composeApp:publishDebugBinariesToHarmonyApp`（arm64）/ `...ToHarmonyAppX64`（受工具链阻塞）→ `harmonyApp/entry/libs/{arm64-v8a,x86_64}/`，再 DevEco 构建 `harmonyApp/` |
| 共享测试 | commonTest / androidUnitTest | `./gradlew :composeApp:testDebugUnitTest`（CI 同款） |

- **版本对齐**：CPF fork 统一 `-0.3.0` 版本线（Kotlin/CMP/Ktor/serialization/coroutines/Coil/uuid 全部同源 fork 仓库）；Vico 2.3.0 刻意锁 Compose 1.9.2 兼容线（3.x 拉高 Compose 与 AGP 8.6 冲突）；`rendererBackend=fusion-renderer` + `ohosSkikoVersion=0.9.22.2-0.3.0`。
- **CI/CD**：GitHub Actions 单管道，仅 Android（`-PandroidOnly=true` 跳过 iOS/OHOS target 注册）；main push 传 APK，`v*` tag 发 Release；无缓存/增量特殊策略（gradle.properties 已开 configuration-cache）。
- **分发**：无商店上架（demo 基座）。[待确认] 是否有企业内测分发渠道。

---

## 六、三方依赖与 KMP 兼容性

| 依赖 | 版本 | 分类 | OHOS 侧 | 风险 |
|---|---|---|---|---|
| kotlinx-coroutines / atomicfu / kotlinx-serialization | 1.10.2-0.3.0 / 0.31.0-0.3.0 / 1.9.1-0.3.0 | KMP 原生（CPF fork 含 ohosArm64） | ✅ | 低（锁定 fork 私仓） |
| Ktor client | 3.3.3-0.3.0 | KMP 部分支持（CPF） | ohosArm64=CIO ✅；**ohosX64 无 klib → cinterop net_http** | 中 |
| Coil | 3.3.0-0.3.0 | KMP 部分支持（CPF） | ohosArm64 ✅；**ohosX64 占位**（网络图不显示） | 中 |
| com.benasher44:uuid | 0.8.4-1.0.0 | KMP 部分支持（CPF） | ohosArm64 ✅；ohosX64 stub | 中 |
| multiplatform-settings | 1.3.0 | KMP 部分支持 | **无 OHOS 变体 → posix `/tmp` 文件替代（会话重启丢失风险）** | **高** |
| Vico 图表 | 2.3.0 | KMP 部分支持 | **无 OHOS → AnalyticsCharts.ohos.kt 降级** | 中 |
| @cpf-kmp-cmp/compose（ArkTS 运行时） | 1.9.2-0.3.0 | OHOS 专属（CPF） | ✅（ArkUI 宿主） | 低 |
| CameraX + ML Kit | 1.4.2 / 17.3.0 | 平台专属（androidMain） | OHOS 自行实现（PlatformCameraScan.ohos.kt） | 低（分别维护） |
| Koin | 未引入 | — | — | —（计划中） |
| 数据库（SQLDelight/Room） | 无 | — | — | 无持久化存储缺口 [推断] |

**HarmonyOS 高频能力缺口汇总（Platform Capability Gap 登记表）**：
- 推送：`PlatformPushSdk.ohos.kt` 为 stub（Push Kit 未接）；
- 支付：OHOS 支付适配未接真 SDK（沙箱/stub）；Flutter 侧同为 mock 时可过页面验收（CONTEXT.md 约定）；
- IM（融云）：`ChatPort` = StubChatPort，三端 mock；
- SSE：未接；
- 持久化 KV：multiplatform-settings 无 OHOS 变体（当前 `/tmp` 文件为临时方案）；
- ohosX64 模拟器：Ktor/Coil/uuid klib 缺失 + 链接器 `Konan_cxa_demangle` 阻塞（`publish*ToHarmonyAppX64` 任务描述自带 "blocked by toolchain"）。
- KMP 生态对 OHOS target 的成熟度：**完全依赖 CPF fork（gitcode.com/CPF-KMP-CMP）私有产物线**，官方 Kotlin 无 OHOS target。[待确认] CPF 各库 ohosX64 覆盖范围与上游演进计划。

---

## 七、codegraph 集成认知

| 项 | 结论 |
|---|---|
| 1. 用途 | **[待确认]** 仓内存在 `.codegraph/` 目录，其 `.gitignore` 声明"CodeGraph data files — local to each machine"（数据库/daemon.pid/socket/logs 均为本机瞬态文件）。**本机当前无任何图谱数据**（目录仅含 .gitignore），即工具已接入项目结构但尚未生成索引 |
| 2. 跨语言调用图 | **[待确认]** 无产物可验证是否能跨 Kotlin/Swift/ArkTS 建图。从桥接形态看：Kotlin→Swift 边（`MainViewControllerKt.*` 调用点）与 Kotlin→ArkTS 边（`libentry.so` NAPI 调用点）均有静态可抓取的符号线索，具备跨语言建图可行性，但 `.d.ts`/`.h` 中间层是否被索引未知 |
| 3. 产物位置 | `.codegraph/`（本地、不入库） |
| 4. 影响面评估方式 | 当前无图谱时的替代手段：`grep expect/actual` + 桥接符号表（见第四节表格）。**建议**：图谱生成后，将「改共享层 → 三端调用点」查询纳入 AGENTS.md 工作流（已写入更新版 AGENTS.md §codegraph） |

---

## 八、AGENTS.md 文档认知与更新策略

### 8.1 当前状态（更新前）

| 项 | 结论 |
|---|---|
| 根目录 AGENTS.md | ✅ 存在（208 行） |
| 子模块独立 AGENTS.md | ❌ 无（全仓唯一一份） |
| 内容时效性 | ⚠️ **滞后**：仍描述「thin SwiftUI/ArkTS shell hosting the Compose framework」「prefer editing shared Compose in commonMain over duplicating UI in Swift/ArkTS shells」——与 ADR 0002/0003 的 **Native Shell UI 所有权模型直接冲突**（正确方向恰是"非 Mine 页面用原生实现"）；未覆盖：expect/actual 三端同步规则、桥接层（@CName/NAPI）约束、依赖准入（OHOS 缺口登记）、codegraph 约定、Logic-first 验收 |

### 8.2 已按需求更新（本次交付）

新 AGENTS.md 已包含：KMP 共享层编码规范（业务逻辑 common-first + BFF JSON 全 Kotlin）、expect/actual 新增规则（**必须三端同步，禁止单端实现**；含 ohosX64 stub 策略）、三端 UI 边界（UI 层只渲染 + 平台 SDK）、桥接层约束（`MainViewController.kt` 单一互操作面 / `@CName` 符号 ABI 稳定 / `napi_init.cpp` 同步改）、依赖准入（CPF `-0.3.0` 线 + OHOS 缺口显式登记）、构建运行命令三端齐全、测试要求（commonTest + 三端打开主路径）、codegraph 使用约定（待激活）、AGENTS.md 更新触发条件清单。

### 8.3 更新触发条件（已写入 AGENTS.md 末尾）

新增/移除共享或平台依赖；新增 expect/actual；桥接层结构变更（导出符号增删改名）；Kotlin/CMP/各端 SDK 版本升级；共享模块拆分合并；新增平台能力接口；ADR 变更。

---

## 九、改造与新增功能的风险评估

| # | 风险 | 说明与缓解 |
|---|---|---|
| 1 | **共享层影响面** | `DeepLinkRouter`/`ProductRouteDispatch`/`AuthBridge`/`AccountFacade`/`DesignTokens` 被三端同时依赖——改动必须三端回归（Logic Acceptance Packet 要求三端打开主路径）。路由改动尤其危险：三份路由分发表需同步 |
| 2 | **HarmonyOS 缺口** | 持久化 KV（settings 无 OHOS）→ 当前 `/tmp` 文件不可靠；推送/支付/IM/SSE 均未接真 SDK；ohosX64 模拟器整体不可用（Harmony 侧测试盲区的根因） |
| 3 | **桥接脆弱点** | ① `@CName` 符号 = ABI，改名需 `libkn_api.h` + `napi_init.cpp` + ArkTS 三处同步；② OHOS `runBlocking` 阻塞调用若误在主线程触发将冻结 UI；③ 无 Flow 桥接——未来引入流式（SSE/AI 流式回答 `AiStreamScreen`）需设计新桥接模式；④ Swift closure 回调逃逸生命周期问题未显式处理 [推断] |
| 4 | **测试盲区** | commonTest 覆盖共享逻辑 ✅（12 个测试文件）；但 Harmony 侧无等价自动化验证（仅人工打开 + hilog）；iOS 亦无 UI 自动化；截图 diff 门禁 logic-first 阶段暂缓 → 像素回归当前无门禁 |
| 5 | **版本耦合** | 全链绑死 CPF fork `-0.3.0` 私仓（Kotlin 2.2.21-0.3.0 → CMP 1.9.2-0.3.0 → Ktor/Coil/uuid/serialization 同线）+ `ohosSkikoVersion` + `rendererBackend`；升级任一需整线联动；Vico 锁 2.3.0 防止 Compose 冲突；AGP 8.6 与 Compose 1.10+ 不兼容（catalog 注释明示） |

---

## 需要补充的信息

1. `local.properties`（机器私有，不入库）中 `local.ohos.native` sysroot 实际路径与 DevEco SDK 版本；
2. codegraph 工具本体与生成命令（`.codegraph/` 无数据，无法确认消费方式）；
3. Flutter `my_ai_project` 源仓路径（ADR 0001 中出现 `/Users/mac/...` 的他机绝对路径，本机不可达）与 Parity Inventory 最新同步状态（仓内表 vs GitHub issues）；
4. `scripts/run-harmony.sh` 在本机的可用性（依赖 DevEco + hdc 环境）；
5. iOS 真机签名/Team 配置（iosApp 工程文件未逐项检查）。

---

## 项目速览摘要（200 字内）

Flutter `my_ai_project` 迁移至 KMP 的三端产品基座：Kotlin 共享层（composeApp + core:network/account/design）承载全部业务逻辑、BFF JSON 与路由，三端原生壳（Jetpack Compose / SwiftUI / ArkTS）画像素，仅「我的」二级页共享 CMP「岛」。桥接：iOS 直调导出函数（closure 回调），OHOS 走 @CName→NAPI→ArkTS（blocking+errBuf）。全链绑 CPF fork `-0.3.0`（含 OHOS target）。缺口集中在 Harmony：无持久化 KV、推送/支付/IM 未接真 SDK、ohosX64 模拟器不可用。当前处于 Logic-first 全量对齐期，AGENTS.md 已更新至 ADR 0002/0003 所有权模型。
