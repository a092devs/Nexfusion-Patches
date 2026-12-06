package io.github.a092devs.nexfusion.nexfusion.gboard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GboardEditingHookTest {

    @Test
    fun `test GboardPatches registration contains GLYPHCHEMY ported patches without duplicates`() {
        val names = GboardPatches.map { it.name }
        assertEquals(names.size, names.toSet().size, "Gboard patch names must not duplicate")
        val patchNames = names.toSet()
        assertTrue(patchNames.contains("NexFusion settings"))
        assertTrue(patchNames.contains("New toolbar menu"))
        assertTrue(patchNames.contains("Key shapes"))
        assertTrue(patchNames.contains("Cursor trackpad"))
        assertTrue(patchNames.contains("Modern haptics"))
        assertTrue(patchNames.contains("Clipboard enhancements"))
        assertTrue(patchNames.contains("Remove Translate Limit"))
        assertTrue(patchNames.contains("Force incognito mode"))
    }

    @Test
    fun `test patch descriptions and states`() {
        assertNotNull(GboardModernHaptics.description)
        assertNotNull(GboardClipboardEnhancements.description)
        assertNotNull(GboardTranslateLimit.description)
        assertNotNull(GboardForceIncognito.description)

        assertFalse(GboardModernHaptics.use)
        assertFalse(GboardForceIncognito.use)
        assertFalse(GboardDisablePhenotypeSync.use)
    }
}
