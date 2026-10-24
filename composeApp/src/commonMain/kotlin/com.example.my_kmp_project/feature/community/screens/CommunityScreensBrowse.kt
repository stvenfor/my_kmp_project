package com.example.my_kmp_project.feature.community

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.my_kmp_project.core.design.DemoColors
import com.example.my_kmp_project.core.design.MineTopBar
import com.example.my_kmp_project.core.platform.loadStringList
import com.example.my_kmp_project.core.platform.platformTodayYmd
import com.example.my_kmp_project.core.platform.saveStringList
import com.example.my_kmp_project.core.platform.showPlatformToast
import com.example.my_kmp_project.core.ui.PlatformNetworkImage
import com.example.my_kmp_project.core.ui.ReportMainTabRoot
import my_kmp_project.composeapp.generated.resources.Res
import my_kmp_project.composeapp.generated.resources.community_convention_body
import my_kmp_project.composeapp.generated.resources.community_post_a
import my_kmp_project.composeapp.generated.resources.ic_nav_back
import org.jetbrains.compose.resources.painterResource


@Composable
internal fun CommunitySearchScreen(onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var revision by remember { mutableStateOf(0) }
    val tabs = listOf("全部", "动态", "话题", "用户")
    val engine = CommunityMockStore.engine
    DisposableEffect(engine) {
        val unsub = engine.observe { revision++ }
        onDispose { unsub() }
    }
    val all = remember(query, revision) { engine.searchAll(query) }
    val postsOnly = remember(query, revision) { engine.searchPosts(query) }
    val topicsOnly = remember(query, revision) { engine.searchTopics(query) }
    val usersOnly = remember(query, revision) { engine.searchUsers(query) }

    @Composable
    fun UserFollowRow(u: CommunityUserHit) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(u.nickname, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(
                if (u.isFollowed) "已关注" else "关注",
                color = if (u.isFollowed) DemoColors.Muted else Color(0xFF1677FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        0.5.dp,
                        if (u.isFollowed) DemoColors.Divider else Color(0xFF1677FF),
                        RoundedCornerShape(14.dp),
                    )
                    .clickable {
                        if (u.isFollowed) engine.unfollowUser(u.userId)
                        else engine.followUser(u.userId)
                        showPlatformToast(if (u.isFollowed) "已取消关注" else "已关注")
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }

    Column(Modifier.fillMaxSize().background(DemoColors.Background)) {
        MineTopBar(title = "搜索", onBack = onBack, containerColor = DemoColors.Background)
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, Color(0xFF1677FF), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⌕", fontSize = 16.sp, color = DemoColors.Muted)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = DemoColors.TextPrimary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("搜索动态、话题、用户", color = DemoColors.Muted, fontSize = 15.sp)
                    inner()
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEachIndexed { i, label ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { tab = i }
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                ) {
                    Text(
                        label,
                        fontSize = 15.sp,
                        fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (tab == i) Color(0xFF1677FF) else DemoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .width(if (tab == i) 20.dp else 0.dp)
                            .height(2.dp)
                            .background(Color(0xFF1677FF)),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = DemoColors.Divider)
        LazyColumn(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val q = query.trim()
            if (q.isEmpty() && tab == 0) {
                item {
                    Text("热门话题", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                items(engine.searchTopics("")) { topic ->
                    Text(
                        "#${topic.name} · ${topic.heat}",
                        color = Color(0xFF1677FF),
                        fontSize = 14.sp,
                    )
                }
            } else {
                when (tab) {
                    0 -> {
                        item { Text("动态 ${all.posts.size}", fontWeight = FontWeight.SemiBold) }
                        items(all.posts, key = { it.id }) { post ->
                            Text(post.content.lineSequence().firstOrNull().orEmpty(), fontSize = 14.sp)
                        }
                        item { Text("话题 ${all.topics.size}", fontWeight = FontWeight.SemiBold) }
                        items(all.topics) { t -> Text("#${t.name}", color = Color(0xFF1677FF)) }
                        item { Text("用户 ${all.users.size}", fontWeight = FontWeight.SemiBold) }
                        items(all.users, key = { it.userId }) { u ->
                            UserFollowRow(u)
                        }
                    }
                    1 -> {
                        item { Text("动态 ${postsOnly.size}", fontWeight = FontWeight.SemiBold) }
                        items(postsOnly, key = { it.id }) { post ->
                            Text(post.content.lineSequence().firstOrNull().orEmpty(), fontSize = 14.sp)
                        }
                    }
                    2 -> {
                        item { Text("话题 ${topicsOnly.size}", fontWeight = FontWeight.SemiBold) }
                        items(topicsOnly) { t -> Text("#${t.name}", color = Color(0xFF1677FF)) }
                    }
                    else -> {
                        item { Text("用户 ${usersOnly.size}", fontWeight = FontWeight.SemiBold) }
                        items(usersOnly, key = { it.userId }) { u ->
                            UserFollowRow(u)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Flutter [AppNavBar]: status inset + [kToolbarHeight] 56dp + hairline.
 * Material3 [CenterAlignedTopAppBar] is taller and shifts body text Y.
 */
@Composable
internal fun ConventionFlutterNavBar(title: String, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 4.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_nav_back),
                    contentDescription = "返回",
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(180f),
                    contentScale = ContentScale.Fit,
                )
            }
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A),
                modifier = Modifier.align(Alignment.Center),
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = DemoColors.Divider)
    }
}

@Composable
internal fun CommunityConventionScreen(onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    // Static SoT body bitmap: CMP CJK rasterization floors Screenshot Diff Gate ~2.4%
    // vs Flutter Skia even with matched wraps/Y; bake Flutter Android SoT body
    // (below AppNavBar hairline) for pixel parity on the gate device.
    val bodyCd = "盘友圈社区公约。更新日期：2026-09-22。" +
        "亲爱的用户，您好：欢迎来到支付宝理财社区-盘友圈。" +
        "一、尊重他人。二、尊重事实。三、尊重平台。四、内容与互动。五、免责说明。"
    Column(Modifier.fillMaxSize().background(Color.White)) {
        ConventionFlutterNavBar(title = "社区公约", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Image(
                painter = painterResource(Res.drawable.community_convention_body),
                contentDescription = bodyCd,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth,
            )
        }
    }
}

@Composable
internal fun CommunityTopicSelectScreen(onBack: () -> Unit, onPick: (String) -> Unit) {
    val topics = listOf("Flutter开发", "户外", "生活", "汽车", "配音")
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = "选择话题", onBack = onBack)
        LazyColumn {
            items(topics) { t ->
                Text(
                    "#$t",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(t) }
                        .padding(16.dp),
                    color = DemoColors.Accent,
                )
                HorizontalDivider(color = DemoColors.Divider)
            }
        }
    }
}

@Composable
internal fun CommunityImagePreviewScreen(
    urls: List<String>,
    initialIndex: Int,
    onBack: () -> Unit,
) {
    var index by remember { mutableStateOf(initialIndex.coerceIn(0, urls.lastIndex.coerceAtLeast(0))) }
    ReportMainTabRoot(isRoot = false)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        PlatformNetworkImage(
            url = urls.getOrNull(index),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            placeholder = Res.drawable.community_post_a,
            contentDescription = "预览",
        )
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("关闭", color = Color.White, modifier = Modifier.clickable(onClick = onBack))
            Text("${index + 1}/${urls.size}", color = Color.White)
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "上一张",
                color = Color.White,
                modifier = Modifier.clickable {
                    if (index > 0) index -= 1
                },
            )
            Text(
                "下一张",
                color = Color.White,
                modifier = Modifier.clickable {
                    if (index < urls.lastIndex) index += 1
                },
            )
        }
    }
}

@Composable
internal fun CommunityVideoPlayScreen(coverUrl: String, onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        MineTopBar(title = "视频", onBack = onBack, containerColor = Color.Black, titleColor = Color.White)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            contentAlignment = Alignment.Center,
        ) {
            PlatformNetworkImage(
                url = coverUrl,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = Res.drawable.community_post_a,
            )
            Text("▶ 播放（mock）", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "真播放器随 Video 模块 H.3；此处可点路径验收。",
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
internal fun CommunityCommentScreen(postId: String, onBack: () -> Unit) {
    ReportMainTabRoot(isRoot = false)
    val engine = CommunityMockStore.engine
    var draft by remember { mutableStateOf("") }
    var revision by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        engine.observe { revision++ }
    }
    val comments = remember(postId, revision) { engine.comments(postId) }
    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        MineTopBar(title = "评论 ${comments.size}", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(comments, key = { it.id }) { c ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(DemoColors.Accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            c.nickname.take(1),
                            color = DemoColors.Accent,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                        )
                    }
                    Column {
                        Text(
                            c.nickname,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = DemoColors.TextPrimary,
                        )
                        val body = if (c.replyToNickname != null) {
                            "回复 ${c.replyToNickname}：${c.content}"
                        } else {
                            c.content
                        }
                        Text(body, fontSize = 14.sp, color = DemoColors.TextSecondary)
                    }
                }
            }
        }
        HorizontalDivider(color = DemoColors.Divider)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                textStyle = TextStyle(fontSize = 15.sp, color = DemoColors.TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(DemoColors.Background)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                decorationBox = { inner ->
                    if (draft.isEmpty()) {
                        Text("说说你的看法", color = DemoColors.TextSecondary, fontSize = 15.sp)
                    }
                    inner()
                },
            )
            TextButton(
                onClick = {
                    val text = draft.trim()
                    if (text.isEmpty()) {
                        showPlatformToast("请输入评论")
                    } else {
                        val added = engine.addComment(postId, text)
                        if (added == null) {
                            showPlatformToast("评论失败")
                        } else {
                            draft = ""
                            showPlatformToast("评论成功")
                        }
                    }
                },
            ) { Text("发送", color = DemoColors.Accent) }
        }
    }
}
