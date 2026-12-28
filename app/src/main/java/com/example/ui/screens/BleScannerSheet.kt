package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TwoWheeler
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
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.ElectricCyan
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
    onForgetBike: (address: String) -> Unit,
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
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                        )
                    }
                }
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                Text(
                    text = device.name ?: stringResource(R.string.scanner_unnamed_device),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
