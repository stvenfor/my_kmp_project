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
internal fun AfterSalesListScreen(
    onBack: () -> Unit,
    onItem: (AfterSalesDetailRow) -> Unit,
    onCreate: () -> Unit,
) {
    // Logic-first: advisor demo canCreate=true (Flutter can_create for store staff).
    val canCreate = HomeSecondaryStore.afterSalesCanCreate
    val records = run {
        HomeSecondaryStore.version
        HomeSecondaryStore.afterSalesDetails()
    }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F8))) {
        MineTopBar(
            title = "售后专区",
            onBack = onBack,
            containerColor = Color.White,
            actions = {
                if (canCreate) {
                    TextButton(onClick = onCreate) {
                        Text("新建", color = Color(0xFFD97706))
                    }
                }
            },
        )
        Column(
            Modifier
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFB45309), Color(0xFFD97706)),
                    ),
                )
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MineIcons.Build,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        if (canCreate) "维修保养档案" else "我的服务记录",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (canCreate) "当前店服务记录与预约跟进" else "查看与您相关的服务记录",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "${records.size}",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("记录", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
        Text(
            if (canCreate) "维修保养记录" else "我的服务记录",
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = Color(0xFF1C2430),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        )
        if (records.isEmpty()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFECECEC)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MineIcons.Build,
                            contentDescription = null,
                            tint = Color(0xFFB0B0B0),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "暂无记录",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color(0xFF6B7280),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "完成售后服务后，在这里沉淀维修保养档案",
                        fontSize = 13.sp,
                        color = Color(0xFF6B7280),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(records, key = { it.id }) { row ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .clickable { onItem(row) }
                            .padding(14.dp),
                    ) {
                        Text(row.title, fontWeight = FontWeight.SemiBold, color = DemoColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${row.kindLabel} · ${row.customerName} · ${row.serviceDate}",
                            fontSize = 13.sp,
                            color = DemoColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PartnerPendingScreen(onBack: () -> Unit) {
    val pending = run {
        HomeTodoStore.version
        HomeTodoStore.pendingApplications()
    }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = "新伙伴待确认", onBack = onBack, containerColor = DemoColors.PageBg)
        Text(
            if (pending.isEmpty()) "暂无待审申请" else "${pending.size} 位新成员",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = DemoColors.TextSecondary,
            fontSize = 13.sp,
        )
        if (pending.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("有人申请入店后会显示在这里", color = DemoColors.TextSecondary, fontSize = 14.sp)
            }
        } else {
            pending.forEach { app ->
                Column(
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(14.dp),
                ) {
                    Text(
                        "${app.displayName} · ${app.roleLabel}",
                        fontWeight = FontWeight.Medium,
                        color = DemoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "申请于 ${app.createdAtLabel}",
                        fontSize = 13.sp,
                        color = DemoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "拒绝",
                            color = DemoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (HomeTodoStore.rejectJoin(app.applicationId)) {
                                        showPlatformToast("已拒绝 ${app.displayName}")
                                    }
                                }
                                .padding(vertical = 10.dp),
                        )
                        Text(
                            "确认入店",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(DemoColors.Accent)
                                .clickable {
                                    if (HomeTodoStore.approveJoin(app.applicationId)) {
                                        showPlatformToast("已确认 ${app.displayName}")
                                    }
                                }
                                .padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FollowUpCustomersScreen(onBack: () -> Unit) {
    TodoListScreen(
        title = "待跟进客户",
        subtitle = "今日 5 位意向",
        rows = listOf(
            Triple("陈先生", "意向凯美瑞 · 未回访 2 天", "紧急"),
            Triple("周女士", "询价汉兰达 · 今早留言", null),
        ),
        onBack = onBack,
    )
}

@Composable
internal fun AfterSalesAppointmentsScreen(onBack: () -> Unit) {
    TodoListScreen(
        title = "售后预约",
        subtitle = "今日工位",
        rows = listOf(
            Triple("10:30 · 保养", "京 A·88888 · 技师小刘", null),
            Triple("14:00 · 钣喷", "京 B·66666 · 技师老王", null),
        ),
        onBack = onBack,
    )
}

@Composable
internal fun StoreReviewOrdersScreen(onBack: () -> Unit) {
    TodoListScreen(
        title = "订单待审核",
        subtitle = "门店订单",
        rows = listOf(
            Triple("订单 #90821", "定金 ¥5000 · 待店长审", "待审"),
        ),
        onBack = onBack,
    )
}

@Composable
internal fun TodoListScreen(
    title: String,
    subtitle: String,
    rows: List<Triple<String, String, String?>>,
    onBack: () -> Unit,
) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = title, onBack = onBack, containerColor = DemoColors.PageBg)
        Text(
            subtitle,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = DemoColors.TextSecondary,
            fontSize = 13.sp,
        )
        rows.forEach { row ->
            Row(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(row.first, fontWeight = FontWeight.Medium, color = DemoColors.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(row.second, fontSize = 13.sp, color = DemoColors.TextSecondary)
                }
                row.third?.let { badge ->
                    Text(
                        badge,
                        fontSize = 11.sp,
                        color = DemoColors.Accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DemoColors.Accent.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TodoForbiddenScreen(title: String, onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = title, onBack = onBack, containerColor = DemoColors.PageBg)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .padding(horizontal = 28.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(horizontal = 22.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .width(64.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(DemoColors.Accent.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🔒", fontSize = 26.sp)
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "暂无查看权限",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = DemoColors.TextPrimary,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "该待办仅门店管理员可查看。\n如需处理，请联系店管开通权限，或切换有权限的账号。",
                    fontSize = 13.sp,
                    color = DemoColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    "返回",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DemoColors.Accent)
                        .clickable(onClick = onBack)
                        .padding(vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
internal fun TodoEmpty(title: String, subtitle: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontWeight = FontWeight.SemiBold, color = DemoColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, fontSize = 13.sp, color = DemoColors.TextSecondary)
        }
    }
}

@Composable
internal fun TodoCard(
    avatarLabel: String,
    title: String,
    subtitle: String,
    badge: String? = null,
    badgeColor: Color = DemoColors.Accent,
    avatarTint: Color = DemoColors.Accent.copy(alpha = 0.12f),
    avatarFg: Color = DemoColors.Accent,
    footer: (@Composable () -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(44.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(avatarTint),
                contentAlignment = Alignment.Center,
            ) {
                Text(avatarLabel.take(1), color = avatarFg, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 13.sp, color = DemoColors.TextSecondary)
            }
            if (badge != null) {
                Text(
                    badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        if (footer != null) {
            Spacer(Modifier.height(12.dp))
            footer()
        }
    }
}

@Composable
internal fun CrudListScreen(
    title: String,
    items: List<HomeListRow>,
    onBack: () -> Unit,
    onItem: ((HomeListRow) -> Unit)? = null,
    onCreate: (() -> Unit)? = null,
) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(
            title = title,
            onBack = onBack,
            containerColor = DemoColors.PageBg,
            actions = {
                if (onCreate != null) {
                    TextButton(onClick = onCreate) {
                        Text("新建", color = DemoColors.Accent)
                    }
                }
            },
        )
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无数据", color = DemoColors.TextSecondary)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                items(items) { row ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DemoColors.Background)
                            .clickable { onItem?.invoke(row) }
                            .padding(14.dp)
                            .padding(bottom = 10.dp),
                    ) {
                        Text(row.title, fontWeight = FontWeight.Medium, color = DemoColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(row.subtitle, color = DemoColors.TextSecondary, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
internal fun CrudDetailScreen(title: String, body: Any, onBack: () -> Unit) {
    val text = when (body) {
        is HomeListRow -> "${body.title}\n${body.subtitle}"
        else -> body.toString()
    }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = title, onBack = onBack, containerColor = DemoColors.PageBg)
        Text(
            text,
            modifier = Modifier.padding(16.dp),
            color = DemoColors.TextPrimary,
            lineHeight = 22.sp,
        )
    }
}

@Composable
internal fun CrudCreateScreen(title: String, onBack: () -> Unit, onSubmit: () -> Unit) {
    var field by remember { mutableStateOf("") }
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = title, onBack = onBack, containerColor = DemoColors.PageBg)
        Column(Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = field,
                onValueChange = { field = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("标题") },
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (field.isBlank()) {
                        showPlatformToast("请填写标题")
                    } else {
                        onSubmit()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = DemoColors.Primary),
            ) { Text("提交") }
        }
    }
}
