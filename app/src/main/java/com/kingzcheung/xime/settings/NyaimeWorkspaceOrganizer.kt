package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File

/**
 * Organizes and synchronizes the `#fg-ime-261213.175630` file tree under `context.filesDir`
 * so users can directly browse, copy, and edit `default_config`, `default_dic`,
 * `user_config`, and `user_dic` in the built-in Config File Browser.
 */
object NyaimeWorkspaceOrganizer {
    private const val MAX_MIRROR_TEXT_BYTES = 256 * 1024L
    private const val MAX_SMALL_DICT_BYTES = 128 * 1024L

    fun workspaceTopFolders(rootDir: File): List<File> = listOf(
        File(rootDir, "default_config"),
        File(rootDir, "default_dic"),
        File(rootDir, "user_config"),
        File(rootDir, "user_dic"),
    )

    fun isWorkspaceRootFile(rootDir: File, file: File): Boolean =
        file.absolutePath == rootDir.absolutePath

    fun isReadOnlyDefault(rootDir: File, file: File): Boolean {
        val path = file.absolutePath.replace('\\', '/')
        val defCfg = File(rootDir, "default_config").absolutePath.replace('\\', '/')
        val defDic = File(rootDir, "default_dic").absolutePath.replace('\\', '/')
        return path == defCfg || path.startsWith("$defCfg/") ||
            path == defDic || path.startsWith("$defDic/")
    }

    fun isUserEditableDir(rootDir: File, file: File): Boolean {
        val path = file.absolutePath.replace('\\', '/')
        val usrCfg = File(rootDir, "user_config").absolutePath.replace('\\', '/')
        val usrDic = File(rootDir, "user_dic").absolutePath.replace('\\', '/')
        return path == usrCfg || path.startsWith("$usrCfg/") ||
            path == usrDic || path.startsWith("$usrDic/")
    }

    fun folderSubtitle(relativePath: String): String {
        val norm = relativePath.trim('/', '\\').replace('\\', '/')
        return when (norm) {
            "default_config" -> "随包默认配置（只读 · 可复制至 user_config 编辑）"
            "default_dic" -> "随包内置词库目录（只读索引）"
            "user_config" -> "用户配置目录（覆盖 default_config · 可直接编辑）"
            "user_dic" -> "用户词库与短语（可直接编辑）"
            "default_config/key_exts", "user_config/key_exts" -> "按键扩展预设与自定义符号扩展"
            "default_config/num_panels", "user_config/num_panels" -> "数字面板布局配置"
            "default_config/nyaime_config", "user_config/nyaime_config" -> "NyaIME 设置、策略与引擎自定义"
            "default_config/panels", "user_config/panels" -> "独立主面板布局（不区分语言）"
            "default_config/schemes", "user_config/schemes" -> "输入方案与补丁配置"
            else -> ""
        }
    }

    @Synchronized
    fun syncWorkspace(
        context: Context,
        rootDir: File = context.filesDir,
        rimeDir: File = File(rootDir, "rime"),
    ): NyaimeRootLayout {
        val tree = NyaimeConfigDirs.syncBundledDefaults(context, rootDir)

        // 1. Ensure settings.yaml snapshot exists in user_config/nyaime_config
        val userSettingsFile = File(tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG), "settings.yaml")
        if (!userSettingsFile.exists()) {
            runCatching {
                userSettingsFile.writeText(SettingsYamlConfig.exportYamlWithHeader(context))
            }
        }

        // 2. Sync existing strategies into user_config/nyaime_config/strategies.yaml if missing
        val userStrategiesFile = File(
            tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG),
            InputStrategyStore.STRATEGIES_FILE_NAME,
        )
        if (!userStrategiesFile.exists() && InputStrategyStore.hasExplicitStrategies(context)) {
            runCatching {
                userStrategiesFile.writeText(
                    InputStrategyStore.encodeYaml(InputStrategyStore.loadAll(context, rootDir = rootDir))
                )
            }
        }

        // 3. Export custom main panels & custom number panels into user_config
        runCatching {
            CustomKeyboardLayouts.load(context).forEach { custom ->
                val target = File(tree.userCategoryDir(ConfigCategory.PANELS), "${custom.id}.yaml")
                if (!target.exists()) {
                    val kind = if (custom.mergedGroups.isNotEmpty()) LayoutKind.MERGED else LayoutKind.ALPHABETIC
                    val panel = PanelDefinition(
                        id = custom.id,
                        metadata = ConfigMetadata(
                            name = custom.name,
                            version = "1.0.261213",
                            localizedNames = mapOf("zh" to custom.name, "en" to custom.name),
                        ),
                        kind = kind,
                        rows = custom.rows,
                        widths = custom.widths,
                        hasSemicolon = custom.rows.flatten().any { it == ";" },
                        keycapStyle = if (custom.honeycomb) "honeycomb" else "custom",
                        builtIn = false,
                    )
                    target.writeText(PanelLibrary.encodeYaml(panel))
                }
            }
        }
        runCatching {
            NumberPanelLayouts.loadCustom(context).forEach { numPanel ->
                val target = File(tree.userCategoryDir(ConfigCategory.NUM_PANELS), "${numPanel.id}.yaml")
                if (!target.exists()) {
                    target.writeText(NumberPanelLayouts.encodeYaml(numPanel))
                }
            }
        }

        // 4. Mirror key config / schema / dictionary files between rimeDir and workspace tree
        if (rimeDir.isDirectory) {
            syncPairNewer(
                File(rimeDir, "xime.custom.yaml"),
                File(tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG), "xime.custom.yaml"),
            )
            syncPairNewer(
                File(rimeDir, "default.custom.yaml"),
                File(tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG), "default.custom.yaml"),
            )
            copyIfMissingOrChanged(
                File(rimeDir, "xime.yaml"),
                File(tree.defaultCategoryDir(ConfigCategory.NYAIME_CONFIG), "xime.yaml"),
            )
            copyIfMissingOrChanged(
                File(rimeDir, "default.yaml"),
                File(tree.defaultCategoryDir(ConfigCategory.NYAIME_CONFIG), "default.yaml"),
            )

            // Bundled schemas -> default_config/schemes ; user patches -> user_config/schemes
            rimeDir.listFiles()?.forEach { child ->
                if (!child.isFile) return@forEach
                val name = child.name
                when {
                    name.endsWith(".schema.yaml") && child.length() <= MAX_MIRROR_TEXT_BYTES -> {
                        val isCustomUserSchema = CustomKeyboardLayouts.isCustom(name.removeSuffix(".schema.yaml"))
                        val destDir = if (isCustomUserSchema) {
                            tree.userCategoryDir(ConfigCategory.SCHEMES)
                        } else {
                            tree.defaultCategoryDir(ConfigCategory.SCHEMES)
                        }
                        copyIfMissingOrChanged(child, File(destDir, name))
                    }
                    name.endsWith(".custom.yaml") &&
                        name != "xime.custom.yaml" &&
                        name != "default.custom.yaml" &&
                        child.length() <= MAX_MIRROR_TEXT_BYTES -> {
                        syncPairNewer(child, File(tree.userCategoryDir(ConfigCategory.SCHEMES), name))
                    }
                    name == "custom_phrase.txt" && child.length() <= MAX_MIRROR_TEXT_BYTES -> {
                        syncPairNewer(child, File(tree.userDicDir, name))
                    }
                    name.endsWith(".dict.yaml") && child.length() <= MAX_SMALL_DICT_BYTES -> {
                        copyIfMissingOrChanged(child, File(tree.defaultDicDir, name))
                    }
                }
            }
        }

        // Fallback xime.yaml from assets into default_config/nyaime_config if rime/ wasn't extracted yet
        val defaultXime = File(tree.defaultCategoryDir(ConfigCategory.NYAIME_CONFIG), "xime.yaml")
        if (!defaultXime.exists()) {
            runCatching {
                context.assets.open("rime/xime.yaml").use { input ->
                    defaultXime.writeBytes(input.readBytes())
                }
            }
        }

        // Write lightweight catalog of all bundled dictionaries in default_dic/dictionaries.yaml
        writeDictionariesCatalog(tree.defaultDicDir, rimeDir)

        return tree
    }

    /**
     * Copies a read-only default file (`default_config/...` or `default_dic/...`) into the matching
     * `user_config/...` or `user_dic/...` destination so users can safely customize it.
     */
    fun copyDefaultToUser(rootDir: File, defaultFile: File): File? {
        if (!defaultFile.isFile) return null
        val defCfg = File(rootDir, "default_config").absolutePath.replace('\\', '/')
        val defDic = File(rootDir, "default_dic").absolutePath.replace('\\', '/')
        val abs = defaultFile.absolutePath.replace('\\', '/')
        val target = when {
            abs.startsWith("$defCfg/") -> File(File(rootDir, "user_config"), abs.removePrefix("$defCfg/"))
            abs.startsWith("$defDic/") -> File(File(rootDir, "user_dic"), abs.removePrefix("$defDic/"))
            else -> return null
        }
        target.parentFile?.mkdirs()
        target.writeBytes(defaultFile.readBytes())
        return target
    }

    /** Applies edits made in `user_config/` or `user_dic/` back to runtime stores and `rime/`. */
    fun applyUserEdit(
        context: Context,
        file: File,
        rootDir: File = context.filesDir,
        rimeDir: File = File(rootDir, "rime"),
    ): String {
        val tree = NyaimeConfigDirs.ensureStructure(rootDir)
        val abs = file.absolutePath.replace('\\', '/')
        val nyaimeCfgPrefix = tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG).absolutePath.replace('\\', '/')
        val panelsPrefix = tree.userCategoryDir(ConfigCategory.PANELS).absolutePath.replace('\\', '/')
        val numPanelsPrefix = tree.userCategoryDir(ConfigCategory.NUM_PANELS).absolutePath.replace('\\', '/')
        val schemesPrefix = tree.userCategoryDir(ConfigCategory.SCHEMES).absolutePath.replace('\\', '/')
        val userDicPrefix = tree.userDicDir.absolutePath.replace('\\', '/')

        return when {
            abs == "$nyaimeCfgPrefix/${InputStrategyStore.STRATEGIES_FILE_NAME}" -> {
                InputStrategyStore.reloadFromDisk(context, rootDir)
                "已保存并刷新输入策略"
            }
            abs == "$nyaimeCfgPrefix/settings.yaml" -> {
                runCatching {
                    SettingsYamlConfig.importYaml(context, file.readText())
                }.fold(
                    onSuccess = { count -> "已保存并应用 $count 项设置" },
                    onFailure = { err -> "已保存文件（设置解析失败：${err.message}）" },
                )
            }
            abs.startsWith("$nyaimeCfgPrefix/") -> {
                if (rimeDir.isDirectory || file.name.endsWith(".custom.yaml")) {
                    rimeDir.mkdirs()
                    File(rimeDir, file.name).writeBytes(file.readBytes())
                }
                if (file.name == "xime.custom.yaml" || file.name == "xime.yaml") {
                    runCatching { KeysConfigHelper.loadConfig(context) }
                    "已保存并更新键盘配置"
                } else {
                    "已保存并同步至 Rime"
                }
            }
            abs.startsWith("$panelsPrefix/") -> {
                val panel = runCatching {
                    PanelLibrary.decodeYaml(file.readText(), builtIn = false, sourceFile = file.name)
                }.getOrNull()
                if (panel != null && KeysConfigHelper.activePanelOverride()?.id == panel.id) {
                    KeysConfigHelper.setActivePanelOverride(panel)
                }
                "已保存主面板配置"
            }
            abs.startsWith("$numPanelsPrefix/") -> {
                val numPanel = runCatching {
                    NumberPanelLayouts.decodeYaml(file.readText(), builtIn = false)
                }.getOrNull()
                if (numPanel != null) {
                    runCatching { NumberPanelLayouts.saveCustom(context, numPanel) }
                }
                "已保存数字面板配置"
            }
            abs.startsWith("$schemesPrefix/") -> {
                rimeDir.mkdirs()
                File(rimeDir, file.name).writeBytes(file.readBytes())
                "已同步至 Rime 方案目录（需重新部署生效）"
            }
            abs.startsWith("$userDicPrefix/") -> {
                rimeDir.mkdirs()
                File(rimeDir, file.name).writeBytes(file.readBytes())
                "已保存用户词库并同步至 Rime"
            }
            else -> "已保存"
        }
    }

    private fun writeDictionariesCatalog(defaultDicDir: File, rimeDir: File) {
        val entries = ArrayList<Pair<String, Long>>()
        if (rimeDir.isDirectory) {
            listOf("", "cn_dicts", "en_dicts", "opencc", "azookey/dictionary").forEach { sub ->
                val dir = if (sub.isEmpty()) rimeDir else File(rimeDir, sub)
                dir.listFiles()?.forEach { f ->
                    if (!f.isFile) return@forEach
                    val include = if (sub.isEmpty()) {
                        f.name.endsWith(".dict.yaml") || f.name.endsWith(".gram") || f.name.endsWith(".bin")
                    } else {
                        !f.name.startsWith(".")
                    }
                    if (include) {
                        val rel = if (sub.isEmpty()) f.name else "$sub/${f.name}"
                        entries += rel to f.length()
                    }
                }
            }
        }
        val body = buildString {
            appendLine("rime_root: ${AnnotatedYamlHeader.quoteValue(rimeDir.absolutePath)}")
            appendLine("dictionaries:")
            if (entries.isEmpty()) {
                appendLine("  []")
            } else {
                entries.sortedBy { it.first }.forEach { (rel, bytes) ->
                    append("  - path: ").appendLine(AnnotatedYamlHeader.quoteValue(rel))
                    append("    bytes: ").appendLine(bytes)
                }
            }
        }
        val content = AnnotatedYamlHeader.format(
            ConfigMetadata(
                name = "DefaultDictionaries",
                version = "1.0.261213",
                localizedNames = mapOf("zh" to "随包内置词库目录", "en" to "Bundled Dictionaries"),
            ),
            body,
        )
        val out = File(defaultDicDir, "dictionaries.yaml")
        if (!out.isFile || out.readText() != content) {
            runCatching { out.writeText(content) }
        }
    }

    private fun syncPairNewer(rimeFile: File, userFile: File) {
        val rExists = rimeFile.isFile
        val uExists = userFile.isFile
        when {
            rExists && !uExists -> copyIfMissingOrChanged(rimeFile, userFile)
            uExists && !rExists -> copyIfMissingOrChanged(userFile, rimeFile)
            rExists && uExists -> {
                if (rimeFile.lastModified() > userFile.lastModified() + 1000L) {
                    copyIfMissingOrChanged(rimeFile, userFile)
                } else if (userFile.lastModified() > rimeFile.lastModified() + 1000L) {
                    copyIfMissingOrChanged(userFile, rimeFile)
                }
            }
        }
    }

    private fun copyIfMissingOrChanged(src: File, dst: File) {
        if (!src.isFile) return
        val srcBytes = runCatching { src.readBytes() }.getOrNull() ?: return
        if (!dst.isFile || !dst.readBytes().contentEquals(srcBytes)) {
            runCatching {
                dst.parentFile?.mkdirs()
                dst.writeBytes(srcBytes)
            }
        }
    }
}
