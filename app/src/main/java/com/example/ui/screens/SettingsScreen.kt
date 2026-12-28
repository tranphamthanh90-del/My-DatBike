package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DatBikeUiState
import com.example.viewmodel.SettingsSheetType

private data class SettingsRowModel(
    val sheet: SettingsSheetType,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val testTag: String,
    val badgeText: String? = null,
)

@Composable
fun SettingsScreen(
    uiState: DatBikeUiState,
    onOpenSheet: (SettingsSheetType) -> Unit,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val query = uiState.settingsSearchQuery.trim()
    val scrollState = rememberScrollState()

    val quickAccessItems = listOf(
        SettingsRowModel(
            sheet = SettingsSheetType.SMART_KEY,
            icon = Icons.Rounded.Key,
            title = stringResource(R.string.settings_smartkey_title),
            subtitle = stringResource(R.string.settings_smartkey_sub),
            testTag = "settings_row_smartkey",
            badgeText = if (uiState.settings.smartKeyEnabled) "Bật" else null,
        ),
        SettingsRowModel(
            sheet = SettingsSheetType.AUTO_LOCK,
            icon = Icons.Rounded.LockClock,
            title = stringResource(R.string.settings_autolock_title),
            subtitle = stringResource(R.string.settings_autolock_sub),
            testTag = "settings_row_autolock",
            badgeText = if (uiState.settings.autoLockEnabled) "Bật" else null,
        ),
    )

    val categoryItems = listOf(
        SettingsRowModel(
            sheet = SettingsSheetType.VEHICLE_CONTROL,
            icon = Icons.Rounded.TwoWheeler,
            title = stringResource(R.string.settings_vehicle_title),
            subtitle = stringResource(R.string.settings_vehicle_sub),
            testTag = "settings_row_vehicle",
        ),
        SettingsRowModel(
            sheet = SettingsSheetType.SECURITY,
            icon = Icons.Rounded.VerifiedUser,
            title = stringResource(R.string.settings_security_title),
            subtitle = stringResource(R.string.settings_security_sub),
            testTag = "settings_row_security",
        ),
        SettingsRowModel(
            sheet = SettingsSheetType.ALERTS,
            icon = Icons.Rounded.NotificationsNone,
            title = stringResource(R.string.settings_alerts_title),
            subtitle = stringResource(R.string.settings_alerts_sub),
            testTag = "settings_row_alerts",
        ),
        SettingsRowModel(
            sheet = SettingsSheetType.APP_PREFS,
            icon = Icons.Rounded.Settings,
            title = stringResource(R.string.settings_app_title),
            subtitle = stringResource(R.string.settings_app_sub),
            testTag = "settings_row_app",
        ),
        SettingsRowModel(
            sheet = SettingsSheetType.ADVANCED_BLE,
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.settings_advanced_title),
            subtitle = stringResource(R.string.settings_advanced_sub),
            testTag = "settings_row_advanced",
        ),
    )

    val filteredQuick = quickAccessItems.filter {
        query.isEmpty() ||
            it.title.contains(query, ignoreCase = true) ||
            it.subtitle.contains(query, ignoreCase = true)
    }
    val filteredCategories = categoryItems.filter {
        query.isEmpty() ||
            it.title.contains(query, ignoreCase = true) ||
            it.subtitle.contains(query, ignoreCase = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            if (filteredQuick.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_quick_access),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    filteredQuick.forEach { item ->
                        SettingsCategoryCard(
                            item = item,
                            onClick = { onOpenSheet(item.sheet) },
                        )
                    }
                }
            }

            if (filteredCategories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.settings_categories),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    filteredCategories.forEach { item ->
                        SettingsCategoryCard(
                            item = item,
                            onClick = { onOpenSheet(item.sheet) },
                        )
                    }
                }
            }

            if (filteredQuick.isEmpty() && filteredCategories.isEmpty()) {
                Spacer(modifier = Modifier.height(48.dp))
                Text(
                    text = "Không tìm thấy mục cài đặt phù hợp với \"$query\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Author & App Info Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_author_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = stringResource(R.string.author_credit),
                        tint = ElectricCyan,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.author_credit),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.app_edition_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Bottom Settings Search Bar matching Image 2
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCardElevated,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        ) {
            TextField(
                value = uiState.settingsSearchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.settings_search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.settings_search_hint),
                        tint = TextSecondary,
                    )
                },
                trailingIcon = if (uiState.settingsSearchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = TextSecondary,
                            )
                        }
                    }
                } else {
                    null
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = ElectricCyan,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_field"),
            )
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    item: SettingsRowModel,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 74.dp)
            .testTag(item.testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = ElectricCyan,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.badgeText != null) {
                Text(
                    text = item.badgeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ElectricCyan,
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
