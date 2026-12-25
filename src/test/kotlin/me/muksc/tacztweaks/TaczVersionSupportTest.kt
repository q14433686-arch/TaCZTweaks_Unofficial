package me.muksc.tacztweaks

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Guards the strict TaCZ: Renovated NeoForge 26.4.1 R1+ runtime version gate. */
class TaczVersionSupportTest {

    @Test
    fun `accepts R1 and later revisions of the NeoForge 26_4 family`() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R1"))
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.r1"))
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R2"))
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R10"))
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R1-hotfix"))
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R1-hotfix.1"))
    }

    @Test
    fun `rejects the pre-R1 revision`() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.r0"))
    }

    @Test
    fun `rejects other loaders and Minecraft families`() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+fabric.26.4.1.R2"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+fabric.26.2.R2"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r0"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.1.2.R1"))
        // The previous NeoForge line's last build must not pass the 26.4.1 gate.
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.2.R3-hotfix2"))
    }

    @Test
    fun `rejects wrong core versions`() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.1.9+neoforge.26.4.1.R1"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("2.0.0+neoforge.26.4.1.R1"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.1.8+neoforge.26.4.1.R1"))
    }

    @Test
    fun `rejects missing or malformed revisions`() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.Rx"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R-1"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R01"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R1hotfix"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1.R1/invalid"))
    }

    @Test
    fun `rejects prefix plus junk null and empty`() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.4.1EVIL"))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion(null))
        assertFalse(TaczVersionSupport.isSupportedTaczVersion(""))
    }
}
