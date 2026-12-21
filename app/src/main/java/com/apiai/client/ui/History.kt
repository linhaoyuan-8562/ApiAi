package com.apiai.client.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apiai.client.R
import com.apiai.client.presentation.ClientViewModel
import com.apiai.client.ui.design.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

@Composable
internal fun History(vm: ClientViewModel, go: (String) -> Unit) {
    val rows by vm.history.collectAsStateWithLifecycle()
    val query by vm.search.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val zone = remember { ZoneId.systemDefault() }
    val today = LocalDate.now(zone)
    val sections = remember(rows, today) {
        rows.groupBy { Instant.ofEpochMilli(it.updatedAt).atZone(zone).toLocalDate() == today }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.history), style = MaterialTheme.typography.titleLarge)
            Button(
                onClick = {
                    if (!vm.demoEnabled || active == null) go("providers") else vm.newChat { go("chat") }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = TouchTarget),
                shape = ShapeTokens.Pill,
            ) { Text(stringResource(R.string.new_chat)) }
            OutlinedTextField(query.first, vm::filter, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.search)) }, shape = ShapeTokens.Medium)
        }
        ScrollingList(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (rows.isEmpty()) {
                item { Text(stringResource(if (query.first.isBlank()) R.string.empty else R.string.empty_search)) }
            }
            sections.forEach { (recent, section) ->
                item(key = "group-$recent") {
                    Text(stringResource(if (recent) R.string.history_recent else R.string.history_earlier),
                        Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge)
                }
                items(section, key = { it.id }) { row ->
                    val selected = current?.id == row.id
                    var editing by rememberSaveable { mutableStateOf(false) }
                    var deleting by rememberSaveable { mutableStateOf(false) }
                    var menu by remember { mutableStateOf(false) }
                    Surface(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(Motion.List),
                            placementSpec = tween(Motion.List),
                            fadeOutSpec = tween(Motion.List),
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                        shape = ShapeTokens.Medium,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier.weight(1f)
                                    .selectable(selected = selected, role = Role.Button,
                                        onClick = { vm.open(row.id) { go("chat") } })
                                    .heightIn(min = TouchTarget).padding(12.dp),
                            ) {
                                Text(row.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleSmall)
                                Text(dateFormat.format(Date(row.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box {
                                IconButton(onClick = { menu = true }) {
                                    Icon(Icons.Default.MoreVert, stringResource(R.string.session_options))
                                }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.rename)) },
                                        onClick = { menu = false; editing = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.remove)) },
                                        onClick = { menu = false; deleting = true },
                                    )
                                }
                            }
                        }
                    }
                    if (deleting) {
                        AlertDialog(
                            onDismissRequest = { deleting = false },
                            title = { Text(stringResource(R.string.remove)) },
                            text = { Text(stringResource(R.string.irreversible)) },
                            dismissButton = { Link(R.string.cancel) { deleting = false } },
                            confirmButton = { Link(R.string.confirm) { deleting = false; vm.delete(row.id) } },
                        )
                    }
                    if (editing) {
                        var name by rememberSaveable { mutableStateOf(row.title) }
                        AlertDialog(
                            onDismissRequest = { editing = false },
                            title = { Text(stringResource(R.string.rename)) },
                            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
                            confirmButton = {
                                TextButton(onClick = { vm.rename(row.id, name); editing = false },
                                    enabled = name.isNotBlank()) { Text(stringResource(R.string.confirm)) }
                            },
                            dismissButton = { Link(R.string.cancel) { editing = false } },
                        )
                    }
                }
            }
            if (rows.size == query.second) item { Link(R.string.more, vm::more) }
            item { Link(R.string.settings) { go("settings") } }
        }
    }
}
