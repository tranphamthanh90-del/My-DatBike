package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BikeCommand
import com.example.model.QuickActionType
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfacePill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackBackground
import com.example.viewmodel.DatBikeUiState
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: DatBikeUiState,
    onCommand: (BikeCommand) -> Unit,
    onQuickActionClick: (QuickActionType) -> Unit,
    onEditQuickModesClick: () -> Unit,
    onConnectOrDisconnectClick: () -> Unit,
    onToggleAutoUnlock: () -> Unit,
    onOpenMyBike: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenNavigation: () -> Unit,
    onAdvanceNavigation: () -> Unit,
    onStopNavigation: () -> Unit,
    onOpenAlerts: () -> Unit,
    onDismissAlert: (Long) -> Unit,
    onOpenNfcAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val telemetry = uiState.telemetry
    val batteryFraction by animateFloatAsState(
        targetValue = ((telemetry.batteryPercent ?: 0) / 100f).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "battery_progress",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Hero Vehicle Section (Scooter image + live battery/charge telemetry)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left: Scooter visual + speed, current, ODO
            Column(
                modifier = Modifier.weight(1.06f),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_scooter_quantum_1798457217492)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.img_scooter_quantum_1798457217492,
                            contentDescription = stringResource(R.string.cd_scooter_image),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Warm terracotta edge fade blending scooter into the cockpit canvas
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            ObsidianBackground.copy(alpha = 0.25f),
                                            ObsidianBackground.copy(alpha = 0.90f),
                                        ),
                                    ),
                                ),
                        )
                        // Speed overlay at bottom-left
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, bottom = 6.dp),
                        ) {
                        Text(
                            text = telemetry.speedKmh?.toInt()?.toString() ?: "0",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                            ),
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "km/h",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = telemetry.currentAmps?.let {
                            String.format(Locale.forLanguageTag("vi-VN"), "%.1f A", it)
                        } ?: "-- A",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = TextPrimary,
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.label_odo),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = telemetry.odoKm?.toString() ?: "----",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Right: Giant Battery % + Remaining Charge Time / Range + Cyan Progress Bar
            Column(
                modifier = Modifier
                    .weight(0.94f)
                    .padding(top = 4.dp),
            ) {
                Text(
                    text = telemetry.batteryPercent?.let { "$it%" } ?: "--%",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 44.sp,
                    ),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (telemetry.isCharging) {
                        stringResource(R.string.label_remaining_charge_time)
                    } else {
                        stringResource(R.string.label_estimated_range)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val primaryMetricText = when {
                    !uiState.isConnected -> stringResource(R.string.status_disconnected)
                    telemetry.isCharging && telemetry.remainingChargeMinutes != null -> {
                        val h = telemetry.remainingChargeMinutes / 60
                        val m = telemetry.remainingChargeMinutes % 60
                        if (h > 0) "$h giờ $m phút" else "$m phút"
                    }
                    telemetry.estimatedRangeKm != null -> "${telemetry.estimatedRangeKm} km"
                    else -> "Đang đọc BMS..."
                }
                Text(
                    text = primaryMetricText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    ),
                    color = if (uiState.isConnected) TextPrimary else TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(14.dp))
                // Sleek cyan battery bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(TrackBackground),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(batteryFraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ElectricCyan),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Status chips row + Turn / Headlight indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadgeChip(
                    icon = if (telemetry.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    text = if (telemetry.isLocked) {
                        stringResource(R.string.status_locked)
                    } else {
                        stringResource(R.string.status_unlocked)
                    },
                    highlighted = telemetry.isLocked,
                )
                StatusBadgeChip(
                    icon = Icons.Rounded.PowerSettingsNew,
                    text = if (telemetry.isPowerOn) {
                        stringResource(R.string.status_power_on)
                    } else {
                        stringResource(R.string.status_power_off)
                    },
                    highlighted = telemetry.isPowerOn,
                )
                val nfcVerified = uiState.nfcAuthenticatedUid != null
                Surface(
                    onClick = onOpenNfcAuth,
                    shape = RoundedCornerShape(10.dp),
                    color = SurfacePill,
                    border = BorderStroke(
                        1.dp,
                        if (nfcVerified) EmeraldSignal.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier.testTag("home_nfc_auth_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Nfc,
                            contentDescription = "Xác thực thẻ NFC",
                            tint = if (nfcVerified) EmeraldSignal else ElectricCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (nfcVerified) "NFC ✓" else "NFC",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (nfcVerified) EmeraldSignal else ElectricCyan,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onCommand(BikeCommand.TOGGLE_LEFT_TURN) },
                    modifier = Modifier.testTag("indicator_left_turn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_left_turn),
                        tint = if (telemetry.leftTurnOn) AmberSignal else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = { onCommand(BikeCommand.TOGGLE_HEADLIGHT) },
                    modifier = Modifier.testTag("indicator_headlight"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Highlight,
                        contentDescription = stringResource(R.string.cd_headlight),
                        tint = if (telemetry.headlightOn) ElectricCyan else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = { onCommand(BikeCommand.TOGGLE_RIGHT_TURN) },
                    modifier = Modifier.testTag("indicator_right_turn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.cd_right_turn),
                        tint = if (telemetry.rightTurnOn) AmberSignal else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Turn-by-Turn Navigation HUD Banner (when active)
        if (uiState.navigationState.isActive) {
            LiveNavigationHudBanner(
                navState = uiState.navigationState,
                onOpenSheet = onOpenNavigation,
                onNextStep = onAdvanceNavigation,
                onStop = onStopNavigation,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Latest Unread Alert Banner (when present)
        uiState.alerts.firstOrNull { it.unread }?.let { latestAlert ->
            LatestAlertBanner(
                alert = latestAlert,
                onOpenAlerts = onOpenAlerts,
                onDismiss = { onDismissAlert(latestAlert.id) },
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 2-Column Navigation & Alerts Sync Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                onClick = onOpenNavigation,
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (uiState.navigationState.isActive) ElectricCyan else CardBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 96.dp)
                    .testTag("card_nav_sync"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.nav_sync_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.navigationState.isActive) {
                            uiState.navigationState.currentStep?.let {
                                "${it.maneuver.labelVi} · ${it.roadName}"
                            } ?: stringResource(R.string.nav_sync_active)
                        } else {
                            stringResource(R.string.nav_sync_sub)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.navigationState.isActive) ElectricCyan else TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                onClick = onOpenAlerts,
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (uiState.unreadAlertsCount > 0) AmberSignal else CardBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 96.dp)
                    .testTag("card_alerts_sync"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (uiState.unreadAlertsCount > 0) AmberSignal else ElectricCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.alerts_center_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (uiState.alerts.isNotEmpty()) {
                            Text(
                                text = "${uiState.alerts.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (uiState.unreadAlertsCount > 0) AmberSignal else ElectricCyan,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.alerts.firstOrNull()?.title
                            ?: stringResource(R.string.alerts_center_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.unreadAlertsCount > 0) AmberSignal else TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2-Column Info Cards (Last Trip + BLE GATT Status)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val latestTrip = uiState.trips.firstOrNull()
            Surface(
                onClick = onOpenMyBike,
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 114.dp)
                    .testTag("card_last_trip"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.card_last_trip),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = latestTrip?.let {
                            String.format(Locale.forLanguageTag("vi-VN"), "%.1f km", it.distanceKm)
                        } ?: stringResource(R.string.card_last_trip_empty),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = latestTrip?.let {
                            "${it.startTimeLabel} · ${it.durationMinutes} phút"
                        } ?: stringResource(R.string.card_last_trip_empty_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                    )
                }
            }

            Surface(
                onClick = if (uiState.isConnected) onOpenMyBike else onOpenScanner,
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 114.dp)
                    .testTag("card_ble_status"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.isConnected) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothSearching,
                            contentDescription = null,
                            tint = if (uiState.isConnected) ElectricCyan else TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.card_ble_status),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.isConnected) {
                            stringResource(R.string.card_ble_connected_title)
                        } else {
                            stringResource(R.string.card_ble_ready_title)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.isConnected) {
                            stringResource(R.string.card_ble_connected_sub, uiState.discoveredServices.size)
                        } else {
                            stringResource(R.string.card_ble_ready_sub)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Horizontal Quick Mode Toggles Row (SmartKey, Tự tắt, Khoá xe, Shipper, Tự khoá, Sửa)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            uiState.settings.visibleQuickActions.forEach { action ->
                val isActive = when (action) {
                    QuickActionType.SMART_KEY -> uiState.settings.smartKeyEnabled
                    QuickActionType.AUTO_OFF -> uiState.settings.autoOffEnabled
                    QuickActionType.LOCK_BIKE -> telemetry.isLocked
                    QuickActionType.SHIPPER -> uiState.settings.shipperModeEnabled
                    QuickActionType.AUTO_LOCK -> uiState.settings.autoLockEnabled
                    QuickActionType.REVERSE_ASSIST -> telemetry.reverseAssistOn
                    QuickActionType.OPEN_TRUNK -> false
                }
                QuickModeTile(
                    icon = iconForQuickAction(action),
                    label = labelForQuickAction(action),
                    active = isActive,
                    isEditButton = false,
                    testTag = "quick_mode_${action.id}",
                    onClick = { onQuickActionClick(action) },
                )
            }

            QuickModeTile(
                icon = Icons.Rounded.Tune,
                label = stringResource(R.string.mode_edit),
                active = false,
                isEditButton = true,
                testTag = "quick_mode_edit",
                onClick = onEditQuickModesClick,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2x2 Primary Control Action Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryActionCard(
                icon = Icons.Rounded.PowerSettingsNew,
                iconTint = if (telemetry.isPowerOn) ElectricCyan else TextPrimary,
                title = if (telemetry.isPowerOn) {
                    stringResource(R.string.action_power_off)
                } else {
                    stringResource(R.string.action_power_on)
                },
                subtitle = when {
                    !uiState.isConnected -> stringResource(R.string.action_power_sub_disconnected)
                    telemetry.isPowerOn -> stringResource(R.string.action_power_sub_on)
                    else -> stringResource(R.string.action_power_sub_off)
                },
                highlighted = telemetry.isPowerOn,
                testTag = "action_power_card",
                onClick = {
                    onCommand(if (telemetry.isPowerOn) BikeCommand.POWER_OFF else BikeCommand.POWER_ON)
                },
                modifier = Modifier.weight(1f),
            )

            PrimaryActionCard(
                icon = Icons.Rounded.Sensors,
                iconTint = TextPrimary,
                title = stringResource(R.string.action_find_bike),
                subtitle = stringResource(R.string.action_find_bike_sub),
                highlighted = false,
                testTag = "action_find_bike_card",
                onClick = { onCommand(BikeCommand.FIND_BIKE) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryActionCard(
                icon = if (uiState.isConnected) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothSearching,
                iconTint = if (uiState.isConnected) CrimsonAlert else ElectricCyan,
                title = if (uiState.isConnected) {
                    stringResource(R.string.action_disconnect)
                } else {
                    stringResource(R.string.action_connect)
                },
                subtitle = if (uiState.isConnected) {
                    stringResource(R.string.action_disconnect_sub)
                } else {
                    stringResource(R.string.action_connect_sub)
                },
                highlighted = false,
                testTag = "action_bluetooth_card",
                onClick = onConnectOrDisconnectClick,
                modifier = Modifier.weight(1f),
            )

            PrimaryActionCard(
                icon = Icons.Rounded.PowerSettingsNew,
                iconTint = if (uiState.settings.autoUnlockOnApproach) ElectricCyan else TextPrimary,
                title = stringResource(R.string.action_auto_unlock),
                subtitle = if (uiState.settings.autoUnlockOnApproach) {
                    stringResource(R.string.action_auto_unlock_active, uiState.settings.smartKeyUnlockRssi)
                } else {
                    stringResource(R.string.action_auto_unlock_sub)
                },
                highlighted = uiState.settings.autoUnlockOnApproach,
                testTag = "action_auto_unlock_card",
                onClick = onToggleAutoUnlock,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "${stringResource(R.string.app_name)} · ${stringResource(R.string.author_credit)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_author_footer"),
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun StatusBadgeChip(
    icon: ImageVector,
    text: String,
    highlighted: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfacePill,
        border = if (highlighted) BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) ElectricCyan else TextPrimary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) ElectricCyan else TextPrimary,
            )
        }
    }
}

@Composable
private fun QuickModeTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    isEditButton: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) ElectricCyan else SurfaceCardElevated,
        label = "quick_tile_bg",
    )
    val iconColor by animateColorAsState(
        targetValue = when {
            active -> OnElectricCyan
            isEditButton -> ElectricCyan
            else -> TextPrimary
        },
        label = "quick_tile_icon",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(56.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = if (active) null else BorderStroke(1.dp, CardBorder),
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = if (active) ElectricCyan else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PrimaryActionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) ElectricCyan.copy(alpha = 0.7f) else CardBorder,
        label = "action_card_border",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .heightIn(min = 122.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Column {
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
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun iconForQuickAction(action: QuickActionType): ImageVector = when (action) {
    QuickActionType.SMART_KEY -> Icons.Rounded.Key
    QuickActionType.AUTO_OFF -> Icons.Rounded.AccessTime
    QuickActionType.LOCK_BIKE -> Icons.Rounded.Lock
    QuickActionType.SHIPPER -> Icons.Rounded.Inventory2
    QuickActionType.AUTO_LOCK -> Icons.Rounded.LockClock
    QuickActionType.REVERSE_ASSIST -> Icons.Rounded.UTurnLeft
    QuickActionType.OPEN_TRUNK -> Icons.Rounded.Luggage
}

@Composable
fun labelForQuickAction(action: QuickActionType): String = when (action) {
    QuickActionType.SMART_KEY -> stringResource(R.string.mode_smartkey)
    QuickActionType.AUTO_OFF -> stringResource(R.string.mode_auto_off)
    QuickActionType.LOCK_BIKE -> stringResource(R.string.mode_lock_bike)
    QuickActionType.SHIPPER -> stringResource(R.string.mode_shipper)
    QuickActionType.AUTO_LOCK -> stringResource(R.string.mode_auto_lock)
    QuickActionType.REVERSE_ASSIST -> stringResource(R.string.mode_reverse)
    QuickActionType.OPEN_TRUNK -> stringResource(R.string.mode_trunk)
}
