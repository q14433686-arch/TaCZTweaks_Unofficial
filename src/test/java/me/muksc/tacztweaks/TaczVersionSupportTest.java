package me.muksc.tacztweaks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link TaczVersionSupport} — the NeoForge 1.21.11 1.2.0 release-family gate.
 * <p>
 * These tests intentionally do <b>not</b> boot Minecraft/NeoForge: the validator is pure-JDK
 * so {@code ./gradlew test} exercises it without any game runtime.
 * <p>
 * Acceptance contract:
 * <ul>
 *   <li>Accept: R1, R2, R10 (the 1.2.0 NeoForge 1.21.11 line starts at R1).</li>
 *   <li>Accept: sane pre-release suffix (e.g. {@code -hotfix.1}) on a valid family.</li>
 *   <li>Reject: null, wrong core version (1.1.8 / 1.1.9), wrong MC family, Fabric strings,
 *       malformed/too-low revision (r0, r01, …), "prefix + garbage".</li>
 *   <li>Revisions are compared numerically so r10 &gt; r2 (no lexicographic trap).</li>
 * </ul>
 */
class TaczVersionSupportTest {

    // ---- accept cases ----

    @Test
    void acceptsShippedRevision_R1() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.R1"),
                "shipped libs/tacz-1.2.0+neoforge.1.21.11.R1.jar MUST be accepted");
    }

    @Test
    void acceptsCapitalR2() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.R2"));
    }

    @Test
    void acceptsLowercaseR1() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r1"));
    }

    @Test
    void acceptsR10_numericCompare() {
        // Guard against the R10 < R2 lexicographic trap.
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.R10"));
    }

    @Test
    void acceptsLowerCaseLargeRevision() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r99"));
    }

    @Test
    void acceptsHotfixSuffix() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.R2-hotfix.1"),
                "reasonable hotfix/preview suffix on the right family must be accepted");
    }

    @Test
    void acceptsBetaPreSuffix() {
        assertTrue(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.R1-beta"));
    }

    // ---- reject cases ----

    @Test
    void rejectsNull() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion(null));
    }

    @Test
    void rejectsEmpty() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion(""));
    }

    @Test
    void rejectsOldCoreVersion_118() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.1.8+neoforge.1.21.11.R1"),
                "1.1.8 is the old line and must be rejected");
    }

    @Test
    void rejectsWrongCoreVersion_119() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.1.9+neoforge.1.21.11.R1"),
                "wrong core TaCZ version must be rejected");
    }

    @Test
    void rejectsRevisionZero() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r0"),
                "Renovated 1.2.0 1.21.11 starts at R1; r0 must be rejected");
    }

    @Test
    void rejectsWrongMCFamily_neoforge262() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.26.2.R1"),
                "wrong MC/NeoForge release family (26.2) must be rejected");
    }

    @Test
    void rejectsFabricString() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+fabric.1.21.11.R2"),
                "Fabric platform strings must be rejected");
    }

    @Test
    void rejectsFabricFamilyAlt() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+1.21.11-fabric.R2"));
    }

    @Test
    void rejectsMissingRevision() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11"),
                "revision suffix is mandatory");
    }

    @Test
    void rejectsBareRMarker() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r"));
    }

    @Test
    void rejectsNonNumericRevision() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.rx"));
    }

    @Test
    void rejectsNegativeRevision() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r-1"));
    }

    @Test
    void rejectsLeadingZeroRevision() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.r01"));
    }

    @Test
    void rejectsGarbageAfterPrefix() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11EVIL"),
                "'prefix + arbitrary junk' must not pass the gate");
    }

    @Test
    void rejectsGarbageAfterRevision() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0+neoforge.1.21.11.R1!!!"));
    }

    @Test
    void rejectsWrongPlatformSeparator() {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion("1.2.0-neoforge.1.21.11.R1"),
                "'-' instead of '+' between core and family is malformed");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "1.2.0+neoforge.1.21.11.R1 ",   // trailing space
            " 1.2.0+neoforge.1.21.11.R1",   // leading space
            "1.2.0+neoforge.1.21.11.R2;1",  // injected extra version
            "v1.2.0+neoforge.1.21.11.R1",   // leading 'v'
    })
    void rejectsIncorrectlyFormatted(String bad) {
        assertFalse(TaczVersionSupport.isSupportedTaczVersion(bad));
    }

    // ---- display helper ----

    @Test
    void expectedDisplayMentionsFamily() {
        String display = TaczVersionSupport.expectedDisplay();
        assertTrue(display.contains("1.2.0+neoforge.1.21.11"),
                "error message should carry the family token");
        assertTrue(display.contains("R1"), "error message should hint R1 is the minimum");
    }
}