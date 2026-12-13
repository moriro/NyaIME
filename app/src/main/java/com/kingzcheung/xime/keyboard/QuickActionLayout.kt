package com.kingzcheung.xime.keyboard

/**
 * 工具栏（上/下）与菜单共用一组快捷入口：同一入口最多出现在一处，其余为“未使用”。
 * 工具栏沿用旧的已保存顺序；“设置”不能被移出，否则用户无法回到设置页。
 */
data class QuickActionLayout(
    val toolbar: List<String>,
    val menu: List<String>,
    val bottom: List<String> = emptyList(),
) {
    /** 排列编辑器中的单一列表：分隔条之间即所在区域，拖过分隔条就换区。 */
    fun editorOrder(available: List<String>): List<String> =
        toolbar + MENU_DIVIDER + menu + BOTTOM_DIVIDER + bottom + UNUSED_DIVIDER +
            available.filter { id ->
                ToolbarButton.isSpacerBaseId(id) || (id !in toolbar && id !in menu && id !in bottom)
            }

    companion object {
        const val MENU_DIVIDER = "#menu"
        const val BOTTOM_DIVIDER = "#bottom"
        const val UNUSED_DIVIDER = "#unused"
        val PINNED = ToolbarButton.SETTINGS.id
        /** “设置”必须保留在工具栏或菜单中，不能被移到“不使用”。 */
        val PINNED_IDS = listOf(ToolbarButton.SETTINGS.id)
        /** 2026-10-31 起默认在菜单里的开关；已保存的菜单由 SettingsPreferences 插入一次。 */
        val MENU_TOGGLES_1031 = listOf(ToolbarButton.FLOATING, ToolbarButton.TRADITIONAL)

        fun normalize(toolbar: List<String>, menu: List<String>, bottom: List<String> = emptyList()): QuickActionLayout {
            // 旧版“固定内容”并入剪贴板：工具栏、下工具栏和菜单都按同一规则改写。
            val bar = ToolbarButton.normalizeIds(toolbar.filter { !it.startsWith("#") })
            val rest = ToolbarButton.normalizeIds(menu.filter { !it.startsWith("#") }).filter { it !in bar }.toMutableList()
            val bot = ToolbarButton.normalizeIds(bottom.filter { !it.startsWith("#") })
                .filter { it !in bar && it !in rest }
            for (pinnedId in PINNED_IDS) {
                if (pinnedId !in bar && pinnedId !in rest && pinnedId !in bot) rest.add(pinnedId)
            }
            return QuickActionLayout(bar, rest, bot)
        }

        /** 未保存过菜单时使用默认菜单，但不重复已放在工具栏上的入口。 */
        fun defaultMenu(toolbar: List<String>): List<String> {
            val base = ToolbarButton.DEFAULT_MENU.toMutableList()
            // 悬浮、简繁两个开关也默认放进菜单（用户 2026-10-31）；简繁只在拼音、双拼、仓颉键盘出现。
            base.addAll(base.indexOf(ToolbarButton.INCOGNITO) + 1, MENU_TOGGLES_1031)
            return (base + ToolbarButton.LAYOUT_GESTURES).map { it.id }.filter { it !in toolbar }
        }

        /**
         * 排列页只列当前键盘会出现的入口；保存时把没列出的（[hidden]，属于别的键盘）按原来的区和位置放回，
         * 不能因为这次没显示就从工具栏／菜单里删掉。
         */
        fun restoreHidden(edited: QuickActionLayout, original: QuickActionLayout, hidden: Set<String>): QuickActionLayout {
            fun merge(section: List<String>, originalSection: List<String>): List<String> {
                val result = section.filterNot { it in hidden }.toMutableList()
                originalSection.forEachIndexed { index, id ->
                    if (id in hidden) result.add(index.coerceAtMost(result.size), id)
                }
                return result
            }
            return normalize(merge(edited.toolbar, original.toolbar), merge(edited.menu, original.menu),
                merge(edited.bottom, original.bottom))
        }

        /**
         * 刚启用的插件按钮（[fresh]）放进菜单末尾；已在工具栏或菜单里的不动。
         * 以前启用插件后按钮落在「不使用」，键盘上找不到（用户 2026-11-02）。
         */
        fun withPluginButtons(
            toolbar: List<String>,
            menu: List<String>,
            fresh: List<String>,
            bottom: List<String> = emptyList(),
        ): List<String> {
            val result = menu.toMutableList()
            fresh.filter { it.isNotEmpty() && it !in toolbar && it !in result && it !in bottom }.forEach { id ->
                result.add(id)
            }
            return result
        }

        fun fromEditorOrder(order: List<String>): QuickActionLayout {
            val dividerIndices = listOf(
                MENU_DIVIDER to order.indexOf(MENU_DIVIDER),
                BOTTOM_DIVIDER to order.indexOf(BOTTOM_DIVIDER),
                UNUSED_DIVIDER to order.indexOf(UNUSED_DIVIDER),
            ).filter { it.second >= 0 }.sortedBy { it.second }
            if (dividerIndices.isEmpty()) return normalize(order, emptyList(), emptyList())
            val toolbar = order.subList(0, dividerIndices.first().second)
            var menu = emptyList<String>()
            var bottom = emptyList<String>()
            for (i in dividerIndices.indices) {
                val (tag, pos) = dividerIndices[i]
                val end = dividerIndices.getOrNull(i + 1)?.second ?: order.size
                val slice = order.subList((pos + 1).coerceAtMost(end), end)
                when (tag) {
                    MENU_DIVIDER -> menu = slice
                    BOTTOM_DIVIDER -> bottom = slice
                }
            }
            val usedIds = (toolbar + menu + bottom).toMutableSet()
            fun instantiateBaseSpacers(section: List<String>): List<String> = section.map { id ->
                val kind = ToolbarButton.spacerKindOf(id)?.takeIf { ToolbarButton.isSpacerBaseId(id) }
                if (kind != null) {
                    ToolbarButton.nextSpacerInstanceId(kind, usedIds).also { usedIds += it }
                } else {
                    id
                }
            }
            return normalize(instantiateBaseSpacers(toolbar), instantiateBaseSpacers(menu), instantiateBaseSpacers(bottom))
        }
    }
}
