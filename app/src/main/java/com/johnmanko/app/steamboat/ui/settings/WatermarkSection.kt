package com.johnmanko.app.steamboat.ui.settings

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.prefs.WatermarkFit
import com.johnmanko.app.steamboat.data.prefs.WatermarkPreferences
import com.johnmanko.app.steamboat.data.prefs.WatermarkSettings
import com.johnmanko.app.steamboat.data.themes.ResolvedWatermark
import com.johnmanko.app.steamboat.data.themes.ThemeLibrary
import com.johnmanko.app.steamboat.data.themes.ThemeWatermark
import com.johnmanko.app.steamboat.data.themes.resolveWatermark
import com.johnmanko.app.steamboat.data.themes.watermarks
import com.johnmanko.app.steamboat.ui.components.WatermarkLayer
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WatermarkSection(preferences: WatermarkPreferences, themes: ThemeLibrary) {
    val settings by preferences.settings.collectAsStateWithLifecycle(WatermarkSettings())
    val active by themes.selection.collectAsStateWithLifecycle(themes.selection.value)
    val scope = rememberCoroutineScope()
    val marks = active.watermarks()
    val hasPicture = resolveWatermark(settings, marks) != ResolvedWatermark.None
    val selectedThemeId = selectedThemeId(settings, marks)
    val customSelected = settings.useCustom && !settings.customPath.isNullOrBlank()
    var confirmRemove by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { preferences.setImage(uri) }
    }
    val (screenWidth, screenHeight) = screenPixels(LocalContext.current)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.watermark_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.watermark_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { scope.launch { preferences.setEnabled(!settings.enabled) } },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.watermark_enable),
                style = MaterialTheme.typography.bodyLarge,
            )
            Switch(
                checked = settings.enabled,
                onCheckedChange = { enabled -> scope.launch { preferences.setEnabled(enabled) } },
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val count = marks.size + 1
            val spacing = 8.dp
            val tile = minOf(88.dp, (maxWidth - spacing * (count - 1)) / count)
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                marks.forEach { mark ->
                    PictureTile(
                        modifier = Modifier.size(tile),
                        selected = selectedThemeId == mark.id,
                        picture = ResolvedWatermark.Asset(mark.asset),
                        description = mark.name,
                        onClick = {
                            scope.launch {
                                if (selectedThemeId == mark.id) preferences.clearSelection()
                                else preferences.selectThemeImage(mark.id)
                            }
                        },
                    )
                }
                val customPath = settings.customPath
                if (customPath.isNullOrBlank()) {
                    AddPictureTile(
                        modifier = Modifier.size(tile),
                        onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    )
                } else {
                    PictureTile(
                        modifier = Modifier.size(tile),
                        selected = customSelected,
                        picture = ResolvedWatermark.File(customPath),
                        description = stringResource(R.string.watermark_yours),
                        onClick = {
                            if (customSelected) confirmRemove = true
                            else scope.launch { preferences.selectCustom() }
                        },
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.watermark_size, screenWidth, screenHeight),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val labelColor = if (hasPicture) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.watermark_strength),
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
            )
            Text(
                text = stringResource(R.string.watermark_strength_value, settings.shownOpacity()),
                style = MaterialTheme.typography.labelLarge,
                color = if (hasPicture) MaterialTheme.colorScheme.primary else labelColor,
            )
        }
        OpacitySlider(
            percent = settings.shownOpacity(),
            enabled = hasPicture,
            onChange = { percent -> scope.launch { preferences.setOpacity(percent) } },
        )
        ChoiceDropdown(
            label = stringResource(R.string.watermark_fit_label),
            value = stringResource(settings.fit.label()),
            options = WatermarkFit.entries.map { stringResource(it.label()) },
            enabled = hasPicture,
            onSelect = { index -> scope.launch { preferences.setFit(WatermarkFit.entries[index]) } },
        )
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(stringResource(R.string.watermark_remove_title)) },
            text = { Text(stringResource(R.string.watermark_remove_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemove = false
                        scope.launch { preferences.removeCustom() }
                    },
                ) {
                    Text(stringResource(R.string.watermark_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun PictureTile(
    picture: ResolvedWatermark,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        modifier
            .clip(shape)
            .border(width = if (selected) 2.dp else 1.dp, color = border, shape = shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        WatermarkLayer(
            picture = picture,
            fit = WatermarkFit.FIT_WIDTH,
            contain = true,
            alpha = 1f,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun AddPictureTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = stringResource(R.string.watermark_add),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceDropdown(
    label: String,
    value: String,
    options: List<String>,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpacitySlider(percent: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    val sliderState = rememberSliderState(
        value = percent.toFloat(),
        steps = WatermarkSettings.MAX_OPACITY - WatermarkSettings.MIN_OPACITY - 1,
        trackRange = WatermarkSettings.MIN_OPACITY.toFloat()..WatermarkSettings.MAX_OPACITY.toFloat(),
    )
    val interaction = remember { MutableInteractionSource() }
    LaunchedEffect(percent) {
        val current = sliderState.value.roundToInt()
        if (current != percent) sliderState.value = percent.toFloat()
    }
    Slider(
        state = sliderState,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        interactionSource = interaction,
        onValueChange = { value ->
            if (!enabled) return@Slider
            onChange(value.roundToInt().coerceIn(WatermarkSettings.MIN_OPACITY, WatermarkSettings.MAX_OPACITY))
        },
        thumb = {
            SliderDefaults.Thumb(
                interactionSource = interaction,
                enabled = enabled,
                thumbSize = DpSize(20.dp, 20.dp),
            )
        },
    )
}

private fun screenPixels(context: Context): Pair<Int, Int> {
    val manager = context.getSystemService(WindowManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bounds = manager.maximumWindowMetrics.bounds
        return bounds.width() to bounds.height()
    }
    val metrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    manager.defaultDisplay.getRealMetrics(metrics)
    return metrics.widthPixels to metrics.heightPixels
}

private fun selectedThemeId(settings: WatermarkSettings, marks: List<ThemeWatermark>): String? {
    if (settings.cleared || settings.useCustom) return null
    val id = settings.themeImageId
    if (id != null) return marks.firstOrNull { it.id == id }?.id
    return marks.firstOrNull { it.default }?.id
}

private fun WatermarkFit.label(): Int = when (this) {
    WatermarkFit.NONE -> R.string.watermark_no_resize
    WatermarkFit.FIT_WIDTH -> R.string.watermark_fit_width
    WatermarkFit.FIT_HEIGHT -> R.string.watermark_fit_height
    WatermarkFit.FILL -> R.string.watermark_fill
}
