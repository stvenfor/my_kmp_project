package com.example.my_kmp_project.feature.home.api

import com.example.my_kmp_project.core.network.ApiClient
import com.example.my_kmp_project.core.network.ApiResponse
import com.example.my_kmp_project.core.network.NetworkFacade
import com.example.my_kmp_project.core.network.getApi
import com.example.my_kmp_project.core.network.queryOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 交易全文搜索 `GET /api/v1/search/transactions`（后端 `my_go_study` search 路由，游标分页）。
 *
 * 与旧 `GET /api/v1/transactions/search` **不是**同一条路由：旧接口回裸 body `{items:[...]}`，
 * [TransactionManageApi.search] 仍保留只为登记旧契约；本类是新接口（统一 `{code,message,data}`
 * 信封，`data` 为 [TransactionSearchData]）。
 *
 * Query（全部可空，走后端默认）：
 * - `q` 搜索词；`type` income/expense；`category` 分类名精确匹配；
 * - `from` / `to` 日期 `YYYY-MM-DD`；`size` 1..100（缺省后端 20）；
 * - `cursor` 上一页 `next_cursor`（不透明串，首页不传）；
 * - `sort` 白名单 [TransactionSearchSorts]。
 *
 * 错误：HTTP 400 code=10001（参数非法）、401（未登录）、503（ES 未启用 / 不可用）、502（ES 异常）。
 * 鉴权沿用 `ApiClient` 的会话头，本类不拼 token。
 */
public class TransactionSearchApi(
    private val client: ApiClient = NetworkFacade.api(),
) {
    /**
     * 搜索交易；`data` 缺失时 [ApiResponse.data] 为 null，由调用方按空结果处理。
     */
    public suspend fun search(
        q: String?,
        type: String?,
        category: String?,
        from: String?,
        to: String?,
        size: Int? = null,
        cursor: String? = null,
        sort: String? = null,
    ): ApiResponse<TransactionSearchData> =
        client.getApi<TransactionSearchData>(
            path = TransactionSearchPaths.SEARCH_TRANSACTIONS,
            query = transactionSearchQuery(
                q = q,
                type = type,
                category = category,
                from = from,
                to = to,
                size = size,
                cursor = cursor,
                sort = sort,
            ),
        )
}

/** 交易全文搜索路径常量（后端 `search` router 注册）。 */
public object TransactionSearchPaths {
    /** `GET /api/v1/search/transactions`（旧 `/api/v1/transactions/search` 不要接）。 */
    public const val SEARCH_TRANSACTIONS: String = "/api/v1/search/transactions"
}

/** `sort` 白名单（与后端一致）。 */
public object TransactionSearchSorts {
    public const val DATE_DESC: String = "date_desc"
    public const val DATE_ASC: String = "date_asc"
    public const val AMOUNT_DESC: String = "amount_desc"
    public const val AMOUNT_ASC: String = "amount_asc"
}

/** 后端 `size` 合法区间；越界在这里收紧，避免必然的 HTTP 400。 */
public const val TRANSACTION_SEARCH_MIN_SIZE: Int = 1
public const val TRANSACTION_SEARCH_MAX_SIZE: Int = 100

/**
 * 查询串构造：空 / 空白值一律省略（沿用 core [queryOf] 规则），
 * [size] 收进 1..100；`cursor` 只透传不解析。
 */
public fun transactionSearchQuery(
    q: String? = null,
    type: String? = null,
    category: String? = null,
    from: String? = null,
    to: String? = null,
    size: Int? = null,
    cursor: String? = null,
    sort: String? = null,
): Map<String, String> = queryOf(
    "q" to q?.trim(),
    "type" to type?.trim(),
    "category" to category?.trim(),
    "from" to from?.trim(),
    "to" to to?.trim(),
    "size" to size?.coerceIn(TRANSACTION_SEARCH_MIN_SIZE, TRANSACTION_SEARCH_MAX_SIZE)?.toString(),
    "cursor" to cursor?.trim(),
    "sort" to sort?.trim(),
)

/**
 * 搜索命中行；字段全部可空以宽容后端缺省。
 *
 * [highlight] 是 ES 高亮片段（形如 `<em>午饭</em>`），**只作文本分段解析**，
 * 禁止当 HTML 渲染（见 `TransactionSearchScreen` 的高亮解析）。
 */
@Serializable
public data class TransactionSearchRow(
    val id: Int? = null,
    @SerialName("user_id") val userId: String? = null,
    val type: String? = null,
    val category: String? = null,
    val amount: Double? = null,
    val date: String? = null,
    val note: String? = null,
    val highlight: TransactionSearchHighlight? = null,
)

/** ES 高亮片段：按字段分组，元素是带 `<em>` 标记的文本片段。 */
@Serializable
public data class TransactionSearchHighlight(
    val note: List<String> = emptyList(),
    val category: List<String> = emptyList(),
)

/**
 * 搜索 `data`。
 *
 * - [items] 恒为数组（可能为空）；
 * - [total] ES 超时时可能不精确（配合 [degraded]）；
 * - [nextCursor] 缺省 / 空串 = 没有下一页；
 * - [degraded] = true 表示 ES 超时 / 总数不精确，UI 需提示「结果可能不完整」。
 */
@Serializable
public data class TransactionSearchData(
    val items: List<TransactionSearchRow> = emptyList(),
    val total: Int = 0,
    @SerialName("took_ms") val tookMs: Long? = null,
    @SerialName("next_cursor") val nextCursor: String? = null,
    val degraded: Boolean = false,
)
