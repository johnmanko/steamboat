package com.johnmanko.app.steamboat.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.links.LinkPreviewStore
import com.johnmanko.app.steamboat.data.links.PreviewAgeUnit
import com.johnmanko.app.steamboat.data.links.PreviewRetention
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewMode
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewPreferences
import com.johnmanko.app.steamboat.data.prefs.LinkTapAction
import com.johnmanko.app.steamboat.ui.theme.SectionHeader
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkPreviewRoute(
    preferences: LinkPreviewPreferences,
    store: LinkPreviewStore,
    onBack: () -> Unit,
) {
    val mode by preferences.mode.collectAsStateWithLifecycle(LinkPreviewMode.NEVER)
    val tap by preferences.tap.collectAsStateWithLifecycle(LinkTapAction.OPEN)
    val retention by preferences.retention.collectAsStateWithLifecycle(PreviewRetention())
    val scope = rememberCoroutineScope()
    var confirmPurge by remember { mutableStateOf(false) }
    var amountDraft by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(retention.amount) {
        if (amountDraft?.toIntOrNull() == retention.amount) amountDraft = null
    }
    val amountText = amountDraft ?: retention.amount.toString()
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = washContentColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.link_previews_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                colors = washTopBarColors(),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            item { SectionHeading(stringResource(R.string.links_general)) }
            item {
                Text(
                    text = stringResource(R.string.link_tap_body),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Text(
                    text = stringResource(R.string.link_tap),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            item {
                IconChoiceRow(
                    choices = LinkTapAction.entries.map { action ->
                        IconChoice(
                            icon = tapIcon(action),
                            label = tapLabel(action),
                            selected = tap == action,
                            onClick = { scope.launch { preferences.setTap(action) } },
                        )
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            item { SectionHeading(stringResource(R.string.links_social)) }
            item {
                Text(
                    text = stringResource(R.string.link_previews_body),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Text(
                    text = stringResource(R.string.link_preview_mode),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            item {
                IconChoiceRow(
                    choices = listOf(
                        LinkPreviewMode.ALWAYS,
                        LinkPreviewMode.NEVER,
                        LinkPreviewMode.ASK,
                    ).map { choice ->
                        IconChoice(
                            icon = previewModeIcon(choice),
                            label = previewModeLabel(choice),
                            selected = mode == choice,
                            onClick = { scope.launch { preferences.setMode(choice) } },
                        )
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch { preferences.setRetention(retention.copy(enabled = !retention.enabled)) }
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.link_preview_age),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.link_preview_age_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = retention.enabled,
                        onCheckedChange = { enabled ->
                            scope.launch { preferences.setRetention(retention.copy(enabled = enabled)) }
                        },
                    )
                }
            }
            if (retention.enabled) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                amountDraft = digits
                                val amount = digits.toIntOrNull()
                                if (amount != null && amount in 1..PreviewRetention.MAX_AMOUNT && amount != retention.amount) {
                                    scope.launch { preferences.setRetention(retention.copy(amount = amount)) }
                                }
                            },
                            modifier = Modifier.width(120.dp),
                            label = { Text(stringResource(R.string.link_preview_age_amount)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        IconChoiceRow(
                            choices = PreviewAgeUnit.entries.map { unit ->
                                IconChoice(
                                    icon = ageUnitIcon(unit),
                                    label = ageUnitLabel(unit),
                                    selected = retention.unit == unit,
                                    onClick = {
                                        scope.launch {
                                            preferences.setRetention(retention.copy(unit = unit))
                                        }
                                    },
                                )
                            },
                        )
                    }
                }
                item {
                    Text(
                        text = ageSummary(retention.amount, retention.unit),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.link_preview_purge_body),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Button(
                    onClick = { confirmPurge = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.link_preview_purge))
                }
            }
        }
    }
    if (confirmPurge) {
        AlertDialog(
            onDismissRequest = { confirmPurge = false },
            title = { Text(stringResource(R.string.link_preview_purge)) },
            text = {
                Text(
                    stringResource(
                        if (retention.enabled) {
                            R.string.link_preview_purge_confirm_aged
                        } else {
                            R.string.link_preview_purge_confirm
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmPurge = false
                        scope.launch { store.purge() }
                    },
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPurge = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        style = SectionHeader,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun tapLabel(action: LinkTapAction): String = stringResource(
    when (action) {
        LinkTapAction.OPEN -> R.string.link_tap_open
        LinkTapAction.COPY -> R.string.link_tap_copy
        LinkTapAction.ASK -> R.string.link_tap_ask
    },
)

private data class IconChoice(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun IconChoiceRow(choices: List<IconChoice>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        choices.forEach { choice ->
            IconChoiceTile(
                choice = choice,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun IconChoiceTile(choice: IconChoice, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val border = if (choice.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val tint = if (choice.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier
            .clip(shape)
            .border(width = if (choice.selected) 2.dp else 1.dp, color = border, shape = shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.RadioButton, onClick = choice.onClick)
            .semantics { selected = choice.selected }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = choice.icon,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = tint,
        )
        Text(
            text = choice.label,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun tapIcon(action: LinkTapAction): ImageVector = when (action) {
    LinkTapAction.OPEN -> Icons.AutoMirrored.Filled.OpenInNew
    LinkTapAction.COPY -> Icons.Filled.ContentCopy
    LinkTapAction.ASK -> Icons.AutoMirrored.Filled.Help
}

private fun previewModeIcon(mode: LinkPreviewMode): ImageVector = when (mode) {
    LinkPreviewMode.ASK -> Icons.AutoMirrored.Filled.Help
    LinkPreviewMode.ALWAYS -> Icons.Filled.Visibility
    LinkPreviewMode.NEVER -> Icons.Filled.VisibilityOff
}

private fun ageUnitIcon(unit: PreviewAgeUnit): ImageVector = when (unit) {
    PreviewAgeUnit.DAY -> Icons.Filled.Today
    PreviewAgeUnit.WEEK -> Icons.Filled.DateRange
    PreviewAgeUnit.MONTH -> Icons.Filled.CalendarMonth
}

@Composable
private fun previewModeLabel(mode: LinkPreviewMode): String = stringResource(
    when (mode) {
        LinkPreviewMode.ASK -> R.string.link_preview_ask
        LinkPreviewMode.ALWAYS -> R.string.link_preview_always
        LinkPreviewMode.NEVER -> R.string.link_preview_never
    },
)

@Composable
private fun ageUnitLabel(unit: PreviewAgeUnit): String = stringResource(
    when (unit) {
        PreviewAgeUnit.DAY -> R.string.link_preview_age_days
        PreviewAgeUnit.WEEK -> R.string.link_preview_age_weeks
        PreviewAgeUnit.MONTH -> R.string.link_preview_age_months
    },
)

@Composable
private fun ageSummary(amount: Int, unit: PreviewAgeUnit): String {
    val name = when (unit) {
        PreviewAgeUnit.DAY -> R.plurals.link_preview_age_day
        PreviewAgeUnit.WEEK -> R.plurals.link_preview_age_week
        PreviewAgeUnit.MONTH -> R.plurals.link_preview_age_month
    }
    return pluralStringResource(name, amount, amount)
}

