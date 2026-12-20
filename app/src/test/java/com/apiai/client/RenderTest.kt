package com.apiai.client

import com.apiai.client.ui.renderer.Block
import com.apiai.client.ui.renderer.formula
import com.apiai.client.ui.renderer.parseBlocks
import com.apiai.client.ui.renderer.safeUrl
import org.junit.Assert.*
import org.junit.Test

class RenderTest {
    @Test fun markupAndEquations() {
        val content = """
            # 标题

            **文字** 与 ${'$'}x^2$

            | 一 | 二 |
            |---|---|
            | 甲 | 乙 |

            ```kotlin
            val a = true
            ```

            $$
            \frac{1}{2}
            $$
        """.trimIndent()
        val blocks = parseBlocks(content)
        assertTrue((blocks[0] as Block.Body).heading)
        assertEquals("文字 与 x²", (blocks[1] as Block.Body).text.text)
        assertEquals("乙", (blocks[2] as Block.Table).rows.last().last().text)
        assertEquals("val a = true", (blocks[3] as Block.CodeBlock).code)
        assertEquals("(1)⁄(2)", (blocks[4] as Block.Equation).value)
        assertEquals("√(π)", formula("\\sqrt{\\pi}"))
        assertNull(formula("\\unknown{x}"))
    }

    @Test fun linksRequireExplicitWebDestination() {
        assertTrue(safeUrl("https://example.org/a"))
        listOf("javascript:alert(1)", "file:///tmp/x", "https://name@example.org", "intent://test").forEach {
            assertFalse(safeUrl(it))
        }
        val block = parseBlocks("[链接](https://example.org) ![图片](https://example.org/image)").first() as Block.Body
        assertEquals(1, block.text.getStringAnnotations("target", 0, block.text.length).size)
    }
}
