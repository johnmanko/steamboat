package com.johnmanko.app.steamboat.ui.components

import android.annotation.SuppressLint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.ui.theme.LocalThemeWash
import com.johnmanko.app.steamboat.ui.theme.washContentColor
import com.johnmanko.app.steamboat.ui.theme.washTopBarColors

/** API 37.2, where [View.setBackdropRenderEffect] is public. */
const val GlassLookSdkFull = 3_700_002

val LocalGlassLook = staticCompositionLocalOf { false }

fun glassLookSupported(
    sdkInt: Int = Build.VERSION.SDK_INT,
    sdkIntFull: Int = if (Build.VERSION.SDK_INT >= 36) Build.VERSION.SDK_INT_FULL else 0,
): Boolean = sdkInt > 37 || (sdkInt == 37 && sdkIntFull >= GlassLookSdkFull)

@SuppressLint("NewApi")
@Composable
fun GlassBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tint = LocalThemeWash.current.middle.copy(alpha = 0.46f)
    val radiusPx = with(LocalDensity.current) { 28.dp.toPx() }
    Box(modifier.fillMaxWidth()) {
        if (glassLookSupported()) {
            AndroidView(
                modifier = Modifier.matchParentSize(),
                factory = { context ->
                    View(context).apply {
                        isClickable = false
                        isFocusable = false
                        setBackdropRenderEffect(
                            RenderEffect.createBlurEffect(
                                radiusPx,
                                radiusPx,
                                Shader.TileMode.MIRROR,
                            ),
                        )
                    }
                },
                update = { view ->
                    view.setBackgroundColor(tint.toArgb())
                },
            )
        }
        content()
    }
}

@Composable
fun GlassOrPlain(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (enabled) {
        GlassBar(modifier, content)
    } else {
        Box(modifier.fillMaxWidth(), content = content)
    }
}

/** Header insets match the footer: the bar reaches the screen edge, and the content clears the system bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val glass = LocalGlassLook.current
    TopAppBar(
        title = title,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        actions = actions,
        windowInsets = if (glass) WindowInsets(0, 0, 0, 0) else WindowInsets.statusBars,
        colors = washTopBarColors(),
    )
}

@Composable
fun GlassScreenScaffold(
    topBar: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val glass = LocalGlassLook.current
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = washContentColor(),
        topBar = { if (!glass) topBar() },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            content(if (glass) PaddingValues(top = headerHeight, bottom = padding.calculateBottomPadding()) else padding)
            if (glass) {
                GlassBar(
                    Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
                ) {
                    Box(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                        topBar()
                    }
                }
            }
        }
    }
}
