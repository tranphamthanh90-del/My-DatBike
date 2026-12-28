package com.example.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.BleBondState
import com.example.model.BleConnectionState
import com.example.model.BlePacketLog
import com.example.model.BleProtocolConfig
import com.example.model.GattCharacteristicInfo
import com.example.model.GattServiceInfo
import com.example.model.PacketDirection
import com.example.model.ScannedBleDevice
import com.example.model.VehicleTelemetry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DatBikeBleManager(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gattMutex = Mutex()
    private val packetIdGen = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private var activeGatt: BluetoothGatt? = null
    private var scanTimeoutJob: Job? = null
    private var rssiPollJob: Job? = null
    private var connectRetryCount = 0
    private var receiverRegistered = false

    private var protocolConfig: BleProtocolConfig = BleProtocolConfig()

    private val _isBluetoothSupported = MutableStateFlow(bluetoothAdapter != null)
    val isBluetoothSupported: StateFlow<Boolean> = _isBluetoothSupported.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(bluetoothAdapter?.isEnabled == true)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _bondState = MutableStateFlow(BleBondState.NONE)
    val bondState: StateFlow<BleBondState> = _bondState.asStateFlow()

    private val _bondedDevices = MutableStateFlow<List<ScannedBleDevice>>(emptyList())
    val bondedDevices: StateFlow<List<ScannedBleDevice>> = _bondedDevices.asStateFlow()

    private val _connectedDeviceAddress = MutableStateFlow<String?>(null)
    val connectedDeviceAddress: StateFlow<String?> = _connectedDeviceAddress.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _rssi = MutableStateFlow<Int?>(null)
    val rssi: StateFlow<Int?> = _rssi.asStateFlow()

    private val _scannedDevices = MutableStateFlow<List<ScannedBleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedBleDevice>> = _scannedDevices.asStateFlow()

    private val _discoveredServices = MutableStateFlow<List<GattServiceInfo>>(emptyList())
    val discoveredServices: StateFlow<List<GattServiceInfo>> = _discoveredServices.asStateFlow()

    private val _telemetry = MutableStateFlow(VehicleTelemetry())
    val telemetry: StateFlow<VehicleTelemetry> = _telemetry.asStateFlow()

    private val _packetLogs = MutableStateFlow<List<BlePacketLog>>(emptyList())
    val packetLogs: StateFlow<List<BlePacketLog>> = _packetLogs.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    var onRssiUpdated: ((Int) -> Unit)? = null
    var onDisconnectedCallback: ((String?) -> Unit)? = null

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _isBluetoothEnabled.value = enabled
                    if (enabled) {
                        refreshBondedDevices()
                    } else {
                        handleConnectionClosed("Bluetooth đã tắt")
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val newBond = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    refreshBondedDevices()
                    if (device != null && device.address.equals(_connectedDeviceAddress.value, ignoreCase = true)) {
                        _bondState.value = mapBondState(newBond)
                        when (newBond) {
                            BluetoothDevice.BOND_BONDING -> {
                                appendLog(PacketDirection.SYS, "Đang ghép đôi (Bonding) với ${device.address}...")
                            }
                            BluetoothDevice.BOND_BONDED -> {
                                appendLog(PacketDirection.SYS, "Ghép đôi Bluetooth (Bonded) thành công!")
                                _statusMessage.value = "Ghép đôi Bluetooth thành công · Đang làm mới dịch vụ GATT"
                                if (hasBlePermissions()) {
                                    try {
                                        activeGatt?.discoverServices()
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                            BluetoothDevice.BOND_NONE -> {
                                appendLog(PacketDirection.SYS, "Chưa ghép đôi hoặc ghép đôi bị huỷ.")
                            }
                        }
                    }
                }
            }
        }
    }

    init {
        registerBluetoothReceiver()
        refreshBondedDevices()
    }

    private fun registerBluetoothReceiver() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            }
            ContextCompat.registerReceiver(
                context,
                bluetoothStateReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    private fun mapBondState(raw: Int): BleBondState = when (raw) {
        BluetoothDevice.BOND_BONDED -> BleBondState.BONDED
        BluetoothDevice.BOND_BONDING -> BleBondState.BONDING
        else -> BleBondState.NONE
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices() {
        if (!hasBlePermissions()) return
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) {
            _bondedDevices.value = emptyList()
            return
        }
        try {
            val bonded = adapter.bondedDevices.orEmpty().map { dev ->
                val name = dev.name?.takeIf { it.isNotBlank() }
                ScannedBleDevice(
                    address = dev.address,
                    name = name,
                    rssi = -55,
                    isDatBikeCandidate = isLikelyDatBike(name, emptyList()),
                    isBonded = true,
                )
            }.sortedWith(
                compareByDescending<ScannedBleDevice> { it.isDatBikeCandidate }
                    .thenBy { it.name ?: it.address },
            )
            _bondedDevices.value = bonded
        } catch (_: SecurityException) {
        }
    }

    @SuppressLint("MissingPermission")
    fun requestBond(address: String): Boolean {
        if (!hasBlePermissions()) {
            _statusMessage.value = "Cần cấp quyền Bluetooth để ghép đôi."
            return false
        }
        val adapter = bluetoothAdapter ?: return false
        return try {
            val device = adapter.getRemoteDevice(address)
            if (device.bondState == BluetoothDevice.BOND_BONDED) {
                _bondState.value = BleBondState.BONDED
                _statusMessage.value = "Thiết bị này đã được ghép đôi trên Android."
                true
            } else {
                _bondState.value = BleBondState.BONDING
                appendLog(PacketDirection.SYS, "Yêu cầu ghép đôi hệ thống (createBond) tới $address")
                device.createBond()
            }
        } catch (e: Exception) {
            appendLog(PacketDirection.SYS, "Lỗi yêu cầu ghép đôi: ${e.localizedMessage}")
            false
        }
    }

    fun updateProtocolConfig(config: BleProtocolConfig) {
        protocolConfig = config
    }

    fun refreshAdapterState() {
        val adapter = bluetoothAdapter
        _isBluetoothSupported.value = adapter != null
        _isBluetoothEnabled.value = adapter?.isEnabled == true
    }

    fun hasBlePermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val name = try {
                result.scanRecord?.deviceName ?: device.name
            } catch (_: SecurityException) {
                result.scanRecord?.deviceName
            }
            val uuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString().lowercase() }.orEmpty()
            val candidate = isLikelyDatBike(name, uuids)
            val bonded = try {
                device.bondState == BluetoothDevice.BOND_BONDED
            } catch (_: SecurityException) {
                false
            }
            val entry = ScannedBleDevice(
                address = address,
                name = name?.takeIf { it.isNotBlank() },
                rssi = result.rssi,
                isDatBikeCandidate = candidate,
                isBonded = bonded,
                serviceUuids = uuids,
                lastSeenMs = System.currentTimeMillis(),
            )
            _scannedDevices.update { current ->
                val map = current.associateBy { it.address }.toMutableMap()
                map[address] = entry
                map.values.sortedWith(
                    compareByDescending<ScannedBleDevice> { it.isDatBikeCandidate }
                        .thenByDescending { it.name != null }
                        .thenByDescending { it.rssi },
                )
            }
        }

        override fun onScanFailed(errorCode: Int) {
            appendLog(PacketDirection.SYS, "Lỗi quét BLE (mã $errorCode)")
            if (_connectionState.value == BleConnectionState.SCANNING) {
                _connectionState.value = BleConnectionState.DISCONNECTED
            }
            _statusMessage.value = "Không thể quét BLE (mã $errorCode)"
        }
    }

    private fun isLikelyDatBike(name: String?, uuids: List<String>): Boolean {
        val lower = name?.lowercase(Locale.ROOT).orEmpty()
        val keywords = listOf("datbike", "dat bike", "quantum", "weaver", "db-", "db_", "ev-bike")
        if (keywords.any { lower.contains(it) }) return true
        val targetService = protocolConfig.primaryServiceUuid.lowercase(Locale.ROOT)
        return uuids.any { it == targetService }
    }

    @SuppressLint("MissingPermission")
    fun startScan(durationMs: Long = 15_000L) {
        refreshAdapterState()
        if (!hasBlePermissions()) {
            _statusMessage.value = "Chưa có quyền Bluetooth để quét thiết bị."
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _statusMessage.value = "Bluetooth đang tắt hoặc không được hỗ trợ."
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _statusMessage.value = "Thiết bị không hỗ trợ Bluetooth LE Scanner."
            return
        }

        stopScan()
        _scannedDevices.value = emptyList()
        if (_connectionState.value == BleConnectionState.DISCONNECTED) {
            _connectionState.value = BleConnectionState.SCANNING
        }
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        try {
            scanner.startScan(null, settings, scanCallback)
            appendLog(PacketDirection.SYS, "Bắt đầu quét thiết bị BLE...")
            scanTimeoutJob = scope.launch {
                delay(durationMs)
                stopScan()
            }
        } catch (e: SecurityException) {
            _statusMessage.value = "Thiếu quyền quét Bluetooth."
            _connectionState.value = BleConnectionState.DISCONNECTED
        } catch (e: Exception) {
            _statusMessage.value = "Lỗi khởi chạy quét BLE: ${e.localizedMessage}"
            _connectionState.value = BleConnectionState.DISCONNECTED
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        val scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner != null && hasBlePermissions()) {
            try {
                scanner.stopScan(scanCallback)
            } catch (_: Exception) {
            }
        }
        if (_connectionState.value == BleConnectionState.SCANNING) {
            _connectionState.value = BleConnectionState.DISCONNECTED
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, preferredName: String? = null, isRetry: Boolean = false) {
        refreshAdapterState()
        if (!hasBlePermissions()) {
            _statusMessage.value = "Cần cấp quyền kết nối Bluetooth."
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _statusMessage.value = "Vui lòng bật Bluetooth trước khi kết nối."
            return
        }
        if (!isRetry) {
            connectRetryCount = 0
        }
        stopScan()
        disconnectInternal(silent = true)

        scope.launch {
            // Brief settle delay after stopping BLE scan avoids Android GATT error 133
            delay(350L)
            try {
                val device = adapter.getRemoteDevice(address)
                _connectedDeviceAddress.value = address
                _connectedDeviceName.value = preferredName ?: device.name ?: address
                _bondState.value = mapBondState(device.bondState)
                _connectionState.value = BleConnectionState.CONNECTING
                appendLog(
                    PacketDirection.SYS,
                    "Kết nối GATT tới $address (bond=${_bondState.value.name}${if (isRetry) ", thử lại" else ""})...",
                )
                activeGatt = device.connectGatt(
                    context,
                    false,
                    gattCallback,
                    BluetoothDevice.TRANSPORT_LE,
                )
            } catch (e: IllegalArgumentException) {
                _statusMessage.value = "Địa chỉ MAC Bluetooth không hợp lệ."
                _connectionState.value = BleConnectionState.DISCONNECTED
            } catch (e: SecurityException) {
                _statusMessage.value = "Thiếu quyền BLUETOOTH_CONNECT."
                _connectionState.value = BleConnectionState.DISCONNECTED
            }
        }
    }

    fun disconnect() {
        val address = _connectedDeviceAddress.value
        disconnectInternal(silent = false)
        onDisconnectedCallback?.invoke(address)
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal(silent: Boolean) {
        rssiPollJob?.cancel()
        rssiPollJob = null
        val gatt = activeGatt
        activeGatt = null
        if (gatt != null && hasBlePermissions()) {
            try {
                gatt.disconnect()
                gatt.close()
            } catch (_: Exception) {
            }
        }
        if (!silent) {
            handleConnectionClosed("Đã ngắt phiên Bluetooth")
        }
    }

    private fun handleConnectionClosed(reason: String) {
        rssiPollJob?.cancel()
        rssiPollJob = null
        _connectionState.value = BleConnectionState.DISCONNECTED
        _rssi.value = null
        _discoveredServices.value = emptyList()
        appendLog(PacketDirection.SYS, reason)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                connectRetryCount = 0
                _connectionState.value = BleConnectionState.DISCOVERING
                appendLog(PacketDirection.SYS, "Đã kết nối GATT · Đang khám phá dịch vụ...")
                try {
                    gatt.requestMtu(247)
                } catch (_: Exception) {
                    gatt.discoverServices()
                }
                startRssiPolling(gatt)
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                val previousAddress = _connectedDeviceAddress.value
                val previousName = _connectedDeviceName.value
                try {
                    gatt.close()
                } catch (_: Exception) {
                }
                if (activeGatt == gatt) {
                    activeGatt = null
                }
                // Automatic 1-time retry on transient Android GATT_ERROR (133)
                if (status == 133 && connectRetryCount < 1 && previousAddress != null) {
                    connectRetryCount++
                    appendLog(PacketDirection.SYS, "Gặp lỗi GATT 133 · Tự động thử kết nối lại...")
                    connect(previousAddress, previousName, isRetry = true)
                    return
                }
                val reason = when (status) {
                    133 -> "Lỗi GATT 133 (xe đang bận kết nối với app khác hoặc ngoài tầm)"
                    8 -> "Hết thời gian kết nối (status=8)"
                    19 -> "Xe đã chủ động ngắt phiên Bluetooth (status=19)"
                    5, 15 -> "Xe yêu cầu xác thực/ghép đôi bảo mật (status=$status)"
                    else -> "Ngắt kết nối GATT (status=$status)"
                }
                handleConnectionClosed(reason)
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _statusMessage.value = reason
                }
                onDisconnectedCallback?.invoke(previousAddress)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            appendLog(PacketDirection.SYS, "MTU thương lượng: $mtu bytes")
            try {
                gatt.discoverServices()
            } catch (_: SecurityException) {
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                appendLog(PacketDirection.SYS, "Khám phá dịch vụ thất bại (status=$status)")
                return
            }
            _connectionState.value = BleConnectionState.CONNECTED
            val mapped = gatt.services.map { service ->
                val serviceUuidStr = service.uuid.toString().lowercase(Locale.ROOT)
                val chars = service.characteristics.map { ch ->
                    val props = ch.properties
                    val labels = buildList {
                        if (props and BluetoothGattCharacteristic.PROPERTY_READ != 0) add("READ")
                        if (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) add("WRITE")
                        if (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) add("WRITE_NR")
                        if (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) add("NOTIFY")
                        if (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) add("INDICATE")
                    }
                    GattCharacteristicInfo(
                        serviceUuid = serviceUuidStr,
                        uuid = ch.uuid.toString().lowercase(Locale.ROOT),
                        properties = labels,
                        canRead = props and BluetoothGattCharacteristic.PROPERTY_READ != 0,
                        canWrite = (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) ||
                            (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0),
                        canNotify = (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) ||
                            (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0),
                    )
                }
                GattServiceInfo(
                    uuid = serviceUuidStr,
                    displayName = resolveServiceName(serviceUuidStr),
                    characteristics = chars,
                )
            }
            _discoveredServices.value = mapped
            appendLog(
                PacketDirection.SYS,
                "Khám phá ${mapped.size} dịch vụ GATT thành công",
            )
            autoBootstrapStandardAndTelemetryCharacteristics(gatt)
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _rssi.value = rssi
                onRssiUpdated?.invoke(rssi)
            }
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                val value = characteristic.value ?: return
                handleIncomingCharacteristicBytes(characteristic.uuid.toString(), value)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                handleIncomingCharacteristicBytes(characteristic.uuid.toString(), value)
            }
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                val value = characteristic.value ?: return
                handleIncomingCharacteristicBytes(characteristic.uuid.toString(), value)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            handleIncomingCharacteristicBytes(characteristic.uuid.toString(), value)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            val shortUuid = characteristic.uuid.toString().take(8)
            if (status == BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION ||
                status == BluetoothGatt.GATT_INSUFFICIENT_ENCRYPTION
            ) {
                appendLog(PacketDirection.SYS, "Ghi $shortUuid cần xác thực bảo mật (status=$status) · Thử Bond...")
                _connectedDeviceAddress.value?.let { requestBond(it) }
                _statusMessage.value = "Xe yêu cầu ghép đôi xác thực bảo mật trước khi nhận lệnh."
                return
            }
            val resultText = if (status == BluetoothGatt.GATT_SUCCESS) "OK" else "Lỗi GATT $status"
            appendLog(PacketDirection.SYS, "Ghi $shortUuid: $resultText")
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _statusMessage.value = "Xe từ chối gói lệnh trên $shortUuid (GATT status=$status)"
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startRssiPolling(gatt: BluetoothGatt) {
        rssiPollJob?.cancel()
        rssiPollJob = scope.launch {
            while (isActive && activeGatt == gatt) {
                if (hasBlePermissions()) {
                    try {
                        gatt.readRemoteRssi()
                    } catch (_: Exception) {
                    }
                }
                delay(2_000L)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun autoBootstrapStandardAndTelemetryCharacteristics(gatt: BluetoothGatt) {
        scope.launch {
            gattMutex.withLock {
                // 1. Read standard Battery Level (0x2A19) if present
                val batteryChar = findCharacteristic(gatt, BATTERY_LEVEL_UUID)
                if (batteryChar != null) {
                    try {
                        gatt.readCharacteristic(batteryChar)
                        delay(200)
                        enableNotificationsInternal(gatt, batteryChar)
                        delay(200)
                    } catch (_: Exception) {
                    }
                }
                // 2. Read Firmware Revision (0x2A26) & Manufacturer (0x2A29)
                findCharacteristic(gatt, FIRMWARE_REV_UUID)?.let {
                    try {
                        gatt.readCharacteristic(it)
                        delay(200)
                    } catch (_: Exception) {
                    }
                }
                findCharacteristic(gatt, MANUFACTURER_UUID)?.let {
                    try {
                        gatt.readCharacteristic(it)
                        delay(200)
                    } catch (_: Exception) {
                    }
                }
                // 3. Subscribe to configured Dat Bike telemetry characteristic (or all vendor notify chars up to 4)
                val configuredNotify = findCharacteristic(gatt, protocolConfig.telemetryNotifyUuid)
                val notifyTargets = if (configuredNotify != null) {
                    listOf(configuredNotify)
                } else {
                    gatt.services
                        .filterNot { isStandardSigService(it.uuid.toString()) }
                        .flatMap { it.characteristics }
                        .filter {
                            (it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) ||
                                (it.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0)
                        }
                        .take(4)
                }
                notifyTargets.forEach { ch ->
                    enableNotificationsInternal(gatt, ch)
                    delay(250)
                }
                // 4. Send user-configured Auth Handshake packet if specified
                if (protocolConfig.authHandshakeHex.isNotBlank()) {
                    val authCharUuid = protocolConfig.authCharacteristicUuid
                        .takeIf { it.isNotBlank() }
                        ?: protocolConfig.commandWriteUuid
                    sendCommandHex(
                        label = "Gửi gói xác thực (Auth)",
                        hexString = protocolConfig.authHandshakeHex,
                        overrideServiceUuid = protocolConfig.primaryServiceUuid,
                        overrideCharUuid = authCharUuid,
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun readAllReadableAndSubscribeAll() {
        val gatt = activeGatt ?: return
        if (!hasBlePermissions()) return
        scope.launch {
            gattMutex.withLock {
                appendLog(PacketDirection.SYS, "Bắt đầu đọc & bật Notify toàn bộ dịch vụ GATT...")
                val nonCoreServices = gatt.services.filterNot { isStandardSigService(it.uuid.toString()) }
                for (service in nonCoreServices) {
                    for (ch in service.characteristics) {
                        val props = ch.properties
                        if (props and BluetoothGattCharacteristic.PROPERTY_READ != 0) {
                            try {
                                gatt.readCharacteristic(ch)
                                delay(240)
                            } catch (_: Exception) {
                            }
                        }
                        if ((props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) ||
                            (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0)
                        ) {
                            enableNotificationsInternal(gatt, ch)
                            delay(240)
                        }
                    }
                }
                appendLog(PacketDirection.SYS, "Hoàn tất quét đọc & đăng ký Notify toàn bộ GATT")
            }
        }
    }

    fun buildGattDiagnosticReport(): String = buildString {
        appendLine("=== DATBIKE BLE GATT REPORT ===")
        appendLine("Bike: ${_connectedDeviceName.value ?: "N/A"} (${_connectedDeviceAddress.value ?: "N/A"})")
        appendLine("State: ${_connectionState.value.name} | Bond: ${_bondState.value.name} | RSSI: ${_rssi.value ?: "--"} dBm")
        appendLine("Config Service: ${protocolConfig.primaryServiceUuid}")
        appendLine("Config Write:   ${protocolConfig.commandWriteUuid}")
        appendLine("Config Notify:  ${protocolConfig.telemetryNotifyUuid}")
        if (protocolConfig.authCharacteristicUuid.isNotBlank()) {
            appendLine("Config Auth:    ${protocolConfig.authCharacteristicUuid}")
        }
        val services = _discoveredServices.value
        appendLine("--- DISCOVERED SERVICES (${services.size}) ---")
        services.forEachIndexed { idx, svc ->
            appendLine("${idx + 1}. ${svc.uuid} (${svc.displayName})")
            svc.characteristics.forEach { ch ->
                val props = ch.properties.joinToString(",")
                val ntf = if (ch.isNotifying) " [NOTIFYING]" else ""
                appendLine("   - ${ch.uuid} [$props]$ntf")
                if (!ch.lastValueHex.isNullOrBlank()) {
                    val utf = ch.lastValueUtf8?.let { " (\"$it\")" }.orEmpty()
                    appendLine("     VAL: ${ch.lastValueHex}$utf")
                }
            }
        }
        val logs = _packetLogs.value.take(20)
        if (logs.isNotEmpty()) {
            appendLine("--- RECENT LOGS (${logs.size}) ---")
            logs.forEach { log ->
                val hexPart = if (log.hexData.isNotBlank()) " | ${log.hexData}" else ""
                appendLine("[${log.timestamp}] ${log.direction.name}: ${log.title}$hexPart")
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun readCharacteristic(serviceUuid: String, characteristicUuid: String) {
        val gatt = activeGatt ?: return
        if (!hasBlePermissions()) return
        scope.launch {
            gattMutex.withLock {
                val ch = findCharacteristic(gatt, characteristicUuid, serviceUuid) ?: return@withLock
                try {
                    gatt.readCharacteristic(ch)
                    appendLog(PacketDirection.SYS, "Đọc đặc tính ${characteristicUuid.take(8)}")
                } catch (e: Exception) {
                    appendLog(PacketDirection.SYS, "Lỗi đọc: ${e.localizedMessage}")
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun toggleNotifications(serviceUuid: String, characteristicUuid: String, enable: Boolean) {
        val gatt = activeGatt ?: return
        if (!hasBlePermissions()) return
        scope.launch {
            gattMutex.withLock {
                val ch = findCharacteristic(gatt, characteristicUuid, serviceUuid) ?: return@withLock
                if (enable) {
                    enableNotificationsInternal(gatt, ch)
                } else {
                    disableNotificationsInternal(gatt, ch)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNotificationsInternal(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
    ) {
        try {
            gatt.setCharacteristicNotification(characteristic, true)
            val cccd = characteristic.getDescriptor(UUID.fromString(CCCD_UUID))
            if (cccd != null) {
                val value = if (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
                    BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                } else {
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(cccd, value)
                } else {
                    @Suppress("DEPRECATION")
                    cccd.value = value
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(cccd)
                }
            }
            updateCharacteristicNotifyFlag(characteristic.uuid.toString(), true)
            appendLog(PacketDirection.SYS, "Bật Notify ${characteristic.uuid.toString().take(8)}")
        } catch (e: Exception) {
            appendLog(PacketDirection.SYS, "Không thể bật Notify: ${e.localizedMessage}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun disableNotificationsInternal(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
    ) {
        try {
            gatt.setCharacteristicNotification(characteristic, false)
            val cccd = characteristic.getDescriptor(UUID.fromString(CCCD_UUID))
            if (cccd != null) {
                val value = BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(cccd, value)
                } else {
                    @Suppress("DEPRECATION")
                    cccd.value = value
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(cccd)
                }
            }
            updateCharacteristicNotifyFlag(characteristic.uuid.toString(), false)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun sendCommandHex(
        label: String,
        hexString: String,
        overrideServiceUuid: String? = null,
        overrideCharUuid: String? = null,
    ): Boolean {
        val gatt = activeGatt
        if (gatt == null || _connectionState.value != BleConnectionState.CONNECTED) {
            _statusMessage.value = "Chưa kết nối xe Dat Bike qua Bluetooth."
            return false
        }
        val bytes = parseHexString(hexString)
        if (bytes == null || bytes.isEmpty()) {
            _statusMessage.value = "Chuỗi lệnh Hex không hợp lệ: $hexString"
            return false
        }
        val exactTarget = findCharacteristic(
            gatt,
            overrideCharUuid ?: protocolConfig.commandWriteUuid,
            overrideServiceUuid ?: protocolConfig.primaryServiceUuid,
        )
        val fallbackUsed = exactTarget == null
        val targetChar = exactTarget ?: gatt.services
            .filterNot { isStandardSigService(it.uuid.toString()) }
            .flatMap { it.characteristics }
            .firstOrNull {
                (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) ||
                    (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0)
            }

        if (targetChar == null) {
            appendLog(PacketDirection.SYS, "Không tìm thấy đặc tính ghi GATT cho lệnh $label")
            _statusMessage.value = "Thiết bị không có đặc tính GATT ghi tương thích. Kiểm tra UUID trong Cài đặt > Nâng cao."
            return false
        }

        val targetShortUuid = targetChar.uuid.toString().take(8)
        scope.launch {
            gattMutex.withLock {
                try {
                    val writeType = if (
                        targetChar.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0 &&
                        targetChar.properties and BluetoothGattCharacteristic.PROPERTY_WRITE == 0
                    ) {
                        BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                    } else {
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeCharacteristic(targetChar, bytes, writeType)
                    } else {
                        @Suppress("DEPRECATION")
                        targetChar.writeType = writeType
                        @Suppress("DEPRECATION")
                        targetChar.value = bytes
                        @Suppress("DEPRECATION")
                        gatt.writeCharacteristic(targetChar)
                    }
                    val suffix = if (fallbackUsed) " -> $targetShortUuid (tạm)" else " -> $targetShortUuid"
                    appendLog(PacketDirection.TX, "$label$suffix", bytes.toHexString())
                } catch (e: Exception) {
                    appendLog(PacketDirection.SYS, "Gửi lệnh thất bại: ${e.localizedMessage}")
                }
            }
        }
        return true
    }

    fun sendNavigationSyncPacket(
        maneuverCode: Byte,
        distanceMeters: Int,
        roadName: String,
    ): Pair<Boolean, String> {
        val header = parseHexString(protocolConfig.navSyncHeaderHex) ?: byteArrayOf(0xA5.toByte(), 0x02)
        val clampedDist = distanceMeters.coerceIn(0, 65535)
        val roadAscii = stripVietnameseAccentsForHud(roadName).take(14)
        val textBytes = roadAscii.toByteArray(Charsets.UTF_8)
        val payload = ByteArray(header.size + 4 + textBytes.size)
        header.copyInto(payload, 0)
        val offset = header.size
        payload[offset] = maneuverCode
        payload[offset + 1] = ((clampedDist shr 8) and 0xFF).toByte()
        payload[offset + 2] = (clampedDist and 0xFF).toByte()
        payload[offset + 3] = textBytes.size.toByte()
        textBytes.copyInto(payload, offset + 4)

        val hex = payload.toHexString()
        val sent = if (_connectionState.value == BleConnectionState.CONNECTED) {
            sendCommandHex("Đồng bộ chỉ đường ($roadAscii)", hex)
        } else {
            false
        }
        return sent to hex
    }

    fun sendAlertSyncPacket(
        alertCode: Byte,
        severityCode: Byte,
        valueByte: Int,
        shortMessage: String,
    ): Pair<Boolean, String> {
        val header = parseHexString(protocolConfig.alertSyncHeaderHex) ?: byteArrayOf(0xA5.toByte(), 0x03)
        val msgAscii = stripVietnameseAccentsForHud(shortMessage).take(14)
        val textBytes = msgAscii.toByteArray(Charsets.UTF_8)
        val payload = ByteArray(header.size + 4 + textBytes.size)
        header.copyInto(payload, 0)
        val offset = header.size
        payload[offset] = alertCode
        payload[offset + 1] = severityCode
        payload[offset + 2] = (valueByte and 0xFF).toByte()
        payload[offset + 3] = textBytes.size.toByte()
        textBytes.copyInto(payload, offset + 4)

        val hex = payload.toHexString()
        val sent = if (_connectionState.value == BleConnectionState.CONNECTED) {
            sendCommandHex("Đồng bộ cảnh báo ($msgAscii)", hex)
        } else {
            false
        }
        return sent to hex
    }

    fun sendNfcUidAuthPacket(rawUidHexSpaced: String): Boolean {
        val header = protocolConfig.nfcAuthHeaderHex.trim()
        val fullHex = if (header.isNotEmpty()) "$header $rawUidHexSpaced" else rawUidHexSpaced
        val targetChar = protocolConfig.authCharacteristicUuid.trim()
            .ifEmpty { protocolConfig.commandWriteUuid }
        return sendCommandHex(
            label = "Xác thực thẻ NFC (UID)",
            hexString = fullHex,
            overrideServiceUuid = protocolConfig.primaryServiceUuid,
            overrideCharUuid = targetChar,
        )
    }

    private fun stripVietnameseAccentsForHud(input: String): String {
        val normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .replace(Regex("[^\\x20-\\x7E]"), "")
            .trim()
    }

    private fun handleIncomingCharacteristicBytes(uuid: String, bytes: ByteArray) {
        val lowerUuid = uuid.lowercase(Locale.ROOT)
        val hex = bytes.toHexString()
        val utf8 = bytes.decodeToString().takeIf { str -> str.all { it.code in 32..126 } }

        updateCharacteristicValue(lowerUuid, hex, utf8)
        appendLog(PacketDirection.RX, "Nhận từ ${lowerUuid.take(8)}", hex)

        when (lowerUuid) {
            BATTERY_LEVEL_UUID -> {
                if (bytes.isNotEmpty()) {
                    val pct = (bytes[0].toInt() and 0xFF).coerceIn(0, 100)
                    _telemetry.update {
                        it.copy(
                            batteryPercent = pct,
                            estimatedRangeKm = (pct * 2.7f).toInt(),
                            lastUpdatedMs = System.currentTimeMillis(),
                        )
                    }
                }
            }
            FIRMWARE_REV_UUID -> {
                _telemetry.update { it.copy(firmwareVersion = utf8 ?: hex) }
            }
            MANUFACTURER_UUID -> {
                _telemetry.update { it.copy(manufacturerName = utf8 ?: hex) }
            }
            else -> {
                parseVendorTelemetryFrame(bytes, utf8)
            }
        }
    }

    private fun parseVendorTelemetryFrame(bytes: ByteArray, utf8: String?) {
        // Supports standard A5 binary telemetry frames (header 0xA5, length >= 10)
        // [0]=0xA5, [1]=SOC%, [2]=speedKmh, [3..4]=current*10 (signed), [5..6]=voltage*10,
        // [7..8]=odoKm (uint16), [9]=flags bitmask (bit0=power, bit1=lock, bit2=charging, bit3=headlight, bit4=left, bit5=right)
        if (bytes.size >= 10 && (bytes[0].toInt() and 0xFF) == 0xA5) {
            val soc = (bytes[1].toInt() and 0xFF).coerceIn(0, 100)
            val speed = (bytes[2].toInt() and 0xFF).toFloat()
            val rawCurrent = ((bytes[3].toInt() and 0xFF) shl 8) or (bytes[4].toInt() and 0xFF)
            val signedCurrent = if (rawCurrent > 32767) rawCurrent - 65536 else rawCurrent
            val rawVoltage = ((bytes[5].toInt() and 0xFF) shl 8) or (bytes[6].toInt() and 0xFF)
            val odo = ((bytes[7].toInt() and 0xFF) shl 8) or (bytes[8].toInt() and 0xFF)
            val flags = bytes[9].toInt() and 0xFF
            val tempC = if (bytes.size >= 11) (bytes[10].toInt() and 0xFF).toFloat() else null
            val isCharging = (flags and 0x04) != 0
            val remMinutes = if (isCharging) ((100 - soc) * 2.2f).toInt().coerceAtLeast(1) else null

            _telemetry.update { prev ->
                prev.copy(
                    batteryPercent = soc,
                    speedKmh = speed,
                    currentAmps = signedCurrent / 10f,
                    voltageVolts = rawVoltage / 10f,
                    odoKm = odo,
                    isPowerOn = (flags and 0x01) != 0,
                    isLocked = (flags and 0x02) != 0,
                    isCharging = isCharging,
                    headlightOn = (flags and 0x08) != 0,
                    leftTurnOn = (flags and 0x10) != 0,
                    rightTurnOn = (flags and 0x20) != 0,
                    remainingChargeMinutes = remMinutes,
                    estimatedRangeKm = (soc * 2.7f).toInt(),
                    batteryTempC = tempC ?: prev.batteryTempC,
                    lastUpdatedMs = System.currentTimeMillis(),
                )
            }
            return
        }

        // Also supports ASCII key=value frames like "SOC=49;SPD=0;CUR=23.6;ODO=4570;CHG=1"
        if (!utf8.isNullOrBlank() && utf8.contains("=")) {
            val map = utf8.split(";", ",").mapNotNull { token ->
                val parts = token.split("=")
                if (parts.size == 2) parts[0].trim().uppercase(Locale.ROOT) to parts[1].trim() else null
            }.toMap()
            if (map.isNotEmpty()) {
                _telemetry.update { prev ->
                    val soc = map["SOC"]?.toIntOrNull()?.coerceIn(0, 100) ?: prev.batteryPercent
                    val charging = map["CHG"]?.let { it == "1" || it.equals("true", true) } ?: prev.isCharging
                    prev.copy(
                        batteryPercent = soc,
                        speedKmh = map["SPD"]?.toFloatOrNull() ?: prev.speedKmh,
                        currentAmps = map["CUR"]?.toFloatOrNull() ?: prev.currentAmps,
                        voltageVolts = map["VOLT"]?.toFloatOrNull() ?: prev.voltageVolts,
                        odoKm = map["ODO"]?.toIntOrNull() ?: prev.odoKm,
                        batteryTempC = map["TEMP"]?.toFloatOrNull() ?: prev.batteryTempC,
                        isCharging = charging,
                        isPowerOn = map["PWR"]?.let { it == "1" } ?: prev.isPowerOn,
                        isLocked = map["LCK"]?.let { it == "1" } ?: prev.isLocked,
                        remainingChargeMinutes = if (charging && soc != null) ((100 - soc) * 2.2f).toInt() else prev.remainingChargeMinutes,
                        estimatedRangeKm = soc?.let { (it * 2.7f).toInt() } ?: prev.estimatedRangeKm,
                        lastUpdatedMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    fun updateTelemetryLocally(transform: (VehicleTelemetry) -> VehicleTelemetry) {
        _telemetry.update(transform)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearPacketLogs() {
        _packetLogs.value = emptyList()
    }

    private fun updateCharacteristicValue(charUuid: String, hex: String, utf8: String?) {
        _discoveredServices.update { services ->
            services.map { service ->
                service.copy(
                    characteristics = service.characteristics.map { ch ->
                        if (ch.uuid == charUuid) {
                            ch.copy(lastValueHex = hex, lastValueUtf8 = utf8)
                        } else {
                            ch
                        }
                    },
                )
            }
        }
    }

    private fun updateCharacteristicNotifyFlag(charUuid: String, enabled: Boolean) {
        val lower = charUuid.lowercase(Locale.ROOT)
        _discoveredServices.update { services ->
            services.map { service ->
                service.copy(
                    characteristics = service.characteristics.map { ch ->
                        if (ch.uuid == lower) ch.copy(isNotifying = enabled) else ch
                    },
                )
            }
        }
    }

    private fun findCharacteristic(
        gatt: BluetoothGatt,
        charUuid: String,
        serviceUuid: String? = null,
    ): BluetoothGattCharacteristic? {
        val targetChar = charUuid.trim().lowercase(Locale.ROOT)
        val targetService = serviceUuid?.trim()?.lowercase(Locale.ROOT)
        if (!targetService.isNullOrBlank()) {
            val svc = gatt.services.firstOrNull { it.uuid.toString().lowercase(Locale.ROOT) == targetService }
            svc?.characteristics?.firstOrNull { it.uuid.toString().lowercase(Locale.ROOT) == targetChar }
                ?.let { return it }
        }
        return gatt.services
            .flatMap { it.characteristics }
            .firstOrNull { it.uuid.toString().lowercase(Locale.ROOT) == targetChar }
    }

    private fun appendLog(direction: PacketDirection, title: String, hexData: String = "") {
        val log = BlePacketLog(
            id = packetIdGen.getAndIncrement(),
            timestamp = timeFormat.format(Date()),
            direction = direction,
            title = title,
            hexData = hexData,
        )
        _packetLogs.update { current -> (listOf(log) + current).take(80) }
    }

    private fun isStandardSigService(uuid: String): Boolean {
        val lower = uuid.lowercase(Locale.ROOT)
        return lower.startsWith("00001800") || lower.startsWith("00001801")
    }

    private fun resolveServiceName(uuid: String): String = when {
        uuid.startsWith("00001800") -> "Generic Access"
        uuid.startsWith("00001801") -> "Generic Attribute"
        uuid.startsWith("0000180a") -> "Thông tin thiết bị (0x180A)"
        uuid.startsWith("0000180f") -> "Dịch vụ Pin (0x180F)"
        uuid == "10cb0217-ff02-4474-a1ef-6fd88b5bdaea" -> "Dat Bike Quantum Service #1"
        uuid == "cf6900a7-4520-4a4c-977c-82979e8baccf" -> "Dat Bike Quantum Service #2"
        uuid == "d4905f67-8931-4faa-8c61-86ec7490f3c5" -> "Dat Bike Quantum Core (#3)"
        uuid == "5b6d1069-a0bc-4875-ba5b-fdc94647d918" -> "Dat Bike Quantum Service #4"
        uuid == protocolConfig.primaryServiceUuid.lowercase(Locale.ROOT) -> "Dat Bike Control UART"
        else -> "Dịch vụ tuỳ chỉnh"
    }

    fun release() {
        stopScan()
        disconnectInternal(silent = true)
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(bluetoothStateReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
        scope.cancel()
    }

    companion object {
        private const val BATTERY_LEVEL_UUID = "00002a19-0000-1000-8000-00805f9b34fb"
        private const val FIRMWARE_REV_UUID = "00002a26-0000-1000-8000-00805f9b34fb"
        private const val MANUFACTURER_UUID = "00002a29-0000-1000-8000-00805f9b34fb"
        private const val CCCD_UUID = "00002902-0000-1000-8000-00805f9b34fb"

        fun parseHexString(input: String): ByteArray? {
            val cleaned = input.replace("0x", "", ignoreCase = true)
                .replace(Regex("[\\s,:-]+"), "")
            if (cleaned.isEmpty() || cleaned.length % 2 != 0) return null
            return try {
                ByteArray(cleaned.length / 2) { index ->
                    cleaned.substring(index * 2, index * 2 + 2).toInt(16).toByte()
                }
            } catch (_: NumberFormatException) {
                null
            }
        }

        fun ByteArray.toHexString(): String = joinToString(" ") { "%02X".format(it) }
    }
}
