package com.johnmanko.app.steamboat.sms

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.FileProvider
import com.johnmanko.app.steamboat.SteamboatApp
import com.johnmanko.app.steamboat.data.sms.MmsNotice
import com.johnmanko.app.steamboat.data.sms.MmsPdu
import com.johnmanko.app.steamboat.data.sms.mmsDownloadLocation
import java.io.File
import java.util.UUID

/** Asks the carrier to fetch a multimedia message, then stores the downloaded PDU. */
internal class MmsDownload(private val context: Context) {
    fun enqueue(notice: MmsNotice, existingMessageId: Long = -1L): Boolean {
        if (existingMessageId <= 0L && notice.transactionId.isNullOrBlank()) {
            Log.w(TAG, "MMS transaction id was empty")
        }
        val downloadUrl = mmsDownloadLocation(notice.location, notice.transactionId, appendTransactionId())
        Log.i(TAG, "MMS content location $downloadUrl")
        val location = Uri.parse(downloadUrl)
        if (location.scheme != "http" && location.scheme != "https") {
            Log.w(TAG, "MMS content location was not an http URL")
            return false
        }
        val dir = File(context.cacheDir, "mms").apply { mkdirs() }
        val file = File(dir, "in-${UUID.randomUUID()}.mms")
        file.writeBytes(byteArrayOf())
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        WRITERS.forEach { packageName ->
            runCatching {
                context.grantUriPermission(
                    packageName,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        val downloaded = PendingIntent.getBroadcast(
            context,
            file.name.hashCode(),
            Intent(context, MmsDownloadedReceiver::class.java).apply {
                action = MmsDownloadedReceiver.ACTION
                putExtra(MmsDownloadedReceiver.EXTRA_FILE, file.absolutePath)
                putExtra(MmsDownloadedReceiver.EXTRA_FROM, notice.from)
                putExtra(MmsDownloadedReceiver.EXTRA_TRANSACTION, notice.transactionId)
                putExtra(MmsDownloadedReceiver.EXTRA_LOCATION, downloadUrl)
                putExtra(MmsDownloadedReceiver.EXTRA_MESSAGE, existingMessageId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        try {
            context.getSystemService(SmsManager::class.java)
                .downloadMultimediaMessage(context, downloadUrl, uri, null, downloaded)
            return true
        } catch (error: Exception) {
            Log.w(TAG, "MMS download failed to start", error)
            file.delete()
            return false
        }
    }

    suspend fun finish(
        app: SteamboatApp,
        filePath: String,
        fallbackFrom: String?,
        transactionId: String?,
        downloadUrl: String?,
        existingMessageId: Long,
        resultCode: Int,
    ) {
        val file = File(filePath)
        try {
            // downloadMultimediaMessage documents Activity.RESULT_OK as success and the
            // positive MMS_ERROR_* values as failure. The completion broadcast can instead
            // arrive as SmsManager.RESULT_ERROR_NONE (0), the SMS "no error" code, after the
            // platform has written the PDU. An empty file is still a failed message below.
            val received = resultCode == Activity.RESULT_OK || resultCode == SmsManager.RESULT_ERROR_NONE
            val length = if (file.isFile) file.length() else 0L
            val retrieved = if (received && length > 0L && length <= MAX_BYTES) {
                MmsPdu.parseRetrieved(file.readBytes())
            } else {
                null
            }
            if (!received) Log.w(TAG, "MMS download failed result=$resultCode")
            else if (length <= 0L || length > MAX_BYTES) Log.w(TAG, "MMS download was empty")
            else if (retrieved == null) Log.w(TAG, "MMS download could not be read")
            if (retrieved == null) {
                if (!downloadUrl.isNullOrBlank()) {
                    app.graph.repository.recordMmsDownloadFailure(
                        address = fallbackFrom.orEmpty(),
                        downloadUrl = downloadUrl,
                        existingMessageId = existingMessageId,
                    )
                }
                return
            }
            app.graph.repository.acceptDeliveredMms(
                address = retrieved.from ?: fallbackFrom.orEmpty(),
                body = retrieved.text,
                sentAt = retrieved.sentAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                media = retrieved.media,
                mediaMime = retrieved.mediaMime,
                transactionId = transactionId,
                existingMessageId = existingMessageId,
                mediaParts = retrieved.parts.map { it.mime to it.data },
            )
        } finally {
            file.delete()
            runCatching {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                context.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
        }
    }

    /**
     * [SmsManager.getCarrierConfigValues] exposes [SmsManager.MMS_CONFIG_APPEND_TRANSACTION_ID]
     * (`enabledTransID`). The download API does not append the transaction id itself.
     */
    private fun appendTransactionId(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return false
        val values = runCatching {
            context.getSystemService(SmsManager::class.java).carrierConfigValues
        }.getOrNull() ?: return false
        return values.getBoolean(SmsManager.MMS_CONFIG_APPEND_TRANSACTION_ID)
    }

    private companion object {
        const val TAG = "Steamboat"
        const val MAX_BYTES = 12_000_000L
        val WRITERS = listOf(
            "com.android.phone",
            "com.android.mms.service",
            "com.android.providers.telephony",
        )
    }
}
