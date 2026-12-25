# Compatibility matrix

This matrix separates source evidence from tests that actually ran. The target is the NeoForge 26.4
line. **On 2026-12-26 this line was adapted to TaCZ: Renovated 1.2.0 R1 (26.4); offline
Kotlin+Java compilation, the strict mixin audit and the pure-JDK unit tests passed on the
maintainer machine. A full Gradle build/CI run and any 26.4 client/server launch remain open.**
Results from the 26.2 NeoForge line are useful porting evidence but do not count as 26.4 runtime
validation.

| Project | Type | Declared range | Current evidence | Boundary |
|---|---|---|---|---|
| Minecraft | hard platform | exactly `26.4` | static audit against the 26.4.0.34-beta patched client jar and offline compile | No 26.4 client/server run yet; no other Minecraft version is declared. |
| NeoForge | hard dependency | `[26.4.0.34-beta,)` | pinned to the TaCZ: Renovated 26.4 R1 build; `BlocksAttacks`/`LivingEntity` bytecode checked in `minecraft-client-patched-26.4.0.34-beta.jar` | Beta channel only; full Gradle build and dedicated-server startup pending. |
| TaCZ: Renovated | hard dependency | `1.2.0+neoforge.26.4.R<n>`, n >= 1 | 2026-12-26 adapted to `tacz-1.2.0+neoforge.26.4.R1.jar` (SHA-256 verified; LRTactical combo overload, `InaccuracyType#movement`, overload descriptors, RPM `getDisplayRpm`, `SoundData`, `Optional<Float>` shield path, `resolveAndSelectSound`); offline compile + `audit_port.py --strict` 0/0 | Jar compiled and statically audited against the 1.2.0 R1 target; gameplay not yet re-tested. |
| YetAnotherConfigLib | hard dependency (both physical sides) | `[3.9.12,3.10.0)` | actual `yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar` (Modrinth RtfTksv4) fetched; embedded metadata declares `3.9.12+26.4-neoforge` and Minecraft `[26.4,26.5)`; used in offline compile | Runtime config screen untested. |
| Kotlin stdlib | embedded | `2.4.10` via `jarJar` | kept at 2.4.10 (cache/build-verified); 26.4's `T : Any` generic bounds compile under K2 2.4.10 | Jar-content gate runs on first full Gradle/CI build. |
| Sound Physics Remastered | optional | `[1.5.4,1.6.0)` NeoForge 26.4 | actual `sound-physics-remastered-neoforge-1.5.4+26.4.jar` (Modrinth Dzwk42Bd) fetched; embedded metadata declares `1.5.4+26.4`, NeoForge `[26.4.0.0-beta,)`, Minecraft `[26.4,26.5)`; target class unchanged vs 26.2 source check; used in offline compile | Runtime airspace behavior untested. |
| First Aid New | optional | `[1.3.0,1.4.0)` NeoForge | no 26.4 artifact confirmed | 26.2 source surface was checked previously; 26.4 status open. |
| Pillager’s Gun (Unofficial Port) | optional | `[3.3.5,3.4.0)` NeoForge | no 26.4 artifact confirmed | 26.2 source surface was checked previously; 26.4 status open. |
| LRTactical | bundled in TaCZ: Renovated | target dependency's built-in version | Renovated 1.2.0 adds combo overload `IMeleeWeapon#performAttack(..., int combo)`; mixin binds it explicitly and passes combo to `getAttackInfo(action, combo)` | Melee scenario untested. |
| Legendary Survival Overhaul / Valkyrien Skies / MTS | unsupported in this port | none | not re-verified for NeoForge 26.4 | No dormant/no-op switches are shipped. |

## Evidence categories

- **Source/static**: a source file, patch, declaration or method/call site was inspected.
- **Compile/test/build**: offline K2JVMCompiler/javac compile or pure-JDK unit tests run manually;
  full `./gradlew test` and `./gradlew build` have not been completed for this line yet.
- **Client validation**: a NeoForge 26.4 client reached the main menu without mixin/injection failure.
- **Dedicated-server validation**: `scripts/check_server_log.py` accepted a log containing `Done (...)!`.
- **Gameplay validation**: gun, ADS, reload, unload, config screen and datapack reload were exercised.

On the 26.4 line, source/static, offline compile and pure-JDK unit-test evidence are present for
2026-12-26. Full Gradle/CI build evidence begins with the first green CI run; client/server/gameplay
evidence requires the maintainer checklist in `records/NEOFORGE_26_4_PORT_RECORD.md`.