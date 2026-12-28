package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BleConnectionState
import com.example.model.SavedBikeProfile
import com.example.model.ScannedBleDevice
import com.example.ui.components.RssiSignalBars
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DatBikeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BleScannerSheet(
    uiState: DatBikeUiState,
    onDismiss: () -> Unit,
    onToggleScan: () -> Unit,
    onToggleShowAll: (Boolean) -> Unit,
    onConnectDevice: (address: String, name: String?) -> Unit,
    onBondDevice: (address: String) -> Unit,
    onForgetBike: (address: String) -> Unit,
    onOpenBleProtocolConfig: () -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isScanning = uiState.connectionState == BleConnectionState.SCANNING
    val filteredDevices = if (uiState.showAllBleDevices) {
        uiState.scannedDevices
    } else {
        uiState.scannedDevices.filter { it.isDatBikeCandidate || it.name != null }
    }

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
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scanner_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.scanner_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (isScanning) {
                    CircularProgressIndicator(
                        color = ElectricCyan,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!uiState.hasBlePermissions) {
                Button(
                    onClick = onRequestPermissions,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("scanner_request_permission_btn"),
                ) {
                    Text(stringResource(R.string.action_grant_permission))
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else if (!uiState.isBluetoothEnabled) {
                Button(
                    onClick = onEnableBluetooth,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("scanner_enable_bt_btn"),
                ) {
                    Text(stringResource(R.string.action_enable_bluetooth))
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = !uiState.showAllBleDevices,
                        onClick = { onToggleShowAll(false) },
                        label = { Text(stringResource(R.string.scanner_filter_datbike)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepTealContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_datbike_chip"),
                    )
                    FilterChip(
                        selected = uiState.showAllBleDevices,
                        onClick = { onToggleShowAll(true) },
                        label = { Text(stringResource(R.string.scanner_show_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepTealContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_all_ble_chip"),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onToggleScan,
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("scanner_toggle_btn"),
                    ) {
                        Icon(
                            imageVector = if (isScanning) Icons.Rounded.Stop else Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isScanning) {
                                stringResource(R.string.scanner_stop)
                            } else {
                                stringResource(R.string.scanner_rescan)
                            },
                            color = ElectricCyan,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    PairingDiagnosticsCard(onOpenProtocolConfig = onOpenBleProtocolConfig)
                }

                if (uiState.savedBikes.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.scanner_saved_bikes),
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(uiState.savedBikes, key = { "saved_${it.address}" }) { saved ->
                        SavedBikeRow(
                            profile = saved,
                            isConnected = uiState.isConnected &&
                                uiState.connectedAddress.equals(saved.address, ignoreCase = true),
                            onConnect = { onConnectDevice(saved.address, saved.displayName) },
                            onForget = { onForgetBike(saved.address) },
                        )
                    }
                }

                if (uiState.bondedDevices.isNotEmpty()) {
                    item {
                        Text(
                            text = "Thiết bị đã ghép đôi trên Android (Bonded)",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldSignal,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(uiState.bondedDevices, key = { "bonded_${it.address}" }) { bonded ->
                        BondedBleDeviceRow(
                            device = bonded,
                            isConnected = uiState.isConnected &&
                                uiState.connectedAddress.equals(bonded.address, ignoreCase = true),
                            onConnect = { onConnectDevice(bonded.address, bonded.name) },
                        )
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.scanner_nearby_devices),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                if (filteredDevices.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceCardElevated,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BluetoothSearching,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.scanner_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(filteredDevices, key = { "scan_${it.address}" }) { device ->
                        ScannedBleDeviceRow(
                            device = device,
                            onConnect = { onConnectDevice(device.address, device.name) },
                            onBond = { onBondDevice(device.address) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PairingDiagnosticsCard(
    onOpenProtocolConfig: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.45f)),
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
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = AmberSignal,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Lưu ý ghép đôi & xác thực xe Dat Bike",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = AmberSignal,
                )
            }
            Text(
                text = "• Tắt/ngắt kết nối app Dat Bike chính hãng hoặc DuBike trước (xe chỉ nhận 1 kết nối BLE cùng lúc).\n• Nếu xe yêu cầu mã hoá, bấm biểu tượng ghép đôi (Bond) hoặc chọn xe trong danh sách Bonded bên dưới.\n• Nếu firmware yêu cầu gói tin xác thực riêng, nhập Auth UUID & Hex trong Cấu hình BLE GATT.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            TextButton(
                onClick = onOpenProtocolConfig,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("scanner_open_protocol_config_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Cấu hình Auth UUID & Hex xác thực",
                    color = ElectricCyan,
                )
            }
        }
    }
}

@Composable
private fun BondedBleDeviceRow(
    device: ScannedBleDevice,
    isConnected: Boolean,
    onConnect: () -> Unit,
) {
    Surface(
        onClick = onConnect,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(
            1.dp,
            if (isConnected) ElectricCyan else EmeraldSignal.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bonded_ble_${device.address}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (device.isDatBikeCandidate) Icons.Rounded.TwoWheeler else Icons.Rounded.BluetoothConnected,
                contentDescription = null,
                tint = EmeraldSignal,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name ?: stringResource(R.string.scanner_unnamed_device),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = TextSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .background(EmeraldSignal.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (isConnected) "Đang kết nối" else "Đã ghép đôi",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldSignal,
                )
            }
        }
    }
}

@Composable
private fun SavedBikeRow(
    profile: SavedBikeProfile,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onForget: () -> Unit,
) {
    Surface(
        onClick = onConnect,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, if (isConnected) ElectricCyan else CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_bike_${profile.address}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.TwoWheeler,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${profile.modelName} · ${profile.address}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onForget,
                modifier = Modifier.testTag("forget_bike_${profile.address}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_forget_bike),
                    tint = CrimsonAlert,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ScannedBleDeviceRow(
    device: ScannedBleDevice,
    onConnect: () -> Unit,
    onBond: () -> Unit,
) {
    Surface(
        onClick = onConnect,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(
            1.dp,
            if (device.isDatBikeCandidate) ElectricCyan.copy(alpha = 0.6f) else CardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanned_ble_${device.address}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (device.isDatBikeCandidate) Icons.Rounded.TwoWheeler else Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = if (device.isDatBikeCandidate) ElectricCyan else TextSecondary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = device.name ?: stringResource(R.string.scanner_unnamed_device),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (device.isBonded) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Đã ghép đôi",
                            tint = EmeraldSignal,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = TextSecondary,
                )
            }
            if (!device.isBonded) {
                IconButton(
                    onClick = onBond,
                    modifier = Modifier.testTag("bond_ble_${device.address}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = "Ghép đôi Bluetooth (Bond)",
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                RssiSignalBars(
                    rssi = device.rssi,
                    modifier = Modifier.size(width = 18.dp, height = 14.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${device.rssi} dBm",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}
