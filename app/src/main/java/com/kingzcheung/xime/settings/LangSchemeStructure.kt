package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File

/**
 * 语言方案目录约定：按 ISO 639-1 语言代码分组存放于 `lang_scheme/{code}/`。
 *
 * - 安装包 assets：`assets/lang_scheme/{zh,en,ja,es,de,fr,it,ru,ko,vi,ms}/`
 * - 运行时镜像目录：`filesDir/lang_scheme/{code}/`（所有语言方案均随包安装，但默认仅编译部署中英日）
 */
object LangSchemeStructure {
    const val ROOT_DIR = "lang_scheme"

    /** 所有内置语言方案的 ISO 639-1 代码。 */
    val ISO_CODES: List<String> = listOf("zh", "en", "ja", "es", "de", "fr", "it", "ru", "ko", "vi", "ms")

    /** 默认编译并部署的语言（中、英、日）；其余语言方案已安装但按需开启后再编译部署。 */
    val DEFAULT_DEPLOYED_CODES: Set<String> = setOf("zh", "en", "ja")

    val ASSET_ROOTS: List<String> = ISO_CODES.map { "$ROOT_DIR/$it" }

    fun assetDirFor(language: InputLanguage): String = "$ROOT_DIR/${language.id}"

    fun runtimeDir(context: Context): File = File(context.filesDir, ROOT_DIR)

    fun runtimeDirFor(context: Context, isoCode: String): File = File(runtimeDir(context), isoCode)

    /** 依据方案 ID 归属到对应的 ISO 639-1 语言代码。 */
    fun isoCodeForSchema(schemaId: String): String {
        val lang = InputLanguage.forSchema(schemaId)
        return if (lang == InputLanguage.UNSPECIFIED) "und" else lang.id
    }

    /**
     * 将 rimeDir 中已安装的语言方案按 `lang_scheme/{ISO 639-1}/` 结构建立轻量索引目录，
     * 便于统一查看与管理所有已安装语言方案。
     */
    fun syncRuntimeMirror(context: Context, rimeDir: File) {
        val root = runtimeDir(context)
        val schemas = rimeDir.listFiles { f -> f.isFile && f.name.endsWith(".schema.yaml") }.orEmpty()
        for (schemaFile in schemas) {
            val schemaId = schemaFile.name.removeSuffix(".schema.yaml")
            val code = isoCodeForSchema(schemaId)
            val destDir = File(root, code).apply { mkdirs() }
            val dest = File(destDir, schemaFile.name)
            if (!dest.isFile || dest.length() != schemaFile.length() || dest.lastModified() < schemaFile.lastModified()) {
                runCatching { schemaFile.copyTo(dest, overwrite = true) }
            }
        }
    }
}
