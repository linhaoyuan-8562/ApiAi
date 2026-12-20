package com.apiai.client.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.apiai.client.data.database.expired
import com.apiai.client.BuildConfig
import com.apiai.client.R
import com.apiai.client.data.repository.Appearance
import com.apiai.client.presentation.ClientViewModel
import java.text.DateFormat
import java.util.Date

@Composable
internal fun ClientNavigation(vm: ClientViewModel) {
    val nav = rememberNavController()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val start by vm.start.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messages = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.notice.collect { messages.showSnackbar(context.getString(it)) }
    }
    fun go(route: String) {
        nav.navigate(route) {
            if (route == "chat" || route == "onboarding") {
                popUpTo(nav.graph.id)
            }
            launchSingleTop = true
        }
    }
    val destination by nav.currentBackStackEntryAsState()
    val route = destination?.destination?.route
    Scaffold(
        snackbarHost = { SnackbarHost(messages) },
        topBar = {
            if (route != null && route != "chat" && route != "onboarding" && nav.previousBackStackEntry != null) {
                IconButton(onClick = { nav.popBackStack() }, modifier = Modifier.statusBarsPadding()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding).imePadding().fillMaxSize()
        val entry = start
        if (entry == null) {
            Box(modifier, contentAlignment = Alignment.Center) { Text(stringResource(R.string.loading)) }
        } else {
            NavHost(nav, entry, modifier) {
                composable("onboarding") {
                    ScrollingList(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        contentPadding = PaddingValues(24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item { Text(stringResource(R.string.brand), style = MaterialTheme.typography.headlineSmall) }
                        item { Text(stringResource(R.string.mock_notice), color = MaterialTheme.colorScheme.primary) }
                        item { Text(stringResource(R.string.no_provider)) }
                        item { Text(stringResource(R.string.privacy)) }
                        item {
                            Button(enabled = !busy, onClick = { vm.connect { go("chat") } }) {
                                Text(stringResource(if (busy) R.string.connecting_demo else R.string.enter))
                            }
                        }
                        item { Link(R.string.history) { go("history") } }
                        item { Link(R.string.settings) { go("settings") } }
                    }
                }
                composable("chat") {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val expanded = maxWidth >= 840.dp
                        Row {
                            if (expanded) Surface(
                                modifier = Modifier.width(300.dp).fillMaxHeight(),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) { History(vm, ::go) }
                            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                                Box(Modifier.widthIn(max = 840.dp)) { Chat(vm, expanded, ::go) }
                            }
                        }
                    }
                }
                composable("history") { History(vm, ::go) }
                composable("settings") { Settings(vm, ::go) }
                composable("models") { Models(vm, ::go) }
                composable("providers") { Providers(vm, ::go) }
            }
        }
    }
}

@Composable
internal fun Link(label: Int, click: () -> Unit) {
    TextButton(onClick = click, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(label)) }
}

@Composable
internal fun Confirm(label: Int, explanation: Int = R.string.irreversible, accept: () -> Unit) {
    var show by rememberSaveable { mutableStateOf(false) }
    Link(label) { show = true }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(stringResource(label)) },
        text = { Text(stringResource(explanation)) },
        dismissButton = { Link(R.string.cancel) { show = false } },
        confirmButton = { Link(R.string.confirm) { show = false; accept() } },
    )
}

@Composable
internal fun History(vm: ClientViewModel, go: (String) -> Unit) {
    val rows by vm.history.collectAsStateWithLifecycle()
    val query by vm.search.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    ScrollingList(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text(stringResource(R.string.history), style = MaterialTheme.typography.titleLarge) }
        item {
            Link(R.string.new_chat) {
                if (active == null) go("providers") else vm.newChat { go("chat") }
            }
        }
        item {
            OutlinedTextField(query.first, vm::filter, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.search)) }, singleLine = true)
        }
        if (rows.isEmpty()) item { Text(stringResource(R.string.empty)) }
        items(rows, key = { it.id }) { row ->
            var editing by rememberSaveable { mutableStateOf(false) }
            Card(
                onClick = { vm.open(row.id) { go("chat") } },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(row.title, style = MaterialTheme.typography.titleMedium)
                    Text(dateFormat.format(Date(row.updatedAt)), style = MaterialTheme.typography.bodySmall)
                    FlowRow {
                        Link(R.string.rename) { editing = true }
                        Confirm(R.string.remove) { vm.delete(row.id) }
                    }
                }
            }
            if (editing) {
                var name by rememberSaveable { mutableStateOf(row.title) }
                AlertDialog(
                    onDismissRequest = { editing = false },
                    title = { Text(stringResource(R.string.rename)) },
                    text = { OutlinedTextField(name, { name = it }, singleLine = true) },
                    confirmButton = {
                        TextButton(onClick = { vm.rename(row.id, name); editing = false }, enabled = name.isNotBlank()) {
                            Text(stringResource(R.string.confirm))
                        }
                    },
                    dismissButton = { Link(R.string.cancel) { editing = false } },
                )
            }
        }
        if (rows.size == query.second) item { Link(R.string.more, vm::more) }
        item { Link(R.string.settings) { go("settings") } }
    }
}

@Composable
private fun Settings(vm: ClientViewModel, go: (String) -> Unit) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    ScrollingList(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge) }
        item { Link(R.string.providers) { go("providers") } }
        item { Text(stringResource(R.string.theme)) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Appearance.entries.forEach { option ->
                    val label = when (option) {
                        Appearance.SYSTEM -> R.string.system
                        Appearance.DARK -> R.string.dark
                        Appearance.LIGHT -> R.string.light
                    }
                    FilterChip(theme == option, { vm.theme(option) }, { Text(stringResource(label)) })
                }
            }
        }
        item {
            Confirm(R.string.clear_history) {
                vm.clear(false) { go("history") }
            }
        }
        item { Confirm(R.string.clear_data) { vm.clear(true) { go("onboarding") } } }
        item { Text(stringResource(R.string.about, BuildConfig.VERSION_NAME)) }
        item { Text(stringResource(R.string.privacy)) }
    }
}

@Composable
private fun Models(vm: ClientViewModel, go: (String) -> Unit) {
    val active by vm.active.collectAsStateWithLifecycle()
    val models by vm.models.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val failed by vm.refreshFailed.collectAsStateWithLifecycle()
    val rows = models.filter { it.connectionId == active }
    ScrollingList(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.models), style = MaterialTheme.typography.titleLarge) }
        item { Link(if (refreshing) R.string.stop_refresh else R.string.refresh, vm::refresh) }
        if (active == null) item { Link(R.string.providers) { go("providers") } }
        else if (failed == active) item { Text(stringResource(R.string.refresh_error)) }
        if (rows.any { it.expired(System.currentTimeMillis()) }) item { Text(stringResource(R.string.stale)) }
        if (rows.isEmpty()) item { Text(stringResource(R.string.no_models)) }
        if (selected != null && rows.none { it.modelId == selected }) item { Text(stringResource(R.string.retired)) }
        items(rows, key = { it.modelId }) { model ->
            Card(modifier = Modifier.fillMaxWidth(), onClick = { vm.choose(model.modelId) { go("chat") } }) {
                Column(Modifier.padding(16.dp)) {
                    Text(model.label, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.text_only))
                    if (model.modelId == selected) Text(stringResource(R.string.current))
                }
            }
        }
    }
}

@Composable
private fun Providers(vm: ClientViewModel, go: (String) -> Unit) {
    val connections by vm.connections.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    ScrollingList(contentPadding = PaddingValues(16.dp)) {
        item { Text(stringResource(R.string.providers), style = MaterialTheme.typography.titleLarge) }
        item { Text(stringResource(R.string.no_provider)) }
        item { Link(R.string.add) { vm.connect { go("chat") } } }
        items(connections, key = { it.id }) { row ->
            Text(row.aliasLabel)
            if (row.id == active) Text(stringResource(R.string.current))
            FlowRow {
                if (row.id != active) Link(R.string.select) { vm.select(row.id) { go("models") } }
                else Link(R.string.models) { go("models") }
                Link(R.string.verify) { vm.verify(row.id) }
                Confirm(R.string.disconnect, R.string.keep_history) { vm.remove(row.id) }
            }
        }
    }
}
