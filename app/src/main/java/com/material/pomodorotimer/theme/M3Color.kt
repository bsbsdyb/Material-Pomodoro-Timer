package com.material.pomodorotimer.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class ThemePreset(
    val name: String,
    val seed: Long,
    val secondary: Long,
    val tertiary: Long
)

const val DEFAULT_SEED: Long = 0xFFB5472E

val THEME_PRESETS: List<ThemePreset> = listOf(
    ThemePreset("番茄红", 0xFFB5472E, 0xFF7D5A50, 0xFF3E6B5C),
    ThemePreset("青瓷", 0xFF2F6F65, 0xFF4F635E, 0xFF7B5A32),
    ThemePreset("靛青", 0xFF3F5C9C, 0xFF59627A, 0xFF7C5670),
    ThemePreset("琥珀", 0xFF9A6412, 0xFF6E5E45, 0xFF4C6A55),
    ThemePreset("紫藤", 0xFF6B52A3, 0xFF635B73, 0xFF7A5866)
)

private const val ERROR_SEED: Long = 0xFFBA1A1A

data class SeedInfo(val h: Double, val c: Double)

/**
 * Generates Material 3 style tonal color schemes from an arbitrary ARGB seed.
 * The same algorithm powers the interactive outline; it is deterministic and needs no network.
 */
object M3Color {

    fun presetForSeed(seed: Long): ThemePreset? =
        THEME_PRESETS.firstOrNull { (it.seed and 0xFFFFFFFFL) == (seed and 0xFFFFFFFFL) }

    fun seedInfo(argb: Int): SeedInfo {
        val r = srgbToLinear(((argb shr 16) and 0xFF) / 255.0)
        val g = srgbToLinear(((argb shr 8) and 0xFF) / 255.0)
        val b = srgbToLinear((argb and 0xFF) / 255.0)
        val x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047
        val y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b)
        val z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) / 1.08883
        fun f(t: Double): Double = if (t > 0.008856) Math.cbrt(t) else 7.787 * t + 16.0 / 116.0
        val fx = f(x); val fy = f(y); val fz = f(z)
        val a = 500.0 * (fx - fy)
        val bb = 200.0 * (fy - fz)
        return SeedInfo(h = Math.toDegrees(atan2(bb, a)), c = hypot(a, bb))
    }

    private fun srgbToLinear(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun linearToSrgb(c: Double): Double =
        if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055

    private fun labToLinearRgb(l: Double, a: Double, b: Double): DoubleArray {
        val fy = (l + 16.0) / 116.0
        val fx = fy + a / 500.0
        val fz = fy - b / 200.0
        fun fi(t: Double): Double = if (t * t * t > 0.008856) t * t * t else (t - 16.0 / 116.0) / 7.787
        val x = fi(fx) * 0.95047
        val y = fi(fy)
        val z = fi(fz) * 1.08883
        return doubleArrayOf(
            3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
            -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
            0.0556434 * x - 0.2040259 * y + 1.0572252 * z
        )
    }

    fun tone(info: SeedInfo, tone: Int): Int {
        val t = tone.coerceIn(0, 100)
        val shape = 0.35 + 0.65 * sin(Math.PI * t / 100.0).coerceAtLeast(0.0).pow(0.8)
        var c = info.c * shape
        val rad = Math.toRadians(info.h)
        var rgb = labToLinearRgb(t.toDouble(), c * cos(rad), c * sin(rad))
        for (i in 0 until 26) {
            if (rgb.all { it >= -0.0005 && it <= 1.0005 }) break
            c *= 0.92
            rgb = labToLinearRgb(t.toDouble(), c * cos(rad), c * sin(rad))
        }
        val r = (linearToSrgb(rgb[0].coerceIn(0.0, 1.0)) * 255.0).roundToInt().coerceIn(0, 255)
        val g = (linearToSrgb(rgb[1].coerceIn(0.0, 1.0)) * 255.0).roundToInt().coerceIn(0, 255)
        val b = (linearToSrgb(rgb[2].coerceIn(0.0, 1.0)) * 255.0).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private data class PaletteSeeds(val primary: SeedInfo, val secondary: SeedInfo, val tertiary: SeedInfo)

    private fun paletteSeeds(seed: Long): PaletteSeeds {
        val preset = presetForSeed(seed)
        if (preset != null) {
            return PaletteSeeds(seedInfo(preset.seed.toInt()), seedInfo(preset.secondary.toInt()), seedInfo(preset.tertiary.toInt()))
        }
        val p = seedInfo(seed.toInt())
        val secondary = SeedInfo(h = p.h + 8.0, c = p.c.coerceIn(12.0, 18.0))
        val tertiary = SeedInfo(h = p.h + 60.0, c = p.c.coerceIn(16.0, 32.0))
        return PaletteSeeds(p, secondary, tertiary)
    }

    fun buildColorScheme(seed: Long, dark: Boolean): ColorScheme {
        val seeds = paletteSeeds(seed)
        val p = seeds.primary
        val s = seeds.secondary
        val q = seeds.tertiary
        val e = seedInfo(ERROR_SEED.toInt())
        val n = SeedInfo(h = p.h, c = 4.5)
        val nv = SeedInfo(h = p.h, c = 7.5)

        fun P(t: Int) = Color(tone(p, t))
        fun S(t: Int) = Color(tone(s, t))
        fun Q(t: Int) = Color(tone(q, t))
        fun E(t: Int) = Color(tone(e, t))
        fun N(t: Int) = Color(tone(n, t))
        fun NV(t: Int) = Color(tone(nv, t))

        return if (!dark) {
            val surface = N(98)
            lightColorScheme(
                primary = P(40), onPrimary = P(100), primaryContainer = P(90), onPrimaryContainer = P(10),
                inversePrimary = P(80),
                secondary = S(40), onSecondary = S(100), secondaryContainer = S(90), onSecondaryContainer = S(10),
                tertiary = Q(40), onTertiary = Q(100), tertiaryContainer = Q(90), onTertiaryContainer = Q(10),
                background = surface, onBackground = N(10),
                surface = surface, onSurface = N(10),
                surfaceVariant = NV(90), onSurfaceVariant = NV(30),
                surfaceTint = P(40),
                inverseSurface = N(20), inverseOnSurface = N(95),
                error = E(40), onError = E(100), errorContainer = E(90), onErrorContainer = E(10),
                outline = NV(50), outlineVariant = NV(80),
                scrim = Color(0xFF000000),
                surfaceBright = N(98), surfaceDim = N(87),
                surfaceContainerLowest = N(100), surfaceContainerLow = N(96), surfaceContainer = N(94),
                surfaceContainerHigh = N(92), surfaceContainerHighest = N(90)
            )
        } else {
            val surface = N(6)
            darkColorScheme(
                primary = P(80), onPrimary = P(20), primaryContainer = P(30), onPrimaryContainer = P(90),
                inversePrimary = P(40),
                secondary = S(80), onSecondary = S(20), secondaryContainer = S(30), onSecondaryContainer = S(90),
                tertiary = Q(80), onTertiary = Q(20), tertiaryContainer = Q(30), onTertiaryContainer = Q(90),
                background = surface, onBackground = N(90),
                surface = surface, onSurface = N(90),
                surfaceVariant = NV(30), onSurfaceVariant = NV(80),
                surfaceTint = P(80),
                inverseSurface = N(90), inverseOnSurface = N(20),
                error = E(80), onError = E(20), errorContainer = E(30), onErrorContainer = E(90),
                outline = NV(60), outlineVariant = NV(30),
                scrim = Color(0xFF000000),
                surfaceBright = N(24), surfaceDim = N(6),
                surfaceContainerLowest = N(4), surfaceContainerLow = N(10), surfaceContainer = N(12),
                surfaceContainerHigh = N(17), surfaceContainerHighest = N(22)
            )
        }
    }
}
