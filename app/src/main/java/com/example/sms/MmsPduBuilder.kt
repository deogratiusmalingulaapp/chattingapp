package com.example.sms

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * Builds a standards-compliant OMA/WAP-209 binary MMS m-send-req PDU
 * so [android.telephony.SmsManager.sendMultimediaMessage] can transmit
 * text and media attachments over cellular carrier MMS gateways.
 */
object MmsPduBuilder {

    fun buildSendReqPduFile(
        context: Context,
        recipient: String,
        body: String,
        attachmentUri: Uri?,
        attachmentMimeType: String?
    ): Uri {
        val mmsDir = File(context.cacheDir, "mms").apply { mkdirs() }
        val pduFile = File(mmsDir, "send_req_${System.currentTimeMillis()}.pdu")
        val pduBytes = buildSendReqBytes(context, recipient, body, attachmentUri, attachmentMimeType)
        pduFile.writeBytes(pduBytes)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pduFile
        )
    }

    private fun buildSendReqBytes(
        context: Context,
        recipient: String,
        body: String,
        attachmentUri: Uri?,
        attachmentMimeType: String?
    ): ByteArray {
        val out = ByteArrayOutputStream()

        // X-Mms-Message-Type (0x8C) -> m-send-req (0x80)
        out.write(0x8C)
        out.write(0x80)

        // X-Mms-Transaction-ID (0x98) -> Null-terminated ASCII string
        out.write(0x98)
        out.write("lc${System.currentTimeMillis()}".toByteArray(StandardCharsets.US_ASCII))
        out.write(0x00)

        // X-Mms-MMS-Version (0x8D) -> 1.2 (0x92)
        out.write(0x8D)
        out.write(0x92)

        // From (0x89) -> Value-length 1, Insert-address-token (0x81)
        out.write(0x89)
        out.write(0x01)
        out.write(0x81)

        // To (0x97) -> Recipient phone number + /TYPE=PLMN
        out.write(0x97)
        val formattedRecipient = if (recipient.contains("/TYPE=")) recipient else "$recipient/TYPE=PLMN"
        out.write(formattedRecipient.toByteArray(StandardCharsets.UTF_8))
        out.write(0x00)

        // Content-Type (0x84) -> application/vnd.wap.multipart.mixed (0xA3 = 0x23 | 0x80)
        out.write(0x84)
        out.write(0xA3)

        // Multipart body: count of parts (uintvar)
        val parts = mutableListOf<Pair<String, ByteArray>>()
        if (body.isNotBlank()) {
            parts.add("text/plain; charset=utf-8" to body.toByteArray(StandardCharsets.UTF_8))
        }
        if (attachmentUri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(attachmentUri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                val mime = attachmentMimeType ?: "application/octet-stream"
                parts.add(mime to bytes)
            }
        }
        if (parts.isEmpty()) {
            parts.add("text/plain; charset=utf-8" to " ".toByteArray(StandardCharsets.UTF_8))
        }

        writeUintVar(out, parts.size)

        parts.forEachIndexed { index, (mime, data) ->
            val contentTypeBytes = mime.toByteArray(StandardCharsets.US_ASCII) + byteArrayOf(0x00)
            val headersBytes = contentTypeBytes
            writeUintVar(out, headersBytes.size)
            writeUintVar(out, data.size)
            out.write(headersBytes)
            out.write(data)
        }

        return out.toByteArray()
    }

    private fun writeUintVar(out: ByteArrayOutputStream, value: Int) {
        var v = value
        val bytes = mutableListOf<Int>()
        bytes.add(v and 0x7F)
        v = v ushr 7
        while (v > 0) {
            bytes.add((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        for (i in bytes.indices.reversed()) {
            out.write(bytes[i])
        }
    }
}
