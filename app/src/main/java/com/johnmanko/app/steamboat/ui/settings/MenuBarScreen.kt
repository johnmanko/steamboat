package com.johnmanko.app.steamboat.ui.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.db.MessageEntity
import com.johnmanko.app.steamboat.data.prefs.MenuBarPreferences
import com.johnmanko.app.steamboat.data.prefs.MenuBarSize
import com.johnmanko.app.steamboat.data.prefs.WatermarkPreferences
import com.johnmanko.app.steamboat.data.themes.ThemeLibrary
import com.johnmanko.app.steamboat.domain.MessageStatus
import com.johnmanko.app.steamboat.ui.components.MessageMenuBar
import com.johnmanko.app.steamboat.ui.components.barHeight
import com.johnmanko.app.steamboat.ui.theme.SectionHeader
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
            WatermarkSection(watermark, themes)
        }
    }
}

@Composable
private fun SizeLabel(label: Int, selected: Boolean) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
