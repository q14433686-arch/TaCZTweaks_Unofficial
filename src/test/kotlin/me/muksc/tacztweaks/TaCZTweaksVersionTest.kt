package me.muksc.tacztweaks

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The runtime gate must accept its own declared 26.2 baseline and reject the other lines.
 *
 * 2026-12-14: upstream moved the core version from 1.1.8 to 1.2.0 on every Minecraft line.
 * The 1.1.8 line required R2 here because its R1 predated the APIs this mod needs; the
 * 1.2.0 line ships as R1 and has no R2 yet, so the floor moved down with the family. These
 * literals are the only place that must be revisited if that happens again.
 */
class TaCZTweaksVersionTest {
    @Test
    fun `accepts the exact TaCZ build this branch depends on`() {
        assertTrue(TaCZTweaks.isSupportedTaczVersion(TaCZTweaks.SUPPORTED_TACZ_VERSION))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.2.R1"))
    }

    @Test
    fun `accepts hotfixes and later revisions in the same family`() {
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.2.R1-hotfix"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.2.R3"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.2.R10"))
    }

    @Test
    fun `rejects unrelated TaCZ builds`() {
        // The 1.1.8 hook surface is gone from 1.2.0 upstream.
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.1.8+fabric.26.2.R2"))
        // Other Minecraft lines must not satisfy this branch.
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.3.R1"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R1"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.1.9+fabric.26.2.R2"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.2.RX"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion(null))
    }
}
