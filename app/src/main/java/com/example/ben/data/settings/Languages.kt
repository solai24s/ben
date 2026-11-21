package com.example.ben.data.settings

import android.os.LocaleList
import java.util.Locale

/**
 * Preferred languages (SPEC_PART2 §6). Until the user changes them they follow the phone's own
 * languages (e.g. English (India)). Tags are BCP 47 ("en-IN").
 */
object Languages {

    /** The preferred languages in order, primary first (what websites are told). */
    fun ordered(settings: AppSettings): List<String> {
        val list = settings.languages.ifEmpty { phoneLanguages() }
        val primary = primary(settings, list)
        return listOf(primary) + (list - primary)
    }

    /** The list as the user arranged it (the primary isn't moved to the top). */
    fun list(settings: AppSettings): List<String> = settings.languages.ifEmpty { phoneLanguages() }

    /** The primary language (✓): the translate target and the search engines' language. */
    fun primary(settings: AppSettings, list: List<String> = list(settings)): String =
        settings.primaryLanguage.takeIf { it in list } ?: list.first()

    /** "en" for "en-IN": the language part, which translation and most engines use. */
    fun languageCode(tag: String): String = Locale.forLanguageTag(tag).language.ifEmpty { "en" }

    /** "English" for "en-IN", in the phone's language. */
    fun displayLanguage(tag: String): String =
        Locale.forLanguageTag(tag).let { it.getDisplayLanguage(Locale.getDefault()).ifEmpty { tag } }
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }

    /** "India" for "en-IN" (empty when the tag has no region). */
    fun displayRegion(tag: String): String = Locale.forLanguageTag(tag).getDisplayCountry(Locale.getDefault())

    /** Every language/region the phone knows, for "Add Language", sorted by name. */
    fun available(): List<String> = Locale.getAvailableLocales()
        .filter { it.language.isNotEmpty() && it.variant.isEmpty() && it.script.isEmpty() }
        .map { it.toLanguageTag() }
        .distinct()
        .sortedWith(compareBy({ displayLanguage(it) }, { displayRegion(it) }))

    private fun phoneLanguages(): List<String> {
        val locales = LocaleList.getDefault()
        return List(locales.size()) { locales[it].toLanguageTag() }.distinct().ifEmpty { listOf("en-US") }
    }
}
