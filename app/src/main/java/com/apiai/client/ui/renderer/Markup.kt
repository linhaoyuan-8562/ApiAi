package com.apiai.client.ui.renderer

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import java.net.URI
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.*
import org.commonmark.parser.Parser

internal sealed interface Block {
    data class Body(val text: AnnotatedString, val heading: Boolean = false) : Block
    data class CodeBlock(val code: String) : Block
    data class Table(val rows: List<List<AnnotatedString>>) : Block
    data class Equation(val value: String) : Block
}

private val parser = Parser.builder().extensions(listOf(TablesExtension.create())).build()
private fun Node.children() = generateSequence(firstChild) { it.next }
private val inlineMath = Regex("""(?<!\$)\$([^\n$]+)\$(?!\$)""")

internal fun formula(source: String): String? {
    val symbols = mapOf("pi" to "π", "alpha" to "α", "beta" to "β", "theta" to "θ",
        "times" to "×", "div" to "÷", "pm" to "±", "le" to "≤", "ge" to "≥", "infty" to "∞")
    var result = source.trim()
    if (result.isBlank() || result.length > 1024) return null
    result = Regex("""\\([a-zA-Z]+)""").replace(result) { symbols[it.groupValues[1]] ?: it.value }
    result = Regex("""\\frac\{([^{}]+)}\{([^{}]+)}""").replace(result) { "(${it.groupValues[1]})⁄(${it.groupValues[2]})" }
    result = Regex("""\\sqrt\{([^{}]+)}""").replace(result) { "√(${it.groupValues[1]})" }
    result = Regex("""([_^])(?:\{([0-9]+)}|([0-9]))""").replace(result) {
        val digits = if (it.groupValues[1] == "^") "⁰¹²³⁴⁵⁶⁷⁸⁹" else "₀₁₂₃₄₅₆₇₈₉"
        (it.groupValues[2] + it.groupValues[3]).map { d -> digits[d.digitToInt()] }.joinToString("")
    }
    return result.takeUnless { s -> s.any { it in "\\{}^_" } }
}

internal fun safeUrl(value: String) = runCatching {
    val uri = URI(value)
    uri.scheme in setOf("http", "https") && uri.host != null && uri.userInfo == null
}.getOrDefault(false)

private fun Node.inline(): AnnotatedString {
    val builder = AnnotatedString.Builder()
    fun visit(node: Node, depth: Int) {
        require(depth <= 48)
        fun contents() = node.children().forEach { visit(it, depth + 1) }
        with(builder) {
            when (node) {
                is Text -> append(inlineMath.replace(node.literal) { formula(it.groupValues[1]) ?: it.value })
                is Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(node.literal) }
                is StrongEmphasis -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { contents() }
                is Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { contents() }
                is HardLineBreak, is SoftLineBreak -> append("\n")
                is HtmlInline -> append(node.literal)
                is Link -> {
                    val start = length
                    contents()
                    if (safeUrl(node.destination) && start < length) {
                        addStringAnnotation("target", node.destination, start, length)
                    }
                }
                else -> contents()
            }
        }
    }
    visit(this, 0)
    return builder.toAnnotatedString()
}

internal fun parseBlocks(source: String): List<Block> {
    val fallback = listOf(Block.Body(AnnotatedString(source)))
    if (source.length > 64000) return fallback
    return runCatching {
        val blocks = mutableListOf<Block>()
        fun visit(node: Node, depth: Int) {
            require(depth <= 48)
            when (node) {
                is FencedCodeBlock -> blocks.add(Block.CodeBlock(node.literal.trimEnd('\n')))
                is IndentedCodeBlock -> blocks.add(Block.CodeBlock(node.literal.trimEnd('\n')))
                is Heading -> blocks.add(Block.Body(node.inline(), true))
                is HtmlBlock -> blocks.add(Block.Body(AnnotatedString(node.literal)))
                is TableBlock -> {
                    val rows = node.children().flatMap { it.children() }
                        .map { row -> row.children().map { it.inline() }.toList() }.toList()
                    blocks.add(Block.Table(rows))
                }
                is Paragraph -> {
                    val text = node.inline()
                    val raw = text.text.trim()
                    if (raw.length >= 4 && raw.startsWith("$$") && raw.endsWith("$$")) {
                        blocks.add(Block.Equation(formula(raw.drop(2).dropLast(2)) ?: raw))
                    } else {
                        val prefix = if (node.parent is ListItem) "• " else ""
                        blocks.add(Block.Body(AnnotatedString(prefix) + text))
                    }
                }
                else -> node.children().forEach { visit(it, depth + 1) }
            }
        }
        visit(parser.parse(source), 0)
        blocks.ifEmpty { fallback }
    }.getOrDefault(fallback)
}
