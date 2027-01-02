package com.example.i18n

import androidx.compose.runtime.compositionLocalOf
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

data class LanguageDefinition(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false,
    val isBuiltIn: Boolean = true,
)

data class I18nState(
    val activeCode: String = AppLanguage.ENGLISH.code,
    val defaultCode: String = AppLanguage.ENGLISH.code,
    val languages: List<LanguageDefinition> = BuiltInLanguages,
    val overrides: Map<String, Map<String, String>> = emptyMap(),
) {
    val activeLanguage: LanguageDefinition
        get() = languages.firstOrNull { it.code.equals(activeCode, ignoreCase = true) }
            ?: BuiltInLanguages.first()

    val isRtl: Boolean get() = activeLanguage.isRtl

    /**
     * Centralized lookup with strict fallback chain:
     * admin override[active] -> built-in[active] -> admin override[en] -> built-in[en] -> key
     */
    fun t(key: String, vararg args: Any): String {
        val code = activeCode.lowercase()
        val raw = overrides[code]?.get(key)?.takeIf { it.isNotBlank() }
            ?: TranslationRegistry.builtIn(code)[key]?.takeIf { it.isNotBlank() }
            ?: overrides["en"]?.get(key)?.takeIf { it.isNotBlank() }
            ?: TranslationRegistry.builtIn("en")[key]
            ?: key
        return if (args.isEmpty()) raw else runCatching { raw.format(*args) }.getOrDefault(raw)
    }

    fun completenessPercent(code: String): Int {
        val lower = code.lowercase()
        val total = TranslationRegistry.allKeys.size.coerceAtLeast(1)
        val builtIn = TranslationRegistry.builtIn(lower)
        val custom = overrides[lower].orEmpty()
        val filled = TranslationRegistry.allKeys.count { k ->
            !custom[k].isNullOrBlank() || !builtIn[k].isNullOrBlank()
        }
        return ((filled * 100f) / total).toInt().coerceIn(0, 100)
    }

    fun isUntranslated(code: String, key: String): Boolean {
        val lower = code.lowercase()
        return overrides[lower]?.get(key).isNullOrBlank() &&
            TranslationRegistry.builtIn(lower)[key].isNullOrBlank()
    }

    fun isOverridden(code: String, key: String): Boolean =
        !overrides[code.lowercase()]?.get(key).isNullOrBlank()
}

val BuiltInLanguages: List<LanguageDefinition> = AppLanguage.entries.map {
    LanguageDefinition(
        code = it.code,
        displayName = it.displayName,
        nativeName = it.nativeName,
        isRtl = it.isRtl,
        isBuiltIn = true,
    )
}

object I18nSettingKeys {
    const val DEFAULT_LANGUAGE = "i18n.default_language"
    const val CUSTOM_LANGUAGES = "i18n.custom_languages"
    const val OVERRIDE_PREFIX = "i18n.overrides."

    fun overrideKeyFor(code: String): String = "$OVERRIDE_PREFIX${code.trim().lowercase()}"

    fun parseCustomLanguages(rawJson: String?): List<LanguageDefinition> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val code = obj.optString("code").trim().lowercase()
                    val display = obj.optString("displayName").trim()
                    val native = obj.optString("nativeName").trim().ifEmpty { display }
                    if (code.length in 2..10 && display.isNotEmpty()) {
                        add(
                            LanguageDefinition(
                                code = code,
                                displayName = display,
                                nativeName = native,
                                isRtl = obj.optBoolean("isRtl", false),
                                isBuiltIn = false,
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeCustomLanguages(list: List<LanguageDefinition>): String {
        val arr = JSONArray()
        list.filter { !it.isBuiltIn }.forEach { lang ->
            arr.put(
                JSONObject().apply {
                    put("code", lang.code.lowercase())
                    put("displayName", lang.displayName)
                    put("nativeName", lang.nativeName)
                    put("isRtl", lang.isRtl)
                }
            )
        }
        return arr.toString()
    }

    fun parseOverrides(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeOverrides(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k, v) }
        return obj.toString()
    }

    fun buildState(
        activeCode: String,
        settings: List<AdminSettingEntity>,
    ): I18nState {
        val map = settings.associateBy { it.key }
        val defaultCode = map[DEFAULT_LANGUAGE]?.value?.trim()?.lowercase()?.ifEmpty { "en" } ?: "en"
        val customLangs = parseCustomLanguages(map[CUSTOM_LANGUAGES]?.value)
            .filter { custom -> BuiltInLanguages.none { it.code.equals(custom.code, ignoreCase = true) } }
        val overrides = buildMap<String, Map<String, String>> {
            settings.forEach { s ->
                if (s.key.startsWith(OVERRIDE_PREFIX)) {
                    val code = s.key.removePrefix(OVERRIDE_PREFIX).trim().lowercase()
                    if (code.isNotEmpty()) put(code, parseOverrides(s.value))
                }
            }
        }
        val allLangs = BuiltInLanguages + customLangs
        val resolvedActive = allLangs.firstOrNull { it.code.equals(activeCode, ignoreCase = true) }?.code
            ?: allLangs.firstOrNull { it.code.equals(defaultCode, ignoreCase = true) }?.code
            ?: AppLanguage.ENGLISH.code
        return I18nState(
            activeCode = resolvedActive,
            defaultCode = defaultCode,
            languages = allLangs,
            overrides = overrides,
        )
    }
}

object TranslationRegistry {
    private val packs: Map<String, Map<String, String>> by lazy {
        mapOf(
            "en" to packEnglish,
            "ny" to packChichewa,
            "ar" to packArabic,
            "fr" to packFrench,
            "pt" to packPortuguese,
            "sw" to packSwahili,
            "ha" to packHausa,
            "ur" to packUrdu,
            "id" to packIndonesian,
            "tr" to packTurkish,
        )
    }

    val allKeys: List<String> by lazy { packEnglish.keys.toList() }

    fun builtIn(code: String): Map<String, String> = packs[code.lowercase()].orEmpty()
}

val LocalCoapI18n = compositionLocalOf { I18nState() }
