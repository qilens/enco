package com.encox3.manager

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.encox3.manager.service.HeadphoneMonitorService
import com.encox3.manager.ui.MainViewModel
import com.encox3.manager.ui.components.AppTab
import com.encox3.manager.ui.components.CircleIconButton
import com.encox3.manager.ui.components.FloatingBottomBar
import com.encox3.manager.ui.components.MyDevicesCircleButton
import com.encox3.manager.ui.screens.DevicesSheet
import com.encox3.manager.ui.screens.LiveScreen
import com.encox3.manager.ui.screens.SettingsSheet
import com.encox3.manager.ui.screens.SoundScreen
import com.encox3.manager.ui.screens.StatsScreen
import com.encox3.manager.ui.theme.AppPalette
import com.encox3.manager.ui.theme.AppThemes
import com.encox3.manager.ui.theme.EncoX3Theme
import com.encox3.manager.ui.theme.LocalAppPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBars(AppThemes.Ivory)

        setContent {
            val vm: MainViewModel = viewModel()
            val currentTheme by vm.theme.collectAsStateWithLifecycle()

            LaunchedEffect(currentTheme) {
                applySystemBars(currentTheme)
            }

            EncoX3Theme(palette = currentTheme) {
                EncoX3App(
                    vm = vm,
                    currentTheme = currentTheme,
                    onStartMonitorService = { HeadphoneMonitorService.start(this@MainActivity) }
                )
            }
        }
    }

    private fun applySystemBars(palette: AppPalette) {
        val colorInt = palette.canvas.toArgb()
        val style = if (palette.isDark) {
            SystemBarStyle.dark(colorInt)
        } else {
            SystemBarStyle.light(colorInt, colorInt)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

@Composable
private fun EncoX3App(
    vm: MainViewModel,
    currentTheme: AppPalette,
    onStartMonitorService: () -> Unit
) {
    val palette = LocalAppPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.onAppForeground()
                Lifecycle.Event.ON_STOP -> vm.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val tabs = AppTab.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val currentTab = tabs[pagerState.currentPage]
    var showSettings by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }

    val snapshot by vm.deviceSnapshot.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val selectedRange by vm.selectedRange.collectAsStateWithLifecycle()
    val deviceScopeIndex by vm.deviceScopeIndex.collectAsStateWithLifecycle()
    val presets by vm.allPresets.collectAsStateWithLifecycle()
    val selectedPresetId by vm.selectedPresetId.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val dualConnect by vm.dualConnect.collectAsStateWithLifecycle()
    val lhdcEnabled by vm.lhdcEnabled.collectAsStateWithLifecycle()
    val gameMode by vm.gameMode.collectAsStateWithLifecycle()
    val lowLatency by vm.lowLatency.collectAsStateWithLifecycle()
    val gameShooterSound by vm.gameShooterSound.collectAsStateWithLifecycle()
    val autoTracking by vm.autoTracking.collectAsStateWithLifecycle()
    val trackOnConnect by vm.trackOnConnect.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.onPermissionsReady()
        onStartMonitorService()
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val missing = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            vm.onPermissionsReady()
            onStartMonitorService()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist top bar: [My Devices] ... [Refresh] [Settings]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MyDevicesCircleButton(onClick = { showDevices = true })

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIconButton(
                        icon = Icons.Rounded.Refresh,
                        onClick = { vm.refreshDevice() }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    CircleIconButton(
                        icon = Icons.Rounded.Settings,
                        onClick = { showSettings = true }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (tabs[page]) {
                    AppTab.LIVE -> LiveScreen(
                        snapshot = snapshot,
                        dualConnect = dualConnect,
                        lhdcEnabled = lhdcEnabled,
                        gameMode = gameMode,
                        lowLatency = lowLatency,
                        gameShooterSound = gameShooterSound,
                        onSelectAnc = { vm.setAncMode(it) },
                        onSelectAncLevel = { vm.setAncLevel(it) },
                        onToggleVocalEnhance = { vm.toggleVocalEnhance() },
                        onSelectSpatialMode = { vm.setSpatialMode(it) },
                        onToggleDualConnect = { vm.toggleDualConnect() },
                        onToggleLhdc = { vm.toggleLhdc() },
                        onToggleGameMode = { vm.toggleGameMode() },
                        onToggleLowLatency = { vm.toggleLowLatency() },
                        onSelectGameShooterSound = { vm.setGameShooterSound(it) },
                        onTapHero = { vm.refreshDevice() }
                    )
                    AppTab.STATS -> StatsScreen(
                        stats = stats,
                        selectedRange = selectedRange,
                        onSelectRange = { vm.setRange(it) }
                    )
                    AppTab.SOUND -> SoundScreen(
                        presets = presets,
                        selectedPresetId = selectedPresetId,
                        favorites = favorites,
                        onSelectPreset = { vm.selectPreset(it) },
                        onToggleFavorite = { vm.toggleFavorite(it) },
                        onAddCustomPreset = { vm.addCustomPreset() },
                        onDeleteCustomPreset = { vm.deleteCustomPreset(it) },
                        onUpdateEqBand = { id, idx, v -> vm.updateCustomEqBand(id, idx, v) }
                    )
                }
            }
        }

        FloatingBottomBar(
            currentTab = currentTab,
            pagePosition = pagerState.currentPage + pagerState.currentPageOffsetFraction,
            onSelect = { tab ->
                val target = tabs.indexOf(tab)
                if (target != pagerState.currentPage) {
                    scope.launch { pagerState.animateScrollToPage(target) }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }

    if (showSettings) {
        SettingsSheet(
            snapshot = snapshot,
            currentTheme = currentTheme,
            autoTracking = autoTracking,
            trackOnConnect = trackOnConnect,
            onToggleAutoTracking = { vm.toggleAutoTracking() },
            onSelectTrackOnConnect = { vm.setTrackOnConnect(it) },
            onSelectTheme = { vm.selectTheme(it) },
            onDismiss = { showSettings = false }
        )
    }

    if (showDevices) {
        DevicesSheet(
            snapshot = snapshot,
            deviceScopeIndex = deviceScopeIndex,
            onSelectDevice = { vm.selectDevice(it) },
            onSelectAllScope = { vm.setDeviceScope(1) },
            onSelectEncoScope = { vm.setDeviceScope(0) },
            onDismiss = { showDevices = false }
        )
    }
}
