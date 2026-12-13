package com.johnmanko.app.steamboat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.domain.VCard
import com.johnmanko.app.steamboat.domain.VCards
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ContactCard(
    path: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onSave: (() -> Unit)? = null,
) {
    var card by remember(path) { mutableStateOf<VCard?>(null) }
    LaunchedEffect(path) {
        card = withContext(Dispatchers.IO) {
            val text = runCatching { File(path).readText() }.getOrNull() ?: return@withContext null
            VCards.read(text)
        }
    }
    val scheme = MaterialTheme.colorScheme
    val name = card?.name?.ifBlank { null } ?: stringResource(R.string.contact_card)
    Column(
        modifier = modifier
            .width(if (compact) 104.dp else 220.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.surfaceContainerHighest)
            .pointerInput(onLongClick, onClick) {
                detectTapGestures(
                    onTap = { onClick?.invoke() },
                    onLongPress = { onLongClick?.invoke() },
                )
            }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Filled.ContactPage,
            contentDescription = stringResource(R.string.contact_card),
            tint = scheme.onSurface,
            modifier = Modifier.size(if (compact) 40.dp else 56.dp),
        )
        Text(
            text = name,
            modifier = Modifier.padding(top = 6.dp),
            color = scheme.onSurface,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (onClick != null) {
            Text(
                text = stringResource(R.string.vcard_tap_to_edit),
                modifier = Modifier.padding(top = 2.dp),
                color = scheme.onSurface.copy(alpha = 0.62f),
                fontSize = 10.sp,
                lineHeight = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        if (!compact && onSave != null) {
            TextButton(onClick = onSave, modifier = Modifier.padding(top = 2.dp)) {
                Text(stringResource(R.string.save_contact))
            }
        }
    }
}
