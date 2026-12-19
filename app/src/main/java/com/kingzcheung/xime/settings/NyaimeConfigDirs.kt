package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File
import java.util.Locale

/**
 * Standardized NyaIME config and dictionary directory hierarchy (`#fg-ime-261213.175630`):
 *
 * ```
 * ├─default_config/
 * │  ├─key_exts/
 * │  ├─num_panels/
 * │  ├─nyaime_config/
 * │  ├─panels/
 * │  └─schemes/
 * ├─default_dic/
 * ├─user_config/
 * │  ├─key_exts/
 * │  ├─num_panels/
 * │  ├─nyaime_config/
 * │  ├─panels/
 * │  └─schemes/
 * └─user_dic/
 * ```
 */
enum class ConfigCategory(val dirName: String) {
    KEY_EXTS("key_exts"),
    NUM_PANELS("num_panels"),
    NYAIME_CONFIG("nyaime_config"),
    PANELS("panels"),
    SCHEMES("schemes"),
}

data class NyaimeRootLayout(val rootDir: File) {
    val defaultConfigDir: File get() = File(rootDir, "default_config")
    val defaultDicDir: File get() = File(rootDir, "default_dic")
    val userConfigDir: File get() = File(rootDir, "user_config")
    val userDicDir: File get() = File(rootDir, "user_dic")

    fun defaultCategoryDir(category: ConfigCategory): File = File(defaultConfigDir, category.dirName)
    fun userCategoryDir(category: ConfigCategory): File = File(userConfigDir, category.dirName)
}

data class ConfigFileEntry(
    val fileName: String,
    val content: String,
    val isUserOverride: Boolean,
    val file: File? = null,
)

object NyaimeConfigDirs {
    const val ASSET_DEFAULT_CONFIG = "default_config"

    fun layout(context: Context): NyaimeRootLayout = NyaimeRootLayout(context.filesDir)

    fun ensureStructure(rootDir: File): NyaimeRootLayout {
        val tree = NyaimeRootLayout(rootDir)
        tree.defaultConfigDir.mkdirs()
        tree.defaultDicDir.mkdirs()
        tree.userConfigDir.mkdirs()
        tree.userDicDir.mkdirs()
        ConfigCategory.entries.forEach { category ->
            tree.defaultCategoryDir(category).mkdirs()
            tree.userCategoryDir(category).mkdirs()
        }
        return tree
    }

    /**
     * Synchronizes bundled `assets/default_config/` into `filesDir/default_config/` and writes a
     * lightweight `default_dic/manifest.txt` pointer. Never modifies `user_config/` or `user_dic/`.
     */
    @Synchronized
    fun syncBundledDefaults(context: Context, rootDir: File = context.filesDir): NyaimeRootLayout {
        val tree = ensureStructure(rootDir)
        ConfigCategory.entries.forEach { category ->
            val assetRelDir = "$ASSET_DEFAULT_CONFIG/${category.dirName}"
            val targetDir = tree.defaultCategoryDir(category)
            val assetFiles = runCatching { context.assets.list(assetRelDir).orEmpty().toList() }
                .getOrDefault(emptyList())
            for (fileName in assetFiles) {
                val assetPath = "$assetRelDir/$fileName"
                val dest = File(targetDir, fileName)
                val bytes = runCatching {
                    context.assets.open(assetPath).use { it.readBytes() }
                }.getOrNull() ?: continue
                if (!dest.isFile || !dest.readBytes().contentEquals(bytes)) {
                    runCatching {
                        dest.parentFile?.mkdirs()
                        dest.writeBytes(bytes)
                    }
                }
            }
        }
        val manifest = File(tree.defaultDicDir, "manifest.txt")
        if (!manifest.exists()) {
            runCatching {
                manifest.writeText(
                    buildString {
                        appendLine("# NyaIME bundled dictionary catalog")
                        appendLine("rime_dir=${File(rootDir, "rime").absolutePath}")
                        appendLine("azookey_dir=${File(rootDir, "rime/azookey/dictionary").absolutePath}")
                    }
                )
            }
        }
        return tree
    }

    fun listMergedEntries(
        context: Context?,
        rootDir: File,
        category: ConfigCategory,
        extensions: Set<String> = setOf(".yaml", ".yml", ".txt"),
    ): List<ConfigFileEntry> {
        val tree = NyaimeRootLayout(rootDir)
        val normalizedExts = extensions.map { it.lowercase(Locale.ROOT) }.toSet()
        fun matchesExt(name: String): Boolean =
            normalizedExts.isEmpty() || normalizedExts.any { name.lowercase(Locale.ROOT).endsWith(it) }

        val merged = LinkedHashMap<String, ConfigFileEntry>()

        val defaultDir = tree.defaultCategoryDir(category)
        val diskDefaults = defaultDir.listFiles()
            ?.filter { it.isFile && matchesExt(it.name) }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) }
            .orEmpty()

        for (file in diskDefaults) {
            val content = runCatching { file.readText() }.getOrNull() ?: continue
            merged[file.name.lowercase(Locale.ROOT)] = ConfigFileEntry(
                fileName = file.name,
                content = content,
                isUserOverride = false,
                file = file,
            )
        }

        // Fallback to APK assets directly if default_config has not been synced to disk yet.
        if (context != null) {
            val assetDir = "$ASSET_DEFAULT_CONFIG/${category.dirName}"
            val assetNames = runCatching { context.assets.list(assetDir).orEmpty().toList() }
                .getOrDefault(emptyList())
                .filter(::matchesExt)
                .sortedBy { it.lowercase(Locale.ROOT) }
            for (name in assetNames) {
                val key = name.lowercase(Locale.ROOT)
                if (key !in merged) {
                    val content = runCatching {
                        context.assets.open("$assetDir/$name").bufferedReader().use { it.readText() }
                    }.getOrNull() ?: continue
                    merged[key] = ConfigFileEntry(
                        fileName = name,
                        content = content,
                        isUserOverride = false,
                        file = null,
                    )
                }
            }
        }

        val userDir = tree.userCategoryDir(category)
        val userFiles = userDir.listFiles()
            ?.filter { it.isFile && matchesExt(it.name) }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) }
            .orEmpty()
        for (file in userFiles) {
            val content = runCatching { file.readText() }.getOrNull() ?: continue
            merged[file.name.lowercase(Locale.ROOT)] = ConfigFileEntry(
                fileName = file.name,
                content = content,
                isUserOverride = true,
                file = file,
            )
        }

        return merged.values.toList()
    }

    fun writeUserFile(
        rootDir: File,
        category: ConfigCategory,
        fileName: String,
        content: String,
    ): File {
        val tree = ensureStructure(rootDir)
        val target = File(tree.userCategoryDir(category), fileName)
        target.parentFile?.mkdirs()
        target.writeText(content)
        return target
    }

    fun readUserFile(
        rootDir: File,
        category: ConfigCategory,
        fileName: String,
    ): String? {
        val file = File(NyaimeRootLayout(rootDir).userCategoryDir(category), fileName)
        return if (file.isFile) runCatching { file.readText() }.getOrNull() else null
    }

    fun deleteUserFile(
        rootDir: File,
        category: ConfigCategory,
        fileName: String,
    ): Boolean {
        val file = File(NyaimeRootLayout(rootDir).userCategoryDir(category), fileName)
        return file.exists() && file.delete()
    }
}
