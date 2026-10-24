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
internal fun CommunityPublishScreen(
    onBack: () -> Unit,
    onPickTopic: () -> Unit,
    onOpenConvention: () -> Unit,
    onPublished: (body: String, mediaType: String) -> Unit,
) {
    ReportMainTabRoot(isRoot = false)
    var body by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("none") } // none | image | video
    var topic by remember { mutableStateOf(CommunityPublishBus.pendingTopic) }
    var showConvention by remember { mutableStateOf(false) }

    // Pick up topic when returning from TopicSelect.
    LaunchedEffect(CommunityPublishBus.pendingTopic) {
        topic = CommunityPublishBus.pendingTopic
    }

    // Flutter CommunityConventionDialog.maybeShow — once per local calendar day.
    LaunchedEffect(Unit) {
        val today = platformTodayYmd()
        val ack = loadStringList(ConventionAckKey)?.firstOrNull()
        if (ack != today) showConvention = true
    }

    if (showConvention) {
        Dialog(
            onDismissRequest = { /* barrierDismissible=false */ },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
            ),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "社区公约",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Color(0xFF1A1A1A),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "亲爱的用户，您好：\n\n" +
                        "欢迎来到支付宝理财社区-盘友圈，我们希望打造一个友善、有趣、有料的理财社区。\n\n" +
                        "为了更好的体验，期待大家都能做到：\n" +
                        "尊重他人：请勿侵权和恶意行为；\n" +
                        "尊重事实：请勿传播不良价值观、营销广告；\n" +
                        "尊重平台：请勿发布违反法律法规、金融法规的内容。\n\n" +
                        "一个友善温暖的理财社区，需要大家一起来守护，感谢～",
                    fontSize = 14.sp,
                    color = Color(0xFF333333),
                    lineHeight = 23.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "点击了解完整社区公约",
                    color = Color(0xFF1677FF),
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clickable {
                            showConvention = false
                            onOpenConvention()
                        }
                        .padding(vertical = 4.dp),
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        saveStringList(ConventionAckKey, listOf(platformTodayYmd()))
                        showConvention = false
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1677FF)),
                ) {
                    Text("我知道了", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
        // Flutter AppNavBar: empty title + stadium 发布 button
        Row(
            Modifier
                .fillMaxWidth()
                .background(DemoColors.PageBg)
                .statusBarsPadding()
                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "‹",
                fontSize = 28.sp,
                color = DemoColors.TextPrimary,
                modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "发布",
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1677FF))
                    .clickable {
                        if (body.isBlank()) {
                            showPlatformToast("请输入内容")
                        } else {
                            val text = if (topic != null) "$body\n#$topic" else body
                            onPublished(text, mediaType)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            BasicTextField(
                value = body,
                onValueChange = { body = it },
                textStyle = TextStyle(fontSize = 16.sp, color = DemoColors.TextPrimary, lineHeight = 24.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                decorationBox = { inner ->
                    if (body.isEmpty()) Text("记录一下吧", color = DemoColors.Muted, fontSize = 16.sp)
                    inner()
                },
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaChip("无媒体", selected = mediaType == "none") { mediaType = "none" }
                MediaChip("图片", selected = mediaType == "image") { mediaType = "image" }
                MediaChip("视频", selected = mediaType == "video") { mediaType = "video" }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "发布后将使用默认示例媒体（不上传所选文件）",
                fontSize = 12.sp,
                color = DemoColors.Muted,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPickTopic)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("#", fontSize = 22.sp, color = DemoColors.TextPrimary, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(12.dp))
                Text(
                    topic ?: "关联话题",
                    fontSize = 16.sp,
                    color = DemoColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text("›", fontSize = 22.sp, color = DemoColors.Muted)
            }
        }
    }
}

@Composable
internal fun MediaChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(Color(0xFF1677FF))
                } else {
                    Modifier
                        .background(DemoColors.Background)
                        .border(1.dp, DemoColors.TextPrimary.copy(alpha = 0.35f), shape)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Text("✓ ", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            label,
            color = if (selected) Color.White else DemoColors.TextPrimary,
            fontSize = 14.sp,
        )
    }
}

internal const val ConventionAckKey = "community_convention_ack_date"

