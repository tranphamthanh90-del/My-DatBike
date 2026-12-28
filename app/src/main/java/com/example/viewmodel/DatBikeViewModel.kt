package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ble.DatBikeBleManager
import com.example.data.DatBikePreferencesRepository
import com.example.model.ActiveNavigationState
import com.example.model.AlertSeverity
import com.example.model.AppSettings
import com.example.model.BikeAlertItem
import com.example.model.BikeAlertType
import com.example.model.BikeCommand
import com.example.model.BleBondState
import com.example.model.BleConnectionState
import com.example.model.BlePacketLog
import com.example.model.BleProtocolConfig
import com.example.model.GattServiceInfo
import com.example.model.MainTab
import com.example.model.NavManeuver
import com.example.model.NavigationStep
import com.example.model.NfcTagScanResult
import com.example.model.QuickActionType
import com.example.model.SavedBikeProfile
import com.example.model.SavedNfcCard
import com.example.model.ScannedBleDevice
import com.example.model.TripRecord
import com.example.model.VehicleTelemetry
import com.example.nfc.DatBikeNfcHelper
import com.example.notifications.DatBikeNotificationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SettingsSheetType {
    SMART_KEY,
    AUTO_LOCK,
    VEHICLE_CONTROL,
    SECURITY,
    ALERTS,
    APP_PREFS,
    ADVANCED_BLE,
}

data class DatBikeUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val isBluetoothSupported: Boolean = true,
    val isBluetoothEnabled: Boolean = false,
    val hasBlePermissions: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isNfcSupported: Boolean = false,
    val isNfcEnabled: Boolean = false,
    val connectionState: BleConnectionState = BleConnectionState.DISCONNECTED,
    val bondState: BleBondState = BleBondState.NONE,
    val connectedAddress: String? = null,
    val connectedName: String? = null,
    val rssi: Int? = null,
    val bondedDevices: List<ScannedBleDevice> = emptyList(),
    val scannedDevices: List<ScannedBleDevice> = emptyList(),
    val showAllBleDevices: Boolean = false,
    val discoveredServices: List<GattServiceInfo> = emptyList(),
    val telemetry: VehicleTelemetry = VehicleTelemetry(),
    val packetLogs: List<BlePacketLog> = emptyList(),
    val savedBikes: List<SavedBikeProfile> = emptyList(),
    val activeBikeAddress: String? = null,
    val trips: List<TripRecord> = emptyList(),
    val savedNfcCards: List<SavedNfcCard> = emptyList(),
    val lastScannedNfcTag: NfcTagScanResult? = null,
    val nfcAuthenticatedUid: String? = null,
    val nfcAuthenticatedCardLabel: String? = null,
    val navigationState: ActiveNavigationState = ActiveNavigationState(),
    val alerts: List<BikeAlertItem> = emptyList(),
    val sharedDestinationDraft: String = "",
    val settings: AppSettings = AppSettings(),
    val settingsSearchQuery: String = "",
    val showScannerSheet: Boolean = false,
    val showNfcAuthSheet: Boolean = false,
    val showEditQuickModesSheet: Boolean = false,
    val showNavigationSheet: Boolean = false,
    val showAlertsSheet: Boolean = false,
    val showAdvancedScreen: Boolean = false,
    val activeSettingsSheet: SettingsSheetType? = null,
    val pendingPinCommand: BikeCommand? = null,
    val pendingNfcCommand: BikeCommand? = null,
    val snackbarMessage: String? = null,
) {
    val activeBikeProfile: SavedBikeProfile?
        get() = savedBikes.firstOrNull { it.address.equals(activeBikeAddress, ignoreCase = true) }
            ?: savedBikes.firstOrNull()

    val headerBikeTitle: String
        get() = connectedName
            ?: activeBikeProfile?.displayName
            ?: "Chưa kết nối xe"

    val isConnected: Boolean
        get() = connectionState == BleConnectionState.CONNECTED

    val isProtocolMatchedOnBike: Boolean
        get() = isConnected && discoveredServices.any { svc ->
            svc.uuid.equals(settings.protocolConfig.primaryServiceUuid.trim(), ignoreCase = true)
        }

    val unreadAlertsCount: Int
        get() = alerts.count { it.unread }
}

class DatBikeViewModel(application: Application) : AndroidViewModel(application) {
    val bleManager = DatBikeBleManager(application.applicationContext)
    val notificationHelper = DatBikeNotificationHelper(application.applicationContext)
    private val repository = DatBikePreferencesRepository(application.applicationContext)
    private val alertIdGen = AtomicLong(1L)
    private val stepIdGen = AtomicLong(1L)
    private val alertTimeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val lastAlertTimestampByType = mutableMapOf<BikeAlertType, Long>()

    private val _uiState = MutableStateFlow(
        DatBikeUiState(
            isBluetoothSupported = bleManager.isBluetoothSupported.value,
            isBluetoothEnabled = bleManager.isBluetoothEnabled.value,
            hasBlePermissions = bleManager.hasBlePermissions(),
            hasNotificationPermission = notificationHelper.hasNotificationPermission(),
            isNfcSupported = DatBikeNfcHelper.isNfcSupported(application.applicationContext),
            isNfcEnabled = DatBikeNfcHelper.isNfcEnabled(application.applicationContext),
        ),
    )
    val uiState: StateFlow<DatBikeUiState> = _uiState.asStateFlow()

    private var lastAutoTriggerMs = 0L
    private var sessionStartMs: Long = 0L
    private var sessionStartOdo: Int? = null
    private var sessionStartBattery: Int? = null
    private var sessionMaxSpeed: Float = 0f

    init {
        observeBleStreams()
        observePreferences()
        bleManager.onRssiUpdated = { liveRssi ->
            evaluateSmartKeyProximity(liveRssi)
        }
        bleManager.onDisconnectedCallback = {
            finalizeTripIfMoved()
            val settings = _uiState.value.settings
            if (settings.lockOnDisconnect) {
                bleManager.updateTelemetryLocally { it.copy(isLocked = true, isPowerOn = false) }
            }
            if (_uiState.value.telemetry.isPowerOn) {
                triggerAndSyncAlert(
                    type = BikeAlertType.ANTI_THEFT_DISCONNECT,
                    title = BikeAlertType.ANTI_THEFT_DISCONNECT.defaultTitleVi,
                    message = "Mất kết nối Bluetooth khi xe đang bật. Đã kích hoạt trạng thái khoá an toàn.",
                    severity = AlertSeverity.CRITICAL,
                    valueByte = 1,
                )
            }
        }
    }

    private fun observeBleStreams() {
        viewModelScope.launch {
            bleManager.isBluetoothSupported.collect { supported ->
                _uiState.update { it.copy(isBluetoothSupported = supported) }
            }
        }
        viewModelScope.launch {
            bleManager.isBluetoothEnabled.collect { enabled ->
                _uiState.update { it.copy(isBluetoothEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            bleManager.connectionState.collect { state ->
                _uiState.update { it.copy(connectionState = state) }
                if (state == BleConnectionState.CONNECTED) {
                    sessionStartMs = System.currentTimeMillis()
                    sessionStartOdo = _uiState.value.telemetry.odoKm
                    sessionStartBattery = _uiState.value.telemetry.batteryPercent
                    sessionMaxSpeed = 0f
                    val addr = bleManager.connectedDeviceAddress.value
                    val name = bleManager.connectedDeviceName.value
                    if (addr != null) {
                        val existing = _uiState.value.savedBikes.firstOrNull {
                            it.address.equals(addr, ignoreCase = true)
                        }
                        repository.saveBikeProfile(
                            SavedBikeProfile(
                                address = addr,
                                displayName = existing?.displayName ?: (name ?: "Dat Bike Quantum"),
                                modelName = existing?.modelName ?: inferModelName(name),
                                lastConnectedEpochMs = System.currentTimeMillis(),
                            ),
                            makeActive = true,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            bleManager.connectedDeviceAddress.collect { addr ->
                _uiState.update { it.copy(connectedAddress = addr) }
            }
        }
        viewModelScope.launch {
            bleManager.connectedDeviceName.collect { name ->
                _uiState.update { it.copy(connectedName = name) }
            }
        }
        viewModelScope.launch {
            bleManager.rssi.collect { rssi ->
                _uiState.update { it.copy(rssi = rssi) }
            }
        }
        viewModelScope.launch {
            bleManager.bondState.collect { bond ->
                _uiState.update { it.copy(bondState = bond) }
            }
        }
        viewModelScope.launch {
            bleManager.bondedDevices.collect { bonded ->
                _uiState.update { it.copy(bondedDevices = bonded) }
            }
        }
        viewModelScope.launch {
            bleManager.scannedDevices.collect { devices ->
                _uiState.update { it.copy(scannedDevices = devices) }
            }
        }
        viewModelScope.launch {
            bleManager.discoveredServices.collect { services ->
                _uiState.update { it.copy(discoveredServices = services) }
            }
        }
        viewModelScope.launch {
            bleManager.telemetry.collect { telemetry ->
                telemetry.speedKmh?.let { spd ->
                    if (spd > sessionMaxSpeed) sessionMaxSpeed = spd
                }
                if (sessionStartOdo == null && telemetry.odoKm != null) {
                    sessionStartOdo = telemetry.odoKm
                }
                if (sessionStartBattery == null && telemetry.batteryPercent != null) {
                    sessionStartBattery = telemetry.batteryPercent
                }
                _uiState.update { it.copy(telemetry = telemetry) }
                evaluateTelemetryAlerts(telemetry)
            }
        }
        viewModelScope.launch {
            bleManager.packetLogs.collect { logs ->
                _uiState.update { it.copy(packetLogs = logs) }
            }
        }
        viewModelScope.launch {
            bleManager.statusMessage.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _uiState.update { it.copy(snackbarMessage = msg) }
                    bleManager.clearStatusMessage()
                }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                bleManager.updateProtocolConfig(settings.protocolConfig)
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            repository.savedBikesFlow.collect { bikes ->
                _uiState.update { it.copy(savedBikes = bikes) }
            }
        }
        viewModelScope.launch {
            repository.activeBikeAddressFlow.collect { addr ->
                _uiState.update { it.copy(activeBikeAddress = addr) }
            }
        }
        viewModelScope.launch {
            repository.tripsFlow.collect { trips ->
                _uiState.update { it.copy(trips = trips) }
            }
        }
        viewModelScope.launch {
            repository.savedNfcCardsFlow.collect { cards ->
                _uiState.update { it.copy(savedNfcCards = cards) }
            }
        }
    }

    private fun evaluateSmartKeyProximity(liveRssi: Int) {
        val state = _uiState.value
        if (!state.isConnected) return
        val settings = state.settings
        val now = System.currentTimeMillis()
        if (now - lastAutoTriggerMs < 8_000L) return

        val shouldAutoUnlock = settings.smartKeyEnabled || settings.autoUnlockOnApproach
        if (shouldAutoUnlock && state.telemetry.isLocked && liveRssi >= settings.smartKeyUnlockRssi) {
            lastAutoTriggerMs = now
            executeBikeCommand(BikeCommand.UNLOCK)
            showToast("SmartKey: Tự động mở khoá ($liveRssi dBm)")
        } else if (
            (settings.smartKeyEnabled || settings.autoLockEnabled) &&
            !state.telemetry.isLocked &&
            !state.telemetry.isPowerOn &&
            liveRssi <= settings.smartKeyLockRssi
        ) {
            lastAutoTriggerMs = now
            executeBikeCommand(BikeCommand.LOCK)
            showToast("SmartKey: Tự động khoá xe ($liveRssi dBm)")
        }
    }

    private fun finalizeTripIfMoved() {
        val startOdo = sessionStartOdo ?: return
        val endOdo = _uiState.value.telemetry.odoKm ?: return
        val deltaKm = (endOdo - startOdo).toFloat()
        if (deltaKm > 0.1f && sessionStartMs > 0L) {
            val durationMin = ((System.currentTimeMillis() - sessionStartMs) / 60_000L)
                .toInt()
                .coerceAtLeast(1)
            val batDelta = ((sessionStartBattery ?: 0) - (_uiState.value.telemetry.batteryPercent ?: 0))
                .coerceAtLeast(0)
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(sessionStartMs))
            viewModelScope.launch {
                repository.addTripRecord(
                    TripRecord(
                        id = System.currentTimeMillis(),
                        startTimeLabel = timeStr,
                        durationMinutes = durationMin,
                        distanceKm = deltaKm,
                        maxSpeedKmh = sessionMaxSpeed,
                        batteryDeltaPercent = batDelta,
                    ),
                )
            }
        }
        sessionStartMs = 0L
        sessionStartOdo = null
        sessionStartBattery = null
    }

    fun refreshBluetoothAndPermissions() {
        bleManager.refreshAdapterState()
        bleManager.refreshBondedDevices()
        val appCtx = getApplication<Application>().applicationContext
        _uiState.update {
            it.copy(
                hasBlePermissions = bleManager.hasBlePermissions(),
                hasNotificationPermission = notificationHelper.hasNotificationPermission(),
                isBluetoothEnabled = bleManager.isBluetoothEnabled.value,
                isBluetoothSupported = bleManager.isBluetoothSupported.value,
                isNfcSupported = DatBikeNfcHelper.isNfcSupported(appCtx),
                isNfcEnabled = DatBikeNfcHelper.isNfcEnabled(appCtx),
            )
        }
    }

    private fun evaluateTelemetryAlerts(telemetry: VehicleTelemetry) {
        val state = _uiState.value
        if (!state.isConnected) return
        val settings = state.settings
        val now = System.currentTimeMillis()
        val cooldownMs = 60_000L

        telemetry.batteryPercent?.let { soc ->
            if (!telemetry.isCharging && soc <= settings.lowBatteryAlertPercent) {
                val last = lastAlertTimestampByType[BikeAlertType.LOW_BATTERY] ?: 0L
                if (now - last > cooldownMs) {
                    lastAlertTimestampByType[BikeAlertType.LOW_BATTERY] = now
                    triggerAndSyncAlert(
                        type = BikeAlertType.LOW_BATTERY,
                        title = "Pin yếu còn $soc%",
                        message = "Mức pin thấp hơn ngưỡng ${settings.lowBatteryAlertPercent}%. Hãy tìm trạm sạc sớm.",
                        severity = if (soc <= 10) AlertSeverity.CRITICAL else AlertSeverity.WARNING,
                        valueByte = soc,
                    )
                }
            }
        }

        telemetry.batteryTempC?.let { temp ->
            if (temp >= settings.highTempAlertC) {
                val last = lastAlertTimestampByType[BikeAlertType.HIGH_TEMP] ?: 0L
                if (now - last > cooldownMs) {
                    lastAlertTimestampByType[BikeAlertType.HIGH_TEMP] = now
                    triggerAndSyncAlert(
                        type = BikeAlertType.HIGH_TEMP,
                        title = "Nhiệt độ pin cao (${temp.toInt()}°C)",
                        message = "Vượt ngưỡng ${settings.highTempAlertC}°C. Giảm tốc độ để làm mát pin.",
                        severity = AlertSeverity.CRITICAL,
                        valueByte = temp.toInt(),
                    )
                }
            }
        }

        telemetry.speedKmh?.let { speed ->
            if (settings.speedAlertEnabled && speed >= settings.speedAlertLimitKmh) {
                val last = lastAlertTimestampByType[BikeAlertType.SPEED_LIMIT] ?: 0L
                if (now - last > 20_000L) {
                    lastAlertTimestampByType[BikeAlertType.SPEED_LIMIT] = now
                    triggerAndSyncAlert(
                        type = BikeAlertType.SPEED_LIMIT,
                        title = "Vượt tốc độ ${settings.speedAlertLimitKmh} km/h",
                        message = "Tốc độ hiện tại ${speed.toInt()} km/h. Hãy giảm ga an toàn.",
                        severity = AlertSeverity.WARNING,
                        valueByte = speed.toInt(),
                    )
                }
            }
        }
    }

    fun openNavigationSheet() {
        refreshBluetoothAndPermissions()
        _uiState.update { it.copy(showNavigationSheet = true) }
    }

    fun closeNavigationSheet() {
        _uiState.update { it.copy(showNavigationSheet = false) }
    }

    fun openAlertsSheet() {
        refreshBluetoothAndPermissions()
        _uiState.update { state ->
            state.copy(
                showAlertsSheet = true,
                alerts = state.alerts.map { it.copy(unread = false) },
            )
        }
    }

    fun closeAlertsSheet() {
        _uiState.update { it.copy(showAlertsSheet = false) }
    }

    fun handleSharedDestinationText(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return
        val firstLine = cleaned.lines().firstOrNull { it.isNotBlank() }?.take(60) ?: cleaned.take(60)
        _uiState.update {
            it.copy(
                sharedDestinationDraft = firstLine,
                showNavigationSheet = true,
            )
        }
        showToast("Đã nhập điểm đến từ chia sẻ: $firstLine")
    }

    fun startOrUpdateNavigation(
        destination: String,
        maneuver: NavManeuver,
        distanceMeters: Int,
        roadName: String,
        appendAsStep: Boolean = false,
    ) {
        val newStep = NavigationStep(
            id = stepIdGen.getAndIncrement(),
            maneuver = maneuver,
            distanceMeters = distanceMeters.coerceIn(10, 50_000),
            roadName = roadName.trim().ifEmpty { destination.trim().ifEmpty { "Lộ trình hiện tại" } },
        )
        val currentNav = _uiState.value.navigationState
        val updatedSteps = if (appendAsStep && currentNav.isActive) {
            currentNav.steps + newStep
        } else if (currentNav.isActive && currentNav.steps.isNotEmpty()) {
            currentNav.steps.toMutableList().apply {
                this[currentNav.currentStepIndex.coerceIn(0, lastIndex)] = newStep
            }
        } else {
            listOf(newStep)
        }
        val nextIndex = if (appendAsStep && currentNav.isActive) {
            currentNav.currentStepIndex
        } else {
            currentNav.currentStepIndex.coerceIn(0, updatedSteps.lastIndex)
        }
        val updatedNav = currentNav.copy(
            isActive = true,
            destinationName = destination.trim().ifEmpty { currentNav.destinationName.ifEmpty { newStep.roadName } },
            steps = updatedSteps,
            currentStepIndex = nextIndex,
        )
        _uiState.update { it.copy(navigationState = updatedNav, sharedDestinationDraft = "") }
        syncCurrentNavigationToBike()
    }

    fun advanceNavigationStep() {
        val nav = _uiState.value.navigationState
        if (!nav.isActive || nav.steps.isEmpty()) return
        if (nav.currentStepIndex < nav.steps.lastIndex) {
            _uiState.update {
                it.copy(navigationState = nav.copy(currentStepIndex = nav.currentStepIndex + 1))
            }
            syncCurrentNavigationToBike()
        } else {
            // Final step -> mark arrived and sync
            val arrivedStep = NavigationStep(
                id = stepIdGen.getAndIncrement(),
                maneuver = NavManeuver.ARRIVED,
                distanceMeters = 0,
                roadName = nav.destinationName.ifEmpty { "Đích đến" },
            )
            _uiState.update {
                it.copy(
                    navigationState = nav.copy(
                        steps = listOf(arrivedStep),
                        currentStepIndex = 0,
                    ),
                )
            }
            syncCurrentNavigationToBike()
        }
    }

    fun syncCurrentNavigationToBike() {
        val state = _uiState.value
        val nav = state.navigationState
        val step = nav.currentStep ?: return
        val settings = state.settings

        val (synced, hex) = if (settings.syncNavToBikeEnabled) {
            bleManager.sendNavigationSyncPacket(
                maneuverCode = step.maneuver.bleCode,
                distanceMeters = step.distanceMeters,
                roadName = step.roadName,
            )
        } else {
            false to ""
        }

        if (settings.phoneNotificationsEnabled) {
            notificationHelper.showNavigationNotification(
                destination = nav.destinationName,
                step = step,
                syncedToBike = synced,
            )
        }

        val timeStr = alertTimeFormat.format(Date())
        _uiState.update {
            it.copy(
                navigationState = it.navigationState.copy(
                    syncedToBike = synced,
                    lastSyncedHex = hex.ifBlank { null },
                    lastSyncTime = timeStr,
                ),
            )
        }

        val status = if (synced) {
            "Đã phát chỉ đường & đồng bộ lên màn hình xe"
        } else {
            "Đã phát thông báo chỉ đường trên điện thoại (chưa kết nối BLE)"
        }
        showToast(status)
    }

    fun stopNavigation() {
        notificationHelper.cancelNavigationNotification()
        val state = _uiState.value
        if (state.isConnected && state.settings.syncNavToBikeEnabled) {
            bleManager.sendNavigationSyncPacket(
                maneuverCode = 0x00,
                distanceMeters = 0,
                roadName = "STOP",
            )
        }
        _uiState.update { it.copy(navigationState = ActiveNavigationState()) }
        showToast("Đã dừng chỉ đường lên xe")
    }

    fun triggerAndSyncAlert(
        type: BikeAlertType,
        title: String,
        message: String,
        severity: AlertSeverity,
        valueByte: Int = 0,
    ) {
        val state = _uiState.value
        val settings = state.settings
        val (synced, hex) = if (settings.syncAlertsToBikeEnabled) {
            bleManager.sendAlertSyncPacket(
                alertCode = type.bleCode,
                severityCode = severity.bleCode,
                valueByte = valueByte,
                shortMessage = title,
            )
        } else {
            false to ""
        }

        val alertItem = BikeAlertItem(
            id = alertIdGen.getAndIncrement(),
            type = type,
            severity = severity,
            title = title,
            message = message,
            timestamp = alertTimeFormat.format(Date()),
            syncedToBike = synced,
            hexPayload = hex.ifBlank { null },
            unread = !state.showAlertsSheet,
        )

        if (settings.phoneNotificationsEnabled) {
            notificationHelper.showAlertNotification(
                alert = alertItem,
                quietHoursEnabled = settings.quietHoursEnabled,
            )
        }

        _uiState.update { current ->
            current.copy(alerts = (listOf(alertItem) + current.alerts).take(30))
        }

        val toastText = if (synced) {
            "Cảnh báo \"$title\" đã đồng bộ lên xe"
        } else {
            "Đã phát cảnh báo \"$title\" trên điện thoại"
        }
        showToast(toastText)
    }

    fun dismissAlert(id: Long) {
        _uiState.update { state ->
            state.copy(alerts = state.alerts.filterNot { it.id == id })
        }
    }

    fun clearAllAlerts() {
        _uiState.update { it.copy(alerts = emptyList()) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openScannerSheet() {
        refreshBluetoothAndPermissions()
        _uiState.update { it.copy(showScannerSheet = true) }
        if (bleManager.hasBlePermissions() && bleManager.isBluetoothEnabled.value) {
            bleManager.startScan()
        }
    }

    fun closeScannerSheet() {
        bleManager.stopScan()
        _uiState.update { it.copy(showScannerSheet = false) }
    }

    fun toggleScan() {
        if (_uiState.value.connectionState == BleConnectionState.SCANNING) {
            bleManager.stopScan()
        } else {
            bleManager.startScan()
        }
    }

    fun toggleShowAllBleDevices(showAll: Boolean) {
        _uiState.update { it.copy(showAllBleDevices = showAll) }
    }

    fun connectToDevice(address: String, displayName: String?) {
        _uiState.update { it.copy(showScannerSheet = false) }
        bleManager.connect(address, displayName)
    }

    fun requestBondDevice(address: String) {
        val ok = bleManager.requestBond(address)
        if (ok) {
            showToast("Đã gửi yêu cầu ghép đôi Android tới $address")
        }
    }

    fun sendAuthHandshakeNow() {
        val state = _uiState.value
        if (!state.isConnected) {
            showToast("Vui lòng kết nối Bluetooth với xe trước")
            return
        }
        val proto = state.settings.protocolConfig
        val authHex = proto.authHandshakeHex.trim()
        if (authHex.isEmpty()) {
            showToast("Chưa cấu hình Hex xác thực. Mở Cài đặt > Nâng cao > Cấu hình BLE GATT để nhập.")
            openBleProtocolConfigSheet()
            return
        }
        val targetChar = proto.authCharacteristicUuid.trim().ifEmpty { proto.commandWriteUuid }
        val sent = bleManager.sendCommandHex(
            "Gói xác thực (Auth Handshake)",
            authHex,
            proto.primaryServiceUuid,
            targetChar,
        )
        if (sent) {
            showToast("Đã gửi gói xác thực Auth Handshake")
        }
    }

    fun disconnectBike() {
        bleManager.disconnect()
    }

    fun requestCommandWithPinCheck(command: BikeCommand) {
        val state = _uiState.value
        if (!state.isConnected) {
            showToast("Vui lòng kết nối Bluetooth với xe trước")
            openScannerSheet()
            return
        }
        val sensitive = command == BikeCommand.POWER_ON || command == BikeCommand.UNLOCK
        if (sensitive && state.settings.nfcAuthRequired && state.nfcAuthenticatedUid == null) {
            refreshBluetoothAndPermissions()
            _uiState.update {
                it.copy(
                    pendingNfcCommand = command,
                    showNfcAuthSheet = true,
                )
            }
            return
        }
        if (sensitive && state.settings.pinProtectionEnabled && state.settings.pinCode.length == 4) {
            _uiState.update { it.copy(pendingPinCommand = command) }
        } else {
            executeBikeCommand(command)
        }
    }

    fun openNfcAuthSheet() {
        refreshBluetoothAndPermissions()
        _uiState.update { it.copy(showNfcAuthSheet = true) }
    }

    fun closeNfcAuthSheet() {
        _uiState.update { it.copy(showNfcAuthSheet = false, pendingNfcCommand = null) }
    }

    fun onNfcTagScanned(result: NfcTagScanResult) {
        val state = _uiState.value
        val matchedCard = state.savedNfcCards.firstOrNull {
            it.uidHex.equals(result.uidHex, ignoreCase = true)
        }
        _uiState.update { it.copy(lastScannedNfcTag = result) }

        if (matchedCard != null) {
            viewModelScope.launch {
                repository.markNfcCardVerified(matchedCard.uidHex)
            }
            _uiState.update {
                it.copy(
                    nfcAuthenticatedUid = matchedCard.uidHex,
                    nfcAuthenticatedCardLabel = matchedCard.label,
                )
            }
            if (state.settings.nfcAutoSyncUidToBike && state.isConnected) {
                bleManager.sendNfcUidAuthPacket(result.rawUidBytesHex)
            }
            val pending = state.pendingNfcCommand
            if (pending != null) {
                _uiState.update { it.copy(pendingNfcCommand = null, showNfcAuthSheet = false) }
                executeBikeCommand(pending)
                showToast("Xác thực NFC \"${matchedCard.label}\" thành công · Đã thực hiện lệnh")
            } else {
                val syncNote = if (state.isConnected && state.settings.nfcAutoSyncUidToBike) {
                    " & đã gửi UID lên xe"
                } else {
                    ""
                }
                showToast("Xác thực thẻ NFC \"${matchedCard.label}\" thành công$syncNote")
            }
        } else if (state.pendingNfcCommand != null) {
            showToast("Thẻ NFC (${result.uidHex}) chưa được đăng ký. Bấm Lưu thẻ để đăng ký thẻ của xe.")
        } else {
            showToast("Đã đọc thẻ NFC (${result.uidHex}) · Bấm \"Lưu thẻ này\" để đăng ký xác thực")
        }
    }

    fun registerLastScannedNfcCard(customLabel: String) {
        val scanned = _uiState.value.lastScannedNfcTag ?: return
        val label = customLabel.trim().ifEmpty {
            "Thẻ NFC Dat Bike #${_uiState.value.savedNfcCards.size + 1}"
        }
        val card = SavedNfcCard(
            uidHex = scanned.uidHex,
            label = label,
            techSummary = scanned.techSummary,
            atqaSak = scanned.atqaSak,
            ndefText = scanned.ndefText,
            addedAtEpochMs = System.currentTimeMillis(),
            lastVerifiedEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            repository.saveNfcCard(card)
        }
        _uiState.update {
            it.copy(
                nfcAuthenticatedUid = card.uidHex,
                nfcAuthenticatedCardLabel = card.label,
            )
        }
        if (_uiState.value.isConnected && _uiState.value.settings.nfcAutoSyncUidToBike) {
            bleManager.sendNfcUidAuthPacket(scanned.rawUidBytesHex)
        }
        val pending = _uiState.value.pendingNfcCommand
        if (pending != null) {
            _uiState.update { it.copy(pendingNfcCommand = null, showNfcAuthSheet = false) }
            executeBikeCommand(pending)
        }
        showToast("Đã đăng ký và xác thực thẻ NFC \"$label\"")
    }

    fun sendSavedNfcCardToBike(card: SavedNfcCard) {
        if (!_uiState.value.isConnected) {
            showToast("Vui lòng kết nối xe qua Bluetooth trước")
            return
        }
        val spacedHex = card.uidHex.replace(":", " ")
        val sent = bleManager.sendNfcUidAuthPacket(spacedHex)
        if (sent) {
            showToast("Đã gửi UID thẻ \"${card.label}\" ($spacedHex) lên xe qua BLE")
        }
    }

    fun removeNfcCard(uidHex: String) {
        viewModelScope.launch {
            repository.removeNfcCard(uidHex)
        }
        if (_uiState.value.nfcAuthenticatedUid.equals(uidHex, ignoreCase = true)) {
            _uiState.update {
                it.copy(nfcAuthenticatedUid = null, nfcAuthenticatedCardLabel = null)
            }
        }
        showToast("Đã xoá thẻ NFC khỏi danh sách")
    }

    fun clearNfcSessionAuth() {
        _uiState.update {
            it.copy(nfcAuthenticatedUid = null, nfcAuthenticatedCardLabel = null)
        }
        showToast("Đã khoá lại phiên xác thực NFC")
    }

    fun confirmPinAndExecute(enteredPin: String): Boolean {
        val pending = _uiState.value.pendingPinCommand ?: return false
        if (enteredPin == _uiState.value.settings.pinCode) {
            _uiState.update { it.copy(pendingPinCommand = null) }
            executeBikeCommand(pending)
            return true
        }
        return false
    }

    fun dismissPinDialog() {
        _uiState.update { it.copy(pendingPinCommand = null) }
    }

    fun executeBikeCommand(command: BikeCommand) {
        val state = _uiState.value
        val hex = state.settings.protocolConfig.hexFor(command)
        val sent = bleManager.sendCommandHex(command.labelVi, hex)
        if (sent) {
            if (state.isProtocolMatchedOnBike) {
                bleManager.updateTelemetryLocally { current ->
                    when (command) {
                        BikeCommand.POWER_ON -> current.copy(isPowerOn = true, isLocked = false)
                        BikeCommand.POWER_OFF -> current.copy(isPowerOn = false)
                        BikeCommand.LOCK -> current.copy(isLocked = true, isPowerOn = false)
                        BikeCommand.UNLOCK -> current.copy(isLocked = false)
                        BikeCommand.TOGGLE_LEFT_TURN -> current.copy(
                            leftTurnOn = !current.leftTurnOn,
                            rightTurnOn = false,
                        )
                        BikeCommand.TOGGLE_RIGHT_TURN -> current.copy(
                            rightTurnOn = !current.rightTurnOn,
                            leftTurnOn = false,
                        )
                        BikeCommand.TOGGLE_HEADLIGHT -> current.copy(headlightOn = !current.headlightOn)
                        BikeCommand.TOGGLE_REVERSE -> current.copy(reverseAssistOn = !current.reverseAssistOn)
                        else -> current
                    }
                }
                showToast("Đã gửi: ${command.labelVi}")
            } else {
                showToast("Đã ghi thử ${command.labelVi}, nhưng UUID giao thức chưa khớp xe. Mở tab Xe của tôi để xem 8 dịch vụ GATT.")
            }
        }
    }

    fun handleQuickActionToggle(action: QuickActionType) {
        when (action) {
            QuickActionType.SMART_KEY -> updateSettings {
                it.copy(smartKeyEnabled = !it.smartKeyEnabled)
            }
            QuickActionType.AUTO_OFF -> updateSettings {
                it.copy(autoOffEnabled = !it.autoOffEnabled)
            }
            QuickActionType.LOCK_BIKE -> {
                val cmd = if (_uiState.value.telemetry.isLocked) BikeCommand.UNLOCK else BikeCommand.LOCK
                requestCommandWithPinCheck(cmd)
            }
            QuickActionType.SHIPPER -> {
                val next = !_uiState.value.settings.shipperModeEnabled
                updateSettings { it.copy(shipperModeEnabled = next) }
                if (_uiState.value.isConnected) {
                    executeBikeCommand(if (next) BikeCommand.SHIPPER_ON else BikeCommand.SHIPPER_OFF)
                }
            }
            QuickActionType.AUTO_LOCK -> updateSettings {
                it.copy(autoLockEnabled = !it.autoLockEnabled)
            }
            QuickActionType.REVERSE_ASSIST -> requestCommandWithPinCheck(BikeCommand.TOGGLE_REVERSE)
            QuickActionType.OPEN_TRUNK -> requestCommandWithPinCheck(BikeCommand.OPEN_TRUNK)
        }
    }

    fun toggleAutoUnlockOnApproach() {
        updateSettings { it.copy(autoUnlockOnApproach = !it.autoUnlockOnApproach) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun saveProtocolConfig(config: BleProtocolConfig) {
        updateSettings { it.copy(protocolConfig = config) }
        showToast("Đã lưu cấu hình giao thức BLE GATT")
    }

    fun renameActiveBike(newName: String, newModel: String) {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) return
        val address = _uiState.value.connectedAddress ?: _uiState.value.activeBikeAddress ?: return
        viewModelScope.launch {
            repository.saveBikeProfile(
                SavedBikeProfile(
                    address = address,
                    displayName = trimmedName,
                    modelName = newModel.trim().ifEmpty { "Quantum S1" },
                    lastConnectedEpochMs = System.currentTimeMillis(),
                ),
                makeActive = true,
            )
            _uiState.update {
                if (it.connectedAddress.equals(address, ignoreCase = true)) {
                    it.copy(connectedName = trimmedName)
                } else {
                    it
                }
            }
            showToast("Đã cập nhật tên xe")
        }
    }

    fun forgetBike(address: String) {
        if (_uiState.value.connectedAddress.equals(address, ignoreCase = true)) {
            bleManager.disconnect()
        }
        viewModelScope.launch {
            repository.removeBikeProfile(address)
            showToast("Đã xoá xe khỏi danh sách đã lưu")
        }
    }

    fun resetAllData() {
        bleManager.disconnect()
        bleManager.clearPacketLogs()
        viewModelScope.launch {
            repository.clearAllSavedData()
            showToast("Đã khôi phục toàn bộ cài đặt mặc định")
        }
    }

    fun sendCustomHexCommand(hex: String, serviceUuid: String? = null, charUuid: String? = null) {
        val ok = bleManager.sendCommandHex("Lệnh Hex tuỳ chỉnh", hex, serviceUuid, charUuid)
        if (ok) {
            showToast("Đã gửi gói tin Hex")
        }
    }

    fun readCharacteristic(serviceUuid: String, charUuid: String) {
        bleManager.readCharacteristic(serviceUuid, charUuid)
    }

    fun toggleNotifications(serviceUuid: String, charUuid: String, enable: Boolean) {
        bleManager.toggleNotifications(serviceUuid, charUuid, enable)
    }

    fun clearPacketLogs() {
        bleManager.clearPacketLogs()
    }

    fun scanAllGattCharacteristicsAndNotify() {
        if (!_uiState.value.isConnected) {
            showToast("Vui lòng kết nối xe qua Bluetooth trước")
            return
        }
        bleManager.readAllReadableAndSubscribeAll()
        showToast("Đang đọc giá trị & bật Notify toàn bộ dịch vụ GATT...")
    }

    fun buildGattDiagnosticReport(): String = bleManager.buildGattDiagnosticReport()

    fun assignCharacteristicRole(serviceUuid: String, charUuid: String, role: String) {
        updateSettings { current ->
            val proto = current.protocolConfig
            val updatedProto = when (role) {
                "WRITE" -> proto.copy(
                    primaryServiceUuid = serviceUuid,
                    commandWriteUuid = charUuid,
                )
                "NOTIFY" -> proto.copy(
                    primaryServiceUuid = serviceUuid,
                    telemetryNotifyUuid = charUuid,
                )
                "AUTH" -> proto.copy(
                    primaryServiceUuid = serviceUuid,
                    authCharacteristicUuid = charUuid,
                )
                else -> proto
            }
            current.copy(protocolConfig = updatedProto)
        }
        if (role == "NOTIFY") {
            bleManager.toggleNotifications(serviceUuid, charUuid, true)
        }
        val label = when (role) {
            "WRITE" -> "Command Write"
            "NOTIFY" -> "Telemetry Notify"
            "AUTH" -> "Auth Handshake"
            else -> role
        }
        showToast("Đã gán ${charUuid.take(8)} làm $label")
    }

    fun setEditQuickModesVisible(visible: Boolean) {
        _uiState.update { it.copy(showEditQuickModesSheet = visible) }
    }

    fun openSettingsSheet(sheet: SettingsSheetType) {
        if (sheet == SettingsSheetType.ADVANCED_BLE) {
            _uiState.update { it.copy(showAdvancedScreen = true, activeSettingsSheet = null) }
        } else {
            _uiState.update { it.copy(activeSettingsSheet = sheet) }
        }
    }

    fun openBleProtocolConfigSheet() {
        _uiState.update { it.copy(activeSettingsSheet = SettingsSheetType.ADVANCED_BLE) }
    }

    fun closeAdvancedScreen() {
        _uiState.update { it.copy(showAdvancedScreen = false) }
    }

    fun setWarrantySafeMode(enabled: Boolean) {
        updateSettings { it.copy(warrantySafeMode = enabled) }
        showToast(
            if (enabled) {
                "Đã tắt Vùng nguy hiểm · Bảo vệ bảo hành đang bật"
            } else {
                "Đã bật Vùng nguy hiểm · Hãy thận trọng khi thao tác"
            },
        )
    }

    fun toggleSpeedLimitMode(enable: Boolean) {
        val state = _uiState.value
        if (state.settings.warrantySafeMode) {
            showToast("Vùng nguy hiểm đang tắt để bảo vệ bảo hành.")
            return
        }
        updateSettings { it.copy(speedLimitModeEnabled = enable) }
        if (state.isConnected) {
            executeBikeCommand(if (enable) BikeCommand.SPEED_LIMIT_ON else BikeCommand.SPEED_LIMIT_OFF)
        } else {
            showToast(if (enable) "Đã bật Chế độ giới hạn tốc độ (sẽ gửi khi kết nối BLE)" else "Đã tắt Chế độ giới hạn tốc độ")
        }
    }

    fun toggleEceMode(enable: Boolean) {
        val state = _uiState.value
        if (state.settings.warrantySafeMode) {
            showToast("Vùng nguy hiểm đang tắt để bảo vệ bảo hành.")
            return
        }
        updateSettings { it.copy(eceModeEnabled = enable) }
        if (state.isConnected) {
            executeBikeCommand(if (enable) BikeCommand.ECE_MODE_ON else BikeCommand.ECE_MODE_OFF)
        } else {
            showToast(if (enable) "Đã bật Chế độ ECE (sẽ gửi khi kết nối BLE)" else "Đã tắt Chế độ ECE")
        }
    }

    fun executeRebootBike() {
        val state = _uiState.value
        if (state.settings.warrantySafeMode) {
            showToast("Vùng nguy hiểm đang tắt để bảo vệ bảo hành.")
            return
        }
        if ((state.telemetry.speedKmh ?: 0f) > 0.5f) {
            showToast("Không thể khởi động lại khi xe đang di chuyển! Hãy dừng hẳn xe.")
            return
        }
        if (!state.isConnected) {
            showToast("Cần kết nối Bluetooth với xe để khởi động lại.")
            return
        }
        executeBikeCommand(BikeCommand.REBOOT_BIKE)
    }

    fun executeShutdownBms() {
        val state = _uiState.value
        if (state.settings.warrantySafeMode) {
            showToast("Vùng nguy hiểm đang tắt để bảo vệ bảo hành.")
            return
        }
        if ((state.telemetry.speedKmh ?: 0f) > 0.5f) {
            showToast("Không thể tắt BMS khi xe đang di chuyển! Hãy dừng hẳn xe.")
            return
        }
        if (!state.isConnected) {
            showToast("Cần kết nối Bluetooth với xe để thực hiện tắt BMS.")
            return
        }
        executeBikeCommand(BikeCommand.SHUTDOWN_BMS)
    }

    fun setKeepOtaCheck(enabled: Boolean) {
        updateSettings { it.copy(keepOtaCheckEnabled = enabled) }
        showToast(if (enabled) "Đã bật giữ kiểm tra OTA chính hãng" else "Đã tắt kiểm tra OTA tự động")
    }

    fun checkFirmwareReadOnly() {
        if (!_uiState.value.isConnected) {
            showToast("Kết nối xe qua Bluetooth để đọc phiên bản Firmware (chỉ đọc, giữ nguyên OTA hãng)")
            return
        }
        val fw = _uiState.value.telemetry.firmwareVersion
        if (!fw.isNullOrBlank()) {
            showToast("Firmware hiện tại: $fw (Chỉ đọc · Giữ nguyên OTA chính hãng)")
        } else {
            bleManager.readCharacteristic(
                serviceUuid = "0000180a-0000-1000-8000-00805f9b34fb",
                characteristicUuid = "00002a26-0000-1000-8000-00805f9b34fb",
            )
            showToast("Đang đọc phiên bản Firmware chuẩn 0x2A26 (an toàn bảo hành)")
        }
    }

    fun closeSettingsSheet() {
        _uiState.update { it.copy(activeSettingsSheet = null) }
    }

    fun updateSettingsSearch(query: String) {
        _uiState.update { it.copy(settingsSearchQuery = query) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun inferModelName(name: String?): String {
        val lower = name?.lowercase(Locale.ROOT).orEmpty()
        return when {
            lower.contains("s1") -> "Quantum S1"
            lower.contains("s2") -> "Quantum S2"
            lower.contains("s3") -> "Quantum S3"
            lower.contains("quantum") -> "Quantum"
            lower.contains("weaver++") -> "Weaver++"
            lower.contains("weaver") -> "Weaver 200"
            else -> "Quantum S1"
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleManager.release()
    }
}
