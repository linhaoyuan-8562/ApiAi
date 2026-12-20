package com.apiai.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.text.selection.SelectionContainer
import com.apiai.client.ui.renderer.RichText
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    val models by vm.models.collectAsStateWithLifecycle()
    val selectedConnection by vm.active.collectAsStateWithLifecycle()
    val conversation by vm.current.collectAsStateWithLifecycle()
    val active by vm.generating.collectAsStateWithLifecycle()
    val connections by vm.connections.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val row = conversation
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        val model = models.find { it.connectionId == row?.credentialId && it.modelId == row?.modelId }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (!expanded) IconButton(onClick = { go("history") }) {
                Icon(Icons.Default.Menu, stringResource(R.string.history))
            }
            TextButton(
                onClick = { go(if (selectedConnection == null) "providers" else "models") },
                modifier = Modifier.weight(1f),
            ) {
                Text(model?.label ?: stringResource(R.string.models), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.models))
            }
            IconButton(onClick = {
                if (selectedConnection == null) go("providers") else vm.newChat { go("chat") }
            }) { Icon(Icons.Default.Add, stringResource(R.string.new_chat)) }
            IconButton(onClick = { go("settings") }) {
                Icon(Icons.Default.Settings, stringResource(R.string.settings))
            }
        }
        if (row == null) {
            Link(R.string.providers) { go("providers") }
            return@Column
        }
        key(row.id) {
            val list = remember(messages, row.id) { messages.filter { it.conversationId == row.id } }
            val requested by vm.pageSize.collectAsStateWithLifecycle()
            val state = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val connected = connections.any { it.id == row.credentialId } && model != null
            val missingModel = selectedConnection == row.credentialId && model == null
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
                    ScrollingList(horizontalAlignment = Alignment.CenterHorizontally) {
                        item { Text(stringResource(R.string.welcome), style = MaterialTheme.typography.headlineSmall) }
                        item { Text(stringResource(R.string.start_demo), color = MaterialTheme.colorScheme.primary) }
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
                        Bubble(message)
                        if (editable && message == last && list.size >= 2) {
                            Replacement(list[1].approvedText) { mode, question ->
                                vm.send(row.id, question, mode, message.id)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                        enabled = editable, maxLines = 4,
                        placeholder = { Text(stringResource(R.string.hint)) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (draft.composition == null) send() }),
                    )
                    if (active == row.id) Link(R.string.stop, vm::stop)
                    else Button(onClick = ::send, enabled = editable && draft.text.isNotBlank()) {
                        Text(stringResource(R.string.send))
                    }
                }
            } else {
                Text(stringResource(if (missingModel) R.string.retired else R.string.readonly))
                Link(R.string.providers) { go("providers") }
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
private fun Bubble(message: Message) {
    val user = message.role == "USER"
    val colors = MaterialTheme.colorScheme
    val background = if (user) colors.primaryContainer else Color.Transparent
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (user) Alignment.End else Alignment.Start) {
        Column(Modifier.background(background, RoundedCornerShape(14.dp)).padding(12.dp)) {
            if (message.state == "COMPLETED") {
                if (user) SelectionContainer { Text(message.approvedText, color = colors.onPrimaryContainer) }
                else RichText(message.approvedText)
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
                    "REVIEWING" -> R.string.reviewing
                    "CANCELLED" -> R.string.cancelled
                    "INTERRUPTED" -> R.string.interrupted
                    "FILTERED" -> R.string.filtered
                    else -> R.string.failure
                }
                Text(stringResource(status))
            }
        }
    }
}
