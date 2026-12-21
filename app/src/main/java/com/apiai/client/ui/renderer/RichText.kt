package com.apiai.client.ui.renderer

import android.content.ClipData
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.apiai.client.R
import com.apiai.client.ui.Link
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val keywords = Regex("""\b(val|var|fun|if|else|return|true|false|null|class|def|const|let)\b""")

@Composable
internal fun RichText(source: String, cache: RenderCache) {
    val blocks by produceState<List<Block>>(emptyList(), source) {
        value = withContext(Dispatchers.Default) { cache.blocks(source) }
    }
    val uri = LocalUriHandler.current
    var target by remember { mutableStateOf<String?>(null) }
    val accent = MaterialTheme.colorScheme.primary
    fun links(text: AnnotatedString) = buildAnnotatedString {
        append(text)
        text.getStringAnnotations("target", 0, text.length).forEach { annotation ->
            val style = TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline))
            addLink(LinkAnnotation.Clickable(annotation.item, style) { target = annotation.item },
                annotation.start, annotation.end)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is Block.Body -> SelectionContainer {
                    Text(links(block.text), style = if (block.heading) MaterialTheme.typography.titleLarge
                        else MaterialTheme.typography.bodyLarge)
                }
                is Block.Equation -> SelectionContainer {
                    Text(block.value, Modifier.horizontalScroll(rememberScrollState()),
                        fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium)
                }
                is Block.Table -> Column(Modifier.horizontalScroll(rememberScrollState())) {
                    block.rows.forEachIndexed { index, row ->
                        Row {
                            row.forEach { cell ->
                                SelectionContainer {
                                    Text(links(cell), Modifier.width(152.dp).padding(8.dp),
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
                is Block.CodeBlock -> CodePanel(block.code)
            }
        }
    }
    target?.let { url ->
        AlertDialog(
            onDismissRequest = { target = null },
            title = { Text(stringResource(R.string.open_link)) },
            text = { Text(url) },
            dismissButton = { Link(R.string.cancel) { target = null } },
            confirmButton = {
                Link(R.string.open) {
                    target = null
                    if (safeUrl(url)) runCatching { uri.openUri(url) }
                }
            },
        )
    }
}

@Composable
private fun CodePanel(code: String) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val primary = MaterialTheme.colorScheme.primary
    val highlighted = remember(code, primary) {
        buildAnnotatedString {
            append(code)
            keywords.findAll(code).forEach {
                addStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
            }
        }
    }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Link(R.string.copy_code) {
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("ApiAI", code))) }
            }
            SelectionContainer {
                Text(highlighted, Modifier.horizontalScroll(rememberScrollState()), fontFamily = FontFamily.Monospace)
            }
        }
    }
}
