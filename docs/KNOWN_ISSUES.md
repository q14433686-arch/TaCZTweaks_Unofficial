# Known issues and validation gaps

## Offline-verified port; nothing has run on 26.4.1 yet

On 2026-12-26 the 26.4.1 line was adapted on the maintainer Windows machine (JDK 25): offline
Kotlin/Java main-source compilation passed against the 26.4.1 Fabric vanilla client jar plus the
NeoForge 26.4.0.34 library set and the actual 26.4.1 `libs/` jars; consistency, icon and
pure-JDK unit-test gates passed; the strict audit reported only the two expected misses caused by
the unpatched vanilla jar lacking NeoForge's six-argument `BlocksAttacks#hurtBlockingItem`
overload. No `gradlew build` (this machine cannot resolve `maven.neoforged.net`), no client launch,
no dedicated-server start and no gameplay scenario has been executed for this line. The 26.2
line's build/smoke results do not carry over. Everything below is a gap to close, not a regression
that was observed.

Outstanding (in dependency order):

- successful resolution of `maven.neoforged.net` / the real 26.4.1.5-beta patched jar;
- first green CI `build` (`.github/workflows/build.yml`) including unit tests and release gates;
- `scripts/audit_port.py --strict` against the real 26.4.1.5-beta patched jar (expected 0/0);
- dedicated-server startup and `scripts/check_server_log.py` showing `Done (...)!`;
- a per-scenario record for gun / ADS / reload / unload / config screen / datapack reload;
- runtime matrices for Sound Physics, First Aid, Pillager's Gun and protection mods.

## Block-break protection is weaker than on Fabric

Fabric exposes `PlayerBlockBreakEvents.BEFORE / CANCELED / AFTER`. NeoForge 26.4.1.x exposes the
cancellable `net.neoforged.neoforge.event.level.block.BreakBlockEvent`, fired for the break attempt,
but no equivalent three-phase chain.

Bullet/melee block destruction therefore checks `Level#mayInteract` and posts a `BreakBlockEvent`.
Claim/protection mods that rely on Fabric's canceled/after notifications may not receive an equivalent
callback. Internal break-progress cleanup listens at `EventPriority.LOWEST` and ignores canceled
events, which only approximates “the block is about to be removed.” Specific protection mods are
untested. This is a documented semantic downgrade, not a completed compatibility fix.

## Shield durability depends on a NeoForge-patched call site

NeoForge 26.4.1.x patches `LivingEntity#applyItemBlocking` to invoke the six-argument overload:

```text
BlocksAttacks#hurtBlockingItem(Level, ItemStack, LivingEntity, InteractionHand, float, int)
```

The six-argument wrap is the only shield path on this line (default `require = 1`). The vanilla
five-argument wrapper inherited from 26.1.2/26.2 was removed because NeoForge's patch rewrites
`LivingEntity#applyItemBlocking` to call only the six-argument overload; keeping the five-argument
wrap would be dead code and a strict-audit error. The target call site was verified from the
NeoForge `26.4.x` `BlocksAttacks.java.patch` / `LivingEntity.java.patch` sources, but the actual
26.4.1.5-beta patched jar could not be downloaded on this machine, so the offline strict audit
against the unpatched 26.4.1 Fabric vanilla jar reports those two expected misses. No 26.4.1 run
has confirmed injection yet, and there is no targeted shield-rule transcript on any line.

## Optional integrations are source-checked, not runtime-verified

Sound Physics Remastered, First Aid New, Pillager's Gun and bundled LRTactical have gated code paths.
Their 26.2 source/API surfaces were located previously and the unchanged ones were re-checked against
the Renovated 26.4.1 sources, but no 26.4.1 published jar or behavior has been tested. First Aid and
Pillager's Gun have no confirmed 26.4.1 artifacts at all. Stay inside `docs/COMPATIBILITY.md` ranges
and attach full logs to reports.

## Optional dependency digests pending; required digests complete

`RESOURCE_IMPORT_MANIFEST.tsv` records verified SHA-256 digests for all four required 26.4.1 build
artifacts (TaCZ: Renovated 26.4.1 R1, YACL `3.9.12+26.4-neoforge` shared jar, Sound Physics
Remastered `1.5.5+26.4.1` and `commons-math3-3.6.1`). Only the two optional compatibility
artifacts without a confirmed 26.4.1 build (First Aid New and Pillager's Gun) remain marked
`pending`; record their SHA-256 before claiming those optional integrations are packaged.

## YACL is required on dedicated servers too

Although only clients render the config screen, shared config persistence/sync classes extend YACL
config types. `neoforge.mods.toml` therefore marks YACL required on BOTH physical sides. Omitting it
from a dedicated server is unsupported.

## Kotlin runtime is embedded

NeoForge has no Fabric Language Kotlin equivalent here. The release jar uses `jarJar` for
`kotlin-stdlib 2.4.10`; the Gradle jar-content gate will run on the first CI build. Coexistence with
arbitrary other mods embedding different Kotlin versions is untested on this line.

## Removed legacy switches

The following options are not shipped:

- `thirdPersonGunRenderingFix`
- `lsoCompat`
- `mtsFix`
- `vsCollisionCompat`
- `vsExplosionCompat`

LSO, MTS and Valkyrien Skies targets were not re-verified for this NeoForge 26.4.1 port, so they are
listed as unsupported rather than represented by empty/no-op switches. Remove stale keys from old
JSON configuration files.
