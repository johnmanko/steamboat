package com.johnmanko.app.steamboat.ui.block

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.johnmanko.app.steamboat.R

@Composable
fun BlockedSendNotice(
    several: Boolean,
    onUnblock: () -> Unit,
    modifier: Modifier = Modifier,
    onAddContact: (() -> Unit)? = null,
    onLink: (() -> Unit)? = null,
) {
    val ink = MaterialTheme.colorScheme.onErrorContainer
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = ink,
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                text = stringResource(if (several) R.string.numbers_blocked_send else R.string.number_blocked_send),
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
            )
            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onAddContact != null) {
                    NoticeIcon(Icons.Filled.PersonAdd, R.string.add_contact, ink, onAddContact)
                }
                if (onLink != null) {
                    NoticeIcon(Icons.Filled.Link, R.string.link_contact, ink, onLink)
                }
                NoticeIcon(Icons.Filled.LockOpen, R.string.unblock, ink, onUnblock)
            }
        }
    }
}

@Composable
private fun NoticeIcon(
    icon: ImageVector,
    label: Int,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = stringResource(label), tint = tint)
    }
}
