# 重构记录：路由真相源收敛 + 结构瘦身（2026-10-24）

范围：A 路由真相源运行时导出 · B 路由常量门面删除 · C 巨型 RouteHost 拆分 · D Legacy 清理 · E 前缀规则合并。
验证：`:composeApp:testDebugUnitTest -PandroidOnly=true` ✅（65 tests）· `:composeApp:compileKotlinOhosArm64` ✅。

---

## A. 路由真相源收敛（运行时导出）

**改前**：标签→路径、路径归一化、宿主归属、toast-only 清单在 Kotlin / Swift / ArkTS 各存一份手工镜像，新增路由要改 3 处且无编译期约束。

**改后**：

| 层 | 文件 | 说明 |
|---|---|---|
| SoT | `core/router/ProductRouteDispatch.kt` | 新增 `tabForPath()`（Tab 归属）与 `nativePaneKey()`（域级面板键，等价于原 Swift `normalizePath` / ArkTS `resolveNativePath`） |
| 桥接门面 | `core/router/ShellRouteBridge.kt`（新增） | 6 个顶层扁平函数：`shellRoutePath/Host/Tab/Toast/PaneKey/IsToastOnly`，String 进 String 出，无密封类/泛型/可空 |
| iOS | `iosApp/NativeFeatureCatalog.swift`、`ContentView.swift` | `NativeRouteResolver` 改为调 `ShellRouteBridgeKt.*`；**删除** `labelToPath`（~90 项）、`normalizePath`、`stripSchemeToPath`；ContentView 删除 `toastOnlyKeys`（~35 项）改调 `toast()` |
| Harmony | `RouteBridge.ohos.kt`（新增）+ `napi_init.cpp` + `Index.d.ts` + `NativeFeatureCatalog.ets` | `@CName("KnRoutePath/Host/Tab/Toast/PaneKey/IsToastOnly")` → NAPI `libentry.Route*`；**删除** `LABEL_TO_PATH`（~90 项）与 `resolveNativePath` 归一化逻辑 |

**补齐的 Kotlin 标签**（原仅存在于壳层字典）：`首页 / 聊天 / 社区 / 我的 / 个性化 / 关于`；新增 `MineRoutes.About = "/mine/about"`。

**已知行为变更（2 处，均为对齐 Kotlin SoT 的修正）**：
1. `门店`：iOS 原映射 `/home/data_analytics` → 现按 Flutter 语义不导航（Mine 根弹切换门店对话框），Kotlin `MineRoutes.fromLabel("门店")` 显式返回 null；
2. `直播`：iOS 原 `/home/live_commerce` → 现 `/live`（Content 域），与 Kotlin `ContentRoutes` 一致。

**新增测试**：`commonTest/.../core/router/RouteOwnershipTest.kt`（Tab/宿主归属一致性、深链兜底复用共享规则、未知路径拒绝）。

## B. 路由常量门面删除

`core/router/RoutePath.kt`（纯别名门面，70 行）**零代码引用**——仅 4 处注释提及（且引用的是 Flutter Dart 侧 `RoutePath` 类名）。已删除，统一到 `AppRoutePath` + 各 feature `*Routes`。

## C. 巨型 RouteHost 拆分

| 文件 | 改前 | 改后 |
|---|---|---|
| `feature/home/HomeRouteHost.kt` | 3629 行 | **264 行**（`HomeRoutes` + 分发器） |
| `feature/mine/MineRouteHost.kt` | 1786 行 | **223 行** |
| `feature/community/CommunityRouteHost.kt` | 793 行 | **158 行** |

屏幕实现迁至 `feature/<domain>/screens/*.kt`：Home 6 个（SecondaryModels / Life / Dubbing / Analytics / Car / Todo）、Mine 3 个（Wallet / Profile / Misc）、Community 2 个（Publish / Browse）。跨文件可见性 `private` → `internal`，**零行为变更**。

## D. Legacy 清理

- 删除 `app/DemoApp.kt`（无引用的 `AppShell` 别名）。
- `AppRoute` / `AppNavigator` 标注 **Legacy Shared Compose** 并说明删除条件（随 `App()`/`AppShell`/`HomeScreen`/`MineScreen` 在 Native-First Cutover 后一并删除）——**未直接删除**：这四者仍被 iOS 已弃用的 `MainViewController()` 全量入口引用，删除等价于提前下线 Legacy CMP 壳，违反 CONTEXT.md「Legacy Shared Compose 对齐并验收后删除」。
- `SecondaryRouteIsland.LegacyNonMineBlocked` **保留**：它不是死代码，而是壳层误传非 Mine 路由时的诊断页（三端收敛后正是最需要的护栏）。

## E. 前缀规则合并

`DeepLinkRouter` 兜底分支原有一份独立的 `startsWith` 前缀 → Tab 映射（约 25 行），现改为调用 `ProductRouteDispatch.tabForPath()` + `hostForPath()`，Tab 归属规则单一来源。

**附带修正（此前被静默丢弃的深链现可识别）**：`myai://main`、`myai://scan` 等此前命中不了旧前缀表返回 `null`，现按共享规则正确解析。

---

## 顺带修复（非重构项，但阻塞基线）

1. `feature/ai/AiStreamScreen.kt` 误引入 `import org.jdom2.Text`（与 `material3.Text` 冲突且无此依赖）→ 删除，恢复编译；
2. `MockCommunityEngineTest.add_comment_increments_count` 失败：测试用 `posts(pageSize = 1)` 取「最新一条」去匹配 `defaultPostId()`（种子序第一条）→ 改为在完整页内查找。

## 既有失败（未处理，与本次重构无关）

`:core:network:testDebugUnitTest` 2 个用例失败：`NetworkError.Transport: FINGERPRINT must not be null`（JVM 单测缺少 Android TLS 指纹上下文）。CI 未跑该模块，建议单独开票（可选 Robolectric 或把证书指纹配置抽为可注入）。

## 后续建议

1. iOS/OHOS 侧需在真机/模拟器各跑一遍主路径 + 二级页，确认两处已知行为变更符合预期；
2. 软鉴权路由清单（`ContentView.requiresLogin`）仍是 Swift 侧硬编码，可下一步下沉到 Kotlin；
3. Legacy CMP 壳（`App()`/`AppShell`/`AppRoute`/`AppNavigator`/`HomeScreen`/`MineScreen`）待 Native-First Cutover 验收后整链删除。
