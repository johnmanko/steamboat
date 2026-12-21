package com.johnmanko.app.steamboat.ui.replies

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.ui.components.AppTopBar
import com.johnmanko.app.steamboat.ui.components.GlassScreenScaffold
import com.johnmanko.app.steamboat.ui.components.LocalGlassLook
import com.johnmanko.app.steamboat.data.prefs.QuickReplies
import com.johnmanko.app.steamboat.data.prefs.QuickReplyRules
import kotlinx.coroutines.launch

@Composable
fun QuickRepliesRoute(
    quickReplies: QuickReplies,
    onBack: () -> Unit,
) {
    var phrases by remember { mutableStateOf<List<String>?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        phrases = quickReplies.current()
    }
    fun update(next: List<String>) {
        phrases = next
        scope.launch { quickReplies.set(next) }
    }

    val glass = LocalGlassLook.current
    GlassScreenScaffold(
        topBar = {
            AppTopBar(
                title = { Text(stringResource(R.string.quick_replies_title)) },
                onBack = onBack,
            )
        },
    ) { padding ->
        val current = phrases
        if (current != null) LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glass) Modifier else Modifier.padding(padding)),
            contentPadding = if (glass) {
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 8.dp,
                )
            } else {
                PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.quick_replies_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(current, key = { index, _ -> index }) { index, phrase ->
                val shape = RoundedCornerShape(12.dp)
                TextField(
                    value = phrase,
                    onValueChange = { value ->
                        val clipped = value.replace('\n', ' ').take(QuickReplyRules.MAX_PHRASE)
                        update(current.toMutableList().also { it[index] = clipped })
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, shape),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.quick_reply_label, index + 1)) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${phrase.trim().length}/${QuickReplyRules.MAX_PHRASE}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(onClick = {
                                update(current.toMutableList().also { it.removeAt(index) })
                            }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.quick_reply_remove),
                                )
                            }
                        }
                    },
                    shape = shape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            if (current.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.quick_replies_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    )
                }
            }
            if (current.size < QuickReplyRules.MAX_SAVED) {
                item {
                    Button(
                        onClick = { update(current + "") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(stringResource(R.string.quick_reply_add))
                    }
                }
            }
        }
    }
}
