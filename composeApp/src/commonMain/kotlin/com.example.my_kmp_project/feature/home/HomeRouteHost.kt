package com.example.my_kmp_project.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.core.design.DemoColors
import com.example.my_kmp_project.core.design.MineTopBar
import com.example.my_kmp_project.core.platform.showPlatformToast
import com.example.my_kmp_project.core.router.AppRoutePath
import com.example.my_kmp_project.core.ui.PlatformNetworkImage
import com.example.my_kmp_project.core.ui.ReportMainTabRoot
import com.example.my_kmp_project.feature.mine.MineIcons
import com.example.my_kmp_project.feature.mine.MineRoutes
import my_kmp_project.composeapp.generated.resources.Res
import my_kmp_project.composeapp.generated.resources.community_avatar
import my_kmp_project.composeapp.generated.resources.community_post_a
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_banner_main
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_bar_icon_top
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_01
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_02
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_03
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_04
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_05
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_06
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_07
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_08
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_09
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_10
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_11
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_cover_12
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_feature_all_videos
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_feature_check_in
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_feature_classic_theater
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_feature_movie_words
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_feature_rank
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_icon_chevron_right
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_icon_duration
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_icon_notification
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_icon_refresh
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_icon_search
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_icon_swap
import my_kmp_project.composeapp.generated.resources.home_dubbing_home_thumb_default
import my_kmp_project.composeapp.generated.resources.ic_nav_back
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Flutter `kToolbarHeight` / `AppSafeInsets.toolbarHeight`. */
private val FlutterToolbarHeight = 56.dp

/** Flutter `RoutePath` home secondaries — string keys used by Native shell overlay. */
internal object HomeRoutes {
    const val Search = "/home/search"
    const val Strategy = "/home/strategy"
    const val LearningReport = "/home/learning_report"
    const val CheckInMall = "/home/check_in_mall"
    const val DubbingFeed = "/home/dubbing_feed"
    const val HotRankDetail = "/home/hot_rank_detail"
    const val LifeService = "/home/life_service"
    const val LiveCommerce = "/home/live_commerce"
    const val Club = "/home/club"
    const val UsedCar = "/home/used_car"
    const val UsedCarDetail = "/home/used_car/detail"
    const val UsedCarCreate = "/home/used_car/create"
    const val Ledger = "/home/ledger"
    const val LedgerDetail = "/home/ledger/detail"
    const val DataAnalytics = "/home/data_analytics"
    const val DataAnalyticsDetail = "/home/data_analytics/detail"
    const val TodoPartner = "/home/todo/partner-pending"
    const val TodoFollowUp = "/home/todo/follow-up-customers"
    const val TodoAfterSales = "/home/todo/after-sales-appointments"
    const val TodoOrderReview = "/home/todo/order-pending-review"
    const val AfterSales = "/home/after_sales"
    const val AfterSalesCreate = "/home/after_sales/create"
    const val AfterSalesDetail = "/home/after_sales/detail"
    const val NewCarFollow = "/home/new_car_follow"
    const val NewCarFollowCreate = "/home/new_car_follow/create"
    const val NewCarFollowDetail = "/home/new_car_follow/detail"

    const val AllServices = "/home/all_services"

    /** Map Home feature / todo labels → route. */
    fun fromLabel(label: String): String? = when (label.trim()) {
        "搜索" -> Search
        "全部服务", "更多" -> AllServices
        "投资策略", "策略", "朋友圈营销", "朋友圈" -> Strategy
        "学习报告" -> LearningReport
        "签到商城", "积分商城", "签到日历", "签到", "营销活动" -> CheckInMall
        "配音", "配音首页" -> DubbingFeed
        "热榜", "热配榜" -> HotRankDetail
        "生活服务" -> LifeService
        "直播带货" -> LiveCommerce
        // 「直播」alone → Content live room in ContentRoutes; keep 直播带货 here.
        "Club" -> Club
        "二手车" -> UsedCar
        "台账", "公司数据", "收支" -> Ledger
        "数据分析", "竞品分析" -> DataAnalytics
        "新伙伴待确认" -> TodoPartner
        "待跟进客户", "销售顾问" -> TodoFollowUp
        "售后预约" -> TodoAfterSales
        "订单待审核" -> TodoOrderReview
        "售后", "售后专区" -> AfterSales
        // Flutter: 新车成交 → DealInvoiceDemo; 新车跟进 → NewCarFollow (distinct).
        "新车跟进", "新车关注" -> NewCarFollow
        "新车成交" -> MineRoutes.DealInvoiceDemo
        // Flutter HomeController.onStoreTap → SwitchStoreDialog (Mine-root), not DataAnalytics.
        "门店" -> null
        "话术库" -> Strategy
        else -> null
    }
}

@Composable
internal fun HomeRouteHost(
    route: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
) {
    when (route) {
        HomeRoutes.Search -> HomeSearchScreen(onBack = onBack)
        HomeRoutes.Strategy -> StrategyScreen(onBack = onBack)
        HomeRoutes.LearningReport -> LearningReportScreen(
            onBack = onBack,
            onOpenMembership = { onNavigate("/pay/membership") },
        )
        HomeRoutes.CheckInMall -> CheckInMallScreen(onBack = onBack)
        HomeRoutes.DubbingFeed -> DubbingFeedScreen(
            onBack = onBack,
            onOpenHotRank = { onNavigate(HomeRoutes.HotRankDetail) },
        )
        HomeRoutes.HotRankDetail -> HotRankDetailScreen(onBack = onBack)
        HomeRoutes.LifeService -> LifeServiceScreen(onBack = onBack)
        HomeRoutes.LiveCommerce -> LiveCommerceScreen(
            onBack = onBack,
            onJoin = { onNavigate(AppRoutePath.community) },
        )
        HomeRoutes.Club -> ClubScreen(
            onBack = onBack,
            onJoin = { onNavigate(AppRoutePath.community) },
        )
        HomeRoutes.UsedCar -> UsedCarListScreen(
            onBack = onBack,
            onItem = { order ->
                HomeSecondaryStore.selectUsedCar(order.id)
                onNavigate(HomeRoutes.UsedCarDetail)
            },
            onCreate = { onNavigate(HomeRoutes.UsedCarCreate) },
        )
        HomeRoutes.UsedCarDetail -> UsedCarDetailScreen(
            order = HomeSecondaryStore.findUsedCar(HomeSecondaryStore.selectedUsedCarId)
                ?: HomeSecondaryStore.usedCarOrders().first(),
            onBack = onBack,
        )
        HomeRoutes.UsedCarCreate -> UsedCarCreateScreen(onBack = onBack)
        HomeRoutes.Ledger -> LedgerListScreen(
            items = HomeSecondaryMock.ledger,
            onBack = onBack,
            onItem = { onNavigate(HomeRoutes.LedgerDetail) },
        )
        HomeRoutes.LedgerDetail -> LedgerDetailScreen(
            item = HomeSecondaryMock.ledger.firstOrNull(),
            onBack = onBack,
        )
        HomeRoutes.DataAnalytics -> AnalyticsListScreen(
            onBack = onBack,
            onItem = { onNavigate(HomeRoutes.DataAnalyticsDetail) },
        )
        HomeRoutes.DataAnalyticsDetail -> AnalyticsDetailScreen(
            record = HomeSecondaryMock.analyticsRecords.first(),
            onBack = onBack,
        )
        HomeRoutes.TodoPartner -> PartnerPendingScreen(onBack = onBack)
        HomeRoutes.TodoFollowUp -> FollowUpCustomersScreen(onBack = onBack)
        HomeRoutes.TodoAfterSales -> AfterSalesAppointmentsScreen(onBack = onBack)
        HomeRoutes.TodoOrderReview -> StoreReviewOrdersScreen(onBack = onBack)
        HomeRoutes.AfterSales -> AfterSalesListScreen(
            onBack = onBack,
            onItem = { row ->
                HomeSecondaryStore.selectAfterSales(row.id)
                onNavigate(HomeRoutes.AfterSalesDetail)
            },
            onCreate = { onNavigate(HomeRoutes.AfterSalesCreate) },
        )
        HomeRoutes.AfterSalesCreate -> AfterSalesCreateScreen(onBack = onBack)
        HomeRoutes.AfterSalesDetail -> AfterSalesServiceDetailScreen(
            row = HomeSecondaryStore.findAfterSales(HomeSecondaryStore.selectedAfterSalesId)
                ?: HomeSecondaryStore.afterSalesDetails().first(),
            onBack = onBack,
        )
        HomeRoutes.NewCarFollow -> NewCarFollowListScreen(
            onBack = onBack,
            onItem = { row ->
                HomeSecondaryStore.selectNewCarFollow(row.id)
                onNavigate(HomeRoutes.NewCarFollowDetail)
            },
            onCreate = { onNavigate(HomeRoutes.NewCarFollowCreate) },
        )
        HomeRoutes.NewCarFollowCreate -> NewCarFollowCreateScreen(onBack = onBack)
        HomeRoutes.NewCarFollowDetail -> NewCarFollowArchiveDetailScreen(
            row = HomeSecondaryStore.findNewCarFollow(HomeSecondaryStore.selectedNewCarFollowId)
                ?: HomeSecondaryStore.newCarFollows().first(),
            onBack = onBack,
        )
        else -> CrudDetailScreen("未识别路由", "route=$route", onBack)
    }
}

