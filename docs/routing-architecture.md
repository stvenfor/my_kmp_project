# My_kmp_project 路由结构详细说明

> 基于 `core/router/`、feature RouteHost、三端壳源码的静态分析（2026-10-05）
> 总原则：**路由字符串与解析规则是共享 SoT（对齐 Flutter `my_ai_project` 的 `RoutePath`），但每端各自执行导航**——无共享导航图、无 Navigation Compose、无路由框架依赖。

---

## 1. 四层路由模型总览

```mermaid
flowchart TB
    subgraph Entry["① 入口层（平台各自触发）"]
        A1["Android: MainActivity.onNewIntent<br/>acceptDeepLink(intent.data)"]
        A2["iOS: ContentView.onOpenURL<br/>→ AcceptDeepLinkFromIos(uri)"]
        A3["Harmony: EntryAbility want<br/>→ PENDING_DEEP_LINK_KEY"]
    end
    subgraph Shared["② 共享解析层（commonMain，三端复用）"]
        DLR["DeepLinkRouter<br/>URI→ParsedDeepLink(tab, route)"]
        PRD["ProductRouteDispatch<br/>标签/路径→ProductRouteTarget(path, host)"]
        MIR["MineIslandRoute<br/>path/hostKey→岛内枚举"]
    end
    subgraph Dispatch["③ 执行层（每端各自的分发表）"]
        K["Kotlin: NativeAndroidMain / AppShell"]
        S["Swift: NativeRouteResolver + labelToPath"]
        T["ArkTS: resolveNativePath + LABEL_TO_PATH"]
    end
    subgraph Render["④ 承载层"]
        TAB["Tab 根页（原生壳）"]
        ISL["Mine Compose Island（共享 CMP）"]
        NAT["原生二级页（Native Pane/FeatureHost）"]
        TOAST["Toast-only（开发中提示）"]
    end
    Entry --> Shared --> Dispatch --> Render
```

| 层 | 位置 | 职责 | 语言 |
|---|---|---|---|
| ① 入口 | `MainActivity` / `ContentView` / `EntryAbility` | 捕获 URI/标签，转发给共享层 | Kotlin/Swift/ArkTS |
| ② 共享解析 | `composeApp/src/commonMain/.../core/router/` | URI 规范化、标签→路径、路径→宿主归属、pending 队列 | Kotlin |
| ③ 执行分发表 | 三端各一份（见 §5） | 把规范化路径映射到具体页面宿主 | 三端各自 |
| ④ 承载 | Tab 根 / Mine 岛 / 原生 Pane | 实际渲染 | 按 ADR 0002 所有权 |

---

## 2. 路由字符串体系（三层键表）

### 2.1 `AppRoutePath`（103 条，Flutter RoutePath 全量镜像）

`core/router/AppRoutePath.kt` —— 注释明确 "Source: my_ai_project commons/wys_router/.../route_path.dart"。**这是路由命名的唯一真相源**，全部为绝对路径常量：

| 域 | 前缀 | 示例 | 数量级 |
|---|---|---|---|
| 主壳 | `/`、`/main`、`/home` | `splash = "/"` | 3 |
| Home 二级 | `/home/*` | search、strategy、used_car(+detail/create)、ledger、todo/*（4 条待办）、after_sales(+create/detail)、new_car_follow(+create/detail) | ~25 |
| 认证 | `/login*`、`/register` | `loginPassword`、`loginOtp` | 4 |
| 聊天/社区 | `/chat/*`、`/community/*` | `chatDetail`、`communityPublish/Search/Convention` | 5 |
| Mine/商城/钱包 | `/mine/*`、`/settings/*`、`/mall/*`、`/wallet`、`/pay/*` | profile、addresses(+edit)、deal_invoice_demo(+upload)、mallOrders(+detail) | ~20 |
| 内容域 | `/video/*`、`/music/*`、`/classroom/*`、`/live/*`、`/friend`、`/ai/stream` | shortVideo(+play/publish/help)、dubbing 系列、homework 系列 | ~20 |
| BFUI 演示 | `/bfui/*` | hotel_booking、training… | 16 |

### 2.2 `AppRoutes`（壳内简表）+ `MainTab`（Tab 枚举）

`core/router/AppRoutes.kt` —— 共享 Shell 用的字符串键（部分与 AppRoutePath 重叠但独立命名，如 `/auth/login` vs `/login`）：

```kotlin
internal enum class MainTab(route, label, requiresAuth) {
    Home("/home", "首页"),
    Chat("/chat", "聊天", requiresAuth = true),      // 软登录门闸：未登录点 Tab → 弹登录
    Community("/community", "社区", requiresAuth = true),
    Mine("/mine", "我的"),
}
```

`requiresAuth` 是路由层的**软鉴权声明**：三端壳据此实现「记住待跳转 Tab → 登录成功后恢复」（Swift `pendingTabAfterLogin` / ArkTS 同款模式）。

### 2.3 中文标签（Label）第二寻址空间

路由寻址接受**三种输入**，这是 Flutter 迁移的关键兼容设计：
1. **绝对路径**：`/home/search`
2. **带 scheme URI**：`myai://home`、`myai:///chat`、`myai://auth/login`（host 保留为首段；`/app/` host 段自动剥除）
3. **中文标签/别名**：`搜索`、`二手车`、`收支`、`待跟进客户`、`销售顾问`、`AI小石头`…

标签表分布在两处：
- **Kotlin**：各 feature 的 `fromLabel()`（`HomeRoutes.fromLabel` / `MineRoutes.fromLabel` / `CommunityRoutes.fromLabel` / `ContentRoutes.fromLabel`）
- **Swift / ArkTS**：各自平铺字典 `labelToPath` / `LABEL_TO_PATH`（**手工镜像，最大同步面**）

---

## 3. 共享解析层详解（core/router/ 六个文件）

| 文件 | 角色 |
|---|---|
| `AppRoutePath.kt` | Flutter 103 路由常量表（纯常量，无逻辑） |
| `AppRoutes.kt` + `MainTab` | 壳内简表 + Tab 枚举（含 requiresAuth） |
| `AppNavigator.kt` | 类型安全导航器：sealed `AppRoute`（Splash/PrivacyConsent/Login/Register/Tab/MineAbout/AllServices/Membership/InAppWeb(url)/Scan/Media/Live/Friend/Classroom）+ `LocalAppNavigator` CompositionLocal 注入 |
| `DeepLinkRouter.kt` | URI 解析 + pending 队列（见 §3.1） |
| `ProductRouteDispatch.kt` | 标签/路径 → 规范化路径 + 宿主归属（见 §3.2） |
| `DeepLinkEntry.kt` | 顶层导出 `acceptDeepLink(uri): Boolean`（Android/iOS/OHOS 共用入口符号） |

### 3.1 DeepLinkRouter —— URI 解析与待跳转队列

**解析规则**（`extractPath`）：
1. 剥 scheme：`myai://mall/orders` → `/mall/orders`（**authority 保留为路径首段**，与常见 scheme 处理不同——故 `myai://auth/login` → `/auth/login` 而非 `/login`）
2. 剥 `?query` 与 `#fragment`
3. `trimEnd('/')`、补前导 `/`
4. 剥产品 host 段 `/app/`：`/app/home/...` → `/home/...`
5. 统一 lowercase

**精确匹配表**（tab + route 双产出）：`/home`、`/chat`、`/chat/detail`、`/community`、`/friend`、`/mine`、`/auth/login`（含 `/login` 别名）、`/login/password`、`/login/otp`、`/register`、`/web`。

**前缀兜底**（未精确匹配时按首段归 Tab）：

| 前缀 | 归属 Tab |
|---|---|
| `/home/*` | Home |
| `/chat/*`、`/community/*` | 对应 Tab |
| `/mall*`、`/wallet*`、`/pay*`、`/settings*`、`/mine/*` | Mine |
| `/video*`、`/music*`、`/classroom*`、`/live*`、`/ai/*` | `tab = null`（无主 Tab，壳自行决定宿主） |

**Pending 队列**：`accept()` 成功即写入 `pendingDeepLink`（Compose mutableStateOf），壳在 splash/就绪后 `consumePending()` 一次性取走——解决「深链先于壳就绪到达」的时序问题。iOS 侧另有持久化版本：未消费深链存 `UserDefaults.pending_deeplink`，下次启动 `onAppear` 重放。

**辅助**：`webUrlFromDeepLink()` 解析 `/web?url=…`（手工 URL 解码 `%3A/%2F/+`，仅接受 http/https/data: 前缀，防任意 scheme 注入）。

### 3.2 ProductRouteDispatch —— 规范化与宿主裁决（核心）

**输入**：任意「标签 / 短别名 / 绝对路径 / URI」。**输出**：`ProductRouteTarget(path, host, toastMessage?)`。

**宿主枚举**（`ProductRouteHost`）——直接对应 ADR 0002 UI 所有权：

| Host | 含义 | 承载方 |
|---|---|---|
| `Tab` | 仅切 Tab，不开二级 | 原生壳 tab 切换 |
| `Home` / `Community` / `Content` | 对应域二级页 | **原生壳**（Native FeatureHost / ArkTS Pane） |
| `Mine` | Mine 域二级 | **Mine Compose Island**（共享 CMP） |
| `AllServices` / `Web` / `Scan` / `Auth` | 特殊宿主 | 原生或共享按实现 |
| `Toast` | Flutter 即 toast-only，不开页 | 壳显示提示 |
| `Unknown` | 未识别 | 兜底（Android 走通用页 / 岛内拒绝） |

**解析管线**（`resolve`）：
1. **toast-only 短路**：`电子名片`、`商务合作`、`切换门店`、`短信模板`、`请先登录` 等标签 + `/mine/business_card`、`/mine/sms_templates` 等路径 → 返回 Toast 宿主与固定文案（如「请在我的页头点击门店名称切换」「短信模板 开发中」）
2. **绝对路径/URI** → `stripToPath` + `canonicalizePath`（标签表 + 别名归一，见 3.3）→ `hostForPath`
3. **Shell 别名**：`search`/`strategy`/`report`/`services`/`web`/`scan`/`media`/`friend`/`live`/`classroom`/`消息`
4. **中文标签**：依次查 `MineRoutes.fromLabel` → `HomeRoutes.fromLabel` → `CommunityRoutes.fromLabel` → `ContentRoutes.fromLabel`（Mine 优先）
5. 都不中 → `Unknown`

**`hostForPath` 前缀归主表**（与 DeepLinkRouter 的兜底一致但更完整）：

```
/home/all_services                    → AllServices
/web、http(s)://…                     → Web
/scan                                 → Scan
/login*、/auth*、/register            → Auth
/home|/main|/chat|/community|/mine     → Tab
/home/*                               → Home
/community/*                          → Community
/mine*、/settings*、/mall*、/wallet*、/pay* → Mine
/ai*、/video*、/classroom*、/live*、/friend*、/music*、/media* → Content
其余                                   → Unknown
```

> **注意隐式约定**：`/settings`、`/mall`、`/wallet`、`/pay` 虽不以 `/mine` 开头，**全部归 Mine 域**（岛内承载）——这是 Flutter 信息架构的镜像。

### 3.3 `MineRoutes.canonicalize` —— 别名归一

废弃/变体路径 → 规范路径（三端各有一份等价实现，Swift `normalizePath` switch、ArkTS `resolveNativePath` if 链）：

| 别名 | 规范 |
|---|---|
| `/mine/sms_template` | `/mine/sms_templates` |
| `/mine/store_qr` | `/mine/shop_qr` |
| `/mine/qa`、`/mine/buy_qa` | `/mine/http_test` |
| `/mine/business` | `/mine/cooperation` |
| `/mine/reminders` | `/mine/reminder` |
| `/mine/settings`（legacy） | `/settings` |

`fromLabel` 中大量标签**刻意返回 null**（`电子名片`、`邀请好友`、`粉丝群`、`意见反馈`、`帮助中心`…）并注释 "Flutter toast-only — do NOT map"：防止把 Flutter 侧「点击仅提示开发中」的入口误实现成真实页面。

---

## 4. Mine Compose Island 岛内路由

### 4.1 双轨入口

| 入口 | 文件 | 说明 |
|---|---|---|
| `MineIslandRoute` 枚举 | `feature/mine/MineIslandRoute.kt` | 10 个值：Settings/Personalized/About/Membership/Profile/Addresses/AddressEdit/Calculator/DealInvoiceDemo/DealInvoiceUpload。`toPath()` 映射回 AppRoutePath；`fromPath()`/`fromHostKey()` 反解。**hostKey 是给原生壳的短名协议**（`"settings"`、`"address_edit"`、`"deal_invoice"`…），iOS `mineIslandKey(for:)`、OHOS `KnSetOhosHost(kind, routeCode)` 整数编码都建立在其上 |
| `MineRouteHost(route, onBack, onNavigate)` | `feature/mine/MineRouteHost.kt` | 岛内完整二级页 `when` 分发表（~25 分支）：/mall 系列、/wallet、/pay、/pay/membership、profile、addresses(+edit)、calculator、check_in、sms_templates、shop_qr、http_test、poster、settings(+legacy)、personalized、deal_invoice(+upload)；前缀委托：`/classroom*`→ClassroomRouteHost、`/video*`→VideoRouteHost |

### 4.2 岛内导航栈（手写栈，无导航库）

`feature/shell/SecondaryRouteIsland.kt`：

```kotlin
var stack by remember(initialRoute) { mutableStateOf(listOf(resolve(initialRoute))) }
navigate(next) → 仅当 isMineIslandOwned(resolved) 才入栈（否则拒绝 push）
pop()          → 栈>1 弹一层；栈=1 调 onRequestClose() 由原生壳关容器
```

**两条硬规则**（ADR 0002 / #23）：
1. **非 Mine 路由拒绝承载**：`resolve()` 把非 Mine 宿主过滤为 null；直接传入非 Mine 路径渲染 `LegacyNonMineBlocked` 占位页（「非 Mine 路由已迁出 Legacy 岛」）。
2. **返回键契约（Mine Island Hosting）**：系统返回先弹岛内栈，栈尽才关闭容器回到 Mine 根——三端壳必须按此实现（Android BackHandler、iOS fullScreenCover dismiss、OHOS `closed` 状态）。

### 4.3 三端进岛通道

| 端 | 通道 | 参数形态 |
|---|---|---|
| Android | `NativeAndroidMain` 内 `ShellOverlay.MineIsland` + `MineIsland(initialRoute)` | `MineIslandRoute` 枚举直传（同进程） |
| iOS | `MainViewControllerKt.MineIslandViewController(route:)`（SwiftUI `fullScreenCover` + `UIViewControllerRepresentable` 包裹） | **hostKey 字符串**（`"settings"`/`"deal_invoice"`…） |
| OHOS | `KnSetOhosHost(kind, routeCode)` 设全局 `OhosComposeHostRequest` → `MainArkUIViewController` 读 → `ComposeArkUIViewController { MineIsland(...) }` | **kind(0=Mine岛/1=二级) + int routeCode**（0–9 枚举编码，NAPI 边界无对象） |

另有一条**通用二级通道**：iOS `SecondaryRouteViewController(routeOrLabel:)` / OHOS `KnSetOhosSecondaryRoute(path)` / Android overlay —— 承载 `MineRouteHost` 直接路径（`/mall`、`/wallet`…），Legacy 上非 Mine 路径已被 §4.2 规则拒绝。

---

## 5. 三端执行层分发表（重复面 & 同步契约）

| 端 | 文件 | 结构 |
|---|---|---|
| Android | `androidMain/nativeshell/NativeAndroidMain.kt` | 调 **Kotlin `ProductRouteDispatch.resolve()`**（唯一真源）→ `ShellOverlay` 枚举（MineIsland / 原生二级 overlay / Toast）→ `MineIslandRoute.fromPath()` |
| iOS | `iosApp/NativeFeatureCatalog.swift` | **自建镜像**：`NativeRouteResolver.resolve()`（stripScheme/normalizePath/labelToPath 字典 ~90 项）+ `hasNativeShellHost()`（非 Mine 判定）+ `ContentView.openOwnedRoute()` 大 switch（tab 切换 / mineIslandKey / toastOnlyKeys / requiresLogin 白名单） |
| OHOS | `harmonyApp/.../NativeFeatureCatalog.ets` | **自建镜像**：`resolveNativePath()`（同款 normalize 逻辑）+ `LABEL_TO_PATH` Map + `nativePaneIdFor()`（~40 个 Native*Pane 组件 id）；宿主选择在 `Index.ets` |

**必须三处同步的变更点**（AGENTS.md 已立约）：
1. 标签→路径映射（`fromLabel` ↔ `labelToPath` ↔ `LABEL_TO_PATH`）
2. 路径归一化（`MineRoutes.canonicalize` ↔ Swift `normalizePath` ↔ ArkTS `resolveNativePath`）
3. 宿主归属判定（`hostForPath` ↔ `hasNativeShellHost` ↔ ArkTS pane 路由分支）
4. toast-only 清单（`toastOnlyLabels/Paths` ↔ ContentView `toastOnlyKeys` ↔ ArkTS 同款）
5. 软鉴权路由清单（Swift `requiresLogin(for:)` 硬编码 ~14 条前缀；Kotlin 侧 MainTab.requiresAuth 仅覆盖 Tab 级——**二级页登录要求目前只在 Swift 有显式表**，ArkTS/Android 各自实现 [待确认是否完全对齐]）

---

## 6. 路由测试

- `commonTest/core/router/ProductRouteDispatchTest.kt`：覆盖 resolve/宿主归属/toast-only 短路/别名归一（共享逻辑的唯一自动化门禁）。
- 三端壳层路由分发无自动化测试（Logic Acceptance Packet 靠人工三端打开验证）。

## 7. 设计特征与风险小结

**特征**：字符串路由（非类型安全图）+ 手写栈（无 Navigation Compose/Voyager/Decompose）+ 双寻址（路径+中文标签）+ 三层镜像分发表。类型安全仅存在于 `AppRoute` sealed interface + `AppNavigator`（Spike I 遗产，主要服务共享 CMP 壳 `AppShell`；原生壳主路径实际消费的是字符串体系）。

**风险**：
1. **三端镜像漂移**是最大风险——Swift/ArkTS 分发表无编译期约束，唯一防线是 ProductRouteDispatchTest + 人工同步纪律；
2. `DeepLinkRouter` 与 `ProductRouteDispatch` 前缀规则**相近但非同一函数**（前者只产 tab+route，后者产完整 host），新增路由域需两处都改；
3. 深链 lowercase 处理意味着含大写参数的路径段会被破坏（当前无此场景）；
4. `/ai`、`/live` 等无主 Tab 路由在 DeepLinkRouter 中 `tab=null`，三端壳各自决定落点（iOS 走 NativeFeatureHost，ArkTS 走 Native Pane）——行为一致性靠约定不靠类型。
