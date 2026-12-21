package com.johnmanko.app.steamboat.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.data.prefs.LocationPreferences
import com.johnmanko.app.steamboat.data.prefs.LocationSettings
import com.johnmanko.app.steamboat.domain.MapProvider
import com.johnmanko.app.steamboat.ui.components.AppTopBar
import com.johnmanko.app.steamboat.ui.components.GlassScreenScaffold
import com.johnmanko.app.steamboat.ui.components.LocalGlassLook
import com.johnmanko.app.steamboat.ui.theme.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun LocationRoute(
    preferences: LocationPreferences,
    onBack: () -> Unit,
) {
    val settings by preferences.settings.collectAsStateWithLifecycle(LocationSettings())
    val scope = rememberCoroutineScope()
    val glass = LocalGlassLook.current
    GlassScreenScaffold(
        topBar = {
            AppTopBar(
                title = { Text(stringResource(R.string.location_title)) },
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glass) Modifier else Modifier.padding(padding)),
            contentPadding = if (glass) {
                PaddingValues(
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 8.dp,
                )
            } else {
                PaddingValues(vertical = 8.dp)
            },
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { scope.launch { preferences.setEnabled(!settings.enabled) } }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.location_share),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.location_share_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { enabled ->
                            scope.launch { preferences.setEnabled(enabled) }
                        },
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.location_map),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style = SectionHeader,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            item {
                MapProviderRow(
                    selected = settings.provider,
                    onSelect = { provider -> scope.launch { preferences.setProvider(provider) } },
                )
            }
        }
    }
}

@Composable
private fun MapProviderRow(selected: MapProvider, onSelect: (MapProvider) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
    ) {
        MapProvider.entries.forEach { provider ->
            MapProviderTile(
                provider = provider,
                selected = selected == provider,
                onClick = { onSelect(provider) },
                modifier = Modifier.size(112.dp),
            )
        }
    }
}

@Composable
private fun MapProviderTile(
    provider: MapProvider,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val labelColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val label = when (provider) {
        MapProvider.OPENSTREETMAP -> R.string.location_openstreetmap
        MapProvider.GOOGLE -> R.string.location_google
    }
    val logo = when (provider) {
        MapProvider.OPENSTREETMAP -> R.drawable.ic_logo_openstreetmap
        MapProvider.GOOGLE -> R.drawable.ic_logo_google_maps
    }
    Column(
        modifier
            .clip(shape)
            .border(width = if (selected) 2.dp else 1.dp, color = border, shape = shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(logo),
            contentDescription = null,
            modifier = Modifier.size(36.dp),
            tint = Color.Unspecified,
        )
        Text(
            text = stringResource(label),
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
