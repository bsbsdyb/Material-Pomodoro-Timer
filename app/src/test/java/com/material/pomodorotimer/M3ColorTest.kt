package com.material.pomodorotimer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.material.pomodorotimer.theme.DEFAULT_SEED
import com.material.pomodorotimer.theme.M3Color
import com.material.pomodorotimer.theme.THEME_PRESETS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class M3ColorTest {

    private fun channelToLinear(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channelToLinear(color.red) + 0.7152 * channelToLinear(color.green) + 0.0722 * channelToLinear(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun assertSchemeContrast(seed: Long, dark: Boolean) {
        val s = M3Color.buildColorScheme(seed, dark)
        val pairs = listOf(
            "primary/onPrimary" to (s.primary to s.onPrimary),
            "primaryContainer" to (s.primaryContainer to s.onPrimaryContainer),
            "secondaryContainer" to (s.secondaryContainer to s.onSecondaryContainer),
            "tertiaryContainer" to (s.tertiaryContainer to s.onTertiaryContainer),
            "surface/onSurface" to (s.surface to s.onSurface),
            "surfaceLow/onSurface" to (s.surfaceContainerLow to s.onSurface),
            "surfaceHigh/onSurface" to (s.surfaceContainerHigh to s.onSurface),
            "onSurfaceVariant on highest" to (s.surfaceContainerHighest to s.onSurfaceVariant),
            "error/onError" to (s.error to s.onError),
            "errorContainer" to (s.errorContainer to s.onErrorContainer),
            "inverseSurface" to (s.inverseSurface to s.inverseOnSurface)
        )
        for ((name, pair) in pairs) {
            val ratio = contrast(pair.first, pair.second)
            assertTrue("$name contrast $ratio < 4.5 for seed=${seed.toString(16)} dark=$dark", ratio >= 4.5)
        }
    }

    @Test
    fun defaultSeedMatchesApprovedOutlinePalette() {
        val light = M3Color.buildColorScheme(DEFAULT_SEED, false)
        val dark = M3Color.buildColorScheme(DEFAULT_SEED, true)
        assertEquals(0xFFA43B24.toInt(), light.primary.toArgb())
        assertEquals(0xFFFDDBD2.toInt(), light.primaryContainer.toArgb())
        assertEquals(0xFFFDF8F7.toInt(), light.surface.toArgb())
        assertEquals(0xFFFEB5A1.toInt(), dark.primary.toArgb())
        assertEquals(0xFFFDDBD2.toInt(), dark.onPrimaryContainer.toArgb())
    }

    @Test
    fun allPresetsMeetContrastInLightAndDark() {
        for (preset in THEME_PRESETS) {
            assertSchemeContrast(preset.seed, false)
            assertSchemeContrast(preset.seed, true)
        }
    }

    @Test
    fun arbitrarySeedGeneratesReadableSchemes() {
        val seeds = listOf(0xFF12AB34L, 0xFFE91E63L, 0xFF00BCD4L, 0xFF8A8A8AL, 0xFFFFEB3BL)
        for (seed in seeds) {
            assertSchemeContrast(seed, false)
            assertSchemeContrast(seed, true)
        }
    }

    @Test
    fun customSeedIsNotMistakenForPreset() {
        assertEquals(null, M3Color.presetForSeed(0xFF123456L))
        assertEquals("番茄红", M3Color.presetForSeed(DEFAULT_SEED)?.name)
    }
}
