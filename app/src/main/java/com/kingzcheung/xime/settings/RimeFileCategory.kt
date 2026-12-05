package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File
import java.io.FileNotFoundException

/**
 * Rime 文件浏览器纯 UI 分类视图（不移动、不修改 `files/rime/` 下任何物理文件路径）。
 */
enum class RimeFileCategory(val label: String, val subtitle: String) {
    CUSTOM("我的配置", "自定义补丁、用户词库与个人短语"),
    SCHEMA("语言方案", "输入方案、默认配置与符号规则"),
    DICTIONARY("词库与模型", "词典目录、词表、OpenCC 与语言模型"),
    SCRIPT_AND_LOOK("脚本与扩展", "Lua 脚本、字体与辅助配置"),
    SYSTEM_AND_CACHE("系统与缓存", "build 编译产物、二进制索引与日志"),
    ;
}

/** 快捷筛选标签。 */
enum class RimeFileQuickFilter(val label: String) {
    ALL("全部"),
    CUSTOM("自定义"),
    SCHEMA("方案"),
    DICTIONARY("词库"),
    ;
}

/** 相对于应用内置默认 `assets/rime/` 的改动状态。 */
enum class RimeDefaultDiffState(val label: String) {
    UNMODIFIED("默认"),
    MODIFIED("已更改"),
    USER_ADDED("新增"),
    UNKNOWN(""),
}

data class CategorizedRimeEntry(
    val file: File,
    val relativePath: String,
    val isDirectory: Boolean,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val category: RimeFileCategory,
    val isUserCustom: Boolean,
    val diffState: RimeDefaultDiffState = RimeDefaultDiffState.UNKNOWN,
)

object RimeFileClassifier {
    private val customExactNames = setOf(
        "user.yaml",
        "installation.yaml",
        "xime.yaml",
        "custom_phrase.txt",
        "custom_phrase_double.txt",
        "custom_phrase_super_2_tips.txt",
    )

    private val dictionaryDirNames = setOf(
        "cn_dicts",
        "en_dicts",
        "dicts",
        "opencc",
        "others",
        "rime_chinese",
        "rime_japanese",
        "rime_letters",
    )

    private val scriptDirNames = setOf(
        "lua",
        "fonts",
        "themes",
    )

    private val systemDirNames = setOf(
        "build",
        "sync",
        "trash",
        "cache",
        "logs",
    )

    fun isUserCustom(name: String, relativePath: String = name): Boolean {
        val lower = name.lowercase()
        val relLower = relativePath.lowercase().replace('\\', '/')
        if (lower in customExactNames) return true
        if (lower.endsWith(".custom.yaml")) return true
        if (lower.endsWith(".userdb") || relLower.contains(".userdb/")) return true
        if (lower.startsWith("custom_phrase") && lower.endsWith(".txt")) return true
        if (lower.startsWith("custom_pinyin_")) return true
        if (lower.startsWith("user_") && lower.endsWith(".dict.yaml")) return true
        return false
    }

    fun classify(name: String, isDirectory: Boolean, relativePath: String = name): RimeFileCategory {
        val lower = name.lowercase()
        val relLower = relativePath.lowercase().replace('\\', '/')

        if (isDirectory) {
            return when {
                lower.endsWith(".userdb") -> RimeFileCategory.CUSTOM
                lower in systemDirNames -> RimeFileCategory.SYSTEM_AND_CACHE
                lower in dictionaryDirNames -> RimeFileCategory.DICTIONARY
                lower in scriptDirNames -> RimeFileCategory.SCRIPT_AND_LOOK
                else -> RimeFileCategory.SCHEMA
            }
        }

        if (relLower.startsWith("build/") || relLower.startsWith("sync/") || relLower.startsWith("trash/")) {
            return RimeFileCategory.SYSTEM_AND_CACHE
        }
        if (lower.endsWith(".bin") || lower.endsWith(".log") || lower.endsWith(".lock") || lower.endsWith(".tmp")) {
            return RimeFileCategory.SYSTEM_AND_CACHE
        }
        if (isUserCustom(name, relativePath)) {
            return RimeFileCategory.CUSTOM
        }
        if (lower.endsWith(".lua") || relLower.startsWith("lua/") ||
            lower.endsWith(".ttf") || lower.endsWith(".otf") || lower.endsWith(".json")
        ) {
            return RimeFileCategory.SCRIPT_AND_LOOK
        }
        if (lower.endsWith(".dict.yaml") || lower.endsWith(".gram") ||
            lower.endsWith(".ocd2") || lower.endsWith(".ocd") ||
            relLower.startsWith("cn_dicts/") || relLower.startsWith("en_dicts/") ||
            relLower.startsWith("dicts/") || relLower.startsWith("opencc/") ||
            lower.endsWith(".txt")
        ) {
            return RimeFileCategory.DICTIONARY
        }
        if (lower.endsWith(".schema.yaml") || lower.endsWith(".yaml") || lower.endsWith(".yml")) {
            return RimeFileCategory.SCHEMA
        }
        return RimeFileCategory.SYSTEM_AND_CACHE
    }

    fun matchesFilter(entry: CategorizedRimeEntry, filter: RimeFileQuickFilter, query: String): Boolean {
        val filterOk = when (filter) {
            RimeFileQuickFilter.ALL -> true
            RimeFileQuickFilter.CUSTOM -> entry.isUserCustom || entry.category == RimeFileCategory.CUSTOM
            RimeFileQuickFilter.SCHEMA -> entry.category == RimeFileCategory.SCHEMA
            RimeFileQuickFilter.DICTIONARY -> entry.category == RimeFileCategory.DICTIONARY
        }
        if (!filterOk) return false
        val q = query.trim()
        if (q.isEmpty()) return true
        return entry.name.contains(q, ignoreCase = true) ||
            entry.relativePath.contains(q, ignoreCase = true)
    }

    private val editableTextExtensions = setOf(
        "yaml", "yml", "txt", "lua", "json", "dict", "cfg", "ini", "md", "tsv", "csv", "conf",
    )

    fun isDirectlyEditable(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in editableTextExtensions
    }

    /** 对比当前磁盘文件与安装包内置默认 `assets/rime/` 副本是否一致。 */
    fun diffAgainstBundledAsset(context: Context, relativePath: String, file: File): RimeDefaultDiffState {
        if (file.isDirectory || !isDirectlyEditable(file.name) || file.length() > 4L * 1024 * 1024) {
            return RimeDefaultDiffState.UNKNOWN
        }
        val norm = relativePath.replace('\\', '/').trimStart('/')
        return try {
            context.assets.open("rime/$norm").use { assetStream ->
                val diskBytes = file.readBytes()
                val assetBytes = assetStream.readBytes()
                if (diskBytes.contentEquals(assetBytes)) RimeDefaultDiffState.UNMODIFIED
                else RimeDefaultDiffState.MODIFIED
            }
        } catch (_: FileNotFoundException) {
            RimeDefaultDiffState.USER_ADDED
        } catch (_: Exception) {
            RimeDefaultDiffState.UNKNOWN
        }
    }

    fun readBundledAssetText(context: Context, relativePath: String): String? {
        val norm = relativePath.replace('\\', '/').trimStart('/')
        return try {
            context.assets.open("rime/$norm").use { stream ->
                val text = stream.bufferedReader(Charsets.UTF_8).readText()
                if (text.startsWith('\uFEFF')) text.substring(1) else text
            }
        } catch (_: Exception) {
            null
        }
    }

    fun badgeFor(entry: CategorizedRimeEntry): String? = when {
        entry.isUserCustom -> "自定义"
        entry.category == RimeFileCategory.SCHEMA && entry.name.endsWith(".schema.yaml", ignoreCase = true) -> "方案"
        entry.category == RimeFileCategory.DICTIONARY && entry.name.endsWith(".dict.yaml", ignoreCase = true) -> "词库"
        entry.category == RimeFileCategory.SCRIPT_AND_LOOK && entry.name.endsWith(".lua", ignoreCase = true) -> "脚本"
        entry.category == RimeFileCategory.SYSTEM_AND_CACHE && entry.name == "build" -> "缓存"
        else -> null
    }
}
