package com.example.model

enum class BleConnectionState {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    DISCOVERING,
    CONNECTED,
}

enum class BleBondState {
    NONE,
    BONDING,
    BONDED,
}

enum class MainTab {
    HOME,
    MY_BIKE,
    SETTINGS,
}

enum class QuickActionType(val id: String) {
    SMART_KEY("smart_key"),
    AUTO_OFF("auto_off"),
    LOCK_BIKE("lock_bike"),
    SHIPPER("shipper"),
    AUTO_LOCK("auto_lock"),
    REVERSE_ASSIST("reverse_assist"),
    OPEN_TRUNK("open_trunk"),
}

enum class BikeCommand(val labelVi: String) {
    POWER_ON("Bật nguồn xe"),
    POWER_OFF("Tắt nguồn xe"),
    LOCK("Khoá xe"),
    UNLOCK("Mở khoá xe"),
    FIND_BIKE("Tìm xe (còi & đèn)"),
    OPEN_TRUNK("Mở cốp yên"),
    SHIPPER_ON("Bật chế độ Shipper"),
    SHIPPER_OFF("Tắt chế độ Shipper"),
    TOGGLE_LEFT_TURN("Xi-nhan trái"),
    TOGGLE_RIGHT_TURN("Xi-nhan phải"),
    TOGGLE_HEADLIGHT("Đèn pha"),
    TOGGLE_REVERSE("Chế độ lùi xe"),
    SPEED_LIMIT_ON("Bật chế độ giới hạn tốc độ"),
    SPEED_LIMIT_OFF("Tắt chế độ giới hạn tốc độ"),
    ECE_MODE_ON("Bật chế độ ECE"),
    ECE_MODE_OFF("Tắt chế độ ECE"),
    REBOOT_BIKE("Khởi động lại xe"),
    SHUTDOWN_BMS("Tắt BMS"),
}

data class ScannedBleDevice(
    val address: String,
    val name: String?,
    val rssi: Int,
    val isDatBikeCandidate: Boolean,
    val isBonded: Boolean = false,
    val serviceUuids: List<String> = emptyList(),
    val lastSeenMs: Long = System.currentTimeMillis(),
)

data class SavedBikeProfile(
    val address: String,
    val displayName: String,
    val modelName: String = "Quantum S1",
    val lastConnectedEpochMs: Long = 0L,
)

data class GattCharacteristicInfo(
    val serviceUuid: String,
    val uuid: String,
    val properties: List<String>,
    val canRead: Boolean,
    val canWrite: Boolean,
    val canNotify: Boolean,
    val isNotifying: Boolean = false,
    val lastValueHex: String? = null,
    val lastValueUtf8: String? = null,
)

data class GattServiceInfo(
    val uuid: String,
    val displayName: String,
    val characteristics: List<GattCharacteristicInfo>,
)

enum class PacketDirection { TX, RX, SYS }

data class BlePacketLog(
    val id: Long,
    val timestamp: String,
    val direction: PacketDirection,
    val title: String,
    val hexData: String = "",
)

data class VehicleTelemetry(
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val remainingChargeMinutes: Int? = null,
    val estimatedRangeKm: Int? = null,
    val speedKmh: Float? = null,
    val currentAmps: Float? = null,
    val voltageVolts: Float? = null,
    val batteryTempC: Float? = null,
    val odoKm: Int? = null,
    val isLocked: Boolean = false,
    val isPowerOn: Boolean = false,
    val leftTurnOn: Boolean = false,
    val rightTurnOn: Boolean = false,
    val headlightOn: Boolean = false,
    val reverseAssistOn: Boolean = false,
    val firmwareVersion: String? = null,
    val manufacturerName: String? = null,
    val lastUpdatedMs: Long = 0L,
)

data class TripRecord(
    val id: Long,
    val startTimeLabel: String,
    val durationMinutes: Int,
    val distanceKm: Float,
    val maxSpeedKmh: Float,
    val batteryDeltaPercent: Int,
)

enum class NavManeuver(val bleCode: Byte, val labelVi: String) {
    STRAIGHT(0x01, "Đi thẳng"),
    TURN_LEFT(0x02, "Rẽ trái"),
    TURN_RIGHT(0x03, "Rẽ phải"),
    SLIGHT_LEFT(0x04, "Chếch sang trái"),
    SLIGHT_RIGHT(0x05, "Chếch sang phải"),
    ROUNDABOUT(0x06, "Vào vòng xuyến"),
    U_TURN(0x07, "Quay đầu"),
    ARRIVED(0x08, "Đã đến đích"),
}

data class NavigationStep(
    val id: Long,
    val maneuver: NavManeuver,
    val distanceMeters: Int,
    val roadName: String,
)

data class ActiveNavigationState(
    val isActive: Boolean = false,
    val destinationName: String = "",
    val steps: List<NavigationStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val syncedToBike: Boolean = false,
    val lastSyncedHex: String? = null,
    val lastSyncTime: String? = null,
) {
    val currentStep: NavigationStep?
        get() = steps.getOrNull(currentStepIndex)

    val totalRemainingMeters: Int
        get() = if (currentStepIndex < steps.size) {
            steps.subList(currentStepIndex, steps.size).sumOf { it.distanceMeters }
        } else {
            0
        }
}

enum class AlertSeverity(val bleCode: Byte, val labelVi: String) {
    INFO(0x01, "Thông tin"),
    WARNING(0x02, "Cảnh báo"),
    CRITICAL(0x03, "Khẩn cấp"),
}

enum class BikeAlertType(val bleCode: Byte, val defaultTitleVi: String) {
    LOW_BATTERY(0x01, "Cảnh báo pin yếu"),
    HIGH_TEMP(0x02, "Nhiệt độ pin cao"),
    SPEED_LIMIT(0x03, "Vượt ngưỡng tốc độ"),
    ANTI_THEFT_DISCONNECT(0x04, "Mất kết nối / Chống trộm"),
    HAZARD_AHEAD(0x05, "Chướng ngại vật phía trước"),
    RAIN_SLIPPERY(0x06, "Trời mưa, đường trơn"),
    CHARGE_REMINDER(0x07, "Nhắc kiểm tra sạc pin"),
}

data class BikeAlertItem(
    val id: Long,
    val type: BikeAlertType,
    val severity: AlertSeverity,
    val title: String,
    val message: String,
    val timestamp: String,
    val syncedToBike: Boolean,
    val hexPayload: String? = null,
    val unread: Boolean = true,
)

enum class DangerZoneAction {
    SPEED_LIMIT_MODE,
    ECE_MODE,
    REBOOT_BIKE,
    SHUTDOWN_BMS,
    VEHICLE_FIRMWARE,
}

data class SavedNfcCard(
    val uidHex: String,
    val label: String,
    val techSummary: String = "ISO 14443-A (NfcA)",
    val atqaSak: String = "",
    val ndefText: String? = null,
    val addedAtEpochMs: Long = System.currentTimeMillis(),
    val lastVerifiedEpochMs: Long = 0L,
)

data class NfcTagScanResult(
    val uidHex: String,
    val rawUidBytesHex: String,
    val techSummary: String,
    val atqaSak: String = "",
    val ndefText: String? = null,
    val scannedAtEpochMs: Long = System.currentTimeMillis(),
)

data class BleProtocolConfig(
    val primaryServiceUuid: String = "6e400001-b5a3-f393-e0a9-e50e24dcca9e",
    val commandWriteUuid: String = "6e400002-b5a3-f393-e0a9-e50e24dcca9e",
    val telemetryNotifyUuid: String = "6e400003-b5a3-f393-e0a9-e50e24dcca9e",
    val authCharacteristicUuid: String = "",
    val authHandshakeHex: String = "",
    val nfcAuthHeaderHex: String = "",
    val cmdPowerOnHex: String = "A5 01 01 01",
    val cmdPowerOffHex: String = "A5 01 01 00",
    val cmdLockHex: String = "A5 01 02 01",
    val cmdUnlockHex: String = "A5 01 02 00",
    val cmdFindBikeHex: String = "A5 01 03 01",
    val cmdOpenTrunkHex: String = "A5 01 04 01",
    val cmdShipperOnHex: String = "A5 01 05 01",
    val cmdShipperOffHex: String = "A5 01 05 00",
    val cmdLeftTurnHex: String = "A5 01 06 01",
    val cmdRightTurnHex: String = "A5 01 06 02",
    val cmdHeadlightHex: String = "A5 01 07 01",
    val cmdReverseHex: String = "A5 01 08 01",
    val cmdSpeedLimitOnHex: String = "A5 09 01 01",
    val cmdSpeedLimitOffHex: String = "A5 09 01 00",
    val cmdEceOnHex: String = "A5 09 02 01",
    val cmdEceOffHex: String = "A5 09 02 00",
    val cmdRebootBikeHex: String = "A5 09 03 55",
    val cmdShutdownBmsHex: String = "A5 09 04 AA",
    val navSyncHeaderHex: String = "A5 02",
    val alertSyncHeaderHex: String = "A5 03",
) {
    fun hexFor(command: BikeCommand): String = when (command) {
        BikeCommand.POWER_ON -> cmdPowerOnHex
        BikeCommand.POWER_OFF -> cmdPowerOffHex
        BikeCommand.LOCK -> cmdLockHex
        BikeCommand.UNLOCK -> cmdUnlockHex
        BikeCommand.FIND_BIKE -> cmdFindBikeHex
        BikeCommand.OPEN_TRUNK -> cmdOpenTrunkHex
        BikeCommand.SHIPPER_ON -> cmdShipperOnHex
        BikeCommand.SHIPPER_OFF -> cmdShipperOffHex
        BikeCommand.TOGGLE_LEFT_TURN -> cmdLeftTurnHex
        BikeCommand.TOGGLE_RIGHT_TURN -> cmdRightTurnHex
        BikeCommand.TOGGLE_HEADLIGHT -> cmdHeadlightHex
        BikeCommand.TOGGLE_REVERSE -> cmdReverseHex
        BikeCommand.SPEED_LIMIT_ON -> cmdSpeedLimitOnHex
        BikeCommand.SPEED_LIMIT_OFF -> cmdSpeedLimitOffHex
        BikeCommand.ECE_MODE_ON -> cmdEceOnHex
        BikeCommand.ECE_MODE_OFF -> cmdEceOffHex
        BikeCommand.REBOOT_BIKE -> cmdRebootBikeHex
        BikeCommand.SHUTDOWN_BMS -> cmdShutdownBmsHex
    }
}

data class AppSettings(
    val smartKeyEnabled: Boolean = false,
    val smartKeyUnlockRssi: Int = -65,
    val smartKeyLockRssi: Int = -85,
    val autoOffEnabled: Boolean = true,
    val autoOffMinutes: Int = 5,
    val autoLockEnabled: Boolean = true,
    val autoLockDelaySeconds: Int = 30,
    val lockOnDisconnect: Boolean = true,
    val shipperModeEnabled: Boolean = false,
    val autoUnlockOnApproach: Boolean = false,
    val chargeCurrentLimitAmps: Int = 15,
    val regenBrakingLevel: Int = 2,
    val hapticFeedbackEnabled: Boolean = true,
    val lowBatteryAlertPercent: Int = 20,
    val speedAlertEnabled: Boolean = true,
    val speedAlertLimitKmh: Int = 60,
    val highTempAlertC: Int = 48,
    val phoneNotificationsEnabled: Boolean = true,
    val syncNavToBikeEnabled: Boolean = true,
    val syncAlertsToBikeEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val autoReconnectOnLaunch: Boolean = true,
    val keepScreenOn: Boolean = false,
    val pinProtectionEnabled: Boolean = false,
    val pinCode: String = "",
    val nfcAuthRequired: Boolean = false,
    val nfcAutoSyncUidToBike: Boolean = true,
    val warrantySafeMode: Boolean = true,
    val speedLimitModeEnabled: Boolean = false,
    val eceModeEnabled: Boolean = false,
    val keepOtaCheckEnabled: Boolean = true,
    val visibleQuickActions: List<QuickActionType> = listOf(
        QuickActionType.SMART_KEY,
        QuickActionType.AUTO_OFF,
        QuickActionType.LOCK_BIKE,
        QuickActionType.SHIPPER,
        QuickActionType.AUTO_LOCK,
    ),
    val protocolConfig: BleProtocolConfig = BleProtocolConfig(),
)
