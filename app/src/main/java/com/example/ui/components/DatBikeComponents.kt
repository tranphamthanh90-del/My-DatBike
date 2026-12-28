package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BleConnectionState
import com.example.model.MainTab
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BottomBarSurface
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OnElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackBackground

@Composable
fun DatBikeTopBar(
    bikeTitle: String,
    connectionState: BleConnectionState,
    rssi: Int?,
    onBikeSelectorClick: () -> Unit,
    onRssiClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotPulse = rememberInfiniteTransition(label = "ble_dot_pulse")
    val pulseAlpha by dotPulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val statusDotColor by animateColorAsState(
        targetValue = when (connectionState) {
            BleConnectionState.CONNECTED -> ElectricCyan
            BleConnectionState.CONNECTING,
            BleConnectionState.DISCOVERING,
            BleConnectionState.SCANNING,
            -> AmberSignal
            BleConnectionState.DISCONNECTED -> TextMuted
        },
        label = "status_dot_color",
    )

    val selectorCd = stringResource(R.string.cd_bike_selector)
    val rssiCd = stringResource(R.string.cd_rssi_signal)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBikeSelectorClick,
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .weight(1f, fill = false)
                .heightIn(min = 48.dp)
                .testTag("bike_selector_pill")
                .semantics { contentDescription = selectorCd },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(
                            if (connectionState == BleConnectionState.CONNECTING ||
                                connectionState == BleConnectionState.SCANNING ||
                                connectionState == BleConnectionState.DISCOVERING
                            ) {
                                pulseAlpha
                            } else {
                                1f
                            },
                        )
                        .clip(CircleShape)
                        .background(statusDotColor),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = bikeTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (connectionState == BleConnectionState.CONNECTED) ElectricCyan else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (connectionState == BleConnectionState.CONNECTED) ElectricCyan else TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            onClick = onRssiClick,
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("rssi_signal_pill")
                .semantics { contentDescription = rssiCd },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RssiSignalBars(
                    rssi = rssi,
                    modifier = Modifier.size(width = 20.dp, height = 16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = rssi?.let { "$it dBm" } ?: stringResource(R.string.rssi_placeholder),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
fun RssiSignalBars(
    rssi: Int?,
    modifier: Modifier = Modifier,
) {
    val activeBars = when {
        rssi == null -> 0
        rssi >= -62 -> 4
        rssi >= -74 -> 3
        rssi >= -85 -> 2
        else -> 1
    }
    val barColor = when {
        rssi == null -> TrackBackground
        rssi >= -65 -> EmeraldSignal
        rssi >= -82 -> AmberSignal
        else -> CrimsonAlert
    }

    Canvas(modifier = modifier) {
        val barCount = 4
        val gap = size.width * 0.12f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val heightFraction = (i + 1) / barCount.toFloat()
            val barHeight = size.height * (0.32f + 0.68f * heightFraction)
            val left = i * (barWidth + gap)
            val top = size.height - barHeight
            drawRoundRect(
                color = if (i < activeBars) barColor else TrackBackground,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun BluetoothStatusBanner(
    hasPermissions: Boolean,
    isBluetoothEnabled: Boolean,
    onRequestPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hasPermissions && isBluetoothEnabled) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardElevated,
        border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (!hasPermissions) Icons.Rounded.Security else Icons.Rounded.BluetoothDisabled,
                contentDescription = null,
                tint = AmberSignal,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = if (!hasPermissions) {
                    stringResource(R.string.permission_needed_banner)
                } else {
                    stringResource(R.string.bluetooth_off_banner)
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = if (!hasPermissions) onRequestPermission else onEnableBluetooth,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = OnElectricCyan,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(if (!hasPermissions) "grant_ble_permission_button" else "enable_bluetooth_button"),
            ) {
                Text(
                    text = if (!hasPermissions) {
                        stringResource(R.string.action_grant_permission)
                    } else {
                        stringResource(R.string.action_enable_bluetooth)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
fun DatBikeBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BottomBarSurface),
    ) {
        HorizontalDivider(color = CardBorder.copy(alpha = 0.65f), thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavTabItem(
                label = stringResource(R.string.nav_home),
                selected = selectedTab == MainTab.HOME,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_tab_home",
                onClick = { onSelectTab(MainTab.HOME) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = stringResource(R.string.nav_my_bike),
                selected = selectedTab == MainTab.MY_BIKE,
                selectedIcon = Icons.Filled.TwoWheeler,
                unselectedIcon = Icons.Outlined.TwoWheeler,
                testTag = "nav_tab_my_bike",
                onClick = { onSelectTab(MainTab.MY_BIKE) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = stringResource(R.string.nav_settings),
                selected = selectedTab == MainTab.SETTINGS,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_tab_settings",
                onClick = { onSelectTab(MainTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) DeepTealContainer else Color.Transparent,
        label = "nav_pill_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) ElectricCyan else TextSecondary,
        label = "nav_icon_tint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) ElectricCyan else TextSecondary,
        label = "nav_label_color",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(pillBg)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 8.dp, horizontal = 8.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
