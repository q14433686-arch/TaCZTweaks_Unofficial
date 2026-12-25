package me.muksc.tacztweaks;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Strict TaCZ NeoForge 1.21.11 release-family validator.
 * <p>
 * The target dependency is TaCZ: Renovated, whose 1.21.11 line starts at
 * {@code 1.2.0+neoforge.1.21.11.R1}. A prefix check would accept malformed suffixes and could
 * not distinguish Fabric, wrong MC lines or malformed revision tags, so this validator matches
 * the complete friendly version and compares the revision numerically.
 * <p>
 * Accepted form (case-insensitive on the {@code r} marker):
 * <pre>
 *     1.2.0+neoforge.1.21.11.&lt;r|R&gt;&lt;digits&gt;[ -&lt;alphanum/dot pre-release&gt; ]...
 * </pre>
 * Examples:
 * <ul>
 *   <li>{@code 1.2.0+neoforge.1.21.11.R1}  — first 1.2.0 release on this line</li>
 *   <li>{@code 1.2.0+neoforge.1.21.11.R2}  — same release line</li>
 *   <li>{@code 1.2.0+neoforge.1.21.11.r10} — numeric compare, R10 &gt; R2 (no lex. trap)</li>
 *   <li>{@code 1.2.0+neoforge.1.21.11.R2-hotfix.1} — allowed pre-release/build suffix</li>
 * </ul>
 * Rejected: wrong core version (1.1.8 / 1.1.9), wrong platform/mc family (fabric, neoforge.26.2),
 * missing or malformed revision ({@code .r}, {@code .rx}, {@code .r-1}, {@code .r0}), Fabric builds,
 * null, and any "prefix + arbitrary junk" string.
 * <p>
 * The minimum is R1: unlike the old 1.1.8 NeoForge line (which shipped r0), Renovated 1.2.0 on
 * NeoForge 1.21.11 first shipped as R1.
 */
public final class TaczVersionSupport {

    /** Core TaCZ version this port is built against. */
    public static final String EXPECTED_CORE_VERSION = "1.2.0";

    /** Platform + Minecraft release file family token after the '+', e.g. {@code neoforge.1.21.11}. */
    public static final String EXPECTED_FAMILY = "neoforge.1.21.11";

    /**
     * Full strict pattern. Group 1 captures the numeric revision so we can compare it as
     * an integer (avoids the "R10 &lt; R2" lexicographic trap).
     */
    private static final Pattern PATTERN = Pattern.compile(
            "^" + Pattern.quote(EXPECTED_CORE_VERSION)
                    + "\\+" + Pattern.quote(EXPECTED_FAMILY)
                    + "\\.[rR](0|[1-9][0-9]*)"                 // revision: r0, R1, R10, ... (no leading zeros except r0)
                    + "(?:-[A-Za-z0-9]+(?:\\.[A-Za-z0-9]+)*)*" // optional -pre / -hotfix.1 / ...
                    + "$"
    );

    /** Minimum accepted revision on the NeoForge 1.21.11 1.2.0 line. The first release is R1. */
    private static final int MIN_REVISION = 1;

    private TaczVersionSupport() {
    }

    /**
     * @param version the raw {@code ModInfo.getVersion().toString()} for the {@code tacz} mod.
     * @return {@code true} iff the version belongs to the supported NeoForge 1.21.11 1.2.0
     *         release family (well-formed revision &ge; R1, and an optional sane suffix).
     */
    public static boolean isSupportedTaczVersion(String version) {
        if (version == null) return false;
        Matcher m = PATTERN.matcher(version);
        if (!m.matches()) return false;
        int rev;
        try {
            rev = Integer.parseInt(m.group(1));
        } catch (NumberFormatException e) {
            return false;
        }
        return rev >= MIN_REVISION;
    }

    /** Human-readable expected version range, for error messages. */
    public static String expectedDisplay() {
        return EXPECTED_CORE_VERSION + "+" + EXPECTED_FAMILY + ".R<n>  (R1 or later; numeric compare)";
    }
}