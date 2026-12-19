package com.kingzcheung.xime.ui.keyboard

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kingzcheung.xime.settings.KeyboardFontConfig
import com.kingzcheung.xime.settings.SettingsPreferences
import java.io.File

/**
 * 字体管理器，管理键盘相关字体的加载和缓存。
 *
 * 字体路径查找规则：
 * 1. 绝对路径（以 / 开头）：从根目录找起，如 /fonts/myfont.ttf
 * 2. 相对路径（包含 / 但不以 / 开头）：相对于 rime/ 目录，如 fonts/myfont.ttf
 * 3. 仅文件名（不包含 /）：相对于 rime/ 目录查找，如 myfont.ttf
 */
object AppFonts {
    private const val TAG = "AppFonts"
    private const val CHAI_PUA_FONT = "ChaiPUA-0.2.7-snow.ttf"
    private const val CODE_MONO_FONT = "JetBrainsMono-Regular.ttf"

    private var initialized = false
    private lateinit var assetManager: AssetManager
    private lateinit var filesDir: File
    private lateinit var rimeDir: File

    // 当前已加载的字体配置（用于跳过未变更的重复加载）
    private var loadedConfigHash: Int = 0

    /** ChaiPUA 字体，用于显示 CJK 扩展区字符（如五笔字根） */
    private var _chaiPuaTypeface: Typeface? = null
    val chaiPuaTypeface: Typeface
        get() {
            _chaiPuaTypeface?.let { return it }
            if (!initialized) return Typeface.DEFAULT
            return runCatching {
                Typeface.createFromAsset(assetManager, CHAI_PUA_FONT).also { _chaiPuaTypeface = it }
            }.getOrElse { Typeface.DEFAULT }
        }

    /** ChaiPUA FontFamily，用于 Compose Text */
    private var _chaiPuaFontFamily: FontFamily? = null
    val chaiPuaFontFamily: FontFamily
        get() {
            _chaiPuaFontFamily?.let { return it }
            if (!initialized) return FontFamily.Default
            return runCatching {
                FontFamily(Font(CHAI_PUA_FONT, assetManager)).also { _chaiPuaFontFamily = it }
            }.getOrElse { FontFamily.Default }
        }

    /** 等宽代码字体（JetBrains Mono，清晰区分 O0 / 1Il，且方向箭头以文本字形绘制） */
    private var _codeFontFamily: FontFamily? = null
    val codeFontFamily: FontFamily
        get() {
            _codeFontFamily?.let { return it }
            if (!initialized) return FontFamily.Monospace
            return runCatching {
                FontFamily(Font(CODE_MONO_FONT, assetManager)).also { _codeFontFamily = it }
            }.getOrElse { FontFamily.Monospace }
        }

    // ── 自定义字体缓存 ──
    // Typeface 用于 native Canvas 绘制（如 SwipeBubble）
    private var _keyTypeface: Typeface? = null
    private var _keyLabelTypeface: Typeface? = null
    private var _candidateTypeface: Typeface? = null
    private var _commentTypeface: Typeface? = null

    // FontFamily 用于 Compose Text（如 CandidateBar）
    private var _keyFontFamily: FontFamily? = null
    private var _keyLabelFontFamily: FontFamily? = null
    private var _candidateFontFamily: FontFamily? = null
    private var _commentFontFamily: FontFamily? = null

    // 粗体 Typeface 缓存（避免每次访问都新建）
    private var _keyFontTypeface: Typeface? = null

    // 用户在「主题与外观」中主动选择的字体（优先于默认系统字体，变更时触发 Compose 重组）
    private val userFontVersionState = mutableIntStateOf(0)
    private var _userTypeface: Typeface? = null
    private var _userFontFamily: FontFamily? = null
    private var cachedTargetSpecs: Map<FontTarget, FontStyleSpec> = emptyMap()
    private val customChoiceTypefaces = mutableMapOf<String, Typeface?>()
    private val customChoiceFamilies = mutableMapOf<String, FontFamily?>()

    const val FONT_SYSTEM = "system"
    const val FONT_SANS = "sans"
    const val FONT_SERIF = "serif"
    const val FONT_MONOSPACE = "monospace"
    const val FONT_NORMAL = "normal"
    const val FONT_MEDIUM = "medium"
    const val FONT_CONDENSED = "condensed"
    const val FONT_LIGHT = "light"
    const val FONT_ITALIC = "italic"
    const val FONT_BOLD = "bold"
    const val FONT_CUSTOM_PREFIX = "custom:"

    enum class FontTarget(val id: String, val label: String) {
        MAIN("main", "主字体"),
        UI("ui", "界面字体"),
        KEY("key", "按键字体"),
        CORNER("corner", "角标、轮盘、气泡字体"),
        COMPOSING("composing", "编码字体"),
        CANDIDATE("candidate", "候选字体"),
    }

    data class FontStyleSpec(
        val choice: String = FONT_SYSTEM,
        val sizeScale: Float = 1f,
        val weight: Int = 400,
        val alpha: Float = 1f,
    )

    fun listImportedFonts(context: Context): List<String> {
        val dir = File(context.filesDir, "fonts")
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in setOf("ttf", "otf", "ttc") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.name }
            .orEmpty()
    }

    fun readTargetStyle(context: Context, target: FontTarget): FontStyleSpec {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        return if (target == FontTarget.MAIN) {
            FontStyleSpec(
                choice = SettingsPreferences.getKeyboardFontChoice(context),
                sizeScale = prefs.getFloat("font_style_main_size", 1f).takeIf { it.isFinite() }?.coerceIn(0.7f, 1.5f) ?: 1f,
                weight = prefs.getInt("font_style_main_weight", 400).coerceIn(100, 900),
                alpha = prefs.getFloat("font_style_main_alpha", 1f).takeIf { it.isFinite() }?.coerceIn(0.1f, 1f) ?: 1f,
            )
        } else {
            val prefix = "font_style_${target.id}"
            FontStyleSpec(
                choice = prefs.getString("${prefix}_choice", "inherit").orEmpty().ifBlank { "inherit" },
                sizeScale = prefs.getFloat("${prefix}_size", 1f).takeIf { it.isFinite() }?.coerceIn(0.7f, 1.5f) ?: 1f,
                weight = prefs.getInt("${prefix}_weight", 400).coerceIn(100, 900),
                alpha = prefs.getFloat("${prefix}_alpha", 1f).takeIf { it.isFinite() }?.coerceIn(0.1f, 1f) ?: 1f,
            )
        }
    }

    fun saveTargetStyle(context: Context, target: FontTarget, spec: FontStyleSpec) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        if (target == FontTarget.MAIN) {
            SettingsPreferences.setKeyboardFontChoice(context, spec.choice)
            prefs.edit()
                .putFloat("font_style_main_size", spec.sizeScale.coerceIn(0.7f, 1.5f))
                .putInt("font_style_main_weight", spec.weight.coerceIn(100, 900))
                .putFloat("font_style_main_alpha", spec.alpha.coerceIn(0.1f, 1f))
                .apply()
            applyUserFont(context)
        } else {
            val prefix = "font_style_${target.id}"
            prefs.edit()
                .putString("${prefix}_choice", spec.choice.ifBlank { "inherit" })
                .putFloat("${prefix}_size", spec.sizeScale.coerceIn(0.7f, 1.5f))
                .putInt("${prefix}_weight", spec.weight.coerceIn(100, 900))
                .putFloat("${prefix}_alpha", spec.alpha.coerceIn(0.1f, 1f))
                .apply()
            refreshTargetSpecs(context)
            userFontVersionState.intValue++
        }
    }

    private fun refreshTargetSpecs(context: Context) {
        val updated = FontTarget.entries.associateWith { readTargetStyle(context, it) }
        cachedTargetSpecs = updated
    }

    private fun resolveChoice(appFilesDir: File?, choice: String): Pair<Typeface?, FontFamily?> {
        return when {
            choice == FONT_SANS -> Typeface.SANS_SERIF to FontFamily.SansSerif
            choice == FONT_SERIF -> Typeface.SERIF to FontFamily.Serif
            choice == FONT_MONOSPACE -> Typeface.MONOSPACE to FontFamily.Monospace
            choice == FONT_NORMAL -> Typeface.DEFAULT to FontFamily.Default
            choice == FONT_MEDIUM -> Typeface.create("sans-serif-medium", Typeface.NORMAL) to FontFamily.SansSerif
            choice == FONT_CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.NORMAL) to FontFamily.SansSerif
            choice == FONT_LIGHT -> Typeface.create("sans-serif-light", Typeface.NORMAL) to FontFamily.SansSerif
            choice == FONT_ITALIC -> Typeface.create(Typeface.DEFAULT, Typeface.ITALIC) to FontFamily.Default
            choice == FONT_BOLD -> Typeface.DEFAULT_BOLD to FontFamily.Default
            choice.startsWith(FONT_CUSTOM_PREFIX) && appFilesDir != null -> {
                val cachedTf = customChoiceTypefaces[choice]
                if (cachedTf != null || customChoiceTypefaces.containsKey(choice)) {
                    cachedTf to customChoiceFamilies[choice]
                } else {
                    val fileName = choice.removePrefix(FONT_CUSTOM_PREFIX)
                    val fontFile = File(File(appFilesDir, "fonts"), fileName)
                    val tf = if (fontFile.exists()) runCatching { Typeface.createFromFile(fontFile) }.getOrNull() else null
                    val ff = tf?.let { FontFamily(it) }
                    customChoiceTypefaces[choice] = tf
                    customChoiceFamilies[choice] = ff
                    tf to ff
                }
            }
            else -> null to null
        }
    }

    /** 返回目标（按键、角标、编码、候选）的有效字体样式（未单独定制时继承主字体）。 */
    fun effectiveStyleSpec(target: FontTarget): FontStyleSpec {
        userFontVersionState.intValue
        val mainSpec = cachedTargetSpecs[FontTarget.MAIN] ?: FontStyleSpec()
        if (target == FontTarget.MAIN) return mainSpec
        val spec = cachedTargetSpecs[target] ?: return mainSpec
        val choiceInherited = spec.choice == "inherit"
        val resolvedChoice = if (choiceInherited) mainSpec.choice else spec.choice
        val defaultsOnly = choiceInherited && spec.sizeScale == 1f && spec.weight == 400 && spec.alpha == 1f
        return if (defaultsOnly) {
            mainSpec
        } else {
            spec.copy(choice = resolvedChoice)
        }
    }

    fun targetFontWeight(spec: FontStyleSpec, fallback: FontWeight = FontWeight.Normal): FontWeight {
        if (spec.weight != 400) return FontWeight(spec.weight.coerceIn(100, 900))
        return when (spec.choice) {
            FONT_BOLD -> FontWeight.Bold
            FONT_MEDIUM -> FontWeight.Medium
            FONT_LIGHT -> FontWeight.Light
            else -> fallback
        }
    }

    fun fontFamilyFor(target: FontTarget, fallback: FontFamily = FontFamily.Default): FontFamily {
        userFontVersionState.intValue
        val spec = effectiveStyleSpec(target)
        val dir = if (initialized) filesDir else null
        return resolveChoice(dir, spec.choice).second ?: _userFontFamily ?: fallback
    }

    fun typefaceFor(target: FontTarget, fallback: Typeface = Typeface.DEFAULT): Typeface {
        userFontVersionState.intValue
        val spec = effectiveStyleSpec(target)
        val dir = if (initialized) filesDir else null
        return resolveChoice(dir, spec.choice).first ?: _userTypeface ?: fallback
    }

    fun resetTargetStyles(context: Context, vararg targets: FontTarget) {
        targets.forEach { target ->
            saveTargetStyle(
                context,
                target,
                FontStyleSpec(choice = if (target == FontTarget.MAIN) FONT_SYSTEM else "inherit"),
            )
        }
    }

    /** 按键主字 Typeface */
    val keyTypeface: Typeface get() = typefaceFor(FontTarget.KEY, _keyTypeface ?: Typeface.DEFAULT)
    /** 按键主字粗体 Typeface（用于编辑键盘方向标签等） */
    val keyFontTypeface: Typeface get() {
        userFontVersionState.intValue
        val base = keyTypeface
        return Typeface.create(base, Typeface.BOLD)
    }
    /** 字根与角标 Typeface */
    val keyLabelTypeface: Typeface get() = typefaceFor(FontTarget.CORNER, _keyLabelTypeface ?: chaiPuaTypeface)
    /** 候选项 Typeface */
    val candidateTypeface: Typeface get() = typefaceFor(FontTarget.CANDIDATE, _candidateTypeface ?: Typeface.DEFAULT)
    /** 注释/编码 Typeface */
    val commentTypeface: Typeface get() = typefaceFor(FontTarget.COMPOSING, _commentTypeface ?: Typeface.DEFAULT)

    /** 按键主字 FontFamily */
    val keyFontFamily: FontFamily get() = fontFamilyFor(FontTarget.KEY, _keyFontFamily ?: FontFamily.Default)
    /** 字根与角标 FontFamily */
    val keyLabelFontFamily: FontFamily get() = fontFamilyFor(FontTarget.CORNER, _keyLabelFontFamily ?: chaiPuaFontFamily)
    /** 编码 FontFamily */
    val composingFontFamily: FontFamily get() = fontFamilyFor(FontTarget.COMPOSING, _commentFontFamily ?: FontFamily.Default)
    /** 候选项 FontFamily */
    val candidateFontFamily: FontFamily get() = fontFamilyFor(FontTarget.CANDIDATE, _candidateFontFamily ?: FontFamily.Default)
    /** 注释 FontFamily */
    val commentFontFamily: FontFamily get() = fontFamilyFor(FontTarget.CANDIDATE, _commentFontFamily ?: FontFamily.Default)

    fun initialize(context: Context) {
        if (!initialized) {
            initialized = true
            assetManager = context.assets
            filesDir = context.filesDir
            rimeDir = File(filesDir, "rime")
        }
        applyUserFont(context)
    }

    /** 根据设置中的字体选择更新全局字体缓存并触发界面刷新。 */
    fun applyUserFont(context: Context) {
        refreshTargetSpecs(context)
        val choice = SettingsPreferences.getKeyboardFontChoice(context)
        applyFontChoice(context.filesDir, choice)
    }

    fun reload(context: Context) = applyUserFont(context)

    /** 删除已导入的字体文件，并将仍指向该字体的目标重置为默认/继承。 */
    fun deleteImportedFont(context: Context, choiceOrFileName: String): Boolean {
        val fileName = choiceOrFileName.removePrefix(FONT_CUSTOM_PREFIX)
        if (fileName.isBlank()) return false
        val targetKey = FONT_CUSTOM_PREFIX + fileName
        val file = File(File(context.filesDir, "fonts"), fileName)
        val deleted = !file.exists() || file.delete()
        customChoiceTypefaces.remove(targetKey)
        customChoiceFamilies.remove(targetKey)
        FontTarget.entries.forEach { target ->
            val spec = readTargetStyle(context, target)
            if (spec.choice == targetKey) {
                saveTargetStyle(
                    context,
                    target,
                    spec.copy(choice = if (target == FontTarget.MAIN) FONT_SYSTEM else "inherit"),
                )
            }
        }
        applyUserFont(context)
        return deleted
    }

    internal fun applyFontChoice(appFilesDir: File?, choice: String) {
        val (tf, ff) = resolveChoice(appFilesDir, choice)
        _userTypeface = tf
        _userFontFamily = ff
        _keyFontTypeface = null
        userFontVersionState.intValue++
    }

    /** 从系统文件选择器导入自定义字体（.ttf / .otf）并立即应用。 */
    fun importUserFont(context: Context, uri: Uri): Result<String> = runCatching {
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty()
        val ext = displayName.substringAfterLast('.', "ttf").lowercase().takeIf { it in setOf("ttf", "otf", "ttc") } ?: "ttf"
        val cleanBase = displayName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_\\-\\u4e00-\\u9fff]"), "_").take(32).ifBlank { "custom" }
        val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
        val dest = File(fontsDir, "${cleanBase}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: error("无法读取字体文件")
        // 验证字体文件可读
        val tf = Typeface.createFromFile(dest)
        requireNotNull(tf) { "无效的字体文件" }
        val choice = FONT_CUSTOM_PREFIX + dest.name
        SettingsPreferences.setKeyboardFontChoice(context, choice)
        applyFontChoice(context.filesDir, choice)
        displayName.ifBlank { dest.name }
    }

    fun customFontDisplayName(choice: String): String {
        if (!choice.startsWith(FONT_CUSTOM_PREFIX)) return ""
        val raw = choice.removePrefix(FONT_CUSTOM_PREFIX)
        return raw.replace(Regex("_\\d+\\.(ttf|otf|ttc)$"), ".$1")
    }

    /**
     * 加载自定义字体配置。
     * 在 KeysConfigHelper.loadConfig() 时调用，配置变更时也会重新调用。
     * 配置未变更时跳过重新解析（避免 reloadConfig 重复触发时反复加载大字体文件）。
     * 字体加载后缓存在内存中，后续直接使用缓存的 Typeface/FontFamily。
     */
    fun loadCustomFonts(config: KeyboardFontConfig) {
        if (!initialized) return
        val hash = config.hashCode()
        if (hash == loadedConfigHash) return
        loadedConfigHash = hash

        _keyTypeface = loadTypeface(config.keyFont)
        _keyLabelTypeface = loadTypeface(config.keyLabelFont)
        _candidateTypeface = loadTypeface(config.candidateFont)
        _commentTypeface = loadTypeface(config.commentFont)

        // 复用已解析的 Typeface 构造 FontFamily，避免同一字体文件被解析两次
        _keyFontFamily = loadFontFamily(config.keyFont, _keyTypeface)
        _keyLabelFontFamily = loadFontFamily(config.keyLabelFont, _keyLabelTypeface)
        _candidateFontFamily = loadFontFamily(config.candidateFont, _candidateTypeface)
        _commentFontFamily = loadFontFamily(config.commentFont, _commentTypeface)

        // 粗体缓存失效
        _keyFontTypeface = null

        Log.d(TAG, "Custom fonts loaded: key=${config.keyFont}, keyLabel=${config.keyLabelFont}, candidate=${config.candidateFont}, comment=${config.commentFont}")
    }

    /**
     * 解析字体路径为 File 对象。
     * 支持四种格式：
     * - 绝对路径（以 / 开头）：相对于应用数据根目录，如 /fonts/myfont.ttf → files/fonts/myfont.ttf
     * - rime/ 开头：相对于应用数据根目录，如 rime/fonts/myfont.ttf → files/rime/fonts/myfont.ttf
     * - 其他相对路径（包含 /）：相对于 rime/ 目录，如 fonts/myfont.ttf → files/rime/fonts/myfont.ttf
     * - 仅文件名（不包含 /）：仅在 rime/ 目录（配置文件同目录）查找
     */
    private fun resolveFontPath(fontPath: String): File {
        return when {
            fontPath.startsWith("/") -> File(filesDir, fontPath.removePrefix("/"))
            fontPath.startsWith("rime/") -> File(filesDir, fontPath)
            fontPath.contains("/") -> File(rimeDir, fontPath)
            else -> File(rimeDir, fontPath)
        }
    }

    /**
     * 加载 Typeface（用于 native Canvas）。
     * @return Typeface 或 null（文件不存在或加载失败）
     */
    private fun loadTypeface(fontPath: String): Typeface? {
        if (fontPath.isBlank()) return null
        val fontFile = resolveFontPath(fontPath)
        if (!fontFile.exists()) {
            Log.w(TAG, "Font file not found: ${fontFile.absolutePath}")
            return null
        }
        return try {
            Typeface.createFromFile(fontFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load typeface from ${fontFile.absolutePath}", e)
            null
        }
    }

    /**
     * 加载 FontFamily（用于 Compose Text）。
     * 优先复用已解析的 [typeface]，避免同一字体文件被重复解析。
     * @return FontFamily 或 null（文件不存在或加载失败）
     */
    private fun loadFontFamily(fontPath: String, typeface: Typeface?): FontFamily? {
        if (fontPath.isBlank()) return null
        if (typeface != null) return FontFamily(typeface)
        val fontFile = resolveFontPath(fontPath)
        if (!fontFile.exists()) {
            return null
        }
        return try {
            FontFamily(Typeface.createFromFile(fontFile))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load font family from ${fontFile.absolutePath}", e)
            null
        }
    }
}
