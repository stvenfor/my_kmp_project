# AGENTS.md

Agent guide for **My_kmp_project** — Kotlin Multiplatform product base targeting Android, iOS, and HarmonyOS (OHOS), migrating Flutter `my_ai_project` at full parity.

Versions, plugins, and dependency coordinates live in `gradle/libs.versions.toml`. Read that file; do not restate versions here.

Ownership glossary: `CONTEXT.md` · decisions: `docs/adr/` (0001 production architecture, 0002 native shell + Mine island, 0003 full parity / logic-first, 0004 Kotlin-owned BFF JSON).

## Architecture ownership (ADR 0002/0003 — read first)

| Layer | Owner |
|-------|-------|
| **Shared business logic** (routing, auth/session SoT, BFF JSON, validation, stores) | Kotlin `commonMain` across `:composeApp` + `:core:*` |
| **Native Shell UI** — splash / privacy gate / 4-tab roots / **Mine root** / auth UI / all non-Mine secondary pages | Android Jetpack Compose (`androidMain/nativeshell/`), iOS SwiftUI (`iosApp/`), Harmony ArkTS (`harmonyApp/entry/ets/pages/`) |
| **Mine Compose Island** — Mine secondary pages + children ONLY | Shared CMP in `commonMain/feature/mine` + `feature/shell/SecondaryRouteIsland` |
| **Design tokens** | Single source `:core:design/DesignTokens.kt`; Swift/ArkTS copies are synced mirrors — never fork |
| **BFF JSON** | Decoded/encoded ONLY in Kotlin (`kotlinx-serialization` + `NetworkJson`); Swift/ArkTS never parse BFF payloads (ADR 0004) |
| **Session SoT** | Kotlin `AccountFacade`/`AuthSessionState`; shells read or write via bridge, no parallel authoritative token store |

Do NOT add new product UI to `commonMain` Compose unless it belongs to the Mine island. Non-Mine routes go native per platform (Legacy `SecondaryRouteIsland` on iOS/Harmony is transitional debt, being burned down via Native-First Cutover).

## Agent stack (OpenSpec · Agency Agents · Ruflo)

| Layer | Role | Where |
|-------|------|--------|
| **OpenSpec** | Spec-driven changes: propose → apply → archive | `openspec/` + Cursor `/opsx-*` |
| **Agency Agents** | Domain expert personas via Cursor rules | `.cursor/rules/*.mdc` |
| **Ruflo** | Multi-agent orchestration / MCP / memory | `.claude-flow/` + `.cursor/mcp.json` |

Loop: `/opsx-propose` → `/opsx-apply` → experts (`@software-architect` / `@senior-developer` / `@mobile-app-builder` / `@code-reviewer`) → `npx ruflo …` for swarms → `/opsx-archive`.

## Map

| Path | Role |
|------|------|
| `core/{base,network,router,account,design,platform,ui,analytics,storage,database,audio}/` | ④ horizontal commons — 11 real Gradle modules (`:core:*`); `audio` 只承载 OHOS AVPlayer/AVSession cinterop（无 Compose 依赖） |
| `component/` | ③ vertical ports: pay / push / chat / webview / auth / routing / realtime (`:component`) |
| `feature/{home,mine,auth,shell,chat,friend,community,media,classroom,commerce,content,live,scan,web,ai,pay,wallet}/` | ② 17 business modules (`:feature:*`) — **no sibling feature deps**, each testable alone |
| `composeApp/` | ① assembly only: `app/` shell + 三端入口 + RouteHost 分发; **the only binary producer** (iOS framework + OHOS `libkn.so`) |
| `composeApp/src/commonMain/.../app/` | `AppContainer` / `AppShell` / `DemoApp` / `ShellBootstrap` / `AppCrossFeatureScreens` |
| `composeApp/src/androidMain/` | `MainActivity` + `nativeshell/` (Jetpack native tabs) |
| `composeApp/src/iosMain/` | iOS actuals + `MainViewController` |
| `composeApp/src/ohosMain/` | OHOS actuals + `MainArkUIViewController` + cinterop |
| `composeApp/src/commonTest/` | App-layer tests only (feature tests live in their module) |
| `ohosAggregate/` | Placeholder for future OHOS fat-link entry |
| `iosApp/` | Thin SwiftUI shell hosting the Compose framework |
| `harmonyApp/` | Thin ArkTS/Harmony shell hosting `libkn.so` |
| `harmonyApp/entry/src/main/cpp/` | `napi_init.cpp` — NAPI wrapper for Kotlin `@CName` exports |
| `gradle/libs.versions.toml` | Version catalog (single source of truth) |
| `local.properties` | Machine-local SDK paths — never commit |
| `openspec/changes/` | Active changes |

Module wiring lives in the root `build.gradle.kts` `subprojects {}` (targets, android base config,
coroutines/atomicfu/serialization/kotlin-test). **buildSrc does not work in this environment** —
`~/.gradle/init.gradle` pins plugin-marker resolution to mirrors that cannot fetch
`org.gradle.kotlin.kotlin-dsl`. A new module therefore needs: `settings.gradle.kts` include +
its own `build.gradle.kts` (plugins + `api(projects…)` + `android { namespace }`).

**Intermediate source sets (avoid unsupported OHOS artifacts in `commonMain`):**

| Source set | Used by | Purpose |
|------------|---------|---------|
| `networkKtorMain` | android + ios + ohosArm64 | Ktor client (OHOS: CIO; x64 still cinterop) |
| `accountSettingsMain` (:core:account) | android + ios | `multiplatform-settings` session KV |
| `chartsVicoMain` (composeApp) | android + ios | Vico charts (`AnalyticsCharts.vico.kt`; OHOS has fallback actual) |
| `imageCoilMain` | android + ios + ohosArm64 | CPF Coil network images (ohosX64 placeholder) |
| `uuidCpfMain` | android + ios + ohosArm64 | CPF uuid (ohosX64 stub) |

Package root: `com.example.my_kmp_project`. Maven/plugins resolve from `https://maven.eazytec-cloud.com/nexus/repository/maven-public/` (CPF fork line, `-0.3.0` suffix); treat the catalog as authoritative.

## Placement

**common-first for logic; native-first for non-Mine pixels.**

| Need | Put it in |
|------|-----------|
| Shared domain / use-case / UiState / expect API | `commonMain` |
| Mine-island shared CMP screen | `commonMain/feature/mine` (+ host key in `MineIslandRoute`) |
| Android shell/root page | `androidMain/nativeshell/` |
| UIKit / interop export for Swift | `iosMain` (extend `MainViewController.kt` exports) |
| ArkUI / N-API / cinterop / `@CName` export | `ohosMain` (+ mirror in `napi_init.cpp` when adding exported symbols) |
| Shared unit test | `commonTest` |

### expect/actual rules (mandatory)

1. Every new `expect` must ship an `actual` for **Android, iOS, and OHOS (ohosArm64 AND ohosX64)** in the same change. Two-platform actuals (Android+iOS only) are forbidden — ohosX64 may be a stub/placeholder when no klib exists, but must compile.
2. Prefer small expect function families over god-interfaces (follow `PlatformOpen.kt` / `StringListStore.kt` patterns).
3. Never move a dependency lacking OHOS artifacts into `commonMain` — wire it through an intermediate source set.

### Bridge layer constraints

| Boundary | Contract |
|----------|----------|
| iOS ↔ Kotlin | `iosMain/MainViewController.kt` is the **only** interop surface: flat exported functions + `ComposeUIViewController` factories (`MineIslandViewController(route:)`, `SecondaryRouteViewController(routeOrLabel:)`). Callbacks are Swift closures (`onSuccess`/`onError`); do NOT expose Flow/sealed classes/generics to Swift. |
| OHOS ↔ Kotlin | Kotlin exports use `@CName` (`MainArkUIViewController`, `KnSetOhosHost`, `KnSetOhosSecondaryRoute`, `KnAuth*Blocking`, `KnApplyAuthSession`). **Symbol names are ABI**: renaming requires syncing `libkn_api.h`, `napi_init.cpp`, and ArkTS call sites together. Strings cross as `CPointer<ByteVar>` UTF-8; errors as `Int` code + `errBuf`. `*Blocking` functions must be called from NAPI async work only (they `runBlocking`). |
| Android ↔ Kotlin | Direct in-process calls; no JNI/AAR wrapper. Context flows through `AndroidActivityContext` / `AndroidAccountContext` installers. |
| Session sync | ArkTS shell cache → Kotlin via `KnApplyAuthSession` (write-through to `AccountFacade`); Kotlin remains the single authority. |
| Route SoT ↔ shells | `core/router/ShellRouteBridge.kt` (commonMain) exposes flat top-level accessors — `shellRoutePath/Host/Tab/Toast/PaneKey/IsToastOnly`. iOS calls `ShellRouteBridgeKt.*`; Harmony calls `libentry.Route*` (Kotlin `RouteBridge.ohos.kt` `@CName("KnRoute*")` → `napi_init.cpp` → `Index.d.ts`). **Never** re-add a label→path map, path normalizer or toast list in Swift/ArkTS. |

### Dependency admission rules

Before adding any shared dependency, verify support on **all targets** (android, iosX64/iosArm64/iosSimulatorArm64, ohosArm64, ohosX64):

- Prefer the CPF fork line (`-0.3.0` suffix) from the private Nexus for OHOS coverage; stock Maven Central artifacts have no OHOS variants.
- If a variant is missing on OHOS: either wire an intermediate source set with a stub/placeholder actual, or reject the dependency.
- Register any accepted gap in the **Platform Capability Gap** registry (CONTEXT.md terms / openspec change notes) — never fake `ready`.

Known gap registry (keep current): multiplatform-settings has no OHOS variant (posix `/tmp` file store is a temporary workaround, non-durable); Vico has no OHOS chart (fallback actual); Ktor/Coil/uuid have no ohosX64 klib; push/pay/IM/SSE are stubs on all platforms pending vendor SDKs.

## Build & run

Always use the project wrappers (`./gradlew`), not a system Gradle.

| Goal | Command / action |
|------|------------------|
| Android debug (emulator/device) | `./scripts/run-android.sh` or `./scripts/run.sh android` |
| iOS Simulator | `./scripts/run-ios.sh` or `./scripts/run.sh ios` |
| Harmony emulator/device | `./scripts/run-harmony.sh` (wraps `runscript/runOhosApp-Mac.sh`) or `./scripts/run.sh harmony` |
| Android assemble only | `./gradlew :composeApp:assembleDebug` |
| Shared tests | `./gradlew :composeApp:testDebugUnitTest` / commonTest tasks |
| OHOS libs → Harmony (manual, arm64) | `./gradlew :composeApp:publishDebugBinariesToHarmonyApp` |
| OHOS x64 emulator | `publish*BinariesToHarmonyAppX64` — currently blocked by toolchain (Konan_cxa_demangle) |
| Harmony in DevEco | Build/run `harmonyApp/` after publish (or use run script above) |

GitHub Actions (`.github/workflows/ci.yml`): Android-only pipeline — `assembleDebug` + `testDebugUnitTest` with `-PandroidOnly=true` (skips iOS/OHOS target registration); uploads debug APK on `main` push; GitHub Release on `v*` tags. iOS/OHOS not on hosted runners. 配置仓库 Secret `PGYER_API_KEY` 后，`main` push 与手动触发会调用 `scripts/upload-pgyer.sh` 把 debug APK 上传蒲公英，并在 Job Summary 输出安装短链与二维码地址（本机可直接 `PGYER_API_KEY=xxx ./scripts/upload-pgyer.sh --build`）。

Optional: `-PharmonyAppPath=/absolute/path` overrides the Harmony output root (default: repo `harmonyApp/`).

`gradle.properties` sets `rendererBackend=fusion-renderer` (+ `ohosSkikoVersion`) for OHOS linking. Change only when intentionally switching renderers; linker opts in `composeApp/build.gradle.kts` follow this flag.

## OHOS publish contract

`publish*BinariesToHarmonyApp` copies:

- `libkn.so` + `libkn_api.h` → `harmonyApp/entry/libs/{arm64-v8a,x86_64}/` and matching `cpp/include/`
- Compose resources → `harmonyApp/entry/src/main/resources/rawfile/composeResources/...`

After changing Kotlin/Compose shared code for Harmony, publish again before DevEco run. ArkTS entry (`harmonyApp/entry/.../Index.ets`) loads `MainArkUIViewController` from the native module — keep that symbol stable unless you update both sides (Kotlin `@CName`, `napi_init.cpp`, ArkTS import).

Release OHOS links set `optimized = false` to avoid OOM in DevirtualizationAnalysis; leave that unless measured headroom exists.

OHOS HTTP: **ohosArm64** = CPF Ktor `3.3.3-0.3.0` + **CIO**. **ohosX64** = `net_http` cinterop fallback. See `openspec/changes/adopt-cpf-ktor-ohos/`.
OHOS images: **ohosArm64** = CPF Coil via `imageCoilMain` + `coil-network-ktor3`. **ohosX64** = placeholder only. See `openspec/changes/adopt-cpf-coil-image/`.
OHOS UUID: **ohosArm64** = CPF uuid via `uuidCpfMain`. **ohosX64** = stub actual. See `openspec/changes/adopt-cpf-uuid/`.

## Conventions

- Prefer catalog aliases (`libs.*`, `libs.plugins.*`) over hard-coded coordinates; new dependencies go into `gradle/libs.versions.toml` first, then the right source set.
- **Route SoT is Kotlin-only.** Labels (`搜索`), path canonicalization, host/tab ownership and the toast-only list live in `core/router/` (`ProductRouteDispatch` + `ShellRouteBridge`). Shells call the bridge; they must NOT keep a label map, a path normalizer or a toast list. Adding a route = one Kotlin change (+ a `commonTest` case). See `docs/routing-architecture.md`.
- Feature layout: `<domain>RouteHost.kt` = dispatcher only; screens live in `feature/<domain>/screens/*.kt`. Keep dispatchers small — split when a file passes ~300 lines.
- BFF request/response DTOs: declare `@Serializable` in Kotlin, decode via `ApiClient` reified path; callers never touch `JsonElement` (ADR 0004).
- Keep changes scoped: one concern per edit; reuse existing patterns in neighboring files.

## Testing requirements

- Shared logic → `commonTest` (pure Kotlin, no platform deps); see existing suites under `composeApp/src/commonTest/`, `core/*/src/commonTest/`.
- Network mocking → `core/network/src/androidUnitTest/` (`KtorApiClientMockTest` with ktor-client-mock).
- Per-platform UI: no automated UI suites yet — acceptance for parity work is the **Logic Acceptance Packet** (three-platform open main path + shared-logic/mock depth + gap registry), per CONTEXT.md; screenshot diff gate is Android-hard only when the pixel phase is active.
- OHOS-side behavioral verification is currently manual (hilog tag `DemoKN` for Kotlin-side failures); note this blind spot in risky changes.

## Compose (shared island + Android shell)

Any new or edited `@Composable` must use **valid Jetpack Compose / Compose Multiplatform Kotlin APIs** and compile. Copy patterns from compiling neighbors; do not invent Flutter/SwiftUI-shaped APIs.

### Immersive / edge-to-edge (required)

全应用**沉浸式**：内容延伸至状态栏与导航栏下方；**可点击控件**必须避开系统 insets。

| 平台 | 配置 |
|------|------|
| Android | `MainActivity`: `installSplashScreen()` → `enableEdgeToEdge()` → `setContent`；`Theme.DemoApp` 透明 status/navigation bar |
| iOS | `iosApp/.../ContentView.swift`: hosts `.ignoresSafeArea(.all)` |
| Shell | `DemoApp` Scaffold: `containerColor = Color.Transparent`，`contentWindowInsets = WindowInsets(0)` |

顶栏**禁止**裸 `TopAppBar` / `CenterAlignedTopAppBar`（状态栏白条）：居中标题用 `ImmersiveCenterTopAppBar`，左对齐用 `ImmersiveTopAppBar`，二级页用 `MineTopBar`。

Shell 底栏 inset（`ImmersiveInsets.shellContentInsets`）：Tab 根 `bottomBarVisible=true` → `padding(bottom = MainBottomBar + nav inset)`；二级页 → `navigationBarsPadding()`。常量 `MainBottomBarHeight` = **49.dp**（对齐 Flutter）。

禁止：二级页根布局重复 `navigationBarsPadding()`；tab 内容外包 `statusBarsPadding()`；第二个 Scaffold 塞底栏。

### Compose details

- `MainBottomBar` is tab-root only; secondary destinations call `ReportMainTabRoot(isRoot = false)`.
- `Modifier` = type/factory object; `modifier` = parameter name only. Wrong: `Spacer(modifier.height(4.dp))` without such parameter.
- Resources: `painterResource(Res.drawable.…)` from `composeResources`, not Android `R.drawable` in `commonMain`.
- Prefer `DemoColors`/`DesignTokens` over one-off magic colors.

## codegraph

`.codegraph/` holds local-only analysis data (database, daemon, logs — gitignored). **Status: not yet generated on this machine [待确认 tool/command]**.

Intended workflow once active:
1. Regenerate the graph after structural changes (new/removed modules, expect/actual edits, bridge symbol changes).
2. Before touching shared code, query cross-language impact: Kotlin symbol → Swift call sites (`MainViewControllerKt.*`) and ArkTS call sites (`libentry.so` NAPI surface).
3. Treat the graph as advisory; compile tasks remain the source of truth.

## Guardrails

- Commit only source and project config. Build caches (`.gradle`, `.kotlin`, `**/build`), `local.properties`, IDE/user state, `oh_modules`, `.hvigor`, `.codegraph/` stay out of git.
- Do not duplicate business rules in Swift/ArkTS shells — shell code renders state and wraps platform SDKs only (ADR 0002/0004).
- When touching OHOS native packaging, update publish paths and ArkTS consumers together.
- `npx ruflo doctor --fix` for agent-stack health.

## Done when

A change is complete when:

1. Code sits in the correct source set (ownership table above).
2. Catalog/Gradle wiring matches the placement (intermediate source sets for OHOS-lacking deps).
3. New expects have actuals on all platforms (ohosX64 may stub); narrowest compile task for each touched target succeeds.
4. Bridge exports changed → Kotlin `@CName`, `libkn_api.h`, `napi_init.cpp`, and shell call sites updated together.
5. Compose edits follow the Compose section (valid APIs; `Modifier`/`modifier`; immersive insets).
6. Harmony-facing Kotlin changed → binaries published and shell still resolves `MainArkUIViewController`.
7. Relevant `commonTest` coverage added/updated; Platform Capability Gap registry updated if readiness claims changed.

## Update triggers for this file

Update AGENTS.md when: shared/platform dependencies are added or removed; new expect/actual declarations land; bridge structure changes (export symbols added/renamed); Kotlin/CMP/platform SDK versions upgrade; shared modules split or merge; new platform capability interfaces appear; an ADR changes ownership.
