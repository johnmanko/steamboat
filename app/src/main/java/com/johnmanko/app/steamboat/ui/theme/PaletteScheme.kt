package com.johnmanko.app.steamboat.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

internal fun GoghPalette.isDarkUi(): Boolean = background.luminance() < 0.5f

internal fun GoghPalette.materialScheme(): ColorScheme {
    val darkUi = isDarkUi()
    val accent = accentColor()
    val secondary = ansi.drop(1).take(6).firstOrNull { it != accent } ?: ansi[6]
    val tertiary = ansi[2]
    val lift: (Float) -> Color = { amount ->
        if (darkUi) background.mix(Color.White, amount) else background.mix(Color.Black, amount)
    }
    val primaryContainer = background.mix(accent, if (darkUi) 0.34f else 0.22f)
    val secondaryContainer = background.mix(secondary, if (darkUi) 0.30f else 0.18f)
    val tertiaryContainer = background.mix(tertiary, if (darkUi) 0.30f else 0.18f)
    val error = ansi[1]
    val errorContainer = background.mix(error, if (darkUi) 0.38f else 0.20f)
    val onSurfaceVariant = background.mix(foreground, 0.72f)
    return if (darkUi) {
        darkColorScheme(
            primary = accent,
            onPrimary = accent.onContent(),
            primaryContainer = primaryContainer,
            onPrimaryContainer = primaryContainer.onContent(),
            inversePrimary = accent,
            secondary = secondary,
            onSecondary = secondary.onContent(),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = secondaryContainer.onContent(),
            tertiary = tertiary,
            onTertiary = tertiary.onContent(),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = tertiaryContainer.onContent(),
            background = background,
            onBackground = foreground,
            surface = lift(0.04f),
            onSurface = foreground,
            surfaceVariant = lift(0.12f),
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = accent,
            inverseSurface = foreground,
            inverseOnSurface = background,
            error = error,
            onError = error.onContent(),
            errorContainer = errorContainer,
            onErrorContainer = errorContainer.onContent(),
            outline = background.mix(foreground, 0.38f),
            outlineVariant = background.mix(foreground, 0.22f),
            scrim = Color.Black,
            surfaceBright = lift(0.16f),
            surfaceDim = background,
            surfaceContainerLowest = background,
            surfaceContainerLow = lift(0.04f),
            surfaceContainer = lift(0.07f),
            surfaceContainerHigh = lift(0.10f),
            surfaceContainerHighest = lift(0.14f),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = accent.onContent(),
            primaryContainer = primaryContainer,
            onPrimaryContainer = primaryContainer.onContent(),
            inversePrimary = accent,
            secondary = secondary,
            onSecondary = secondary.onContent(),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = secondaryContainer.onContent(),
            tertiary = tertiary,
            onTertiary = tertiary.onContent(),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = tertiaryContainer.onContent(),
            background = background,
            onBackground = foreground,
            surface = lift(0.02f),
            onSurface = foreground,
            surfaceVariant = lift(0.07f),
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = accent,
            inverseSurface = foreground,
            inverseOnSurface = background,
            error = error,
            onError = error.onContent(),
            errorContainer = errorContainer,
            onErrorContainer = errorContainer.onContent(),
            outline = background.mix(foreground, 0.28f),
            outlineVariant = background.mix(foreground, 0.14f),
            scrim = Color.Black,
            surfaceBright = background,
            surfaceDim = lift(0.08f),
            surfaceContainerLowest = Color.White.mix(background, 0.4f),
            surfaceContainerLow = lift(0.02f),
            surfaceContainer = lift(0.045f),
            surfaceContainerHigh = lift(0.07f),
            surfaceContainerHighest = lift(0.10f),
        )
    }
}

internal fun GoghPalette.themeWash(): ThemeWash {
    val swap = swappedColor()
    return ThemeWash(
        top = background,
        middle = background.mix(swap, GradientSecondShare),
        bottom = swap,
    ).readableWith(textCandidates())
}

/**
 * The other end of the page blend.
 * A colorful cursor is that color, as on Steamboat.
 * A gray cursor is replaced by a quieter palette color that sits with the background.
 */
private fun GoghPalette.swappedColor(): Color {
    if (cursor.chroma() >= 0.35f && contrastRatio(cursor, background) >= 1.8f) return cursor
    return calmColor() ?: accentColor()
}

/** A visible palette color that stays close to the background instead of jumping to the loudest swatch. */
private fun GoghPalette.calmColor(): Color? {
    val colors = ansi.drop(1).take(6)
    val visible = colors.filter { it.chroma() >= 0.12f && contrastRatio(it, background) >= 3f }
    val pool = visible.ifEmpty { colors.filter { contrastRatio(it, background) >= 1.6f } }.ifEmpty { colors }
    return pool.maxByOrNull { it.calmScore(background) }
}

private fun Color.calmScore(background: Color): Float {
    val chromaTerm = 1f - min(kotlin.math.abs(chroma() - 0.24f) / 0.50f, 1f)
    val hueTerm = if (background.chroma() >= 0.05f) {
        1f - hueDistance(this, background) / 180f
    } else {
        0.75f
    }
    val contrastTerm = 1f - min(kotlin.math.abs(contrastRatio(this, background) - 4f) / 6f, 1f)
    val shout = max(chroma() - 0.55f, 0f) * 1.4f
    return 0.42f * chromaTerm + 0.28f * hueTerm + 0.30f * contrastTerm - shout
}

private fun Color.isRed(): Boolean {
    if (chroma() < 0.28f) return false
    val hue = hueDegrees()
    return hue <= 22f || hue >= 338f
}

private fun hueDistance(first: Color, second: Color): Float {
    val distance = kotlin.math.abs(first.hueDegrees() - second.hueDegrees())
    return min(distance, 360f - distance)
}

private fun Color.hueDegrees(): Float {
    val highest = max(red, max(green, blue))
    val lowest = min(red, min(green, blue))
    val span = highest - lowest
    if (span == 0f) return 0f
    val sector = when (highest) {
        red -> ((green - blue) / span).mod(6f)
        green -> ((blue - red) / span) + 2f
        else -> ((red - green) / span) + 4f
    }
    return sector * 60f
}

internal fun GoghPalette.textCandidates(): List<Color> {
    val rest = ansi.asSequence()
        .filter { it != foreground && it != cursor && it.chroma() >= 0.15f }
        .sortedByDescending { it.chroma() }
        .toList()
    return (listOf(foreground, cursor) + rest).distinct()
}

internal fun GoghPalette.contrastInk(wash: ThemeWash = themeWash()): Color =
    readableInk(textCandidates(), wash)

internal fun readableInk(candidates: List<Color>, wash: ThemeWash): Color {
    val pool = (candidates + LightInk + DarkInk).distinct()
    return pool.firstOrNull { it.minOn(wash) >= Readable }
        ?: pool.maxBy { it.minOn(wash) }
}

/**
 * Keeps a page color when some ink already reads on every stop.
 * Otherwise shifts the stops that fail, preserving hue, until the strongest ink reads.
 */
internal fun ThemeWash.readableWith(candidates: List<Color>): ThemeWash {
    val pool = (candidates + LightInk + DarkInk).distinct()
    if (pool.any { it.minOn(this) >= Readable }) return this
    val ink = if (LightInk.minOn(this) >= DarkInk.minOn(this)) LightInk else DarkInk
    val fittedTop = top.untilReadable(ink)
    val fittedBottom = bottom.untilReadable(ink)
    val fittedMiddle = fittedTop.mix(fittedBottom, GradientSecondShare).untilReadable(ink)
    return ThemeWash(fittedTop, fittedMiddle, fittedBottom)
}

internal fun ColorScheme.withContrastText(wash: ThemeWash, candidates: List<Color>): ColorScheme {
    val ink = readableInk(candidates, wash)
    val accent = (candidates + primary).firstOrNull { it.minOn(wash) >= Readable && it.chroma() >= 0.08f }
        ?: ink
    return copy(
        primary = accent,
        onPrimary = accent.onContent(),
        onBackground = ink,
        onSurface = ink,
        onSurfaceVariant = ink.quietOn(wash),
    )
}

private val LightInk = Color(0xFFF7F4EF)
private val DarkInk = Color(0xFF1C1917)

private const val Readable = 4.5f

private fun Color.minOn(wash: ThemeWash): Float = minOf(
    contrastRatio(this, wash.top),
    contrastRatio(this, wash.middle),
    contrastRatio(this, wash.bottom),
)

private fun Color.untilReadable(ink: Color): Color {
    if (contrastRatio(ink, this) >= Readable) return this
    val anchor = if (ink.luminance() >= luminance()) Color.Black else Color.White
    var color = this
    repeat(24) {
        if (contrastRatio(ink, color) >= Readable) return color
        color = color.mix(anchor, 0.16f)
    }
    return if (contrastRatio(ink, color) >= Readable) color else anchor
}

private fun Color.quietOn(wash: ThemeWash): Color {
    val amounts = listOf(0.32f, 0.2f, 0.1f, 0f)
    return amounts.firstNotNullOfOrNull { amount ->
        val color = mix(wash.middle, amount)
        color.takeIf { it.minOn(wash) >= Readable }
    } ?: this
}

internal fun GoghPalette.toPastel(): PastelTokens {
    val darkUi = isDarkUi()
    val accent = accentColor()
    val incomingTint = ansi.drop(1).take(6).firstOrNull { it != accent && !it.isRed() }
        ?: ansi.drop(1).take(6).firstOrNull { it != accent }
        ?: ansi[4]
    val outgoing = (if (darkUi) background.mix(accent, 0.72f) else background.mix(accent, 0.78f)).readableField()
    val incoming = (if (darkUi) background.mix(incomingTint, 0.38f) else background.mix(incomingTint, 0.22f)).readableField()
    return PastelTokens(
        outgoing = outgoing.first,
        onOutgoing = outgoing.second,
        incoming = incoming.first,
        onIncoming = incoming.second,
        avatars = avatarColors(ansi.drop(1).take(6)),
    )
}

private fun GoghPalette.accentColor(): Color {
    return calmColor() ?: ansi.drop(1).take(6).maxBy { color ->
        val ratio = contrastRatio(color, background)
        color.chroma() * if (ratio >= 1.6f) 1f else 0.2f
    }
}

/**
 * Avatar fills stay on the theme colors, with a small hue and lightness shift
 * so two contacts can differ without leaving that theme's range.
 */
internal fun avatarColors(sources: List<Color>): List<Color> =
    sources.flatMap { source ->
        listOf(
            source,
            source.shiftWithinTheme(hue = AvatarHueShift, light = AvatarLightShift),
            source.shiftWithinTheme(hue = -AvatarHueShift, light = -AvatarLightShift),
        )
    }.map { it.readableField().first }.distinct()

private const val AvatarHueShift = 8f
private const val AvatarLightShift = 0.045f
private const val AvatarHueLimit = 10f
private const val AvatarLightLimit = 0.06f

private fun Color.shiftWithinTheme(hue: Float, light: Float): Color {
    val hsl = toHsl()
    val hueShift = hue.coerceIn(-AvatarHueLimit, AvatarHueLimit)
    val lightShift = light.coerceIn(-AvatarLightLimit, AvatarLightLimit)
    val nextHue = if (hsl.saturation < 0.08f) hsl.hue else (hsl.hue + hueShift).mod(360f)
    val nextLight = (hsl.lightness + lightShift).coerceIn(0.12f, 0.88f)
    return hslColor(nextHue, hsl.saturation, nextLight)
}

private data class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

private fun Color.toHsl(): Hsl {
    val highest = max(red, max(green, blue))
    val lowest = min(red, min(green, blue))
    val lightness = (highest + lowest) / 2f
    val span = highest - lowest
    if (span == 0f) return Hsl(0f, 0f, lightness)
    val saturation = if (lightness > 0.5f) span / (2f - highest - lowest) else span / (highest + lowest)
    return Hsl(hueDegrees(), saturation, lightness)
}

private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    if (saturation == 0f) return Color(lightness, lightness, lightness)
    val chroma = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
    val sector = (hue.mod(360f)) / 60f
    val second = chroma * (1f - kotlin.math.abs(sector.mod(2f) - 1f))
    val (r, g, b) = when (sector.toInt()) {
        0 -> Triple(chroma, second, 0f)
        1 -> Triple(second, chroma, 0f)
        2 -> Triple(0f, chroma, second)
        3 -> Triple(0f, second, chroma)
        4 -> Triple(second, 0f, chroma)
        else -> Triple(chroma, 0f, second)
    }
    val match = lightness - chroma / 2f
    return Color(r + match, g + match, b + match)
}

fun Color.onContent(): Color =
    if (contrastRatio(LightInk, this) >= contrastRatio(DarkInk, this)) LightInk else DarkInk

/** Nudges a bubble color, keeping its hue, until light or dark text clears the page. */
private fun Color.readableField(): Pair<Color, Color> {
    var fill = this
    var ink = fill.onContent()
    var guard = 0
    while (contrastRatio(ink, fill) < Readable && guard < 16) {
        val anchor = if (ink.luminance() >= fill.luminance()) Color.Black else Color.White
        fill = fill.mix(anchor, 0.14f)
        ink = fill.onContent()
        guard++
    }
    return fill to ink
}

/** Push a theme color slightly off the page color so a name reads stronger. */
fun Color.strongerOn(
    field: Color,
    surfaces: List<Color> = listOf(field),
    amount: Float = 0.2f,
): Color {
    val toward = if (field.luminance() < 0.5f) Color.White else Color.Black
    val pushed = mix(toward, amount)
    return if (surfaces.minOf { contrastRatio(pushed, it) } >= Readable) pushed else this
}

/** Pull a theme color toward the page so an excerpt or time sits back, without losing the ink. */
fun Color.quieterOn(
    field: Color,
    surfaces: List<Color> = listOf(field),
    amount: Float = 0.4f,
): Color {
    val amounts = listOf(amount, 0.24f, 0.12f, 0f)
    return amounts.firstNotNullOfOrNull { step ->
        val color = mix(field, step)
        color.takeIf { surfaces.minOf { contrastRatio(color, it) } >= Readable }
    } ?: this
}

private fun Color.mix(other: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = 1f,
    )
}

private fun Color.chroma(): Float = max(red, max(green, blue)) - min(red, min(green, blue))

internal fun contrastRatio(a: Color, b: Color): Float {
    val l1 = a.luminance() + 0.05f
    val l2 = b.luminance() + 0.05f
    return if (l1 > l2) l1 / l2 else l2 / l1
}
