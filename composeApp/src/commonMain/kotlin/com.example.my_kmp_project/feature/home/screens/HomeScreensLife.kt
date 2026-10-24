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
internal fun LifeServiceScreen(onBack: () -> Unit) {
    // Flutter: HomeFeatureContentPage(title: 生活服务, child: HomeVideoTabContent)
    data class LifeShortcut(val label: String, val icon: String, val tint: Color)
    data class LifeDaily(val title: String, val tag: String, val avatar: String)
    data class LifeCourse(
        val title: String,
        val author: String,
        val cover: String,
        val isLive: Boolean,
        val isMember: Boolean,
    )
    val shortcuts = listOf(
        LifeShortcut("会员专享", "▶", Color(0xFF0070F3)),
        LifeShortcut("配音专栏", "▤", Color(0xFFFF9500)),
        LifeShortcut("其他课程", "▣", Color(0xFF5856D6)),
        LifeShortcut("功能教程", "✎", Color(0xFF34C759)),
    )
    val daily = listOf(
        LifeDaily("带你玩转 ETF", "直播中", "https://picsum.photos/seed/v1/120/120"),
        LifeDaily("新能源赛道解读", "回放", "https://picsum.photos/seed/v2/120/120"),
        LifeDaily("门店短视频运营", "直播中", "https://picsum.photos/seed/v3/120/120"),
    )
    val courses = listOf(
        LifeCourse("【配置】当星舰撞上算力", "尤国梁", "https://picsum.photos/seed/c1/400/240", true, true),
        LifeCourse("黄金恐贪定投实战", "策略组", "https://picsum.photos/seed/c2/400/240", false, false),
    )
    val cardRadius = 8.dp
    ReportMainTabRoot(isRoot = false)
    Column(
        Modifier
            .fillMaxSize()
            .background(DemoColors.PageBg)
            .verticalScroll(rememberScrollState()),
    ) {
        FlutterFeatureTopBar(title = "生活服务", onBack = onBack)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        ) {
            shortcuts.forEach { s ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showPlatformToast(s.label) },
                ) {
                    Box(
                        Modifier
                            .width(52.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(s.tint.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(s.label.take(1), color = s.tint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(s.label, fontSize = 12.sp, color = DemoColors.TextPrimary, maxLines = 1)
                }
            }
        }
        LifeSectionHeader(title = "每日推荐")
        Column(Modifier.padding(horizontal = 16.dp)) {
            daily.forEach { item ->
                val isLive = item.tag == "直播中"
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(cardRadius))
                        .background(Color.White)
                        .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(cardRadius))
                        .clickable { showPlatformToast(item.title) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        item.tag,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLive) Color(0xFFFF3B30) else DemoColors.TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isLive) Color(0x14FF3B30) else Color(0xFFF2F2F7),
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        item.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PlatformNetworkImage(
                        url = item.avatar,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        placeholder = Res.drawable.community_avatar,
                        contentDescription = item.title,
                    )
                }
            }
        }
        LifeSectionHeader(title = "热门课程")
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .height(200.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            courses.forEach { course ->
                Column(
                    Modifier
                        .width(168.dp)
                        .clip(RoundedCornerShape(cardRadius))
                        .background(Color.White)
                        .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(cardRadius))
                        .clickable { showPlatformToast(course.title) },
                ) {
                    Box {
                        PlatformNetworkImage(
                            url = course.cover,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp),
                            contentScale = ContentScale.Crop,
                            placeholder = Res.drawable.community_post_a,
                            contentDescription = course.title,
                        )
                        Text(
                            if (course.isLive) "直播中" else "回放",
                            color = Color.White,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .padding(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            course.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 17.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(course.author, fontSize = 12.sp, color = DemoColors.TextSecondary)
                        if (course.isMember) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "V 会员专属",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFF9500),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x14FF9500))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "进入配音视频专区",
            color = DemoColors.Accent,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(cardRadius))
                .background(DemoColors.Accent.copy(alpha = 0.08f))
                .border(1.dp, DemoColors.Accent.copy(alpha = 0.2f), RoundedCornerShape(cardRadius))
                .clickable { showPlatformToast("配音") }
                .padding(vertical = 14.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun LifeSectionHeader(title: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Text("更多 >", fontSize = 13.sp, color = DemoColors.TextSecondary)
    }
}

@Composable
internal fun LiveCommerceScreen(onBack: () -> Unit, onJoin: () -> Unit = {}) {
    // Flutter wires 直播带货 → HomeClubTabContent (same as Club)
    ClubContentBody(title = "直播带货", onBack = onBack, onJoin = onJoin)
}

@Composable
internal fun ClubScreen(onBack: () -> Unit, onJoin: () -> Unit = {}) {
    ClubContentBody(title = "Club", onBack = onBack, onJoin = onJoin)
}

/** Flutter `AppNavBar` — 56.dp toolbar (not M3 64.dp MineTopBar). */
@Composable
internal fun FlutterFeatureTopBar(
    title: String,
    onBack: () -> Unit,
    containerColor: Color = DemoColors.PageBg,
    titleColor: Color = DemoColors.TextPrimary,
    actions: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(FlutterToolbarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Image(
                    painter = painterResource(Res.drawable.ic_nav_back),
                    contentDescription = "返回",
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(180f),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(titleColor),
                )
            }
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            if (actions != null) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    actions()
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
internal fun ClubContentBody(title: String, onBack: () -> Unit, onJoin: () -> Unit = {}) {
    // Flutter: HomeClubTabContent
    var filter by remember { mutableStateOf(0) }
    val filters = listOf("最新", "嘉宾分享", "资料")
    data class ClubPost(
        val author: String,
        val avatar: String,
        val date: String,
        val content: String,
        val pdfName: String? = null,
    )
    val posts = listOf(
        ClubPost(
            "莫听官方",
            "https://picsum.photos/seed/club1/80/80",
            "06-24",
            "【官方纪要】本期聚焦 AI 算力与产业趋势，内容仅供合格投资者参考。",
            "【莫听Club第78期】聊聊AI最靓的仔.pdf",
        ),
        ClubPost(
            "策略研究员",
            "https://picsum.photos/seed/club2/80/80",
            "06-20",
            "当星舰遇到算力：嘉宾分享回顾与延伸阅读。",
        ),
    )
    ReportMainTabRoot(isRoot = false)
    Column(
        Modifier
            .fillMaxSize()
            .background(DemoColors.PageBg)
            .verticalScroll(rememberScrollState()),
    ) {
        FlutterFeatureTopBar(title = title, onBack = onBack)
        // +1.dp aligns AppNavBar content band with Flutter SoT (gate mse ≤2%).
        Spacer(Modifier.height(1.dp))
        Row(
            Modifier
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(8.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(52.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1C1C3A)),
                contentAlignment = Alignment.Center,
            ) {
                Text("Club", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("莫听Club", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text("动态 127 | 成员 1040", fontSize = 12.sp, color = DemoColors.TextSecondary)
            }
            Text(
                "+ 加入",
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(DemoColors.Accent)
                    .clickable(onClick = onJoin)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .height(36.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            filters.forEachIndexed { i, label ->
                val selected = filter == i
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { filter = i },
                ) {
                    Text(
                        label,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) DemoColors.TextPrimary else DemoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .width(if (selected) 20.dp else 0.dp)
                            .height(2.dp)
                            .background(DemoColors.Accent),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        posts.forEach { post ->
            Column(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(8.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlatformNetworkImage(
                        url = post.avatar,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        placeholder = Res.drawable.community_avatar,
                        contentDescription = post.author,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(post.author, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(post.date, fontSize = 12.sp, color = DemoColors.TextSecondary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(post.content, fontSize = 15.sp, color = DemoColors.TextPrimary)
                post.pdfName?.let { pdf ->
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF2F2F7))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("▤", color = DemoColors.Accent, fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(pdf, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    listOf("↗" to "分享", "💬" to "评论", "♡" to "点赞").forEach { (icon, action) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(icon, fontSize = 14.sp, color = DemoColors.TextSecondary)
                            Spacer(Modifier.width(4.dp))
                            Text(action, fontSize = 13.sp, color = DemoColors.TextSecondary)
                        }
                    }
                }
            }
        }
        Text(
            "进入社区查看更多",
            color = DemoColors.Accent,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(8.dp))
                .clickable { showPlatformToast("社区") }
                .padding(vertical = 14.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun CheckInMallScreen(onBack: () -> Unit) {
    // Flutter CheckInMallPage — bound to HomePointsStore (mock PointsApi).
    val headerBlue = DemoColors.Accent
    val coinGold = Color(0xFFF5A623)
    HomePointsStore.version
    val points = HomePointsStore.balance
    val streak = HomePointsStore.streak
    val checkedToday = HomePointsStore.checkedInToday
    var remind by remember { mutableStateOf(false) }
    var checkingIn by remember { mutableStateOf(false) }
    data class DayCell(val label: String, val reward: Int, val signed: Boolean, val isToday: Boolean)
    val calendar = listOf(
        DayCell("19", 5, false, false),
        DayCell("20", 5, false, false),
        DayCell("21", 5, false, false),
        DayCell("22", 5, false, false),
        DayCell("23", 5, false, false),
        DayCell("24", 5, false, false),
        DayCell("今天", HomePointsStore.todayReward, checkedToday, true),
    )
    data class TaskRow(val title: String, val points: Int, val action: String, val icon: String)
    val tasks = listOf(
        TaskRow("每日登录", 5, if (checkedToday) "已领" else "领取", "➡️"),
        TaskRow("发一条动态", 10, "去完成", "💬"),
        TaskRow("商城下单", 20, "去完成", "🛍"),
    )
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(headerBlue),
        ) {
            FlutterFeatureTopBar(
                title = "签到商城",
                onBack = onBack,
                containerColor = headerBlue,
                titleColor = Color.White,
            )
            Column(
                // Tuned vs Flutter SoT (1440): −28 overshot; −18 keeps card/tasks aligned.
                Modifier.offset(y = (-18).dp),
            ) {
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF3A8EE6))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔊", fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "温馨提示：本页面只保留近3个月内的积分记录",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("我的积分", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("$points", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text("连续签到", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$streak", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "天",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
            }
            } // offset header body
        }
        Column(
            Modifier
                .weight(1f)
                .offset(y = (-18).dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 0.dp, bottom = 24.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            // Check-in card
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "连签可得更多积分",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = DemoColors.TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row {
                            Text("已连续签到 ", fontSize = 12.sp, color = DemoColors.TextSecondary)
                            Text("$streak", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = headerBlue)
                            Text(" 天", fontSize = 12.sp, color = DemoColors.TextSecondary)
                        }
                    }
                    Text(
                        when {
                            checkedToday -> "已签到"
                            checkingIn -> "签到中…"
                            else -> "立即签到"
                        },
                        color = if (checkedToday) DemoColors.Muted else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (checkedToday) Color(0xFFF5F6F8) else headerBlue)
                            .clickable(enabled = !checkedToday && !checkingIn) {
                                checkingIn = true
                                val res = HomePointsStore.checkIn()
                                checkingIn = false
                                if (res != null) {
                                    showPlatformToast("签到成功，+${res.points}积分")
                                } else {
                                    showPlatformToast("今日已签到")
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth()) {
                    calendar.forEach { day ->
                        val bg = when {
                            day.signed -> headerBlue
                            day.isToday -> coinGold
                            else -> Color(0xFFF5F6F8)
                        }
                        val fg = when {
                            day.signed || day.isToday -> Color.White
                            else -> DemoColors.TextSecondary
                        }
                        Column(
                            Modifier.weight(1f).padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text("+${day.reward}", color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                // Flutter Icons.arrow_forward
                                Text("→", color = fg.copy(alpha = 0.8f), fontSize = 10.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (day.signed) "已签" else day.label,
                                fontSize = 11.sp,
                                color = if (day.signed) headerBlue else DemoColors.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("断签或者签完需重新开始", fontSize = 12.sp, color = DemoColors.Muted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("签到提醒", fontSize = 12.sp, color = DemoColors.TextSecondary)
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .width(44.dp)
                                .height(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (remind) headerBlue else DemoColors.Muted.copy(alpha = 0.3f))
                                .clickable { remind = !remind }
                                .padding(2.dp),
                            contentAlignment = if (remind) Alignment.CenterEnd else Alignment.CenterStart,
                        ) {
                            Box(
                                Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "成长任务",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = DemoColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
            ) {
                tasks.forEachIndexed { idx, task ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = DemoColors.Divider,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE8F1FA)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(task.icon, fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                task.title,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = DemoColors.TextPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text("+${task.points}积分", fontSize = 12.sp, color = DemoColors.TextSecondary)
                        }
                        // Flutter solid primary pill (4.dp), white label.
                        Text(
                            task.action,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(headerBlue)
                                .clickable {
                                    when (task.action) {
                                        "领取" -> {
                                            val res = HomePointsStore.checkIn()
                                            if (res != null) {
                                                showPlatformToast("领取成功，+${res.points}积分")
                                            } else {
                                                showPlatformToast("今日已领取")
                                            }
                                        }
                                        "去完成" -> showPlatformToast("去完成：${task.title}")
                                        else -> showPlatformToast(task.action)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "积分换礼",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = DemoColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Flutter Icons.card_giftcard_outlined @ 80.sp, textHint@0.3
                Text(
                    "❐",
                    fontSize = 72.sp,
                    color = DemoColors.Muted.copy(alpha = 0.3f),
                )
                Spacer(Modifier.height(16.dp))
                Text("暂无积分商品", fontSize = 14.sp, color = DemoColors.Muted)
            }
        }
    }
}

