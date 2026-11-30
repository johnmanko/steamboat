package com.johnmanko.app.steamboat.data.sms

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.BlockedNumberContract
import android.telephony.PhoneNumberUtils
import com.johnmanko.app.steamboat.domain.PhoneNumbers

/** The phone's block list. The platform stops calls and texts from these numbers. */
object BlockedNumbers {
    fun block(context: Context, number: String): Boolean {
        // The platform matches the stored number exactly, or its E.164 form.
        // A display string such as "(555) 010-1999" would not match 5550101999.
        val normalized = normalized(number)
        if (normalized.isEmpty()) return false
        return try {
            if (!BlockedNumberContract.canCurrentUserBlockNumbers(context)) return false
            if (BlockedNumberContract.isBlocked(context, normalized)) return true
            val values = ContentValues().apply {
                put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, normalized)
            }
            context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values) != null
        } catch (error: SecurityException) {
            false
        } catch (error: IllegalArgumentException) {
            false
        }
    }

    fun unblock(context: Context, number: String): Boolean {
        val key = PhoneNumbers.matchKey(number)
        if (key.isEmpty()) return false
        return try {
            if (!BlockedNumberContract.canCurrentUserBlockNumbers(context)) return false
            val ids = matchingIds(context, key)
            if (ids.isEmpty()) return !isBlocked(context, number)
            ids.all { id ->
                val uri = ContentUris.withAppendedId(BlockedNumberContract.BlockedNumbers.CONTENT_URI, id)
                context.contentResolver.delete(uri, null, null) > 0
            }
        } catch (error: SecurityException) {
            false
        }
    }

    fun isBlocked(context: Context, number: String): Boolean {
        val normalized = normalized(number)
        if (normalized.isEmpty()) return false
        return try {
            BlockedNumberContract.canCurrentUserBlockNumbers(context) &&
                BlockedNumberContract.isBlocked(context, normalized)
        } catch (error: SecurityException) {
            false
        } catch (error: IllegalArgumentException) {
            false
        }
    }

    /** Match keys for every number on the phone's block list. */
    fun matchKeys(context: Context): Set<String> {
        return try {
            if (!BlockedNumberContract.canCurrentUserBlockNumbers(context)) return emptySet()
            val keys = mutableSetOf<String>()
            context.contentResolver.query(
                BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                arrayOf(
                    BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER,
                    BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                val original = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER)
                val e164 = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER)
                while (cursor.moveToNext()) {
                    if (original >= 0) addKey(keys, cursor.getString(original))
                    if (e164 >= 0) addKey(keys, cursor.getString(e164))
                }
            }
            keys
        } catch (error: SecurityException) {
            emptySet()
        }
    }

    private fun matchingIds(context: Context, key: String): List<Long> {
        val ids = mutableListOf<Long>()
        context.contentResolver.query(
            BlockedNumberContract.BlockedNumbers.CONTENT_URI,
            arrayOf(
                BlockedNumberContract.BlockedNumbers.COLUMN_ID,
                BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER,
                BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_ID)
            val original = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER)
            val e164 = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER)
            while (cursor.moveToNext()) {
                val matches = (original >= 0 && PhoneNumbers.matchKey(cursor.getString(original).orEmpty()) == key) ||
                    (e164 >= 0 && PhoneNumbers.matchKey(cursor.getString(e164).orEmpty()) == key)
                if (matches && idColumn >= 0) ids += cursor.getLong(idColumn)
            }
        }
        return ids
    }

    private fun addKey(keys: MutableSet<String>, raw: String?) {
        val key = PhoneNumbers.matchKey(raw.orEmpty())
        if (key.isNotEmpty()) keys += key
    }

    private fun normalized(number: String): String =
        PhoneNumberUtils.normalizeNumber(number).ifBlank { number.trim() }
}
