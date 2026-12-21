package com.johnmanko.app.steamboat

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.johnmanko.app.steamboat.SteamboatApp
import com.johnmanko.app.steamboat.data.prefs.WatermarkSettings
import com.johnmanko.app.steamboat.data.themes.ActiveTheme
import com.johnmanko.app.steamboat.data.themes.BackgroundRender
import com.johnmanko.app.steamboat.data.themes.ResolvedWatermark
import com.johnmanko.app.steamboat.data.themes.defaultBackgroundRender
import com.johnmanko.app.steamboat.data.themes.resolveWatermark
import com.johnmanko.app.steamboat.data.themes.watermarks
import com.johnmanko.app.steamboat.ui.components.LocalGlassLook
import com.johnmanko.app.steamboat.ui.components.WatermarkLayer
import com.johnmanko.app.steamboat.ui.components.glassLookSupported
import com.johnmanko.app.steamboat.ui.nav.SteamboatNavHost
import com.johnmanko.app.steamboat.ui.theme.LocalThemeWash
import com.johnmanko.app.steamboat.ui.theme.SteamboatTheme
import com.johnmanko.app.steamboat.ui.theme.brush

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SteamboatApp
        app.handleIntent(intent)
        setContent {
            val themes = app.graph.themes
            val theme by themes.selection.collectAsStateWithLifecycle(themes.selection.value)
            val watermark by app.graph.watermark.settings.collectAsStateWithLifecycle(WatermarkSettings())
            val glassPreferred by app.graph.glassLook.enabled.collectAsStateWithLifecycle(true)
            val glassOn = glassLookSupported() && glassPreferred
            val chosenRender by themes.backgroundRender
                .collectAsStateWithLifecycle(null as BackgroundRender?)
            val themeId = (theme as? ActiveTheme.Palette)?.theme?.themeId
            val background = chosenRender ?: defaultBackgroundRender(themeId)
            SteamboatTheme(theme = theme, systemDark = isSystemInDarkTheme(), background = background) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LocalThemeWash.current.brush()),
                ) {
                    val picture = resolveWatermark(watermark, theme.watermarks())
                    if (watermark.enabled && picture != ResolvedWatermark.None) {
                        WatermarkLayer(
                            picture = picture,
                            fit = watermark.fit,
                            alpha = watermark.opacityFraction(),
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    CompositionLocalProvider(LocalGlassLook provides glassOn) {
                        SteamboatNavHost(app.graph)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as SteamboatApp).syncExternalMessages()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        (application as SteamboatApp).handleIntent(intent)
    }
}
