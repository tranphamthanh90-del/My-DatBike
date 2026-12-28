package com.example.nfc

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NfcA
import com.example.model.NfcTagScanResult
import java.nio.charset.Charset
import java.util.Locale

object DatBikeNfcHelper {

    fun isNfcSupported(context: Context): Boolean {
        return NfcAdapter.getDefaultAdapter(context) != null
    }

    fun isNfcEnabled(context: Context): Boolean {
        return NfcAdapter.getDefaultAdapter(context)?.isEnabled == true
    }

    fun enableReaderMode(
        activity: Activity,
        onTagScanned: (NfcTagScanResult) -> Unit,
    ): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return false
        if (!adapter.isEnabled) return false
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V or
            NfcAdapter.FLAG_READER_NFC_BARCODE

        return try {
            adapter.enableReaderMode(
                activity,
                { tag ->
                    val parsed = parseTag(tag)
                    activity.runOnUiThread {
                        onTagScanned(parsed)
                    }
                },
                flags,
                null,
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun disableReaderMode(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        try {
            adapter.disableReaderMode(activity)
        } catch (_: Exception) {
        }
    }

    fun parseTag(tag: Tag): NfcTagScanResult {
        val idBytes = tag.id ?: ByteArray(0)
        val uidSpaced = idBytes.joinToString(" ") { b ->
            String.format(Locale.ROOT, "%02X", b.toInt() and 0xFF)
        }
        val uidColon = idBytes.joinToString(":") { b ->
            String.format(Locale.ROOT, "%02X", b.toInt() and 0xFF)
        }

        val techNames = tag.techList
            ?.map { it.substringAfterLast('.') }
            ?.distinct()
            .orEmpty()
        val techSummary = if (techNames.isNotEmpty()) {
            techNames.joinToString(" · ")
        } else {
            "NFC Tag"
        }

        val atqaSak = try {
            val nfcA = NfcA.get(tag)
            if (nfcA != null) {
                val atqa = nfcA.atqa?.joinToString("") {
                    String.format(Locale.ROOT, "%02X", it.toInt() and 0xFF)
                }.orEmpty()
                val sak = String.format(Locale.ROOT, "%02X", nfcA.sak.toInt() and 0xFF)
                "ATQA: $atqa · SAK: $sak"
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }

        val ndefText = try {
            val ndef = Ndef.get(tag)
            val msg = ndef?.cachedNdefMessage
            msg?.records?.firstNotNullOfOrNull { record ->
                val payload = record.payload ?: return@firstNotNullOfOrNull null
                if (payload.isEmpty()) return@firstNotNullOfOrNull null
                val langLen = payload[0].toInt() and 0x3F
                val utf16 = (payload[0].toInt() and 0x80) != 0
                val charset = if (utf16) Charset.forName("UTF-16") else Charsets.UTF_8
                if (payload.size > 1 + langLen) {
                    String(payload, 1 + langLen, payload.size - 1 - langLen, charset)
                        .takeIf { s -> s.isNotBlank() && s.all { it.code >= 32 } }
                } else {
                    String(payload, Charsets.UTF_8)
                        .takeIf { s -> s.isNotBlank() && s.all { it.code >= 32 } }
                }
            }
        } catch (_: Exception) {
            null
        }

        return NfcTagScanResult(
            uidHex = uidColon.ifBlank { "UNKNOWN" },
            rawUidBytesHex = uidSpaced,
            techSummary = techSummary,
            atqaSak = atqaSak,
            ndefText = ndefText,
            scannedAtEpochMs = System.currentTimeMillis(),
        )
    }
}
