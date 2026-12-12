package com.johnmanko.app.steamboat.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.zIndex
import com.johnmanko.app.steamboat.data.db.MemberFace

/** Member faces after a group name. Each later face covers half of the one before it. */
@Composable
fun GroupAvatarRow(
    people: List<MemberFace>,
    nameStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    if (people.size < 2) return
    val density = LocalDensity.current
    val line = nameStyle.lineHeight.takeUnless { it.isUnspecified } ?: nameStyle.fontSize
    val size = with(density) { line.toDp() }
    val markSize: TextUnit = with(density) { (size * 0.42f).toSp() }
    val step = size / 2
    Box(modifier.size(width = size + step * (people.size - 1), height = size)) {
        people.forEachIndexed { index, person ->
            PastelAvatar(
                title = person.title,
                key = person.matchKey.ifBlank { person.address },
                modifier = Modifier
                    .zIndex(index.toFloat())
                    .offset(x = step * index),
                size = size,
                photoUri = person.photoUri,
                phone = person.address,
                glyph = if (person.linked) null else Icons.Filled.Person,
                markStyle = MaterialTheme.typography.labelSmall.copy(
                    fontSize = markSize,
                    lineHeight = markSize,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}
