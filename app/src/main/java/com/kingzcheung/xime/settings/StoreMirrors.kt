package com.kingzcheung.xime.settings

import android.content.Context
import com.kingzcheung.xime.model.DownloadMirrors

/** 扩展商店来源：可在「设置 → 扩展」切换，默认指向 NyaIME-Res 资源仓库。 */
enum class StoreSource(val id: String, val label: String, val subtitle: String) {
    NYAIME_RES(
        "nyaime_res",
        "NyaIME-Res（默认）",
        "moriro/NyaIME-Res 资源仓库（含 jsDelivr 加速与魔搭回退）",
    ),
    CYIME_UPSTREAM(
        "cyime",
        "CyIME 官方源",
        "Cyletix/CyIME 官方仓库与魔搭镜像",
    ),
    MODELSCOPE(
        "modelscope",
        "魔搭国内镜像",
        "国内优先走 ModelScope 镜像直连",
    ),
    CUSTOM(
        "custom",
        "自定义商店",
        "使用自定义的 store/ 根地址（需以 https:// 开头）",
    );

    companion object {
        fun fromId(id: String?): StoreSource = entries.firstOrNull { it.id == id } ?: NYAIME_RES
    }
}

/**
 * 扩展商店（方案、词库、插件、模型索引）的下载线路。
 *
 * - 支持在「设置 → 扩展」切换来源商店（NyaIME-Res / CyIME 官方源 / 魔搭国内镜像 / 自定义）。
 * - 第三方文件（GitHub 上的方案包）：校验 sha256 后支持转走镜像线路，下载后照常校验。
 */
internal object StoreMirrors {
    const val MODELSCOPE_STORE = DownloadMirrors.CYIME_MODELSCOPE + "store/"
    private const val MODELSCOPE_MIRROR = MODELSCOPE_STORE + "mirror/"

    private const val KEY_STORE_SOURCE = "store_source"
    private const val KEY_CUSTOM_STORE_URL = "store_custom_url"

    val NYAIME_RES_BASE_URLS = listOf(
        "https://cdn.jsdelivr.net/gh/moriro/NyaIME-Res@main/store/",
        "https://fastly.jsdelivr.net/gh/moriro/NyaIME-Res@main/store/",
        "https://raw.githubusercontent.com/moriro/NyaIME-Res/main/store/",
    )

    val CYIME_UPSTREAM_BASE_URLS = listOf(
        MODELSCOPE_STORE,
        "https://cdn.jsdelivr.net/gh/Cyletix/CyIME@main/store/",
        "https://fastly.jsdelivr.net/gh/Cyletix/CyIME@main/store/",
        "https://raw.githubusercontent.com/Cyletix/CyIME/main/store/",
    )

    /** 商店 store/ 在各条线路上的前缀。 */
    private val ownStorePrefixes = listOf(
        "https://raw.githubusercontent.com/moriro/NyaIME-Res/main/store/",
        "https://cdn.jsdelivr.net/gh/moriro/NyaIME-Res@main/store/",
        "https://fastly.jsdelivr.net/gh/moriro/NyaIME-Res@main/store/",
        "https://raw.githubusercontent.com/Cyletix/CyIME/main/store/",
        "https://cdn.jsdelivr.net/gh/Cyletix/CyIME@main/store/",
        "https://fastly.jsdelivr.net/gh/Cyletix/CyIME@main/store/",
        MODELSCOPE_STORE,
    )

    fun selectedSource(context: Context): StoreSource =
        StoreSource.fromId(SettingsPreferences.getPrefsPublic(context).getString(KEY_STORE_SOURCE, StoreSource.NYAIME_RES.id))

    fun customStoreUrl(context: Context): String =
        SettingsPreferences.getPrefsPublic(context).getString(KEY_CUSTOM_STORE_URL, "").orEmpty().trim()

    fun setStoreSource(context: Context, source: StoreSource, customUrl: String? = null) {
        val editor = SettingsPreferences.getPrefsPublic(context).edit()
            .putString(KEY_STORE_SOURCE, source.id)
        if (customUrl != null) {
            editor.putString(KEY_CUSTOM_STORE_URL, customUrl.trim())
        }
        editor.apply()
    }

    fun normalizeCustomBase(raw: String): String? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("https://")) return null
        return trimmed.trimEnd('/') + "/"
    }

    fun baseUrlsFor(source: StoreSource, customUrl: String, preferDomestic: Boolean): List<String> = when (source) {
        StoreSource.NYAIME_RES -> (NYAIME_RES_BASE_URLS + MODELSCOPE_STORE).distinct()
        StoreSource.CYIME_UPSTREAM -> orderedBases(CYIME_UPSTREAM_BASE_URLS, preferDomestic)
        StoreSource.MODELSCOPE -> (listOf(MODELSCOPE_STORE) + NYAIME_RES_BASE_URLS).distinct()
        StoreSource.CUSTOM -> {
            val custom = normalizeCustomBase(customUrl)
            if (custom != null) (listOf(custom) + NYAIME_RES_BASE_URLS).distinct()
            else (NYAIME_RES_BASE_URLS + MODELSCOPE_STORE).distinct()
        }
    }

    fun activeBaseUrls(context: Context): List<String> =
        baseUrlsFor(selectedSource(context), customStoreUrl(context), DownloadMirrors.prefersDomestic(context))

    /** 商店目录的基址按地区排序：国内魔搭在前，海外魔搭在最后。 */
    fun orderedBases(bases: List<String>, preferDomestic: Boolean): List<String> {
        val all = bases.filter { it.isNotBlank() }.map { it.trimEnd('/') + "/" }.distinct()
        val (domestic, global) = all.partition { DownloadMirrors.isDomestic(it) }
        return if (preferDomestic) domestic + global else global + domestic
    }

    fun orderedBases(context: Context, bases: List<String>): List<String> {
        val normalized = bases.filter { it.isNotBlank() }.map { it.trimEnd('/') + "/" }.distinct()
        return when (selectedSource(context)) {
            StoreSource.NYAIME_RES, StoreSource.CUSTOM -> normalized
            StoreSource.CYIME_UPSTREAM, StoreSource.MODELSCOPE ->
                orderedBases(normalized, DownloadMirrors.prefersDomestic(context))
        }
    }

    /**
     * 一个商店文件的全部下载地址（已按地区排序）。没有 sha256 时只用原地址：换线路必须能校验内容。
     */
    fun fileCandidates(url: String, sha256: String?, storeBases: List<String>, preferDomestic: Boolean): List<String> {
        if (url.isBlank()) return emptyList()
        if (sha256.isNullOrBlank() || !sha256.trim().matches(Regex("[a-fA-F0-9]{64}"))) return listOf(url)
        val extra = mutableListOf<String>()
        val own = ownStorePrefixes.firstOrNull { url.startsWith(it) }
        if (own != null) {
            val relative = url.removePrefix(own)
            (storeBases + MODELSCOPE_STORE).forEach { extra += it.trimEnd('/') + "/" + relative }
        } else {
            mirrorPath(url)?.let { extra += MODELSCOPE_MIRROR + it }
            jsdelivrOf(url)?.let { extra += it }
        }
        return DownloadMirrors.candidates(url, extra, preferDomestic)
    }

    fun fileCandidates(context: Context, url: String, sha256: String?): List<String> =
        fileCandidates(url, sha256, KeysConfigHelper.loadXimeIndexConfig(context).baseUrls,
            DownloadMirrors.prefersDomestic(context))

    /** 第三方文件在魔搭里的转存路径：主机名 + 原路径（同步脚本用同一条规则）。 */
    internal fun mirrorPath(url: String): String? {
        val rest = url.substringAfter("https://", "").takeIf { it.isNotBlank() } ?: return null
        val host = rest.substringBefore('/')
        if (host !in setOf("raw.githubusercontent.com", "github.com")) return null
        val path = rest.substringAfter('/', "").substringBefore('?').substringBefore('#')
        return path.takeIf { it.isNotBlank() && ".." !in it }?.let { "$host/$it" }
    }

    /** raw.githubusercontent.com/<用户>/<仓库>/<提交>/<路径> → jsDelivr 的同一文件。 */
    internal fun jsdelivrOf(url: String): String? {
        val prefix = "https://raw.githubusercontent.com/"
        if (!url.startsWith(prefix)) return null
        val parts = url.removePrefix(prefix).split('/', limit = 4)
        if (parts.size < 4 || parts.any { it.isBlank() }) return null
        return "https://cdn.jsdelivr.net/gh/${parts[0]}/${parts[1]}@${parts[2]}/${parts[3]}"
    }
}
