# Compatibility matrix

This matrix is for the **`26.4.1` Fabric 26.4.1** line only. NeoForge and other Minecraft
lines have their own matrices on those branches ([branch map](BRANCHES.md)). The
`Beta-1` of this new line carries over the lower-bound-only dependency policy (Loader,
Fabric API, FLK and YACL) while Minecraft and TaCZ stay exact, and retargets the 26.4
compatibility work to TaCZ Refabricated `1.2.0+fabric.26.4.1.R1` and Minecraft 26.4.1.
YACL has no separate Modrinth release tagged 26.4.1; the 26.4-tagged `3.9.12+26.4-fabric`
build declares `~26.4`, which Fabric Loader accepts on 26.4.1.

This matrix separates implementation state from evidence. The open-ended ranges below mean
"this line's tested minimum or newer"; they do **not** claim every future dependency release
has been game-tested. Record game/server validation separately before making broader claims.

| Project | Type | Supported range | Auto enabled | Current evidence | Known boundary |
|---|---|---|---:|---|---|
| Minecraft | hard platform | exactly `26.4.1` | yes | CI compile/test/build; dedicated-server launch with real TaCZ 26.4.1 jar reached `Done!` | No other Minecraft versions are declared. |
| Fabric Loader | hard dependency | `>=0.20.1` | yes | compile/test/build | Minimum follows this line's build; newer Loader releases are not individually game-tested. |
| Fabric API | hard dependency | `>=0.170.0+26.4.1` | yes | compile/test/build | Minimum follows this line's build; Minecraft remains exact. |
| Fabric Language Kotlin | hard dependency | `>=1.14.4+kotlin.2.5.0` | yes | compile/test/build | Runtime Kotlin stdlib comes through FLK; later releases are not individually game-tested. |
| TaCZ Refabricated Unofficial | hard dependency | declared `=1.2.0+fabric.26.4.1.R1`; runtime accepts R1, later `R<n>` builds and `-hotfix<n>` suffixes in that release family | required | compile/test/build and static descriptor audit against the real `1.2.0+fabric.26.4.1.R1` jar; dedicated-server launch reached `Done!`; in-world gameplay not yet exercised | Minecraft/core version and `fabric.26.4.1` family remain strict; other families (including `fabric.26.4`, `fabric.26.3` and `fabric.26.2`) are rejected at startup. |
| YetAnotherConfigLib | hard dependency | `>=3.9.12+26.4-fabric` | required | compile/build/checksum | Modrinth publishes it only for 26.4; its `~26.4` predicate covers 26.4.1. Runtime mod is not nested; users must install it. Newer YACL releases are not individually game-tested. |
| Mod Menu | optional UI entry | `*` suggested; compiled against `22.0.0-rc.3` | when present | compile-only | Absence must not break startup. |
| Sound Physics Remastered | optional compat | `>=1.5.1 <1.6.0` | when present | source/static/build; airspace codec fixture | Airspace behavior depends on its runtime ray data. |
| First Aid New | optional compat | `>=1.3.0 <1.4.0` Fabric 26.4.1 | config controlled | source/static/build; shader resource override audited | Shader override is limited to this range. |
| Pillager's Gun | optional compat | `>=3.3.5 <3.4.0` Fabric 26.4.1 | when present | source/static/build | Friendly-fire behavior follows that mod's config. |
| Legendary Survival Overhaul | no current target | unsupported | no | documented absence | No supported Fabric 26.4.1 target. |
| Valkyrien Skies | no current target | unsupported | no | documented absence | Public Fabric target does not match 26.4.1. |
| MTS / Immersive Vehicles | no current target | unsupported | no | documented absence | No supported Fabric 26.4.1 target found. |

## Evidence categories

- **Source/static**: mixin descriptors, target classes, config uses, or package names were checked.
- **Compile/test/build**: `./gradlew build` and unit/codec tests pass against the current dependency baseline.
- **Game validation**: a client or integrated server scenario was launched and manually exercised.
- **Dedicated-server validation**: a headless server was launched and checked with
  `scripts/check_server_log.py`.

Release notes must state which categories were completed for that release. The new open-ended
dependency ranges are metadata policy, not a substitute for testing individual future versions.
