package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DangerZoneAction
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BottomBarSurface
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TerracottaGlowTop
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DatBikeUiState

@Composable
fun AdvancedDangerZoneScreen(
    uiState: DatBikeUiState,
    onBack: () -> Unit,
    onToggleWarrantySafeMode: (Boolean) -> Unit,
    onToggleSpeedLimitMode: (Boolean) -> Unit,
    onToggleEceMode: (Boolean) -> Unit,
    onRebootBike: () -> Unit,
    onShutdownBms: () -> Unit,
    onToggleKeepOtaCheck: (Boolean) -> Unit,
    onCheckFirmwareReadOnly: () -> Unit,
    onOpenBleProtocolConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val dangerZoneEnabled = !uiState.settings.warrantySafeMode
    var selectedDangerDialog by remember { mutableStateOf<DangerZoneAction?>(null) }
    var showEnableDangerZoneConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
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
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        // Header: < Nâng cao
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("advanced_back_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.advanced_back_cd),
                    tint = TextPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.advanced_screen_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
        }

        // Master Switch Card: Bật / Tắt Vùng nguy hiểm (Tắt mặc định để bảo vệ bảo hành)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (dangerZoneEnabled) {
                CrimsonAlert.copy(alpha = 0.12f)
            } else {
                EmeraldSignal.copy(alpha = 0.10f)
            },
            border = BorderStroke(
                1.dp,
                if (dangerZoneEnabled) CrimsonAlert.copy(alpha = 0.6f) else EmeraldSignal.copy(alpha = 0.5f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("danger_zone_master_card"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (dangerZoneEnabled) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = if (dangerZoneEnabled) CrimsonAlert else EmeraldSignal,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = if (dangerZoneEnabled) {
                            "Vùng nguy hiểm: Đang bật"
                        } else {
                            "Bật Vùng nguy hiểm"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (dangerZoneEnabled) {
                            "Đã mở khoá thao tác nâng cao · Tắt lại để bảo vệ bảo hành hãng."
                        } else {
                            "Đang tắt (An toàn bảo hành) · Chặn mọi lệnh ghi ECU/BMS/tốc độ."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = dangerZoneEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            showEnableDangerZoneConfirm = true
                        } else {
                            onToggleWarrantySafeMode(true)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TextPrimary,
                        checkedTrackColor = CrimsonAlert,
                        uncheckedBorderColor = EmeraldSignal,
                    ),
                    modifier = Modifier.testTag("danger_zone_master_switch"),
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Section Title: Vùng nguy hiểm
        Text(
            text = stringResource(R.string.danger_zone_header),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 5 Danger Zone Cards matching the exact screenshot
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DangerZoneRowCard(
                icon = Icons.Rounded.Speed,
                title = stringResource(R.string.danger_speed_limit_title),
                subtitle = stringResource(R.string.danger_speed_limit_sub),
                locked = !dangerZoneEnabled,
                statusText = if (dangerZoneEnabled) {
                    if (uiState.settings.speedLimitModeEnabled) "Đang bật" else "Đang tắt"
                } else {
                    null
                },
                statusActive = uiState.settings.speedLimitModeEnabled,
                readOnlySafe = false,
                testTag = "danger_row_speed_limit",
                onClick = { selectedDangerDialog = DangerZoneAction.SPEED_LIMIT_MODE },
            )
            DangerZoneRowCard(
                icon = Icons.Rounded.Speed,
                title = stringResource(R.string.danger_ece_title),
                subtitle = stringResource(R.string.danger_ece_sub),
                locked = !dangerZoneEnabled,
                statusText = if (dangerZoneEnabled) {
                    if (uiState.settings.eceModeEnabled) "Đang bật" else "Đang tắt"
                } else {
                    null
                },
                statusActive = uiState.settings.eceModeEnabled,
                readOnlySafe = false,
                testTag = "danger_row_ece",
                onClick = { selectedDangerDialog = DangerZoneAction.ECE_MODE },
            )
            DangerZoneRowCard(
                icon = Icons.Rounded.Autorenew,
                title = stringResource(R.string.danger_reboot_title),
                subtitle = stringResource(R.string.danger_reboot_sub),
                locked = !dangerZoneEnabled,
                statusText = if (dangerZoneEnabled) "Sẵn sàng" else null,
                statusActive = false,
                readOnlySafe = false,
                testTag = "danger_row_reboot",
                onClick = { selectedDangerDialog = DangerZoneAction.REBOOT_BIKE },
            )
            DangerZoneRowCard(
                icon = Icons.Rounded.PowerSettingsNew,
                title = stringResource(R.string.danger_bms_title),
                subtitle = stringResource(R.string.danger_bms_sub),
                locked = !dangerZoneEnabled,
                statusText = if (dangerZoneEnabled) "Sẵn sàng" else null,
                statusActive = false,
                readOnlySafe = false,
                testTag = "danger_row_bms",
                onClick = { selectedDangerDialog = DangerZoneAction.SHUTDOWN_BMS },
            )
            DangerZoneRowCard(
                icon = Icons.Rounded.Settings,
                title = stringResource(R.string.danger_firmware_title),
                subtitle = stringResource(R.string.danger_firmware_sub),
                locked = false,
                statusText = if (uiState.settings.keepOtaCheckEnabled) "OTA: Giữ" else "OTA: Tắt",
                statusActive = uiState.settings.keepOtaCheckEnabled,
                readOnlySafe = true,
                testTag = "danger_row_firmware",
                onClick = { selectedDangerDialog = DangerZoneAction.VEHICLE_FIRMWARE },
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Safe BLE GATT Technical Configuration Section
        Text(
            text = "Thao tác kỹ thuật BLE",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            onClick = onOpenBleProtocolConfig,
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 74.dp)
                .testTag("advanced_open_ble_config_card"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.advanced_ble_config_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.advanced_ble_config_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Confirmation dialog before enabling Danger Zone
    if (showEnableDangerZoneConfirm) {
        AlertDialog(
            onDismissRequest = { showEnableDangerZoneConfirm = false },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = CrimsonAlert,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Bật Vùng nguy hiểm?",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            },
            text = {
                Text(
                    "Các tuỳ chọn trong Vùng nguy hiểm (giới hạn tốc độ, chế độ ECE, khởi động lại xe, tắt BMS) gửi lệnh trực tiếp xuống bộ điều khiển xe và có thể ảnh hưởng tới chế độ bảo hành của hãng. Bạn có chắc muốn bật?",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEnableDangerZoneConfirm = false
                        onToggleWarrantySafeMode(false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAlert,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier.testTag("confirm_enable_danger_zone_btn"),
                ) {
                    Text("Bật Vùng nguy hiểm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEnableDangerZoneConfirm = false }) {
                    Text("Giữ tắt (An toàn)", color = EmeraldSignal)
                }
            },
        )
    }

    // Individual action dialogs
    selectedDangerDialog?.let { action ->
        DangerZoneActionDialog(
            action = action,
            dangerZoneEnabled = dangerZoneEnabled,
            uiState = uiState,
            onRequestEnableDangerZone = {
                selectedDangerDialog = null
                showEnableDangerZoneConfirm = true
            },
            onToggleSpeedLimitMode = onToggleSpeedLimitMode,
            onToggleEceMode = onToggleEceMode,
            onRebootBike = onRebootBike,
            onShutdownBms = onShutdownBms,
            onToggleKeepOtaCheck = onToggleKeepOtaCheck,
            onCheckFirmwareReadOnly = onCheckFirmwareReadOnly,
            onDismiss = { selectedDangerDialog = null },
        )
    }
}

@Composable
private fun DangerZoneRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    locked: Boolean,
    statusText: String?,
    statusActive: Boolean,
    readOnlySafe: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .alpha(if (locked) 0.72f else 1f)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (locked) TextSecondary else ElectricCyan,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (locked) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = EmeraldSignal,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.warranty_badge_locked),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSignal,
                        )
                    }
                } else if (readOnlySafe) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Chỉ đọc · Không can thiệp flash firmware",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                }
            }
            if (statusText != null) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (statusActive) ElectricCyan else TextSecondary,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DangerZoneActionDialog(
    action: DangerZoneAction,
    dangerZoneEnabled: Boolean,
    uiState: DatBikeUiState,
    onRequestEnableDangerZone: () -> Unit,
    onToggleSpeedLimitMode: (Boolean) -> Unit,
    onToggleEceMode: (Boolean) -> Unit,
    onRebootBike: () -> Unit,
    onShutdownBms: () -> Unit,
    onToggleKeepOtaCheck: (Boolean) -> Unit,
    onCheckFirmwareReadOnly: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Firmware xe is always accessible safely (Read-Only + OTA check preference)
    if (action == DangerZoneAction.VEHICLE_FIRMWARE) {
        val fwText = uiState.telemetry.firmwareVersion ?: "Chưa đọc được (kết nối BLE để kiểm tra)"
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.danger_firmware_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardElevated,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Phiên bản Firmware hiện tại",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = fwText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ElectricCyan,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Giữ kiểm tra OTA chính hãng",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "Chỉ đọc phiên bản 0x2A26, không can thiệp nạp firmware.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = uiState.settings.keepOtaCheckEnabled,
                            onCheckedChange = onToggleKeepOtaCheck,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnElectricCyan,
                                checkedTrackColor = ElectricCyan,
                            ),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCheckFirmwareReadOnly()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnElectricCyan,
                    ),
                ) {
                    Text("Đọc phiên bản BLE")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close), color = TextSecondary)
                }
            },
        )
        return
    }

    // If Danger Zone is OFF (Warranty Safe Mode ON), block and explain cleanly
    if (!dangerZoneEnabled) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldSignal,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Đang khoá bảo vệ bảo hành",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            },
            text = {
                Text(
                    "Vùng nguy hiểm đang tắt để đảm bảo không gửi lệnh làm ảnh hưởng chế độ bảo hành của hãng. Bật công tắc \"Bật Vùng nguy hiểm\" phía trên nếu bạn vẫn muốn thao tác.",
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSignal,
                        contentColor = OnElectricCyan,
                    ),
                ) {
                    Text("Giữ an toàn")
                }
            },
            dismissButton = {
                TextButton(onClick = onRequestEnableDangerZone) {
                    Text("Mở khoá...", color = AmberSignal)
                }
            },
        )
        return
    }

    // Danger Zone is UNLOCKED -> show real interactive control with confirmation
    when (action) {
        DangerZoneAction.SPEED_LIMIT_MODE -> {
            val nextEnabled = !uiState.settings.speedLimitModeEnabled
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = SurfaceCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = stringResource(R.string.danger_speed_limit_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                text = {
                    Text(
                        if (nextEnabled) {
                            "Xác nhận BẬT chế độ giới hạn tốc độ? Lưu ý: thao tác này gửi lệnh tới ECU và có thể ảnh hưởng bảo hành hãng."
                        } else {
                            "Xác nhận TẮT chế độ giới hạn tốc độ và trở về cấu hình mặc định?"
                        },
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onToggleSpeedLimitMode(nextEnabled)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (nextEnabled) AmberSignal else ElectricCyan,
                            contentColor = OnElectricCyan,
                        ),
                    ) {
                        Text(if (nextEnabled) "Bật chế độ" else "Tắt chế độ")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close), color = TextSecondary)
                    }
                },
            )
        }

        DangerZoneAction.ECE_MODE -> {
            val nextEnabled = !uiState.settings.eceModeEnabled
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = SurfaceCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = stringResource(R.string.danger_ece_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                text = {
                    Text(
                        if (nextEnabled) {
                            "Cảnh báo: Bật chế độ ECE có thể ảnh hưởng bảo hành hãng. Bạn xác nhận muốn gửi lệnh bật chế độ ECE lên xe?"
                        } else {
                            "Xác nhận tắt chế độ ECE trên xe?"
                        },
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onToggleEceMode(nextEnabled)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (nextEnabled) CrimsonAlert else ElectricCyan,
                            contentColor = if (nextEnabled) TextPrimary else OnElectricCyan,
                        ),
                    ) {
                        Text(if (nextEnabled) "Xác nhận bật ECE" else "Tắt chế độ ECE")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close), color = TextSecondary)
                    }
                },
            )
        }

        DangerZoneAction.REBOOT_BIKE -> {
            val isMoving = (uiState.telemetry.speedKmh ?: 0f) > 0.5f
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = SurfaceCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = stringResource(R.string.danger_reboot_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                text = {
                    Text(
                        if (isMoving) {
                            "Xe đang di chuyển (${uiState.telemetry.speedKmh?.toInt()} km/h). Vui lòng dừng hẳn xe (0 km/h) trước khi khởi động lại."
                        } else {
                            "Thao tác nguy hiểm: Xe sẽ ngắt nguồn tạm thời và khởi động lại bộ điều khiển. Đảm bảo xe đang dừng hẳn ở vị trí an toàn."
                        },
                    )
                },
                confirmButton = {
                    Button(
                        enabled = !isMoving,
                        onClick = {
                            onRebootBike()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAlert,
                            contentColor = TextPrimary,
                        ),
                    ) {
                        Text("Khởi động lại ngay")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close), color = TextSecondary)
                    }
                },
            )
        }

        DangerZoneAction.SHUTDOWN_BMS -> {
            val isMoving = (uiState.telemetry.speedKmh ?: 0f) > 0.5f
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = SurfaceCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = stringResource(R.string.danger_bms_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                text = {
                    Text(
                        if (isMoving) {
                            "Không thể tắt BMS khi xe đang chạy! Vui lòng dừng hẳn xe về 0 km/h."
                        } else {
                            "Cảnh báo nghiêm trọng: Tắt BMS sẽ ngắt nguồn pin chính và có thể yêu cầu cắm sạc để đánh thức lại pin. Bạn chắc chắn muốn gửi lệnh tắt BMS?"
                        },
                    )
                },
                confirmButton = {
                    Button(
                        enabled = !isMoving,
                        onClick = {
                            onShutdownBms()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAlert,
                            contentColor = TextPrimary,
                        ),
                    ) {
                        Text("Xác nhận tắt BMS")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close), color = TextSecondary)
                    }
                },
            )
        }

        DangerZoneAction.VEHICLE_FIRMWARE -> Unit
    }
}
