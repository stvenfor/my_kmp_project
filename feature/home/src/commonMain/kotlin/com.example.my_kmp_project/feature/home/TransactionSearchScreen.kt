package com.example.my_kmp_project.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.core.design.DemoColors
import com.example.my_kmp_project.core.design.DemoRadius
import com.example.my_kmp_project.core.design.MineTopBar
import com.example.my_kmp_project.core.design.demoCard
import com.example.my_kmp_project.core.ui.ReportMainTabRoot
import com.example.my_kmp_project.feature.home.api.TransactionSearchApi
import com.example.my_kmp_project.feature.home.api.TransactionSearchRow
import kotlinx.coroutines.launch

/** ES 高亮标记：只当**文本分段**解析，绝不做 HTML 渲染。 */
private const val HIGHLIGHT_OPEN: String = "<em>"
private const val HIGHLIGHT_CLOSE: String = "</em>"

/**
 * 交易全文搜索页（`GET /api/v1/search/transactions`）。
 *
 * - 输入即搜：`query` / 类型 / 排序变化 → 取消上一个 [LaunchedEffect]，`300ms` 后发起新请求；
 * - 列表展示金额 / 日期 / 分类 / 备注，`highlight` 用 [highlightAnnotatedString] 安全分段着色；
 * - 触底或点击「加载更多」用 `next_cursor` 追加；`degraded` 时顶部提示「结果可能不完整」。
 */
@Composable
fun TransactionSearchScreen(
    onBack: () -> Unit,
    api: TransactionSearchApi = TransactionSearchApi(),
) {
    ReportMainTabRoot(isRoot = false)
    val store = remember { TransactionSearchStore(api) }
    val scope = rememberCoroutineScope()

    // 防抖 + 取消：条件变化即取消上一个 effect（延迟与在途请求随之取消），再延迟发新请求。
    LaunchedEffect(store.query, store.typeFilter, store.sortOption) {
        if (!store.canSearch) return@LaunchedEffect
        store.debouncedSearch()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DemoColors.PageBg),
    ) {
        MineTopBar(
            title = "交易搜索",
            onBack = onBack,
            containerColor = DemoColors.Background,
        )
        SearchInputField(
            query = store.query,
            onQueryChange = store::updateQuery,
        )
        TypeFilterRow(
            selected = store.typeFilter,
            onSelect = store::updateTypeFilter,
        )
        SortRow(
            selected = store.sortOption,
            onSelect = store::updateSortOption,
        )
        if (store.degraded) {
            DegradedBanner()
        }
        Box(modifier = Modifier.weight(1f)) {
            when {
                !store.canSearch -> SearchGuideState()
                store.items.isNotEmpty() -> SearchResultList(
                    store = store,
                    onLoadMore = { scope.launch { store.loadMore() } },
                )
                store.phase == TransactionSearchPhase.Error -> SearchErrorState(
                    message = store.errorMessage ?: "搜索失败，请重试",
                    onRetry = { scope.launch { store.search() } },
                )
                store.phase == TransactionSearchPhase.Empty -> SearchEmptyState()
                else -> SearchLoadingState()
            }
        }
    }
}

@Composable
private fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(DemoRadius.Card))
            .background(DemoColors.SurfaceRaised)
            .border(0.5.dp, DemoColors.Divider, RoundedCornerShape(DemoRadius.Card))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "⌕", color = DemoColors.TextSecondary, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = DemoColors.TextPrimary, fontSize = 16.sp),
            cursorBrush = SolidColor(DemoColors.Accent),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        text = "搜索备注 / 分类 / 金额",
                        color = DemoColors.Muted,
                        fontSize = 16.sp,
                    )
                }
                inner()
            },
        )
        if (query.isNotEmpty()) {
            Text(
                text = "✕",
                color = DemoColors.Muted,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable { onQueryChange("") }
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun TypeFilterRow(
    selected: TransactionSearchTypeFilter,
    onSelect: (TransactionSearchTypeFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "类型", color = DemoColors.TextSecondary, fontSize = 13.sp)
        TransactionSearchTypeFilter.entries.forEach { option ->
            SearchChip(
                label = option.label,
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun SortRow(
    selected: TransactionSearchSortOption,
    onSelect: (TransactionSearchSortOption) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "排序", color = DemoColors.TextSecondary, fontSize = 13.sp)
        TransactionSearchSortOption.entries.forEach { option ->
            SearchChip(
                label = option.label,
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun SearchChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) DemoColors.Accent else DemoColors.TextPrimary,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        maxLines = 1,
        modifier = Modifier
            .clip(DemoRadius.Pill)
            .background(if (selected) DemoColors.Accent.copy(alpha = 0.1f) else DemoColors.SurfaceRaised)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun DegradedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(DemoRadius.Sm))
            .background(DemoColors.Warning.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "搜索结果可能不完整（索引繁忙），可稍后重试",
            color = DemoColors.Warning,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun SearchResultList(
    store: TransactionSearchStore,
    onLoadMore: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
    ) {
        item(key = "summary") {
            Text(
                text = "共 ${store.total} 条结果",
                color = DemoColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
        itemsIndexed(
            items = store.items,
            key = { index, row -> row.id ?: -(index + 1) },
        ) { _, row ->
            SearchResultCard(row = row)
        }
        item(key = "footer") {
            if (store.errorMessage != null) {
                Text(
                    text = store.errorMessage.orEmpty(),
                    color = DemoColors.Danger,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            LoadMoreFooter(
                loadingMore = store.loadingMore,
                hasMore = store.nextCursor != null,
                onLoadMore = onLoadMore,
            )
        }
    }
}

@Composable
private fun LoadMoreFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loadingMore -> Text(text = "加载中…", color = DemoColors.TextSecondary, fontSize = 13.sp)
            hasMore -> Text(
                text = "加载更多",
                color = DemoColors.Accent,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable(onClick = onLoadMore)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            else -> Text(text = "没有更多了", color = DemoColors.Muted, fontSize = 13.sp)
        }
    }
    // 触底（footer 进入可视区）→ 自动追加下一页；loadingMore 由 store 去重。
    if (hasMore && !loadingMore) {
        LaunchedEffect(hasMore) { onLoadMore() }
    }
}

@Composable
private fun SearchResultCard(row: TransactionSearchRow) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp)
            .demoCard()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TransactionTypeBadge(type = row.type)
            Spacer(Modifier.width(8.dp))
            HighlightedText(
                fragments = row.highlight?.category,
                fallback = row.category.orEmpty(),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatLedgerAmount(row.amount ?: 0.0),
                color = DemoColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = row.date.orEmpty(), color = DemoColors.TextSecondary, fontSize = 13.sp)
            if (!row.note.isNullOrBlank()) {
                Spacer(Modifier.width(12.dp))
                HighlightedText(
                    fragments = row.highlight?.note,
                    fallback = row.note.orEmpty(),
                    fontSize = 13.sp,
                    color = DemoColors.Muted,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

/** 高亮 / 普通文本二选一：[fallback] 原样展示，[fragments] 只解析 `<em>` 标记。 */
@Composable
private fun HighlightedText(
    fragments: List<String>?,
    fallback: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = DemoColors.TextPrimary,
    maxLines: Int = 1,
) {
    val highlightStyle = SpanStyle(color = DemoColors.Accent, fontWeight = FontWeight.Bold)
    val annotated = remember(fragments, fallback) {
        highlightAnnotatedString(fragments, highlightStyle) ?: AnnotatedString(fallback)
    }
    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 把 ES 高亮片段（`<em>午饭</em>`）解析成 [AnnotatedString]：命中段套 [highlightStyle]。
 *
 * **不做 HTML 解释**：只有 `<em>` / `</em>` 两个标记被识别，其余字符（含其它标签）原样输出。
 * 无可解析内容时返回 null，调用方回退普通文本（`note` / `category`）。
 */
internal fun highlightAnnotatedString(
    fragments: List<String>?,
    highlightStyle: SpanStyle,
): AnnotatedString? {
    if (fragments.isNullOrEmpty()) return null
    val raw = fragments.joinToString(separator = "")
    if (raw.isBlank()) return null
    val builder = AnnotatedString.Builder()
    var index = 0
    var marked = false
    while (index < raw.length) {
        if (raw.startsWith(HIGHLIGHT_OPEN, index)) {
            marked = true
            index += HIGHLIGHT_OPEN.length
            continue
        }
        if (raw.startsWith(HIGHLIGHT_CLOSE, index)) {
            marked = false
            index += HIGHLIGHT_CLOSE.length
            continue
        }
        val nextOpen = raw.indexOf(HIGHLIGHT_OPEN, index).takeIf { it >= 0 } ?: raw.length
        val nextClose = raw.indexOf(HIGHLIGHT_CLOSE, index).takeIf { it >= 0 } ?: raw.length
        val end = minOf(nextOpen, nextClose).coerceAtLeast(index + 1)
        val start = builder.length
        builder.append(raw.substring(index, end))
        if (marked) builder.addStyle(highlightStyle, start, builder.length)
        index = end
    }
    if (builder.length == 0) return null
    return builder.toAnnotatedString()
}

@Composable
private fun TransactionTypeBadge(type: String?) {
    val lower = type.orEmpty().lowercase()
    val (label, fg, bg) = when {
        "income" in lower || type.orEmpty().contains("收入") ->
            Triple("收入", Color(0xFF2E7D32), Color(0xFFE8F5E9))
        "expense" in lower || type.orEmpty().contains("支出") ->
            Triple("支出", Color(0xFFC62828), Color(0xFFFFEBEE))
        else -> Triple(type.orEmpty(), Color(0xFF1565C0), Color(0xFFE3F2FD))
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@Composable
private fun SearchGuideState() {
    CenteredHint(
        title = "输入关键词开始搜索",
        subtitle = "支持按备注、分类检索；也可以先选类型（收入 / 支出）再搜索",
    )
}

@Composable
private fun SearchEmptyState() {
    CenteredHint(
        title = "没有匹配的交易",
        subtitle = "换个关键词，或调整类型 / 排序后重试",
    )
}

@Composable
private fun SearchLoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "搜索中…", color = DemoColors.TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun SearchErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = message, color = DemoColors.TextSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "重试",
            color = DemoColors.Accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(DemoRadius.Pill)
                .background(DemoColors.Accent.copy(alpha = 0.1f))
                .clickable(onClick = onRetry)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun CenteredHint(
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, color = DemoColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            color = DemoColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
    }
}
