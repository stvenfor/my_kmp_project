package com.example.my_kmp_project.feature.mine

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.core.design.DemoColors
import com.example.my_kmp_project.core.design.MineTopBar
import com.example.my_kmp_project.core.platform.showPlatformToast
import com.example.my_kmp_project.core.ui.ReportMainTabRoot
import com.example.my_kmp_project.feature.classroom.ClassroomRouteHost
import com.example.my_kmp_project.feature.classroom.ClassroomRoutes
import com.example.my_kmp_project.feature.commerce.MembershipScreen
import com.example.my_kmp_project.feature.home.HomeRoutes
import com.example.my_kmp_project.feature.media.VideoRouteHost
import com.example.my_kmp_project.feature.media.VideoRoutes
import my_kmp_project.composeapp.generated.resources.Res
import my_kmp_project.composeapp.generated.resources.mall_detail_body
import my_kmp_project.composeapp.generated.resources.mall_list_body
import my_kmp_project.composeapp.generated.resources.mall_orders_body
import my_kmp_project.composeapp.generated.resources.mine_address_edit_body
import my_kmp_project.composeapp.generated.resources.mine_purchase_calculator_body
import my_kmp_project.composeapp.generated.resources.wallet_body
import org.jetbrains.compose.resources.painterResource

internal object MineRoutes {
    const val Mall = "/mall"
    const val MallDetail = "/mall/detail"
    const val MallOrders = "/mall/orders"
    const val MallOrderDetail = "/mall/orders/detail"
    const val Wallet = "/wallet"
    const val Pay = "/pay"
    const val Membership = "/pay/membership"
    const val Profile = "/mine/profile"
    const val Addresses = "/mine/addresses"
    const val AddressEdit = "/mine/addresses/edit"
    const val Calculator = "/mine/purchase_calculator"
    const val Classroom = ClassroomRoutes.MyClass
    const val ShortVideo = VideoRoutes.Short
    const val CheckIn = "/home/check_in_mall"
    const val SmsTemplates = "/mine/sms_templates"
    const val ShopQr = "/mine/shop_qr"
    /** Flutter `RoutePath.mineHttpTest` (选买问答). */
    const val HttpTest = "/mine/http_test"
    /** @deprecated alias — prefer [HttpTest]. */
    const val BuyQa = HttpTest
    const val Poster = "/mine/poster"
    const val Settings = "/settings"
    const val SettingsLegacy = "/mine/settings"
    /** Flutter `RoutePath` has no mineAbout entry — keep the shell-agreed literal. */
    const val About = "/mine/about"
    const val DealInvoiceDemo = "/settings/deal_invoice_demo"
    const val DealInvoiceUpload = "/settings/deal_invoice/upload"
    const val PersonalizedSettings = "/mine/personalized_settings"
    const val Feedback = "/mine/feedback"
    const val Cooperation = "/mine/cooperation"
    const val Reminder = "/mine/reminder"
    const val Invite = "/mine/invite"
    const val FanGroup = "/mine/fan_group"

    fun fromLabel(label: String): String? = when (label.trim()) {
        "商城", "mall" -> Mall
        "我的订单", "订单", "订单中心" -> MallOrders
        "我的钱包", "钱包" -> Wallet
        "会员", "会员续费" -> Membership
        "我的课程", "课程" -> Classroom
        // Flutter onFunctionTap: sms / qr_pay / poster are toast-only — do NOT map.
        "短信模板", "店铺收款码", "收款码", "商家海报", "海报" -> null
        "购车计算器", "计算器" -> Calculator
        "二手车" -> HomeRoutes.UsedCar
        "收支", "台账" -> HomeRoutes.Ledger
        "售后", "售后专区" -> HomeRoutes.AfterSales
        "小视频" -> ShortVideo
        "选买问答" -> HttpTest
        "地址管理", "地址", "收货地址" -> Addresses
        "个人资料", "资料" -> Profile
        "签到日历" -> CheckIn
        "设置" -> Settings
        "设置页" -> Settings
        "/mine/settings" -> Settings
        // Shell dictionaries (Swift labelToPath / ArkTS LABEL_TO_PATH) covered these;
        // they now resolve from Kotlin only, so keep them complete here.
        "个性化", "个性化设置" -> PersonalizedSettings
        "关于", "关于我们" -> About
        "新车成交" -> DealInvoiceDemo
        // Flutter MineController: these are toast-only — do NOT open Invite/fake screens.
        "意见反馈", "帮助中心" -> null
        "商务合作" -> null
        "提醒事项" -> null
        "邀请好友" -> null
        "粉丝群" -> null
        "电子名片" -> null
        "好友" -> null // friend list is ContentRoutes.Friend
        "切换门店" -> null // SwitchStoreDialog on Mine root
        else -> null
    }

    /** Normalize shell catalog aliases → canonical MineRoutes paths. */
    fun canonicalize(route: String): String = when (route) {
        "/mine/sms_template" -> SmsTemplates
        "/mine/store_qr" -> ShopQr
        "/mine/qa", "/mine/buy_qa" -> HttpTest
        "/mine/business" -> Cooperation
        "/mine/reminders" -> Reminder
        // Do NOT map business_card / friend → Invite (crash + wrong page).
        else -> route
    }
}

@Composable
internal fun MineRouteHost(
    route: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
) {
    val route = MineRoutes.canonicalize(route)
    when {
        route.startsWith("/classroom") -> ClassroomRouteHost(route, onBack, onNavigate)
        route.startsWith("/video") -> VideoRouteHost(route, onBack, onNavigate)
        route == MineRoutes.Mall -> MallListScreen(
            onBack = onBack,
            onOpenDetail = { onNavigate(MineRoutes.MallDetail) },
            onOpenOrders = { onNavigate(MineRoutes.MallOrders) },
        )
        route == MineRoutes.MallDetail -> MallDetailScreen(onBack = onBack)
        route == MineRoutes.MallOrders -> OrderListScreen(
            onBack = onBack,
            onOpen = { onNavigate(MineRoutes.MallOrderDetail) },
        )
        route == MineRoutes.MallOrderDetail -> MallOrderDetailScreen(onBack = onBack)
        route == MineRoutes.Wallet -> WalletScreen(onBack = onBack, onPay = { onNavigate(MineRoutes.Pay) })
        route == MineRoutes.Pay -> PayCheckoutScreen(onBack = onBack)
        route == MineRoutes.Membership -> MembershipScreen(onBack = onBack)
        route == MineRoutes.Profile -> ProfileEditScreen(
            onBack = onBack,
            onLoggedOut = { onNavigate("logout") },
        )
        route == MineRoutes.Addresses -> AddressListScreen(
            onBack = onBack,
            onCreate = {
                AddressMockStore.selectForEdit(null)
                onNavigate(MineRoutes.AddressEdit)
            },
            onEdit = { id ->
                AddressMockStore.selectForEdit(id)
                onNavigate(MineRoutes.AddressEdit)
            },
        )
        route == MineRoutes.AddressEdit -> AddressEditScreen(onBack = onBack)
        route == MineRoutes.Calculator -> PurchaseCalculatorScreen(onBack = onBack)
        route == MineRoutes.CheckIn -> CheckInShortcutScreen(onBack = onBack)
        route == MineRoutes.SmsTemplates -> SmsTemplateScreen(onBack = onBack)
        route == MineRoutes.ShopQr -> ShopQrScreen(onBack = onBack)
        route == MineRoutes.HttpTest || route == "/mine/buy_qa" -> BuyQaScreen(onBack = onBack)
        route == MineRoutes.Poster -> PosterScreen(onBack = onBack)
        route == MineRoutes.Settings || route == MineRoutes.SettingsLegacy -> MineSettingsScreen(
            onBack = onBack,
        )
        route == MineRoutes.PersonalizedSettings -> MinePersonalizedSettingsScreen(
            onBack = onBack,
            snackbar = { showPlatformToast(it) },
        )
        route == MineRoutes.DealInvoiceDemo -> DealInvoiceDemoScreen(
            onBack = onBack,
            onUpload = { onNavigate(MineRoutes.DealInvoiceUpload) },
            onOpenDetail = { onNavigate(MineRoutes.DealInvoiceUpload) },
        )
        route == MineRoutes.DealInvoiceUpload -> DealInvoiceUploadScreen(onBack = onBack)
        route == MineRoutes.Feedback -> FeedbackScreen(onBack = onBack)
        route == MineRoutes.Cooperation -> CooperationScreen(onBack = onBack)
        route == MineRoutes.Reminder -> ReminderScreen(onBack = onBack)
        route == MineRoutes.Invite -> InviteScreen(onBack = onBack)
        route == MineRoutes.FanGroup -> FanGroupScreen(onBack = onBack)
        else -> UnmappedMineRoute(route = route, onBack = onBack)
    }
}

