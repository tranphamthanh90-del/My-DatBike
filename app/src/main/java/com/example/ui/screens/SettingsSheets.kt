package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.BikeCommand
import com.example.model.BleProtocolConfig
import com.example.model.QuickActionType
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DatBikeUiState
import com.example.viewmodel.SettingsSheetType
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditQuickModesSheet(
    visibleQuickActions: List<QuickActionType>,
    onUpdateActions: (List<QuickActionType>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Tuỳ chỉnh nút điều khiển nhanh",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                text = "Chọn các chức năng hiển thị trên hàng phím tắt ở Trang chủ (tối thiểu 2 nút).",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionType.entries.forEach { action ->
                    val selected = visibleQuickActions.contains(action)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) {
                                if (visibleQuickActions.size > 2) {
                                    visibleQuickActions.filterNot { it == action }
                                } else {
                                    visibleQuickActions
                                }
                            } else {
                                visibleQuickActions + action
                            }
                            onUpdateActions(next)
                        },
                        label = { Text(labelForQuickAction(action)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepTealContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("close_edit_quick_modes_btn"),
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDetailSheet(
    sheetType: SettingsSheetType,
    uiState: DatBikeUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSaveProtocol: (BleProtocolConfig) -> Unit,
    onRenameBike: (String, String) -> Unit,
    onResetAll: () -> Unit,
    onOpenQuickModesEditor: () -> Unit,
    onOpenNfcAuth: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings = uiState.settings

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (sheetType) {
                SettingsSheetType.SMART_KEY -> {
                    Text(
                        text = stringResource(R.string.settings_smartkey_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Sử dụng cường độ tín hiệu Bluetooth RSSI thực tế để tự mở khi tới gần và tự khoá khi đi xa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    SettingSwitchRow(
                        title = "Bật SmartKey tự động",
                        subtitle = "Tự mở khoá khi tín hiệu mạnh hơn ngưỡng mở",
                        checked = settings.smartKeyEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(smartKeyEnabled = checked) }
                        },
                    )
                    SettingSliderRow(
                        title = "Ngưỡng RSSI mở khoá (khi tới gần)",
                        valueText = "${settings.smartKeyUnlockRssi} dBm",
                        value = settings.smartKeyUnlockRssi.toFloat(),
                        valueRange = -85f..-45f,
                        onValueChange = { v ->
                            val unlock = v.roundToInt()
                            onUpdateSettings {
                                it.copy(
                                    smartKeyUnlockRssi = unlock,
                                    smartKeyLockRssi = it.smartKeyLockRssi.coerceAtMost(unlock - 8),
                                )
                            }
                        },
                    )
                    SettingSliderRow(
                        title = "Ngưỡng RSSI khoá xe (khi đi xa)",
                        valueText = "${settings.smartKeyLockRssi} dBm",
                        value = settings.smartKeyLockRssi.toFloat(),
                        valueRange = -100f..-65f,
                        onValueChange = { v ->
                            val lock = v.roundToInt()
                            onUpdateSettings {
                                it.copy(
                                    smartKeyLockRssi = lock,
                                    smartKeyUnlockRssi = it.smartKeyUnlockRssi.coerceAtLeast(lock + 8),
                                )
                            }
                        },
                    )
                    SettingSwitchRow(
                        title = "Tự tắt nguồn khi dừng lâu",
                        subtitle = "Sau ${settings.autoOffMinutes} phút không di chuyển",
                        checked = settings.autoOffEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoOffEnabled = checked) }
                        },
                    )
                    SettingSliderRow(
                        title = "Thời gian tự tắt",
                        valueText = "${settings.autoOffMinutes} phút",
                        value = settings.autoOffMinutes.toFloat(),
                        valueRange = 1f..15f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(autoOffMinutes = v.roundToInt()) }
                        },
                    )
                }

                SettingsSheetType.AUTO_LOCK -> {
                    Text(
                        text = stringResource(R.string.settings_autolock_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    SettingSwitchRow(
                        title = "Tự động khoá chống trộm",
                        subtitle = "Tự kích hoạt khoá xe khi tắt máy hoặc đi xa",
                        checked = settings.autoLockEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoLockEnabled = checked) }
                        },
                    )
                    SettingSwitchRow(
                        title = "Khoá ngay khi ngắt Bluetooth",
                        subtitle = "Tự động đặt trạng thái khoá nếu mất kết nối BLE",
                        checked = settings.lockOnDisconnect,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(lockOnDisconnect = checked) }
                        },
                    )
                    SettingSliderRow(
                        title = "Độ trễ tự động khoá",
                        valueText = "${settings.autoLockDelaySeconds} giây",
                        value = settings.autoLockDelaySeconds.toFloat(),
                        valueRange = 5f..120f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(autoLockDelaySeconds = v.roundToInt()) }
                        },
                    )
                }

                SettingsSheetType.VEHICLE_CONTROL -> {
                    var bikeName by remember { mutableStateOf(uiState.activeBikeProfile?.displayName ?: uiState.headerBikeTitle) }
                    var modelName by remember { mutableStateOf(uiState.activeBikeProfile?.modelName ?: "Quantum S1") }
                    val models = listOf("Quantum S1", "Quantum S2", "Quantum S3", "Quantum", "Weaver++", "Weaver 200")

                    Text(
                        text = stringResource(R.string.settings_vehicle_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    OutlinedTextField(
                        value = bikeName,
                        onValueChange = { bikeName = it },
                        label = { Text("Tên hiển thị của xe") },
                        singleLine = true,
                        colors = datBikeTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Dòng xe Dat Bike",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        models.forEach { m ->
                            FilterChip(
                                selected = modelName == m,
                                onClick = { modelName = m },
                                label = { Text(m) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepTealContainer,
                                    selectedLabelColor = ElectricCyan,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    if (uiState.connectedAddress != null || uiState.activeBikeAddress != null) {
                        Button(
                            onClick = { onRenameBike(bikeName, modelName) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnElectricCyan,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("Lưu tên và dòng xe")
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                    SettingSliderRow(
                        title = "Giới hạn dòng sạc mục tiêu",
                        valueText = "${settings.chargeCurrentLimitAmps} A",
                        value = settings.chargeCurrentLimitAmps.toFloat(),
                        valueRange = 5f..25f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(chargeCurrentLimitAmps = v.roundToInt()) }
                        },
                    )
                    SettingSliderRow(
                        title = "Mức phanh tái sinh (Regen)",
                        valueText = "Mức ${settings.regenBrakingLevel}",
                        value = settings.regenBrakingLevel.toFloat(),
                        valueRange = 0f..3f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(regenBrakingLevel = v.roundToInt()) }
                        },
                    )
                    SettingSwitchRow(
                        title = "Chế độ Shipper",
                        subtitle = "Giữ trạng thái mở cốp/dừng nhanh khi giao hàng",
                        checked = settings.shipperModeEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(shipperModeEnabled = checked) }
                        },
                    )
                }

                SettingsSheetType.SECURITY -> {
                    var pinInput by remember { mutableStateOf(settings.pinCode) }
                    Text(
                        text = stringResource(R.string.settings_security_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    SettingSwitchRow(
                        title = "Yêu cầu mã PIN khi Bật nguồn / Mở khoá",
                        subtitle = "Tăng cường bảo vệ khi người khác cầm điện thoại",
                        checked = settings.pinProtectionEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(pinProtectionEnabled = checked) }
                        },
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }.take(4)
                            pinInput = digits
                            if (digits.length == 4) {
                                onUpdateSettings { it.copy(pinCode = digits) }
                            }
                        },
                        label = { Text("Mã PIN 4 chữ số") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = datBikeTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HorizontalDivider(color = CardBorder)
                    SettingSwitchRow(
                        title = "Xác thực bằng thẻ NFC khi Bật nguồn / Mở khoá",
                        subtitle = "Đã đăng ký ${uiState.savedNfcCards.size} thẻ NFC · Quẹt thẻ vào mặt lưng điện thoại",
                        checked = settings.nfcAuthRequired,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(nfcAuthRequired = checked) }
                        },
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenNfcAuth()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_nfc_manager_btn"),
                    ) {
                        Text("Quét & quản lý thẻ NFC của xe")
                    }
                }

                SettingsSheetType.ALERTS -> {
                    Text(
                        text = stringResource(R.string.settings_alerts_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    SettingSwitchRow(
                        title = "Thông báo trên thanh trạng thái điện thoại",
                        subtitle = "Hiển thị chỉ đường và cảnh báo vận hành bằng thông báo Android",
                        checked = settings.phoneNotificationsEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(phoneNotificationsEnabled = checked) }
                        },
                    )
                    SettingSwitchRow(
                        title = "Đồng bộ chỉ đường lên màn hình xe",
                        subtitle = "Gửi gói tin BLE HUD hướng rẽ & khoảng cách khi có kết nối",
                        checked = settings.syncNavToBikeEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(syncNavToBikeEnabled = checked) }
                        },
                    )
                    SettingSwitchRow(
                        title = "Đồng bộ cảnh báo lên xe qua BLE",
                        subtitle = "Tự động đẩy cảnh báo pin, tốc độ, nhiệt độ & lộ trình sang xe",
                        checked = settings.syncAlertsToBikeEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(syncAlertsToBikeEnabled = checked) }
                        },
                    )
                    HorizontalDivider(color = CardBorder)
                    SettingSwitchRow(
                        title = "Cảnh báo vượt ngưỡng tốc độ",
                        subtitle = "Phát cảnh báo khi vượt quá ${settings.speedAlertLimitKmh} km/h",
                        checked = settings.speedAlertEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(speedAlertEnabled = checked) }
                        },
                    )
                    SettingSliderRow(
                        title = "Ngưỡng tốc độ cảnh báo",
                        valueText = "${settings.speedAlertLimitKmh} km/h",
                        value = settings.speedAlertLimitKmh.toFloat(),
                        valueRange = 40f..90f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(speedAlertLimitKmh = (v / 5f).roundToInt() * 5) }
                        },
                    )
                    SettingSliderRow(
                        title = "Ngưỡng cảnh báo pin yếu",
                        valueText = "${settings.lowBatteryAlertPercent}%",
                        value = settings.lowBatteryAlertPercent.toFloat(),
                        valueRange = 10f..40f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(lowBatteryAlertPercent = v.roundToInt()) }
                        },
                    )
                    SettingSliderRow(
                        title = "Ngưỡng cảnh báo nhiệt độ pin cao",
                        valueText = "${settings.highTempAlertC}°C",
                        value = settings.highTempAlertC.toFloat(),
                        valueRange = 40f..60f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(highTempAlertC = v.roundToInt()) }
                        },
                    )
                    HorizontalDivider(color = CardBorder)
                    SettingSwitchRow(
                        title = "Phản hồi rung khi gửi lệnh",
                        subtitle = "Rung nhẹ xác nhận thao tác điều khiển xe",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(hapticFeedbackEnabled = checked) }
                        },
                    )
                    SettingSwitchRow(
                        title = "Giờ yên lặng ban đêm (22:00 - 06:00)",
                        subtitle = "Tắt âm báo thông báo thường vào ban đêm (giữ cảnh báo khẩn cấp)",
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(quietHoursEnabled = checked) }
                        },
                    )
                }

                SettingsSheetType.APP_PREFS -> {
                    Text(
                        text = stringResource(R.string.settings_app_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    SettingSwitchRow(
                        title = "Tự động kết nối lại khi mở app",
                        subtitle = "Ưu tiên kết nối lại xe Dat Bike gần nhất",
                        checked = settings.autoReconnectOnLaunch,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoReconnectOnLaunch = checked) }
                        },
                    )
                    SettingSwitchRow(
                        title = "Giữ sáng màn hình khi đang lái",
                        subtitle = "Không tắt màn hình khi đang mở bảng điều khiển",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(keepScreenOn = checked) }
                        },
                    )
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenQuickModesEditor()
                        },
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Tuỳ chỉnh hàng nút điều khiển nhanh", color = ElectricCyan)
                    }
                    HorizontalDivider(color = CardBorder)
                    Text(
                        text = "${stringResource(R.string.author_credit)} · ${stringResource(R.string.app_edition_label)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                SettingsSheetType.ADVANCED_BLE -> {
                    val proto = settings.protocolConfig
                    var serviceUuid by remember { mutableStateOf(proto.primaryServiceUuid) }
                    var writeUuid by remember { mutableStateOf(proto.commandWriteUuid) }
                    var notifyUuid by remember { mutableStateOf(proto.telemetryNotifyUuid) }
                    var authCharUuid by remember { mutableStateOf(proto.authCharacteristicUuid) }
                    var authHandshakeHex by remember { mutableStateOf(proto.authHandshakeHex) }
                    var nfcAuthHeaderHex by remember { mutableStateOf(proto.nfcAuthHeaderHex) }
                    var powerOnHex by remember { mutableStateOf(proto.cmdPowerOnHex) }
                    var powerOffHex by remember { mutableStateOf(proto.cmdPowerOffHex) }
                    var lockHex by remember { mutableStateOf(proto.cmdLockHex) }
                    var unlockHex by remember { mutableStateOf(proto.cmdUnlockHex) }
                    var findHex by remember { mutableStateOf(proto.cmdFindBikeHex) }
                    var speedLimitOnHex by remember { mutableStateOf(proto.cmdSpeedLimitOnHex) }
                    var speedLimitOffHex by remember { mutableStateOf(proto.cmdSpeedLimitOffHex) }
                    var eceOnHex by remember { mutableStateOf(proto.cmdEceOnHex) }
                    var eceOffHex by remember { mutableStateOf(proto.cmdEceOffHex) }
                    var rebootHex by remember { mutableStateOf(proto.cmdRebootBikeHex) }
                    var shutdownBmsHex by remember { mutableStateOf(proto.cmdShutdownBmsHex) }
                    var navHeaderHex by remember { mutableStateOf(proto.navSyncHeaderHex) }
                    var alertHeaderHex by remember { mutableStateOf(proto.alertSyncHeaderHex) }

                    Text(
                        text = "Cấu hình giao thức BLE GATT",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Tuỳ chỉnh UUID dịch vụ GATT, gói tin xác thực (Auth Handshake) tự động gửi khi kết nối và mã lệnh Hex theo phiên bản firmware xe Dat Bike của bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )

                    MonoField("Primary Service UUID", serviceUuid) { serviceUuid = it }
                    MonoField("Command Write Characteristic UUID", writeUuid) { writeUuid = it }
                    MonoField("Telemetry Notify Characteristic UUID", notifyUuid) { notifyUuid = it }
                    HorizontalDivider(color = CardBorder)
                    MonoField("Auth Characteristic UUID (tuỳ chọn)", authCharUuid) { authCharUuid = it }
                    MonoField("Hex Gói tin xác thực (Auth Handshake)", authHandshakeHex) { authHandshakeHex = it }
                    MonoField("Header Hex Gói xác thực NFC (tuỳ chọn)", nfcAuthHeaderHex) { nfcAuthHeaderHex = it }
                    HorizontalDivider(color = CardBorder)
                    MonoField("Hex Bật nguồn", powerOnHex) { powerOnHex = it }
                    MonoField("Hex Tắt nguồn", powerOffHex) { powerOffHex = it }
                    MonoField("Hex Khoá xe", lockHex) { lockHex = it }
                    MonoField("Hex Mở khoá", unlockHex) { unlockHex = it }
                    MonoField("Hex Tìm xe (Còi & Đèn)", findHex) { findHex = it }
                    MonoField("Header Hex Đồng bộ chỉ đường", navHeaderHex) { navHeaderHex = it }
                    MonoField("Header Hex Đồng bộ cảnh báo", alertHeaderHex) { alertHeaderHex = it }
                    HorizontalDivider(color = CardBorder)
                    MonoField("Hex Giới hạn tốc độ (Bật)", speedLimitOnHex) { speedLimitOnHex = it }
                    MonoField("Hex Giới hạn tốc độ (Tắt)", speedLimitOffHex) { speedLimitOffHex = it }
                    MonoField("Hex Chế độ ECE (Bật)", eceOnHex) { eceOnHex = it }
                    MonoField("Hex Chế độ ECE (Tắt)", eceOffHex) { eceOffHex = it }
                    MonoField("Hex Khởi động lại xe", rebootHex) { rebootHex = it }
                    MonoField("Hex Tắt BMS", shutdownBmsHex) { shutdownBmsHex = it }

                    Button(
                        onClick = {
                            onSaveProtocol(
                                proto.copy(
                                    primaryServiceUuid = serviceUuid.trim(),
                                    commandWriteUuid = writeUuid.trim(),
                                    telemetryNotifyUuid = notifyUuid.trim(),
                                    authCharacteristicUuid = authCharUuid.trim(),
                                    authHandshakeHex = authHandshakeHex.trim(),
                                    nfcAuthHeaderHex = nfcAuthHeaderHex.trim(),
                                    cmdPowerOnHex = powerOnHex.trim(),
                                    cmdPowerOffHex = powerOffHex.trim(),
                                    cmdLockHex = lockHex.trim(),
                                    cmdUnlockHex = unlockHex.trim(),
                                    cmdFindBikeHex = findHex.trim(),
                                    cmdSpeedLimitOnHex = speedLimitOnHex.trim(),
                                    cmdSpeedLimitOffHex = speedLimitOffHex.trim(),
                                    cmdEceOnHex = eceOnHex.trim(),
                                    cmdEceOffHex = eceOffHex.trim(),
                                    cmdRebootBikeHex = rebootHex.trim(),
                                    cmdShutdownBmsHex = shutdownBmsHex.trim(),
                                    navSyncHeaderHex = navHeaderHex.trim().ifEmpty { "A5 02" },
                                    alertSyncHeaderHex = alertHeaderHex.trim().ifEmpty { "A5 03" },
                                ),
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_ble_protocol_btn"),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }

                    OutlinedButton(
                        onClick = {
                            onResetAll()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, CrimsonAlert),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reset_all_settings_btn"),
                    ) {
                        Text(stringResource(R.string.action_reset), color = CrimsonAlert)
                    }
                }
            }
        }
    }
}

@Composable
fun PinVerificationDialog(
    command: BikeCommand,
    onConfirm: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Xác thực PIN · ${command.labelVi}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nhập mã PIN 4 số để thực hiện thao tác bảo mật.")
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(4)
                        error = false
                    },
                    isError = error,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = datBikeTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error) {
                    Text("Mã PIN không chính xác.", color = CrimsonAlert, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = onConfirm(pin)
                    if (!ok) error = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                ),
            ) {
                Text("Xác nhận")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = TextSecondary)
            }
        },
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnElectricCyan,
                checkedTrackColor = ElectricCyan,
                uncheckedBorderColor = CardBorder,
            ),
        )
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                color = ElectricCyan,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
            ),
        )
    }
}

@Composable
private fun MonoField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
        colors = datBikeTextFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun datBikeTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = CardBorder,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ElectricCyan,
)
