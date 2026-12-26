# NEOFORGE 26.4 移植执行记录（26.3-neoforge → 26.4-neoforge / TaCZ: Renovated 1.2.0 R1）

- 日期：2026-12-26。
- 基线：`26.3-neoforge` 线 `340b394`（该线已完成 TaCZ: Renovated 1.2.0 适配）。
- 目标：Minecraft `26.4`、NeoForge `26.4.0.34-beta`、TaCZ: Renovated `1.2.0+neoforge.26.4.R1`
  （`mod_version` 保持 `2.14.2+neoforge.26.4.Beta-1`；**未打 tag、未发版、未改既有线的版本号**）。
- 本记录同时是 26.4 线的独有坑点清单，供后续 26.4.1 及未来版本移植参考。

## 1. 依赖矩阵（2026-12-26 在维护者机器上实测）

| 依赖 | 目标 | 证据 |
|---|---|---|
| Minecraft | `26.4` | `minecraft-client-patched-26.4.0.34-beta.jar`（PCL2 `26.4-NeoForge_26.4.0.34-beta` 运行时目录） |
| NeoForge | `26.4.0.34-beta`，range `[26.4.0.34-beta,)` | TaCZ 26.4 R1 的 `META-INF/neoforge.mods.toml` 明文声明 `versionRange="[26.4.0.34-beta,)"` |
| TaCZ: Renovated | `1.2.0+neoforge.26.4.R1` | `libs/tacz-1.2.0+neoforge.26.4.R1.jar`（74,274,710 B），SHA-256 `d602aad108cd961fcdfdaa1ad71062950098ebad122e05bc0035bbf94705413f`；release tag `26.4的mod文件_1.2.0_R1` |
| YetAnotherConfigLib | `3.9.12+26.4-neoforge`，range `[3.9.12,3.10.0)` | `libs/yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar`（Modrinth `RtfTksv4`），SHA-256 `f91e13da1cc8a18f5f65b87e18ef2ced1b0f4345cb458d69375d190623033508`；嵌入元数据声明 Minecraft `[26.4,26.5)` |
| Sound Physics Remastered | `1.5.4+26.4`，range `[1.5.4,1.6.0)` | `libs/sound-physics-remastered-neoforge-1.5.4+26.4.jar`（Modrinth `Dzwk42Bd`），SHA-256 `e719c5236889cc4e52b555df46f6ded15000533bc5796e29f9f5527e31b4f3ea`；嵌入元数据声明 NeoForge `[26.4.0.0-beta,)`、Minecraft `[26.4,26.5)` |
| Apache Commons Math | `3.6.1` | `libs/commons-math3-3.6.1.jar`，SHA-256 `1e56d7b058d28b65abd256b8458e3885b674c1d588fa43cd7d1cbb9c7ef2b308` |
| Java / Kotlin / MDG | 25 / 2.4.10 / 2.0.144 | 与 26.3 线相同；Kotlin 2.4.10 的 K2 编译器可接受 26.4 Fabric 的 `T : Any` 泛型边界，未强升 2.5 |
| First Aid / Pillager's Gun | 可选，26.4 发行物未核实 | 保持 `pending`；反射/字符串目标不参与编译，manifest 如实记录 |

注意：26.3 文档里残留的旧占位值（NeoForge `0.51-beta`、YACL `3.9.4`、SPR `1.5.1`）在 26.4 全部以
实际 jar 内嵌元数据为准，不可照抄。

## 2. 本线源码改动

### 2.1 TaCZ: Renovated 1.2.0 R1 适配（承接 26.3 线并逐项验证）

- 版本门：`TaczVersionSupport.EXPECTED_CORE_VERSION = "1.2.0"`、`EXPECTED_FAMILY = "neoforge.26.4"`、
  `MIN_REVISION = 1`；拒绝 `1.1.8+neoforge.26.4.*`、r0 与畸形后缀。
- `InaccuracyTypeAccessor` / `TaCZTweaks#getInaccuracyTypes`：1.2.0 把 `isMove` 改为
  `movement(LivingEntity)`，invoker 改为 `movement(entity)`，判定 `> 0.05`。
- `IMeleeWeaponMixin`：绑定 6 参 `performAttack(ServerPlayer, ItemStack, MeleeAction, Vec3,
  Vec3, int combo)` 重载并调用 `getAttackInfo(action, combo)`。
- 重载显式化：`CameraSetupEventMixin`（`initialCameraRecoil(GunFireEvent)`）、
  `InaccuracyTypeMixin`（2 参 `getInaccuracyType` 描述符）、`EntityBulletRendererMixin`
  （`shouldRender` 带 `float partialTicks`）、`RefitKeyMixin`（`onRefitPress()V`）。
- `RpmModifier`：1.2.0 把原始 RPM 采样移到私有 `getDisplayRpm(GunData, FireMode,
  AttachmentCacheProperty, boolean)`；`modifiers/RPMModifierDiagramMixin` 与
  `tweaks/RPMModifierMixin` 挂到该 static 方法。
- `RecoilModifier`：1.2.0 R1（26.4）的 `getPropertyDiagramsData` 直接读
  `AttachmentCacheProperty#getCache` 的 `ParameterizedCachePair`，**不再调用
  `getMaxInGunRecoilKeyFrame`**；`modifiers/RecoilModifierDiagramMixin` 已从源码与 mixin JSON
  移除，缓存初值由 `RecoilModifierMixin#initCache` 统一处理。
  （与 1.21.11 R1 不同：1.21.11 R1 的字节码仍调用两次 `getMaxInGunRecoilKeyFrame`，
  1.21.11 线保留该 mixin；不要把两条线的结论互相照搬。）
- `SoundPlayManagerMixin`：1.2.0 音效 id 从 `Identifier` 换成 `SoundData`；`playClientSound`
  新重载 `(Entity, SoundData, FFI)` 与 `(Entity, SoundData, FFIZIZZ)`，用
  `SoundData#getSound()` 取真实 id；`GunDisplayInstance#getSoundData(String)` 取代旧
  `getSounds(String)`。
- `GunSoundInstance`：1.2.0 实际枪声路径直接构造 10 参构造器；`GunSoundInstanceMixin`
  保留 10 参 mono 记录注入（另有 8/9 参构造器）。

### 2.2 Minecraft 26.4 / NeoForge 26.4 API 差异（本线新改）

- **`Mth.clamp` 在 26.4 移除**：`CrawlPitchController`（pitch 上下限、clamp、distance 共 4 处）
  与 `AvatarRendererMixin`（swimAmount 1 处）改用 Java 21+ `Math.clamp`；float/double 实参
  类型与 `Mth.clamp` 重载一一对应，编译通过。
- **格挡伤害返回值 `Optional<Float>`**：26.4 中 `BlocksAttacks#resolveBlockedDamage(DamageSource,
  float, double)` 返回 `Optional<Float>`，`LivingEntity#applyItemBlocking(ServerLevel,
  DamageSource, float)` 同样返回 `Optional<Float>`（未格挡时为 empty）。`LivingEntityMixin`
  的 HEAD/RETURN `CallbackInfoReturnable`、`@WrapOperation` 的 `Operation<Optional<Float>>`
  与 handler 返回类型全部同步；保留 vanilla 的 empty 语义，不把 empty 压成 `0.0F`；
  成功时返回 `Optional.of(Math.clamp(result.getBlockedDamage(), 0.0F, amount))`。
- **NeoForge `hurtBlockingItem` 调用点**：26.4.0.34-beta 的 `BlocksAttacks` 同时存在 5 参与
  6 参 `hurtBlockingItem(..., float, int fixedDamage)`，但
  `minecraft-client-patched-26.4.0.34-beta.jar` 中 `LivingEntity#applyItemBlocking` 字节码
  **只调用 6 参版本**。本线只保留 6 参 `@WrapOperation`（默认 `require=1`），删除原 5 参
  vanilla fallback；保留 5 参会成为死代码，且 `audit_port.py --strict` 会把不存在的
  `@At` 目标报为 error。
- **`GunSoundInstance` 覆写改名**：26.3 的 `getOrResolve` 在 26.4 再次改名为
  `resolveAndSelectSound(SoundManager)Z`；`GunSoundInstanceMixin` 的 method 与 handler 名称、
  注释同步更新。26.4 中 `GunSoundInstance` 仍有 8/9/10 参构造器、`TaczSound` 内部类仍在。
- **`ParticleArgument` 及其 `readParticle` 被移除**：`BulletParticlesManager.kt` 改为手工解析
  `<id>{SNBT}`：
  `Identifier.read(StringReader)` -> `BuiltInRegistries.PARTICLE_TYPE.getValue(id)` ->
  无 `{` 时 `NbtOps.INSTANCE.emptyMap()`，有 `{` 时
  `TagParser.create(NbtOps.INSTANCE).parseAsArgument(reader)` ->
  `RegistryOps.create(NbtOps.INSTANCE, entity.registryAccess())` ->
  强转 `type.codec().codec()` 为 `Codec<ParticleOptions>` 后 `parse(...).getOrThrow(...)`。
  保留原有“解析失败只记 logger.error 并 return，绝不拖垮实体 tick”的边界。
- **Kotlin 泛型非空边界**：对齐 Fabric 26.4 的改动，给
  `SyncableCodecConfig` / `SyncableEntryAddable` / `SyncableJsonFileCodecConfig#registerSyncable`、
  `DispatchCodec<T : Any>` / `getCodec` 的 `where T : DispatchCodec<*>, T : Any` /
  `dispatchBy<E : Any, K : Any>`、`Util.singleOrListCodec<T : Any>` 加上非空上界。
  本线仍用 Kotlin 2.4.10（K2 编译器离线编译通过；Gradle 缓存也仅有 2.4.10）。

## 3. 版本、脚本、CI 与文档

- `gradle.properties`：`minecraft_version=26.4`、`neo_version=26.4.0.34-beta`、
  `mod_version=2.14.2+neoforge.26.4.Beta-1`（未改既有线版本号；本线是新建分支）。
- `build.gradle`：`libs/` 匹配 token 全部为 `26.4`；TaCZ/YACL/SPR 来源文本与
  `RESOURCE_IMPORT_MANIFEST.tsv` 的实际 26.4 文件一致。
- `src/main/templates/META-INF/neoforge.mods.toml`：26.4 文案、TaCZ `versionRange="[1.2.0,)"`、
  YACL `[3.9.12,3.10.0)`、SPR `[1.5.4,1.6.0)`。
- `scripts/audit_port.py`：`TA_CZ_JAR=libs/tacz-1.2.0+neoforge.26.4.R1.jar`、
  `TACZ_VERSION_PATTERN` 要求 `1.2.0+neoforge.26.4.R<n>`、`neo_version` 期望 `26.4.0.34-beta`、
  YACL/SPR 范围断言同步。注意正则里的转义写法 `26\.3` 不会被普通文本替换命中，已单独修正为
  `26\.4`。
- `scripts/check_release_consistency.py`：与 `gradle.properties`、`mods.toml` 对齐的 26.4 期望值。
- `.github/workflows/{build,compile-check,consistency,release}.yml` 与 `docs/ci/` 副本：
  26.4 分支/产物/发布 tag 正则 `^\(NEO\)26\.4...`（同样已修转义）；`fetch_ci_dependencies.py`
  `GAME_VERSION="26.4"`。
- 文档：README/BUILD/CHANGELOG/AGENTS/AUDIT/COMPATIBILITY/KNOWN_ISSUES/LICENSES/
  THIRD_PARTY_NOTICES/`RESOURCE_IMPORT_MANIFEST.tsv`/`libs/README.txt` 全部按 26.4 实件更新；
  旧的 26.1.2/26.2 记录文档保留作历史。

## 4. 验证记录（2026-12-26，维护者 Windows 机器，JDK 25）

- 离线主源码编译（K2JVMCompiler 2.4.10 + javac 25，classpath 为 26.4 PCL2 运行时 + 实际
  `libs/` 四个 jar）：`KOTLIN EXIT 0`、`JAVAC EXIT 0`（仅 deprecation note）。
- `python scripts/audit_port.py --strict --minecraft-jar .../minecraft-client-patched-26.4.0.34-beta.jar`：
  `AUDIT: 0 error(s), 0 warning(s)`。
  （首次运行唯一报错为 `LivingEntityMixin` 5 参 `hurtBlockingItem` 的 `@At` 目标在 26.4
  客户端字节码不存在；按 §2.2 删除死代码后为 0/0。）
- `python scripts/check_release_consistency.py`：`RELEASE CONSISTENCY: OK`
  （仅提示两个未出现的可选件 manifest 行）；`check_mod_icon.py`：OK（512x512，SHA-256
  `c8591fdd552d0bbad05cd8a60136faf89d5e9fd6d0dab08eb96fa04439c6db9d`）。
- 纯 JDK Kotlin 单测（`TaczVersionSupportTest` 等）：11 found / 11 succeeded / 0 failed。
- 完整 `./gradlew --offline test` 在本地已尝试，但在 `:createMinecraftArtifacts` 因
  `java.net.ConnectException` / `UnresolvedAddressException`（解析不到
  `maven.neoforged.net`）失败，属于网络不可达而非源码错误。
- GitHub Actions（远端 `q14433686-arch/TaCZTweaks_Unofficial` 的 `26.4-neoforge` 分支）：
  首次 `build` / `compile-check` 在 “Fetch binary dependencies into libs/” 失败——脚本按
  Modrinth API 取 26.4 最新文件时选中了同时列入 26.4 的 SPR `1.5.5+26.4.1`，落到
  `1.5.4+26.4` 文件名后 SHA-256 不匹配。把 `fetch_ci_dependencies.py` 改为直接下载 manifest
  固定 URL 并校验摘要后，`consistency`、`compile-check` 与完整 `build` 均通过
  （提交 `92ceb2f`）。26.4.1 线已同步同一修复（提交 `5f3c360`）。
- 26.4 客户端启动、26.4 专服启动、实机玩法测试仍未执行；本记录不把这些写成已通过。

## 5. 26.4 独有坑点速查（以后移植先看这里）

1. **`Mth.clamp` 删除**：`Mth.lerp` 仍在，但 `Mth.clamp` 不在；改用 `Math.clamp`，注意
   `Math.clamp(long, int, int)` 等重载会按实参类型选，float/double 要保留对应字面量。
2. **格挡链返回 `Optional<Float>`**：`BlocksAttacks#resolveBlockedDamage` 与
   `LivingEntity#applyItemBlocking` 都改了；Mixin 的 `CallbackInfoReturnable`、
   `Operation<...>`、handler 返回类型必须全链路改，别把 empty 当作 0。
3. **NeoForge 6 参 `hurtBlockingItem`**：26.4 客户端字节码只调用
   `hurtBlockingItem(Level, ItemStack, LivingEntity, InteractionHand, float, int)`；
   5 参重载虽然还在 `BlocksAttacks` 里，但 `LivingEntity#applyItemBlocking` 不调用。
   别从 26.1.2/26.2 或 26.3 带着 5 参 fallback 一起抄过来（会成死代码并触发严格审计 error）。
4. **`GunSoundInstance` 方法二次改名**：26.3 叫 `getOrResolve`，26.4 叫
   `resolveAndSelectSound`；每个版本都要 `javap` 实测，不能跨线复用字符串。
5. **`ParticleArgument.readParticle` 移除**：不能用旧 API；按 §2.2 手工 codec 解析，并保留
   try/catch 防止数据包粒子写错时崩实体 tick。
6. **Kotlin 泛型上界**：Fabric 26.4 的 `Syncable*`、`DispatchCodec`、`singleOrListCodec`
   均改为 `T : Any`；本线 2.4.10 能编译，但移植到 26.4.1/未来 Kotlin 2.5 时不要漏掉
   这些上界，否则会遇到 nullable type parameter 的编译错误。
7. **`RecoilModifier` 图表 mixin 不是 1.21.11 同款**：26.4 R1 的
   `getPropertyDiagramsData` 走 `AttachmentCacheProperty#getCache` 的 `ParameterizedCachePair`，
   不调用 `getMaxInGunRecoilKeyFrame`；26.4 线删 `RecoilModifierDiagramMixin`，但
   `RpmModifier` 仍需要 `getDisplayRpm` 钩子。移植前先 `javap -c` 确认。
8. **TaCZ 1.2.0 音效 `SoundData` 与 10 参 `GunSoundInstance`**：旧 `Identifier` 5 参/9 参
   `playClientSound` 钩子会编译通过但运行期静默失效；mono 标记必须额外覆盖 10 参构造器。
9. **依赖元数据别信旧文档**：以实际 jar 嵌入的 `neoforge.mods.toml` 与 SHA-256 为准。26.4
   实件是 NeoForge `26.4.0.34-beta`、YACL `3.9.12+26.4-neoforge`、SPR `1.5.4+26.4`；
   26.3 文档里的 `0.51-beta` / `3.9.4` / `1.5.1` 已过时。
10. **批量替换版本号的盲区**：脚本/Python 正则里的 `26\.3`、YAML shell 条件里的
    `^\(NEO\)26\.3` 不会中的普通 `26.3` 替换；改完必须全仓 `git grep -F '26\.3'` 与
    `git grep -F 26.3` 双重检查，并单独审计 `RESOURCE_IMPORT_MANIFEST.tsv`（旧模板里常有
    pending 占位，需用实际下载件回填）。
11. **CI 依赖抓取不要按 Modrinth “游戏版本最新”选版**：Modrinth 的 `game_versions` 是集合，
   SPR `1.5.5+26.4.1`（`XFq40QNM`）同时列出 `26.4` 与 `26.4.1`，会排在 `1.5.4+26.4`
   （`Dzwk42Bd`）前面；按“最新”下载会把它塞进 `1.5.4+26.4` 文件名并触发 SHA-256 不匹配。
   现 `fetch_ci_dependencies.py` 直接下载 manifest 的固定 `source_url`（GitHub /
   `cdn.modrinth.com` / Maven Central）并校验摘要；升级依赖时 URL 与 SHA 必须成对更新。
12. **CI 触发提示**：`build`/`compile-check` 的 `paths-ignore` 忽略 `docs/**` 与 `**/*.md`；
   只改文档不会重跑编译门禁，需改源码/脚本或改 `.github/workflows/*.yml` 才能触发。

## 6. 后续验收清单（尚未完成项）

1. ~~完整 `./gradlew test build`（或 CI 四条工作流）通过~~：已由本地离线编译/单测与
   GitHub Actions `build` / `compile-check` / `consistency` 全绿完成，确认 `checkModIcon` /
   `checkVendoredDependencies` / `checkJarContents` 随 `build` 全绿。
2. 26.4 客户端启动日志无 `MixinApplyError` / `InvalidInjectionException` /
   `Scanned 0 target(s)`；专服到 `Done (...)!`。
3. 实机回归：开枪/换弹/开镜/卸弹、盾牌格挡耐久与禁用、子弹粒子（含 SNBT 粒子）、
   近战 combo、RPM/后坐力图表、可选 Sound Physics。
4. 26.4.1 线从本线派生后，按 26.4.1 专属依赖与 API 再跑同一套静态审计并在记录中补坑。

## 7. 运行时描述符修复（2026-12-26）

- 坑：`InaccuracyTypeMixin` 的 `@WrapOperation` 方法选择器把 `Ljava/util/function/DoubleSupplier;` 的分号漏在 `)` 前（`DoubleSupplier)Lcom/...`），编译期无感，运行期 Mixin 解析选择器会报 `Invalid descriptor` / `InvalidInjectionException`。已补齐分号；六条 NeoForge 线统一用严格 JVM 描述符解析检查了所有 `method=` / `target=` 选择器。

## 2026-12-26 运行时 Mixin 复查补丁：SoundPhysicsMixin 的 SPR 26.x 参数类型修复

- 复查方法：对编译后 jar 的 `RuntimeVisibleAnnotations` / `RuntimeVisibleParameterAnnotations` 做二进制级校验，核对 `@Mixin` 目标类、`@Shadow`/`@Accessor`/`@Invoker`、所有 injector 的 `method=` 选择器与 `@At` 目标（含 INVOKE/FIELD/NEW 及 ordinal），并按目标方法描述符校验 `@Inject` handler（含 MixinExtras `@Local` sugar 参数去掉后的基础参数）是否兼容。
- 发现的问题：SPR 26.x 的 `SoundPhysics.evaluateEnvironment(int, double, double, double, SoundSource, Identifier, float)` 第 7 个参数是 `float directGainScale`，而 `SoundPhysicsMixin` 的 `begin` / `complete` / `clear` 三个 `@Inject` handler 仍写成 `boolean auxOnly`。不装 SPR 时插件会跳过该类，但一旦安装 SPR，Mixin 会因 handler 描述符与目标方法参数类型不匹配抛出注入异常。
- 修复：三个 handler 的该参数统一改为 `float directGainScale`。（1.21.11 线的 SPR `1.5.1+1.21.11` 该参数确为 `boolean`，保持不变。）
- 复跑校验：`237` 项检查全部通过，0 error；运行时环境：实际 26.4 R1 + patched MC 26.4.0.34-beta + libs SPR 1.5.4+26.4。
