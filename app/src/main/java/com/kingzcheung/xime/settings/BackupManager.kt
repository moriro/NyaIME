package com.kingzcheung.xime.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.net.Uri
import com.kingzcheung.xime.BuildConfig
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class BackupCategory(val id: String, val label: String) {
    SETTINGS("settings", "设置配置"),
    PANELS_SCHEMES("panels_schemes", "面板/方案"),
    KEY_EXTENSIONS("key_extensions", "扩展字符"),
    DICTIONARIES("dictionaries", "词库"),
    LEARNING_DATA("learning_data", "学习词库"),
    CLIPBOARD("clipboard", "剪贴板"),
    ;

    companion object {
        val DEFAULT_EXPORT: Set<BackupCategory> = setOf(SETTINGS)
        val FULL_LEGACY: Set<BackupCategory> = setOf(SETTINGS, PANELS_SCHEMES, KEY_EXTENSIONS, DICTIONARIES, CLIPBOARD)
    }
}

/**
 * 本地备份与恢复：备份包只写到用户用系统文件选择器选定的位置，不经过插件或服务器。
 *
 * 备份包格式（v2，兼容 v1：`_xime_backup/` 前缀外的条目一律视为 rime 目录相对路径）：
 * - `_xime_backup/manifest.json`                    格式版本、应用版本、是否含个人数据
 * - `_xime_backup/settings.json`                    设置项（kime_settings，类型保留，剔除设备状态键）
 * - `_xime_backup/prefs/<name>.json`                其他设置文件（[SETTINGS_PREFS]）
 * - `_xime_backup/files/<path>`                     filesDir 下的设置/学习文件（[isFilesEntry]）
 * - `_xime_backup/cells/<name>`                     导入、下载的分类词库（[isCellEntry]），不论是否勾选个人数据
 * - `_xime_backup/clipboard.json`                   剪贴板文字记录（[ClipboardExport] 的 JSON，见 [clipboardBackupItems]），
 *   恢复时合并进剪贴板，已有的不重复；旧版恢复不认识这个条目，会跳过
 * - 包根的 rime 文件：`*.custom.yaml`、自定义布局方案、themes/ 背景图；
 *   勾选个人数据时另含 userdb（自造词与调频）、自定义短语与个人词库
 * - v1 的插件条目（plugin_configs/、plugins.xml、plugins/）仍可恢复，本地备份不再生成
 * - 以后的版本换了前缀和几个名字（[NewerBackupNames]）：读备份包的地方都先经过 [incomingEntry]，那样的备份包这一版也恢复得了
 *
 * 恢复走 [BackupRestoreTransaction]：先完整校验再落盘，失败回滚。
 */
object BackupManager {

    private const val TAG = "BackupManager"

    /** 备份包内元数据条目前缀（保留字，rime 目录不应有同名顶层文件）。 */
    const val META_PREFIX = "_xime_backup/"

    /** 备份包里的条目名：以后的版本用新前缀（[NewerBackupNames.META_PREFIX]）写的元数据条目当成 [META_PREFIX] 的，别的原样。读备份包的地方都先经过它。 */
    internal fun incomingEntry(name: String): String =
        if (name.startsWith(NewerBackupNames.META_PREFIX)) META_PREFIX + name.removePrefix(NewerBackupNames.META_PREFIX) else name

    const val FORMAT_VERSION = 2

    /** 设置项 SharedPreferences 文件名（SettingsPreferences.PREFS_NAME，此处避免依赖私有常量）。 */
    private const val PREFS_NAME_SETTINGS = "kime_settings"

    /** 除 kime_settings 外随备份保存的设置文件（字幕显示、手写公式模式、模型下载源）。 */
    internal val SETTINGS_PREFS = listOf("caption_mode", "handwriting", "model_download_source")

    /** 只带其中几个键的设置文件：clipboard_board 里还存着固定条目（pins），备份只带卡片行数、图片高度、图片张数、平铺/列表和图片占用上限。 */
    internal val PARTIAL_PREFS = mapOf("clipboard_board" to setOf("card_max_lines", "image_height", "recent_image_count", "list_layout", "image_cache_mb"))

    /** 只留 [keys] 里的键（[prefsToJson] 格式）。 */
    internal fun keepKeys(json: String, keys: Set<String>): String {
        val root = org.json.JSONObject(json)
        root.keys().asSequence().toList().filter { it !in keys }.forEach { root.remove(it) }
        return root.toString()
    }

    /** 描述本机部署/安装状态或指向未备份插件的键：导出不写，导入不覆盖（另含 `device_` 前缀的本机硬件判定）。 */
    internal val DEVICE_STATE_KEYS = setOf(
        "deployment_done", "builtin_schemas_merged", "deployment_hash", "rime_assets_version",
        "setup_completed", "installed_market_ids", "stt_online_plugin_id",
        "clipboard_sync_enabled", "clipboard_sync_plugin_id", "backup_plugin_id",
        "llm_api_key", LlmApiProfiles.KEY_PROFILES, LlmApiProfiles.KEY_ACTIVE_ID,
    )

    private const val MAX_ARCHIVE_BYTES = 256L * 1024 * 1024

    private val BACKUP_SUBDIRS = setOf("learning-profiles", "handwriting_templates", "handwriting_training", "user_config", "user_dic")

    private val HANDWRITING_FILES = setOf(
        "handwriting_templates/latin.json", "handwriting_templates/kana_och.json", "handwriting_training/samples.jsonl")

    /** filesDir 下允许经 `_xime_backup/files/` 往返的文件。 */
    internal fun isFilesEntry(relative: String, personal: Boolean): Boolean = when {
        relative == "custom-keyboard-layouts.json" -> true
        relative == DoublePinyinSchemes.FILE -> true
        relative.startsWith("user_config/") -> true
        relative.startsWith("user_dic/") -> true
        relative == "user_ngram_cache.json" -> personal
        relative.startsWith("learning-profiles/") && relative.endsWith(".json") &&
            relative.count { it == '/' } == 1 -> personal
        // 手写：边写边学的模板和训练页录的样本
        relative in HANDWRITING_FILES -> personal
        else -> false
    }

    /** 剪贴板记录在备份包里的条目。 */
    internal const val CLIPBOARD_ENTRY = META_PREFIX + "clipboard.json"

    /**
     * 备份带哪些剪贴板记录（用户 11-11 转述「备份不包括剪贴板」）：固定的和分组里的总是带；普通历史只在打开
     * 「包含剪贴板历史」时带。记下的密码（敏感）一律不带；图片不带（存在缓存目录，系统随时可能清）。
     */
    internal fun clipboardBackupItems(items: List<com.kingzcheung.xime.clipboard.ClipboardItem>, includeHistory: Boolean,
        inGroup: (com.kingzcheung.xime.clipboard.ClipboardItem) -> Boolean): List<com.kingzcheung.xime.clipboard.ClipboardItem> =
        com.kingzcheung.xime.clipboard.ClipboardExport.order(
            items.filter { !it.sensitive && (includeHistory || it.isPinned || inGroup(it)) }, includePinned = true)

    /** 本机要备份的剪贴板记录，写成 JSON；没有可带的或读不到时为 null（不影响其余备份）。 */
    private fun clipboardBackupJson(context: Context, includeHistory: Boolean): String? = runCatching {
        val groups = com.kingzcheung.xime.clipboard.ClipboardGroupStore.getInstance(context).state.value
        val all = kotlinx.coroutines.runBlocking {
            com.kingzcheung.xime.clipboard.ClipboardManager.getInstance(context).exportItems()
        }
        val items = clipboardBackupItems(all, includeHistory) { groups.groupOf("text:${it.id}") != null }
        if (items.isEmpty()) return@runCatching null
        java.io.StringWriter().also { out ->
            com.kingzcheung.xime.clipboard.ClipboardExport.write(items,
                com.kingzcheung.xime.clipboard.ClipboardExportFormat.JSON, out, System.currentTimeMillis()) { item ->
                groups.groupOf("text:${item.id}")?.name
            }
        }.toString()
    }.onFailure { Log.w(TAG, "clipboard backup skipped", it) }.getOrNull()

    /** 备份包里的剪贴板记录；没有（旧备份）或太大时为 null。 */
    internal fun clipboardEntry(bytes: ByteArray): String? = ZipInputStream(bytes.inputStream()).use { input ->
        generateSequence { input.nextEntry }.firstOrNull { incomingEntry(it.name) == CLIPBOARD_ENTRY } ?: return null
        val out = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            out.write(chunk, 0, read)
            if (out.size() > com.kingzcheung.xime.clipboard.ClipboardImport.MAX_FILE_BYTES) return null
        }
        out.toString(Charsets.UTF_8.name())
    }

    /** 分类词库目录（[CellDictionaryManager.store]）。 */
    internal const val CELLS_DIR = "cell-dictionaries"

    /**
     * 导入、下载的分类词库：词库文件、英文词表、启用状态和词条更新。随 APK 的内置词库不带，装好会自己补上。
     * 放在 `_xime_backup/cells/` 下：旧版恢复不认识这个目录会跳过，新备份在旧版上其余内容照样能恢复。
     */
    internal fun isCellEntry(name: String): Boolean =
        !name.contains('/') && !name.contains('\\') && !name.startsWith("cell_builtin_") && (name == "state.json" ||
            (name.startsWith("cell_") && (name.endsWith(".dict.yaml") || name.endsWith(".en.txt"))) ||
            (name.startsWith("word-updates-") && name.endsWith(".json")))

    /** rime 目录中属于设置（总是导出）的文件。 */
    internal fun isRimeSettingsFile(relative: String): Boolean =
        (!relative.contains('/') && relative.endsWith(".custom.yaml")) ||
            (!relative.contains('/') && relative.startsWith("custom_pinyin_") && relative.endsWith(".schema.yaml")) ||
            relative.startsWith("themes/")

    /** rime 目录中属于个人词库与学习数据的文件。 */
    internal fun isRimePersonalFile(relative: String): Boolean {
        val first = relative.substringBefore('/')
        // leveldb 的锁和运行日志不是数据，恢复时覆盖反而有害
        if (first.endsWith(".userdb")) return relative.substringAfterLast('/') !in setOf("LOCK", "LOG", "LOG.old")
        // 日语 azooKey 的学习记录（词典本身随 APK，不备份）
        if (relative.startsWith("azookey/memory/")) return true
        if (relative.contains('/')) return false
        return relative.endsWith(".userdb.txt") ||
            (relative.startsWith("custom_phrase") && relative.endsWith(".txt")) ||
            relative == EnglishWordMemory.FILE_NAME || relative == EnglishWordMemory.DEMOTED_FILE_NAME ||
            // 设置页「删掉的候选」：旧版本长按删掉、现在还屏蔽着的候选（九键、26 键各一份）
            relative == "t9-suppressed-v1.txt" || relative == "cyime-hidden-candidates.txt" ||
            // 补充词库生成的 user_cyime_cells_* 由补充词库设置重建，不算个人词库
            (relative.startsWith("user_") && !relative.startsWith("user_cyime_cells_") && relative.endsWith(".dict.yaml"))
    }

    /** 按类别列出备份要写入的文件：条目名 → 源文件（纯 JVM，便于单测）。 */
    internal fun localBackupFiles(filesDir: File, categories: Set<BackupCategory>): List<Pair<String, File>> {
        val result = mutableListOf<Pair<String, File>>()
        val rimeDir = File(filesDir, "rime")
        rimeDir.walkTopDown().filter { it.isFile }.forEach { file ->
            val relative = file.relativeTo(rimeDir).path.replace('\\', '/')
            val match = when {
                relative.startsWith("themes/") -> BackupCategory.SETTINGS in categories
                isRimeSettingsFile(relative) -> BackupCategory.PANELS_SCHEMES in categories
                isRimePersonalFile(relative) -> BackupCategory.LEARNING_DATA in categories
                else -> false
            }
            if (match) result += relative to file
        }
        filesDir.walkTopDown()
            .onEnter { dir ->
                val rel = if (dir == filesDir) "" else dir.relativeTo(filesDir).path.replace('\\', '/')
                dir == filesDir ||
                    (dir.parentFile == filesDir && dir.name in BACKUP_SUBDIRS) ||
                    rel.startsWith("user_config/") ||
                    rel.startsWith("user_dic/")
            }
            .filter { it.isFile }
            .forEach { file ->
                val relative = file.relativeTo(filesDir).path.replace('\\', '/')
                val include = when {
                    relative == "custom-keyboard-layouts.json" || relative == DoublePinyinSchemes.FILE ->
                        BackupCategory.PANELS_SCHEMES in categories
                    relative.startsWith("user_config/key_exts/") ->
                        BackupCategory.KEY_EXTENSIONS in categories
                    relative == "user_config/nyaime_config/settings.yaml" ->
                        BackupCategory.SETTINGS in categories
                    relative.startsWith("user_config/") ->
                        BackupCategory.PANELS_SCHEMES in categories
                    relative.startsWith("user_dic/") ->
                        BackupCategory.DICTIONARIES in categories
                    relative == "user_ngram_cache.json" ||
                        (relative.startsWith("learning-profiles/") && relative.endsWith(".json")) ||
                        relative in HANDWRITING_FILES ->
                        BackupCategory.LEARNING_DATA in categories
                    else -> false
                }
                if (include) result += (META_PREFIX + "files/" + relative) to file
            }
        if (BackupCategory.DICTIONARIES in categories) {
            File(filesDir, CELLS_DIR).listFiles().orEmpty()
                .filter { it.isFile && isCellEntry(it.name) }
                .forEach { result += (META_PREFIX + "cells/" + it.name) to it }
        }
        return result.sortedBy { it.first }
    }

    /** 列出本地备份要写入的文件：条目名 → 源文件（兼容旧调用）。 */
    internal fun localBackupFiles(filesDir: File, includePersonal: Boolean): List<Pair<String, File>> {
        val cats = linkedSetOf(
            BackupCategory.SETTINGS,
            BackupCategory.PANELS_SCHEMES,
            BackupCategory.KEY_EXTENSIONS,
            BackupCategory.DICTIONARIES,
        )
        if (includePersonal) cats += BackupCategory.LEARNING_DATA
        return localBackupFiles(filesDir, cats)
    }

    internal fun filterSettingsJson(json: String, categories: Set<BackupCategory>): String {
        val root = org.json.JSONObject(json)
        root.keys().asSequence().toList().forEach { key ->
            if (key in DEVICE_STATE_KEYS || key.startsWith("device_")) {
                root.remove(key)
                return@forEach
            }
            val keep = when {
                SettingsYamlConfig.isPanelSchemeKey(key) -> BackupCategory.PANELS_SCHEMES in categories
                SettingsYamlConfig.isKeyExtensionKey(key) -> BackupCategory.KEY_EXTENSIONS in categories
                SettingsYamlConfig.isPureSettingKey(key) -> BackupCategory.SETTINGS in categories
                else -> BackupCategory.SETTINGS in categories
            }
            if (!keep) root.remove(key)
        }
        return root.toString()
    }

    internal fun stripDeviceState(json: String): String {
        val root = org.json.JSONObject(json)
        root.keys().asSequence().toList()
            .filter { it in DEVICE_STATE_KEYS || it.startsWith("device_") }
            .forEach { root.remove(it) }
        return root.toString()
    }

    /** 按所选分类写本地备份包到 [output]，返回写入的文件数。 */
    fun writeSelectiveBackup(
        context: Context,
        output: OutputStream,
        categories: Set<BackupCategory>,
        clipboard: String? = null,
    ): Int {
        val files = localBackupFiles(context.filesDir, categories)
        ZipOutputStream(output).use { zos ->
            fun put(name: String, bytes: ByteArray) {
                zos.putNextEntry(ZipEntry(name)); zos.write(bytes); zos.closeEntry()
            }
            put(META_PREFIX + "manifest.json", org.json.JSONObject()
                .put("app", "NyaIME")
                .put("format", FORMAT_VERSION)
                .put("versionName", BuildConfig.VERSION_NAME)
                .put("versionCode", BuildConfig.VERSION_CODE)
                .put("createdAt", System.currentTimeMillis())
                .put("personalData", BackupCategory.LEARNING_DATA in categories)
                .put("categories", org.json.JSONArray(categories.map { it.id }))
                .toString(2).toByteArray(Charsets.UTF_8))
            val settings = prefsToJson(context.getSharedPreferences(PREFS_NAME_SETTINGS, Context.MODE_PRIVATE))
            put(META_PREFIX + "settings.json", filterSettingsJson(settings, categories).toByteArray(Charsets.UTF_8))
            if (BackupCategory.SETTINGS in categories) {
                SETTINGS_PREFS.forEach { name ->
                    val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    if (prefs.all.isNotEmpty()) put(META_PREFIX + "prefs/$name.json", prefsToJson(prefs).toByteArray(Charsets.UTF_8))
                }
                PARTIAL_PREFS.forEach { (name, keys) ->
                    val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    if (prefs.all.keys.any { it in keys })
                        put(META_PREFIX + "prefs/$name.json", keepKeys(prefsToJson(prefs), keys).toByteArray(Charsets.UTF_8))
                }
            }
            if (BackupCategory.CLIPBOARD in categories) {
                clipboard?.let { put(CLIPBOARD_ENTRY, it.toByteArray(Charsets.UTF_8)) }
            }
            files.forEach { (name, file) ->
                zos.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        Log.i(TAG, "Selective backup written: files=${files.size} categories=${categories.map { it.id }}")
        return files.size
    }

    /** 写本地备份包到 [output]，返回写入的文件数（不含设置 JSON）。[clipboard]：剪贴板记录 JSON，null 不写。 */
    fun writeLocalBackup(context: Context, output: OutputStream, includePersonal: Boolean, clipboard: String? = null): Int {
        val cats = linkedSetOf(
            BackupCategory.SETTINGS,
            BackupCategory.PANELS_SCHEMES,
            BackupCategory.KEY_EXTENSIONS,
            BackupCategory.DICTIONARIES,
            BackupCategory.CLIPBOARD,
        )
        if (includePersonal) cats += BackupCategory.LEARNING_DATA
        return writeSelectiveBackup(context, output, cats, clipboard)
    }

    /** 按所选分类导出到用户选择的文档 Uri。 */
    fun exportSelectiveTo(
        context: Context,
        uri: Uri,
        categories: Set<BackupCategory>,
        includeClipboardHistory: Boolean = false,
    ): Result<Int> = runCatching {
        val clipboard = if (BackupCategory.CLIPBOARD in categories) clipboardBackupJson(context, includeClipboardHistory) else null
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("无法写入所选位置")
        output.use { writeSelectiveBackup(context, it, categories, clipboard) }
    }.onFailure { Log.e(TAG, "exportSelectiveTo failed", it) }

    /** 导出到用户选择的文档 Uri。 */
    fun exportTo(context: Context, uri: Uri, includePersonal: Boolean, includeClipboardHistory: Boolean = false): Result<Int> {
        val cats = linkedSetOf(
            BackupCategory.SETTINGS,
            BackupCategory.PANELS_SCHEMES,
            BackupCategory.KEY_EXTENSIONS,
            BackupCategory.DICTIONARIES,
            BackupCategory.CLIPBOARD,
        )
        if (includePersonal) cats += BackupCategory.LEARNING_DATA
        return exportSelectiveTo(context, uri, cats, includeClipboardHistory)
    }

    /** 将备份包过滤为仅包含指定分类的条目，便于选择性恢复（不覆盖未选分类的数据）。 */
    internal fun filterArchiveBytes(bytes: ByteArray, categories: Set<BackupCategory>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            ZipInputStream(bytes.inputStream()).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) { zis.closeEntry(); continue }
                    val name = incomingEntry(entry.name)
                    val rel = name.removePrefix(META_PREFIX)
                    val metadata = name.startsWith(META_PREFIX)
                    when {
                        metadata && rel == "manifest.json" -> {
                            zos.putNextEntry(ZipEntry(entry.name))
                            zis.copyTo(zos)
                            zos.closeEntry()
                        }
                        metadata && rel == "settings.json" -> {
                            val filtered = filterSettingsJson(zis.readBytes().toString(Charsets.UTF_8), categories)
                            zos.putNextEntry(ZipEntry(entry.name))
                            zos.write(filtered.toByteArray(Charsets.UTF_8))
                            zos.closeEntry()
                        }
                        metadata && rel.startsWith("prefs/") && rel.endsWith(".json") -> {
                            if (BackupCategory.SETTINGS in categories) {
                                zos.putNextEntry(ZipEntry(entry.name))
                                zis.copyTo(zos)
                                zos.closeEntry()
                            }
                        }
                        metadata && rel == "clipboard.json" -> {
                            if (BackupCategory.CLIPBOARD in categories) {
                                zos.putNextEntry(ZipEntry(entry.name))
                                zis.copyTo(zos)
                                zos.closeEntry()
                            }
                        }
                        metadata && rel.startsWith("cells/") -> {
                            if (BackupCategory.DICTIONARIES in categories) {
                                zos.putNextEntry(ZipEntry(entry.name))
                                zis.copyTo(zos)
                                zos.closeEntry()
                            }
                        }
                        metadata && rel.startsWith("files/") -> {
                            val fileRel = rel.removePrefix("files/")
                            val keep = when {
                                fileRel == "custom-keyboard-layouts.json" || fileRel == DoublePinyinSchemes.FILE ->
                                    BackupCategory.PANELS_SCHEMES in categories
                                fileRel.startsWith("user_config/key_exts/") ->
                                    BackupCategory.KEY_EXTENSIONS in categories
                                fileRel == "user_config/nyaime_config/settings.yaml" ->
                                    BackupCategory.SETTINGS in categories
                                fileRel.startsWith("user_config/") ->
                                    BackupCategory.PANELS_SCHEMES in categories
                                fileRel.startsWith("user_dic/") ->
                                    BackupCategory.DICTIONARIES in categories
                                else -> BackupCategory.LEARNING_DATA in categories
                            }
                            if (keep) {
                                zos.putNextEntry(ZipEntry(entry.name))
                                zis.copyTo(zos)
                                zos.closeEntry()
                            }
                        }
                        !metadata -> {
                            val keep = when {
                                name.startsWith("themes/") -> BackupCategory.SETTINGS in categories
                                isRimeSettingsFile(name) -> BackupCategory.PANELS_SCHEMES in categories
                                isRimePersonalFile(name) -> BackupCategory.LEARNING_DATA in categories
                                else -> false
                            }
                            if (keep) {
                                zos.putNextEntry(ZipEntry(entry.name))
                                zis.copyTo(zos)
                                zos.closeEntry()
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }
        }
        return out.toByteArray()
    }

    /** 按勾选分类从备份恢复，仅应用选定分类。 */
    suspend fun importSelectiveBackup(
        context: Context,
        bytes: ByteArray,
        categories: Set<BackupCategory>,
    ): Result<Unit> {
        val filteredBytes = filterArchiveBytes(bytes, categories)
        restoreArchive(context, filteredBytes).onFailure { return Result.failure(it) }
        if (BackupCategory.CLIPBOARD in categories) {
            runCatching {
                clipboardEntry(filteredBytes)?.let { json ->
                    com.kingzcheung.xime.clipboard.ClipboardManager.getInstance(context)
                        .importItems(com.kingzcheung.xime.clipboard.ClipboardImport.parse(json))
                }
            }.onFailure { Log.w(TAG, "restore clipboard failed", it) }
        }
        if (BackupCategory.PANELS_SCHEMES in categories) {
            runCatching { CustomKeyboardLayouts.load(context) }
                .onFailure { Log.w(TAG, "reload custom layouts failed", it) }
            runCatching { DoublePinyinSchemes.install(context, SchemaManager.getRimeDir(context)) }
                .onFailure { Log.w(TAG, "regenerate double pinyin schemes failed", it) }
        }
        if (categories.any {
                it in setOf(
                    BackupCategory.PANELS_SCHEMES,
                    BackupCategory.KEY_EXTENSIONS,
                    BackupCategory.DICTIONARIES,
                    BackupCategory.LEARNING_DATA,
                )
            }
        ) {
            val deployed = runCatching { com.kingzcheung.xime.rime.RimeConfigHelper.redeploy(context) }.getOrDefault(false)
            if (!deployed) {
                return Result.failure(Exception("已导入所选内容，但输入方案重新部署失败，请在方案设置中重新部署"))
            }
        }
        return Result.success(Unit)
    }

    /** 读取用户选择的备份包；不是 CyIME 备份时拒绝，避免把任意 zip 解进 rime 目录。 */
    fun readBackup(context: Context, uri: Uri): Result<ByteArray> = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(chunk)
                if (read < 0) break
                total += read
                require(total <= MAX_ARCHIVE_BYTES) { "备份文件过大" }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: error("无法读取所选文件")
        require(isCyimeBackup(bytes)) { "所选文件不是 NyaIME 备份" }
        bytes
    }

    internal fun isCyimeBackup(bytes: ByteArray): Boolean = runCatching {
        ZipInputStream(bytes.inputStream()).use { input ->
            generateSequence { input.nextEntry }.any { incomingEntry(it.name) == META_PREFIX + "settings.json" }
        }
    }.getOrDefault(false)

    /** 恢复后重新部署 Rime 并刷新自定义布局缓存，使设置立即生效。 */
    suspend fun importBackup(context: Context, bytes: ByteArray): Result<Unit> {
        restoreArchive(context, bytes).onFailure { return Result.failure(it) }
        // 剪贴板记录合并进来，已有的不重复；这一步失败不算恢复失败。
        runCatching {
            clipboardEntry(bytes)?.let { json ->
                com.kingzcheung.xime.clipboard.ClipboardManager.getInstance(context)
                    .importItems(com.kingzcheung.xime.clipboard.ClipboardImport.parse(json))
            }
        }.onFailure { Log.w(TAG, "restore clipboard failed", it) }
        runCatching { CustomKeyboardLayouts.load(context) }
            .onFailure { Log.w(TAG, "reload custom layouts failed", it) }
        // 自定义双拼只备份键位表，方案文件按它重新生成。
        runCatching { DoublePinyinSchemes.install(context, SchemaManager.getRimeDir(context)) }
            .onFailure { Log.w(TAG, "regenerate double pinyin schemes failed", it) }
        val deployed = runCatching { com.kingzcheung.xime.rime.RimeConfigHelper.redeploy(context) }.getOrDefault(false)
        return if (deployed) Result.success(Unit)
        else Result.failure(Exception("设置已恢复，但输入方案重新部署失败，请在方案设置中重新部署"))
    }

    /** 校验 zip 条目路径并解压覆盖（rime 文件 + META 元数据路由），Android 入口。 */
    fun restoreArchive(context: Context, bytes: ByteArray): Result<Unit> {
        val filesDir = context.filesDir
        val store = object : BackupPreferenceStore {
            override fun validate(json: ByteArray) { parsePrefs(json) }
            override fun snapshot(name: String) = prefsToJson(context.getSharedPreferences(name, Context.MODE_PRIVATE)).toByteArray()
            override fun restore(name: String, json: ByteArray, replace: Boolean) {
                // 回滚快照（replace）原样写回；备份内容不覆盖本机部署状态
                val data = when {
                    replace -> json
                    name == PREFS_NAME_SETTINGS -> stripDeviceState(json.toString(Charsets.UTF_8)).toByteArray(Charsets.UTF_8)
                    // 只认允许的键，备份包写不进固定条目
                    name in PARTIAL_PREFS -> keepKeys(json.toString(Charsets.UTF_8), PARTIAL_PREFS.getValue(name)).toByteArray(Charsets.UTF_8)
                    else -> json
                }
                restorePrefsJson(context.getSharedPreferences(name, Context.MODE_PRIVATE), data, replace)
            }
        }
        return com.kingzcheung.xime.rime.RimeEngine.getInstance().restoreUserData {
            BackupRestoreTransaction.restore(filesDir, store, bytes)
        }.onSuccess {
            Log.i(TAG, "Restore done -> ${filesDir.path}")
        }.onFailure { e ->
            Log.e(TAG, "restoreArchive failed", e)
        }
    }

    // ---- prefs 备份/恢复（JSON，类型保留：b/i/l/f/s/ss） ----

    /** 序列化 prefs 全部键值（插件配置值为密文字符串，原样存取，不在备份链路解密）。 */
    fun prefsToJson(prefs: SharedPreferences): String {
        val root = org.json.JSONObject()
        for ((key, value) in prefs.all) {
            val entry = org.json.JSONObject()
            when (value) {
                is Boolean -> entry.put("t", "b").put("v", value)
                is Int -> entry.put("t", "i").put("v", value)
                is Long -> entry.put("t", "l").put("v", value)
                is Float -> entry.put("t", "f").put("v", value.toDouble())
                is String -> entry.put("t", "s").put("v", value)
                is Set<*> -> entry.put("t", "ss").put("v", org.json.JSONArray(value))
                else -> continue
            }
            root.put(key, entry)
        }
        return root.toString()
    }

    /** 按 [prefsToJson] 的类型标注恢复 prefs（合并写，不删除备份中不存在的新增键）。 */
    internal fun parsePrefs(json: ByteArray): Map<String, Any> {
        val root = org.json.JSONObject(json.toString(Charsets.UTF_8))
        return root.keys().asSequence().associateWith { key ->
            val entry = root.getJSONObject(key)
            when (entry.getString("t")) {
                "b" -> entry.getBoolean("v")
                "i" -> entry.getInt("v")
                "l" -> entry.getLong("v")
                "f" -> entry.getDouble("v").toFloat()
                "s" -> entry.getString("v")
                "ss" -> entry.getJSONArray("v").let { arr ->
                    (0 until arr.length()).mapTo(mutableSetOf()) { arr.getString(it) }
                }
                else -> error("不支持的设置类型: $key")
            }
        }
    }

    fun restorePrefsJson(prefs: SharedPreferences, json: ByteArray, replace: Boolean = false) {
        val values = parsePrefs(json)
        val editor = prefs.edit()
        if (replace) editor.clear()
        values.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        check(editor.commit()) { "写入设置失败" }
    }

    /** 文件管理导出的设置条目；插件配置可能含密码，插件及其注册表一律不打包。 */
    internal fun collectMetaEntries(context: Context): List<Pair<String, ByteArray>> {
        val entries = mutableListOf<Pair<String, ByteArray>>()
        val settingsPrefs = context.getSharedPreferences(PREFS_NAME_SETTINGS, Context.MODE_PRIVATE)
        entries += (META_PREFIX + "settings.json") to
            stripDeviceState(prefsToJson(settingsPrefs)).toByteArray(Charsets.UTF_8)
        return entries
    }
}
