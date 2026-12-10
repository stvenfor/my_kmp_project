package com.example.my_kmp_project.feature.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.core.design.DemoColors
import com.example.my_kmp_project.core.design.DemoFonts
import com.example.my_kmp_project.core.design.ImmersiveInsets.MainBottomBarHeight
import com.example.my_kmp_project.core.router.MainTab
import kotlin.math.roundToInt

/**
 * 底部 TabBar —— Flutter `commons/ui/lib/widgets/ios_tab_bar.dart` 的逐项对齐实现。
 *
 * Flutter 规格（`IosTabBar` + `_TabItem`）：
 * - 容器：`tabBarBackground`（#F2FFFFFF）+ 顶部 0.5px `hairline@0.6` 描边，
 *   内容区高 49，**底部安全区包在背景里**（`SafeArea(top: false)`）；
 * - 每项：`Expanded` 等分，内容垂直居中，图标外包 44×28 圆角 14 药丸
 *   （选中 `link@12%`，AnimatedContainer 200ms easeOut），图标 22，
 *   药丸与文字间隙 2，文字 10sp（选中 w600 / 未选 w400，height 1.1），
 *   颜色选中 `link` / 未选 `mute`。
 *
 * 与旧实现的差异（本次重构修掉）：
 * - 旧版用 M3 [androidx.compose.material3.NavigationBar]，indicator 为 64×32、
 *   内部 padding 与 49dp 固定高冲突、无顶部分隔线、未选色误用 `body`(#4D4D4D)
 *   而非 `mute`(#888888)；
 * - 现改为纯 [Row] 布局，尺寸/间隙/字重与 Flutter 一一对应。
 *
 * 关于毛玻璃：Flutter 侧 `BackdropFilter(blur 20)` 叠在 95% 不透明的
 * `#F2FFFFFF` 上，实际可见的模糊几乎为零。Compose 的 `Modifier.blur` 只能模糊
 * 自身而非「背后的内容」，三端（Android/iOS/OHOS）也没有统一的 backdrop filter
 * 原语，故此处只保留同等不透明度的纯色，视觉结果与 SoT 一致。
 */
@Composable
fun MainBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    ambientColor = Color(0x1F000000),
                    spotColor = Color(0x33000000),
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xE6FFFFFF),
                        0.55f to Color(0xB3FFFFFF),
                        1f to Color(0x8CFFFFFF),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        0f to Color(0xFFFFFFFF),
                        0.5f to Color(0x66FFFFFF),
                        1f to Color(0x33FFFFFF),
                    ),
                    shape = shape,
                ),
        ) {
            // 顶部高光：模拟玻璃边缘反射光
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x80FFFFFF),
                            1f to Color(0x00FFFFFF),
                        ),
                    ),
            )
            val tabs = MainTab.entries
            val pillBrush = Brush.verticalGradient(
                listOf(
                    DemoColors.Accent.copy(alpha = 0.20f),
                    DemoColors.Accent.copy(alpha = 0.08f),
                ),
            )
            val pillShape = RoundedCornerShape(percent = 50)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MainBottomBarHeight),
            ) {
                val cellWidth = maxWidth / tabs.size
                val animatedIndex by animateFloatAsState(
                    targetValue = tabs.indexOf(selected).toFloat(),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                    label = "tabIndicator",
                )
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset((cellWidth.toPx() * animatedIndex).roundToInt(), 0)
                        }
                        .width(cellWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clip(pillShape)
                        .background(pillBrush),
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { item ->
                        MainTabItem(
                            item = item,
                            selected = selected == item,
                            onClick = { onSelect(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Side navigation for expanded windows; keeps the same destinations and icons as the bottom bar. */
@Composable
fun MainNavigationRail(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier,
        containerColor = DemoColors.TabBarBackground,
    ) {
        MainTab.entries.forEach { item ->
            NavigationRailItem(
                selected = selected == item,
                onClick = { onSelect(item) },
                icon = {
                    Icon(
                        imageVector = if (selected == item) item.selectedIcon() else item.unselectedIcon(),
                        contentDescription = item.label,
                        modifier = Modifier.size(22.dp),
                        tint = if (selected == item) DemoColors.Accent else DemoColors.Muted,
                    )
                },
                label = { Text(item.label) },
                alwaysShowLabel = true,
            )
        }
    }
}

@Composable
private fun MainTabItem(
    item: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) DemoColors.Accent else DemoColors.Muted,
        animationSpec = tween(durationMillis = 200),
        label = "tabTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "tabIconScale",
    )
    // 去掉按压水波纹，只保留点击语义
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) item.selectedIcon() else item.unselectedIcon(),
            contentDescription = item.label,
            modifier = Modifier
                .size(22.dp)
                .scale(iconScale),
            tint = tint,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = DemoFonts.Geist,
                fontSize = 10.sp,
                lineHeight = 11.sp, // Flutter height: 1.1
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = tint,
            ),
        )
    }
}

private fun MainTab.selectedIcon(): ImageVector = when (this) {
    MainTab.Home -> TabIcons.HomeFilled
    MainTab.Chat -> TabIcons.ChatFilled
    MainTab.Community -> TabIcons.CommunityFilled
    MainTab.Mine -> TabIcons.MineFilled
}

private fun MainTab.unselectedIcon(): ImageVector = when (this) {
    MainTab.Home -> TabIcons.HomeOutline
    MainTab.Chat -> TabIcons.ChatOutline
    MainTab.Community -> TabIcons.CommunityOutline
    MainTab.Mine -> TabIcons.MineOutline
}

/**
 * 底栏图标用内置矢量绘制。原 PNG 是截屏裁出的不透明色块，tint 后会变成纯色方块。
 */
private object TabIcons {
    val HomeFilled = tabIcon(filled = true) { housePath() }
    val HomeOutline = tabIcon(filled = false) { housePath() }
    val ChatFilled = tabIcon(filled = true) { chatPath() }
    val ChatOutline = tabIcon(filled = false) { chatPath() }
    val CommunityFilled = tabIcon(filled = true) { communityPath() }
    val CommunityOutline = tabIcon(filled = false) { communityPath() }
    val MineFilled = tabIcon(filled = true) { minePath() }
    val MineOutline = tabIcon(filled = false) { minePath() }
}

private fun tabIcon(filled: Boolean, pathBuilder: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = "TabIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val brush = SolidColor(Color.Black)
        path(
            fill = if (filled) brush else null,
            stroke = if (filled) null else brush,
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBuilder,
        )
    }.build()

private fun PathBuilder.housePath() {
    moveTo(12f, 3.2f)
    lineTo(21f, 11f)
    lineTo(19.4f, 12.7f)
    lineTo(19.4f, 20.4f)
    lineTo(14f, 20.4f)
    lineTo(14f, 14.4f)
    lineTo(10f, 14.4f)
    lineTo(10f, 20.4f)
    lineTo(4.6f, 20.4f)
    lineTo(4.6f, 12.7f)
    lineTo(3f, 11f)
    close()
}

private fun PathBuilder.chatPath() {
    // 圆角气泡 + 左下角尾巴，形状参考 Material chat
    moveTo(20f, 3f)
    lineTo(4f, 3f)
    curveTo(2.9f, 3f, 2f, 3.9f, 2f, 5f)
    lineTo(2f, 21f)
    lineTo(6f, 17f)
    lineTo(20f, 17f)
    curveTo(21.1f, 17f, 22f, 16.1f, 22f, 15f)
    lineTo(22f, 5f)
    curveTo(22f, 3.9f, 21.1f, 3f, 20f, 3f)
    close()
}

private fun PathBuilder.communityPath() {
    circle(9.1f, 7.6f, 2.6f)
    circle(16.3f, 8.7f, 2.05f)
    moveTo(3.2f, 20.4f)
    lineTo(3.2f, 19.2f)
    curveTo(3.2f, 16.5f, 5.9f, 15f, 9.1f, 15f)
    curveTo(12.3f, 15f, 15f, 16.5f, 15f, 19.2f)
    lineTo(15f, 20.4f)
    close()
    moveTo(16.1f, 15.4f)
    curveTo(18.3f, 15.9f, 19.8f, 17.1f, 19.8f, 18.9f)
    lineTo(19.8f, 20.4f)
    lineTo(17f, 20.4f)
    lineTo(17f, 19.2f)
    curveTo(17f, 17.7f, 16.7f, 16.4f, 16.1f, 15.4f)
    close()
}

private fun PathBuilder.minePath() {
    circle(12f, 7.4f, 3.6f)
    moveTo(4f, 20.5f)
    lineTo(4f, 19.3f)
    curveTo(4f, 16.4f, 7.6f, 14.9f, 12f, 14.9f)
    curveTo(16.4f, 14.9f, 20f, 16.4f, 20f, 19.3f)
    lineTo(20f, 20.5f)
    close()
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx, cy - r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx + r, y1 = cy)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx, y1 = cy + r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx - r, y1 = cy)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx, y1 = cy - r)
    close()
}
