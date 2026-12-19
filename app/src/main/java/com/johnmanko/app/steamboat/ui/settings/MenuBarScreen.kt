package com.johnmanko.app.steamboat.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.prefs.MenuBarPreferences
import com.johnmanko.app.steamboat.data.prefs.MenuBarSize
import com.johnmanko.app.steamboat.data.prefs.WatermarkPreferences
import com.johnmanko.app.steamboat.data.themes.ActiveTheme
import com.johnmanko.app.steamboat.data.themes.BackgroundRender
import com.johnmanko.app.steamboat.data.themes.ThemeLibrary
import com.johnmanko.app.steamboat.data.themes.defaultBackgroundRender
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.ui.components.MessageMenuBar
import com.johnmanko.app.steamboat.ui.components.barHeight
import com.johnmanko.app.steamboat.ui.theme.SectionHeader
import com.johnmanko.app.steamboat.ui.theme.SystemDarkWash
import com.johnmanko.app.steamboat.ui.theme.SystemLightWash
import com.johnmanko.app.steamboat.ui.theme.ThemeWash
import com.johnmanko.app.steamboat.ui.theme.brush
import com.johnmanko.app.steamboat.ui.theme.rendered
import com.johnmanko.app.steamboat.ui.theme.themeWash
import com.johnmanko.app.steamboat.ui.theme.toPalette
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuBarRoute(
    preferences: MenuBarPreferences,
    watermark: WatermarkPreferences,
    themes: ThemeLibrary,
    onBack: () -> Unit,
) {
    val size by preferences.size.collectAsStateWithLifecycle(MenuBarSize.SMALL)
    val theme by themes.selection.collectAsStateWithLifecycle()
    val chosenRender by themes.backgroundRender.collectAsStateWithLifecycle(null as BackgroundRender?)
    val themeId = (theme as? ActiveTheme.Palette)?.theme?.themeId
    val background = chosenRender ?: defaultBackgroundRender(themeId)
    val scope = rememberCoroutineScope()
    val sample = remember {
        MessageEntity(
            conversationId = 0,
            body = "Hello",
            sentAt = 0,
            outgoing = true,
            status = MessageStatus.SENT,
            seen = true,
            providerKey = null,
        )
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = washContentColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.display_options_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.menu_bar_title),
                    style = SectionHeader,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.menu_bar_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(MenuBarSize.LARGE.barHeight()),
                contentAlignment = Alignment.Center,
            ) {
                MessageMenuBar(
                    message = sample,
                    selectedEmoji = null,
                    onReact = {},
                    onForward = {},
                    onPin = {},
                    onNote = {},
                    onCopy = {},
                    onRetry = {},
                    onMoreEmojis = {},
                    modifier = Modifier.widthIn(max = maxWidth),
                    size = size,
                    interactive = false,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val sliderState = rememberSliderState(
                    value = size.ordinal.toFloat(),
                    steps = MenuBarSize.entries.size - 2,
                    trackRange = 0f..MenuBarSize.entries.lastIndex.toFloat(),
                )
                val interaction = remember { MutableInteractionSource() }
                LaunchedEffect(size) {
                    val current = sliderState.value.roundToInt()
                    if (current != size.ordinal) sliderState.value = size.ordinal.toFloat()
                }
                Slider(
                    state = sliderState,
                    interactionSource = interaction,
                    onValueChange = { value ->
                        val next = MenuBarSize.entries[value.roundToInt().coerceIn(0, MenuBarSize.entries.lastIndex)]
                        scope.launch { preferences.setSize(next) }
                    },
                    thumb = {
                        SliderDefaults.Thumb(
                            interactionSource = interaction,
                            thumbSize = DpSize(20.dp, 20.dp),
                        )
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SizeLabel(R.string.menu_bar_small, size == MenuBarSize.SMALL)
                    SizeLabel(R.string.menu_bar_medium, size == MenuBarSize.MEDIUM)
                    SizeLabel(R.string.menu_bar_large, size == MenuBarSize.LARGE)
                }
            }
            val sourceWash = when (val current = theme) {
                is ActiveTheme.Palette -> current.theme.toPalette().themeWash()
                ActiveTheme.System -> if (isSystemInDarkTheme()) SystemDarkWash else SystemLightWash
            }
            BackgroundSection(background, sourceWash) { render ->
                scope.launch { themes.setBackgroundRender(render) }
            }
            WatermarkSection(watermark, themes)
        }
    }
}

@Composable
private fun BackgroundSection(
    selected: BackgroundRender,
    wash: ThemeWash,
    onSelect: (BackgroundRender) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.background_title),
            style = SectionHeader,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BackgroundChoices.forEach { render ->
                BackgroundChoice(
                    description = stringResource(render.label()),
                    wash = wash.rendered(render),
                    selected = selected == render,
                    onClick = { onSelect(render) },
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                )
            }
        }
    }
}

private val BackgroundChoices = listOf(
    BackgroundRender.NONE,
    BackgroundRender.GRADIENT,
    BackgroundRender.COLOR_ONE,
    BackgroundRender.COLOR_TWO,
)

private fun BackgroundRender.label(): Int = when (this) {
    BackgroundRender.NONE -> R.string.background_none
    BackgroundRender.GRADIENT -> R.string.background_gradient
    BackgroundRender.COLOR_ONE -> R.string.background_color_one
    BackgroundRender.COLOR_TWO -> R.string.background_color_two
    BackgroundRender.THEME -> R.string.background_theme
}

@Composable
private fun BackgroundChoice(
    description: String,
    wash: ThemeWash,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        modifier
            .clip(shape)
            .border(width = if (selected) 2.dp else 1.dp, color = border, shape = shape)
            .background(wash.brush())
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = description
            },
    )
}

@Composable
private fun SizeLabel(label: Int, selected: Boolean) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
