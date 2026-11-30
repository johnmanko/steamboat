package com.johnmanko.app.steamboat.ui.block

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.ConversationMemberEntity
import com.johnmanko.app.steamboat.ui.format.formatPhone

fun blockTargets(
    title: String,
    address: String,
    members: List<ConversationMemberEntity>,
): List<BlockTarget> {
    val people = if (members.size >= 2) {
        members.map { BlockTarget(title = it.title, address = it.address) }
    } else {
        listOf(BlockTarget(title = title, address = address))
    }
    return people.filter { it.address.isNotBlank() }
}

data class BlockTarget(val title: String, val address: String)

data class BlockRequest(val conversationId: Long, val targets: List<BlockTarget>)

@Composable
fun BlockNumberDialog(
    request: BlockRequest?,
    onDismiss: () -> Unit,
    onConfirm: (addresses: List<String>, removeMessages: Boolean) -> Unit,
) {
    val pending = request ?: return
    if (pending.targets.size >= 2) {
        GroupBlockDialog(pending, onDismiss, onConfirm)
    } else {
        SingleBlockDialog(pending.targets.first(), onDismiss, onConfirm)
    }
}

@Composable
private fun GroupBlockDialog(
    request: BlockRequest,
    onDismiss: () -> Unit,
    onConfirm: (addresses: List<String>, removeMessages: Boolean) -> Unit,
) {
    var selected by remember(request) { mutableStateOf(emptySet<String>()) }
    var deleteMessages by remember(request) { mutableStateOf(false) }
    val addresses = request.targets.map { it.address }
    val all = addresses.isNotEmpty() && addresses.all { it in selected }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.block_numbers_title)) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.block_numbers_body))
                SelectRow(
                    selected = all,
                    label = stringResource(R.string.block_all),
                    onClick = {
                        selected = if (all) emptySet() else addresses.toSet()
                    },
                )
                request.targets.forEach { person ->
                    val number = formatPhone(person.address)
                    val name = person.title.ifBlank { number }
                    SelectRow(
                        selected = person.address in selected,
                        label = name,
                        detail = number.takeIf { it != name },
                        onClick = {
                            selected = if (person.address in selected) {
                                selected - person.address
                            } else {
                                selected + person.address
                            }
                        },
                    )
                }
                CheckRow(
                    checked = deleteMessages,
                    label = stringResource(R.string.block_delete_messages),
                    onCheckedChange = { deleteMessages = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected.toList(), deleteMessages) },
                enabled = selected.isNotEmpty(),
            ) { Text(stringResource(R.string.block_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun SingleBlockDialog(
    target: BlockTarget,
    onDismiss: () -> Unit,
    onConfirm: (addresses: List<String>, removeMessages: Boolean) -> Unit,
) {
    var deleteThread by remember(target.address) { mutableStateOf(false) }
    val number = formatPhone(target.address)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.block_number_title)) },
        text = {
            Column {
                Text(stringResource(R.string.block_number_body, number))
                CheckRow(
                    checked = deleteThread,
                    label = stringResource(R.string.block_delete_thread),
                    onCheckedChange = { deleteThread = it },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(listOf(target.address), deleteThread) }) {
                Text(stringResource(R.string.block_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun SelectRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    detail: String? = null,
) {
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .background(if (selected) highlight else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.selected_mark),
                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!detail.isNullOrBlank()) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CheckRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    detail: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Column(Modifier.padding(start = 4.dp)) {
            Text(label)
            if (!detail.isNullOrBlank()) {
                Text(detail, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
