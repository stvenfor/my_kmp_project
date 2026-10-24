package com.example.my_kmp_project.core.router

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Contract for the shared ownership rules (refactor E):
 * tab derivation + host derivation live in [ProductRouteDispatch] only;
 * [DeepLinkRouter] falls back to them instead of keeping a second prefix table.
 */
class RouteOwnershipTest {

    @Test
    fun tabForPathCoversEveryDomain() {
        assertEquals(MainTab.Home, ProductRouteDispatch.tabForPath("/home/search"))
        assertEquals(MainTab.Home, ProductRouteDispatch.tabForPath("/home"))
        assertEquals(MainTab.Home, ProductRouteDispatch.tabForPath("/main"))
        assertEquals(MainTab.Chat, ProductRouteDispatch.tabForPath("/chat/detail"))
        assertEquals(MainTab.Community, ProductRouteDispatch.tabForPath("/community/publish"))
        // Mine domain reaches beyond the /mine prefix (Flutter IA mirror).
        assertEquals(MainTab.Mine, ProductRouteDispatch.tabForPath("/mine/profile"))
        assertEquals(MainTab.Mine, ProductRouteDispatch.tabForPath("/settings"))
        assertEquals(MainTab.Mine, ProductRouteDispatch.tabForPath("/mall/orders"))
        assertEquals(MainTab.Mine, ProductRouteDispatch.tabForPath("/wallet"))
        assertEquals(MainTab.Mine, ProductRouteDispatch.tabForPath("/pay/membership"))
    }

    @Test
    fun tabForPathReturnsNullForUnownedContent() {
        assertNull(ProductRouteDispatch.tabForPath("/video/short"))
        assertNull(ProductRouteDispatch.tabForPath("/ai/stream"))
        assertNull(ProductRouteDispatch.tabForPath("/friend"))
        assertNull(ProductRouteDispatch.tabForPath("/classroom/my_class"))
        assertNull(ProductRouteDispatch.tabForPath("/totally/unknown"))
    }

    @Test
    fun deepLinkFallbackReusesSharedOwnership() {
        assertEquals(MainTab.Home, DeepLinkRouter.parse("myai://home/search")?.tab)
        assertEquals(MainTab.Chat, DeepLinkRouter.parse("myai://chat/detail?peerName=amy")?.tab)
        assertEquals(MainTab.Mine, DeepLinkRouter.parse("myai://mall/orders")?.tab)
        assertEquals(MainTab.Mine, DeepLinkRouter.parse("myai://settings")?.tab)
        // Content has no owning tab but is still accepted (route preserved).
        val video = DeepLinkRouter.parse("myai://video/short")
        assertEquals("/video/short", video?.route)
        assertNull(video?.tab)
    }

    @Test
    fun deepLinkRejectsUnknownPaths() {
        assertNull(DeepLinkRouter.parse("myai://totally/unknown"))
        assertNull(DeepLinkRouter.parse("myai://"))
        assertNull(DeepLinkRouter.parse(""))
    }

    @Test
    fun hostAndTabStayConsistent() {
        // (path, tab, host) — a tab-owned domain path must render in that domain's host.
        listOf(
            Triple("/home/search", MainTab.Home, ProductRouteHost.Home),
            Triple("/community/publish", MainTab.Community, ProductRouteHost.Community),
            Triple("/mine/profile", MainTab.Mine, ProductRouteHost.Mine),
            Triple("/settings", MainTab.Mine, ProductRouteHost.Mine),
            Triple("/mall/orders", MainTab.Mine, ProductRouteHost.Mine),
            Triple("/wallet", MainTab.Mine, ProductRouteHost.Mine),
            Triple("/pay/membership", MainTab.Mine, ProductRouteHost.Mine),
            Triple("/video/short", null, ProductRouteHost.Content),
            Triple("/ai/stream", null, ProductRouteHost.Content),
        ).forEach { (path, tab, host) ->
            assertEquals(tab, ProductRouteDispatch.tabForPath(path), "tab for $path")
            assertEquals(host, ProductRouteDispatch.hostForPath(path), "host for $path")
        }
        // Chat detail is the documented exception: tab-owned, but rendered inside the
        // Chat tab itself (no secondary host) — see NativeRouteResolver.hasNativeShellHost.
        assertEquals(MainTab.Chat, ProductRouteDispatch.tabForPath("/chat/detail"))
        assertEquals(ProductRouteHost.Unknown, ProductRouteDispatch.hostForPath("/chat/detail"))
    }
}
