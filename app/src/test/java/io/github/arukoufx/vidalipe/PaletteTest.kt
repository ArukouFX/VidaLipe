package io.github.arukoufx.vidalipe

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.arukoufx.vidalipe.ui.Palette
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun `todo texto cumple el contraste de 4,5 a 1 en las dos paletas`() {
        for (scheme in listOf(Palette.neon, Palette.soft)) Palette.textPairs(scheme).forEach { (text, background) ->
            val ratio = contrast(text, background)
            assertTrue("$text sobre $background: $ratio", ratio >= 4.5)
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val light = maxOf(a.luminance(), b.luminance()) + 0.05
        val dark = minOf(a.luminance(), b.luminance()) + 0.05
        return light / dark
    }
}
