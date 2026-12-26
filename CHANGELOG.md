# Changelog

All notable changes to this unofficial port are tracked here. Detailed evidence belongs in
`docs/records/`; this file does not upgrade unperformed tests into support claims.

## 2.14.2+neo.26.4.1.tacz1.2.0.Beta-1 - 2026-12-26

TaCZ: Renovated 1.2.0（NeoForge 26.4.1）适配构建；版本标记更新为 `2.14.2+neo.26.4.1.tacz1.2.0.Beta-1`。

The 26.4.1 NeoForge line is adapted to the reissued TaCZ: Renovated `1.2.0+neoforge.26.4.1.R1`
target. This line uses version marker `2.14.2+neo.26.4.1.tacz1.2.0.Beta-1` (same `2.14.2` base, `neo` platform marker,
`tacz1.2.0` target marker and `Beta-1` pre-release convention as 26.4); tagged and released.
Detailed pitfalls are recorded in `docs/records/NEOFORGE_26_4_1_PORT_RECORD.md`.

### Changed - TaCZ: Renovated 1.2.0 R1

- Version gate: `TaczVersionSupport` requires core `1.2.0` and accepts only
  `1.2.0+neoforge.26.4.1.R<n>` (`n >= 1`); `1.1.8+neoforge.26.4.1.*` builds and malformed
  suffixes are rejected.
- `InaccuracyTypeAccessor` / `TaCZTweaks#getInaccuracyTypes`: follow 1.2.0's
  `InaccuracyType#isMove` -> `movement` rename and test `movement(entity) > 0.05`.
- `IMeleeWeaponMixin`: bind 1.2.0's six-argument `performAttack(..., int combo)` overload and
  resolve `getAttackInfo(action, combo)`.
- `CameraSetupEventMixin`, `InaccuracyTypeMixin`, `EntityBulletRendererMixin`, `RefitKeyMixin`:
  bind overloaded targets by full descriptor to avoid runtime Mixin ambiguity.
- `RpmModifier`: follow raw RPM sampling moved to `RpmModifier#getDisplayRpm(GunData, FireMode,
  AttachmentCacheProperty, boolean)` (static diagram handler).
- `RecoilModifier`: 1.2.0 R1's `getPropertyDiagramsData` reads `AttachmentCacheProperty#getCache`
  (`ParameterizedCachePair`) directly and no longer calls `getMaxInGunRecoilKeyFrame`; the
  client-only `RecoilModifierDiagramMixin` is removed on this line and cache initialization is
  handled by `RecoilModifierMixin#initCache`.
- `SoundPlayManagerMixin`: follow 1.2.0's `SoundData`-based `playClientSound` overloads and
  `GunDisplayInstance#getSoundData`; mono marking also covers the 10-argument
  `GunSoundInstance` constructor used by the real gun-fire path.

### Changed / fixed - Minecraft 26.4.1 and NeoForge 26.4.1.5-beta

- `CrawlPitchController` and `AvatarRendererMixin`: `Mth.clamp` was removed in 26.4.1; replaced
  with Java 21+ `Math.clamp` (identical float/double overloads).
- `LivingEntityMixin`: 26.4.1 makes both `BlocksAttacks#resolveBlockedDamage` and
  `LivingEntity#applyItemBlocking` return `Optional<Float>` (empty when not blocked). The
  shield-damage wrap now preserves `Optional<Float>` instead of collapsing it to a primitive.
  NeoForge's 26.4.x patch makes `LivingEntity#applyItemBlocking` call only the six-argument
  `hurtBlockingItem(..., float, int)` overload (source-verified against the NeoForge `26.4.x`
  `BlocksAttacks.java.patch` and `LivingEntity.java.patch`). The unpatched 26.4.1 Fabric vanilla
  jar used for offline compilation/audit has only the five-argument vanilla method, so the
  strict audit reports exactly those two expected unresolved six-argument targets; the dead
  vanilla five-argument wrapper was removed from this line.
- `GunSoundInstanceMixin`: vanilla/TaCZ `GunSoundInstance` override renamed
  `getOrResolve` -> `resolveAndSelectSound`; the mono marker now targets the new name.
- `BulletParticlesManager`: 26.4.1 removed `ParticleArgument.readParticle`. Particle strings are
  parsed manually from `<id>{SNBT}` with `Identifier.read`, `BuiltInRegistries.PARTICLE_TYPE`,
  `NbtOps`, `TagParser`, `RegistryOps` and `ParticleType.codec().codec()`, keeping the existing
  "log and skip on parse failure" behaviour.
- Kotlin data/config codecs (`SyncableCodecConfig`, `SyncableEntryAddable`,
  `SyncableJsonFileCodecConfig`, `DispatchCodec`, `Util.singleOrListCodec`): add the `T : Any`
  generic bounds matching the Fabric 26.4.1 sibling, while staying on Kotlin `2.4.10` (the
  bounds compile cleanly under K2 2.4.10 and no Kotlin 2.5 artifact is required by this line).
- 26.4.1 loader baseline inherited from the 26.3 branch: `EntityRenderer#shouldRender` trailing
  `float partialTicks`, `InputConstants.Type.KEYBOARD` key bindings, `EnderMan` -> `Enderman`,
  manual `FriendlyByteBuf` collection codecs, and `Inventory#placeItemBackInInventory(...,
  Prediction.SERVER_ONLY)`.
- Dependencies pinned to fetched, SHA-256-verified 26.4.1 artifacts:
  `tacz-1.2.0+neoforge.26.4.1.R1.jar`, YACL `3.9.12+26.4-neoforge` (range `[3.9.12,3.10.0)`),
  Sound Physics Remastered `1.5.5+26.4.1` (range `[1.5.5,1.6.0)`), plus existing
  `commons-math3-3.6.1.jar`. `gradle.properties`, `build.gradle`, `neoforge.mods.toml`,
  `RESOURCE_IMPORT_MANIFEST.tsv`, audit/consistency scripts, CI workflows, `docs/ci/`, README,
  BUILD, COMPATIBILITY, LICENSES and notices now carry 26.4.1 metadata.

### Verified in this round (2026-12-26, maintainer machine)

- Offline Kotlin + Java main-source compilation using the unpatched 26.4.1 Fabric client jar,
  the NeoForge 26.4.0.34-beta library set and the actual `libs/` 26.4.1 jars: `KOTLIN EXIT 0`,
  `JAVAC EXIT 0`.
- `python scripts/audit_port.py --strict --minecraft-jar <26.4.1 Fabric client jar>`:
  `AUDIT: 2 error(s), 0 warning(s)`; both errors are the expected absence of NeoForge's
  six-argument `hurtBlockingItem` patch in the unpatched vanilla jar (see above). All other
  mixin targets exist in 26.4.1 vanilla or the 26.4.1 TaCZ jar.
- `python scripts/check_release_consistency.py`: `RELEASE CONSISTENCY: OK`; icon gate OK.
- Pure-JDK Kotlin unit tests (version gate etc.): 11 found, 11 succeeded, 0 failed.
- GitHub Actions on `26.4.1-neoforge`: `consistency`, `compile-check` and full `build` all green
  (first run passed on `3744779`; the pinned-URL dependency-fetch fix from 26.4 was synced in
  `5f3c360` and all three workflows passed again).

### Still open

- A local re-run of `audit_port.py --strict` against a real
  `minecraft-client-patched-26.4.1.5-beta.jar` (expected 0/0), 26.4.1 client launch,
  dedicated-server boot, and gameplay re-test against TaCZ: Renovated 1.2.0 R1 (including
  LRTactical melee, shield durability, RPM refit diagram and optional compat runtime).

## 2.14.2+neoforge.26.2.Beta-1 - Unreleased (build PASS; client gameplay smoke-tested)

NeoForge 26.2 loader port of the Fabric `26.2(main)` gameplay line, using the client-load-tested
26.1.2 NeoForge port as its loader skeleton. Targets NeoForge 26.2.0.64 / Java 25 and
TaCZ: Renovated `1.1.8+neoforge.26.2.R1`.

### Changed

- Build target: Minecraft `26.2`, NeoForge `26.2.0.64`, ModDevGradle `2.0.144`, Java 25.
- Release identity: NeoForge 26.2 Beta-1 metadata, README, BUILD guide, compatibility matrix,
  known issues, release scripts and local dependency manifest.
- Dependency family: TaCZ: Renovated 26.2 R1; YACL 3.9.5+26.2 NeoForge; Sound Physics
  1.5.5+26.2 NeoForge; First Aid 1.3.x NeoForge 26.2; Pillager's Gun 3.3.5 NeoForge 26.2.
- Version gate: strict `1.1.8+neoforge.26.2.R<n>`, minimum R1 and numeric revision comparison.
- Gameplay/API delta: applied the Fabric 26.1.2 -> 26.2 business-logic changes without restoring
  Fabric lifecycle, networking, registry or metadata APIs.
- Client isolation: moved bootstrap to a physical-client `@Mod(..., dist = Dist.CLIENT)` entry;
  moved the YACL screen builder to a client package; routed payload client work through a
  reflection bridge matching TaCZ: Renovated 26.2. Common payload handlers no longer reference
  `net.minecraft.client.*` classes.
- YACL metadata is required on BOTH sides because common persistence/sync types extend YACL config
  classes; only the screen builder is client-only.
- Mixin comments/targets and data/selector docs updated for Minecraft 26.2 naming.

### Verified statically

- TaCZ: Renovated 26.2 branch reports `mod_version=1.1.8+neoforge.26.2.R1` and
  `neo_version=26.2.0.64`.
- NeoForge 26.2.x still provides `BreakBlockEvent(Level, BlockPos, BlockState, Player)`.
- NeoForge 26.2.x still patches `LivingEntity#applyItemBlocking` to invoke the six-argument
  `BlocksAttacks#hurtBlockingItem(..., float, int)` overload; the six-argument wrap remains the
  primary path and the five-argument wrap remains an optional fallback.
- First Aid, Pillager's Gun and Sound Physics source surfaces used by optional integrations were
  located for their 26.2 lines. This is not shipped-jar or gameplay verification.

### Maintainer validation

- Windows / JDK 25 `gradlew build`: **PASS**, including unit tests and Gradle release gates.
- The built client entered the game; the maintainer reports that most core in-game functions passed
  practical testing. This is non-exhaustive Beta smoke coverage, not a guarantee for every feature,
  configuration combination, datapack, or optional integration.

### Known gaps

- Dedicated-server `Done (...)!` has not been reported.
- The gameplay report did not include a per-scenario transcript, so gun/ADS/reload/unload/config/
  datapack-reload and optional compatibility rows are not individually promoted to PASS.
- Dependency SHA-256 values still marked `pending` in `RESOURCE_IMPORT_MANIFEST.tsv` must be filled
  from actual downloaded files before release-quality provenance is complete.
- NeoForge block-break protection remains a documented semantic downgrade from Fabric's
  BEFORE/CANCELED/AFTER event chain.

## 2.14.2+fabric.26.1.2.Beta-1-hotfix - Unreleased

### Added

- Fabric 26.1.2 port of TaCZ Tweaks v2.14.2 for `TaCZ_Refabricated_Unofficial` R2.
- YACL v3 configuration UI, Mod Menu entrypoint, JSON persistence and server configuration sync.
- Gun movement, reload, unload, manual bolt, underwater-fire, hit-marker and modifier features.
- Data-driven bullet interactions, bullet sounds, bullet particles and melee interactions.
- Optional compatibility for Sound Physics Remastered (1.5.5+26.1.2), First Aid New (1.2.8) and Pillager's Gun (3.2.2).
- Example reloadable gun pack artifact.
- Static port audit, icon/license checksum gate, unit tests and codec smoke tests.
- Release jar content gate for metadata, icon, mixin config, license and third-party notices.
- Vendored dependency manifest and reproducible dependency download/check script.
- Linux and Windows GitHub Actions CI.

### Changed

- Forge-only or unavailable compatibility toggles were removed instead of being kept as no-op
  options: `thirdPersonGunRenderingFix`, `lsoCompat`, `mtsFix`, `vsCollisionCompat`, and
  `vsExplosionCompat`.
- `maven-publish` was removed until a real Maven publication target and POM metadata are defined.

### Fixed

- The runtime TaCZ version gate no longer compares the exact friendly string against a single
  pinned R2 build. It now accepts `1.1.8+fabric.26.1.2.R<n>` for `n >= 2` (including suffix
  builds such as `R2-hotfix` and later revisions such as `R3`, `R10`), rejecting only the wrong
  Minecraft version, wrong TaCZ core version, wrong Fabric release family, pre-R2 revisions and
  malformed strings. `R10` is compared numerically so it is never mistaken for a version below
  `R2`.
- The self/host artifact version was renamed to `2.14.2+fabric.26.1.2.Beta-1-hotfix` to mark this
  as a hotfix revision of the same 26.1.2 beta line.
- Release metadata now includes homepage, source and issue links, plus a separate maintainer
  contributor entry.
- `LICENSE` and `THIRD_PARTY_NOTICES.md` are packaged into the release jar under `META-INF/`.
- Local binary dependencies now have pinned SHA-256 checks and license/source documentation.

### Compatibility

- Minecraft: `26.1.2`
- Fabric Loader: `>=0.19.3 <0.20.0`
- Fabric API: `>=0.155.2+26.1.2 <0.157.0`
- Java: `>=25`
- TaCZ Refabricated Unofficial: `1.1.8+fabric.26.1.2.R<n>` with `n >= 2` (R2 baseline, hotfix
  builds, and later R<n> revisions in the same release family; the Minecraft version, TaCZ core
  version and Fabric release family remain strict. Future builds must still pass the matching
  descriptor, client and server validation before being claimed as tested.)
- Fabric Language Kotlin: `>=1.13.13 <1.14.0`
- YetAnotherConfigLib: exactly `3.9.6+26.1-fabric`

### Known issues

- Dedicated-server startup remains a manual pre-release smoke check unless and until automated
  server startup is added to CI.
- Optional mod compatibility is statically audited and selectively tested; publish notes must not
  claim unperformed full game-playthrough validation.

### Dependency changes

- Vendored build/test input jar checksums are recorded in `RESOURCE_IMPORT_MANIFEST.tsv`.
- MixinExtras `0.5.4` is the only third-party library intentionally nested into this mod jar.

### Test matrix

- Required before release: `python3 scripts/audit_port.py --strict`,
  `python3 scripts/check_mod_icon.py`, `python3 scripts/download_dependencies.py --check-only`,
  and `./gradlew clean build --stacktrace`.
- CI runs Linux full audit/build and Windows Gradle build.

### Upgrade notes

- Remove stale deleted options from old config files if present; they are intentionally ignored by
  this Fabric port because the corresponding 26.1.2 targets are not available or already fixed.

### Checksums

- Fill in final release artifact SHA-256 values after producing the signed/published jar and zip.
