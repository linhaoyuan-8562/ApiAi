package com.apiai.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.material3.*
import androidx.compose.foundation.background
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.apiai.client.ui.design.*
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.apiai.client.BuildConfig
import com.apiai.client.R
import com.apiai.client.presentation.ClientViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClientNavigation(vm: ClientViewModel) {
    val nav = rememberNavController()
    val start by vm.start.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messages = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.notice.collect { messages.showSnackbar(context.getString(it)) }
    }
    var showModels by rememberSaveable { mutableStateOf(false) }
    var manualAnnouncement by rememberSaveable { mutableStateOf(false) }
    var autoDismissed by rememberSaveable { mutableStateOf(false) }
    val unread by vm.announcementUnread.collectAsStateWithLifecycle()
    fun go(route: String) {
        if (route == "models") {
            showModels = true
            return
        }
        showModels = false
        if (route == nav.currentDestination?.route) return
        nav.navigate(route) {
            if (route == "chat" || route == "onboarding") {
                popUpTo(nav.graph.id)
            }
            launchSingleTop = true
        }
    }
    val destination by nav.currentBackStackEntryAsState()
    val route = destination?.destination?.route
    val automaticAnnouncement = unread && route == "chat" && !autoDismissed && !showModels
    if (manualAnnouncement || automaticAnnouncement) {
        Announcement {
            if (unread) vm.acknowledgeAnnouncement()
            autoDismissed = true
            manualAnnouncement = false
        }
    }
    if (showModels) {
        BoxWithConstraints {
            val modeledContent: @Composable () -> Unit = { Models(vm, ::go) }
            if (maxWidth >= ExpandedWidth) {
                Dialog(onDismissRequest = { showModels = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                    Surface(Modifier.widthIn(max = 460.dp).fillMaxWidth(.92f).heightIn(max = 560.dp),
                        shape = ShapeTokens.ExtraLarge, color = MaterialTheme.colorScheme.surface) {
                        modeledContent()
                    }
                }
            } else {
                ModalBottomSheet(onDismissRequest = { showModels = false }, shape = ShapeTokens.ExtraLarge) {
                    Box(Modifier.heightIn(max = 560.dp)) { modeledContent() }
                }
            }
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(messages) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        val modifier = Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()
        val back: (() -> Unit)? = if (nav.previousBackStackEntry == null) null else ({ nav.popBackStack(); Unit })
        val entry = start
        if (entry == null) {
            Box(modifier, contentAlignment = Alignment.Center) { Text(stringResource(R.string.loading)) }
        } else {
            NavHost(
                nav, entry, modifier,
                enterTransition = { fadeIn(tween(Motion.Route)) + slideInHorizontally(tween(Motion.Route)) { it / 32 } },
                exitTransition = { fadeOut(tween(Motion.Route)) + slideOutHorizontally(tween(Motion.Route)) { -it / 32 } },
                popEnterTransition = { fadeIn(tween(Motion.Route)) + slideInHorizontally(tween(Motion.Route)) { -it / 32 } },
                popExitTransition = { fadeOut(tween(Motion.Route)) + slideOutHorizontally(tween(Motion.Route)) { it / 32 } },
            ) {
                composable("onboarding") {
                    val busy by vm.busy.collectAsStateWithLifecycle()
                    DetailPage {
                        ScrollingList(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                            contentPadding = PaddingValues(24.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item { Text(stringResource(R.string.brand), style = MaterialTheme.typography.headlineSmall) }
                            if (vm.demoEnabled) item { Text(stringResource(R.string.mock_notice), color = MaterialTheme.colorScheme.primary) }
                            item {
                                Panel {
                                    Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.titleLarge)
                                    Text(stringResource(R.string.no_provider))
                                    Text(stringResource(R.string.qualification), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            item {
                                Text(stringResource(if (vm.demoEnabled) R.string.privacy else R.string.local_privacy))
                            }
                            if (!vm.demoEnabled) item { Link(R.string.providers) { go("providers") } }
                            if (vm.demoEnabled) item {
                                Button(enabled = !busy, onClick = { vm.connect { go("chat") } }) {
                                    Text(stringResource(if (busy) R.string.connecting_demo else R.string.enter))
                                }
                            }
                            item { Link(R.string.history) { go("history") } }
                            item { Link(R.string.settings) { go("settings") } }
                        }
                    }
                }
                composable("chat") {
                    ChatWorkspace(vm, ::go)
                }
                composable("history") {
                    DetailPage(back) { History(vm, ::go) }
                }
                composable("settings") {
                    DetailPage(back) {
                        Settings(vm, ::go, announce = { manualAnnouncement = true }, onDataCleared = {
                            autoDismissed = false
                            manualAnnouncement = false
                        })
                    }
                }
                composable("providers") {
                    DetailPage(back) { Providers(vm, ::go) }
                }
            }
        }
    }
}

@Composable
private fun ChatWorkspace(vm: ClientViewModel, go: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= ExpandedWidth) {
            Row {
                Surface(
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                        .width(SideWidth).fillMaxHeight(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = ShapeTokens.Large,
                ) { History(vm, go) }
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = ReadingWidth)) { Chat(vm, true, go) }
                }
            }
        } else {
            val drawer = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
            ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen, drawerContent = {
                ModalDrawerSheet(Modifier.widthIn(max = 320.dp).fillMaxWidth(.88f), drawerShape = ShapeTokens.ExtraLarge) {
                    History(vm) { route ->
                        scope.launch { drawer.close() }
                        go(route)
                    }
                }
            }) {
                Chat(vm, false) { route ->
                    if (route == "history") scope.launch { drawer.open() } else go(route)
                }
            }
        }
    }
}

@Composable
private fun DetailPage(back: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = DetailWidth).fillMaxWidth().fillMaxHeight()) {
            back?.let {
                IconButton(onClick = it, modifier = Modifier.padding(start = 8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

@Composable
internal fun SectionDivider() {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.width(40.dp).height(2.dp)
            .background(MaterialTheme.colorScheme.outlineVariant, ShapeTokens.Pill)
            .testTag("connection-divider"))
    }
}

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shape = ShapeTokens.Large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun Announcement(dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.announcement_title, BuildConfig.VERSION_NAME)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.announcement_layout))
                Text(stringResource(R.string.announcement_connections))
                Text(stringResource(R.string.announcement_summary))
            }
        },
        confirmButton = { Link(R.string.acknowledge, dismiss) },
    )
}

@Composable
internal fun Link(label: Int, click: () -> Unit) {
    TextButton(onClick = click, shape = ShapeTokens.Pill, modifier = Modifier.heightIn(min = TouchTarget)) { Text(stringResource(label)) }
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
