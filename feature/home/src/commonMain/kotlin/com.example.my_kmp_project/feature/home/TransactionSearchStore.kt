package com.example.my_kmp_project.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.my_kmp_project.core.network.ApiResponse
import com.example.my_kmp_project.feature.home.api.TransactionSearchApi
import com.example.my_kmp_project.feature.home.api.TransactionSearchData
import com.example.my_kmp_project.feature.home.api.TransactionSearchRow
import com.example.my_kmp_project.feature.home.api.TransactionSearchSorts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** 输入即搜的防抖窗口（毫秒）。 */
public const val TRANSACTION_SEARCH_DEBOUNCE_MS: Long = 300L

/** 每页条数（后端 `size` 默认 20）。 */
public const val TRANSACTION_SEARCH_PAGE_SIZE: Int = 20

/** 搜索页状态机。 */
public enum class TransactionSearchPhase {
    /** 无搜索词且无过滤条件，未发请求。 */
    Idle,
    Loading,
    Success,

    /** 请求成功但 `items` 为空。 */
    Empty,
    Error,
}

/** 类型筛选项；[wireValue] 为 null 表示「全部」。 */
public enum class TransactionSearchTypeFilter(
    public val wireValue: String?,
    public val label: String,
) {
    All(null, "全部"),
    Income("income", "收入"),
    Expense("expense", "支出"),
}

/** 排序项（只暴露白名单里的两个，避免非法 `sort` 触发 HTTP 400）。 */
public enum class TransactionSearchSortOption(
    public val wireValue: String,
    public val label: String,
) {
    DateDesc(TransactionSearchSorts.DATE_DESC, "时间倒序"),
    AmountDesc(TransactionSearchSorts.AMOUNT_DESC, "金额倒序"),
}

/**
 * 交易全文搜索（`GET /api/v1/search/transactions`）页面状态。
 *
 * 职责：
 * - 300ms 防抖由 UI 侧 `LaunchedEffect(query, type, sort)` + `delay` 实现 ——
 *   条件变化会取消上一个 effect，从而取消在途请求；
 * - [search] / [loadMore] 内部再用请求代数（[generation]）兜底，旧请求即使侥幸返回
 *   也会被丢弃，不会覆盖新结果；
 * - 空搜索词且无过滤条件时不发请求（[canSearch] = false，UI 展示引导文案）。
 *
 * 失败语义：首屏失败进 [TransactionSearchPhase.Error]（可重试）；
 * [loadMore] 失败保留已加载列表，只写 [errorMessage]。
 */
public class TransactionSearchStore(
    private val api: TransactionSearchApi = TransactionSearchApi(),
) {
    public var query by mutableStateOf("")
        private set

    public var typeFilter by mutableStateOf(TransactionSearchTypeFilter.All)
        private set

    public var sortOption by mutableStateOf(TransactionSearchSortOption.DateDesc)
        private set

    public var phase by mutableStateOf(TransactionSearchPhase.Idle)
        private set

    public var items by mutableStateOf<List<TransactionSearchRow>>(emptyList())
        private set

    public var total by mutableStateOf(0)
        private set

    /** 下一页游标；null / 空白表示没有下一页。 */
    public var nextCursor by mutableStateOf<String?>(null)
        private set

    /** true = 后端 ES 超时 / 总数不精确，UI 提示「结果可能不完整」。 */
    public var degraded by mutableStateOf(false)
        private set

    public var loadingMore by mutableStateOf(false)
        private set

    public var errorMessage by mutableStateOf<String?>(null)
        private set

    /** 请求代数：每次条件变化 / 新请求自增，旧请求返回时被丢弃。 */
    private var generation: Int = 0

    /** 有搜索词或过滤条件才发请求；否则只展示引导文案。 */
    public val canSearch: Boolean
        get() = query.isNotBlank() || typeFilter != TransactionSearchTypeFilter.All

    /** 输入框变化（UI 侧由 [debouncedSearch] 接管 300ms 防抖）。 */
    public fun updateQuery(value: String) {
        if (value == query) return
        query = value
        invalidate()
    }

    public fun updateTypeFilter(value: TransactionSearchTypeFilter) {
        if (value == typeFilter) return
        typeFilter = value
        invalidate()
    }

    public fun updateSortOption(value: TransactionSearchSortOption) {
        if (value == sortOption) return
        sortOption = value
        invalidate()
    }

    /** 条件变化：作废在途请求，清掉旧条件下的结果，回到 idle / loading。 */
    private fun invalidate() {
        generation++
        loadingMore = false
        errorMessage = null
        clearResults()
        phase = if (canSearch) TransactionSearchPhase.Loading else TransactionSearchPhase.Idle
    }

    /**
     * 防抖入口：先等 [TRANSACTION_SEARCH_DEBOUNCE_MS] 再发首屏请求。
     *
     * 由 UI 的 `LaunchedEffect(query, type, sort)` 调用 —— 条件再次变化会取消这个协程，
     * 延迟与在途请求一起作废（[generation] 再兜一层，旧结果绝不覆盖新结果）。
     */
    public suspend fun debouncedSearch() {
        delay(TRANSACTION_SEARCH_DEBOUNCE_MS)
        search()
    }

    /** 首屏 / 条件变化后的重新搜索（`cursor` 不带，从第一页开始）。 */
    public suspend fun search() {
        if (!canSearch) {
            generation++
            clearResults()
            phase = TransactionSearchPhase.Idle
            return
        }
        val token = ++generation
        loadingMore = false
        errorMessage = null
        phase = TransactionSearchPhase.Loading
        try {
            val response = api.search(
                q = query.trim(),
                type = typeFilter.wireValue,
                category = null,
                from = null,
                to = null,
                size = TRANSACTION_SEARCH_PAGE_SIZE,
                cursor = null,
                sort = sortOption.wireValue,
            )
            if (token != generation) return
            if (!response.isSuccess) {
                clearResults()
                errorMessage = response.failureMessage()
                phase = TransactionSearchPhase.Error
                return
            }
            applyPage(response.data, append = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (token != generation) return
            clearResults()
            errorMessage = e.message?.takeIf { it.isNotBlank() } ?: "搜索失败，请重试"
            phase = TransactionSearchPhase.Error
        }
    }

    /**
     * 加载下一页：用 [nextCursor] 追加；无游标 / 正在加载 / 首屏加载中直接忽略。
     * 失败保留已有列表，只写 [errorMessage]。
     */
    public suspend fun loadMore() {
        val cursor = nextCursor?.takeIf { it.isNotBlank() } ?: return
        if (loadingMore || phase == TransactionSearchPhase.Loading) return
        val token = generation
        loadingMore = true
        errorMessage = null
        try {
            val response = api.search(
                q = query.trim(),
                type = typeFilter.wireValue,
                category = null,
                from = null,
                to = null,
                size = TRANSACTION_SEARCH_PAGE_SIZE,
                cursor = cursor,
                sort = sortOption.wireValue,
            )
            if (token != generation) return
            if (!response.isSuccess) {
                errorMessage = response.failureMessage()
                return
            }
            applyPage(response.data, append = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (token != generation) return
            errorMessage = e.message?.takeIf { it.isNotBlank() } ?: "加载更多失败，请重试"
        } finally {
            if (token == generation) loadingMore = false
        }
    }

    /** Test helper — 清空内存状态。 */
    public fun resetForTests() {
        generation++
        query = ""
        typeFilter = TransactionSearchTypeFilter.All
        sortOption = TransactionSearchSortOption.DateDesc
        clearResults()
        loadingMore = false
        errorMessage = null
        phase = TransactionSearchPhase.Idle
    }

    private fun applyPage(data: TransactionSearchData?, append: Boolean) {
        val rows = data?.items.orEmpty()
        items = if (append) items + rows else rows
        total = data?.total ?: items.size
        // 追加到空页却没有游标推进 = 后端已到末尾；这里也把游标清掉，避免重复请求。
        nextCursor = data?.nextCursor?.takeIf { it.isNotBlank() }
        if (append && rows.isEmpty()) nextCursor = null
        degraded = data?.degraded == true
        phase = if (items.isEmpty()) TransactionSearchPhase.Empty else TransactionSearchPhase.Success
    }

    private fun clearResults() {
        items = emptyList()
        total = 0
        nextCursor = null
        degraded = false
    }
}

/** 服务端失败文案（400 / 401 / 502 / 503 有专属兜底）。 */
private fun ApiResponse<*>.failureMessage(): String =
    when (httpStatus) {
        401 -> message?.takeIf { it.isNotBlank() } ?: "登录已过期，请重新登录"
        400 -> message?.takeIf { it.isNotBlank() } ?: "搜索参数不合法"
        502 -> message?.takeIf { it.isNotBlank() } ?: "搜索服务异常，请稍后重试"
        503 -> message?.takeIf { it.isNotBlank() } ?: "搜索暂不可用"
        else -> message?.takeIf { it.isNotBlank() } ?: "搜索失败，请重试"
    }
