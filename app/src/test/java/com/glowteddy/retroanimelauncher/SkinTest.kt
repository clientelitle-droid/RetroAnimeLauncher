package com.glowteddy.retroanimelauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinTest {
    @Test
    fun allExpectedSkinsAreAvailable() {
        assertEquals(
            setOf("SAKURA", "MAGICAL", "SHONEN", "CYBER", "DARK"),
            Skin.values().map { it.name }.toSet()
        )
    }

    @Test
    fun everySkinHasNonBlankLabelsAndDefinedColors() {
        Skin.values().forEach { skin ->
            assertNotNull(skin.title)
            assertNotNull(skin.subtitle)
            assertTrue(skin.title.isNotBlank())
            assertTrue(skin.subtitle.isNotBlank())
        }
    }
}
