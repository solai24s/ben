package com.example.ben.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

/**
 * The families on offer and the custom-theme JSON (spec_custom §8). The settings themselves
 * (mode, selected family id, the JSON string) live in AppPrefs, Ben's one settings file; this
 * turns them into families.
 */
object ThemeRepository {

    /** At most this many custom themes (spec_custom §8). */
    const val MAX_CUSTOM = 20

    private var lastJson: String? = null
    private var lastParsed: List<ThemeFamily> = emptyList()

    /** The custom families saved in [json], oldest first. Bad data never crashes (it's skipped). */
    @Synchronized
    fun customFamilies(json: String): List<ThemeFamily> {
        if (json != lastJson) {
            lastParsed = parseCustom(json)
            lastJson = json
        }
        return lastParsed
    }

    /** The built-ins, then the custom families (Dynamic is separate: it has no stored colours). */
    fun families(customJson: String): List<ThemeFamily> = BuiltInThemes + customFamilies(customJson)

    /** The family for [id], or null for Dynamic (also when [id] no longer exists). */
    fun find(id: String, customJson: String): ThemeFamily? =
        if (id == DYNAMIC_ID) null else families(customJson).find { it.id == id }

    fun parseCustom(json: String): List<ThemeFamily> {
        if (json.isBlank()) return emptyList()
        val themes = runCatching { JSONObject(json).getJSONArray("themes") }.getOrNull() ?: return emptyList()
        return (0 until themes.length()).mapNotNull { i ->
            runCatching {
                val o = themes.getJSONObject(i)
                ThemeFamily(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    builtIn = false,
                    light = colorsFrom(o.getJSONObject("light")),
                    dark = colorsFrom(o.getJSONObject("dark")),
                )
            }.getOrNull()
        }.take(MAX_CUSTOM)
    }

    fun toJson(custom: List<ThemeFamily>): String {
        val themes = JSONArray()
        custom.forEach { f ->
            themes.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("light", colorsTo(f.light))
                    .put("dark", colorsTo(f.dark)),
            )
        }
        return JSONObject().put("version", 1).put("themes", themes).toString()
    }

    private fun colorsFrom(o: JSONObject) = ThemeColors(
        background = hex(o.getString("background")),
        surface = hex(o.getString("surface")),
        highlight = hex(o.getString("highlight")),
        text = hex(o.getString("text")),
        subtext = hex(o.getString("subtext")),
        divider = hex(o.getString("divider")),
        danger = hex(o.getString("danger")),
    )

    private fun colorsTo(c: ThemeColors) = JSONObject()
        .put("background", hexOf(c.background))
        .put("surface", hexOf(c.surface))
        .put("highlight", hexOf(c.highlight))
        .put("text", hexOf(c.text))
        .put("subtext", hexOf(c.subtext))
        .put("divider", hexOf(c.divider))
        .put("danger", hexOf(c.danger))

    /** "#RRGGBB" (or "RRGGBB") → opaque colour; throws on anything else. */
    fun hex(s: String): Color {
        val digits = s.removePrefix("#")
        require(digits.length == 6 && digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) { "Bad colour: $s" }
        return Color(0xFF000000 or digits.toLong(16))
    }

    fun hexOf(c: Color): String = "#%06X".format(c.toArgb() and 0xFFFFFF)
}
