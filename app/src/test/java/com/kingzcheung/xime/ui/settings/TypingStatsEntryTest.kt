package com.kingzcheung.xime.ui.settings

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 关掉打字统计后要能开回来（用户 11-13）：首页「智能」组里一直有一行带开关的打字统计，
 * 搜索结果的路径写的也是「智能」。标题栏右边的小字只在开着时显示，不能当唯一入口。
 */
class TypingStatsEntryTest {
    private val main = File("src/main/java/com/kingzcheung/xime/ui/settings/SettingsMainScreen.kt").readText()

    @Test fun smartSectionAlwaysShowsTheTypingStatsSwitch() {
        val assistSection = main.substringAfter("searchKey = \"辅助\"").substringBefore("searchKey = \"相关\"")
        assertTrue("辅助组里要有统计一行", assistSection.contains("TypingStatsSmartRow"))
        val row = main.substringAfter("private fun TypingStatsSmartRow").substringBefore("\n}\n")
        assertTrue(row.contains("SettingsToggleItem"))
        assertTrue("关着也要显示，不能提前 return", !row.contains("return"))
        val search = File("src/main/java/com/kingzcheung/xime/ui/settings/SettingsSearch.kt").readText()
        assertTrue(search.contains("page(\"统计\", assist, SettingsRoutes.TypingStats"))
    }
}
