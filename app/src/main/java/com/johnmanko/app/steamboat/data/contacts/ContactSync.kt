package com.johnmanko.app.steamboat.data.contacts

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.johnmanko.app.steamboat.data.db.ContactEntity
import com.johnmanko.app.steamboat.domain.PhoneNumbers
import com.johnmanko.app.steamboat.domain.VCard
import com.johnmanko.app.steamboat.domain.VCardKind
import com.johnmanko.app.steamboat.domain.VCardOccasion
import com.johnmanko.app.steamboat.domain.VCardPhone

class ContactSync(private val context: Context) {
    fun read(): List<ContactEntity> {
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return emptyList()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
        )
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            null,
        ) ?: return emptyList()

        val seen = HashSet<Pair<String, String>>()
        val rows = ArrayList<ContactEntity>()
        cursor.use {
            val lookupIndex = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            val nameIndex = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val typeIndex = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE)
            val labelIndex = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL)
            val photoIndex = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
            while (it.moveToNext()) {
                val number = it.getString(numberIndex) ?: continue
                val matchKey = PhoneNumbers.matchKey(number)
                if (matchKey.isEmpty()) continue
                val lookupKey = it.getString(lookupIndex) ?: "phone:$matchKey"
                if (!seen.add(lookupKey to matchKey)) continue
                val name = it.getString(nameIndex)?.takeIf { value -> value.isNotBlank() } ?: number
                rows += ContactEntity(
                    lookupKey = lookupKey,
                    displayName = name,
                    phoneNumber = number,
                    matchKey = matchKey,
                    photoUri = it.getString(photoIndex),
                    phoneType = if (it.isNull(typeIndex)) -1 else it.getInt(typeIndex),
                    phoneLabel = it.getString(labelIndex).orEmpty(),
                )
            }
        }
        return rows
    }

    /** Saves a phone-only contact. The display name is the formatted number. */
    fun insert(number: String): Boolean = insert(PhoneNumbers.display(number), number)

    /** Saves a contact for [number]. A blank [name] uses the formatted number. */
    fun insert(name: String, number: String): Boolean =
        insert(name, listOf(VCardPhone(number, VCardKind.CELL)))

    /** Saves a contact card, including each of its numbers. */
    fun insert(name: String, phones: List<VCardPhone>): Boolean =
        insert(VCard(name = name, phones = phones))

    /** Saves every selected fact on a contact card. */
    fun insert(card: VCard): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.WRITE_CONTACTS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return false
        val numbers = ArrayList<VCardPhone>()
        val seen = HashSet<String>()
        card.phones.forEach { phone ->
            val key = PhoneNumbers.matchKey(phone.number)
            if (key.isEmpty() || !seen.add(key)) return@forEach
            numbers += phone
        }
        val hasFact = card.name.isNotBlank() || numbers.isNotEmpty() || card.emails.isNotEmpty() ||
            card.addresses.isNotEmpty() || card.websites.isNotEmpty() || card.note.isNotBlank()
        if (!hasFact) return false
        val display = card.name.trim().ifBlank {
            numbers.firstOrNull()?.let { PhoneNumbers.display(it.number) }
                ?: card.emails.firstOrNull()?.value
                ?: return false
        }
        val operations = arrayListOf(
            ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                )
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, display)
                .build(),
        )
        numbers.forEach { phone ->
            operations += dataRow(
                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                PhoneNumbers.display(phone.number),
                ContactsContract.CommonDataKinds.Phone.TYPE,
                androidType(phone.kind),
            )
        }
        card.emails.forEach { email ->
            operations += dataRow(
                ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Email.ADDRESS,
                email.value,
                ContactsContract.CommonDataKinds.Email.TYPE,
                emailType(email.kind),
            )
        }
        card.addresses.forEach { address ->
            operations += dataRow(
                ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS,
                address.value,
                ContactsContract.CommonDataKinds.StructuredPostal.TYPE,
                postalType(address.kind),
            )
        }
        card.websites.forEach { url ->
            operations += dataRow(
                ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Website.URL,
                url,
                ContactsContract.CommonDataKinds.Website.TYPE,
                ContactsContract.CommonDataKinds.Website.TYPE_HOMEPAGE,
            )
        }
        card.dates.forEach { date ->
            operations += dataRow(
                ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Event.START_DATE,
                date.value,
                ContactsContract.CommonDataKinds.Event.TYPE,
                when (date.occasion) {
                    VCardOccasion.BIRTHDAY -> ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY
                    VCardOccasion.ANNIVERSARY -> ContactsContract.CommonDataKinds.Event.TYPE_ANNIVERSARY
                    VCardOccasion.OTHER -> ContactsContract.CommonDataKinds.Event.TYPE_OTHER
                },
            )
        }
        if (card.note.isNotBlank()) {
            operations += ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
                )
                .withValue(ContactsContract.CommonDataKinds.Note.NOTE, card.note)
                .build()
        }
        return runCatching {
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
        }.isSuccess
    }

    private fun dataRow(mime: String, valueColumn: String, value: String, typeColumn: String, type: Int) =
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
            .withValue(ContactsContract.Data.MIMETYPE, mime)
            .withValue(valueColumn, value)
            .withValue(typeColumn, type)
            .build()

    private fun androidType(kind: VCardKind): Int = when (kind) {
        VCardKind.CELL -> ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
        VCardKind.HOME -> ContactsContract.CommonDataKinds.Phone.TYPE_HOME
        VCardKind.WORK -> ContactsContract.CommonDataKinds.Phone.TYPE_WORK
        VCardKind.OTHER -> ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
    }

    private fun emailType(kind: VCardKind): Int = when (kind) {
        VCardKind.HOME -> ContactsContract.CommonDataKinds.Email.TYPE_HOME
        VCardKind.WORK -> ContactsContract.CommonDataKinds.Email.TYPE_WORK
        VCardKind.CELL -> ContactsContract.CommonDataKinds.Email.TYPE_MOBILE
        VCardKind.OTHER -> ContactsContract.CommonDataKinds.Email.TYPE_OTHER
    }

    private fun postalType(kind: VCardKind): Int = when (kind) {
        VCardKind.HOME -> ContactsContract.CommonDataKinds.StructuredPostal.TYPE_HOME
        VCardKind.WORK -> ContactsContract.CommonDataKinds.StructuredPostal.TYPE_WORK
        else -> ContactsContract.CommonDataKinds.StructuredPostal.TYPE_OTHER
    }
}
