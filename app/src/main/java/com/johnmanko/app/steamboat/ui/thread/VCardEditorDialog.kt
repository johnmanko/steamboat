package com.johnmanko.app.steamboat.ui.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.domain.VCardDetail
import com.johnmanko.app.steamboat.domain.VCardField
import com.johnmanko.app.steamboat.domain.VCardKind
import com.johnmanko.app.steamboat.domain.VCardOccasion
import com.johnmanko.app.steamboat.ui.format.formatPhone

@Composable
fun VCardEditorDialog(
    fields: List<VCardField>,
    editing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<VCardField>) -> Unit,
) {
    var rows by remember(fields) { mutableStateOf(fields) }
    val name = rows.firstOrNull { it.detail is VCardDetail.Name }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 400.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(if (editing) R.string.vcard_editor_edit else R.string.vcard_editor_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cancel),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (name != null && fieldValue(name.detail).isNotBlank()) {
                    DetailPanel(
                        icon = Icons.Filled.ContactPage,
                        label = fieldValue(name.detail),
                        value = null,
                        selected = true,
                        toggle = false,
                        onToggle = {},
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.vcard_editor_body),
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rows.forEachIndexed { index, field ->
                        if (field.detail is VCardDetail.Name) return@forEachIndexed
                        DetailPanel(
                            icon = fieldIcon(field.detail),
                            label = field.label,
                            value = fieldValue(field.detail),
                            selected = field.selected,
                            toggle = true,
                            onToggle = {
                                rows = rows.mapIndexed { row, item ->
                                    if (row == index) item.copy(selected = !item.selected) else item
                                }
                            },
                        )
                    }
                }
                Row(Modifier.align(Alignment.End).padding(top = 4.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(
                        onClick = {
                            onConfirm(rows.map { field ->
                                if (field.detail is VCardDetail.Name) field.copy(selected = true) else field
                            })
                        },
                        enabled = rows.any { field ->
                            field.detail is VCardDetail.Name && fieldValue(field.detail).isNotBlank() ||
                                field.selected && field.detail !is VCardDetail.Name
                        },
                    ) {
                        Text(stringResource(if (editing) R.string.pin_note_save else R.string.vcard_add))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailPanel(
    icon: ImageVector,
    label: String,
    value: String?,
    selected: Boolean,
    toggle: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val tint = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (toggle) {
                    Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
                } else {
                    Modifier
                },
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                },
                shape = shape,
            )
            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.16f else 0.08f))
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = if (toggle) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = if (value == null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!value.isNullOrBlank() && value != label) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (toggle) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.theme_selected),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun fieldIcon(detail: VCardDetail): ImageVector = when (detail) {
    is VCardDetail.Name -> Icons.Filled.ContactPage
    is VCardDetail.Phone -> when (detail.kind) {
        VCardKind.CELL -> Icons.Filled.Smartphone
        VCardKind.HOME -> Icons.Filled.Home
        VCardKind.WORK -> Icons.Filled.Work
        VCardKind.OTHER -> Icons.Filled.Call
    }
    is VCardDetail.Email -> Icons.Filled.Email
    is VCardDetail.Address -> Icons.Filled.Place
    is VCardDetail.Website -> Icons.Filled.Language
    is VCardDetail.Date -> when (detail.occasion) {
        VCardOccasion.BIRTHDAY -> Icons.Filled.Cake
        VCardOccasion.ANNIVERSARY -> Icons.Filled.Favorite
        VCardOccasion.OTHER -> Icons.Filled.Event
    }
    is VCardDetail.Note -> Icons.AutoMirrored.Filled.Notes
}

private fun fieldValue(detail: VCardDetail): String = when (detail) {
    is VCardDetail.Name -> detail.value
    is VCardDetail.Phone -> formatPhone(detail.number)
    is VCardDetail.Email -> detail.address
    is VCardDetail.Address -> detail.formatted
    is VCardDetail.Website -> detail.url
    is VCardDetail.Date -> detail.value
    is VCardDetail.Note -> detail.text
}
