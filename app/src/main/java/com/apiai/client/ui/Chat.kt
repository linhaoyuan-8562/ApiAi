package com.apiai.client.ui

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.apiai.client.ui.design.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.text.selection.SelectionContainer
import com.apiai.client.ui.renderer.RichText
import com.apiai.client.ui.renderer.RenderCache
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.ClipEntry
import android.content.ClipData
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apiai.client.R
import com.apiai.client.data.database.Message
import com.apiai.client.domain.engine.Mode
import com.apiai.client.presentation.ClientViewModel
import kotlinx.coroutines.launch

@Composable
internal fun Chat(vm: ClientViewModel, expanded: Boolean, go: (String) -> Unit) {
    val models by vm.conversationModels.collectAsStateWithLifecycle()
    val selectedConnection by vm.active.collectAsStateWithLifecycle()
    val conversation by vm.current.collectAsStateWithLifecycle()
    val active by vm.generating.collectAsStateWithLifecycle()
    val connections by vm.connections.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val row = conversation
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp).testTag("chat-column")) {
        val model = models.firstOrNull {
            vm.demoEnabled && it.connectionId == row?.credentialId && it.modelId == row?.modelId
        }
        Surface(color = MaterialTheme.colorScheme.surface, shape = ShapeTokens.Large,
            modifier = Modifier.fillMaxWidth().testTag("chat-top-bar")) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!expanded) IconButton(onClick = { go("history") }) {
                    Icon(Icons.Default.Menu, stringResource(R.string.history))
                }
                TextButton(
                    onClick = { go(if (!vm.demoEnabled || selectedConnection == null) "providers" else "models") },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(model?.label ?: stringResource(R.string.models), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.models))
                }
                IconButton(onClick = {
                    if (!vm.demoEnabled || selectedConnection == null) go("providers") else vm.newChat { go("chat") }
                }) { Icon(Icons.Default.Add, stringResource(R.string.new_chat)) }
                IconButton(onClick = { go("settings") }) {
                    Icon(Icons.Default.Settings, stringResource(R.string.settings))
                }
            }
        }
        if (row == null) {
            Column(Modifier.fillMaxWidth().padding(PageSpace)) {
                Text(stringResource(R.string.no_provider), style = MaterialTheme.typography.titleLarge)
                Link(R.string.providers) { go("providers") }
            }
            return@Column
        }
        key(row.id) {
            val list = remember(messages, row.id) { messages.filter { it.conversationId == row.id } }
            val requested by vm.pageSize.collectAsStateWithLifecycle()
            val anchor = remember { vm.scrollPosition(row.id) }
            val state = rememberLazyListState(anchor?.first ?: 0, anchor?.second ?: 0)
            DisposableEffect(row.id, state) {
                onDispose {
                    vm.recordScrollPosition(row.id, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
                }
            }
            val renderCache = remember { RenderCache() }
            val scope = rememberCoroutineScope()
            val connected = vm.demoEnabled && connections.any { it.id == row.credentialId } && model != null
            val missingModel = vm.demoEnabled && connections.any { it.id == row.credentialId } && model == null
            val editable = connected && active == null
            val last = list.firstOrNull()
            var draft by remember { mutableStateOf(TextFieldValue(row.draft, TextRange(row.draft.length))) }
            LaunchedEffect(row.draft, active) {
                if (row.draft.isEmpty() && active == null) draft = TextFieldValue("")
            }
            val away by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 100 } }
            LaunchedEffect(last?.id, last?.state) {
                if (!away && list.isNotEmpty()) state.scrollToItem(0)
            }
            if (list.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ScrollingList(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(PageSpace),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { Text(stringResource(R.string.welcome), style = MaterialTheme.typography.headlineSmall) }
                        item { Text(stringResource(R.string.example), style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            } else {
                ScrollingList(
                    Modifier.weight(1f).fillMaxWidth(), state = state, reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    items(list, key = { it.id }, contentType = { it.role }) { message ->
                        Column(Modifier.animateItem(fadeInSpec = tween(Motion.Message))) {
                            Bubble(message, renderCache)
                            if (editable && message == last && list.size >= 2) {
                                Replacement(list[1].approvedText) { mode, question ->
                                    vm.send(row.id, question, mode, message.id)
                                }
                            }
                        }
                    }
                    if (list.size == requested) item { Link(R.string.more, vm::earlier) }
                }
            }
            if (away && list.isNotEmpty()) {
                Link(R.string.bottom) { scope.launch { state.animateScrollToItem(0) } }
            }
            fun send() {
                if (editable && draft.text.isNotBlank()) {
                    vm.send(row.id, draft.text)
                    scope.launch { state.scrollToItem(0) }
                }
            }
            if (connected) {
                Surface(color = MaterialTheme.colorScheme.surface, shape = ShapeTokens.ExtraLarge,
                    modifier = Modifier.fillMaxWidth().testTag("chat-composer")) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            draft, {
                                if (draft.text != it.text) vm.draft(row.id, it.text)
                                draft = it
                            },
                            Modifier.weight(1f).heightIn(max = 140.dp).onPreviewKeyEvent {
                                if (draft.composition == null && it.key == Key.Enter &&
                                    !it.isShiftPressed && it.nativeKeyEvent.deviceId >= 0) {
                                    if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) send()
                                    true
                                } else false
                            },
                            enabled = editable, maxLines = 4, shape = ShapeTokens.ExtraLarge,
                            placeholder = { Text(stringResource(R.string.hint)) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { if (draft.composition == null) send() }),
                        )
                        val stopping = active == row.id
                        Button(
                            onClick = { if (stopping) vm.stop() else send() },
                            enabled = stopping || editable && draft.text.isNotBlank(),
                            shape = ShapeTokens.Pill,
                            modifier = Modifier.heightIn(min = TouchTarget),
                        ) {
                            AnimatedContent(stopping, transitionSpec = {
                                fadeIn(tween(Motion.Message)) togetherWith fadeOut(tween(Motion.Message))
                            }, label = "send") { generating ->
                                Text(stringResource(if (generating) R.string.stop else R.string.send))
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = PageSpace)) {
                    Text(stringResource(if (missingModel) R.string.retired else R.string.readonly))
                    Link(R.string.providers) { go("providers") }
                }
            }
        }
    }
}

@Composable
private fun Replacement(original: String, submit: (Mode, String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    FlowRow {
        Link(R.string.edit) { editing = true }
        Confirm(R.string.regenerate, R.string.replace) { submit(Mode.REGENERATE, original) }
    }
    if (editing) {
        var value by remember { mutableStateOf(original) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.edit)) },
            text = {
                Column {
                    Text(stringResource(R.string.replace))
                    OutlinedTextField(value, { value = it }, maxLines = 4)
                }
            },
            dismissButton = { Link(R.string.cancel) { editing = false } },
            confirmButton = {
                TextButton(onClick = { editing = false; submit(Mode.EDIT, value) }, enabled = value.isNotBlank()) {
                    Text(stringResource(R.string.confirm))
                }
            },
        )
    }
}

@Composable
private fun Bubble(message: Message, cache: RenderCache) {
    val user = message.role == "USER"
    val colors = MaterialTheme.colorScheme
    val background = if (user) colors.primaryContainer else colors.surface
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (user) Alignment.End else Alignment.Start) {
        Column(
            Modifier.fillMaxWidth(if (user) .85f else 1f)
                .background(background, ShapeTokens.Large).padding(16.dp),
        ) {
            if (message.state == "COMPLETED") {
                if (user) SelectionContainer { Text(message.approvedText, color = colors.onPrimaryContainer) }
                else {
                    if (message.approvedSummary != null || message.summaryUnavailableInChinese) {
                        SummaryDisclosure(message.approvedSummary)
                        Spacer(Modifier.height(8.dp))
                    }
                    RichText(message.approvedText, cache)
                }
                if (!user) {
                    val clipboard = LocalClipboard.current
                    val scope = rememberCoroutineScope()
                    Link(R.string.copy) {
                        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("ApiAI", message.approvedText))) }
                    }
                }
            } else {
                val status = when (message.state) {
                    "CONNECTING" -> R.string.connecting
                    "GENERATING" -> R.string.generating
                    "THINKING" -> R.string.thinking
                    "REVIEWING" -> R.string.reviewing
                    "CANCELLED" -> R.string.cancelled
                    "INTERRUPTED" -> R.string.interrupted
                    "FILTERED" -> R.string.filtered
                    else -> R.string.generation_failed
                }
                Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}


@Composable
private fun SummaryDisclosure(summary: String?) {
    if (summary == null) {
        Text(stringResource(R.string.summary_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    // Persist the expansion flag only. The approved text stays in Room.
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = ShapeTokens.Medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            Link(if (expanded) R.string.summary_collapse else R.string.summary_expand) {
                expanded = !expanded
            }
            if (expanded) SelectionContainer {
                Text(summary, Modifier.padding(bottom = 12.dp))
            }
        }
    }
}
