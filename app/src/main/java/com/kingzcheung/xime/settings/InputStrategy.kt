package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File
import java.util.Locale
import java.util.UUID

enum class InputStrategyVariant(val id: String, val displayName: String) {
    DEFAULT("", "默认"),
    HIRAGANA("hiragana", "平假名"),
    KATAKANA("katakana", "片假名"),
    ;

    companion object {
        fun fromId(id: String?): InputStrategyVariant =
            entries.firstOrNull { it.id.equals(id?.trim().orEmpty(), ignoreCase = true) } ?: DEFAULT
    }
}

object JapaneseKatakanaConverter {
    fun hiraganaToKatakana(text: String): String {
        if (text.isEmpty()) return text
        var changed = false
        val out = StringBuilder(text.length)
        for (ch in text) {
            val mapped = when (ch) {
                in '\u3041'..'\u3096' -> {
                    changed = true
                    (ch.code + 0x60).toChar()
                }
                '\u309D' -> {
                    changed = true
                    '\u30FD'
                }
                '\u309E' -> {
                    changed = true
                    '\u30FE'
                }
                else -> ch
            }
            out.append(mapped)
        }
        return if (changed) out.toString() else text
    }

    fun katakanaToHiragana(text: String): String {
        if (text.isEmpty()) return text
        var changed = false
        val out = StringBuilder(text.length)
        for (ch in text) {
            val mapped = when (ch) {
                in '\u30A1'..'\u30F6' -> {
                    changed = true
                    (ch.code - 0x60).toChar()
                }
                '\u30FD' -> {
                    changed = true
                    '\u309D'
                }
                '\u30FE' -> {
                    changed = true
                    '\u309E'
                }
                else -> ch
            }
            out.append(mapped)
        }
        return if (changed) out.toString() else text
    }
}

/**
 * Input Strategy (`策略`, `#fg-ime-261213.175617`):
 * binds a language-independent panel + a language + an optional scheme/variant.
 *
 * Examples:
 * - `26键-中文-小鹤双拼`
 * - `26键带分号-中文-微软双拼`
 * - `12键假名-日语-片假名`
 * - `12键假名-日语-平假名`
 */
data class InputStrategy(
    val id: String,
    val name: String = "",
    val panelId: String,
    val languageId: String,
    val schemeId: String = "",
    val variant: InputStrategyVariant = InputStrategyVariant.DEFAULT,
    val numberPanelId: String? = null,
    val enabled: Boolean = true,
) {
    fun matchesSchema(schemaId: String, isAsciiMode: Boolean): Boolean {
        if (languageId == InputLanguage.ENGLISH.id && (schemeId.isBlank() || schemeId == InputModes.ENGLISH)) {
            return isAsciiMode || schemaId == InputModes.ENGLISH
        }
        if (schemeId.isBlank()) return false
        return schemaId == this.schemeId && !isAsciiMode
    }

    private fun resolvedParts(
        context: Context? = null,
        rootDir: File? = context?.filesDir,
        availableSchemas: List<SchemaInfo> = emptyList(),
        locale: Locale = Locale.getDefault(),
    ): Triple<String, String, String> {
        val panelName = PanelLibrary.find(panelId, context, rootDir)?.displayName(locale) ?: panelId
        val langName = InputLanguage.fromId(languageId)?.displayName ?: languageId
        val schemeName = when {
            variant == InputStrategyVariant.KATAKANA && schemeId == "japanese" -> "罗马字·片假名"
            variant == InputStrategyVariant.HIRAGANA && schemeId == "japanese" -> "罗马字·平假名"
            variant == InputStrategyVariant.KATAKANA -> InputStrategyVariant.KATAKANA.displayName
            variant == InputStrategyVariant.HIRAGANA -> InputStrategyVariant.HIRAGANA.displayName
            schemeId.isBlank() -> "直输"
            schemeId == InputModes.ENGLISH -> "直接输入"
            else -> availableSchemas.firstOrNull { it.schemaId == schemeId }?.name?.takeIf { it.isNotBlank() }
                ?: ChineseSchemas.displayName(schemeId, builtinSchemeFallbackName(schemeId))
        }
        return Triple(panelName, langName, schemeName)
    }

    fun displayLabel(
        context: Context? = null,
        rootDir: File? = context?.filesDir,
        availableSchemas: List<SchemaInfo> = emptyList(),
        locale: Locale = Locale.getDefault(),
    ): String {
        if (name.isNotBlank()) return name
        val (panelName, langName, schemeName) = resolvedParts(context, rootDir, availableSchemas, locale)
        return "$panelName-$langName-$schemeName"
    }

    fun subtitleLabel(
        context: Context? = null,
        rootDir: File? = context?.filesDir,
        availableSchemas: List<SchemaInfo> = emptyList(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val (panelName, langName, schemeName) = resolvedParts(context, rootDir, availableSchemas, locale)
        return "$panelName · $langName · $schemeName"
    }

    companion object {
        internal fun builtinSchemeFallbackName(schemaId: String): String = when (schemaId) {
            "rime_ice" -> "雾凇拼音"
            "double_pinyin_flypy" -> "小鹤双拼"
            "double_pinyin_mspy" -> "微软双拼"
            "double_pinyin_sogou" -> "搜狗双拼"
            "double_pinyin_ziguang" -> "紫光双拼"
            "double_pinyin_pyjj" -> "拼音加加"
            "double_pinyin_abc" -> "智能ABC双拼"
            "double_pinyin" -> "自然码双拼"
            "t9_pinyin", "t9" -> "九键拼音"
            "pinyin_14jian" -> "14键拼音"
            "japanese" -> "罗马字"
            "japanese_kana" -> "假名"
            "cyime_cangjie" -> "仓颉五代"
            "cyime_quick" -> "速成"
            "cyime_zhuyin" -> "注音"
            "cyime_english" -> "英文单词"
            InputModes.ENGLISH -> "直接输入"
            else -> schemaId
        }
    }
}

data class StrategySchemeOption(
    val schemeId: String,
    val variant: InputStrategyVariant = InputStrategyVariant.DEFAULT,
    val displayName: String,
    val description: String = "",
    val nativeMatch: Boolean = true,
) {
    fun key(): String = "${schemeId}:${variant.id}"
}

/**
 * Resolves `(布局 y, 语言 x) -> 方案 xy` options:
 * "一位 x 语言的用户来到 y 面板前，使用 xy 方案成功输入"。
 */
object StrategySchemeCatalog {
    private val directFallback = StrategySchemeOption(
        schemeId = "",
        variant = InputStrategyVariant.DEFAULT,
        displayName = "直接输入（仅面板）",
        description = "不经编码引擎，直接输出面板按键字符",
        nativeMatch = true,
    )

    private val semicolonZhOptions = listOf(
        StrategySchemeOption("double_pinyin_mspy", displayName = "微软双拼", description = "原生独立分号编码 (ing)"),
        StrategySchemeOption("double_pinyin_sogou", displayName = "搜狗双拼", description = "支持独立分号编码"),
        StrategySchemeOption("double_pinyin_ziguang", displayName = "紫光双拼", description = "支持独立分号编码"),
        StrategySchemeOption("double_pinyin_pyjj", displayName = "拼音加加", description = "双拼方案"),
    )

    private val standard26ZhOptions = listOf(
        StrategySchemeOption("double_pinyin_flypy", displayName = "小鹤双拼", description = "26键双拼"),
        StrategySchemeOption("rime_ice", displayName = "雾凇拼音", description = "26键全拼"),
        StrategySchemeOption("double_pinyin", displayName = "自然码双拼", description = "26键双拼"),
        StrategySchemeOption("double_pinyin_abc", displayName = "智能ABC双拼", description = "26键双拼"),
        StrategySchemeOption("wubi86", displayName = "五笔86", description = "26键形码"),
        StrategySchemeOption("wubi98", displayName = "五笔98", description = "26键形码"),
    )

    private val cangjieZhOptions = listOf(
        StrategySchemeOption("cyime_cangjie", displayName = "仓颉五代", description = "仓颉字根"),
        StrategySchemeOption("cyime_quick", displayName = "速成", description = "仓颉首尾字根"),
    )

    private val zhuyinZhOptions = listOf(
        StrategySchemeOption("cyime_zhuyin", displayName = "注音（大千）", description = "大千式注音符号输入"),
    )

    private val strokeZhOptions = listOf(
        StrategySchemeOption("stroke", displayName = "五笔画", description = "横竖撇点折笔画输入"),
    )

    private val merged14ZhOptions = listOf(
        StrategySchemeOption("pinyin_14jian", displayName = "14键拼音", description = "14键合并字母拼音"),
        StrategySchemeOption("double_pinyin_flypy_14jian", displayName = "14键小鹤双拼", description = "14键合并字母双拼"),
    )

    private val t9ZhOptions = listOf(
        StrategySchemeOption("t9_pinyin", displayName = "9键拼音", description = "九宫格数字拼音"),
    )

    private val kanaJaOptions = listOf(
        StrategySchemeOption("japanese_kana", InputStrategyVariant.HIRAGANA, "平假名", "十二键拨动输入平假名与汉字"),
        StrategySchemeOption("japanese_kana", InputStrategyVariant.KATAKANA, "片假名", "十二键拨动输入片假名"),
    )

    private val alphabeticJaOptions = listOf(
        StrategySchemeOption("japanese", InputStrategyVariant.HIRAGANA, "罗马字 · 平假名", "罗马音转平假名与汉字"),
        StrategySchemeOption("japanese", InputStrategyVariant.KATAKANA, "罗马字 · 片假名", "罗马音转片假名"),
    )

    private val englishOptions = listOf(
        StrategySchemeOption(InputModes.ENGLISH, displayName = "直接输入", description = "英文逐字母直出 + 联想补全"),
        StrategySchemeOption(InputModes.ENGLISH_WORDS, displayName = "英文单词", description = "组字选词模式"),
    )

    fun optionsFor(
        panel: PanelDefinition,
        language: InputLanguage,
        installedSchemas: List<SchemaInfo> = emptyList(),
    ): List<StrategySchemeOption> {
        val raw = when (language) {
            InputLanguage.CHINESE -> when {
                panel.id == PanelLibrary.ID_12KEY_KANA || panel.kind == LayoutKind.KANA_KEYPAD -> emptyList()
                panel.id == PanelLibrary.ID_9KEY || panel.kind == LayoutKind.T9 -> t9ZhOptions
                panel.id == PanelLibrary.ID_14KEY || panel.kind == LayoutKind.MERGED -> merged14ZhOptions
                panel.id == PanelLibrary.ID_ZHUYIN || panel.kind == LayoutKind.ZHUYIN -> zhuyinZhOptions
                panel.id == PanelLibrary.ID_STROKE || panel.kind == LayoutKind.STROKE_KEYPAD -> strokeZhOptions
                panel.id == PanelLibrary.ID_26KEY_CANGJIE -> cangjieZhOptions + standard26ZhOptions
                panel.id == PanelLibrary.ID_26KEY_SEMICOLON || panel.hasSemicolon -> semicolonZhOptions + standard26ZhOptions
                panel.kind == LayoutKind.ALPHABETIC -> standard26ZhOptions + semicolonZhOptions + cangjieZhOptions
                else -> emptyList()
            }
            InputLanguage.JAPANESE -> when {
                panel.id == PanelLibrary.ID_12KEY_KANA || panel.kind == LayoutKind.KANA_KEYPAD -> kanaJaOptions
                panel.kind == LayoutKind.ALPHABETIC -> alphabeticJaOptions
                else -> emptyList()
            }
            InputLanguage.ENGLISH -> when (panel.kind) {
                LayoutKind.ALPHABETIC, LayoutKind.MERGED -> englishOptions
                else -> emptyList()
            }
            else -> {
                val letter = LetterLanguage.of(language)
                if (panel.kind == LayoutKind.ALPHABETIC && letter != null) {
                    listOf(
                        StrategySchemeOption(
                            schemeId = letter.schemaId,
                            displayName = "${language.displayName}直接输入",
                            description = "字母直输与词库联想",
                        )
                    )
                } else emptyList()
            }
        }

        // Merge any user-imported schemas for that language if panel kind matches
        val installedMatches = if (raw.isEmpty()) emptyList() else installedSchemas.filter { info ->
            info.language == language &&
                info.profile.mode == InputMode.KEYBOARD &&
                panel.kind == info.profile.layout.kind
        }.map { info ->
            StrategySchemeOption(
                schemeId = info.schemaId,
                displayName = info.name.ifBlank { InputStrategy.builtinSchemeFallbackName(info.schemaId) },
                description = "已安装方案",
                nativeMatch = true,
            )
        }

        val combined = (raw + installedMatches).distinctBy { it.key() }
        return if (combined.isNotEmpty()) {
            combined + directFallback.copy(nativeMatch = false, description = "仅输出面板按键，不启用词库方案")
        } else {
            listOf(
                directFallback.copy(
                    nativeMatch = false,
                    description = "「${panel.displayName()}」×「${language.displayName}」暂无原生方案，可直接使用面板或展开全部方案强行搭配",
                )
            )
        }
    }

    fun allSchemesForLanguage(
        language: InputLanguage,
        installedSchemas: List<SchemaInfo> = emptyList(),
    ): List<StrategySchemeOption> {
        val base = when (language) {
            InputLanguage.CHINESE -> standard26ZhOptions + semicolonZhOptions + merged14ZhOptions + t9ZhOptions + cangjieZhOptions + zhuyinZhOptions + strokeZhOptions
            InputLanguage.JAPANESE -> kanaJaOptions + alphabeticJaOptions
            InputLanguage.ENGLISH -> englishOptions
            else -> LetterLanguage.of(language)?.let {
                listOf(StrategySchemeOption(it.schemaId, displayName = "${language.displayName}直接输入"))
            }.orEmpty()
        }
        val installed = installedSchemas.filter { it.language == language && it.profile.mode == InputMode.KEYBOARD }
            .map { StrategySchemeOption(it.schemaId, displayName = it.name) }
        return (base + installed + directFallback).distinctBy { it.key() }
    }
}

object InputStrategyStore {
    const val STRATEGY_MENU_PREFIX = "strategy:"
    const val STRATEGIES_FILE_NAME = "strategies.yaml"

    private const val PREF_EXPLICIT = "input_strategies_explicit_v1"
    private const val PREF_YAML = "input_strategies_yaml_v1"
    private const val PREF_ACTIVE_ID = "active_input_strategy_id_v1"
    private const val PREF_PREVIOUS_ID = "previous_input_strategy_id_v1"

    @Synchronized
    fun reloadFromDisk(context: Context, rootDir: File = context.filesDir): List<InputStrategy> {
        val fileYaml = NyaimeConfigDirs.readUserFile(rootDir, ConfigCategory.NYAIME_CONFIG, STRATEGIES_FILE_NAME)
            ?: return loadAll(context, rootDir = rootDir)
        val parsed = decodeYaml(fileYaml)
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val currentActive = prefs.getString(PREF_ACTIVE_ID, null)
        val firstEnabled = parsed.firstOrNull { it.enabled }?.id
        val nextActive = if (parsed.any { it.enabled && it.id == currentActive }) currentActive else firstEnabled
        prefs.edit()
            .putBoolean(PREF_EXPLICIT, true)
            .putString(PREF_YAML, fileYaml)
            .apply {
                if (nextActive != null) putString(PREF_ACTIVE_ID, nextActive) else remove(PREF_ACTIVE_ID)
            }
            .commit()
        return parsed
    }

    fun hasExplicitStrategies(context: Context): Boolean =
        SettingsPreferences.getPrefsPublic(context).getBoolean(PREF_EXPLICIT, false)

    fun sampleStrategies(): List<InputStrategy> = listOf(
        InputStrategy(
            id = "zh_flypy_26",
            name = "",
            panelId = PanelLibrary.ID_26KEY,
            languageId = InputLanguage.CHINESE.id,
            schemeId = "double_pinyin_flypy",
            variant = InputStrategyVariant.DEFAULT,
            enabled = true,
        ),
        InputStrategy(
            id = "zh_mspy_26_semi",
            name = "",
            panelId = PanelLibrary.ID_26KEY_SEMICOLON,
            languageId = InputLanguage.CHINESE.id,
            schemeId = "double_pinyin_mspy",
            variant = InputStrategyVariant.DEFAULT,
            enabled = true,
        ),
        InputStrategy(
            id = "ja_katakana_12",
            name = "",
            panelId = PanelLibrary.ID_12KEY_KANA,
            languageId = InputLanguage.JAPANESE.id,
            schemeId = "japanese_kana",
            variant = InputStrategyVariant.KATAKANA,
            enabled = true,
        ),
        InputStrategy(
            id = "ja_hiragana_12",
            name = "",
            panelId = PanelLibrary.ID_12KEY_KANA,
            languageId = InputLanguage.JAPANESE.id,
            schemeId = "japanese_kana",
            variant = InputStrategyVariant.HIRAGANA,
            enabled = true,
        ),
    )

    fun freshStrategy(
        panelId: String = PanelLibrary.ID_26KEY,
        languageId: String = InputLanguage.CHINESE.id,
        schemeId: String = "",
        variant: InputStrategyVariant = InputStrategyVariant.DEFAULT,
        name: String = "",
    ): InputStrategy = InputStrategy(
        id = "strat_" + UUID.randomUUID().toString().replace("-", "").take(12),
        name = name,
        panelId = panelId,
        languageId = languageId,
        schemeId = schemeId,
        variant = variant,
        enabled = true,
    )

    fun loadAll(
        context: Context,
        availableSchemas: List<SchemaInfo> = emptyList(),
        rootDir: File = context.filesDir,
    ): List<InputStrategy> {
        val fileYaml = NyaimeConfigDirs.readUserFile(rootDir, ConfigCategory.NYAIME_CONFIG, STRATEGIES_FILE_NAME)
        if (!fileYaml.isNullOrBlank()) {
            val parsed = decodeYaml(fileYaml)
            if (parsed.isNotEmpty() || hasExplicitStrategies(context)) return parsed
        }
        val prefYaml = SettingsPreferences.getPrefsPublic(context).getString(PREF_YAML, null)
        if (!prefYaml.isNullOrBlank()) {
            val parsed = decodeYaml(prefYaml)
            if (parsed.isNotEmpty() || hasExplicitStrategies(context)) return parsed
        }
        return deriveLegacyStrategies(context, availableSchemas)
    }

    fun enabledStrategies(
        context: Context,
        availableSchemas: List<SchemaInfo> = emptyList(),
        rootDir: File = context.filesDir,
    ): List<InputStrategy> = loadAll(context, availableSchemas, rootDir).filter { it.enabled }

    fun saveStrategies(
        context: Context,
        strategies: List<InputStrategy>,
        rootDir: File = context.filesDir,
    ) {
        val cleaned = strategies
            .filter { it.id.isNotBlank() && it.panelId.isNotBlank() && it.languageId.isNotBlank() }
            .distinctBy { it.id }
        val yaml = encodeYaml(cleaned)
        runCatching {
            NyaimeConfigDirs.writeUserFile(rootDir, ConfigCategory.NYAIME_CONFIG, STRATEGIES_FILE_NAME, yaml)
        }
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val currentActive = prefs.getString(PREF_ACTIVE_ID, null)
        val firstEnabled = cleaned.firstOrNull { it.enabled }?.id
        val nextActive = if (cleaned.any { it.enabled && it.id == currentActive }) currentActive else firstEnabled
        prefs.edit()
            .putBoolean(PREF_EXPLICIT, true)
            .putString(PREF_YAML, yaml)
            .apply {
                if (nextActive != null) putString(PREF_ACTIVE_ID, nextActive) else remove(PREF_ACTIVE_ID)
            }
            .commit()
    }

    fun clearExplicitStrategies(context: Context, rootDir: File = context.filesDir) {
        runCatching {
            NyaimeConfigDirs.deleteUserFile(rootDir, ConfigCategory.NYAIME_CONFIG, STRATEGIES_FILE_NAME)
        }
        SettingsPreferences.getPrefsPublic(context).edit()
            .putBoolean(PREF_EXPLICIT, false)
            .remove(PREF_YAML)
            .remove(PREF_ACTIVE_ID)
            .remove(PREF_PREVIOUS_ID)
            .commit()
    }

    fun getActiveStrategyId(context: Context): String? =
        SettingsPreferences.getPrefsPublic(context).getString(PREF_ACTIVE_ID, null)?.takeIf { it.isNotBlank() }

    fun getPreviousStrategyId(context: Context): String? =
        SettingsPreferences.getPrefsPublic(context).getString(PREF_PREVIOUS_ID, null)?.takeIf { it.isNotBlank() }

    fun setActiveStrategyId(context: Context, strategyId: String?) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val current = prefs.getString(PREF_ACTIVE_ID, null)?.takeIf { it.isNotBlank() }
        val editor = prefs.edit()
        if (!strategyId.isNullOrBlank() && current != null && current != strategyId) {
            editor.putString(PREF_PREVIOUS_ID, current)
        }
        if (strategyId.isNullOrBlank()) {
            editor.remove(PREF_ACTIVE_ID)
        } else {
            editor.putString(PREF_ACTIVE_ID, strategyId)
        }
        editor.apply()
    }

    fun activeStrategy(
        context: Context,
        currentSchemaId: String,
        isAsciiMode: Boolean,
        availableSchemas: List<SchemaInfo> = emptyList(),
        rootDir: File = context.filesDir,
    ): InputStrategy? {
        val all = loadAll(context, availableSchemas, rootDir)
        val activeId = getActiveStrategyId(context)
        if (activeId != null) {
            all.firstOrNull { it.id == activeId && it.enabled }?.let { return it }
        }
        return all.firstOrNull { it.enabled && it.matchesSchema(currentSchemaId, isAsciiMode) }
            ?: all.firstOrNull { it.enabled }
    }

    /** Cycles through enabled strategies in order. Returns null when fewer than 2 enabled strategies exist. */
    fun nextStrategy(strategies: List<InputStrategy>, currentStrategyId: String?): InputStrategy? {
        val enabled = strategies.filter { it.enabled }
        if (enabled.size < 2) return null
        val index = enabled.indexOfFirst { it.id == currentStrategyId }
        val nextIndex = if (index < 0) 0 else (index + 1) % enabled.size
        return enabled[nextIndex]
    }

    /**
     * Supplies language-key popup menu choices.
     * Preserves legacy [InputModes.languageChoices] 1:1 until explicit strategies are configured.
     */
    fun menuChoices(
        context: Context,
        schemas: List<SchemaInfo>,
        currentInputModeId: String,
        activeStrategyId: String? = null,
        fieldNativeModeId: String? = null,
    ): List<SchemaInfo> {
        if (hasExplicitStrategies(context)) {
            val enabled = enabledStrategies(context, schemas)
            if (enabled.isNotEmpty()) {
                return enabled.map { strategy ->
                    val resolvedScheme = strategy.schemeId.ifBlank { InputModes.ENGLISH }
                    val lang = InputLanguage.fromId(strategy.languageId) ?: InputLanguage.UNSPECIFIED
                    val scheme = InputProfiles.describe(resolvedScheme, lang).scheme
                    SchemaInfo(
                        schemaId = "$STRATEGY_MENU_PREFIX${strategy.id}",
                        name = strategy.displayLabel(context, availableSchemas = schemas),
                        version = "",
                        author = "",
                        description = strategy.subtitleLabel(context, availableSchemas = schemas),
                        isDownloaded = true,
                        language = lang,
                        scheme = scheme,
                    )
                }
            }
        }
        return InputModes.languageChoices(
            schemas = schemas,
            currentModeId = currentInputModeId,
            remembered = InputModes.rememberedModes(context, schemas),
            languageOrder = InputModes.languageOrder(context),
            selectedProfiles = InputModes.selectedProfiles(context),
            fieldNativeModeId = fieldNativeModeId,
        )
    }

    private fun deriveLegacyStrategies(context: Context, schemas: List<SchemaInfo>): List<InputStrategy> {
        val enabledLangs = LanguagePreferences.enabled(context)
        val order = InputModes.languageOrder(context).ifEmpty { enabledLangs.toList() }
        val selected = InputModes.selectedProfiles(context)
        val remembered = if (schemas.isNotEmpty()) InputModes.rememberedModes(context, schemas) else emptyMap()
        val result = ArrayList<InputStrategy>()
        for (lang in order) {
            if (lang !in enabledLangs) continue
            val chosenSchema = when (lang) {
                InputLanguage.ENGLISH -> selected[lang] ?: InputModes.ENGLISH
                else -> selected[lang]
                    ?: remembered[lang]
                    ?: schemas.firstOrNull { it.language == lang }?.schemaId
                    ?: defaultSchemaForLanguage(lang)
            }
            val panelId = PanelLibrary.inferPanelIdForSchema(chosenSchema)
            val variant = if (lang == InputLanguage.JAPANESE && panelId == PanelLibrary.ID_12KEY_KANA) {
                InputStrategyVariant.HIRAGANA
            } else {
                InputStrategyVariant.DEFAULT
            }
            result += InputStrategy(
                id = "legacy_${lang.id}",
                name = "",
                panelId = panelId,
                languageId = lang.id,
                schemeId = chosenSchema,
                variant = variant,
                enabled = true,
            )
        }
        return result
    }

    private fun defaultSchemaForLanguage(lang: InputLanguage): String = when (lang) {
        InputLanguage.CHINESE -> "rime_ice"
        InputLanguage.ENGLISH -> InputModes.ENGLISH
        InputLanguage.JAPANESE -> "japanese"
        else -> LetterLanguage.of(lang)?.schemaId ?: ""
    }

    fun encodeYaml(strategies: List<InputStrategy>): String {
        val meta = ConfigMetadata(
            name = "NyaimeStrategies",
            version = "1.0.261213",
            localizedNames = mapOf(
                "en" to "Input Strategies",
                "zh" to "输入策略",
                "zh_tw" to "輸入策略",
            ),
        )
        val body = buildString {
            appendLine("strategies:")
            if (strategies.isEmpty()) {
                appendLine("  []")
            } else {
                strategies.forEach { s ->
                    append("  - id: ").appendLine(AnnotatedYamlHeader.quoteValue(s.id))
                    append("    name: ").appendLine(AnnotatedYamlHeader.quoteValue(s.name))
                    append("    panel: ").appendLine(AnnotatedYamlHeader.quoteValue(s.panelId))
                    append("    language: ").appendLine(AnnotatedYamlHeader.quoteValue(s.languageId))
                    append("    scheme: ").appendLine(AnnotatedYamlHeader.quoteValue(s.schemeId))
                    append("    variant: ").appendLine(AnnotatedYamlHeader.quoteValue(s.variant.id))
                    if (!s.numberPanelId.isNullOrBlank()) {
                        append("    number_panel: ").appendLine(AnnotatedYamlHeader.quoteValue(s.numberPanelId))
                    }
                    append("    enabled: ").appendLine(s.enabled.toString())
                }
            }
        }
        return AnnotatedYamlHeader.format(meta, body)
    }

    fun decodeYaml(raw: String): List<InputStrategy> {
        val doc = AnnotatedYamlHeader.parse(raw)
        val out = ArrayList<InputStrategy>()
        var current = LinkedHashMap<String, String>()
        var inStrategies = false

        fun flush() {
            val id = current["id"].orEmpty().trim()
            val panel = current["panel"].orEmpty().trim()
            val language = current["language"].orEmpty().trim()
            if (id.isNotEmpty() && panel.isNotEmpty() && language.isNotEmpty()) {
                out += InputStrategy(
                    id = id,
                    name = current["name"].orEmpty(),
                    panelId = panel,
                    languageId = language,
                    schemeId = current["scheme"].orEmpty(),
                    variant = InputStrategyVariant.fromId(current["variant"]),
                    numberPanelId = current["number_panel"]?.takeIf { it.isNotBlank() },
                    enabled = current["enabled"]?.equals("false", ignoreCase = true) != true,
                )
            }
            current = LinkedHashMap()
        }

        for (rawLine in doc.body.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            if (trimmed == "strategies:" || trimmed == "strategies: []") {
                inStrategies = true
                continue
            }
            if (!inStrategies && !trimmed.startsWith("-")) continue
            if (trimmed.startsWith("- ")) {
                flush()
                val afterDash = trimmed.removePrefix("- ").trim()
                val colon = afterDash.indexOf(':')
                if (colon > 0) {
                    val key = afterDash.substring(0, colon).trim()
                    val value = AnnotatedYamlHeader.unquoteValue(afterDash.substring(colon + 1).trim())
                    current[key] = value
                }
            } else {
                val colon = trimmed.indexOf(':')
                if (colon > 0) {
                    val key = trimmed.substring(0, colon).trim()
                    val value = AnnotatedYamlHeader.unquoteValue(trimmed.substring(colon + 1).trim())
                    current[key] = value
                }
            }
        }
        flush()
        return out
    }
}
