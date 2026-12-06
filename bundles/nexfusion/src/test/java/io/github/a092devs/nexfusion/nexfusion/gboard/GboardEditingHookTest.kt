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
        assertTrue(patchNames.contains("Rambler & Advanced Voice Typing"))
        assertTrue(patchNames.contains("AI Writing Tools & Flow mode"))
        assertTrue(patchNames.contains("Scan text (Camera OCR)"))
        assertTrue(patchNames.contains("Sign-to-Text (Signboard ASL)"))
        assertTrue(patchNames.contains("Rounded keycaps & shapes"))
        assertTrue(patchNames.contains("Cursor trackpad"))
        assertTrue(patchNames.contains("Keypress vibration intensity control"))
        assertTrue(patchNames.contains("Extended clipboard & screenshot chips"))
        assertTrue(patchNames.contains("Remove Translate Limit"))
        assertTrue(patchNames.contains("Force incognito mode"))
    }

    @Test
    fun `test patch descriptions and states`() {
        assertNotNull(GboardKeypressHaptics.description)
        assertNotNull(GboardClipboardEnhancements.description)
        assertNotNull(GboardTranslateLimit.description)
        assertNotNull(GboardForceIncognito.description)

        assertFalse(GboardKeypressHaptics.use)
        assertFalse(GboardForceIncognito.use)
        assertFalse(GboardDisablePhenotypeSync.use)
    }
}
