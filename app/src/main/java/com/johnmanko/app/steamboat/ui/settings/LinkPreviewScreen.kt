package com.johnmanko.app.steamboat.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
                SettingDropdown(
                    label = stringResource(R.string.link_tap),
                    value = tapLabel(tap),
                    options = LinkTapAction.entries.map { tapLabel(it) },
                    onSelect = { index ->
                        scope.launch { preferences.setTap(LinkTapAction.entries[index]) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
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
                SettingDropdown(
                    label = stringResource(R.string.link_preview_mode),
                    value = previewModeLabel(mode),
                    options = LinkPreviewMode.entries.map { previewModeLabel(it) },
                    onSelect = { index ->
                        scope.launch { preferences.setMode(LinkPreviewMode.entries[index]) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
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
                        SettingDropdown(
                            label = stringResource(R.string.link_preview_age_unit),
                            value = ageUnitLabel(retention.unit),
                            options = PreviewAgeUnit.entries.map { ageUnitLabel(it) },
                            onSelect = { index ->
                                scope.launch {
                                    preferences.setRetention(retention.copy(unit = PreviewAgeUnit.entries[index]))
                                }
                            },
                            modifier = Modifier.weight(1f),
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
                Text(
                    text = stringResource(R.string.link_preview_purge),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmPurge = true }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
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
        style = MaterialTheme.typography.titleSmall,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEachIndexed { index, choice ->
                DropdownMenuItem(
                    text = { Text(choice) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                )
            }
        }
    }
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

