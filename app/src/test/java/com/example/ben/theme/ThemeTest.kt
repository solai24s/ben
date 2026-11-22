package com.example.ben.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    @Test
    fun contrastOfBlackAndWhiteIs21() {
        assertEquals(21f, contrast(Color.White, Color.Black), 0.01f)
        assertEquals(21f, contrast(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrast(Color.Red, Color.Red), 0.001f)
    }

    @Test
    fun bestOnPicksTheReadableOne() {
        assertEquals(Color.Black, bestOn(Color.White))
        assertEquals(Color.White, bestOn(Color.Black))
        assertEquals(Color.White, bestOn(Color(0xFF2F61E8)))
    }

    /** spec_custom §5.2/§16: future colour tweaks can't quietly make a built-in unreadable. */
    @Test
    fun everyBuiltInVariantIsReadable() {
        BuiltInThemes.forEach { family ->
            listOf("light" to family.light, "dark" to family.dark).forEach { (name, c) ->
                val label = "${family.name} $name"
                assertTrue("$label text/background", contrast(c.text, c.background) >= 4.5f)
                assertTrue("$label text/surface", contrast(c.text, c.surface) >= 4.5f)
                assertTrue("$label subtext/background", contrast(c.subtext, c.background) >= 4.5f)
                assertTrue("$label highlight/background", contrast(c.highlight, c.background) >= 3f)
            }
        }
    }

    @Test
    fun derivationForClassic() {
        val classic = BuiltInThemes.first { it.id == CLASSIC_ID }
        val dark = colorSchemeOf(classic.dark, dark = true)
        assertEquals(classic.dark.surface, dark.surfaceContainer)
        assertEquals(bestOn(classic.dark.highlight), dark.onPrimary)
        assertTrue(dark.surfaceContainerHigh.luminance() > classic.dark.surface.luminance())
        val light = colorSchemeOf(classic.light, dark = false)
        assertTrue(light.surfaceContainerHigh.luminance() < classic.light.surface.luminance())
    }

    @Test
    fun modeResolution() {
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true))
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = false))
        assertTrue(ThemeMode.DARK.isDark(systemDark = true))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
    }

    /** Owner (T1): a missing family shows as Classic (the default); Dynamic only when picked. */
    @Test
    fun missingFamilyIsClassic() {
        assertEquals(CLASSIC_ID, ThemeRepository.resolve("no-such-id", "")?.id)
        assertEquals(null, ThemeRepository.resolve(DYNAMIC_ID, ""))
        assertEquals("forest", ThemeRepository.resolve("forest", "")?.id)
        assertEquals(CLASSIC_ID, ThemeRepository.shownId("deleted-custom-id", ""))
    }

    @Test
    fun aCopyIsCustomWithANewIdAndAShortName() {
        val forest = BuiltInThemes.first { it.id == "forest" }
        val copy = ThemeRepository.copyOf(forest, "  A really very long theme name  ")
        assertFalse(copy.builtIn)
        assertTrue(copy.id != forest.id)
        assertEquals(ThemeRepository.MAX_NAME, copy.name.length)
        assertEquals(forest.light, copy.light)
        assertEquals(forest.dark, copy.dark)
    }
}
