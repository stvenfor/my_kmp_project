package com.example.my_kmp_project.feature.home

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 高亮片段安全解析契约：`<em>` 只作为**分段标记**，绝不解释成 HTML。
 */
class TransactionSearchHighlightTest {

    private val style = SpanStyle(fontWeight = FontWeight.Bold)

    @Test
    fun parsesEmMarkersIntoSpanSegments() {
        val parsed = highlightAnnotatedString(listOf("我吃了<em>午饭</em>"), style)!!
        assertEquals("我吃了午饭", parsed.text)
        val span = parsed.spanStyles.single()
        assertEquals(3, span.start)
        assertEquals(5, span.end)
        assertEquals(style, span.item)
    }

    @Test
    fun neverInterpretsOtherTagsAsHtml() {
        val parsed = highlightAnnotatedString(listOf("<b>午饭</b>"), style)!!
        assertEquals("<b>午饭</b>", parsed.text)
        assertTrue(parsed.spanStyles.isEmpty())
    }

    @Test
    fun joinsMultipleFragmentsBeforeParsing() {
        val parsed = highlightAnnotatedString(listOf("<em>午", "饭</em>"), style)!!
        assertEquals("午饭", parsed.text)
        val span = parsed.spanStyles.single()
        assertEquals(0, span.start)
        assertEquals(2, span.end)
    }

    @Test
    fun returnsNullWhenNothingToRender() {
        assertNull(highlightAnnotatedString(null, style))
        assertNull(highlightAnnotatedString(emptyList(), style))
        assertNull(highlightAnnotatedString(listOf("   "), style))
        assertNull(highlightAnnotatedString(listOf("<em></em>"), style))
    }
}
