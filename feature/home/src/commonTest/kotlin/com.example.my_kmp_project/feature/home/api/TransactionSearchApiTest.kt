package com.example.my_kmp_project.feature.home.api

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 交易全文搜索 `GET /api/v1/search/transactions` 契约回归。
 *
 * 只断言请求形状（路径 / verb / query）+ 信封反序列化，不接 UI、不发网络。
 * 新接口不是旧 `GET /api/v1/transactions/search`（后者回裸 body）。
 */
class TransactionSearchApiTest {

    private fun client(raw: String): HomeRecordingApiClient {
        val c = HomeRecordingApiClient()
        c.stub(raw)
        return c
    }

    @Test
    fun searchPathIsTheNewFullTextRoute() {
        assertEquals("/api/v1/search/transactions", TransactionSearchPaths.SEARCH_TRANSACTIONS)
        // 绝不能落到旧接口（裸 body、只支持 q+limit）。
        assertFalse(TransactionSearchPaths.SEARCH_TRANSACTIONS == TransactionManagePaths.SEARCH)
    }

    @Test
    fun sortWhitelistMatchesBackend() {
        assertEquals("date_desc", TransactionSearchSorts.DATE_DESC)
        assertEquals("date_asc", TransactionSearchSorts.DATE_ASC)
        assertEquals("amount_desc", TransactionSearchSorts.AMOUNT_DESC)
        assertEquals("amount_asc", TransactionSearchSorts.AMOUNT_ASC)
    }

    @Test
    fun queryBuilderOmitsBlanksAndClampsSize() {
        assertEquals(
            mapOf("q" to "午饭", "size" to "10", "cursor" to "WzE3", "sort" to "date_desc"),
            transactionSearchQuery(q = " 午饭 ", size = 10, cursor = "WzE3", sort = "date_desc"),
        )
        // 空白 / null 一律省略（首页不传 cursor）。
        assertEquals(emptyMap(), transactionSearchQuery(q = "  ", type = null, cursor = null))
        // size 收进 1..100，避免必然的 400。
        assertEquals("1", transactionSearchQuery(size = 0)["size"])
        assertEquals("100", transactionSearchQuery(size = 1000)["size"])
    }

    @Test
    fun searchSendsGetWithAllSupportedQueryKeys() = runBlocking {
        val client = client("""{"code":0,"message":"success","data":{"items":[],"total":0}}""")
        TransactionSearchApi(client).search(
            q = "午饭",
            type = "expense",
            category = "餐饮",
            from = "2026-09-01",
            to = "2026-09-30",
            size = 10,
            cursor = "WzE3MzU2MDMyMDAwMDAsMl0",
            sort = "amount_desc",
        )
        val call = client.last
        assertEquals("GET", call.method)
        assertEquals("/api/v1/search/transactions", call.path)
        assertEquals(
            mapOf(
                "q" to "午饭",
                "type" to "expense",
                "category" to "餐饮",
                "from" to "2026-09-01",
                "to" to "2026-09-30",
                "size" to "10",
                "cursor" to "WzE3MzU2MDMyMDAwMDAsMl0",
                "sort" to "amount_desc",
            ),
            call.query,
        )
        // 不是旧接口的 limit/offset 方言。
        assertFalse(call.query.containsKey("limit"))
        assertFalse(call.query.containsKey("offset"))
    }

    @Test
    fun decodesFullPayloadWithHighlight() = runBlocking {
        val client = client(
            """
            {"code":0,"message":"success","data":{"items":[{"id":8,"user_id":"uuid-8",
            "type":"expense","category":"餐饮","amount":12.5,"date":"2026-09-28","note":"午饭",
            "highlight":{"note":["<em>午饭</em>"],"category":["<em>餐饮</em>"]}}],
            "total":42,"took_ms":7,"next_cursor":"WzE3MzU2MDMyMDAwMDAsMl0","degraded":false},
            "timestamp":1796951527}
            """.trimIndent(),
        )
        val response = TransactionSearchApi(client).search(
            q = "午饭",
            type = "expense",
            category = null,
            from = null,
            to = null,
            size = 20,
            sort = "date_desc",
        )
        assertTrue(response.isSuccess)
        val data = response.data!!
        assertEquals(42, data.total)
        assertEquals(7L, data.tookMs)
        assertEquals("WzE3MzU2MDMyMDAwMDAsMl0", data.nextCursor)
        assertFalse(data.degraded)
        val row = data.items.single()
        assertEquals(8, row.id)
        assertEquals("expense", row.type)
        assertEquals("餐饮", row.category)
        assertEquals(12.5, row.amount)
        assertEquals("2026-09-28", row.date)
        assertEquals("午饭", row.note)
        assertEquals(listOf("<em>午饭</em>"), row.highlight?.note)
        assertEquals(listOf("<em>餐饮</em>"), row.highlight?.category)
    }

    @Test
    fun decodesMissingHighlightAndEmptyItems() = runBlocking {
        val client = client(
            """
            {"code":0,"message":"success","data":{"items":[
            {"id":9,"user_id":"uuid-9","type":"income","category":"工资","amount":9000.0,
            "date":"2026-09-30","note":"九月"}],"total":1,"took_ms":3}}
            """.trimIndent(),
        )
        val response = TransactionSearchApi(client).search(
            q = "九月",
            type = null,
            category = null,
            from = null,
            to = null,
        )
        val data = response.data!!
        assertNull(data.items.single().highlight)
        assertNull(data.nextCursor)
        assertFalse(data.degraded)

        val emptyClient = client("""{"code":0,"message":"success","data":{"items":[],"total":0}}""")
        val empty = TransactionSearchApi(emptyClient).search(
            q = "不存在",
            type = null,
            category = null,
            from = null,
            to = null,
        )
        assertTrue(empty.isSuccess)
        assertTrue(empty.data!!.items.isEmpty())
        assertEquals(0, empty.data!!.total)
    }

    @Test
    fun decodesDegradedFlag() = runBlocking {
        val client = client(
            """{"code":0,"message":"success","data":{"items":[],"total":0,"took_ms":950,"degraded":true}}""",
        )
        val response = TransactionSearchApi(client).search(
            q = "午饭",
            type = null,
            category = null,
            from = null,
            to = null,
        )
        assertTrue(response.data!!.degraded)
        assertEquals(950L, response.data!!.tookMs)
    }
}
