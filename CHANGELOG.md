# Changelog

All notable changes to the **`26.4.1` Fabric 26.4.1** line are tracked here. Other Git
branches keep their own changelogs. Release entries should be user-facing and concise; keep
detailed process notes in `docs/maintenance/` or the handoff/audit documents.

## 2.14.2+fabric.26.4.1.Beta-1 - Unreleased

### Changed

- New **Minecraft 26.4.1** line, branched from the 26.4 line and retargeted at TaCZ
  Refabricated `1.2.0+fabric.26.4.1.R1`. Updated Minecraft 26.4.1, Fabric API
  `0.170.0+26.4.1` and the runtime/dependency metadata to the 26.4.1 R1 release family;
  Loader 0.20.1, FLK `1.14.4+kotlin.2.5.0`, YACL `3.9.12+26.4-fabric`, Mod Menu
  `22.0.0-rc.3`, Kotlin 2.5.0, Loom 1.19.7 and Gradle 9.9.2 are inherited unchanged.
  TaCZ 26.4.1 R1 adds seven LRTactical-side mixins but leaves the mixin targets used by
  this mod unchanged.
- `scripts/check_dependency_availability.py` now verifies YACL against the explicitly
  allow-listed 26.4 build when a patch line has no separately tagged release, because
  YACL's `~26.4` mod predicate covers 26.4.1; all other dependencies still require their
  own 26.4.1 publications.
- Carries the 26.4 API adaptations unchanged: `Optional<Float>` shield blocking
  (`applyItemBlocking` / `resolveBlockedDamage`), `GunSoundInstance#resolveAndSelectSound`,
  `ParticleType.codec()` particle parsing, `Math.clamp`, Kotlin 2.5 `Codec<T : Any>`
  bounds, and the 26.3 overload-descriptor injection/audit hardening.

### Compatibility

- Local `./gradlew build` (compile, unit tests, packaging) and `audit_port.py --strict` with
  the real 26.4.1 Minecraft jar and real TaCZ `1.2.0+fabric.26.4.1.R1` jar report 0 errors.
  Dedicated-server launch with the real TaCZ jar reaches `Done!` without mixin/injection
  errors. Full in-world gameplay validation is **not** recorded yet.

## 2.14.2+fabric.26.4.Beta-1 - Unreleased

### Changed

- New **Minecraft 26.4** line, branched from the 1.2.0-compatible 26.3 line and retargeted at
  TaCZ Refabricated `1.2.0+fabric.26.4.R2`. Updated Minecraft 26.4, Fabric Loader 0.20.1,
  Fabric API `0.169.3+26.4`, Fabric Language Kotlin `1.14.4+kotlin.2.5.0`, YACL
  `3.9.12+26.4-fabric`, Mod Menu `22.0.0-rc.3`, Kotlin 2.5.0, Loom 1.19.7 and Gradle 9.9.2.
  The runtime version gate, dependency manifest, release-tag validator and consistency tests
  follow the 26.4 line.
- `LivingEntityMixin` (bullet interactions): 26.4 changed `LivingEntity#applyItemBlocking` and
  `BlocksAttacks#resolveBlockedDamage` to return `Optional<Float>` (empty when the attack is
  not blocked). Both wraps now preserve the `Optional` wrapper while applying custom shield
  damage, durability and disable duration rules.
- `GunSoundInstanceMixin`: 26.4 replaced `SoundInstance#getOrResolve` with
  `resolveAndSelectSound`; the mono flag hook now targets TaCZ's overriding
  `GunSoundInstance#resolveAndSelectSound` so first-person gun sounds keep mono conversion.
- `BulletParticlesManager`: 26.4 removed `ParticleArgument.readParticle(reader, registries)`;
  the same `<particle_id>{SNBT}` syntax is now parsed through the particle registry's
  `ParticleType.codec()` with `RegistryOps`, preserving the existing error-log-and-skip
  behaviour for malformed pack entries.
- Replaced removed `Mth.clamp` calls with Java 21+ `Math.clamp` in crawl pitch and crawl
  animation code, and added the explicit `T : Any` bounds required by Kotlin 2.5 for Mojang
  `Codec<T>` APIs.
- Inherited the 26.3 overload-safety work: mixin injectors bind overloaded target methods by
  full descriptor, and `scripts/audit_port.py` rejects descriptor-less injectors when the
  target name has multiple overloads.

### Compatibility

- Local `./gradlew build` (compile, unit tests, packaging) and `audit_port.py --strict` with
  the real 26.4 Minecraft jar and real TaCZ `1.2.0+fabric.26.4.R2` jar report 0 errors.
  Dedicated-server launch with the real TaCZ jar reaches `Done!` without mixin/injection
  errors. Full in-world gameplay validation is **not** recorded yet.

## 2.14.2+fabric.26.3.Beta-1-hotfix4 - Unreleased

### Changed

- `InaccuracyTypeMixin` / `CameraSetupEventMixin` / `EntityBulletRendererMixin`: 1.2.0 added
  overloads of `getInaccuracyType` and `initialCameraRecoil` (and 26.x exposes both the typed and
  the wildcard `shouldRender`), so injectors that named the method without a descriptor failed to
  apply at class load (`0/1 succeeded`) once the game actually started. Each injector now carries
  the exact method descriptor; `scripts/audit_port.py` also flags descriptor-less injectors whose
  target name has more than one overload.
- Retargeted the line to TaCZ Refabricated **1.2.0** (Minecraft 26.3, currently
  `1.2.0+fabric.26.3.R2-hotfix`). Upstream moved its core version from `1.1.8` to `1.2.0`
  on every Minecraft line, so the previous `=1.1.8+fabric.26.3.R1` declaration and the
  hardcoded runtime gate would both refuse to load. `fabric.mod.json`, `TaCZTweaks.java`,
  the vendored-dependency manifest, the audit pins and the release-consistency pins were
  updated together.
- `SoundPlayManagerMixin`: 1.2.0 passes `SoundData` (id + per-entry volume/pitch overrides)
  into `playClientSound` instead of a bare `Identifier`, and reads
  `GunDisplayInstance#getSoundData`. The suppress / force-default / broadcast hooks now use
  the `SoundData` descriptors; broadcast packets still carry the concrete sound id.
- `RPMModifierMixin` / `RPMModifierDiagramMixin`: the RPM diagram body was split, so the raw
  and cached samples are now hooked in the helper `getDisplayRpm(GunData, FireMode,
  AttachmentCacheProperty, boolean)`. The percentage divisors and format strings are still
  in `getPropertyDiagramsData`.
- `GunSoundInstanceMixin`: 1.2.0 constructs gun sounds through the ten-argument constructor
  (`..., mono, relative, useTaczSound`), which the nine-argument hooks never saw. The mono
  flag is now stored on both paths; without this the mono conversion of first-person gun
  sounds would have silently degraded to stereo.

### Removed

- `RecoilModifierDiagramMixin`: 1.2.0's recoil diagram samples the recoil cache directly,
  whose baseline `initCache` already carries the configured vertical/horizontal recoil
  modifier. The extra diagram hook would have applied the modifier twice, so it was deleted
  rather than retargeted.

### Compatibility

- Build verified locally against the real 1.2.0 jar: `./gradlew build` (compile, unit tests,
  packaging) and `audit_port.py --strict` with the real 26.3 Minecraft jar report 0 errors.
  Client / integrated-server / dedicated-server gameplay validation is **not** recorded yet.

## 2.14.2+fabric.26.3.Beta-1-hotfix2 - Unreleased

### Fixed

- Removed the arbitrary upper bounds from Fabric Loader, Fabric Language Kotlin and the
  existing Fabric API range, and changed YACL from an exact pin to a lower-bound-only range.
  Minecraft and TaCZ remain exactly constrained to this 26.3 line.
- Added a consistency guard that reads the compiled YACL version from
  `RESOURCE_IMPORT_MANIFEST.tsv` and verifies all four dependency ranges include their build
  baselines.

### Added

- Added regression tests for Loader/FLK/YACL lower-bound policies and upstream Modrinth
  availability checks to the consistency workflow.
- Corrected release-tag validation to preserve the published `HOTFIX-1` spelling; hotfix2
  will use `26.3_BETA_1_HOTFIX-2` when explicitly released.

### Compatibility

- Open-ended ranges allow newer dependency versions through metadata; they do not imply that
  every future Loader, Fabric API, FLK or YACL release has been game-tested.

## 2.14.2+fabric.26.3.Beta-1-hotfix1 - 2026-10-15

> Status: published to GitHub Releases with a downloadable JAR. CI compilation, full build and
> static audit passed. The release notes do not record a separate client/server test matrix.

### Changed

- Retargeted the line to Minecraft 26.3: Fabric Loader 0.19.5, Fabric API 0.160.7+26.3,
  TaCZ Refabricated `1.1.8+fabric.26.3.R1`, YACL `3.9.7+26.3-fabric`, Mod Menu 21.0.0-beta.1.
- `EntityBulletRendererMixin`: 26.3 added a trailing `float partialTicks` to
  `EntityRenderer#shouldRender`, and TaCZ's override follows it; the injector signature now
  carries the extra parameter.
- `GunSoundInstanceMixin`: 26.3 renamed `SoundInstance#resolve` to `getOrResolve`; the
  injection target was renamed accordingly.
- Key bindings moved to the 26.3 `InputConstants` names (`Type.KEYSYM` -> `Type.KEYBOARD`,
  `GLFW.GLFW_KEY_U` -> `InputConstants.KEY_U`); the LWJGL import is gone.
- `libs/*.jar` are no longer committed. They are reconstructed from
  `RESOURCE_IMPORT_MANIFEST.tsv` by `scripts/download_dependencies.py`, which every CI job
  runs first.

### Added

- GitHub Actions workflows for consistency, audit, compilation, full builds, and gated 26.3
  GitHub Releases. The development sandbox can only reach `api.github.com`, so Actions is the
  only place this project can be compiled; `compile-check` writes its log back to
  `build-reports/` on `arena/**` branches so a restricted sandbox can read compile errors.
- `download_dependencies.py --print-sha256` / `--require-pinned`, and
  `check_release_consistency.py --require-deps`, so the manifest can carry a not-yet-pinned
  checksum without either silently passing or blocking the port.

### Fixed

- Removed the upper bound from the Fabric API dependency range so Fabric API `0.162.0+26.3`
  is accepted instead of being incorrectly rejected as incompatible.

### Known gaps

- No separate client, integrated-server or dedicated-server test matrix is recorded for this
  release; a green build and static audit do not prove runtime behaviour.
- Fabric API releases above the selected minimum were not individually game-tested at the time
  of this release.

## 2.14.2+fabric.26.2.Beta-1-hotfix - 26.2 line (historical)

### Documentation

- Documented the six maintained release branches (Fabric/NeoForge × 26.2 / 26.1.2 / 1.21.11)
  and aligned issue templates, PR template and publish copy with that layout.

### Added

- Fabric 26.2 port of TaCZ Tweaks v2.14.2 for `TaCZ_Refabricated_Unofficial` R2.
- YACL v3 configuration UI, Mod Menu entrypoint, JSON persistence and server configuration sync.
- Gun movement, reload, unload, manual bolt, underwater-fire, hit-marker and modifier features.
- Data-driven bullet interactions, bullet sounds, bullet particles and melee interactions.
- Optional compatibility for Sound Physics Remastered, First Aid New and Pillager's Gun.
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

- Shield durability/disable overrides no longer crash the game (`MixinExtras
  IncorrectArgumentCountException` on shield block, e.g. when a creeper explodes while
  blocking): `LivingEntityMixin` now wraps both known 26.2 `BlocksAttacks#hurtBlockingItem`
  call-site variants (vanilla 5-argument and the extra-`fixedDamage` variant used by patched
  builds), each handler passes exactly its own call site's argument count, and a future
  unknown variant degrades to a one-time logged warning instead of a hard failure.
- TaCZ `1.1.8+fabric.26.2.R2-hotfix` is accepted alongside the pinned R2 build; the previous
  startup guard no longer rejects the official hotfix release.
- Release metadata now includes homepage, source and issue links, plus a separate maintainer
  contributor entry.
- `LICENSE` and `THIRD_PARTY_NOTICES.md` are packaged into the release jar under `META-INF/`.
- Local binary dependencies now have pinned SHA-256 checks and license/source documentation.

### Compatibility

- Minecraft: `26.2`
- Fabric Loader: `>=0.19.3 <0.20.0`
- Fabric API: `>=0.155.2+26.2 <0.157.0`
- Java: `>=25`
- TaCZ Refabricated Unofficial: `1.1.8+fabric.26.2.R2` and later `R<n>` builds in the same
  release family
- Fabric Language Kotlin: `>=1.14.1+kotlin.2.4.20 <2.0.0`
- YetAnotherConfigLib: exactly `3.9.6+26.2-fabric`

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
  this Fabric port because the corresponding 26.2 targets are not available or already fixed.

### Checksums

- Fill in final release artifact SHA-256 values after producing the signed/uploaded jar and
  example pack.
