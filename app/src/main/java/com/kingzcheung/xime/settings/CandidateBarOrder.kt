package com.kingzcheung.xime.settings

import android.content.Context

/**
 * 候选栏六大可视化槽位，支持用户自定义排序与显隐：
 * `{菜单icon} {编码icon} {候选词icon} {关闭候选icon} {展开/收起icon} {收起键盘icon}`
 */
enum class CandidateBarSlot(val id: String, val label: String) {
    MENU("menu", "菜单"),
    COMPOSING("composing", "编码"),
    CANDIDATES("candidates", "候选词"),
    CLOSE("close", "关闭候选"),
    EXPAND("expand", "展开/收起"),
    HIDE_KEYBOARD("hide_keyboard", "收起键盘"),
    ;

    val optional: Boolean get() = this != CANDIDATES

    companion object {
        val DEFAULT_ORDER: List<CandidateBarSlot> = listOf(
            MENU,
            COMPOSING,
            CANDIDATES,
            CLOSE,
            EXPAND,
            HIDE_KEYBOARD,
        )
        fun fromId(id: String): CandidateBarSlot? = entries.firstOrNull { it.id == id }
    }
}

data class CandidateBarLayoutConfig(
    val customEnabled: Boolean = false,
    val order: List<CandidateBarSlot> = CandidateBarSlot.DEFAULT_ORDER,
    val hidden: Set<CandidateBarSlot> = emptySet(),
    /** 关闭候选、展开收起候选、收起键盘 使用同一个自适应按钮。 */
    val mergeRightButtons: Boolean = true,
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

    fun moveToIndex(slot: CandidateBarSlot, targetIndex: Int): CandidateBarLayoutConfig {
        val index = order.indexOf(slot)
        val clamped = targetIndex.coerceIn(0, order.lastIndex)
        if (index < 0 || index == clamped) return this
        val next = order.toMutableList()
        next.removeAt(index)
        next.add(clamped, slot)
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
        const val KEY_MERGE_RIGHT = "candidate_bar_merge_right_buttons"
        val watchedKeys = setOf(KEY_ENABLED, KEY_ORDER, KEY_HIDDEN, KEY_MERGE_RIGHT)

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
                mergeRightButtons = prefs.getBoolean(KEY_MERGE_RIGHT, true),
            )
        }

        fun save(context: Context, config: CandidateBarLayoutConfig) {
            SettingsPreferences.getPrefsPublic(context).edit()
                .putBoolean(KEY_ENABLED, config.customEnabled)
                .putString(KEY_ORDER, config.order.joinToString(",") { it.id })
                .putString(KEY_HIDDEN, config.hidden.filter { it.optional }.joinToString(",") { it.id })
                .putBoolean(KEY_MERGE_RIGHT, config.mergeRightButtons)
                .apply()
        }

        fun reset(context: Context): CandidateBarLayoutConfig {
            val def = CandidateBarLayoutConfig()
            save(context, def)
            return def
        }
    }
}

/** 候选栏一键预设模板：点击直接填入对应的 6 槽位顺序与显隐状态。 */
enum class CandidateBarPreset(
    val label: String,
    val description: String,
    val rightKey: CandidateRightKey?,
) {
    FULL("完整 6 项", "菜单 · 编码 · 候选词 · 关闭 · 展开 · 收起键盘", null),
    DEFAULT("默认", "左侧菜单 + 候选词 + 右侧自适应", CandidateRightKey.EXPAND),
    CLASSIC("经典", "候选词 + 右侧展开与关闭", CandidateRightKey.CLOSE),
    RIGHT_HIDE("右侧收起", "左侧菜单 + 候选词 + 右侧收起", CandidateRightKey.HIDE),
    ;

    fun toConfig(): CandidateBarLayoutConfig = when (this) {
        FULL -> CandidateBarLayoutConfig(
            customEnabled = true,
            order = CandidateBarSlot.DEFAULT_ORDER,
            hidden = emptySet(),
            mergeRightButtons = false,
        )
        DEFAULT -> CandidateBarLayoutConfig(
            customEnabled = true,
            order = listOf(
                CandidateBarSlot.MENU,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.EXPAND,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.HIDE_KEYBOARD,
            ),
            hidden = setOf(CandidateBarSlot.COMPOSING, CandidateBarSlot.CLOSE, CandidateBarSlot.HIDE_KEYBOARD),
            mergeRightButtons = true,
        )
        CLASSIC -> CandidateBarLayoutConfig(
            customEnabled = true,
            order = listOf(
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.EXPAND,
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.MENU,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.HIDE_KEYBOARD,
            ),
            hidden = setOf(CandidateBarSlot.MENU, CandidateBarSlot.COMPOSING, CandidateBarSlot.HIDE_KEYBOARD),
            mergeRightButtons = false,
        )
        RIGHT_HIDE -> CandidateBarLayoutConfig(
            customEnabled = true,
            order = listOf(
                CandidateBarSlot.MENU,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.HIDE_KEYBOARD,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.EXPAND,
            ),
            hidden = setOf(CandidateBarSlot.COMPOSING, CandidateBarSlot.CLOSE, CandidateBarSlot.EXPAND),
            mergeRightButtons = true,
        )
    }
}
