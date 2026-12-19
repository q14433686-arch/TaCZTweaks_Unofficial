package me.muksc.tacztweaks

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Guards the runtime TaCZ version gate for the current Minecraft release family.
 *
 * The gate accepts any `1.2.0+fabric.26.1.2.R<n>` where `n >= 1`, optionally followed by a
 * legal build suffix such as `-hotfix` or `-preview`. Wrong Minecraft / TaCZ core / Fabric
 * release-family versions, revisions below the floor and malformed strings must be rejected.
 * The revision is compared numerically so `R10` is not mistakenly seen as lower than `R2`.
 *
 * 2026-12-14: the floor moved from R2 to R1 because upstream bumped its core version from
 * 1.1.8 to 1.2.0. The R2 floor belonged to the 1.1.8 line, whose R1 predated the APIs this
 * mod needs; the 1.2.0 line ships as R1.
 */
class TaCZTweaksVersionTest {

    @Test
    fun `accepts R1 and later revisions in the current release family`() {
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R1"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R1-hotfix"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R3"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R3-hotfix"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R10"))
        assertTrue(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R10-preview"))
    }

    @Test
    fun `accepts the declared baseline itself`() {
        assertTrue(TaCZTweaks.isSupportedTaczVersion(TaCZTweaks.SUPPORTED_TACZ_VERSION))
    }

    @Test
    fun `rejects the previous 1_1_8 hook surface`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.1.8+fabric.26.1.2.R2"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.1.8+fabric.26.1.2.R3-hotfix"))
    }

    @Test
    fun `rejects a version without the revision marker`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2"))
    }

    @Test
    fun `rejects malformed revision suffix`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R1/invalid"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.1.2.R1hotfix"))
    }

    @Test
    fun `rejects a bare core version without the fabric family`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0"))
    }

    @Test
    fun `rejects a different TaCZ core version`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.1+fabric.26.1.2.R1"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("2.0.0+fabric.26.1.2.R1"))
    }

    @Test
    fun `rejects a different fabric release family`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.1.21.11.R1"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.2.R1"))
        assertFalse(TaCZTweaks.isSupportedTaczVersion("1.2.0+fabric.26.3.R1"))
    }

    @Test
    fun `rejects null`() {
        assertFalse(TaCZTweaks.isSupportedTaczVersion(null))
        assertFalse(TaCZTweaks.isSupportedTaczVersion(""))
    }
}
