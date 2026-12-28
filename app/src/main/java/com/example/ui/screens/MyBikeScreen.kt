package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BikeCommand
import com.example.model.BleBondState
import com.example.model.BlePacketLog
import com.example.model.GattServiceInfo
import com.example.model.PacketDirection
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CardBorder
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfacePill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DatBikeUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyBikeScreen(
    uiState: DatBikeUiState,
    onCommand: (BikeCommand) -> Unit,
    onOpenScanner: () -> Unit,
    onReadCharacteristic: (serviceUuid: String, charUuid: String) -> Unit,
    onToggleNotify: (serviceUuid: String, charUuid: String, enable: Boolean) -> Unit,
    onSendCustomHex: (hex: String, serviceUuid: String?, charUuid: String?) -> Unit,
    onClearLogs: () -> Unit,
    onOpenNavigation: () -> Unit,
    onOpenAlerts: () -> Unit,
    onBondConnectedBike: () -> Unit,
    onSendAuthHandshake: () -> Unit,
    onScanAllGatt: () -> Unit,
    onCopyGattReport: () -> Unit,
    onAssignCharacteristicRole: (serviceUuid: String, charUuid: String, role: String) -> Unit,
    onOpenNfcAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val telemetry = uiState.telemetry
    var customHexInput by remember { mutableStateOf("A5 01 03 01") }
    var selectedTargetChar by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        // Vehicle Summary Header
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.headerBikeTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val modelLabel = uiState.activeBikeProfile?.modelName ?: "Dat Bike Quantum"
                        val addrLabel = uiState.connectedAddress ?: uiState.activeBikeProfile?.address ?: "Chưa ghép nối"
                        Text(
                            text = "$modelLabel · $addrLabel",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = TextSecondary,
                        )
                        if (telemetry.firmwareVersion != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Firmware: ${telemetry.firmwareVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan,
                            )
                        }
                    }
                    if (!uiState.isConnected) {
                        Button(
                            onClick = onOpenScanner,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnElectricCyan,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("my_bike_connect_btn"),
                        ) {
                            Text(stringResource(R.string.scanner_connect_btn))
                        }
                    } else {
                        val (bondLabel, bondColor) = when (uiState.bondState) {
                            BleBondState.BONDED -> "Đã ghép đôi" to EmeraldSignal
                            BleBondState.BONDING -> "Đang ghép..." to AmberSignal
                            BleBondState.NONE -> "Chưa Bond" to TextSecondary
                        }
                        Box(
                            modifier = Modifier
                                .background(bondColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = bondColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = bondLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = bondColor,
                                )
                            }
                        }
                    }
                }

                if (uiState.isConnected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (uiState.bondState != BleBondState.BONDED) {
                            OutlinedButton(
                                onClick = onBondConnectedBike,
                                border = BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("my_bike_bond_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = EmeraldSignal,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ghép đôi (Bond)", color = EmeraldSignal)
                            }
                        }
                        OutlinedButton(
                            onClick = onSendAuthHandshake,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("my_bike_send_auth_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auth Hex", color = ElectricCyan, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenNfcAuth,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.nfcAuthenticatedUid != null) EmeraldSignal else ElectricCyan.copy(alpha = 0.7f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("my_bike_nfc_auth_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Nfc,
                            contentDescription = null,
                            tint = if (uiState.nfcAuthenticatedUid != null) EmeraldSignal else ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.nfcAuthenticatedCardLabel != null) {
                                "Đã xác thực NFC: ${uiState.nfcAuthenticatedCardLabel}"
                            } else {
                                "Xác thực qua thẻ NFC (${uiState.savedNfcCards.size} thẻ)"
                            },
                            color = if (uiState.nfcAuthenticatedUid != null) EmeraldSignal else ElectricCyan,
                        )
                    }
                }
            }
        }

        // Quick Sync Shortcuts (Navigation HUD + Operational Alerts)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onOpenNavigation,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("my_bike_nav_sync_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.nav_sync_title), color = ElectricCyan)
            }
            OutlinedButton(
                onClick = onOpenAlerts,
                border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("my_bike_alerts_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = AmberSignal,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cảnh báo (${uiState.alerts.size})", color = AmberSignal)
            }
        }

        // Section 1: Live BMS & Motor Telemetry (2x3 Grid)
        Text(
            text = stringResource(R.string.section_live_telemetry),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryMetricCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    label = stringResource(R.string.metric_battery),
                    value = telemetry.batteryPercent?.let { "$it%" } ?: "--%",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricCard(
                    icon = Icons.Rounded.Bolt,
                    label = stringResource(R.string.metric_voltage),
                    value = telemetry.voltageVolts?.let {
                        String.format(Locale.forLanguageTag("vi-VN"), "%.1f V", it)
                    } ?: "-- V",
                    accent = AmberSignal,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryMetricCard(
                    icon = Icons.Rounded.ElectricMeter,
                    label = stringResource(R.string.metric_current),
                    value = telemetry.currentAmps?.let {
                        String.format(Locale.forLanguageTag("vi-VN"), "%.1f A", it)
                    } ?: "-- A",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricCard(
                    icon = Icons.Rounded.Thermostat,
                    label = stringResource(R.string.metric_temp),
                    value = telemetry.batteryTempC?.let { "${it.toInt()}°C" } ?: "--°C",
                    accent = EmeraldSignal,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryMetricCard(
                    icon = Icons.Rounded.Speed,
                    label = stringResource(R.string.metric_speed),
                    value = telemetry.speedKmh?.let { "${it.toInt()} km/h" } ?: "0 km/h",
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricCard(
                    icon = Icons.Rounded.Route,
                    label = stringResource(R.string.metric_odo),
                    value = telemetry.odoKm?.let { "$it km" } ?: "---- km",
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Section 2: Extended Controls
        Text(
            text = stringResource(R.string.section_quick_controls),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExtendedControlChip(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = stringResource(R.string.control_left_signal),
                active = telemetry.leftTurnOn,
                testTag = "ext_ctrl_left",
                onClick = { onCommand(BikeCommand.TOGGLE_LEFT_TURN) },
            )
            ExtendedControlChip(
                icon = Icons.Rounded.Highlight,
                label = stringResource(R.string.control_headlight),
                active = telemetry.headlightOn,
                testTag = "ext_ctrl_headlight",
                onClick = { onCommand(BikeCommand.TOGGLE_HEADLIGHT) },
            )
            ExtendedControlChip(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                label = stringResource(R.string.control_right_signal),
                active = telemetry.rightTurnOn,
                testTag = "ext_ctrl_right",
                onClick = { onCommand(BikeCommand.TOGGLE_RIGHT_TURN) },
            )
            ExtendedControlChip(
                icon = Icons.Rounded.Luggage,
                label = stringResource(R.string.control_open_trunk),
                active = false,
                testTag = "ext_ctrl_trunk",
                onClick = { onCommand(BikeCommand.OPEN_TRUNK) },
            )
            ExtendedControlChip(
                icon = Icons.Rounded.UTurnLeft,
                label = stringResource(R.string.mode_reverse),
                active = telemetry.reverseAssistOn,
                testTag = "ext_ctrl_reverse",
                onClick = { onCommand(BikeCommand.TOGGLE_REVERSE) },
            )
        }

        // Section 3: Live Bluetooth GATT Inspector & Raw Hex Console
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.section_gatt_inspector),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            val totalChars = uiState.discoveredServices.sumOf { it.characteristics.size }
            if (uiState.discoveredServices.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.gatt_services_count,
                        uiState.discoveredServices.size,
                        totalChars,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.discoveredServices.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BluetoothSearching,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.gatt_no_connection),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                } else {
                    if (!uiState.isProtocolMatchedOnBike) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberSignal.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = AmberSignal,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "UUID giao thức chưa khớp (${uiState.discoveredServices.size} dịch vụ)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = AmberSignal,
                                    )
                                }
                                Text(
                                    text = "Xe đã kết nối BLE thành công, nhưng UUID mặc định chưa khớp giao thức riêng của xe nên nút điều khiển chưa có tác dụng. Hãy bấm \"Đọc toàn bộ GATT\" rồi \"Sao chép GATT\" để kiểm tra hoặc gán đúng đặc tính bên dưới.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onScanAllGatt,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gatt_scan_all_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đọc tất cả", color = ElectricCyan, maxLines = 1)
                        }
                        Button(
                            onClick = onCopyGattReport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnElectricCyan,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gatt_copy_report_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sao chép GATT", maxLines = 1)
                        }
                    }

                    val proto = uiState.settings.protocolConfig
                    uiState.discoveredServices.forEach { service ->
                        GattServiceCard(
                            service = service,
                            selectedTarget = selectedTargetChar,
                            configuredWriteUuid = proto.commandWriteUuid,
                            configuredNotifyUuid = proto.telemetryNotifyUuid,
                            configuredAuthUuid = proto.authCharacteristicUuid,
                            onSelectWriteTarget = { svc, ch -> selectedTargetChar = svc to ch },
                            onRead = onReadCharacteristic,
                            onToggleNotify = onToggleNotify,
                            onAssignRole = onAssignCharacteristicRole,
                        )
                    }
                }

                HorizontalDivider(color = CardBorder)

                // Custom Hex Sender
                Text(
                    text = stringResource(R.string.gatt_send_custom_hex),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
                if (selectedTargetChar != null) {
                    Text(
                        text = "Đặc tính đích: ${selectedTargetChar!!.second}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customHexInput,
                        onValueChange = { customHexInput = it.uppercase(Locale.ROOT) },
                        singleLine = true,
                        placeholder = { Text("A5 01 03 01") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_hex_input"),
                    )
                    Button(
                        onClick = {
                            onSendCustomHex(
                                customHexInput,
                                selectedTargetChar?.first,
                                selectedTargetChar?.second,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("send_custom_hex_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.action_send),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Packet Log Console
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.gatt_packet_log),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            if (uiState.packetLogs.isNotEmpty()) {
                TextButton(
                    onClick = onClearLogs,
                    modifier = Modifier.testTag("clear_ble_logs_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_clear_log), color = TextSecondary)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.packetLogs.isEmpty()) {
                Text(
                    text = "Chưa có gói tin BLE nào trong phiên này.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.packetLogs.take(15).forEach { log ->
                        PacketLogRow(log)
                    }
                }
            }
        }

        // Section 4: Trip History
        Text(
            text = stringResource(R.string.section_trip_history),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.trips.isEmpty()) {
                Text(
                    text = stringResource(R.string.trip_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    uiState.trips.take(10).forEach { trip ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = String.format(
                                        Locale.forLanguageTag("vi-VN"),
                                        "%.1f km",
                                        trip.distanceKm,
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "${trip.startTimeLabel} · ${trip.durationMinutes} phút",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Text(
                                text = "Tối đa ${trip.maxSpeedKmh.toInt()} km/h · -${trip.batteryDeltaPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun TelemetryMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = TextPrimary,
            )
        }
    }
}

@Composable
private fun ExtendedControlChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) DeepTealContainer else SurfaceCard,
        border = BorderStroke(1.dp, if (active) ElectricCyan else CardBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ElectricCyan else TextPrimary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) ElectricCyan else TextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GattServiceCard(
    service: GattServiceInfo,
    selectedTarget: Pair<String, String>?,
    configuredWriteUuid: String,
    configuredNotifyUuid: String,
    configuredAuthUuid: String,
    onSelectWriteTarget: (String, String) -> Unit,
    onRead: (String, String) -> Unit,
    onToggleNotify: (String, String, Boolean) -> Unit,
    onAssignRole: (String, String, String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${service.displayName} (${service.characteristics.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                        )
                        Text(
                            text = service.uuid,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    service.characteristics.forEach { ch ->
                        val isTarget = selectedTarget?.second == ch.uuid
                        val isConfiguredWrite = ch.uuid.equals(configuredWriteUuid, ignoreCase = true)
                        val isConfiguredNotify = ch.uuid.equals(configuredNotifyUuid, ignoreCase = true)
                        val isConfiguredAuth = configuredAuthUuid.isNotBlank() &&
                            ch.uuid.equals(configuredAuthUuid, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfacePill,
                            border = if (isTarget || isConfiguredWrite || isConfiguredNotify || isConfiguredAuth) {
                                BorderStroke(1.dp, ElectricCyan)
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = ch.uuid,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                                Text(
                                    text = ch.properties.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                if (ch.lastValueHex != null) {
                                    Text(
                                        text = "HEX: ${ch.lastValueHex}" +
                                            (ch.lastValueUtf8?.let { "  (\"$it\")" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSignal,
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (ch.canRead) {
                                        OutlinedButton(
                                            onClick = { onRead(service.uuid, ch.uuid) },
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text("Đọc", color = TextPrimary)
                                        }
                                    }
                                    if (ch.canWrite) {
                                        OutlinedButton(
                                            onClick = { onSelectWriteTarget(service.uuid, ch.uuid) },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isTarget) ElectricCyan else CardBorder,
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                if (isTarget) "Đang chọn ghi" else "Chọn ghi",
                                                color = if (isTarget) ElectricCyan else TextPrimary,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onAssignRole(service.uuid, ch.uuid, "WRITE") },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isConfiguredWrite) EmeraldSignal else CardBorder,
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                if (isConfiguredWrite) "Write ✓" else "Đặt Write",
                                                color = if (isConfiguredWrite) EmeraldSignal else TextPrimary,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onAssignRole(service.uuid, ch.uuid, "AUTH") },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isConfiguredAuth) AmberSignal else CardBorder,
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                if (isConfiguredAuth) "Auth ✓" else "Đặt Auth",
                                                color = if (isConfiguredAuth) AmberSignal else TextPrimary,
                                            )
                                        }
                                    }
                                    if (ch.canNotify) {
                                        OutlinedButton(
                                            onClick = { onAssignRole(service.uuid, ch.uuid, "NOTIFY") },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isConfiguredNotify) EmeraldSignal else CardBorder,
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                if (isConfiguredNotify) "Notify ✓" else "Đặt Notify",
                                                color = if (isConfiguredNotify) EmeraldSignal else TextPrimary,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleNotify(service.uuid, ch.uuid, !ch.isNotifying) },
                                        ) {
                                            Icon(
                                                imageVector = if (ch.isNotifying) {
                                                    Icons.Rounded.NotificationsActive
                                                } else {
                                                    Icons.Rounded.NotificationsNone
                                                },
                                                contentDescription = "Bật/tắt thông báo GATT",
                                                tint = if (ch.isNotifying) ElectricCyan else TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PacketLogRow(log: BlePacketLog) {
    val badgeColor = when (log.direction) {
        PacketDirection.TX -> ElectricCyan
        PacketDirection.RX -> EmeraldSignal
        PacketDirection.SYS -> AmberSignal
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = log.direction.name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = badgeColor,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = log.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = log.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            if (log.hexData.isNotBlank()) {
                Text(
                    text = log.hexData,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
        }
    }
}
