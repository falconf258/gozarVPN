package app.gozarvpn.android

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.gozarvpn.android.core.ProxyCores
import app.gozarvpn.android.data.AppUpdate
import app.gozarvpn.android.ui.*
import app.gozarvpn.android.vpn.GozarVpnService
import app.gozarvpn.android.vpn.VpnStatus

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app.gozarvpn.android.data.CrashLog.install(this)
        if (savedInstanceState == null && app.gozarvpn.android.data.CrashLog.report(this))
            vm.showMessage("برنامه دفعه‌ی قبل ناگهان بسته شد. دلیلش در تب «لاگ» آمده؛ اگر خواستید آن را کپی کنید و بفرستید.")
        handleIntent(intent)
        setContent {
            val theme = vm.repo.state.collectAsState().value.settings.uiTheme
            GozarTheme(theme) {
                // system bars follow the theme (Android 15+ draws edge to edge and ignores this)
                val bars = LocalPalette.current
                SideEffect {
                    @Suppress("DEPRECATION") window.statusBarColor = bars.bg.toArgb()
                    @Suppress("DEPRECATION") window.navigationBarColor = bars.nav.copy(alpha = 1f).toArgb()
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Root()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** The "new version" notice was tapped: open More, where the update row is. */
    private fun handleIntent(i: Intent?) {
        if (i?.getBooleanExtra(AppUpdate.EXTRA_OPEN_UPDATE, false) == true) { AppUpdate.openUpdate.value = true; i.removeExtra(AppUpdate.EXTRA_OPEN_UPDATE) }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Root() {
        val app by vm.state.collectAsStateWithLifecycle()
        val vpn by GozarVpnService.state.collectAsStateWithLifecycle()
        val busy by vm.busy.collectAsStateWithLifecycle()
        val message by vm.message.collectAsStateWithLifecycle()
        var tab by remember { mutableIntStateOf(0) }
        val snackbar = remember { SnackbarHostState() }

        val openUpdate by AppUpdate.openUpdate.collectAsStateWithLifecycle()
        LaunchedEffect(openUpdate) { if (openUpdate) { tab = 3; AppUpdate.openUpdate.value = false } }
        val openHome by vm.openHome.collectAsStateWithLifecycle()
        LaunchedEffect(openHome) { if (openHome) { tab = 0; vm.openHome.value = false } }
        LaunchedEffect(message) {
            message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
        }
        val installed = remember { runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "0" }
        // a system permission dialog is on screen: no update dialog on top of it
        var asking by remember { mutableStateOf(false) }
        var promptShown by remember { mutableStateOf(false) }
        var prompt by remember { mutableStateOf<String?>(null) }
        // "what's new" once after an update; on a fresh install the version is only recorded
        var whatsNew by remember { mutableStateOf<List<String>?>(null) }
        LaunchedEffect(Unit) {
            val seen = vm.repo.state.value.settings.lastSeenVersion
            if (seen == installed) return@LaunchedEffect
            val pi = packageManager.getPackageInfo(packageName, 0)
            val items = if (WhatsNew.shouldShow(seen, installed, pi.firstInstallTime == pi.lastUpdateTime))
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { WhatsNew.items(this@MainActivity, installed) } else emptyList()
            if (items.isEmpty()) vm.repo.updateSettings { it.copy(lastSeenVersion = installed) } else whatsNew = items
        }
        // On launch and whenever the app comes back to the front: GitHub is asked at most every
        // few hours (one small request, through the tunnel when GitHub is blocked); failures stay silent.
        val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(Unit) {
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                val s0 = vm.repo.state.value.settings
                // the version once found is installed now: no badge any more
                if (s0.updateLatest.isNotEmpty() && !AppUpdate.hasNewer(s0.updateLatest, installed)) { vm.repo.updateSettings { it.copy(updateLatest = "") }; AppUpdate.clearNotice(this@MainActivity) }
                if (s0.autoUpdateCheck && AppUpdate.needsCheck(s0.updateLastCheck, System.currentTimeMillis())) {
                    kotlinx.coroutines.delay(5000)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching { AppUpdate.check(this@MainActivity, GozarVpnService.state.value.socksPort ?: ProxyCores.socksPortFor(s0.engine), s0.updateBeta) }
                    }.onSuccess { f ->
                        promptShown = false // a fresh check may offer it again on this open
                        AppUpdate.found.value = f
                        vm.repo.updateSettings { it.copy(updateLatest = f?.version ?: "", updateLastCheck = System.currentTimeMillis()) }
                        // a status-bar notice too, once per version (only from this check on open)
                        if (f != null) AppUpdate.notifyNew(this@MainActivity, f.version)
                    }
                }
                val s = vm.repo.state.value.settings
                if (!promptShown && s.autoUpdateCheck && AppUpdate.shouldPrompt(s.updateLatest, installed, s.updateSkip)) prompt = s.updateLatest
            }
        }

        val startVpn: () -> Unit = { startService(Intent(this, GozarVpnService::class.java)) }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            asking = false
            if (it.resultCode == Activity.RESULT_OK) startVpn()
        }
        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asking = false }

        val onToggle: () -> Unit = {
            if (vpn.status == VpnStatus.Paused) {
                startService(Intent(this, GozarVpnService::class.java).setAction(GozarVpnService.ACTION_RESUME))
            } else if (vpn.status == VpnStatus.Connected || vpn.status == VpnStatus.Starting) {
                startService(Intent(this, GozarVpnService::class.java).setAction(GozarVpnService.ACTION_STOP))
            } else {
                if (Build.VERSION.SDK_INT >= 33) { asking = true; notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                val prepare = VpnService.prepare(this)
                if (prepare != null) { asking = true; permissionLauncher.launch(prepare) } else startVpn()
            }
        }

        // a running connect restarts with a fresh generation (same as a user-started connect)
        val onReconnect: () -> Unit = { if (vpn.status == VpnStatus.Connected) startVpn() }

        Backdrop(engineColors(app.settings.engine).first) {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                // a transparent container gives no content colour, so text fell back to black
                contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    NavigationBar(containerColor = LocalPalette.current.nav, tonalElevation = 0.dp) {
                        val items = listOf(
                            Triple("خانه", Icons.Filled.Home, 0), Triple("کانفیگ‌ها", Icons.AutoMirrored.Filled.List, 1),
                            Triple("لاگ", Icons.Filled.Menu, 2), Triple("بیشتر", Icons.Filled.Info, 3),
                        )
                        // a dot on More while a newer version is known (even after "later" or "don't show again")
                        val newer = AppUpdate.hasNewer(app.settings.updateLatest, installed)
                        for ((label, icon, i) in items) NavigationBarItem(
                            tab == i, { tab = i },
                            {
                                if (i == 3 && newer) androidx.compose.material3.BadgedBox(badge = { androidx.compose.material3.Badge() }) { Icon(icon, null) }
                                else Icon(icon, null)
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Orange, selectedTextColor = Orange, indicatorColor = Orange.copy(alpha = 0.16f),
                                unselectedIconColor = Muted, unselectedTextColor = Muted,
                            ),
                        )
                    }
                },
            ) { pad ->
                androidx.compose.animation.Crossfade(tab, label = "tab") { t ->
                    when (t) {
                        0 -> HomeScreen(vm, app, vpn, onToggle, onReconnect, Modifier.padding(pad)) { tab = 3 } // data usage is the first card in More
                        1 -> ConfigsHost(vm, app, busy, Modifier.padding(pad))
                        2 -> LogScreen(Modifier.padding(pad))
                        else -> MoreScreen(vm, app, vpn.status == VpnStatus.Connected, onReconnect, Modifier.padding(pad))
                    }
                }
            }
        }
        // shown once per session, never over a permission dialog or while a connection is starting
        val wn = whatsNew
        if (wn != null && !asking) WhatsNewDialog(installed, wn) {
            whatsNew = null
            vm.repo.updateSettings { it.copy(lastSeenVersion = installed) }
        }
        val p = prompt
        if (p != null && wn == null && !asking && vpn.status != VpnStatus.Starting) UpdateDialog(
            version = p,
            notes = AppUpdate.found.collectAsStateWithLifecycle().value?.takeIf { it.version == p }?.notes.orEmpty(),
            onUpdate = { promptShown = true; prompt = null; AppUpdate.startDownload.value = true; tab = 3 },
            onLater = { skip -> promptShown = true; prompt = null; if (skip) { vm.repo.updateSettings { it.copy(updateSkip = p) }; AppUpdate.clearNotice(this@MainActivity) } },
        )
    }
}
