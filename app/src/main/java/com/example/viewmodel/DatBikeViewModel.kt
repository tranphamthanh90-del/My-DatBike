package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ble.DatBikeBleManager
import com.example.data.DatBikePreferencesRepository
import com.example.model.AppSettings
import com.example.model.BikeCommand
import com.example.model.BleConnectionState
import com.example.model.BlePacketLog
import com.example.model.BleProtocolConfig
import com.example.model.GattServiceInfo
import com.example.model.MainTab
import com.example.model.QuickActionType
import com.example.model.SavedBikeProfile
import com.example.model.ScannedBleDevice
import com.example.model.TripRecord
import com.example.model.VehicleTelemetry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val connectionState: BleConnectionState = BleConnectionState.DISCONNECTED,
    val connectedAddress: String? = null,
    val connectedName: String? = null,
    val rssi: Int? = null,
    val scannedDevices: List<ScannedBleDevice> = emptyList(),
    val showAllBleDevices: Boolean = false,
    val discoveredServices: List<GattServiceInfo> = emptyList(),
    val telemetry: VehicleTelemetry = VehicleTelemetry(),
    val packetLogs: List<BlePacketLog> = emptyList(),
    val savedBikes: List<SavedBikeProfile> = emptyList(),
    val activeBikeAddress: String? = null,
    val trips: List<TripRecord> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val settingsSearchQuery: String = "",
    val showScannerSheet: Boolean = false,
    val showEditQuickModesSheet: Boolean = false,
    val activeSettingsSheet: SettingsSheetType? = null,
    val pendingPinCommand: BikeCommand? = null,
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
}

class DatBikeViewModel(application: Application) : AndroidViewModel(application) {
    val bleManager = DatBikeBleManager(application.applicationContext)
    private val repository = DatBikePreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        DatBikeUiState(
            isBluetoothSupported = bleManager.isBluetoothSupported.value,
            isBluetoothEnabled = bleManager.isBluetoothEnabled.value,
            hasBlePermissions = bleManager.hasBlePermissions(),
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
        _uiState.update {
            it.copy(
                hasBlePermissions = bleManager.hasBlePermissions(),
                isBluetoothEnabled = bleManager.isBluetoothEnabled.value,
                isBluetoothSupported = bleManager.isBluetoothSupported.value,
            )
        }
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
        if (sensitive && state.settings.pinProtectionEnabled && state.settings.pinCode.length == 4) {
            _uiState.update { it.copy(pendingPinCommand = command) }
        } else {
            executeBikeCommand(command)
        }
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
        val hex = _uiState.value.settings.protocolConfig.hexFor(command)
        val sent = bleManager.sendCommandHex(command.labelVi, hex)
        if (sent) {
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

    fun setEditQuickModesVisible(visible: Boolean) {
        _uiState.update { it.copy(showEditQuickModesSheet = visible) }
    }

    fun openSettingsSheet(sheet: SettingsSheetType) {
        _uiState.update { it.copy(activeSettingsSheet = sheet) }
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
