package com.apiai.client.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apiai.client.R
import com.apiai.client.presentation.ClientViewModel
import com.apiai.client.ui.design.*
import androidx.compose.foundation.lazy.items
import com.apiai.client.data.database.expired

@Composable
internal fun Models(vm: ClientViewModel, go: (String) -> Unit) {
    val active by vm.active.collectAsStateWithLifecycle()
    val models by vm.models.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val failed by vm.refreshFailed.collectAsStateWithLifecycle()
    val rows = models.filter { it.connectionId == active }
    ScrollingList(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.models), style = MaterialTheme.typography.titleLarge) }
        if (active != null && vm.demoEnabled) {
            item { Link(if (refreshing) R.string.stop_refresh else R.string.refresh, vm::refresh) }
        }
        if (active == null) item { Link(R.string.providers) { go("providers") } }
        else if (failed == active) item { Text(stringResource(R.string.refresh_error)) }
        if (rows.any { it.expired(System.currentTimeMillis()) }) item { Text(stringResource(R.string.stale)) }
        if (rows.isEmpty()) item { Text(stringResource(R.string.no_models)) }
        if (selected != null && rows.none { it.modelId == selected }) item { Text(stringResource(R.string.retired)) }
        items(rows, key = { it.modelId }) { model ->
            Card(
                modifier = Modifier.fillMaxWidth().testTag("model-${model.modelId}"),
                shape = ShapeTokens.Medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (model.modelId == selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
                onClick = { vm.choose(model.modelId) { go("chat") } },
            ) {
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
internal fun Providers(vm: ClientViewModel, go: (String) -> Unit) {
    val connections by vm.connections.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    ScrollingList(contentPadding = PaddingValues(horizontal = PageSpace, vertical = 8.dp)) {
        item {
            Text(stringResource(R.string.providers), Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.titleLarge)
        }
        item {
            Panel {
                Text(stringResource(R.string.no_provider), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.qualification), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (vm.demoEnabled) Link(R.string.add) { vm.connect { go("chat") } }
            }
        }
        item(key = "connection-divider") { SectionDivider() }
        item(key = "saved-connections") {
            Panel {
                Text(stringResource(R.string.saved_connections), style = MaterialTheme.typography.titleMedium)
                if (connections.isEmpty()) {
                    Text(stringResource(R.string.no_saved_connections), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(connections, key = { it.id }) { row ->
            Spacer(Modifier.height(8.dp))
            Panel {
                Text(row.aliasLabel, style = MaterialTheme.typography.titleMedium)
                if (!vm.demoEnabled) Text(stringResource(R.string.archived_connection))
                if (vm.demoEnabled && row.id == active) Text(stringResource(R.string.current))
                FlowRow {
                    if (vm.demoEnabled) {
                        if (row.id != active) Link(R.string.select) { vm.select(row.id) { go("models") } }
                        else Link(R.string.models) { go("models") }
                        Link(R.string.verify) { vm.verify(row.id) }
                    }
                    Confirm(R.string.disconnect, R.string.keep_history) { vm.remove(row.id) }
                }
            }
        }
    }
}
