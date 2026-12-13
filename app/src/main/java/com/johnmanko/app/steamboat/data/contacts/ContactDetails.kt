package com.johnmanko.app.steamboat.data.contacts

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import android.provider.ContactsContract.Data
import androidx.core.content.ContextCompat
import com.johnmanko.app.steamboat.domain.VCardDetail
import com.johnmanko.app.steamboat.domain.VCardDraft
import com.johnmanko.app.steamboat.domain.VCardField
import com.johnmanko.app.steamboat.domain.VCardKind
import com.johnmanko.app.steamboat.domain.VCardOccasion

/** Every shareable fact on one contact, for the vCard editor. */
class ContactDetails(private val context: Context) {
    fun load(lookupKey: String): VCardDraft? {
        if (lookupKey.isBlank()) return null
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        return runCatching { read(lookupKey) }.getOrNull()
    }

    private fun read(lookupKey: String): VCardDraft? {
        val lookupUri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_LOOKUP_URI, lookupKey)
        val contactUri = ContactsContract.Contacts.lookupContact(context.contentResolver, lookupUri) ?: return null
        val identity = context.contentResolver.query(
            contactUri,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            null,
            null,
            null,
        ) ?: return null
        val (contactId, displayName) = identity.use { cursor ->
            if (!cursor.moveToFirst()) return null
            cursor.getLong(0) to cursor.getString(1).orEmpty()
        }
        val fields = ArrayList<VCardField>()
        if (displayName.isNotBlank()) {
            fields += VCardField("Name", VCardDetail.Name(displayName), selected = false)
        }
        val cursor = context.contentResolver.query(
            Data.CONTENT_URI,
            arrayOf(
                Data.MIMETYPE,
                Data.DATA1,
                Data.DATA2,
                Data.DATA3,
                Data.IS_PRIMARY,
                Data.IS_SUPER_PRIMARY,
            ),
            "${Data.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            "${Data.IS_SUPER_PRIMARY} DESC, ${Data.IS_PRIMARY} DESC, ${Data._ID}",
        ) ?: return VCardDraft(lookupKey, fields)
        cursor.use {
            val mimeIndex = it.getColumnIndexOrThrow(Data.MIMETYPE)
            val data1 = it.getColumnIndexOrThrow(Data.DATA1)
            val data2 = it.getColumnIndexOrThrow(Data.DATA2)
            val data3 = it.getColumnIndexOrThrow(Data.DATA3)
            val primaryIndex = it.getColumnIndexOrThrow(Data.IS_PRIMARY)
            val superIndex = it.getColumnIndexOrThrow(Data.IS_SUPER_PRIMARY)
            while (it.moveToNext()) {
                val value = it.getString(data1)?.trim().orEmpty()
                if (value.isEmpty()) continue
                val type = if (it.isNull(data2)) -1 else it.getInt(data2)
                val custom = it.getString(data3).orEmpty()
                val primary = it.getInt(superIndex) == 1 || it.getInt(primaryIndex) == 1
                when (it.getString(mimeIndex)) {
                    Phone.CONTENT_ITEM_TYPE -> fields += VCardField(
                        label = Phone.getTypeLabel(context.resources, type, custom).toString(),
                        detail = VCardDetail.Phone(value, phoneKind(type)),
                        selected = false,
                        primary = primary,
                    )
                    Email.CONTENT_ITEM_TYPE -> fields += VCardField(
                        label = Email.getTypeLabel(context.resources, type, custom).toString(),
                        detail = VCardDetail.Email(value, labeledKind(type)),
                        selected = false,
                    )
                    StructuredPostal.CONTENT_ITEM_TYPE -> fields += VCardField(
                        label = StructuredPostal.getTypeLabel(context.resources, type, custom).toString(),
                        detail = VCardDetail.Address(value, labeledKind(type)),
                        selected = false,
                    )
                    Website.CONTENT_ITEM_TYPE -> fields += VCardField(
                        label = "Website",
                        detail = VCardDetail.Website(value),
                        selected = false,
                    )
                    Event.CONTENT_ITEM_TYPE -> {
                        val occasion = when (type) {
                            Event.TYPE_BIRTHDAY -> VCardOccasion.BIRTHDAY
                            Event.TYPE_ANNIVERSARY -> VCardOccasion.ANNIVERSARY
                            else -> VCardOccasion.OTHER
                        }
                        fields += VCardField(
                            label = Event.getTypeLabel(context.resources, type, custom).toString(),
                            detail = VCardDetail.Date(value, occasion),
                            selected = false,
                        )
                    }
                    Note.CONTENT_ITEM_TYPE -> fields += VCardField(
                        label = "Note",
                        detail = VCardDetail.Note(value),
                        selected = false,
                    )
                }
            }
        }
        return VCardDraft(lookupKey, fields)
    }

    private fun phoneKind(type: Int): VCardKind = when (type) {
        Phone.TYPE_MOBILE, Phone.TYPE_WORK_MOBILE -> VCardKind.CELL
        Phone.TYPE_HOME, Phone.TYPE_FAX_HOME -> VCardKind.HOME
        Phone.TYPE_WORK, Phone.TYPE_FAX_WORK, Phone.TYPE_COMPANY_MAIN -> VCardKind.WORK
        else -> VCardKind.OTHER
    }

    private fun labeledKind(type: Int): VCardKind = when (type) {
        Email.TYPE_HOME -> VCardKind.HOME
        Email.TYPE_WORK -> VCardKind.WORK
        Email.TYPE_MOBILE -> VCardKind.CELL
        else -> VCardKind.OTHER
    }
}
