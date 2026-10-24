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

@Composable
internal fun NewCarFollowListScreen(
    onBack: () -> Unit,
    onItem: (NewCarFollowRow) -> Unit,
    onCreate: () -> Unit,
) {
    // Flutter NewCarFollowListPage: profile header + intent tabs + cards + FAB
    val bg = Color(0xFFF5F6F8)
    val accent = Color(0xFF3B8CFF)
    val ink = Color(0xFF1A1A1A)
    val tabs = listOf("全部", "高意向", "中意向", "低意向", "逾期")
    var tab by remember { mutableStateOf("全部") }
    val all = run {
        HomeSecondaryStore.version
        HomeSecondaryStore.newCarFollows()
    }
    val filtered = when (tab) {
        "高意向" -> all.filter { it.intentBand == "高" }
        "中意向" -> all.filter { it.intentBand == "中" }
        "低意向" -> all.filter { it.intentBand == "低" }
        "逾期" -> all.filter { it.overdue }
        else -> all
    }
    val active = all.count { !it.overdue }
    val overdue = all.count { it.overdue }
    val high = all.count { it.intentBand == "高" }

    ReportMainTabRoot(isRoot = false)
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize()) {
            MineTopBar(title = "新车跟进", onBack = onBack, containerColor = Color.White)
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                item {
                    Column(
                        Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 20.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("销售顾问", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "顾问",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(accent)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("演示门店", color = DemoColors.TextSecondary, fontSize = 13.sp)
                            }
                            Box(
                                Modifier
                                    .width(56.dp)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color(0xFFE8EEF8)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("销", color = accent, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth()) {
                            listOf(
                                "$active" to "跟进中",
                                "$overdue" to "逾期",
                                "$high" to "高意向",
                                "0" to "战败",
                            ).forEach { (v, label) ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(v, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ink)
                                    Spacer(Modifier.height(4.dp))
                                    Text(label, fontSize = 12.sp, color = DemoColors.TextSecondary)
                                }
                            }
                        }
                    }
                }
                item {
                    Row(
                        Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        tabs.forEach { t ->
                            val sel = tab == t
                            Column(
                                Modifier
                                    .clickable { tab = t }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    t,
                                    fontSize = 15.sp,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (sel) ink else DemoColors.TextSecondary,
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier
                                        .width(28.dp)
                                        .height(3.dp)
                                        .background(if (sel) accent else Color.Transparent),
                                )
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("暂无跟进档案", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Text("点击下方按钮新建客户跟进", color = DemoColors.TextSecondary, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(filtered) { row ->
                        Column(
                            Modifier
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .clickable { onItem(row) }
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "客户",
                                    fontSize = 11.sp,
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0x1A3B8CFF))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(row.customerName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = ink)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${row.intentBand}意向",
                                    fontSize = 12.sp,
                                    color = when (row.intentBand) {
                                        "高" -> Color(0xFFE53935)
                                        "中" -> Color(0xFFFF9500)
                                        else -> DemoColors.TextSecondary
                                    },
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(row.phone, fontSize = 13.sp, color = DemoColors.TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Text("意向车型: ${row.vehicle}", fontSize = 13.sp, color = DemoColors.TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            Row {
                                Text("阶段 ${row.stage}", fontSize = 12.sp, color = DemoColors.TextSecondary)
                                Spacer(Modifier.width(12.dp))
                                Text("下次跟进 ${row.nextFollow}", fontSize = 12.sp, color = DemoColors.TextSecondary)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("负责人 ${row.owner}", fontSize = 12.sp, color = DemoColors.TextSecondary)
                        }
                    }
                }
            }
        }
        Button(
            onClick = onCreate,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent),
        ) {
            Text("新建跟进", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun UsedCarCreateScreen(onBack: () -> Unit) {
    // Flutter UsedCarCreatePage — 新建业务单
    val accent = Color(0xFF0B6E4F)
    val bg = Color(0xFFF3F5F8)
    val kinds = listOf("置换" to "trade_in", "专卖" to "consign", "收车" to "purchase")
    var kind by remember { mutableStateOf("置换") }
    var customer by remember { mutableStateOf("张先生 138****2101") }
    var model by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf("") }
    var mileage by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(bg)) {
        MineTopBar(title = "新建业务单", onBack = onBack, containerColor = Color.White)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("业务类型", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                kinds.forEach { (label, _) ->
                    val selected = kind == label
                    Text(
                        label,
                        color = if (selected) Color.White else Color(0xFF1C2430),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) accent else Color.White)
                            .border(0.5.dp, if (selected) accent else DemoColors.Divider, RoundedCornerShape(16.dp))
                            .clickable { kind = label }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Text("客户", fontWeight = FontWeight.SemiBold)
            Text(
                customer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(8.dp))
                    .clickable {
                        customer = if (customer.startsWith("张")) "李女士 139****8820" else "张先生 138****2101"
                    }
                    .padding(14.dp),
            )
            UsedCarField("车型名", model) { model = it }
            UsedCarField("车牌", plate) { plate = it }
            UsedCarField("VIN", vin) { vin = it }
            UsedCarField("里程(km)", mileage) { mileage = it }
            UsedCarField("年款", year) { year = it }
            UsedCarField("金额(元)", amount) { amount = it }
            Spacer(Modifier.height(8.dp))
            Text(
                "提交",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent)
                    .clickable {
                        val mileageInt = mileage.trim().toIntOrNull()
                        val yearInt = year.trim().toIntOrNull()
                        val amountInt = amount.trim().toIntOrNull()
                            ?: amount.trim().toDoubleOrNull()?.toInt()
                        val err = HomeSecondaryStore.validateUsedCarCreate(
                            customerName = customer,
                            vehicleModel = model.trim(),
                            plateNo = plate.trim(),
                            vin = vin.trim(),
                            mileageKm = mileageInt,
                            modelYear = yearInt,
                            amount = amountInt,
                        )
                        if (err != null) {
                            showPlatformToast(err)
                        } else {
                            HomeSecondaryStore.createUsedCar(
                                kindLabel = kind,
                                customerName = customer,
                                vehicleModel = model.trim(),
                                plateNo = plate.trim(),
                                vin = vin.trim(),
                                mileageKm = mileageInt!!,
                                modelYear = yearInt!!,
                                amount = amountInt!!,
                            )
                            showPlatformToast("提交成功")
                            onBack()
                        }
                    }
                    .padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
internal fun UsedCarField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
internal fun UsedCarDetailScreen(order: UsedCarOrderRow, onBack: () -> Unit) {
    // Flutter UsedCarDetailPage
    val bg = Color(0xFFF3F5F8)
    val ink = Color(0xFF1C2430)
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(bg)) {
        MineTopBar(title = "业务单详情", onBack = onBack, containerColor = Color.White)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(18.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        order.kindLabel,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0B6E4F))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Text(
                        order.statusLabel,
                        color = Color(0xFF0B6E4F),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0B6E4F).copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(order.vehicleModel, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${order.amountLabel} ¥${order.amount}",
                    color = Color(0xFF0B6E4F),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
            }
            UsedCarSection(
                "客户",
                listOf("姓名" to order.customerName, "手机" to "138****0000"),
            )
            UsedCarSection(
                "车辆",
                listOf(
                    "车型" to order.vehicleModel,
                    "车牌" to order.plateNo,
                    "VIN" to "L6T********DEMO",
                    "里程" to "${order.mileageKm} km",
                    "年款" to "${order.modelYear}",
                ),
            )
            UsedCarSection(
                "审核",
                listOf(
                    "状态" to order.statusLabel,
                    "提交时间" to order.submittedDate,
                ),
            )
        }
    }
}

@Composable
internal fun UsedCarSection(title: String, rows: List<Pair<String, String>>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(16.dp),
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(10.dp))
        rows.forEach { (k, v) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(k, color = DemoColors.TextSecondary, fontSize = 13.sp)
                Text(v, color = DemoColors.TextPrimary, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun UsedCarListScreen(
    onBack: () -> Unit,
    onItem: (UsedCarOrderRow) -> Unit,
    onCreate: () -> Unit,
) {
    // Flutter UsedCarListPage: green summary + status/kind chips + order cards
    val accent = Color(0xFF0B6E4F)
    val ink = Color(0xFF1C2430)
    val bg = Color(0xFFF3F5F8)
    val allOrders = run {
        HomeSecondaryStore.version
        HomeSecondaryStore.usedCarOrders()
    }
    val statusTabs = listOf("全部", "待审核", "已通过", "未通过")
    val kindTabs = listOf("全部类型", "置换", "专卖", "收车")
    var status by remember { mutableStateOf("全部") }
    var kind by remember { mutableStateOf("全部类型") }
    val filtered = allOrders.filter { row ->
        val statusOk = status == "全部" || row.statusLabel == status ||
            (status == "待审核" && row.statusLabel == "已提交")
        val kindOk = kind == "全部类型" || row.kindLabel == kind
        statusOk && kindOk
    }
    val submitted = allOrders.count { it.statusLabel == "已提交" }
    val pending = allOrders.count { it.statusLabel == "待审核" || it.statusLabel == "已提交" }
    val approved = allOrders.count { it.statusLabel == "已通过" }
    val rejected = allOrders.count { it.statusLabel == "未通过" }

    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(bg)) {
        // Flutter UsedCarListPage AppNavBar (56.dp) + add_circle_outline action.
        FlutterFeatureTopBar(
            title = "二手车",
            onBack = onBack,
            containerColor = Color.White,
            actions = {
                // Flutter Icons.add_circle_outline (ink, not green glyph).
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(onClick = onCreate),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        val r = size.minDimension / 2f - stroke.width
                        drawCircle(color = ink, radius = r, style = stroke)
                        val arm = r * 0.45f
                        drawLine(ink, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), stroke.width, StrokeCap.Round)
                        drawLine(ink, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), stroke.width, StrokeCap.Round)
                    }
                }
            },
        )
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0B6E4F), Color(0xFF149E6F))),
                        )
                        .padding(16.dp),
                ) {
                    Text("销售顾问", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "门店顾问 · 演示门店",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                    // Visual SoT: Flutter green card h≈414px; Spacer(20) matches (raw dart 14 is shorter on CMP fonts).
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf(
                            "已提交" to submitted,
                            "待审核" to pending,
                            "已通过" to approved,
                            "未通过" to rejected,
                        ).forEach { (label, value) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$value", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            item {
                // Flutter ChoiceChip/FilterChip = StadiumBorder; ~42.dp tall, row gap ~14.dp.
                // Flutter M3 ChoiceChip ≈ 8.dp corners; SoT blue h≈126px → 42.dp; selected wider via check+pad.
                val chipSelected = Color(0xFF0070F3)
                val chipShape = RoundedCornerShape(8.dp)
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp, bottom = 12.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        statusTabs.forEach { tab ->
                            val selected = status == tab
                            Row(
                                Modifier
                                    .padding(end = 6.dp)
                                    .height(42.dp)
                                    .clip(chipShape)
                                    .background(if (selected) chipSelected else Color.White)
                                    .border(
                                        width = if (selected) 0.dp else 1.dp,
                                        color = if (selected) Color.Transparent else Color(0xFF1C2430),
                                        shape = chipShape,
                                    )
                                    .clickable { status = tab }
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (selected) {
                                    Canvas(Modifier.size(14.dp)) {
                                        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                                        val w = size.width
                                        val h = size.height
                                        drawLine(
                                            Color.White,
                                            Offset(w * 0.12f, h * 0.52f),
                                            Offset(w * 0.38f, h * 0.78f),
                                            stroke.width,
                                            StrokeCap.Round,
                                        )
                                        drawLine(
                                            Color.White,
                                            Offset(w * 0.38f, h * 0.78f),
                                            Offset(w * 0.88f, h * 0.22f),
                                            stroke.width,
                                            StrokeCap.Round,
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    tab,
                                    color = if (selected) Color.White else ink,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        kindTabs.forEach { tab ->
                            val selected = kind == tab
                            Row(
                                Modifier
                                    .padding(end = 6.dp)
                                    .height(42.dp)
                                    .clip(chipShape)
                                    .background(if (selected) chipSelected else Color.White)
                                    .border(
                                        width = if (selected) 0.dp else 1.dp,
                                        color = if (selected) Color.Transparent else Color(0xFF1C2430),
                                        shape = chipShape,
                                    )
                                    .clickable { kind = tab }
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (selected) {
                                    Canvas(Modifier.size(14.dp)) {
                                        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                                        val w = size.width
                                        val h = size.height
                                        drawLine(
                                            Color.White,
                                            Offset(w * 0.12f, h * 0.52f),
                                            Offset(w * 0.38f, h * 0.78f),
                                            stroke.width,
                                            StrokeCap.Round,
                                        )
                                        drawLine(
                                            Color.White,
                                            Offset(w * 0.38f, h * 0.78f),
                                            Offset(w * 0.88f, h * 0.22f),
                                            stroke.width,
                                            StrokeCap.Round,
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    tab,
                                    color = if (selected) Color.White else ink,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("暂无业务单", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "点击右上角新建置换 / 专卖 / 收车单",
                            color = DemoColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            } else {
                items(filtered) { row ->
                    Column(
                        Modifier
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .clickable { onItem(row) }
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                row.kindLabel,
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x140B6E4F))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                row.statusLabel,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF0F2F5))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            Text(row.submittedDate, fontSize = 12.sp, color = DemoColors.TextSecondary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            row.vehicleModel,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            lineHeight = 22.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${row.plateNo} · ${row.modelYear}款 · ${row.mileageKm}km",
                            fontSize = 13.sp,
                            color = DemoColors.TextSecondary,
                            lineHeight = 18.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(row.amountLabel, fontSize = 12.sp, color = DemoColors.TextSecondary, lineHeight = 16.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "¥${row.amount}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = ink,
                                lineHeight = 24.sp,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(row.customerName, fontSize = 13.sp, color = DemoColors.TextSecondary, lineHeight = 18.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AfterSalesCreateScreen(onBack: () -> Unit) {
    // Flutter AfterSalesCreatePage
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var mileage by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("2026-09-25") }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F8))) {
        MineTopBar(title = "创建售后", onBack = onBack, containerColor = Color.White)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UsedCarField("客户姓名", name) { name = it; if (title.isBlank()) title = "$it 售后服务" }
            UsedCarField("手机号", phone) { phone = it }
            UsedCarField("工单标题", title) { title = it }
            UsedCarField("车牌", plate) { plate = it }
            UsedCarField("里程(km)", mileage) { mileage = it }
            UsedCarField("预约日", date) { date = it }
            UsedCarField("问题描述", content) { content = it }
            Spacer(Modifier.height(8.dp))
            Text(
                "提交",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DemoColors.Accent)
                    .clickable {
                        val err = HomeSecondaryStore.validateAfterSalesCreate(
                            name = name.trim(),
                            phone = phone.trim(),
                            title = title.trim(),
                            plate = plate.trim(),
                            content = content.trim(),
                        )
                        if (err != null) {
                            showPlatformToast(err)
                        } else {
                            HomeSecondaryStore.createAfterSales(
                                name = name.trim(),
                                phone = phone.trim(),
                                title = title.trim().ifBlank { "${name.trim()} 售后服务" },
                                plate = plate.trim(),
                                mileageKm = mileage.trim().toIntOrNull(),
                                date = date.trim(),
                                content = content.trim(),
                            )
                            showPlatformToast("已创建售后工单")
                            onBack()
                        }
                    }
                    .padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
internal fun AfterSalesDetailScreen(row: HomeListRow, onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F8))) {
        MineTopBar(title = "售后详情", onBack = onBack, containerColor = Color.White)
        Column(Modifier.padding(16.dp)) {
            UsedCarSection(
                "工单",
                listOf(
                    "编号" to row.title,
                    "内容" to row.subtitle,
                    "状态" to "进行中",
                    "预约日" to "2026-09-25",
                ),
            )
        }
    }
}

@Composable
internal fun NewCarFollowCreateScreen(onBack: () -> Unit) {
    // Flutter NewCarFollowCreatePage
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("高") }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F6F8))) {
        MineTopBar(title = "新建跟进", onBack = onBack, containerColor = Color.White)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UsedCarField("客户姓名", name) { name = it }
            UsedCarField("手机号", phone) { phone = it }
            UsedCarField("意向车型", vehicle) { vehicle = it }
            Text("意向等级", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("高", "中", "低").forEach { label ->
                    val selected = level == label
                    Text(
                        label,
                        color = if (selected) Color.White else DemoColors.TextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) DemoColors.Accent else Color.White)
                            .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(16.dp))
                            .clickable { level = label }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "提交",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DemoColors.Accent)
                    .clickable {
                        val err = HomeSecondaryStore.validateNewCarFollowCreate(
                            name = name.trim(),
                            phone = phone.trim(),
                        )
                        if (err != null) {
                            showPlatformToast(err)
                        } else {
                            HomeSecondaryStore.createNewCarFollow(
                                name = name.trim(),
                                phone = phone.trim(),
                                vehicle = vehicle.trim(),
                                intentBand = level,
                            )
                            showPlatformToast("已保存跟进")
                            onBack()
                        }
                    }
                    .padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
internal fun NewCarFollowDetailScreen(row: NewCarFollowRow, onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F6F8))) {
        MineTopBar(title = "跟进详情", onBack = onBack, containerColor = Color.White)
        Column(Modifier.padding(16.dp)) {
            UsedCarSection(
                "客户",
                listOf(
                    "姓名" to row.customerName,
                    "手机" to row.phone,
                    "意向车型" to row.vehicle,
                    "阶段" to row.stage,
                    "意向" to row.intentBand,
                    "下次跟进" to row.nextFollow,
                    "顾问" to row.owner,
                ),
            )
        }
    }
}

