package com.example.my_kmp_project.core.router

/**
 * Bridge-safe route resolution for the native shells (iOS SwiftUI / Harmony ArkTS).
 *
 * **Why this exists:** route labels, path canonicalization, host ownership and the
 * toast-only list used to be hand-mirrored in Swift (`labelToPath`) and ArkTS
 * (`LABEL_TO_PATH`). Those mirrors drift silently. Product UI now calls these flat
 * accessors so `commonMain` stays the single source of truth.
 *
 * **Bridge contract (do not break):**
 * - top-level functions, flat `String` in / `String` out — no sealed classes,
 *   no generics, no nulls (Swift sees `ShellRouteBridgeKt.*`, ArkTS sees `Kn*`);
 * - `""` means "none" (NAPI has no optional);
 * - pure functions of the input (no state), safe to call from any thread.
 */

/** Canonical Flutter path for a label / alias / path / URI; `""` for empty input. */
fun shellRoutePath(raw: String): String = ProductRouteDispatch.resolve(raw)?.path.orEmpty()

/** Owning host: Tab | Home | Mine | Community | Content | AllServices | Web | Scan | Auth | Toast | Unknown. */
fun shellRouteHost(raw: String): String =
    ProductRouteDispatch.resolve(raw)?.host?.name.orEmpty()

/** Owning main tab name (Home | Chat | Community | Mine) or `""` when unowned. */
fun shellRouteTab(raw: String): String {
    val path = shellRoutePath(raw)
    return if (path.isEmpty()) "" else ProductRouteDispatch.tabForPath(path)?.name.orEmpty()
}

/** Toast copy when [shellRouteHost] is `Toast`, else `""` (Flutter "开发中" parity). */
fun shellRouteToast(raw: String): String =
    ProductRouteDispatch.resolve(raw)?.toastMessage.orEmpty()

/** Domain-level pane key the native shells switch on (see [ProductRouteDispatch.nativePaneKey]). */
fun shellRoutePaneKey(raw: String): String {
    val resolved = ProductRouteDispatch.resolve(raw) ?: return ""
    return ProductRouteDispatch.nativePaneKey(resolved.path)
}

/** True when Flutter shows a toast instead of opening a page for this entry. */
fun shellRouteIsToastOnly(raw: String): Boolean =
    ProductRouteDispatch.resolve(raw)?.host == ProductRouteHost.Toast
