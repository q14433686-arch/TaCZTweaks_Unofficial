# 26.4 移植状态与待办

本线是 **Fabric 26.4** 发行线，目标为 Minecraft 26.4 与 TaCZ Refabricated
`1.2.0+fabric.26.4.R2`（Core 版本 `1.2.0`）。它从已适配 1.2.0 的 26.3 线分出，继承
1.2.0 的注入点改造、描述符全量绑定与静态审计增强，并处理 Minecraft 26.4 带来的破坏。

## 已完成（本地验证）

- 构建链：Gradle 9.9.2、Fabric Loom 1.19.7、Kotlin 2.5.0、Fabric Loader 0.20.1、
  Fabric API `0.169.3+26.4`、FLK `1.14.4+kotlin.2.5.0`、YACL `3.9.12+26.4-fabric`、
  Mod Menu `22.0.0-rc.3`（compileOnly）。
- 版本元数据：`gradle.properties` 的 `mod_version=2.14.2+fabric.26.4.Beta-1`，
  `fabric.mod.json` 精确依赖 `minecraft =26.4` 与 `tacz =1.2.0+fabric.26.4.R2`；
  运行时闸门 `SUPPORTED_TACZ_VERSION` 与清单、审计、一致性脚本同步。
- Minecraft 26.4 API 适配：
  - `LivingEntity#applyItemBlocking` / `BlocksAttacks#resolveBlockedDamage` 改为返回
    `Optional<Float>`；`LivingEntityMixin`（bullet_interactions）的 HEAD/RETURN 注入签名与
    `@WrapOperation` 均保留 `Optional` 语义（empty 表示未格挡，不再压成 0）。
  - `GunSoundInstanceMixin` 的目标方法从 `getOrResolve` 改为 26.4 的
    `resolveAndSelectSound`，仍在内层 `TaczSound` 构造后写 mono 标记。
  - `BulletParticlesManager` 不再调用被移除的 `ParticleArgument.readParticle`，改为按
    `BuiltInRegistries.PARTICLE_TYPE` 与 `ParticleType.codec()` 解析同样的
    `<id>{SNBT}` 语法；解析失败仍只记日志跳过。
  - `Mth.clamp` 已移除，匍匐俯仰与匍匐过渡动画改用 JDK 21+ `Math.clamp`。
  - Kotlin 2.5 对 Mojang `Codec<T : Any>` 的类型参数收紧为显式非空：配置同步接口、
    `DispatchCodec` 与 `singleOrListCodec` 补 `<T : Any>` 上界。
- 审计与回归：`audit_port.py --strict` 对真实 26.4 Minecraft jar 与 TaCZ 26.4 R2 jar 为
  0 error（仅保留既有的可选 `hurtBlockingItem` 调用点 warning）；
  `check_release_consistency.py`、依赖范围与 release-tag 回归测试随本线版本动态读取。
- 独立服务端实机启动：以真实 TaCZ `1.2.0+fabric.26.4.R2` 与完整模组 jar 启动，日志到达
  `Done!`，无 `MixinApplyError` / `InvalidInjectionException`。

## 尚未验证 / 待办

- 客户端 `runClient` 与进世界后的完整玩法手测（开火、后坐力、音效 mon 转换、改装界面、
  护盾规则）尚未逐项记录；发布前应补齐。
- 26.4.1 发行线从本线分出，切换 Minecraft 26.4.1 / Fabric API `0.170.0+26.4.1` 并另行验证。
- 本线尚未打 tag 或发布 GitHub Release。