package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LangSchemeStructureTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun syncRuntimeMirrorPlacesSchemasUnderRimeLangSchemeByIsoCode() {
        val filesDir = tempFolder.newFolder("files")
        val legacyDir = File(filesDir, "lang_scheme/zh").apply { mkdirs() }
        File(legacyDir, "old.schema.yaml").writeText("legacy")

        val rimeDir = File(filesDir, "rime").apply { mkdirs() }
        File(rimeDir, "rime_ice.schema.yaml").writeText("schema:\n  schema_id: rime_ice\n")
        File(rimeDir, "rime_ice.custom.yaml").writeText("patch: {}\n")
        File(rimeDir, "cyime_english.schema.yaml").writeText("schema:\n  schema_id: cyime_english\n")
        File(rimeDir, "japanese.schema.yaml").writeText("schema:\n  schema_id: japanese\n")
        File(rimeDir, "spanish.schema.yaml").writeText("schema:\n  schema_id: spanish\n")
        File(rimeDir, "default.custom.yaml").writeText("patch: {}\n")

        LangSchemeStructure.syncRuntimeMirror(rimeDir, legacyFilesDir = filesDir)

        assertFalse("legacy sibling filesDir/lang_scheme should be cleaned up", File(filesDir, "lang_scheme").exists())
        assertTrue(File(rimeDir, "lang_scheme/zh/rime_ice.schema.yaml").isFile)
        assertTrue(File(rimeDir, "lang_scheme/zh/rime_ice.custom.yaml").isFile)
        assertTrue(File(rimeDir, "lang_scheme/en/cyime_english.schema.yaml").isFile)
        assertTrue(File(rimeDir, "lang_scheme/ja/japanese.schema.yaml").isFile)
        assertTrue(File(rimeDir, "lang_scheme/es/spanish.schema.yaml").isFile)
        assertFalse("default.custom.yaml stays in rime root", File(rimeDir, "lang_scheme/und/default.custom.yaml").exists())
    }

    @Test
    fun syncBackAndDeletePropagateBetweenLangSchemeAndRimeRoot() {
        val rimeDir = tempFolder.newFolder("rime")
        val rootSchema = File(rimeDir, "japanese.schema.yaml").apply { writeText("v1") }
        LangSchemeStructure.syncRuntimeMirror(rimeDir)

        val mirrored = File(rimeDir, "lang_scheme/ja/japanese.schema.yaml")
        assertTrue(mirrored.isFile)
        mirrored.writeText("v2-edited")
        assertTrue(LangSchemeStructure.syncBackIfLangScheme(rimeDir, mirrored))
        assertEquals("v2-edited", rootSchema.readText())

        assertTrue(LangSchemeStructure.deleteRootCounterpartIfLangScheme(rimeDir, mirrored))
        assertFalse(rootSchema.exists())
        assertTrue(mirrored.delete())

        LangSchemeStructure.syncRuntimeMirror(rimeDir)
        assertFalse("empty lang dir removed after schema deleted", File(rimeDir, "lang_scheme/ja").exists())
    }
}
