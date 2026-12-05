package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RimeFileCategoryTest {
    private fun entry(name: String, isDir: Boolean = false, rel: String = name): CategorizedRimeEntry =
        CategorizedRimeEntry(
            file = File(rel),
            relativePath = rel,
            isDirectory = isDir,
            name = name,
            size = if (isDir) 0L else 128L,
            lastModified = 0L,
            category = RimeFileClassifier.classify(name, isDir, rel),
            isUserCustom = RimeFileClassifier.isUserCustom(name, rel),
        )

    @Test
    fun classifiesCommonRimeFilesIntoExpectedCategories() {
        assertEquals(RimeFileCategory.CUSTOM, RimeFileClassifier.classify("default.custom.yaml", false))
        assertEquals(RimeFileCategory.CUSTOM, RimeFileClassifier.classify("custom_phrase.txt", false))
        assertEquals(RimeFileCategory.CUSTOM, RimeFileClassifier.classify("rime_ice.userdb", true))
        assertEquals(RimeFileCategory.SCHEMA, RimeFileClassifier.classify("rime_ice.schema.yaml", false))
        assertEquals(RimeFileCategory.SCHEMA, RimeFileClassifier.classify("default.yaml", false))
        assertEquals(RimeFileCategory.DICTIONARY, RimeFileClassifier.classify("cn_dicts", true))
        assertEquals(RimeFileCategory.DICTIONARY, RimeFileClassifier.classify("8105.dict.yaml", false, "cn_dicts/8105.dict.yaml"))
        assertEquals(RimeFileCategory.SCRIPT_AND_LOOK, RimeFileClassifier.classify("lua", true))
        assertEquals(RimeFileCategory.SCRIPT_AND_LOOK, RimeFileClassifier.classify("date.lua", false, "lua/date.lua"))
        assertEquals(RimeFileCategory.SYSTEM_AND_CACHE, RimeFileClassifier.classify("build", true))
        assertEquals(RimeFileCategory.SYSTEM_AND_CACHE, RimeFileClassifier.classify("rime_ice.prism.bin", false, "build/rime_ice.prism.bin"))
    }

    @Test
    fun filtersAndBadgesWorkCorrectly() {
        val custom = entry("rime_ice.custom.yaml")
        val schema = entry("rime_ice.schema.yaml")
        val dict = entry("8105.dict.yaml", rel = "cn_dicts/8105.dict.yaml")
        val cache = entry("build", isDir = true)

        assertTrue(custom.isUserCustom)
        assertFalse(schema.isUserCustom)
        assertEquals("自定义", RimeFileClassifier.badgeFor(custom))
        assertEquals("方案", RimeFileClassifier.badgeFor(schema))
        assertEquals("词库", RimeFileClassifier.badgeFor(dict))
        assertEquals("缓存", RimeFileClassifier.badgeFor(cache))

        assertTrue(RimeFileClassifier.matchesFilter(custom, RimeFileQuickFilter.CUSTOM, ""))
        assertFalse(RimeFileClassifier.matchesFilter(schema, RimeFileQuickFilter.CUSTOM, ""))
        assertTrue(RimeFileClassifier.matchesFilter(schema, RimeFileQuickFilter.SCHEMA, "ice"))
        assertTrue(RimeFileClassifier.matchesFilter(dict, RimeFileQuickFilter.DICTIONARY, "cn_dicts"))
        assertFalse(RimeFileClassifier.matchesFilter(dict, RimeFileQuickFilter.DICTIONARY, "nonexistent"))
    }

    @Test
    fun textFormatsOpenDirectlyEditableWhileBinaryFormatsDoNot() {
        assertTrue(RimeFileClassifier.isDirectlyEditable("default.custom.yaml"))
        assertTrue(RimeFileClassifier.isDirectlyEditable("custom_phrase.txt"))
        assertTrue(RimeFileClassifier.isDirectlyEditable("date.lua"))
        assertTrue(RimeFileClassifier.isDirectlyEditable("8105.dict.yaml"))
        assertFalse(RimeFileClassifier.isDirectlyEditable("rime_ice.prism.bin"))
        assertFalse(RimeFileClassifier.isDirectlyEditable("rime-zh-hans.gram"))
        assertFalse(RimeFileClassifier.isDirectlyEditable("rime.log"))
    }
}
