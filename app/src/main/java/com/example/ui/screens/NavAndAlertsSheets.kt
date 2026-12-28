package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RoundaboutLeft
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveNavigationState
import com.example.model.AlertSeverity
import com.example.model.BikeAlertItem
import com.example.model.BikeAlertType
import com.example.model.NavManeuver
import com.example.notifications.DatBikeNotificationHelper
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
import com.example.ui.theme.SurfacePill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DatBikeUiState
import kotlin.math.roundToInt

fun maneuverIcon(maneuver: NavManeuver): ImageVector = when (maneuver) {
    NavManeuver.STRAIGHT -> Icons.Rounded.Straight
    NavManeuver.TURN_LEFT -> Icons.Rounded.TurnLeft
    NavManeuver.TURN_RIGHT -> Icons.Rounded.TurnRight
    NavManeuver.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    NavManeuver.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    NavManeuver.ROUNDABOUT -> Icons.Rounded.RoundaboutLeft
    NavManeuver.U_TURN -> Icons.Rounded.UTurnLeft
    NavManeuver.ARRIVED -> Icons.Rounded.Flag
}

@Composable
fun LiveNavigationHudBanner(
    navState: ActiveNavigationState,
    onOpenSheet: () -> Unit,
    onNextStep: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val step = navState.currentStep ?: return
    val distText = DatBikeNotificationHelper.formatDistanceMeters(step.distanceMeters)

    Surface(
        onClick = onOpenSheet,
        shape = RoundedCornerShape(18.dp),
        color = DeepTealContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_nav_hud_banner"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElectricCyan),
                ) {
                    Icon(
                        imageVector = maneuverIcon(step.maneuver),
                        contentDescription = step.maneuver.labelVi,
                        tint = OnElectricCyan,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = distText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ElectricCyan,
                        )
                        Text(
                            text = step.maneuver.labelVi,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = step.roadName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BluetoothConnected,
                            contentDescription = null,
                            tint = if (navState.syncedToBike) EmeraldSignal else AmberSignal,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (navState.syncedToBike) {
                                stringResource(R.string.nav_synced_badge)
                            } else {
                                stringResource(R.string.nav_phone_only_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (navState.syncedToBike) EmeraldSignal else AmberSignal,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onNextStep,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hud_nav_next_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.nav_next_step),
                        color = ElectricCyan,
                    )
                }
                OutlinedButton(
                    onClick = onStop,
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hud_nav_stop_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        tint = CrimsonAlert,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.nav_stop),
                        color = CrimsonAlert,
                    )
                }
            }
        }
    }
}

@Composable
fun LatestAlertBanner(
    alert: BikeAlertItem,
    onOpenAlerts: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when (alert.severity) {
        AlertSeverity.CRITICAL -> CrimsonAlert
        AlertSeverity.WARNING -> AmberSignal
        AlertSeverity.INFO -> ElectricCyan
    }

    Surface(
        onClick = onOpenAlerts,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("latest_alert_banner"),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = alert.title,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NavigationSyncSheet(
    uiState: DatBikeUiState,
    onStartOrUpdate: (destination: String, maneuver: NavManeuver, distanceMeters: Int, roadName: String, append: Boolean) -> Unit,
    onNextStep: () -> Unit,
    onResyncNow: () -> Unit,
    onStopNavigation: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var destination by remember {
        mutableStateOf(
            uiState.sharedDestinationDraft.ifBlank {
                uiState.navigationState.destinationName
            },
        )
    }
    var roadName by remember {
        mutableStateOf(uiState.navigationState.currentStep?.roadName ?: "")
    }
    var selectedManeuver by remember {
        mutableStateOf(uiState.navigationState.currentStep?.maneuver ?: NavManeuver.TURN_RIGHT)
    }
    var distanceSlider by remember {
        mutableFloatStateOf((uiState.navigationState.currentStep?.distanceMeters ?: 250).toFloat())
    }

    LaunchedEffect(uiState.sharedDestinationDraft) {
        if (uiState.sharedDestinationDraft.isNotBlank()) {
            destination = uiState.sharedDestinationDraft
        }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_sync_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Text(
                        text = "Phát thông báo chỉ đường trên điện thoại và gửi gói tin BLE HUD lên màn hình xe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (!uiState.hasNotificationPermission) {
                NotificationPermissionCard(onRequest = onRequestNotificationPermission)
            }

            if (uiState.navigationState.isActive) {
                LiveNavigationHudBanner(
                    navState = uiState.navigationState,
                    onOpenSheet = {},
                    onNextStep = onNextStep,
                    onStop = onStopNavigation,
                )
                if (uiState.navigationState.lastSyncedHex != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfacePill,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gói tin BLE HUD (${uiState.navigationState.lastSyncTime ?: "--"})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = uiState.navigationState.lastSyncedHex,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                            }
                            IconButton(onClick = onResyncNow) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Đồng bộ lại lên xe",
                                    tint = ElectricCyan,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                label = { Text("Điểm đến (hoặc chia sẻ từ Google Maps)") },
                placeholder = { Text("VD: Hồ Hoàn Kiếm, Quận 1...") },
                singleLine = true,
                colors = navFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nav_destination_input"),
            )

            OutlinedTextField(
                value = roadName,
                onValueChange = { roadName = it },
                label = { Text("Tên đường / chặng rẽ tiếp theo") },
                placeholder = { Text("VD: Đ. Nguyễn Thị Minh Khai") },
                singleLine = true,
                colors = navFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nav_road_input"),
            )

            Text(
                text = "Hướng chỉ đường hiển thị lên xe",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NavManeuver.entries.forEach { maneuver ->
                    val selected = selectedManeuver == maneuver
                    FilterChip(
                        selected = selected,
                        onClick = { selectedManeuver = maneuver },
                        leadingIcon = {
                            Icon(
                                imageVector = maneuverIcon(maneuver),
                                contentDescription = null,
                                tint = if (selected) ElectricCyan else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(maneuver.labelVi) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepTealContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            // Distance Slider
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Khoảng cách tới điểm rẽ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = DatBikeNotificationHelper.formatDistanceMeters(distanceSlider.roundToInt()),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                        color = ElectricCyan,
                    )
                }
                Slider(
                    value = distanceSlider,
                    onValueChange = { distanceSlider = (it / 50f).roundToInt() * 50f },
                    valueRange = 50f..2000f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onStartOrUpdate(
                            destination,
                            selectedManeuver,
                            distanceSlider.roundToInt(),
                            roadName,
                            false,
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OnElectricCyan,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("nav_push_sync_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.nav_push_to_bike))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (uiState.navigationState.isActive) {
                    OutlinedButton(
                        onClick = {
                            onStartOrUpdate(
                                destination,
                                selectedManeuver,
                                distanceSlider.roundToInt(),
                                roadName,
                                true,
                            )
                        },
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text("+ Thêm chặng", color = TextPrimary)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val query = Uri.encode(destination.ifBlank { roadName.ifBlank { "Dat Bike" } })
                        val navUri = Uri.parse("google.navigation:q=$query&mode=d")
                        val intent = Intent(Intent.ACTION_VIEW, navUri)
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            val webIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.google.com/maps/search/?api=1&query=$query"),
                            )
                            try {
                                context.startActivity(webIntent)
                            } catch (_: Exception) {
                            }
                        }
                    },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_google_maps_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.nav_open_maps), color = ElectricCyan)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlertsCenterSheet(
    uiState: DatBikeUiState,
    onTriggerAlert: (BikeAlertType, String, String, AlertSeverity, Int) -> Unit,
    onDismissAlert: (Long) -> Unit,
    onClearAll: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.alerts_center_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Text(
                        text = "Tự động cảnh báo từ BMS/tốc độ hoặc gửi cảnh báo lộ trình trực tiếp lên xe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (uiState.alerts.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Xoá hết", color = TextSecondary)
                    }
                }
            }

            if (!uiState.hasNotificationPermission) {
                NotificationPermissionCard(onRequest = onRequestNotificationPermission)
            }

            Text(
                text = "Gửi cảnh báo nhanh lên điện thoại & xe",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickAlertActionChip(
                    icon = Icons.Rounded.Speed,
                    label = "Cảnh báo tốc độ",
                    tint = AmberSignal,
                    testTag = "quick_alert_speed",
                    onClick = {
                        onTriggerAlert(
                            BikeAlertType.SPEED_LIMIT,
                            "Cảnh báo tốc độ ${uiState.settings.speedAlertLimitKmh} km/h",
                            "Giữ tốc độ an toàn trong khu vực giới hạn.",
                            AlertSeverity.WARNING,
                            uiState.settings.speedAlertLimitKmh,
                        )
                    },
                )
                QuickAlertActionChip(
                    icon = Icons.Rounded.WarningAmber,
                    label = "Chướng ngại vật",
                    tint = CrimsonAlert,
                    testTag = "quick_alert_hazard",
                    onClick = {
                        onTriggerAlert(
                            BikeAlertType.HAZARD_AHEAD,
                            "Chướng ngại vật phía trước",
                            "Giảm ga và chú ý quan sát làn đường.",
                            AlertSeverity.CRITICAL,
                            1,
                        )
                    },
                )
                QuickAlertActionChip(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Trời mưa / trơn",
                    tint = ElectricCyan,
                    testTag = "quick_alert_rain",
                    onClick = {
                        onTriggerAlert(
                            BikeAlertType.RAIN_SLIPPERY,
                            "Trời mưa, mặt đường trơn",
                            "Hạn chế phanh gấp và tăng khoảng cách an toàn.",
                            AlertSeverity.INFO,
                            1,
                        )
                    },
                )
                QuickAlertActionChip(
                    icon = Icons.Rounded.BatteryAlert,
                    label = "Nhắc sạc pin",
                    tint = AmberSignal,
                    testTag = "quick_alert_battery",
                    onClick = {
                        val pct = uiState.telemetry.batteryPercent ?: uiState.settings.lowBatteryAlertPercent
                        onTriggerAlert(
                            BikeAlertType.CHARGE_REMINDER,
                            "Nhắc kiểm tra sạc pin ($pct%)",
                            "Đảm bảo đủ pin cho chặng đường tiếp theo.",
                            AlertSeverity.WARNING,
                            pct,
                        )
                    },
                )
                QuickAlertActionChip(
                    icon = Icons.Rounded.Security,
                    label = "Cảnh báo chống trộm",
                    tint = CrimsonAlert,
                    testTag = "quick_alert_theft",
                    onClick = {
                        onTriggerAlert(
                            BikeAlertType.ANTI_THEFT_DISCONNECT,
                            "Cảnh báo an ninh xe",
                            "Kích hoạt báo động và kiểm tra trạng thái khoá xe.",
                            AlertSeverity.CRITICAL,
                            1,
                        )
                    },
                )
            }

            HorizontalDivider(color = CardBorder)

            Text(
                text = "Nhật ký cảnh báo (${uiState.alerts.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )

            if (uiState.alerts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCardElevated,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.alerts_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.alerts.forEach { alert ->
                        AlertHistoryCard(
                            alert = alert,
                            onDismiss = { onDismissAlert(alert.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard(
    onRequest: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AmberSignal,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notif_permission_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.notif_permission_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Button(
                onClick = onRequest,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("request_notif_permission_btn"),
            ) {
                Text(stringResource(R.string.action_grant_permission))
            }
        }
    }
}

@Composable
private fun QuickAlertActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
            )
        }
    }
}

@Composable
private fun AlertHistoryCard(
    alert: BikeAlertItem,
    onDismiss: () -> Unit,
) {
    val severityColor = when (alert.severity) {
        AlertSeverity.CRITICAL -> CrimsonAlert
        AlertSeverity.WARNING -> AmberSignal
        AlertSeverity.INFO -> ElectricCyan
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, severityColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(severityColor),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = alert.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (alert.syncedToBike) "Đã đồng bộ lên xe" else "Thông báo trên điện thoại",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (alert.syncedToBike) EmeraldSignal else AmberSignal,
                    )
                    if (!alert.hexPayload.isNullOrBlank()) {
                        Text(
                            text = alert.hexPayload.take(18),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun navFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = CardBorder,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ElectricCyan,
)
