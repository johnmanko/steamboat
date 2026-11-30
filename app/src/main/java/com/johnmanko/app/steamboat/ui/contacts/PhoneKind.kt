package com.johnmanko.app.steamboat.ui.contacts

import android.content.res.Resources
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Locale

/** Lowercase phone-type label and an icon for the common kinds. */
data class PhoneKind(
    val label: String,
    val icon: ImageVector?,
)

fun phoneKind(resources: Resources, type: Int, custom: String): PhoneKind? {
    if (type < 0) return null
    val raw = Phone.getTypeLabel(resources, type, custom).toString().trim()
    if (raw.isEmpty()) return null
    return PhoneKind(
        label = raw.lowercase(Locale.getDefault()),
        icon = phoneKindIcon(type, custom),
    )
}

private fun phoneKindIcon(type: Int, custom: String): ImageVector? = when (type) {
    Phone.TYPE_MOBILE, Phone.TYPE_WORK_MOBILE -> Icons.Filled.Smartphone
    Phone.TYPE_HOME, Phone.TYPE_FAX_HOME -> Icons.Filled.Home
    Phone.TYPE_WORK, Phone.TYPE_FAX_WORK, Phone.TYPE_COMPANY_MAIN, Phone.TYPE_WORK_PAGER -> Icons.Filled.Work
    else -> iconForWords(custom)
}

private fun iconForWords(custom: String): ImageVector? {
    val hint = custom.trim().lowercase(Locale.ROOT)
    return when {
        hint.contains("ipad") || hint.contains("tablet") -> Icons.Filled.Tablet
        hint.contains("iphone") || hint.contains("mobile") || hint.contains("cell") -> Icons.Filled.Smartphone
        hint.contains("home") -> Icons.Filled.Home
        hint.contains("work") || hint.contains("office") -> Icons.Filled.Work
        else -> null
    }
}
