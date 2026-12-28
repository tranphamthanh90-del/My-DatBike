package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.BleProtocolConfig
import com.example.model.QuickActionType
import com.example.model.SavedBikeProfile
import com.example.model.SavedNfcCard
import com.example.model.TripRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.datBikeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "datbike_ble_prefs",
)

class DatBikePreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val SMART_KEY_ENABLED = booleanPreferencesKey("smart_key_enabled")
        val SMART_KEY_UNLOCK_RSSI = intPreferencesKey("smart_key_unlock_rssi")
        val SMART_KEY_LOCK_RSSI = intPreferencesKey("smart_key_lock_rssi")
        val AUTO_OFF_ENABLED = booleanPreferencesKey("auto_off_enabled")
        val AUTO_OFF_MINUTES = intPreferencesKey("auto_off_minutes")
        val AUTO_LOCK_ENABLED = booleanPreferencesKey("auto_lock_enabled")
        val AUTO_LOCK_DELAY_SEC = intPreferencesKey("auto_lock_delay_sec")
        val LOCK_ON_DISCONNECT = booleanPreferencesKey("lock_on_disconnect")
        val SHIPPER_MODE = booleanPreferencesKey("shipper_mode")
        val AUTO_UNLOCK_APPROACH = booleanPreferencesKey("auto_unlock_approach")
        val CHARGE_LIMIT_AMPS = intPreferencesKey("charge_limit_amps")
        val REGEN_LEVEL = intPreferencesKey("regen_level")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val LOW_BATTERY_ALERT = intPreferencesKey("low_battery_alert")
        val SPEED_ALERT_ENABLED = booleanPreferencesKey("speed_alert_enabled")
        val SPEED_ALERT_LIMIT = intPreferencesKey("speed_alert_limit")
        val HIGH_TEMP_ALERT_C = intPreferencesKey("high_temp_alert_c")
        val PHONE_NOTIF_ENABLED = booleanPreferencesKey("phone_notif_enabled")
        val SYNC_NAV_TO_BIKE = booleanPreferencesKey("sync_nav_to_bike")
        val SYNC_ALERTS_TO_BIKE = booleanPreferencesKey("sync_alerts_to_bike")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val NFC_AUTH_REQUIRED = booleanPreferencesKey("nfc_auth_required")
        val NFC_AUTO_SYNC_UID = booleanPreferencesKey("nfc_auto_sync_uid")
        val WARRANTY_SAFE_MODE = booleanPreferencesKey("warranty_safe_mode")
        val SPEED_LIMIT_MODE = booleanPreferencesKey("speed_limit_mode")
        val ECE_MODE = booleanPreferencesKey("ece_mode")
        val KEEP_OTA_CHECK = booleanPreferencesKey("keep_ota_check")
        val QUICK_ACTIONS_CSV = stringPreferencesKey("quick_actions_csv")

        val PROTOCOL_JSON = stringPreferencesKey("protocol_json")
        val SAVED_BIKES_JSON = stringPreferencesKey("saved_bikes_json")
        val ACTIVE_BIKE_ADDRESS = stringPreferencesKey("active_bike_address")
        val TRIPS_JSON = stringPreferencesKey("trips_json")
        val SAVED_NFC_CARDS_JSON = stringPreferencesKey("saved_nfc_cards_json")
    }

    val settingsFlow: Flow<AppSettings> = context.datBikeDataStore.data.map { prefs ->
        val default = AppSettings()
        val quickActions = prefs[Keys.QUICK_ACTIONS_CSV]
            ?.split(",")
            ?.mapNotNull { id -> QuickActionType.entries.firstOrNull { it.id == id } }
            ?.takeIf { it.isNotEmpty() }
            ?: default.visibleQuickActions

        AppSettings(
            smartKeyEnabled = prefs[Keys.SMART_KEY_ENABLED] ?: default.smartKeyEnabled,
            smartKeyUnlockRssi = prefs[Keys.SMART_KEY_UNLOCK_RSSI] ?: default.smartKeyUnlockRssi,
            smartKeyLockRssi = prefs[Keys.SMART_KEY_LOCK_RSSI] ?: default.smartKeyLockRssi,
            autoOffEnabled = prefs[Keys.AUTO_OFF_ENABLED] ?: default.autoOffEnabled,
            autoOffMinutes = prefs[Keys.AUTO_OFF_MINUTES] ?: default.autoOffMinutes,
            autoLockEnabled = prefs[Keys.AUTO_LOCK_ENABLED] ?: default.autoLockEnabled,
            autoLockDelaySeconds = prefs[Keys.AUTO_LOCK_DELAY_SEC] ?: default.autoLockDelaySeconds,
            lockOnDisconnect = prefs[Keys.LOCK_ON_DISCONNECT] ?: default.lockOnDisconnect,
            shipperModeEnabled = prefs[Keys.SHIPPER_MODE] ?: default.shipperModeEnabled,
            autoUnlockOnApproach = prefs[Keys.AUTO_UNLOCK_APPROACH] ?: default.autoUnlockOnApproach,
            chargeCurrentLimitAmps = prefs[Keys.CHARGE_LIMIT_AMPS] ?: default.chargeCurrentLimitAmps,
            regenBrakingLevel = prefs[Keys.REGEN_LEVEL] ?: default.regenBrakingLevel,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: default.hapticFeedbackEnabled,
            lowBatteryAlertPercent = prefs[Keys.LOW_BATTERY_ALERT] ?: default.lowBatteryAlertPercent,
            speedAlertEnabled = prefs[Keys.SPEED_ALERT_ENABLED] ?: default.speedAlertEnabled,
            speedAlertLimitKmh = prefs[Keys.SPEED_ALERT_LIMIT] ?: default.speedAlertLimitKmh,
            highTempAlertC = prefs[Keys.HIGH_TEMP_ALERT_C] ?: default.highTempAlertC,
            phoneNotificationsEnabled = prefs[Keys.PHONE_NOTIF_ENABLED] ?: default.phoneNotificationsEnabled,
            syncNavToBikeEnabled = prefs[Keys.SYNC_NAV_TO_BIKE] ?: default.syncNavToBikeEnabled,
            syncAlertsToBikeEnabled = prefs[Keys.SYNC_ALERTS_TO_BIKE] ?: default.syncAlertsToBikeEnabled,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: default.quietHoursEnabled,
            autoReconnectOnLaunch = prefs[Keys.AUTO_RECONNECT] ?: default.autoReconnectOnLaunch,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: default.keepScreenOn,
            pinProtectionEnabled = prefs[Keys.PIN_ENABLED] ?: default.pinProtectionEnabled,
            pinCode = prefs[Keys.PIN_CODE] ?: default.pinCode,
            nfcAuthRequired = prefs[Keys.NFC_AUTH_REQUIRED] ?: default.nfcAuthRequired,
            nfcAutoSyncUidToBike = prefs[Keys.NFC_AUTO_SYNC_UID] ?: default.nfcAutoSyncUidToBike,
            warrantySafeMode = prefs[Keys.WARRANTY_SAFE_MODE] ?: default.warrantySafeMode,
            speedLimitModeEnabled = prefs[Keys.SPEED_LIMIT_MODE] ?: default.speedLimitModeEnabled,
            eceModeEnabled = prefs[Keys.ECE_MODE] ?: default.eceModeEnabled,
            keepOtaCheckEnabled = prefs[Keys.KEEP_OTA_CHECK] ?: default.keepOtaCheckEnabled,
            visibleQuickActions = quickActions,
            protocolConfig = parseProtocolJson(prefs[Keys.PROTOCOL_JSON]),
        )
    }

    val savedBikesFlow: Flow<List<SavedBikeProfile>> = context.datBikeDataStore.data.map { prefs ->
        parseBikesJson(prefs[Keys.SAVED_BIKES_JSON])
    }

    val activeBikeAddressFlow: Flow<String?> = context.datBikeDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_BIKE_ADDRESS]?.takeIf { it.isNotBlank() }
    }

    val tripsFlow: Flow<List<TripRecord>> = context.datBikeDataStore.data.map { prefs ->
        parseTripsJson(prefs[Keys.TRIPS_JSON])
    }

    val savedNfcCardsFlow: Flow<List<SavedNfcCard>> = context.datBikeDataStore.data.map { prefs ->
        parseNfcCardsJson(prefs[Keys.SAVED_NFC_CARDS_JSON])
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.datBikeDataStore.edit { prefs ->
            val current = readSettingsFromPrefs(prefs)
            val updated = transform(current)
            prefs[Keys.SMART_KEY_ENABLED] = updated.smartKeyEnabled
            prefs[Keys.SMART_KEY_UNLOCK_RSSI] = updated.smartKeyUnlockRssi
            prefs[Keys.SMART_KEY_LOCK_RSSI] = updated.smartKeyLockRssi
            prefs[Keys.AUTO_OFF_ENABLED] = updated.autoOffEnabled
            prefs[Keys.AUTO_OFF_MINUTES] = updated.autoOffMinutes
            prefs[Keys.AUTO_LOCK_ENABLED] = updated.autoLockEnabled
            prefs[Keys.AUTO_LOCK_DELAY_SEC] = updated.autoLockDelaySeconds
            prefs[Keys.LOCK_ON_DISCONNECT] = updated.lockOnDisconnect
            prefs[Keys.SHIPPER_MODE] = updated.shipperModeEnabled
            prefs[Keys.AUTO_UNLOCK_APPROACH] = updated.autoUnlockOnApproach
            prefs[Keys.CHARGE_LIMIT_AMPS] = updated.chargeCurrentLimitAmps
            prefs[Keys.REGEN_LEVEL] = updated.regenBrakingLevel
            prefs[Keys.HAPTIC_ENABLED] = updated.hapticFeedbackEnabled
            prefs[Keys.LOW_BATTERY_ALERT] = updated.lowBatteryAlertPercent
            prefs[Keys.SPEED_ALERT_ENABLED] = updated.speedAlertEnabled
            prefs[Keys.SPEED_ALERT_LIMIT] = updated.speedAlertLimitKmh
            prefs[Keys.HIGH_TEMP_ALERT_C] = updated.highTempAlertC
            prefs[Keys.PHONE_NOTIF_ENABLED] = updated.phoneNotificationsEnabled
            prefs[Keys.SYNC_NAV_TO_BIKE] = updated.syncNavToBikeEnabled
            prefs[Keys.SYNC_ALERTS_TO_BIKE] = updated.syncAlertsToBikeEnabled
            prefs[Keys.QUIET_HOURS] = updated.quietHoursEnabled
            prefs[Keys.AUTO_RECONNECT] = updated.autoReconnectOnLaunch
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.PIN_ENABLED] = updated.pinProtectionEnabled
            prefs[Keys.PIN_CODE] = updated.pinCode
            prefs[Keys.NFC_AUTH_REQUIRED] = updated.nfcAuthRequired
            prefs[Keys.NFC_AUTO_SYNC_UID] = updated.nfcAutoSyncUidToBike
            prefs[Keys.WARRANTY_SAFE_MODE] = updated.warrantySafeMode
            prefs[Keys.SPEED_LIMIT_MODE] = updated.speedLimitModeEnabled
            prefs[Keys.ECE_MODE] = updated.eceModeEnabled
            prefs[Keys.KEEP_OTA_CHECK] = updated.keepOtaCheckEnabled
            prefs[Keys.QUICK_ACTIONS_CSV] = updated.visibleQuickActions.joinToString(",") { it.id }
            prefs[Keys.PROTOCOL_JSON] = encodeProtocolJson(updated.protocolConfig)
        }
    }

    suspend fun saveBikeProfile(profile: SavedBikeProfile, makeActive: Boolean = true) {
        context.datBikeDataStore.edit { prefs ->
            val existing = parseBikesJson(prefs[Keys.SAVED_BIKES_JSON]).toMutableList()
            val idx = existing.indexOfFirst { it.address.equals(profile.address, ignoreCase = true) }
            if (idx >= 0) {
                existing[idx] = profile
            } else {
                existing.add(0, profile)
            }
            prefs[Keys.SAVED_BIKES_JSON] = encodeBikesJson(existing)
            if (makeActive) {
                prefs[Keys.ACTIVE_BIKE_ADDRESS] = profile.address
            }
        }
    }

    suspend fun setActiveBikeAddress(address: String?) {
        context.datBikeDataStore.edit { prefs ->
            if (address.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_BIKE_ADDRESS)
            } else {
                prefs[Keys.ACTIVE_BIKE_ADDRESS] = address
            }
        }
    }

    suspend fun removeBikeProfile(address: String) {
        context.datBikeDataStore.edit { prefs ->
            val updated = parseBikesJson(prefs[Keys.SAVED_BIKES_JSON])
                .filterNot { it.address.equals(address, ignoreCase = true) }
            prefs[Keys.SAVED_BIKES_JSON] = encodeBikesJson(updated)
            if (prefs[Keys.ACTIVE_BIKE_ADDRESS]?.equals(address, ignoreCase = true) == true) {
                val next = updated.firstOrNull()?.address
                if (next != null) {
                    prefs[Keys.ACTIVE_BIKE_ADDRESS] = next
                } else {
                    prefs.remove(Keys.ACTIVE_BIKE_ADDRESS)
                }
            }
        }
    }

    suspend fun addTripRecord(trip: TripRecord) {
        context.datBikeDataStore.edit { prefs ->
            val existing = parseTripsJson(prefs[Keys.TRIPS_JSON])
            val updated = (listOf(trip) + existing).take(30)
            prefs[Keys.TRIPS_JSON] = encodeTripsJson(updated)
        }
    }

    suspend fun saveNfcCard(card: SavedNfcCard) {
        context.datBikeDataStore.edit { prefs ->
            val existing = parseNfcCardsJson(prefs[Keys.SAVED_NFC_CARDS_JSON]).toMutableList()
            val idx = existing.indexOfFirst { it.uidHex.equals(card.uidHex, ignoreCase = true) }
            if (idx >= 0) {
                existing[idx] = card
            } else {
                existing.add(0, card)
            }
            prefs[Keys.SAVED_NFC_CARDS_JSON] = encodeNfcCardsJson(existing)
        }
    }

    suspend fun markNfcCardVerified(uidHex: String) {
        context.datBikeDataStore.edit { prefs ->
            val existing = parseNfcCardsJson(prefs[Keys.SAVED_NFC_CARDS_JSON]).map { card ->
                if (card.uidHex.equals(uidHex, ignoreCase = true)) {
                    card.copy(lastVerifiedEpochMs = System.currentTimeMillis())
                } else {
                    card
                }
            }
            prefs[Keys.SAVED_NFC_CARDS_JSON] = encodeNfcCardsJson(existing)
        }
    }

    suspend fun removeNfcCard(uidHex: String) {
        context.datBikeDataStore.edit { prefs ->
            val updated = parseNfcCardsJson(prefs[Keys.SAVED_NFC_CARDS_JSON])
                .filterNot { it.uidHex.equals(uidHex, ignoreCase = true) }
            prefs[Keys.SAVED_NFC_CARDS_JSON] = encodeNfcCardsJson(updated)
        }
    }

    suspend fun clearAllSavedData() {
        context.datBikeDataStore.edit { it.clear() }
    }

    private fun readSettingsFromPrefs(prefs: Preferences): AppSettings {
        val default = AppSettings()
        val quickActions = prefs[Keys.QUICK_ACTIONS_CSV]
            ?.split(",")
            ?.mapNotNull { id -> QuickActionType.entries.firstOrNull { it.id == id } }
            ?.takeIf { it.isNotEmpty() }
            ?: default.visibleQuickActions
        return AppSettings(
            smartKeyEnabled = prefs[Keys.SMART_KEY_ENABLED] ?: default.smartKeyEnabled,
            smartKeyUnlockRssi = prefs[Keys.SMART_KEY_UNLOCK_RSSI] ?: default.smartKeyUnlockRssi,
            smartKeyLockRssi = prefs[Keys.SMART_KEY_LOCK_RSSI] ?: default.smartKeyLockRssi,
            autoOffEnabled = prefs[Keys.AUTO_OFF_ENABLED] ?: default.autoOffEnabled,
            autoOffMinutes = prefs[Keys.AUTO_OFF_MINUTES] ?: default.autoOffMinutes,
            autoLockEnabled = prefs[Keys.AUTO_LOCK_ENABLED] ?: default.autoLockEnabled,
            autoLockDelaySeconds = prefs[Keys.AUTO_LOCK_DELAY_SEC] ?: default.autoLockDelaySeconds,
            lockOnDisconnect = prefs[Keys.LOCK_ON_DISCONNECT] ?: default.lockOnDisconnect,
            shipperModeEnabled = prefs[Keys.SHIPPER_MODE] ?: default.shipperModeEnabled,
            autoUnlockOnApproach = prefs[Keys.AUTO_UNLOCK_APPROACH] ?: default.autoUnlockOnApproach,
            chargeCurrentLimitAmps = prefs[Keys.CHARGE_LIMIT_AMPS] ?: default.chargeCurrentLimitAmps,
            regenBrakingLevel = prefs[Keys.REGEN_LEVEL] ?: default.regenBrakingLevel,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: default.hapticFeedbackEnabled,
            lowBatteryAlertPercent = prefs[Keys.LOW_BATTERY_ALERT] ?: default.lowBatteryAlertPercent,
            speedAlertEnabled = prefs[Keys.SPEED_ALERT_ENABLED] ?: default.speedAlertEnabled,
            speedAlertLimitKmh = prefs[Keys.SPEED_ALERT_LIMIT] ?: default.speedAlertLimitKmh,
            highTempAlertC = prefs[Keys.HIGH_TEMP_ALERT_C] ?: default.highTempAlertC,
            phoneNotificationsEnabled = prefs[Keys.PHONE_NOTIF_ENABLED] ?: default.phoneNotificationsEnabled,
            syncNavToBikeEnabled = prefs[Keys.SYNC_NAV_TO_BIKE] ?: default.syncNavToBikeEnabled,
            syncAlertsToBikeEnabled = prefs[Keys.SYNC_ALERTS_TO_BIKE] ?: default.syncAlertsToBikeEnabled,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: default.quietHoursEnabled,
            autoReconnectOnLaunch = prefs[Keys.AUTO_RECONNECT] ?: default.autoReconnectOnLaunch,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: default.keepScreenOn,
            pinProtectionEnabled = prefs[Keys.PIN_ENABLED] ?: default.pinProtectionEnabled,
            pinCode = prefs[Keys.PIN_CODE] ?: default.pinCode,
            nfcAuthRequired = prefs[Keys.NFC_AUTH_REQUIRED] ?: default.nfcAuthRequired,
            nfcAutoSyncUidToBike = prefs[Keys.NFC_AUTO_SYNC_UID] ?: default.nfcAutoSyncUidToBike,
            warrantySafeMode = prefs[Keys.WARRANTY_SAFE_MODE] ?: default.warrantySafeMode,
            speedLimitModeEnabled = prefs[Keys.SPEED_LIMIT_MODE] ?: default.speedLimitModeEnabled,
            eceModeEnabled = prefs[Keys.ECE_MODE] ?: default.eceModeEnabled,
            keepOtaCheckEnabled = prefs[Keys.KEEP_OTA_CHECK] ?: default.keepOtaCheckEnabled,
            visibleQuickActions = quickActions,
            protocolConfig = parseProtocolJson(prefs[Keys.PROTOCOL_JSON]),
        )
    }

    private fun parseProtocolJson(raw: String?): BleProtocolConfig {
        val def = BleProtocolConfig()
        if (raw.isNullOrBlank()) return def
        return try {
            val obj = JSONObject(raw)
            BleProtocolConfig(
                primaryServiceUuid = obj.optString("svc", def.primaryServiceUuid),
                commandWriteUuid = obj.optString("wr", def.commandWriteUuid),
                telemetryNotifyUuid = obj.optString("ntf", def.telemetryNotifyUuid),
                authCharacteristicUuid = obj.optString("authChar", def.authCharacteristicUuid),
                authHandshakeHex = obj.optString("authHex", def.authHandshakeHex),
                nfcAuthHeaderHex = obj.optString("nfcHdr", def.nfcAuthHeaderHex),
                cmdPowerOnHex = obj.optString("pwrOn", def.cmdPowerOnHex),
                cmdPowerOffHex = obj.optString("pwrOff", def.cmdPowerOffHex),
                cmdLockHex = obj.optString("lock", def.cmdLockHex),
                cmdUnlockHex = obj.optString("unlock", def.cmdUnlockHex),
                cmdFindBikeHex = obj.optString("find", def.cmdFindBikeHex),
                cmdOpenTrunkHex = obj.optString("trunk", def.cmdOpenTrunkHex),
                cmdShipperOnHex = obj.optString("shipOn", def.cmdShipperOnHex),
                cmdShipperOffHex = obj.optString("shipOff", def.cmdShipperOffHex),
                cmdLeftTurnHex = obj.optString("left", def.cmdLeftTurnHex),
                cmdRightTurnHex = obj.optString("right", def.cmdRightTurnHex),
                cmdHeadlightHex = obj.optString("light", def.cmdHeadlightHex),
                cmdReverseHex = obj.optString("rev", def.cmdReverseHex),
                cmdSpeedLimitOnHex = obj.optString("spdLimOn", def.cmdSpeedLimitOnHex),
                cmdSpeedLimitOffHex = obj.optString("spdLimOff", def.cmdSpeedLimitOffHex),
                cmdEceOnHex = obj.optString("eceOn", def.cmdEceOnHex),
                cmdEceOffHex = obj.optString("eceOff", def.cmdEceOffHex),
                cmdRebootBikeHex = obj.optString("reboot", def.cmdRebootBikeHex),
                cmdShutdownBmsHex = obj.optString("bmsOff", def.cmdShutdownBmsHex),
                navSyncHeaderHex = obj.optString("navHdr", def.navSyncHeaderHex),
                alertSyncHeaderHex = obj.optString("alertHdr", def.alertSyncHeaderHex),
            )
        } catch (_: Exception) {
            def
        }
    }

    private fun encodeProtocolJson(cfg: BleProtocolConfig): String = JSONObject().apply {
        put("svc", cfg.primaryServiceUuid)
        put("wr", cfg.commandWriteUuid)
        put("ntf", cfg.telemetryNotifyUuid)
        put("authChar", cfg.authCharacteristicUuid)
        put("authHex", cfg.authHandshakeHex)
        put("nfcHdr", cfg.nfcAuthHeaderHex)
        put("pwrOn", cfg.cmdPowerOnHex)
        put("pwrOff", cfg.cmdPowerOffHex)
        put("lock", cfg.cmdLockHex)
        put("unlock", cfg.cmdUnlockHex)
        put("find", cfg.cmdFindBikeHex)
        put("trunk", cfg.cmdOpenTrunkHex)
        put("shipOn", cfg.cmdShipperOnHex)
        put("shipOff", cfg.cmdShipperOffHex)
        put("left", cfg.cmdLeftTurnHex)
        put("right", cfg.cmdRightTurnHex)
        put("light", cfg.cmdHeadlightHex)
        put("rev", cfg.cmdReverseHex)
        put("spdLimOn", cfg.cmdSpeedLimitOnHex)
        put("spdLimOff", cfg.cmdSpeedLimitOffHex)
        put("eceOn", cfg.cmdEceOnHex)
        put("eceOff", cfg.cmdEceOffHex)
        put("reboot", cfg.cmdRebootBikeHex)
        put("bmsOff", cfg.cmdShutdownBmsHex)
        put("navHdr", cfg.navSyncHeaderHex)
        put("alertHdr", cfg.alertSyncHeaderHex)
    }.toString()

    private fun parseBikesJson(raw: String?): List<SavedBikeProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SavedBikeProfile(
                            address = o.getString("address"),
                            displayName = o.optString("displayName", o.getString("address")),
                            modelName = o.optString("modelName", "Quantum S1"),
                            lastConnectedEpochMs = o.optLong("lastConnected", 0L),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeBikesJson(bikes: List<SavedBikeProfile>): String = JSONArray().apply {
        bikes.forEach { bike ->
            put(
                JSONObject().apply {
                    put("address", bike.address)
                    put("displayName", bike.displayName)
                    put("modelName", bike.modelName)
                    put("lastConnected", bike.lastConnectedEpochMs)
                },
            )
        }
    }.toString()

    private fun parseTripsJson(raw: String?): List<TripRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TripRecord(
                            id = o.optLong("id", i.toLong()),
                            startTimeLabel = o.optString("startTime", ""),
                            durationMinutes = o.optInt("duration", 0),
                            distanceKm = o.optDouble("distance", 0.0).toFloat(),
                            maxSpeedKmh = o.optDouble("maxSpeed", 0.0).toFloat(),
                            batteryDeltaPercent = o.optInt("batDelta", 0),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeTripsJson(trips: List<TripRecord>): String = JSONArray().apply {
        trips.forEach { t ->
            put(
                JSONObject().apply {
                    put("id", t.id)
                    put("startTime", t.startTimeLabel)
                    put("duration", t.durationMinutes)
                    put("distance", t.distanceKm.toDouble())
                    put("maxSpeed", t.maxSpeedKmh.toDouble())
                    put("batDelta", t.batteryDeltaPercent)
                },
            )
        }
    }.toString()

    private fun parseNfcCardsJson(raw: String?): List<SavedNfcCard> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SavedNfcCard(
                            uidHex = o.getString("uid"),
                            label = o.optString("label", "Thẻ NFC Dat Bike"),
                            techSummary = o.optString("tech", "NfcA"),
                            atqaSak = o.optString("atqaSak", ""),
                            ndefText = o.optString("ndef", "").takeIf { it.isNotBlank() },
                            addedAtEpochMs = o.optLong("addedAt", 0L),
                            lastVerifiedEpochMs = o.optLong("lastVerified", 0L),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeNfcCardsJson(cards: List<SavedNfcCard>): String = JSONArray().apply {
        cards.forEach { c ->
            put(
                JSONObject().apply {
                    put("uid", c.uidHex)
                    put("label", c.label)
                    put("tech", c.techSummary)
                    put("atqaSak", c.atqaSak)
                    put("ndef", c.ndefText ?: "")
                    put("addedAt", c.addedAtEpochMs)
                    put("lastVerified", c.lastVerifiedEpochMs)
                },
            )
        }
    }.toString()
}
