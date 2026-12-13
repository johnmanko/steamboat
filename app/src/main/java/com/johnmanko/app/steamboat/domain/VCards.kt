package com.johnmanko.app.steamboat.domain

enum class VCardKind { CELL, HOME, WORK, OTHER }

enum class VCardOccasion { BIRTHDAY, ANNIVERSARY, OTHER }

data class VCardPhone(
    val number: String,
    val kind: VCardKind = VCardKind.OTHER,
)

data class VCardLabeled(
    val value: String,
    val kind: VCardKind = VCardKind.OTHER,
)

data class VCardDate(
    val value: String,
    val occasion: VCardOccasion = VCardOccasion.OTHER,
)

data class VCard(
    val name: String,
    val phones: List<VCardPhone> = emptyList(),
    val emails: List<VCardLabeled> = emptyList(),
    val addresses: List<VCardLabeled> = emptyList(),
    val websites: List<String> = emptyList(),
    val dates: List<VCardDate> = emptyList(),
    val note: String = "",
    val lookupKey: String? = null,
)

sealed interface VCardDetail {
    data class Name(val value: String) : VCardDetail
    data class Phone(val number: String, val kind: VCardKind) : VCardDetail
    data class Email(val address: String, val kind: VCardKind) : VCardDetail
    data class Address(val formatted: String, val kind: VCardKind) : VCardDetail
    data class Website(val url: String) : VCardDetail
    data class Date(val value: String, val occasion: VCardOccasion) : VCardDetail
    data class Note(val text: String) : VCardDetail
}

data class VCardField(
    val label: String,
    val detail: VCardDetail,
    val selected: Boolean,
    val primary: Boolean = false,
)

data class VCardDraft(
    val lookupKey: String?,
    val fields: List<VCardField>,
) {
    /** A new card starts with the name and the primary number checked. */
    fun withDefaults(): VCardDraft {
        val primary = fields.indexOfFirst { it.primary && it.detail is VCardDetail.Phone }
            .takeIf { it >= 0 }
            ?: fields.indexOfFirst { it.detail is VCardDetail.Phone }
        return copy(
            fields = fields.mapIndexed { index, field ->
                field.copy(selected = field.detail is VCardDetail.Name || index == primary)
            },
        )
    }

    /** Checks the fields that [card] already carries, and keeps anything the contact no longer has. */
    fun matching(card: VCard): VCardDraft {
        val known = fields.map { field -> field.copy(selected = card.contains(field.detail)) }
        val extras = card.fields().filter { extra ->
            known.none { card.same(it.detail, extra.detail) }
        }
        return copy(lookupKey = card.lookupKey ?: lookupKey, fields = known + extras)
    }

    fun toCard(): VCard {
        val name = fields.firstNotNullOfOrNull { field ->
            (field.detail as? VCardDetail.Name)?.value?.takeIf { it.isNotBlank() }
        }.orEmpty()
        val phones = ArrayList<VCardPhone>()
        val emails = ArrayList<VCardLabeled>()
        val addresses = ArrayList<VCardLabeled>()
        val websites = ArrayList<String>()
        val dates = ArrayList<VCardDate>()
        val notes = ArrayList<String>()
        fields.filter { it.selected }.forEach { field ->
            when (val detail = field.detail) {
                is VCardDetail.Name -> Unit
                is VCardDetail.Phone -> phones += VCardPhone(detail.number, detail.kind)
                is VCardDetail.Email -> emails += VCardLabeled(detail.address, detail.kind)
                is VCardDetail.Address -> addresses += VCardLabeled(detail.formatted, detail.kind)
                is VCardDetail.Website -> websites += detail.url
                is VCardDetail.Date -> dates += VCardDate(detail.value, detail.occasion)
                is VCardDetail.Note -> if (detail.text.isNotBlank()) notes += detail.text
            }
        }
        return VCard(
            name = name,
            phones = phones,
            emails = emails,
            addresses = addresses,
            websites = websites,
            dates = dates,
            note = notes.joinToString("\n"),
            lookupKey = lookupKey,
        )
    }
}

/**
 * A contact card is a vCard. MMS carries it as `text/x-vcard`, and the Contacts
 * app shares the same type or `text/vcard`.
 */
object VCards {
    const val MIME = "text/x-vcard"
    private const val LOOKUP = "X-STEAMBOAT-LOOKUP"

    fun isCard(mime: String?): Boolean {
        val raw = mime?.substringBefore(';')?.trim()?.lowercase() ?: return false
        return raw == MIME || raw == "text/vcard"
    }

    fun write(card: VCard): String {
        val lines = ArrayList<String>()
        lines += "BEGIN:VCARD"
        lines += "VERSION:3.0"
        if (card.name.isNotBlank()) lines += "FN:${escape(card.name)}"
        card.phones.forEach { phone ->
            if (phone.number.isNotBlank()) lines += "TEL;TYPE=${typeName(phone.kind)}:${escape(phone.number)}"
        }
        card.emails.forEach { email ->
            if (email.value.isNotBlank()) lines += "EMAIL;TYPE=${emailType(email.kind)}:${escape(email.value)}"
        }
        card.addresses.forEach { address ->
            if (address.value.isNotBlank()) {
                lines += "ADR;TYPE=${typeName(address.kind)}:;;${escape(address.value)};;;;"
            }
        }
        card.websites.forEach { url ->
            if (url.isNotBlank()) lines += "URL:${escape(url)}"
        }
        card.dates.forEach { date ->
            if (date.value.isBlank()) return@forEach
            val key = when (date.occasion) {
                VCardOccasion.BIRTHDAY -> "BDAY"
                VCardOccasion.ANNIVERSARY -> "X-ANNIVERSARY"
                VCardOccasion.OTHER -> "X-ABDATE"
            }
            lines += "$key:${escape(date.value)}"
        }
        if (card.note.isNotBlank()) lines += "NOTE:${escape(card.note)}"
        card.lookupKey?.takeIf { it.isNotBlank() }?.let { lines += "$LOOKUP:${escape(it)}" }
        lines += "END:VCARD"
        return lines.joinToString("\r\n") + "\r\n"
    }

    fun read(text: String): VCard? {
        var name = ""
        var structured = ""
        var lookup: String? = null
        val phones = ArrayList<VCardPhone>()
        val emails = ArrayList<VCardLabeled>()
        val addresses = ArrayList<VCardLabeled>()
        val websites = ArrayList<String>()
        val dates = ArrayList<VCardDate>()
        val notes = ArrayList<String>()
        unfold(text).lineSequence().forEach { raw ->
            val line = raw.trim().trimEnd('\r')
            if (line.isEmpty()) return@forEach
            val colon = line.indexOf(':')
            if (colon <= 0) return@forEach
            val key = line.substring(0, colon)
            val encoded = line.substring(colon + 1).trim()
            val value = unescape(
                if (key.contains("QUOTED-PRINTABLE", ignoreCase = true)) quotedPrintable(encoded) else encoded,
            ).trim()
            if (value.isEmpty() && !key.substringBefore(';').equals("NOTE", true)) return@forEach
            when (key.substringBefore(';').uppercase()) {
                "FN" -> name = value
                "N" -> structured = value
                "TEL" -> phones += VCardPhone(value, kindOf(key))
                "EMAIL" -> emails += VCardLabeled(value, kindOf(key))
                "ADR" -> addresses += VCardLabeled(addressValue(value), kindOf(key))
                "URL" -> websites += value
                "BDAY" -> dates += VCardDate(value, VCardOccasion.BIRTHDAY)
                "X-ANNIVERSARY" -> dates += VCardDate(value, VCardOccasion.ANNIVERSARY)
                "X-ABDATE" -> dates += VCardDate(value, VCardOccasion.OTHER)
                "NOTE" -> if (value.isNotBlank()) notes += value
                LOOKUP -> lookup = value
            }
        }
        if (name.isBlank()) name = structuredName(structured)
        val card = VCard(
            name = name,
            phones = phones,
            emails = emails,
            addresses = addresses.filter { it.value.isNotBlank() },
            websites = websites,
            dates = dates,
            note = notes.joinToString("\n"),
            lookupKey = lookup,
        )
        return card.takeIf { it.fields().isNotEmpty() || it.lookupKey != null }
    }

    private fun typeName(kind: VCardKind): String = when (kind) {
        VCardKind.CELL -> "CELL"
        VCardKind.HOME -> "HOME"
        VCardKind.WORK -> "WORK"
        VCardKind.OTHER -> "OTHER"
    }

    private fun emailType(kind: VCardKind): String = when (kind) {
        VCardKind.HOME -> "HOME"
        VCardKind.WORK -> "WORK"
        else -> "INTERNET"
    }

    private fun kindOf(key: String): VCardKind {
        val params = key.substringAfter(';', "").uppercase()
        return when {
            "CELL" in params || "MOBILE" in params -> VCardKind.CELL
            "HOME" in params -> VCardKind.HOME
            "WORK" in params -> VCardKind.WORK
            else -> VCardKind.OTHER
        }
    }

    private fun structuredName(value: String): String {
        if (value.isBlank()) return ""
        val bits = value.split(';')
        val given = bits.getOrNull(1).orEmpty().trim()
        val family = bits.getOrNull(0).orEmpty().trim()
        return listOf(given, family).filter { it.isNotBlank() }.joinToString(" ")
    }

    private fun addressValue(raw: String): String =
        raw.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")

    private fun unfold(text: String): String = text.replace(Regex("\r?\n[ \t]"), "")

    private fun escape(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                ',' -> append("\\,")
                ';' -> append("\\;")
                else -> append(char)
            }
        }
    }

    private fun unescape(value: String): String = buildString(value.length) {
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\\' && index + 1 < value.length) {
                when (val next = value[index + 1]) {
                    'n', 'N' -> append('\n')
                    else -> append(next)
                }
                index += 2
            } else {
                append(char)
                index += 1
            }
        }
    }

    private fun quotedPrintable(value: String): String {
        val flattened = value.replace("=\r\n", "").replace("=\n", "")
        val bytes = ArrayList<Byte>(flattened.length)
        var index = 0
        while (index < flattened.length) {
            val char = flattened[index]
            val hex = if (char == '=' && index + 2 < flattened.length) {
                flattened.substring(index + 1, index + 3).toIntOrNull(16)
            } else {
                null
            }
            if (hex != null) {
                bytes += hex.toByte()
                index += 3
            } else {
                val encoded = char.toString().toByteArray(Charsets.UTF_8)
                encoded.forEach { bytes += it }
                index += 1
            }
        }
        return bytes.toByteArray().toString(Charsets.UTF_8)
    }
}

fun VCard.fields(): List<VCardField> {
    val rows = ArrayList<VCardField>()
    if (name.isNotBlank()) rows += VCardField("Name", VCardDetail.Name(name), selected = true)
    phones.forEach { phone ->
        rows += VCardField("Phone", VCardDetail.Phone(phone.number, phone.kind), selected = true)
    }
    emails.forEach { email ->
        rows += VCardField("Email", VCardDetail.Email(email.value, email.kind), selected = true)
    }
    addresses.forEach { address ->
        rows += VCardField("Address", VCardDetail.Address(address.value, address.kind), selected = true)
    }
    websites.forEach { url ->
        rows += VCardField("Website", VCardDetail.Website(url), selected = true)
    }
    dates.forEach { date ->
        val label = when (date.occasion) {
            VCardOccasion.BIRTHDAY -> "Birthday"
            VCardOccasion.ANNIVERSARY -> "Anniversary"
            VCardOccasion.OTHER -> "Date"
        }
        rows += VCardField(label, VCardDetail.Date(date.value, date.occasion), selected = true)
    }
    if (note.isNotBlank()) rows += VCardField("Note", VCardDetail.Note(note), selected = true)
    return rows
}

fun VCard.contains(detail: VCardDetail): Boolean = same(detail, detail) && when (detail) {
    is VCardDetail.Name -> name.isNotBlank() && name == detail.value
    is VCardDetail.Phone -> phones.any { PhoneNumbers.same(it.number, detail.number) }
    is VCardDetail.Email -> emails.any { it.value.equals(detail.address, ignoreCase = true) }
    is VCardDetail.Address -> addresses.any { it.value.trim() == detail.formatted.trim() }
    is VCardDetail.Website -> websites.any { it.trim() == detail.url.trim() }
    is VCardDetail.Date -> dates.any { it.value == detail.value && it.occasion == detail.occasion }
    is VCardDetail.Note -> note.trim() == detail.text.trim() && note.isNotBlank()
}

private fun VCard.same(left: VCardDetail, right: VCardDetail): Boolean = when {
    left is VCardDetail.Name && right is VCardDetail.Name -> left.value == right.value
    left is VCardDetail.Phone && right is VCardDetail.Phone -> PhoneNumbers.same(left.number, right.number)
    left is VCardDetail.Email && right is VCardDetail.Email -> left.address.equals(right.address, true)
    left is VCardDetail.Address && right is VCardDetail.Address -> left.formatted.trim() == right.formatted.trim()
    left is VCardDetail.Website && right is VCardDetail.Website -> left.url.trim() == right.url.trim()
    left is VCardDetail.Date && right is VCardDetail.Date ->
        left.value == right.value && left.occasion == right.occasion
    left is VCardDetail.Note && right is VCardDetail.Note -> left.text.trim() == right.text.trim()
    else -> false
}
