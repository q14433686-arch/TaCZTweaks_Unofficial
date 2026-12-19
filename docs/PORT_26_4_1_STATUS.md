# 26.4.1 移植状态与待办

本线是 **Fabric 26.4.1** 发行线，目标为 Minecraft 26.4.1 与 TaCZ Refabricated
`1.2.0+fabric.26.4.1.R1`（Core 版本 `1.2.0`）。它从已完成 26.4 API 适配的 26.4 线分出，
仅切换 Minecraft / Fabric API / TaCZ 对应版本，并继承 1.2.0 注入点改造、描述符全量绑定、
静态审计增强与 26.4 的全部原版/上游适配。

## 与 26.4 线的差异

- `gradle.properties`：`minecraft_version=26.4.1`、`fabric_version=0.170.0+26.4.1`、
  `mod_version=2.14.2+fabric.26.4.1.Beta-1`；Loader、FLK、YACL、Mod Menu、Kotlin、
  Loom、Gradle 版本与 26.4 线相同。
- `fabric.mod.json`：`minecraft =26.4.1`、`fabric-api >=0.170.0+26.4.1`、
  `tacz =1.2.0+fabric.26.4.1.R1`。
- 运行时版本闸门 `SUPPORTED_TACZ_VERSION=1.2.0+fabric.26.4.1.R1` / 前缀
  `1.2.0+fabric.26.4.1.R`；清单、审计、一致性脚本同步到 26.4.1 R1。
- TaCZ 26.4.1 R1 相对 26.4 R2 的 Java 源码差异集中在 LRTactical 侧新增的 7 个 mixin
  （`LivingEntityFlashShieldMixin`、`PlayerAttackBackstabMixin`、`LivingEntityFlammableMixin`、
  `PlayerFlammableMixin`、`AnvilMenuMixin`、`AvatarRendererArmPoseMixin`、
  `MinecraftToggleUseMixin`）以及版本字符串；本模组依赖的 mixin 目标签名未变。
- YACL 在 Modrinth 上没有标注 26.4.1 的单独发布；`3.9.12+26.4-fabric` 的 `fabric.mod.json`
  以 `~26.4` 作为 minecraft 谓词，Fabric Loader 在 26.4.1 上接受它。
  `scripts/check_dependency_availability.py` 对 YACL 增加了
  `26.4.1 -> 26.4` 的显式回退查询，其余依赖仍严格要求对应 26.4.1 发布物。

## 已完成（本地验证）

- 构建链：Gradle 9.9.2、Fabric Loom 1.19.7、Kotlin 2.5.0、Fabric Loader 0.20.1、
  Fabric API `0.170.0+26.4.1`、FLK `1.14.4+kotlin.2.5.0`、YACL `3.9.12+26.4-fabric`、
  Mod Menu `22.0.0-rc.3`（compileOnly）。
- 26.4 继承的原版/上游 API 适配：
  - `LivingEntity#applyItemBlocking` / `BlocksAttacks#resolveBlockedDamage` 返回
    `Optional<Float>`；`LivingEntityMixin`（bullet interactions）保留 `Optional` 语义。
  - `GunSoundInstanceMixin` 目标为 `resolveAndSelectSound`。
  - `BulletParticlesManager` 使用 `BuiltInRegistries.PARTICLE_TYPE` 与 `ParticleType.codec()`
    解析 `<id>{SNBT}`。
  - `Mth.clamp` 替换为 `Math.clamp`。
  - Kotlin 2.5 的 `Codec<T : Any>` 显式非空上界。
- 审计与回归：`audit_port.py --strict` 对真实 26.4.1 Minecraft jar 与 TaCZ 26.4.1 R1 jar 为
  0 error（仅保留既有的可选 `hurtBlockingItem` 调用点 warning）；
  `check_release_consistency.py`、依赖范围与 release-tag 回归测试随本线版本动态读取。
- 独立服务端实机启动：以真实 TaCZ `1.2.0+fabric.26.4.1.R1` 与完整模组 jar 启动，日志到达
  `Done!`，无 `MixinApplyError` / `InvalidInjectionException`。

## 尚未验证 / 待办

- 客户端 `runClient` 与进世界后的完整玩法手测（开火、后坐力、音效 mono 转换、改装界面、
  护盾规则）尚未逐项记录；发布前应补齐。
- 本线尚未打 tag 或发布 GitHub Release。