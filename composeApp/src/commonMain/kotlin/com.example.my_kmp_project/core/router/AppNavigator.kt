package com.example.my_kmp_project.core.router

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Type-safe routes for the production shell (Spike I).
 *
 * **Legacy Shared Compose.** All three product shells navigate with the string
 * route SoT ([AppRoutePath] + [ProductRouteDispatch]); this sealed graph is only
 * reachable through the deprecated `MainViewController()` full-app entry.
 * Delete together with `App()` / `AppShell` / `HomeScreen` / `MineScreen` once
 * Native-First Cutover retires the legacy CMP app shell
 * (see `CONTEXT.md` → Legacy Shared Compose).
 */
internal sealed interface AppRoute {
    data object Splash : AppRoute
    data object PrivacyConsent : AppRoute
    data object Login : AppRoute
    data object Register : AppRoute
    data class Tab(val tab: MainTab) : AppRoute
    data object MineAbout : AppRoute
    data object AllServices : AppRoute
    data object Membership : AppRoute
    data class InAppWeb(val url: String) : AppRoute
    data object Scan : AppRoute
    data object Media : AppRoute
    data object Live : AppRoute
    data object Friend : AppRoute
    data object Classroom : AppRoute
}

/**
 * Shared navigator — **Legacy Shared Compose** only (see [AppRoute]).
 * Shell binds [onNavigate]; features call [navigate] via [LocalAppNavigator].
 */
@Deprecated("Legacy Shared Compose navigator — string routing is the SoT; delete with AppShell after cutover")
internal class AppNavigator(
    private val onNavigate: (AppRoute) -> Unit,
) {
    fun navigate(route: AppRoute) = onNavigate(route)

    fun openTab(tab: MainTab) = navigate(AppRoute.Tab(tab))

    fun popToRootTab() = Unit // reserved; shell clears overlay
}

internal val LocalAppNavigator = staticCompositionLocalOf<AppNavigator?> { null }
