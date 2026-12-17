package id.antasari.p06.wargahub.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import id.antasari.p06.wargahub.WargaHubApp
import id.antasari.p06.wargahub.domain.User

data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Beranda", Icons.Default.Home),
    Tab("reports", "Laporan", Icons.AutoMirrored.Filled.Assignment),
    Tab("services", "Layanan", Icons.Default.SupportAgent),
    Tab("account", "Akun", Icons.Default.AccountCircle)
)

@Composable
fun WargaRoot(vm: AppViewModel, app: WargaHubApp) {
    val user by vm.session.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }
    key(user?.id ?: "guest") {
        if (user == null) GuestGraph(vm, snackbar) else MainGraph(user!!, vm, app, snackbar)
    }
}

@Composable
private fun GuestGraph(vm: AppViewModel, snackbar: SnackbarHostState) {
    val nav = rememberNavController()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.loginError.collectAsStateWithLifecycle()
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        NavHost(
            nav,
            startDestination = "welcome",
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable("welcome") { WelcomeScreen { nav.navigate("login") { launchSingleTop = true } } }
            composable("login") { LoginScreen(busy, error, vm::login) { nav.popBackStack() } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainGraph(
    user: User,
    vm: AppViewModel,
    app: WargaHubApp,
    snackbar: SnackbarHostState
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val rawFeed by vm.feed.collectAsStateWithLifecycle()
    val feed = if (rawFeed.owner == user.id) rawFeed else Feed(owner = user.id)
    val settings by vm.settings.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val settingsBusy by vm.settingsBusy.collectAsStateWithLifecycle()

    fun tab(route: String) {
        nav.navigate(route) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun add() {
        nav.navigate("form/0") { launchSingleTop = true }
    }

    fun open(id: Long) {
        nav.navigate("detail/$id") { launchSingleTop = true }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { if (tabs.any { it.route == route }) TopAppBar(title = { Text("WargaHub") }) },
        bottomBar = {
            if (tabs.any { it.route == route }) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = { tab(t.route) },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                        modifier = Modifier.testTag("nav_${t.route}")
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            nav,
            startDestination = "home",
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable("home") { HomeScreen(user, feed, ::add, { tab("reports") }, ::open, vm::refresh) }
            composable("reports") { ReportsScreen(user, feed, settings.newest, ::add, ::open, vm::refresh) }
            composable("services") { ServicesScreen() }
            composable("account") { AccountScreen(user, settings, settingsBusy, busy, vm, app.notifier) }
            composable(
                "form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { e ->
                val id = e.arguments?.getLong("id") ?: -1L
                val form: FormViewModel = viewModel(
                    viewModelStoreOwner = e,
                    key = "form_$id",
                    factory = SimpleFactory { FormViewModel(app, id) }
                )
                val state by form.ui.collectAsStateWithLifecycle()
                LaunchedEffect(state.done) {
                    if (state.done) {
                        vm.notify("Laporan tersimpan pada perangkat.")
                        nav.popBackStack()
                    }
                }
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Formulir") },
                            navigationIcon = {
                                IconButton(onClick = { nav.popBackStack() }, enabled = !state.busy) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
                                }
                            }
                        )
                    }
                ) { p ->
                    Box(Modifier.padding(p).consumeWindowInsets(p)) { FormScreen(id, state, form) }
                }
            }
            composable(
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { e ->
                val id = e.arguments?.getLong("id") ?: -1L
                val detail: DetailViewModel = viewModel(
                    viewModelStoreOwner = e,
                    key = "detail_$id",
                    factory = SimpleFactory { DetailViewModel(app, id) }
                )
                val state by detail.ui.collectAsStateWithLifecycle()
                val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                DisposableEffect(owner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) detail.reload()
                    }
                    owner.lifecycle.addObserver(observer)
                    onDispose { owner.lifecycle.removeObserver(observer) }
                }
                LaunchedEffect(state.deleted) {
                    if (state.deleted) {
                        vm.notify("Laporan dihapus.")
                        nav.popBackStack()
                    }
                }
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Laporan") },
                            navigationIcon = {
                                IconButton(onClick = { nav.popBackStack() }, enabled = !state.busy) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
                                }
                            }
                        )
                    }
                ) { p ->
                    Box(Modifier.padding(p).consumeWindowInsets(p)) {
                        DetailScreen(user, state, detail) {
                            nav.navigate("form/$it") { launchSingleTop = true }
                        }
                    }
                }
            }
        }
    }
}
