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

internal data class HomeListRow(val title: String, val subtitle: String)

internal data class UsedCarOrderRow(
    val id: String,
    val kindLabel: String,
    val statusLabel: String,
    val submittedDate: String,
    val vehicleModel: String,
    val plateNo: String,
    val modelYear: Int,
    val mileageKm: Int,
    val amountLabel: String,
    val amount: Int,
    val customerName: String,
    val vin: String = "",
)

internal data class NewCarFollowRow(
    val id: String,
    val customerName: String,
    val phone: String,
    val vehicle: String,
    val stage: String,
    val intentBand: String,
    val nextFollow: String,
    val owner: String,
    val overdue: Boolean = false,
)

internal data class AnalyticsRecordRow(
    val code: String,
    val title: String,
    val subtitle: String,
    val status: String,
    val pv: Int,
    val uv: Int,
    val clicks: Int,
    val converts: Int,
    val roi: Double,
    val featured: Boolean = false,
    val anomaly: Boolean = false,
)

internal object HomeSecondaryMock {
    /** Prefer [HomeSecondaryStore] for mutable pipelines; kept for ledger/analytics. */
    val usedCarOrders: List<UsedCarOrderRow>
        get() = HomeSecondaryStore.usedCarOrders()
    val usedCars: List<HomeListRow>
        get() = usedCarOrders.map {
            HomeListRow(it.vehicleModel, "${it.amount / 10000.0}万 · ${it.mileageKm / 10000.0}万公里")
        }
    val ledger = listOf(
        LedgerTransaction(
            id = 1,
            type = "收入",
            category = "新车定金",
            amount = 5_000.0,
            date = "2026-09-24",
            note = "星越L 意向金",
        ),
        LedgerTransaction(
            id = 2,
            type = "支出",
            category = "售后配件",
            amount = 1_280.5,
            date = "2026-09-23",
            note = "工单 AS-441",
        ),
        LedgerTransaction(
            id = 3,
            type = "收入",
            category = "二手车过户费",
            amount = 12_600.0,
            date = "2026-09-22",
            note = null,
        ),
    )
    val analytics = listOf(
        HomeListRow("本周线索转化", "转化率 12.4% · 环比 +1.2pp"),
        HomeListRow("试驾到店", "到店 86 · 成交 11"),
    )
    /** Flutter SoT first page (Go seed_chart_v1 / SQL) — 10 of 48. */
    val analyticsTotal = 48
    val analyticsRecords = listOf(
        AnalyticsRecordRow("AN-0001", "双十一主会场漏斗", "获客 · App 大促峰值", "active", 12000, 5040, 1915, 230, 5.80, featured = true),
        AnalyticsRecordRow("AN-0002", "异常：投放点击虚高", "投放 · 合作方流量注水嫌疑", "paused", 13800, 7590, 5465, 82, 0.19, anomaly = true),
        AnalyticsRecordRow("AN-0003", "精选：小程序裂变", "转化 · 小程序分享链路", "active", 15600, 7488, 3370, 741, 6.64, featured = true),
        AnalyticsRecordRow("AN-0004", "零点击冷启动页", "获客 · H5 新落地页尚无互动", "draft", 17400, 5394, 0, 0, 0.0),
        AnalyticsRecordRow("AN-0005", "高客单线下门店", "营收 · 线下体验成交", "active", 19200, 4224, 2323, 813, 4.91, featured = true),
        AnalyticsRecordRow("AN-0006", "成本倒挂活动", "投放 · 补贴过重", "paused", 21000, 8400, 2772, 222, 0.24, anomaly = true),
        AnalyticsRecordRow("AN-0007", "留存召回短信", "留存 · 沉默用户召回", "active", 22800, 8208, 2298, 207, 4.23),
        AnalyticsRecordRow("AN-0008", "华北品牌搜索", "获客 · 品牌词 SEM", "active", 24600, 12300, 4920, 541, 3.30),
        AnalyticsRecordRow("AN-0009", "周末晚高峰转化 #1", "获客 · App 周报", "active", 5000, 1400, 252, 8, 2.80, featured = true),
        AnalyticsRecordRow("AN-0010", "新品首发预热 #2", "转化 · 小程序 周报", "paused", 5317, 1699, 408, 20, 2.95),
    )
    val partners = listOf(
        HomeListRow("王小明", "销售顾问 · 待确认加入"),
        HomeListRow("李华", "售后技师 · 待确认加入"),
        HomeListRow("赵倩", "网销 · 待确认加入"),
    )
    val followUps = listOf(
        HomeListRow("张先生 · 星越L", "意向跟进 · 今日回访"),
        HomeListRow("刘女士 · 帝豪", "报价中 · 明电联"),
    )
    val appointments = listOf(
        HomeListRow("陈先生 · 保养", "今日 14:00 · 工位 A2"),
        HomeListRow("周女士 · 钣喷", "今日 16:30 · 工位 B1"),
    )
    val orders = listOf(
        HomeListRow("订单 #NC-9021", "星瑞 · 待门店审核"),
        HomeListRow("订单 #NC-9018", "缤越 · 待门店审核"),
    )
    val afterSales: List<HomeListRow>
        get() = HomeSecondaryStore.afterSalesDetails().map {
            HomeListRow(it.title, "${it.kindLabel} · ${it.customerName}")
        }
    val afterSalesDetails: List<AfterSalesDetailRow>
        get() = HomeSecondaryStore.afterSalesDetails()
    val newCars: List<HomeListRow>
        get() = HomeSecondaryStore.newCarFollows().map {
            HomeListRow("客户 ${it.customerName}", "${it.vehicle} · ${it.stage}")
        }
    val newCarFollows: List<NewCarFollowRow>
        get() = HomeSecondaryStore.newCarFollows()
}

