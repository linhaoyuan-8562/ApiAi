package com.apiai.client.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apiai.client.R
import com.apiai.client.presentation.ClientViewModel
import com.apiai.client.ui.design.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import com.apiai.client.BuildConfig
import com.apiai.client.data.repository.Appearance

@Composable
internal fun Settings(
    vm: ClientViewModel,
    go: (String) -> Unit,
    announce: () -> Unit,
    onDataCleared: () -> Unit,
) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    var privacy by rememberSaveable { mutableStateOf(false) }
    ScrollingList(
        contentPadding = PaddingValues(PageSpace),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall) }
        item {
            Panel {
                Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
                ThemeOptions(theme, vm::theme)
            }
        }
        item {
            Panel {
                Text(stringResource(R.string.data_section), style = MaterialTheme.typography.titleMedium)
                Link(R.string.providers) { go("providers") }
                Link(R.string.privacy_rules) { privacy = true }
                Confirm(R.string.clear_history) { vm.clear(false) { go("history") } }
                Confirm(R.string.clear_data) {
                    vm.clear(true) {
                        onDataCleared()
                        go("onboarding")
                    }
                }
            }
        }
        item {
            Panel {
                Text(stringResource(R.string.about_section), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.version_label, BuildConfig.VERSION_NAME))
                Link(R.string.announcement, announce)
            }
        }
    }
    if (privacy) {
        AlertDialog(
            onDismissRequest = { privacy = false },
            title = { Text(stringResource(R.string.privacy_rules)) },
            text = {
                Text(stringResource(if (vm.demoEnabled) R.string.privacy else R.string.local_privacy),
                    Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = { Link(R.string.acknowledge) { privacy = false } },
        )
    }
}


@Composable
private fun ThemeOptions(theme: Appearance, select: (Appearance) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stack = maxWidth / LocalDensity.current.fontScale < 270.dp
        if (stack) {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Appearance.entries.forEach { option ->
                    ThemeOption(option, theme == option, { select(option) }, Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Appearance.entries.forEach { option ->
                    ThemeOption(option, theme == option, { select(option) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(option: Appearance, selected: Boolean, click: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val label = when (option) {
        Appearance.SYSTEM -> R.string.system
        Appearance.DARK -> R.string.dark
        Appearance.LIGHT -> R.string.light
    }
    Surface(
        modifier = modifier.heightIn(min = TouchTarget),
        shape = ShapeTokens.Small,
        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ) {
        Box(Modifier.selectable(selected, role = Role.RadioButton, onClick = click).padding(8.dp),
            contentAlignment = Alignment.Center) {
            Text(stringResource(label))
        }
    }
}
