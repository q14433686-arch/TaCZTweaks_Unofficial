# NEOFORGE 26.4.1 移植执行记录（26.4-neoforge → 26.4.1-neoforge / TaCZ: Renovated 1.2.0 R1）

- 日期：2026-12-26。
- 基线：`26.4-neoforge` 线 `84f51fd`（该线已完成 TaCZ: Renovated 1.2.0 适配并离线验证通过）。
- 目标：Minecraft `26.4.1`、NeoForge `26.4.1.5-beta`、TaCZ: Renovated `1.2.0+neoforge.26.4.1.R1`。
- 这是新建分支，版本号沿用本仓新线命名方式为 `2.14.2+neoforge.26.4.1.Beta-1`（同一 `2.14.2`
  基数与 `Beta-1` 预发布约定）；**未打 tag、未发版，也未改动其他既有线的版本号**。
- 本记录同时是 26.4.1 线的独有坑点清单，供后续 26.4.x / 未来版本移植参考。

## 1. 依赖矩阵（2026-12-26 在维护者 Windows 机器上实测）

| 依赖 | 目标 | 证据 |
|---|---|---|
| Minecraft | `26.4.1` | 本机无 NeoForge 26.4.1 运行时；离线编译/审计使用 `D:\Games\mc\PCL2\.minecraft\versions\26.4.1-Fabric 0.20.1\26.4.1-Fabric 0.20.1.jar`（42,629,497 B，仅含原版 `net.minecraft.*`，不含 NeoForge/Fabric 补丁类） |
| NeoForge | `26.4.1.5-beta`，range `[26.4.1.5-beta,)` | TaCZ 26.4.1 R1 的 `META-INF/neoforge.mods.toml` 明文声明 `versionRange="[26.4.1.5-beta,)"`；本机无法解析 `maven.neoforged.net`，未取得 `minecraft-client-patched-26.4.1.5-beta.jar` |
| TaCZ: Renovated | `1.2.0+neoforge.26.4.1.R1` | `libs/tacz-1.2.0+neoforge.26.4.1.R1.jar`（74,274,708 B），SHA-256 `c8e211bc32415c4f902dc1ee4f0f421684267bf177b3848b550aeef06cca13b1`；release tag `26.4.1的mod文件_1.2.0_R1` |
| YetAnotherConfigLib | `3.9.12+26.4-neoforge`，range `[3.9.12,3.10.0)` | `libs/yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar`（Modrinth `RtfTksv4`），SHA-256 `f91e13da1cc8a18f5f65b87e18ef2ced1b0f4345cb458d69375d190623033508`；Modrinth 同一版本同时列入 `26.4` 与 `26.4.1`，嵌入元数据声明 Minecraft `[26.4,26.5)`；**没有独立的 `+26.4.1` 文件名** |
| Sound Physics Remastered | `1.5.5+26.4.1`，range `[1.5.5,1.6.0)` | `libs/sound-physics-remastered-neoforge-1.5.5+26.4.1.jar`（Modrinth `XFq40QNM`），SHA-256 `e91b14fca08cf4920aaa6b6bde1ad770e81b12ab5eaa1c4c8d3d67b5a5e101bc`；嵌入元数据声明 `1.5.5+26.4.1`、NeoForge `[26.4.0.34-beta,)`、Minecraft `[26.4,26.5)` |
| Apache Commons Math | `3.6.1` | `libs/commons-math3-3.6.1.jar`，SHA-256 `1e56d7b058d28b65abd256b8458e3885b674c1d588fa43cd7d1cbb9c7ef2b308` |
| Java / Kotlin / MDG | 25 / 2.4.10 / 2.0.144 | 与 26.4 线相同；Kotlin 仍留 2.4.10（K2 编译通过） |
| First Aid / Pillager's Gun | 可选，26.4.1 发行物未核实 | 保持 `pending`；反射/字符串目标不参与编译，manifest 如实记录 |

注意：旧文档里的 26.4 版本号/旧占位（如 neo `26.4.0.34-beta`、SPR `1.5.4+26.4` / `Dzwk42Bd`）
不能照抄到 26.4.1 线；以本节实际 jar 内嵌元数据与 SHA-256 为准。

## 2. 本线源码改动

### 2.1 从 26.4 线继承的 1.2.0 + 26.4 适配（逐项复核通过）

- 版本门：`TaczVersionSupport.EXPECTED_CORE_VERSION = "1.2.0"`、`EXPECTED_FAMILY = "neoforge.26.4.1"`、
  `MIN_REVISION = 1`；只接受 `1.2.0+neoforge.26.4.1.R<n>`，拒绝旧家族 26.4/26.2/26.1.2/1.21.11、
  r0、错误核心版本和畸形后缀。
- TaCZ 1.2.0 语义：`InaccuracyType#movement`（替代 `isMove`）、LRTactical 6 参
  `performAttack(..., int combo)` 与 `getAttackInfo(action, combo)`、`CameraSetupEvent` 的
  `initialCameraRecoil(GunFireEvent)`、`InaccuracyType` 2 参描述符、`EntityRenderer#shouldRender`
  尾部 `float partialTicks`、`RefitKey#onRefitPress()V`、`RpmModifier#getDisplayRpm`、
  `SoundData` 与 10 参 `GunSoundInstance` mono 标记。
- `RecoilModifier`：26.4 系的 `getPropertyDiagramsData` 直接读 `AttachmentCacheProperty#getCache`
  的 `ParameterizedCachePair`，不调用 `getMaxInGunRecoilKeyFrame`；本线同样**不包含**
  `RecoilModifierDiagramMixin`（不要从 1.21.11 线照搬回来）。
- 26.4 版 MC/NeoForge 差异沿用并复核：`Mth.clamp` → `Math.clamp`（`CrawlPitchController` 4 处、
  `AvatarRendererMixin` 1 处）；`BlocksAttacks#resolveBlockedDamage` 与
  `LivingEntity#applyItemBlocking` 返回 `Optional<Float>`（empty 语义必须保留）；
  `GunSoundInstance` 覆写方法名 `resolveAndSelectSound`；`BulletParticlesManager` 手工解析
  `<id>{SNBT}` 粒子（`Identifier.read` / `BuiltInRegistries` / `NbtOps` / `TagParser` /
  `RegistryOps` / `ParticleType.codec().codec()`，失败只记 `logger.error` 并跳过，不崩 tick）；
  Kotlin `Syncable*` / `DispatchCodec` / `Util.singleOrListCodec` 的 `T : Any` 非空上界。

### 2.2 26.4.1 相对 26.4 的增量核实

- **原版类目标无新增变化**：用 26.4.1 Fabric 原版客户端 jar 跑 `audit_port.py --strict`，除下面
  的 NeoForge 6 参补丁项外，其余原版 mixin 目标与 TaCZ 26.4.1 R1 目标全部 0 error / 0 warning
  （对比 26.4 线结论一致），因此 26.4.1 增量改动只落在元数据、依赖、脚本/文档与依赖矩阵。
- **NeoForge 6 参 `hurtBlockingItem` 仍是唯一目标运行时形态**：
  - 实测 26.4.1 原版 `BlocksAttacks` 只有 5 参
    `hurtBlockingItem(Level, ItemStack, LivingEntity, InteractionHand, float)`，`LivingEntity#applyItemBlocking`
    也只调用 5 参；这与 26.4 原版相同。
  - 通过 `raw.githubusercontent.com/neoforged/NeoForge/26.4.x/patches/...` 拉取
    `BlocksAttacks.java.patch` 与 `LivingEntity.java.patch` 核实：NeoForge 26.4.x 给
    `BlocksAttacks` 增加了 6 参重载
    `hurtBlockingItem(Level, ItemStack, LivingEntity, InteractionHand, float damage, int fixedDamage)`
    （`fixedDamage < 0` 时走组件 itemDamage，否则用 fixedDamage），并把
    `LivingEntity#applyItemBlocking` 的调用改写为
    `blocksAttacks.hurtBlockingItem(this.level(), blockingWith, this, this.getUsedItemHand(), damageBlocked.orElse(0.0F), event.shieldDamage())`。
  - 因此 26.4.1 线**继续只保留 6 参 `@WrapOperation`（默认 `require=1`）**，不保留 5 参 vanilla
    fallback（在 NeoForge 26.4.x 运行时是死代码；且 26.4 线已因严格审计报错删除过）。离线严格审计
    在 26.4.1 Fabric 原版 jar 上报出的恰好 2 个 error 都是这个缺失补丁，不是源码缺陷，也不能
    为了让审计数字变 0 而把代码改回 5 参。
- **YACL 文件名不跟随 26.4.1**：上游 `3.9.12+26.4-neoforge` 是 26.4/26.4.1 共享 jar。
  `build.gradle` 的 `yaclJar` 保留 token `26.4`，而 `taczJar`、`soundPhysicsJar` 的 token 为
  `26.4.1`；若把 YACL token 一并改成 26.4.1 会找不到本地 jar，并在 CI 拉取后命名/匹配出错。
- **SPR 换到 26.4.1 实件**：26.4 线用 `1.5.4+26.4`（`Dzwk42Bd`）；26.4.1 线改用 Modrinth
  `XFq40QNM` 的 `1.5.5+26.4.1`，元数据 range 仍是 `[1.5.5,1.6.0)`，嵌入的 NeoForge 要求是
  `[26.4.0.34-beta,)`、MC `[26.4,26.5)`。不要再照抄 26.4 的 SPR 版本号或 SHA/Modrinth ID。
- **NeoForge 版本钉选**：26.4 线为 `26.4.0.34-beta`，26.4.1 线为 `26.4.1.5-beta`（由 TaCZ 26.4.1
  R1 的 `mods.toml` 推导），`gradle.properties`、`mods.toml`、audit/consistency 脚本期望值同步。

## 3. 版本、脚本、CI 与文档

- `gradle.properties`：`minecraft_version=26.4.1`、`minecraft_version_range=[26.4.1]`、
  `neo_version=26.4.1.5-beta`、`neo_version_range=[26.4.1.5-beta,)`、
  `mod_version=2.14.2+neoforge.26.4.1.Beta-1`。
- `build.gradle`：`taczJar` / `soundPhysicsJar` 等 token 为 `26.4.1`；`yaclJar` 特意保留
  `26.4` token 并附注释说明共享 jar；TaCZ/SPR 来源文本与 manifest 对齐。
- `src/main/templates/META-INF/neoforge.mods.toml`：26.4.1 文案、TaCZ `versionRange="[1.2.0,)"`、
  YACL `[3.9.12,3.10.0)`（注释说明同一共享 3.9.12+26.4-neoforge jar 支持 26.4/26.4.1）、
  SPR `[1.5.5,1.6.0)`。
- `scripts/audit_port.py`：`TA_CZ_JAR=libs/tacz-1.2.0+neoforge.26.4.1.R1.jar`、
  `TACZ_VERSION_PATTERN` 要求 `1.2.0+neoforge.26.4.1.R<n>`、`neo_version` 期望
  `26.4.1.5-beta`、YACL/SPR 范围断言同步；`26.4` → `26.4.1` 的普通与正则转义写法均已修正。
- `scripts/check_release_consistency.py`：与 `gradle.properties`、`mods.toml` 对齐的 26.4.1 期望值。
- `scripts/fetch_ci_dependencies.py`：直接从 manifest 的固定 `source_url`（GitHub release /
  Modrinth CDN 版本 URL / Maven Central）下载并校验 SHA-256，不再查询 Modrinth “同游戏版本最新文件”，
  避免把同时列入 26.4/26.4.1 的新版 SPR（1.5.5+26.4.1）误塞给 26.4 文件名导致摘要不匹配；
  26.4/26.4.1 两线已同步该修复。
- `.github/workflows/{build,compile-check,consistency,release}.yml` 与 `docs/ci/` 副本：
  26.4.1 分支/产物/发布 tag 正则 `^\(NEO\)26\.4\.1...`；`RESOURCE_IMPORT_MANIFEST.tsv`
  必选 4 行回填真实 26.4.1 大小/URL/SHA-256 与说明，可选 First Aid/Pillager 保持 pending。
- 文档：README/BUILD/CHANGELOG/AGENTS/AUDIT/COMPATIBILITY/KNOWN_ISSUES/LICENSES/
  THIRD_PARTY_NOTICES/libs README 按 26.4.1 实件更新；旧的 26.1.2/26.2 记录文档保留作历史；
  本记录由 26.4 记录重写为 26.4.1 专属版本。

## 4. 验证记录（2026-12-26，维护者 Windows 机器，JDK 25）

- 离线主源码编译（K2JVMCompiler 2.4.10 + javac 25，classpath 为 26.4.1 Fabric 原版客户端 jar +
  PCL2 26.4 依赖库/NeoForge 26.4.0.34-beta universal jar + 实际 `libs/` 四个 26.4.1/共享 jar）：
  `KOTLIN EXIT 0`、`JAVAC EXIT 0`。
- `python scripts/audit_port.py --strict --minecraft-jar "...\26.4.1-Fabric 0.20.1\26.4.1-Fabric 0.20.1.jar"`：
  `AUDIT: 2 error(s), 0 warning(s)`；两条均为 `LivingEntity#applyItemBlocking` 找不到 6 参
  `hurtBlockingItem(...,FI)V`，原因是该原版 jar 没有 NeoForge 26.4.x 的 6 参补丁（§2.2 已用
  NeoForge `26.4.x` 补丁源码确认目标运行时为 6 参调用）。**不把本结果写成 0 error**；拿到真实
  `minecraft-client-patched-26.4.1.5-beta.jar` 后应复跑并期望 0/0。
- `python scripts/check_release_consistency.py`：`RELEASE CONSISTENCY: OK`
  （仅两个未出现的可选件 manifest NOTE）；`check_mod_icon.py`：OK。
- 纯 JDK Kotlin 单测（`TaczVersionSupportTest` 等，沿用 `run_tests.py` 流程）：11 found /
  11 succeeded / 0 failed。
- GitHub Actions（远端 `q14433686-arch/TaCZTweaks_Unofficial` 的 `26.4.1-neoforge` 分支）：
  `consistency`、`compile-check`、`build` 三条工作流在本轮 push 后均通过（首次依赖拉取用的是
  当时的 Modrinth API 选版逻辑，已按 §5.7 改为 manifest 固定 URL 并重新推送验证）。
- 未执行：`./gradlew --offline test` 在 26.4 线已因 `:createMinecraftArtifacts` 解析
  `maven.neoforged.net` 失败；26.4.1 本机同样无 NeoForge 26.4.1 运行时与 patched jar。
  GitHub Actions 的 `consistency`、`compile-check`、`build` 已通过（使用真实 26.4.1.5-beta
  工具链完成编译与打包）；本机仍无法复跑 `gradlew`，26.4.1 客户端启动、26.4.1 专服启动、
  实机玩法测试均未执行。本记录不把这些写成已通过。

## 5. 26.4.1 独有坑点速查（以后移植先看这里）

1. **YACL 共享 jar 文件名仍是 `+26.4-neoforge`**：Modrinth `RtfTksv4` 同时挂 26.4/26.4.1，
   没有 `+26.4.1` 文件名；`build.gradle` 的 `yaclJar` 必须保留 `26.4` token，manifest 路径也
   保持 `yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar`。批量替换 `26.4` → `26.4.1` 时
   必须把这个文件特判排除，否则本地/CI 都找不到 jar。
2. **NeoForge 26.4.1 版本钉选是 `26.4.1.5-beta`**：它来自 TaCZ 26.4.1 R1 的 `mods.toml`；
   不要沿用 26.4 线的 `26.4.0.34-beta`（那是 TaCZ 26.4 R1 的要求，两者互不相同）。
3. **26.4.1 原版 jar 仍只有 5 参 `hurtBlockingItem`，6 参是 NeoForge 补丁**：本机没有
   26.4.1.5-beta patched jar，用 26.4.1 Fabric 原版 jar 做严格审计必然报 2 个
   `LivingEntity#applyItemBlocking` 的 6 参缺失 error。**这是预期的工具链缺口，不要因此把
   代码改回 5 参或加 `require=0` 的 5 参 fallback**；NeoForge `26.4.x` 的 `BlocksAttacks` /
   `LivingEntity` 补丁明确给 `BlocksAttacks` 加 6 参重载并把 `applyItemBlocking` 调用改成
   6 参（末参 `event.shieldDamage()`）。拿到真实 patched jar 或 CI 后应看到 0/0。
4. **SPR 26.4.1 实件是 `1.5.5+26.4.1`（Modrinth `XFq40QNM`）**：不是 26.4 线的
   `1.5.4+26.4`（`Dzwk42Bd`）；元数据里 NeoForge 下界仍是 `[26.4.0.34-beta,)`、MC 是
   `[26.4,26.5)`，别因为看到 26.4 字样就误判拿错文件。
5. **批量替换的 `26_4` 盲区**：本线从 26.4 派生时，`26.4` → `26.4.1` 的普通替换不会命中
   文件名 `NEOFORGE_26_4_PORT_RECORD.md`（`26_4`）以及脚本内正则 `26\.4` / YAML tag 规则；
   改完必须全仓双重检查 `git grep -F '26.4'`、`git grep -F '26\.4'`、`git grep -F '26_4'`，
   并把记录文件 `git mv` 为 26.4.1 专属内容（不能只自动替换旧记录）。
6. **本机离线编译的替代 classpath 不是 patched jar**：没有 NeoForge 26.4.1 安装/patched jar，
   离线编译实际用的是 26.4.1 Fabric 原版客户端 jar（含原版 `net.minecraft.*`）加 26.4 的
   NeoForge 依赖集/universal jar。它能抓住原版 API 差异，但不能替代真实 NeoForge 26.4.1
   patched jar 的 mixin 字节码审计；记录里必须如实写明，不能写成已用 26.4.1.5-beta
   patched jar 跑过 0/0。
7. **CI 依赖抓取必须钉 manifest URL，不能取 Modrinth“最新”**：`fetch_ci_dependencies.py` 原先
   按 `GAME_VERSION` 查 Modrinth 取最新文件；Modrinth 的 `game_versions` 交集会把 SPR
   `1.5.5+26.4.1`（`XFq40QNM`）也列在 `26.4` 下并排到 `1.5.4+26.4`（`Dzwk42Bd`）前面，导致
   26.4 线 CI 把它落到 `1.5.4+26.4` 文件名后 SHA-256 不匹配而失败。现改为直接下载 manifest
   中每个必选行的固定 `source_url` 并校验摘要（GitHub / `cdn.modrinth.com` / Maven Central），
   两线同步；以后新增/升级依赖时必须保证 manifest URL 与 SHA-256 成对更新。
8. **新分支版本号命名**：本线是新建的 `26.4.1-neoforge`，`mod_version` 写
   `2.14.2+neoforge.26.4.1.Beta-1` 只是分支后缀命名，不是发版；没有打 tag、没有发布 release，
   也不要改 26.4/26.3 等其他既有线的 `mod_version`。
9. **继承自 26.4 的共性坑**：`Mth.clamp` 已删除、`BlocksAttacks`/`applyItemBlocking` 返回
   `Optional<Float>`、`GunSoundInstance#resolveAndSelectSound` 改名、`ParticleArgument.readParticle`
   移除、`T : Any` 泛型上界；完整说明见 `26.4-neoforge` 分支的
   `docs/records/NEOFORGE_26_4_PORT_RECORD.md`，移植到 26.4.1+ 时逐项 `javap` 复核。

## 6. 后续验收清单（尚未完成项）

1. 在能访问 `maven.neoforged.net` 的机器/CI 上取得真实
   `minecraft-client-patched-26.4.1.5-beta.jar`，复跑
   `audit_port.py --strict --minecraft-jar <该 jar>`，确认 0 error / 0 warning。
2. ~~完整 `./gradlew test build`（或 CI 四条工作流）通过~~：已由 GitHub Actions
   `compile-check` / `build` / `consistency` 全绿完成，确认 `checkModIcon` /
   `checkVendoredDependencies` / `checkJarContents` 随 `build` 全绿。
3. 26.4.1 NeoForge 客户端启动日志无 `MixinApplyError` / `InvalidInjectionException` /
   `Scanned 0 target(s)`；专服到 `Done (...)!`。
4. 实机回归：开枪/换弹/开镜/卸弹、盾牌格挡耐久与禁用（重点确认 6 参 `hurtBlockingItem` 注入
   生效）、子弹粒子（含 SNBT 粒子）、近战 combo、RPM/后坐力图表、可选 Sound Physics。

## 8. 运行时描述符修复（2026-12-26）

- 坑：`InaccuracyTypeMixin` 的 `@WrapOperation` 方法选择器把 `Ljava/util/function/DoubleSupplier;` 的分号漏在 `)` 前（`DoubleSupplier)Lcom/...`），编译期无感，运行期 Mixin 解析选择器会报 `Invalid descriptor` / `InvalidInjectionException`。已补齐分号；六条 NeoForge 线统一用严格 JVM 描述符解析检查了所有 `method=` / `target=` 选择器。

## 2026-12-26 运行时 Mixin 复查补丁：SoundPhysicsMixin 的 SPR 26.x 参数类型修复

- 复查方法：对编译后 jar 的 `RuntimeVisibleAnnotations` / `RuntimeVisibleParameterAnnotations` 做二进制级校验，核对 `@Mixin` 目标类、`@Shadow`/`@Accessor`/`@Invoker`、所有 injector 的 `method=` 选择器与 `@At` 目标（含 INVOKE/FIELD/NEW 及 ordinal），并按目标方法描述符校验 `@Inject` handler（含 MixinExtras `@Local` sugar 参数去掉后的基础参数）是否兼容。
- 发现的问题：SPR 26.x 的 `SoundPhysics.evaluateEnvironment(int, double, double, double, SoundSource, Identifier, float)` 第 7 个参数是 `float directGainScale`，而 `SoundPhysicsMixin` 的 `begin` / `complete` / `clear` 三个 `@Inject` handler 仍写成 `boolean auxOnly`。不装 SPR 时插件会跳过该类，但一旦安装 SPR，Mixin 会因 handler 描述符与目标方法参数类型不匹配抛出注入异常。
- 修复：三个 handler 的该参数统一改为 `float directGainScale`。（1.21.11 线的 SPR `1.5.1+1.21.11` 该参数确为 `boolean`，保持不变。）
- 复跑校验：`237` 项检查全部通过，0 error；运行时环境：26.4.1 R1 + 26.4.1 Fabric 原版客户端 jar（本机缺 NeoForge 26.4.1 patched jar）+ libs SPR 1.5.5+26.4.1。
