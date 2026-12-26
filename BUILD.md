# 构建指南

目标：Minecraft 26.4.1、NeoForge 26.4.1.5-beta（26.4.1 仅 beta 通道）、Java 25、
TaCZ: Renovated `1.2.0+neoforge.26.4.1.R1`。当前产物版本：
`2.14.2+neo.26.4.1.tacz1.2.0.Beta-1`。

> 26.4.1 线已完成源码适配、离线验证与 GitHub Actions CI：在维护者 Windows 机器（JDK 25）上用
> 26.4.1 Fabric 原版客户端 jar + NeoForge 26.4.0.34 依赖集 + 实际 26.4.1 `libs/` jar 跑通离线
> Kotlin/Java 编译、一致性门禁、图标门禁与 11 项纯 JDK 单测；`audit_port.py --strict` 仅报
> 2 个预期 error（原版 jar 缺 NeoForge 给 `BlocksAttacks` 打的 6 参 `hurtBlockingItem` 补丁，
> 已由 NeoForge 26.4.x 补丁源码核实）。GitHub Actions 的 `compile-check`、`build` 与
> `consistency` 工作流已全部通过（使用真实 26.4.1.5-beta 工具链）。本机 `gradlew build` 仍因
> 无法解析 `maven.neoforged.net` 不可用；真实 26.4.1.5-beta patched jar 的严格审计复跑与游戏内
> 验证由维护者按 `docs/records/NEOFORGE_26_4_1_PORT_RECORD.md` §6 清单补做。26.2 线的构建/实机
> 结论不自动适用于 26.4.1。

## 1. 环境

| 项目 | 要求 |
|---|---|
| JDK | Java 25；`java -version` 与 `./gradlew --version` 都必须显示 25 |
| 网络 | 首次构建需访问 Gradle、Maven Central 和 NeoForged Maven |
| 磁盘 | 建议至少 2 GB 空闲 |
| 内存 | 建议至少 4 GB；低内存环境可下调 `org.gradle.jvmargs` |

ModDevGradle 版本固定为 `2.0.144`。Minecraft 26.4.1 未混淆，不配置 mappings。

## 2. 获取源码

```bash
git clone https://github.com/q14433686-arch/TaCZTweaks_Unofficial.git
cd TaCZTweaks_Unofficial
git checkout 26.4.1-neoforge
```

## 3. 准备 `libs/`

jar 不提交到 Git。来源、用途、许可证和 SHA-256 见
`RESOURCE_IMPORT_MANIFEST.tsv` 与 `libs/README.txt`。

### 编译必需

```text
libs/tacz-1.2.0+neoforge.26.4.1.R1.jar
libs/yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar
libs/sound-physics-remastered-neoforge-1.5.5+26.4.1.jar
libs/commons-math3-3.6.1.jar
```

来源：

- TaCZ: Renovated：<https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.4.1的mod文件_1.2.0_R1>
- YACL：Modrinth `RtfTksv4` 的共享 `yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar`（同一 jar 同时声明支持 MC `26.4`/`26.4.1`，文件名仍含 `26.4`；双端必需）
- Sound Physics Remastered：NeoForge **1.5.5+26.4.1**（上游 master 已钉 26.4.1）
- Commons Math 3.6.1：Maven Central

### 可选兼容核对件

```text
libs/firstaid-1.3.0-patched+neoforge26.4.1.jar  # 26.4.1 发行物未核实；拿到后需重新核验 1.3.x shader override
libs/pillagers_gun-3.3.5-neoforge-26.4.1.jar    # 26.4.1 发行物未核实
```

First Aid 与 Pillager's Gun 通过反射/字符串目标接入，不是编译硬依赖；放入后可让人工/jar 审计更接近
实际运行组合。

除共享的 YACL jar 外，构建脚本会忽略 `- _ . +` 与空格后按关键词匹配，并要求目标 jar 名同时包含 `26.4.1`（YACL 保留 `26.4` token，原因见上）；任何名字含 `fabric` 的 jar 都会被故意排除。这样旧 26.2/26.1.2 或错误加载器文件不会被静默拿来编译。

```bash
python3 scripts/download_dependencies.py --check-only
```

`pending` 摘要只允许用于可选兼容件的核实阶段；必选依赖（TaCZ、YACL、SPR、commons-math3）的
SHA-256 已在维护者机器上用实际下载文件复算并写回 manifest。First Aid 与 Pillager's Gun 暂无
已核实的 26.4.1 发行物，仍在 manifest 中如实标为 `pending`。

## 4. 一致性与静态审计

```bash
python3 scripts/check_mod_icon.py
python3 scripts/check_release_consistency.py
python3 scripts/audit_port.py --strict
```

如果依赖 jar 尚未放入，`audit_port.py` 会报告无法检查目标类；这不算 mixin 验证通过。
可以用 `--minecraft-jar <path>` 让脚本检查 MDG 生成的 Minecraft 26.4.1 jar。

## 5. 单元测试与构建

```bash
./gradlew test
./gradlew clean build --stacktrace
```

`build` 同时执行纯 Groovy 的图标、依赖 manifest 门禁，不依赖 Python。测试源集只包含纯 JDK 的
版本门、数学、投射物索引和拆栈测试，不经 ModDevGradle。

预期产物：

```text
build/libs/tacztweaks-2.14.2+neo.26.4.1.tacz1.2.0.Beta-1.jar
build/example-pack/tacz-tweaks-example-pack-2.14.2+neo.26.4.1.tacz1.2.0.Beta-1.zip
```

Kotlin stdlib 2.4.10 通过 `jarJar` 内嵌；依赖模组和本地 `libs/*.jar` 不进入发布 jar。

## 6. 客户端验收

把发布 jar 与匹配的 TaCZ: Renovated、YACL 放进一个干净 NeoForge 26.4.1.5-beta 客户端。
启动日志不得出现：

- `MixinApplyError`
- `InvalidInjectionException`
- `Critical injection failure`
- `Scanned 0 target(s)`

进入主界面后执行最小实测：

1. 进入世界并拿起 TaCZ 枪；
2. 开镜；
3. 换弹；
4. 卸弹；
5. 从 NeoForge 模组列表打开配置屏并保存；
6. 执行数据包重载，确认无 reload error。

只有实际完成后才能在兼容矩阵中写“客户端/游戏验证”。

## 7. 专服验收

```bash
./gradlew runServer --args='--nogui'
python3 scripts/check_server_log.py run/logs/latest.log
```

必须出现 `Done (...)!`，且日志中没有 mixin/injection/startup fatal。客户端类使用独立
`@Mod(..., dist = Dist.CLIENT)` 入口；专服冒烟仍不可省略。

## 8. 常见问题

| 现象 | 处理 |
|---|---|
| `Missing required compile dependencies` | 按第 3 节补齐 26.4.1 NeoForge jar；检查文件名是否含 `26.4.1`，且不含 `fabric` |
| `Unresolved reference: tacz / dev / com.sonicether` | 本地依赖未识别；先看 `checkRequiredDependencies` 列出的文件名 |
| `invalid source release 25` / `UnsupportedClassVersionError` | Gradle daemon 使用了旧 JDK；`./gradlew --stop` 后修正 `JAVA_HOME` |
| 启动拒绝 TaCZ 版本 | 只接受 `1.2.0+neoforge.26.4.1.R1` 及同家族后续 R<n> |
| Vineflower OOM | 默认已 `disableRecompilation = true`；IDE 反编译只应在大内存机器启用 |
| `BlocksAttacks#hurtBlockingItem` 注入为 0 | 核对 NeoForge 26.4.1.x patches（与 26.2.x 该 hunk 相同）；当前主路径必须是 6 参 `(Level, ItemStack, LivingEntity, InteractionHand, float, int)` |
