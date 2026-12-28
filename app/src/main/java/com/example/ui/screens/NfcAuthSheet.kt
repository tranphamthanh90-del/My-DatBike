package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.NfcTagScanResult
import com.example.model.SavedNfcCard
import com.example.nfc.DatBikeNfcHelper
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CrimsonAlert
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
fun NfcAuthSheet(
    uiState: DatBikeUiState,
    onTagScanned: (NfcTagScanResult) -> Unit,
    onRegisterCard: (label: String) -> Unit,
    onSendCardToBike: (SavedNfcCard) -> Unit,
    onRemoveCard: (uidHex: String) -> Unit,
    onClearSessionAuth: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var cardLabelDraft by remember { mutableStateOf("Thẻ NFC Quantum S1") }

    // Activate foreground NFC Reader Mode while this sheet is open
    DisposableEffect(activity, uiState.isNfcSupported, uiState.isNfcEnabled) {
        if (activity != null && uiState.isNfcSupported && uiState.isNfcEnabled) {
            DatBikeNfcHelper.enableReaderMode(activity, onTagScanned)
        }
        onDispose {
            if (activity != null) {
                DatBikeNfcHelper.disableReaderMode(activity)
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "nfc_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(950),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nfc_scale",
    )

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Xác thực qua thẻ NFC",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Text(
                        text = "Quẹt thẻ NFC xe Dat Bike để xác thực & gửi UID lên xe",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (uiState.nfcAuthenticatedUid != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldSignal.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldSignal,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Đã xác thực",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSignal,
                            )
                        }
                    }
                }
            }

            // Pending Command Banner (when triggered by Power On / Unlock gate)
            uiState.pendingNfcCommand?.let { pendingCmd ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberSignal.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = AmberSignal,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Quẹt thẻ NFC đã đăng ký để thực hiện: ${pendingCmd.labelVi}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Live NFC Hardware Reader Zone
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCardElevated,
                border = BorderStroke(
                    1.dp,
                    when {
                        !uiState.isNfcSupported || !uiState.isNfcEnabled -> AmberSignal.copy(alpha = 0.5f)
                        uiState.nfcAuthenticatedUid != null -> EmeraldSignal.copy(alpha = 0.6f)
                        else -> ElectricCyan.copy(alpha = 0.6f)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nfc_reader_zone_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        !uiState.isNfcSupported -> {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AmberSignal,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Thiết bị không hỗ trợ phần cứng NFC",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Điện thoại của bạn không có chip đọc NFC, vui lòng dùng xác thực mã PIN hoặc ghép đôi BLE (Bond).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }

                        !uiState.isNfcEnabled -> {
                            Icon(
                                imageVector = Icons.Rounded.Nfc,
                                contentDescription = null,
                                tint = AmberSignal,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "NFC đang tắt trên điện thoại",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "Hãy bật NFC trong Cài đặt hệ thống để chạm thẻ Dat Bike vào mặt lưng điện thoại.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
                                    } catch (_: Exception) {
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = OnElectricCyan,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_nfc_settings_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mở cài đặt NFC")
                            }
                        }

                        else -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .scale(pulseScale)
                                    .background(ElectricCyan.copy(alpha = 0.16f), CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Contactless,
                                    contentDescription = "Đang chờ quẹt thẻ NFC",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                            Text(
                                text = "Đang bật đầu đọc NFC · Chạm thẻ vào lưng máy",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Áp thẻ NFC xe Dat Bike (ISO 14443-A / MIFARE / NDEF) vào vùng ăng-ten NFC phía sau điện thoại để đọc mã UID thực.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Last Scanned Physical NFC Tag Info + Save / Register Action
            uiState.lastScannedNfcTag?.let { scanned ->
                val alreadySaved = uiState.savedNfcCards.any {
                    it.uidHex.equals(scanned.uidHex, ignoreCase = true)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCardElevated,
                    border = BorderStroke(
                        1.dp,
                        if (alreadySaved) EmeraldSignal.copy(alpha = 0.6f) else ElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("last_scanned_nfc_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (alreadySaved) "Thẻ đã đăng ký ✓" else "Đã phát hiện thẻ NFC mới",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (alreadySaved) EmeraldSignal else ElectricCyan,
                            )
                            Text(
                                text = scanned.techSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "UID: ${scanned.uidHex}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = TextPrimary,
                        )
                        if (scanned.atqaSak.isNotBlank()) {
                            Text(
                                text = scanned.atqaSak,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = TextSecondary,
                            )
                        }
                        if (!scanned.ndefText.isNullOrBlank()) {
                            Text(
                                text = "NDEF: ${scanned.ndefText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSignal,
                            )
                        }
                        if (!alreadySaved) {
                            OutlinedTextField(
                                value = cardLabelDraft,
                                onValueChange = { cardLabelDraft = it },
                                label = { Text("Đặt tên thẻ NFC") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = CardBorder,
                                    focusedLabelColor = ElectricCyan,
                                    unfocusedLabelColor = TextSecondary,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = ElectricCyan,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = { onRegisterCard(cardLabelDraft) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = OnElectricCyan,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("register_nfc_card_btn"),
                            ) {
                                Text("Lưu & Xác thực thẻ này")
                            }
                        }
                    }
                }
            }

            // NFC Security Toggles
            HorizontalDivider(color = CardBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Yêu cầu thẻ NFC khi Bật nguồn / Mở khoá",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                    )
                    Text(
                        text = "Chặn thao tác nhạy cảm cho tới khi quẹt đúng thẻ NFC của xe",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = uiState.settings.nfcAuthRequired,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(nfcAuthRequired = checked) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnElectricCyan,
                        checkedTrackColor = ElectricCyan,
                        uncheckedBorderColor = CardBorder,
                    ),
                    modifier = Modifier.testTag("switch_nfc_auth_required"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Tự động gửi UID thẻ NFC lên xe (BLE)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                    )
                    Text(
                        text = "Gửi mã UID thẻ sang đặc tính Auth/Write ngay khi quẹt thẻ thành công",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = uiState.settings.nfcAutoSyncUidToBike,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(nfcAutoSyncUidToBike = checked) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnElectricCyan,
                        checkedTrackColor = ElectricCyan,
                        uncheckedBorderColor = CardBorder,
                    ),
                    modifier = Modifier.testTag("switch_nfc_auto_sync"),
                )
            }

            // Saved NFC Cards List
            HorizontalDivider(color = CardBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Thẻ NFC đã đăng ký (${uiState.savedNfcCards.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                if (uiState.nfcAuthenticatedUid != null) {
                    TextButton(
                        onClick = onClearSessionAuth,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Khoá phiên NFC", color = AmberSignal)
                    }
                }
            }

            if (uiState.savedNfcCards.isEmpty()) {
                Text(
                    text = "Chưa có thẻ NFC nào được lưu. Chạm thẻ NFC xe Dat Bike vào mặt lưng điện thoại ở trên để đăng ký.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.savedNfcCards.forEach { card ->
                        val isActiveSession = uiState.nfcAuthenticatedUid.equals(card.uidHex, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isActiveSession) EmeraldSignal else CardBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_nfc_card_${card.uidHex}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = null,
                                    tint = if (isActiveSession) EmeraldSignal else ElectricCyan,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = card.uidHex,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                        color = ElectricCyan,
                                    )
                                    Text(
                                        text = card.techSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = { onSendCardToBike(card) },
                                    modifier = Modifier.testTag("send_nfc_uid_${card.uidHex}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Gửi UID thẻ lên xe qua BLE",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveCard(card.uidHex) },
                                    modifier = Modifier.testTag("delete_nfc_card_${card.uidHex}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Xoá thẻ NFC",
                                        tint = CrimsonAlert,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("close_nfc_sheet_btn"),
            ) {
                Text("Đóng", color = TextPrimary)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
