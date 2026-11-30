package com.johnmanko.app.steamboat.ui.block

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.ui.format.formatPhone

@Composable
fun UnblockNumberDialog(
    addresses: List<String>?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val pending = addresses?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: return
    val several = pending.size > 1
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (several) R.string.unblock_several_title else R.string.unblock_title))
        },
        text = {
            Text(
                if (several) {
                    stringResource(R.string.unblock_several_body)
                } else {
                    stringResource(R.string.unblock_body, formatPhone(pending.first()))
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.unblock)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
