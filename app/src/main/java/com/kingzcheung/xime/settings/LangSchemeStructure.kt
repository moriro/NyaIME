package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File

/**
 * 语言方案目录约定：按 ISO 639-1 语言代码分组存放于 `lang_scheme/{code}/`。
 *
 * - 安装包 assets：`assets/lang_scheme/{zh,en,ja,es,de,fr,it,ru,ko,vi,ms}/`
 * - 运行时目录：`filesDir/rime/lang_scheme/{code}/`（可在「Rime 配置文件」中直接浏览与编辑，
 *   所有语言方案均随包安装，默认仅编译部署中英日）
 */
object LangSchemeStructure {
    const val ROOT_DIR = "lang_scheme"

    /** 所有内置语言方案的 ISO 639-1 代码。 */
    val ISO_CODES: List<String> = listOf("zh", "en", "ja", "es", "de", "fr", "it", "ru", "ko", "vi", "ms")

    /** 默认编译并部署的语言（中、英、日）；其余语言方案已安装但按需开启后再编译部署。 */
    val DEFAULT_DEPLOYED_CODES: Set<String> = setOf("zh", "en", "ja")

    val ASSET_ROOTS: List<String> = ISO_CODES.map { "$ROOT_DIR/$it" }

    private val NON_SCHEMA_CUSTOMS = setOf("default", "xime", "user")

    fun assetDirFor(language: InputLanguage): String = "$ROOT_DIR/${language.id}"

    fun runtimeDir(rimeDir: File): File = File(rimeDir, ROOT_DIR)

    fun runtimeDir(context: Context): File = runtimeDir(SchemaManager.getRimeDir(context))

    fun runtimeDirFor(context: Context, isoCode: String): File = File(runtimeDir(context), isoCode)

    /** 依据方案 ID 归属到对应的 ISO 639-1 语言代码。 */
    fun isoCodeForSchema(schemaId: String): String {
        val lang = InputLanguage.forSchema(schemaId)
        return if (lang == InputLanguage.UNSPECIFIED) "und" else lang.id
    }

    /**
     * 将 rimeDir 中已安装的语言方案按 `rime/lang_scheme/{ISO 639-1}/` 结构同步，
     * 供「Rime 配置文件」直接按语言浏览和编辑；同时清理旧版 `filesDir/lang_scheme/`。
     */
    fun syncRuntimeMirror(context: Context, rimeDir: File = SchemaManager.getRimeDir(context)) {
        syncRuntimeMirror(rimeDir, legacyFilesDir = context.filesDir)
    }

    internal fun syncRuntimeMirror(rimeDir: File, legacyFilesDir: File? = null) {
        if (legacyFilesDir != null) {
            val legacy = File(legacyFilesDir, ROOT_DIR)
            if (legacy.exists() && runCatching { legacy.canonicalFile != runtimeDir(rimeDir).canonicalFile }.getOrDefault(true)) {
                runCatching { legacy.deleteRecursively() }
            }
        }
        val root = runtimeDir(rimeDir)
        val topFiles = rimeDir.listFiles { f -> f.isFile }.orEmpty()
        val schemaIds = topFiles
            .filter { it.name.endsWith(".schema.yaml") }
            .mapTo(mutableSetOf()) { it.name.removeSuffix(".schema.yaml") }

        val desiredByCode = mutableMapOf<String, MutableSet<String>>()
        for (file in topFiles) {
            val schemaId = when {
                file.name.endsWith(".schema.yaml") -> file.name.removeSuffix(".schema.yaml")
                file.name.endsWith(".custom.yaml") -> {
                    val id = file.name.removeSuffix(".custom.yaml")
                    if (id !in NON_SCHEMA_CUSTOMS && id in schemaIds) id else null
                }
                else -> null
            } ?: continue
            val code = isoCodeForSchema(schemaId)
            desiredByCode.getOrPut(code) { mutableSetOf() }.add(file.name)
            val destDir = File(root, code).apply { mkdirs() }
            val dest = File(destDir, file.name)
            if (!dest.isFile || dest.length() != file.length() || dest.lastModified() < file.lastModified()) {
                runCatching {
                    file.copyTo(dest, overwrite = true)
                    dest.setLastModified(file.lastModified())
                }
            }
        }

        // 清理已卸载方案的残留镜像，空语言目录一并移除
        root.listFiles { f -> f.isDirectory }.orEmpty().forEach { langDir ->
            val expected = desiredByCode[langDir.name].orEmpty()
            langDir.listFiles { f -> f.isFile }.orEmpty().forEach { mirror ->
                if (mirror.name !in expected) runCatching { mirror.delete() }
            }
            if (langDir.listFiles().isNullOrEmpty()) runCatching { langDir.delete() }
        }
    }

    /**
     * 判断 [file] 是否位于 `rime/lang_scheme/{code}/` 下的一级文件。
     */
    fun isLangSchemeFile(rimeDir: File, file: File): Boolean = runCatching {
        val rootCanonical = runtimeDir(rimeDir).canonicalFile
        file.parentFile?.parentFile?.canonicalFile == rootCanonical
    }.getOrDefault(false)

    /**
     * 在「Rime 配置文件」里保存 `lang_scheme/{code}/foo.yaml` 后，同步写回 `rime/foo.yaml`
     * 以便下次重新部署 Rime 时生效。
     */
    fun syncBackIfLangScheme(rimeDir: File, savedFile: File): Boolean {
        if (!savedFile.isFile || !isLangSchemeFile(rimeDir, savedFile)) return false
        val rootTarget = File(rimeDir, savedFile.name)
        return runCatching {
            savedFile.copyTo(rootTarget, overwrite = true)
            rootTarget.setLastModified(savedFile.lastModified())
            true
        }.getOrDefault(false)
    }

    /**
     * 删除 `lang_scheme/{code}/` 下的单个文件时，同步删除 `rime/` 根目录对应的文件，避免刷新后又被重建。
     */
    fun deleteRootCounterpartIfLangScheme(rimeDir: File, deletedFile: File): Boolean {
        if (!isLangSchemeFile(rimeDir, deletedFile)) return false
        val rootTarget = File(rimeDir, deletedFile.name)
        return rootTarget.isFile && rootTarget.delete()
    }
}
