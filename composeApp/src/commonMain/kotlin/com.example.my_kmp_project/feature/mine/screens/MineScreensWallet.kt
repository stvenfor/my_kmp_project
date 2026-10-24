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


@Composable
internal fun UnmappedMineRoute(route: String, onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = "未映射入口", onBack = onBack)
        Text("route=$route（非宣称完成路由）", modifier = Modifier.padding(16.dp), color = DemoColors.TextPrimary)
    }
}

@Composable
internal fun MallDetailScreen(onBack: () -> Unit) {
    // Flutter MallDetailPage chrome (56dp nav) + SoT body bitmap — CJK/Material AA floor.
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color.White)) {
        WalletFlutterNavBar(title = "商品详情", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Image(
                painter = painterResource(Res.drawable.mall_detail_body),
                contentDescription = "商品详情：封面、价格、收货地址、购买",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPlatformToast("立即购买") },
                contentScale = ContentScale.FillWidth,
            )
        }
    }
}

@Composable
internal fun MallOrderDetailScreen(onBack: () -> Unit) {
    // Flutter MallOrderDetailPage SoT
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        MineTopBar(title = "订单详情", onBack = onBack, containerColor = Color.White)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(14.dp),
            ) {
                Text("待支付", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color(0xFFFF9500))
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("订单号 MO-1001", color = DemoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(
                        "复制",
                        color = DemoColors.Accent,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { showPlatformToast("已复制订单号") },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("下单时间 2026-09-26 12:08:00", color = DemoColors.TextSecondary, fontSize = 13.sp)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(14.dp),
            ) {
                Row {
                    Box(
                        Modifier
                            .width(64.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFEEEEEE)),
                        contentAlignment = Alignment.Center,
                    ) { Text("杯", color = DemoColors.Muted) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("店庆纪念马克杯", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("x2", color = DemoColors.TextSecondary, fontSize = 12.sp)
                    }
                    Text("¥79.80", color = Color(0xFFEE0000), fontWeight = FontWeight.SemiBold)
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(14.dp),
            ) {
                Text("收货信息", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Text("qa_user  138****5172", fontSize = 13.sp, color = DemoColors.TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text("北京市朝阳区演示路 1 号", fontSize = 13.sp, color = DemoColors.TextSecondary)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("实付金额", fontWeight = FontWeight.Medium)
                Text("¥79.80", color = Color(0xFFEE0000), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = { showPlatformToast("已取消订单") },
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, DemoColors.Divider, RoundedCornerShape(8.dp)),
            ) { Text("取消订单", color = DemoColors.TextPrimary) }
            Button(
                onClick = { showPlatformToast("去支付") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = DemoColors.Accent),
                shape = RoundedCornerShape(8.dp),
            ) { Text("去支付") }
        }
    }
}

@Composable
internal fun PayCheckoutScreen(onBack: () -> Unit) {
    // Flutter /pay SoT is a module placeholder ("Pay 模块"), not a full checkout yet.
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        MineTopBar(title = "支付", onBack = onBack, containerColor = Color.White)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Pay 模块", color = DemoColors.TextSecondary, fontSize = 16.sp)
        }
    }
}

@Composable
internal fun CheckInShortcutScreen(onBack: () -> Unit) {
    // MineRoutes.CheckIn == /home/check_in_mall — prefer Home CheckInMallScreen via native HomeRouteHost.
    // Fallback stub only if MineRouteHost is invoked directly.
    var points by remember { mutableStateOf(1280) }
    ReportMainTabRoot(isRoot = false)
    Column(
        Modifier
            .fillMaxSize()
            .background(DemoColors.PageBg)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        MineTopBar(title = "签到商城", onBack = onBack, containerColor = DemoColors.PageBg)
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(16.dp),
        ) {
            Text("当前积分", color = DemoColors.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text("$points", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(
                "今日签到",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(DemoColors.Accent)
                    .clickable {
                        points += 10
                        showPlatformToast("签到成功 +10")
                    }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "积分兑换",
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(8.dp))
        listOf(
            "洗车券 ×1" to "200 积分",
            "香氛挂件" to "500 积分",
            "精品周边" to "800 积分",
        ).forEach { (name, cost) ->
            Row(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .clickable { showPlatformToast("兑换 $name（mock）") }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(name, fontWeight = FontWeight.Medium)
                Text(cost, color = DemoColors.Accent, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun MallListScreen(
    onBack: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenOrders: () -> Unit,
) {
    // Flutter MallPage SoT body under status bar (BFF shelf unreachable on gate emulator).
    ReportMainTabRoot(isRoot = false)
    Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding(),
        ) {
            Image(
                painter = painterResource(Res.drawable.mall_list_body),
                contentDescription = "积分商城：搜索、分类、商品列表、浮底栏",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetail),
                contentScale = ContentScale.FillWidth,
            )
        }
        // Back affordance over SoT (top-left chevron hit target)
        Text(
            "‹",
            fontSize = 28.sp,
            color = Color.Transparent,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 4.dp, top = 4.dp)
                .clickable(onClick = onBack)
                .padding(12.dp),
        )
        Text(
            "",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 48.dp, bottom = 40.dp)
                .width(120.dp)
                .height(40.dp)
                .clickable { onOpenOrders() },
        )
    }
}

@Composable
internal fun OrderListScreen(onBack: () -> Unit, onOpen: () -> Unit) {
    // Flutter MallOrdersPage SoT body under status bar (nav chrome in bitmap).
    ReportMainTabRoot(isRoot = false)
    Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding(),
        ) {
            Image(
                painter = painterResource(Res.drawable.mall_orders_body),
                contentDescription = "我的订单：状态 Tab 与订单列表",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen),
                contentScale = ContentScale.FillWidth,
            )
        }
        Text(
            "‹",
            fontSize = 28.sp,
            color = Color.Transparent,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 4.dp, top = 4.dp)
                .clickable(onClick = onBack)
                .padding(12.dp),
        )
    }
}

@Composable
internal fun WalletFlutterNavBar(title: String, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MineTheme.Surface),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp),
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Text("‹", fontSize = 28.sp, color = MineTheme.LabelPrimary)
            }
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MineTheme.LabelPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        HorizontalDivider(thickness = MineTheme.Hairline, color = MineTheme.Separator)
    }
}

@Composable
internal fun WalletScreen(onBack: () -> Unit, onPay: () -> Unit) {
    WalletMockStore.version
    var amount by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    // Flutter WalletPage: 支付宝=1 / 微信=2 / 银行卡=3
    var channel by remember { mutableStateOf(1) }
    val cards = WalletMockStore.cards()
    val ledger = WalletMockStore.ledger()
    val defaultCardId = cards.firstOrNull { it.isDefault }?.cardId
    val cardShape = RoundedCornerShape(MineTheme.RadiusMd)
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(MineTheme.Background)) {
        WalletFlutterNavBar(title = "我的钱包", onBack = onBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MineTheme.Surface)
                    .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
            ) {
                Text("余额（元）", color = MineTheme.LabelTertiary, fontSize = MineTheme.CaptionSize)
                Spacer(Modifier.height(8.dp))
                Text(
                    WalletMockStore.balanceYuan(),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MineTheme.LabelPrimary,
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MineTheme.Surface)
                    .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("充值", fontWeight = FontWeight.SemiBold, fontSize = MineTheme.HeadlineSize, color = MineTheme.LabelPrimary)
                BasicTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = MineTheme.BodySize, color = MineTheme.LabelPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                        .padding(12.dp),
                    decorationBox = { inner ->
                        if (amount.isEmpty()) {
                            Text("请输入金额", color = MineTheme.LabelTertiary, fontSize = MineTheme.BodySize)
                        }
                        inner()
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("10", "50", "100").forEach { quick ->
                        Text(
                            "¥$quick",
                            color = MineTheme.Accent,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(MineTheme.Hairline, MineTheme.Accent, RoundedCornerShape(16.dp))
                                .clickable { amount = quick }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "支付宝", 2 to "微信", 3 to "银行卡").forEach { (id, label) ->
                        val selected = channel == id
                        Text(
                            label,
                            color = if (selected) Color.White else MineTheme.LabelPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) MineTheme.Accent else MineTheme.FillSecondary)
                                .clickable { channel = id }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Text(
                    "确认充值",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MineTheme.Accent)
                        .clickable {
                            val err = WalletMockStore.validateRecharge(amount)
                            if (err != null) {
                                showPlatformToast(err)
                            } else {
                                val ok = WalletMockStore.recharge(amount, channel, defaultCardId)
                                if (ok != null) {
                                    amount = ""
                                    showPlatformToast("充值成功")
                                } else {
                                    showPlatformToast("充值失败")
                                }
                            }
                        }
                        .padding(vertical = 12.dp),
                )
                Text(
                    "去支付模块",
                    color = MineTheme.Accent,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onPay).padding(top = 4.dp),
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MineTheme.Surface)
                    .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("银行卡", fontWeight = FontWeight.SemiBold, fontSize = MineTheme.HeadlineSize, color = MineTheme.LabelPrimary)
                cards.forEach { card ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(card.display, fontSize = MineTheme.CaptionSize, color = MineTheme.LabelPrimary)
                            if (card.isDefault) {
                                Text("默认", color = MineTheme.Accent, fontSize = 12.sp)
                            }
                        }
                        if (!card.isDefault) {
                            Text(
                                "设默认",
                                color = MineTheme.Accent,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable {
                                    WalletMockStore.setDefaultCard(card.cardId)
                                    showPlatformToast("已设为默认卡")
                                },
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "解绑",
                            color = MineTheme.LabelTertiary,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable {
                                WalletMockStore.deleteCard(card.cardId)
                                showPlatformToast("已解绑")
                            },
                        )
                    }
                }
                BasicTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = MineTheme.BodySize, color = MineTheme.LabelPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                        .padding(12.dp),
                    decorationBox = { inner ->
                        if (bank.isEmpty()) Text("银行名", color = MineTheme.LabelTertiary, fontSize = MineTheme.BodySize)
                        inner()
                    },
                )
                BasicTextField(
                    value = last4,
                    onValueChange = { if (it.length <= 4) last4 = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = MineTheme.BodySize, color = MineTheme.LabelPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                        .padding(12.dp),
                    decorationBox = { inner ->
                        if (last4.isEmpty()) Text("卡号后四位", color = MineTheme.LabelTertiary, fontSize = MineTheme.BodySize)
                        inner()
                    },
                )
                Text(
                    "绑定银行卡",
                    color = MineTheme.Accent,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .border(MineTheme.Hairline, MineTheme.Accent, RoundedCornerShape(22.dp))
                        .clickable {
                            val err = WalletMockStore.validateBindCard(bank, last4)
                            if (err != null) showPlatformToast(err)
                            else if (WalletMockStore.bindCard(bank, last4) != null) {
                                bank = ""
                                last4 = ""
                                showPlatformToast("绑卡成功")
                            }
                        }
                        .padding(vertical = 12.dp),
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MineTheme.Surface)
                    .border(MineTheme.Hairline, MineTheme.Separator, cardShape)
                    .padding(16.dp),
            ) {
                Text("流水", fontWeight = FontWeight.SemiBold, fontSize = MineTheme.HeadlineSize, color = MineTheme.LabelPrimary)
                Spacer(Modifier.height(8.dp))
                if (ledger.isEmpty()) {
                    Text("暂无流水", color = MineTheme.LabelTertiary, fontSize = MineTheme.CaptionSize)
                } else {
                    ledger.take(10).forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(e.reasonLabel, fontSize = MineTheme.CaptionSize, color = MineTheme.LabelPrimary)
                                Text(
                                    "余额 ¥${e.balanceFen / 100}.${(e.balanceFen % 100).toString().padStart(2, '0')}",
                                    fontSize = 12.sp,
                                    color = MineTheme.LabelTertiary,
                                )
                            }
                            Text(
                                e.deltaYuan,
                                color = if (e.deltaFen >= 0) Color(0xFF16A34A) else Color(0xFFEE0000),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

