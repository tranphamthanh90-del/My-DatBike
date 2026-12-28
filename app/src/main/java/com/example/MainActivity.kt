package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.BikeCommand
import com.example.model.MainTab
import com.example.ui.components.BluetoothStatusBanner
import com.example.ui.components.DatBikeBottomBar
import com.example.ui.components.DatBikeTopBar
import com.example.ui.screens.AdvancedDangerZoneScreen
import com.example.ui.screens.AlertsCenterSheet
import com.example.ui.screens.BleScannerSheet
import com.example.ui.screens.EditQuickModesSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyBikeScreen
import com.example.ui.screens.NavigationSyncSheet
import com.example.ui.screens.NfcAuthSheet
import com.example.ui.screens.PinVerificationDialog
import com.example.ui.screens.SettingsDetailSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BottomBarSurface
import com.example.ui.theme.DatBikeTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TerracottaGlowTop
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.DatBikeViewModel

class MainActivity : ComponentActivity() {
    private val incomingSharedText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractSharedDestination(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            DatBikeTheme {
                DatBikeApp(
                    sharedDestinationText = incomingSharedText.value,
                    onSharedDestinationConsumed = { incomingSharedText.value = null },
                    onKeepScreenOnChanged = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedDestination(intent)
    }

    private fun extractSharedDestination(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                incomingSharedText.value = shared
            }
        }
    }
}

@Composable
fun DatBikeApp(
    sharedDestinationText: String?,
    onSharedDestinationConsumed: () -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    viewModel: DatBikeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshBluetoothAndPermissions()
        if (viewModel.bleManager.hasBlePermissions() && uiState.showScannerSheet) {
            viewModel.bleManager.startScan()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshBluetoothAndPermissions()
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshBluetoothAndPermissions()
        if (viewModel.bleManager.isBluetoothEnabled.value && uiState.showScannerSheet) {
            viewModel.bleManager.startScan()
        }
    }

    val requestBlePermissions: () -> Unit = {
        permissionLauncher.launch(viewModel.bleManager.requiredPermissions())
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshBluetoothAndPermissions()
        }
    }

    val requestEnableBluetooth: () -> Unit = {
        if (!viewModel.bleManager.hasBlePermissions()) {
            requestBlePermissions()
        } else {
            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    // Consume shared destination from external Maps Share Intent
    LaunchedEffect(sharedDestinationText) {
        if (!sharedDestinationText.isNullOrBlank()) {
            viewModel.handleSharedDestinationText(sharedDestinationText)
            onSharedDestinationConsumed()
        }
    }

    // Refresh Bluetooth & notification state on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshBluetoothAndPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync keep screen on preference
    LaunchedEffect(uiState.settings.keepScreenOn) {
        onKeepScreenOnChanged(uiState.settings.keepScreenOn)
    }

    // Display transient feedback messages
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Navigate back from secondary tabs to Home
    BackHandler(enabled = uiState.selectedTab != MainTab.HOME) {
        viewModel.selectTab(MainTab.HOME)
    }

    val sendWithHaptic: (BikeCommand) -> Unit = { cmd ->
        if (uiState.settings.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        viewModel.requestCommandWithPinCheck(cmd)
    }

    Scaffold(
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceCardElevated,
                    contentColor = TextPrimary,
                    actionColor = ElectricCyan,
                )
            }
        },
        topBar = {
            if (!uiState.showAdvancedScreen) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerracottaGlowTop),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                    ) {
                        DatBikeTopBar(
                            bikeTitle = uiState.headerBikeTitle,
                            connectionState = uiState.connectionState,
                            rssi = uiState.rssi,
                            onBikeSelectorClick = { viewModel.openScannerSheet() },
                            onRssiClick = { viewModel.openScannerSheet() },
                        )
                        BluetoothStatusBanner(
                            hasPermissions = uiState.hasBlePermissions,
                            isBluetoothEnabled = uiState.isBluetoothEnabled,
                            onRequestPermission = requestBlePermissions,
                            onEnableBluetooth = requestEnableBluetooth,
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (!uiState.showAdvancedScreen) {
                DatBikeBottomBar(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = { viewModel.selectTab(it) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TerracottaGlowTop,
                            ObsidianBackground,
                            BottomBarSurface,
                        ),
                    ),
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (uiState.showAdvancedScreen) {
                AdvancedDangerZoneScreen(
                    uiState = uiState,
                    onBack = { viewModel.closeAdvancedScreen() },
                    onToggleWarrantySafeMode = { viewModel.setWarrantySafeMode(it) },
                    onToggleSpeedLimitMode = { viewModel.toggleSpeedLimitMode(it) },
                    onToggleEceMode = { viewModel.toggleEceMode(it) },
                    onRebootBike = { viewModel.executeRebootBike() },
                    onShutdownBms = { viewModel.executeShutdownBms() },
                    onToggleKeepOtaCheck = { viewModel.setKeepOtaCheck(it) },
                    onCheckFirmwareReadOnly = { viewModel.checkFirmwareReadOnly() },
                    onOpenBleProtocolConfig = { viewModel.openBleProtocolConfigSheet() },
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            } else {
                Crossfade(
                    targetState = uiState.selectedTab,
                    label = "main_tab_crossfade",
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                ) { tab ->
                    when (tab) {
                        MainTab.HOME -> HomeScreen(
                            uiState = uiState,
                            onCommand = sendWithHaptic,
                            onQuickActionClick = { action ->
                                if (uiState.settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                viewModel.handleQuickActionToggle(action)
                            },
                            onEditQuickModesClick = { viewModel.setEditQuickModesVisible(true) },
                            onConnectOrDisconnectClick = {
                                if (uiState.isConnected) {
                                    viewModel.disconnectBike()
                                } else {
                                    viewModel.openScannerSheet()
                                }
                            },
                            onToggleAutoUnlock = {
                                if (uiState.settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                viewModel.toggleAutoUnlockOnApproach()
                            },
                            onOpenMyBike = { viewModel.selectTab(MainTab.MY_BIKE) },
                            onOpenScanner = { viewModel.openScannerSheet() },
                            onOpenNavigation = { viewModel.openNavigationSheet() },
                            onAdvanceNavigation = { viewModel.advanceNavigationStep() },
                            onStopNavigation = { viewModel.stopNavigation() },
                            onOpenAlerts = { viewModel.openAlertsSheet() },
                            onDismissAlert = { viewModel.dismissAlert(it) },
                            onOpenNfcAuth = { viewModel.openNfcAuthSheet() },
                        )

                        MainTab.MY_BIKE -> MyBikeScreen(
                            uiState = uiState,
                            onCommand = sendWithHaptic,
                            onOpenScanner = { viewModel.openScannerSheet() },
                            onReadCharacteristic = { svc, ch -> viewModel.readCharacteristic(svc, ch) },
                            onToggleNotify = { svc, ch, en -> viewModel.toggleNotifications(svc, ch, en) },
                            onSendCustomHex = { hex, svc, ch ->
                                if (uiState.settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                viewModel.sendCustomHexCommand(hex, svc, ch)
                            },
                            onClearLogs = { viewModel.clearPacketLogs() },
                            onOpenNavigation = { viewModel.openNavigationSheet() },
                            onOpenAlerts = { viewModel.openAlertsSheet() },
                            onBondConnectedBike = {
                                uiState.connectedAddress?.let { addr ->
                                    viewModel.requestBondDevice(addr)
                                }
                            },
                            onSendAuthHandshake = { viewModel.sendAuthHandshakeNow() },
                            onScanAllGatt = { viewModel.scanAllGattCharacteristicsAndNotify() },
                            onCopyGattReport = {
                                val report = viewModel.buildGattDiagnosticReport()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("DatBike GATT Report", report))
                                viewModel.showToast("Đã sao chép cấu trúc ${uiState.discoveredServices.size} dịch vụ GATT vào bộ nhớ tạm")
                            },
                            onAssignCharacteristicRole = { svc, ch, role ->
                                viewModel.assignCharacteristicRole(svc, ch, role)
                            },
                            onOpenNfcAuth = { viewModel.openNfcAuthSheet() },
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onOpenSheet = { viewModel.openSettingsSheet(it) },
                            onSearchChange = { viewModel.updateSettingsSearch(it) },
                        )
                    }
                }
            }
        }
    }

    if (uiState.showScannerSheet) {
        BleScannerSheet(
            uiState = uiState,
            onDismiss = { viewModel.closeScannerSheet() },
            onToggleScan = { viewModel.toggleScan() },
            onToggleShowAll = { viewModel.toggleShowAllBleDevices(it) },
            onConnectDevice = { address, name -> viewModel.connectToDevice(address, name) },
            onBondDevice = { address -> viewModel.requestBondDevice(address) },
            onForgetBike = { address -> viewModel.forgetBike(address) },
            onOpenBleProtocolConfig = {
                viewModel.closeScannerSheet()
                viewModel.openBleProtocolConfigSheet()
            },
            onRequestPermissions = requestBlePermissions,
            onEnableBluetooth = requestEnableBluetooth,
        )
    }

    if (uiState.showNavigationSheet) {
        NavigationSyncSheet(
            uiState = uiState,
            onStartOrUpdate = { dest, maneuver, dist, road, append ->
                if (!uiState.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestNotificationPermission()
                }
                if (uiState.settings.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                viewModel.startOrUpdateNavigation(dest, maneuver, dist, road, append)
            },
            onNextStep = { viewModel.advanceNavigationStep() },
            onResyncNow = { viewModel.syncCurrentNavigationToBike() },
            onStopNavigation = { viewModel.stopNavigation() },
            onRequestNotificationPermission = requestNotificationPermission,
            onDismiss = { viewModel.closeNavigationSheet() },
        )
    }

    if (uiState.showAlertsSheet) {
        AlertsCenterSheet(
            uiState = uiState,
            onTriggerAlert = { type, title, msg, severity, valByte ->
                if (!uiState.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestNotificationPermission()
                }
                if (uiState.settings.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                viewModel.triggerAndSyncAlert(type, title, msg, severity, valByte)
            },
            onDismissAlert = { viewModel.dismissAlert(it) },
            onClearAll = { viewModel.clearAllAlerts() },
            onRequestNotificationPermission = requestNotificationPermission,
            onDismiss = { viewModel.closeAlertsSheet() },
        )
    }

    if (uiState.showEditQuickModesSheet) {
        EditQuickModesSheet(
            visibleQuickActions = uiState.settings.visibleQuickActions,
            onUpdateActions = { next ->
                viewModel.updateSettings { it.copy(visibleQuickActions = next) }
            },
            onDismiss = { viewModel.setEditQuickModesVisible(false) },
        )
    }

    if (uiState.showNfcAuthSheet) {
        NfcAuthSheet(
            uiState = uiState,
            onTagScanned = { scanned ->
                if (uiState.settings.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                viewModel.onNfcTagScanned(scanned)
            },
            onRegisterCard = { label -> viewModel.registerLastScannedNfcCard(label) },
            onSendCardToBike = { card -> viewModel.sendSavedNfcCardToBike(card) },
            onRemoveCard = { uid -> viewModel.removeNfcCard(uid) },
            onClearSessionAuth = { viewModel.clearNfcSessionAuth() },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onDismiss = { viewModel.closeNfcAuthSheet() },
        )
    }

    uiState.activeSettingsSheet?.let { sheetType ->
        SettingsDetailSheet(
            sheetType = sheetType,
            uiState = uiState,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onSaveProtocol = { viewModel.saveProtocolConfig(it) },
            onRenameBike = { name, model -> viewModel.renameActiveBike(name, model) },
            onResetAll = { viewModel.resetAllData() },
            onOpenQuickModesEditor = { viewModel.setEditQuickModesVisible(true) },
            onOpenNfcAuth = { viewModel.openNfcAuthSheet() },
            onDismiss = { viewModel.closeSettingsSheet() },
        )
    }

    uiState.pendingPinCommand?.let { pendingCmd ->
        PinVerificationDialog(
            command = pendingCmd,
            onConfirm = { enteredPin -> viewModel.confirmPinAndExecute(enteredPin) },
            onDismiss = { viewModel.dismissPinDialog() },
        )
    }
}
