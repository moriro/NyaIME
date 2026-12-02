package com.kingzcheung.xime.settings

import android.content.Context

/**
 * 候选栏五大可视化槽位，支持用户自定义排序与显隐：
 * `{菜单icon} {编码icon} {候选词icon} {展开/收起icon} {关候选/关键盘icon}`
 */
enum class CandidateBarSlot(val id: String, val label: String) {
    MENU("menu", "菜单"),
    COMPOSING("composing", "编码"),
    CANDIDATES("candidates", "候选词"),
    EXPAND("expand", "展开/收起"),
    CLOSE("close", "关候选/关键盘"),
    ;

    val optional: Boolean get() = this != CANDIDATES

    companion object {
        val DEFAULT_ORDER: List<CandidateBarSlot> = listOf(MENU, COMPOSING, CANDIDATES, EXPAND, CLOSE)
        fun fromId(id: String): CandidateBarSlot? = entries.firstOrNull { it.id == id }
    }
}

data class CandidateBarLayoutConfig(
    val customEnabled: Boolean = false,
    val order: List<CandidateBarSlot> = CandidateBarSlot.DEFAULT_ORDER,
    val hidden: Set<CandidateBarSlot> = emptySet(),
) {
    fun visibleSlots(): List<CandidateBarSlot> = order.filter { it !in hidden || !it.optional }

    fun move(slot: CandidateBarSlot, delta: Int): CandidateBarLayoutConfig {
        val index = order.indexOf(slot)
        val target = (index + delta).coerceIn(0, order.lastIndex)
        if (index < 0 || index == target) return this
        val next = order.toMutableList()
        next.removeAt(index)
        next.add(target, slot)
        return copy(customEnabled = true, order = next)
    }

    fun toggleVisibility(slot: CandidateBarSlot): CandidateBarLayoutConfig {
        if (!slot.optional) return this
        val nextHidden = if (slot in hidden) hidden - slot else hidden + slot
        return copy(customEnabled = true, hidden = nextHidden)
    }

    companion object {
        const val KEY_ENABLED = "candidate_bar_custom_order_enabled"
        const val KEY_ORDER = "candidate_bar_custom_order"
        const val KEY_HIDDEN = "candidate_bar_custom_hidden"
        val watchedKeys = setOf(KEY_ENABLED, KEY_ORDER, KEY_HIDDEN)

        fun parseOrder(raw: String?): List<CandidateBarSlot> {
            val parsed = raw.orEmpty()
                .split(',')
                .mapNotNull { CandidateBarSlot.fromId(it.trim()) }
                .distinct()
            val missing = CandidateBarSlot.DEFAULT_ORDER.filter { it !in parsed }
            return parsed + missing
        }

        fun parseHidden(raw: String?): Set<CandidateBarSlot> =
            raw.orEmpty()
                .split(',')
                .mapNotNull { CandidateBarSlot.fromId(it.trim()) }
                .filter { it.optional }
                .toSet()

        fun read(context: Context): CandidateBarLayoutConfig {
            val prefs = SettingsPreferences.getPrefsPublic(context)
            return CandidateBarLayoutConfig(
                customEnabled = prefs.getBoolean(KEY_ENABLED, false),
                order = parseOrder(prefs.getString(KEY_ORDER, null)),
                hidden = parseHidden(prefs.getString(KEY_HIDDEN, null)),
            )
        }

        fun save(context: Context, config: CandidateBarLayoutConfig) {
            SettingsPreferences.getPrefsPublic(context).edit()
                .putBoolean(KEY_ENABLED, config.customEnabled)
                .putString(KEY_ORDER, config.order.joinToString(",") { it.id })
                .putString(KEY_HIDDEN, config.hidden.filter { it.optional }.joinToString(",") { it.id })
                .apply()
        }

        fun reset(context: Context): CandidateBarLayoutConfig {
            val def = CandidateBarLayoutConfig()
            save(context, def)
            return def
        }
    }
}
