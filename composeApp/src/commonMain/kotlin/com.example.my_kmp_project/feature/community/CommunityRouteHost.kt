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

internal object CommunityRoutes {
    const val Publish = "/community/publish"
    const val Search = "/community/search"
    const val Convention = "/community/convention"
    const val ImagePreview = "/community/image_preview"
    const val VideoPlay = "/community/video_play"
    const val TopicSelect = "/community/topic_select"
    const val Comment = "/community/comment"

    fun fromLabel(label: String): String? = when (label.trim()) {
        "发布动态", "社区发布" -> Publish
        "社区搜索" -> Search
        "社区公约" -> Convention
        "话题选择" -> TopicSelect
        "评论", "社区评论" -> Comment
        else -> null
    }
}

/** In-memory publish bridge — topic pick + last publish for feed ingest. */
internal object CommunityPublishBus {
    var lastPublishedBody: String? = null
    var lastMediaType: String = "none"
    var pendingTopic: String? = null
}

@Composable
internal fun CommunityRouteHost(
    route: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    previewUrls: List<String> = emptyList(),
    previewIndex: Int = 0,
    videoUrl: String? = null,
) {
    when (route) {
        CommunityRoutes.Publish -> CommunityPublishScreen(
            onBack = onBack,
            onPickTopic = { onNavigate(CommunityRoutes.TopicSelect) },
            onOpenConvention = { onNavigate(CommunityRoutes.Convention) },
            onPublished = { body, mediaType ->
                CommunityMockStore.engine.createPost(body, mediaType = mediaType, source = "来自 Android")
                CommunityPublishBus.lastPublishedBody = body
                CommunityPublishBus.lastMediaType = mediaType
                CommunityPublishBus.pendingTopic = null
                showPlatformToast("发布成功")
                onBack()
            },
        )
        CommunityRoutes.Search -> CommunitySearchScreen(onBack = onBack)
        CommunityRoutes.Convention -> CommunityConventionScreen(onBack = onBack)
        CommunityRoutes.TopicSelect -> CommunityTopicSelectScreen(
            onBack = onBack,
            onPick = { name ->
                CommunityPublishBus.pendingTopic = name
                showPlatformToast("已选 #$name")
                onBack()
            },
        )
        CommunityRoutes.ImagePreview -> CommunityImagePreviewScreen(
            urls = previewUrls.ifEmpty {
                listOf("https://picsum.photos/seed/preview/800/800")
            },
            initialIndex = previewIndex,
            onBack = onBack,
        )
        CommunityRoutes.VideoPlay -> CommunityVideoPlayScreen(
            coverUrl = videoUrl ?: "https://picsum.photos/seed/video_0/640/360",
            onBack = onBack,
        )
        CommunityRoutes.Comment -> CommunityCommentScreen(
            postId = CommunityMockStore.engine.defaultPostId(),
            onBack = onBack,
        )
        else -> {
            if (route.startsWith("/community/comment")) {
                val id = route.substringAfter("postId=", missingDelimiterValue = "")
                    .substringBefore('&')
                    .ifBlank { CommunityMockStore.engine.defaultPostId() }
                CommunityCommentScreen(postId = id, onBack = onBack)
            } else {
                ReportMainTabRoot(isRoot = false)
                Column(Modifier.fillMaxSize().background(DemoColors.PageBg)) {
                    MineTopBar(title = "社区", onBack = onBack)
                    Text("未知路由 $route", modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

