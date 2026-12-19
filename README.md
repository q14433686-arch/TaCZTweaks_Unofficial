# TaCZ Tweaks (Refabricated) — 1.21.11
[![CurseForge Downloads](https://cf.way2muchnoise.eu/full_1659175_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/tacz-tweaks-refabricated)
[![CurseForge Versions](https://cf.way2muchnoise.eu/versions/1659175.svg)](https://www.curseforge.com/minecraft/mc-mods/tacz-tweaks-refabricated/files)
[![GitHub Downloads](https://img.shields.io/github/downloads/q14433686-arch/TaCZTweaks_Unofficial/total?logo=github&label=GitHub%20Downloads)](https://github.com/q14433686-arch/TaCZTweaks_Unofficial/releases)

**English:** an unofficial Fabric 1.21.11 community port of
[`MUKSC/TaCZTweaks`](https://github.com/MUKSC/TaCZTweaks) v2.14.2 for
[`TaCZ_Refabricated_Unofficial`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial).
It is not affiliated with or endorsed by MUKSC, the TACZ Dev Team, or optional compatibility
mod authors. This branch targets **obfuscated Minecraft 1.21.11** with Loom remap and
`tacztweaks.refmap.json`. Install the exact dependencies listed below before filing issues.
Start with [documentation](docs/README.md), [configuration](docs/CONFIGURATION.md),
[compatibility](docs/COMPATIBILITY.md), [known issues](docs/KNOWN_ISSUES.md), and
[support requirements](docs/SUPPORT.md).

**中文：Fabric 移植版 TaCZ Tweaks**，适配非官方 Fabric 移植
[`TaCZ_Refabricated_Unofficial`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial) 的
Minecraft **1.21.11** / Java **21** / **混淆 + Loom remap + refmap** 分支。

原项目：**[MUKSC/TaCZTweaks](https://github.com/MUKSC/TaCZTweaks)**（Forge 1.20.1 / TaCZ 1.1.8），
代码遵循 **GPL-3.0** 发布。本项目与 MUKSC、TACZ Dev Team 无从属或背书关系。

当前测试版本：**Beta-1-hotfix5**（`2.14.2+fabric.1.21.11.Beta-1-hotfix5`）。

[文档索引](docs/README.md) · [安装与构建](BUILD.md) · [配置项](docs/CONFIGURATION.md) · [兼容矩阵](docs/COMPATIBILITY.md) · [问题排查与 Bug 提交](docs/SUPPORT.md) · [Issues](https://github.com/q14433686-arch/TaCZTweaks_Unofficial/issues) · [发布文案](docs/publish/README.md)· [CurseForge](https://www.curseforge.com/minecraft/mc-mods/tacz-tweaks-refabricated)

> **这是非官方社区移植。** 提交问题前必须完成最小环境测试，并移除本模组做相同条件的对照测试。本移植产生的问题不要提交给原版 TaCZ Tweaks、TaCZ 或兼容模组作者。

---

## 当前状态

这是 **仍在追赶 26.2 已验证实现的 1.21.11 移植分支**。当前已具备：

- 配置系统（YACL v3）、JSON 持久化、客户端/服务端同步、ModMenu 入口；
- 基础枪械/移动 tweak、基础卸弹、基础滑铲同步、共享枪声；
- 全局 modifier、bullet interaction / sound / particle / melee data 与行为；
- old v2 bullet interaction converter、burst/pellet selector、shield 交互、projectile explosion `playerDamage`；
- crawl 第一人称 pitch controller 与 AvatarRenderer 第三人称平滑过渡代码；
- First Aid / Pillager’s Gun / Sound Physics Remastered 的 1.21.11 可选兼容代码路径；
- client-only modifier diagrams、gunsmith safety 守卫；
- 示例资源包 `tacz-tweaks-example-pack/`；
- 面向 1.21.11 混淆环境的 mixin/refmap 工程骨架与静态审计脚本。

本轮修复已补上若干**高优先级安全、功能与发布缺口**：

- MixinExtras 升级到 **0.5.4**，与 mixin JSON 的最低版本声明一致；
- `crawl.LocalPlayerCrawlMixin` 改回 `client` 分组；
- 服务端共享枪声加入开关、存活/持枪、命名空间、距离、浮点合法性与限流校验；
- 滑铲 C2S 改为服务端 executor + 短 lease/逐 tick 复验；
- 配置同步 payload 增加 **1 MiB** 上限、绝对拷贝与失败回滚；
- 卸弹逻辑改为 physical / dummy / FUEL / inventory / closed-bolt 分支；
- `SafeMath.blockBreakingDelta`、`ValueRange`、粒子维度/格式/上限与 whizz 去重补强；
- 恢复 old v2 bullet interaction converter、burst/pellet selector、shield 数据结构、entity pierce prepare/finish、projectile explosion `playerDamage`；
- 恢复 gun melee / LRTactical melee block interaction 与 protected block breaking helper；
- 恢复 client-only modifier diagram mixins 与 gunsmith safety 守卫；
- 确认第三人称枪械渲染修复已由 TaCZ 1.21.11 R2 及之后同系列版本自带 `ItemInHandLayerMixin` 原生提供，因此本模组不再单独暴露对应开关；
- 恢复 `betterMonoConversion`：把 TaCZ 的 mono 标记重新接回 `GunSoundInstance` → `SoundBufferLibrary` PCM downmix 路径，并按 1.21.11 源码验证 `SoundBuffer` 构造点；
- 恢复 First Aid / Pillager’s Gun / Sound Physics Remastered 可选兼容代码路径；
- 增加 dedicated-server 日志门禁脚本、混淆端口审计脚本、JUnit 基础测试脚手架与 ASCII `GRADLE_USER_HOME` test staging；
- 版本号与说明文档统一对齐到 **Beta-1-hotfix**（上一轮）/ **Beta-1-hotfix4**（历史发布）命名，并修正文档中遗留的版本/依赖描述错误。

历史发布（**Beta-1-hotfix4**）从 Fabric **`26.3`** 分支同步了那两类「CI 全绿、游戏起不来」的门禁修复。
26.3 线在 2026-09-22 与 2026-10-15 连续踩到三次同类事故，根因都是**只在运行时生效的约束**：
`fabric.mod.json` 的 `depends` 区间与代码里硬编码的版本闸门，编译不读、mixin 静态审计不读、
打包也不读，只有 Fabric Loader 在游戏启动时才执行。同步的是**门禁工具**，不是版本号本身。

- **Fabric API 依赖去掉人为上界**：`>=0.141.6+1.21.11 <0.143.0` → `>=0.141.6+1.21.11`。
  26.3 上同形状的 `<0.162.0` 曾让用户已装的 `0.162.0+26.3` 被 Loader 直接拒绝。
  本线的最低版本保持不变，只删上界；
- **Fabric Loader / FLK / YACL 三处同类上界与精确钉版本一并去掉**（同步 26.1.2 线的修复）：
  `fabricloader: ">=0.19.3 <0.20.0"` → `>=0.19.3`（**0.20.0 于 2026-10-15 发布**，旧区间会让
  所有升级到它的用户 `Incompatible mods found`）、`fabric-language-kotlin: ">=1.13.13 <1.14.0"`
  → `>=1.13.13`（FLK 1.14.0 / 1.14.1 / 1.14.2 均已打 1.21.11 标签，旧区间**已经在拒绝已发布版本**）、
  `yet_another_config_lib_v3: "=3.8.2+1.21.11-fabric"` → `>=3.8.2+1.21.11-fabric`。
  **三处的最低版本都不变**，编译所用版本仍是 1.13.13 / 3.8.2；
- **新增依赖可用性门禁** `scripts/check_dependency_availability.py`：去问 Modrinth
  「我们声明的区间在当前 Minecraft 版本上到底有没有构建能命中」，
  拦下 `gradle.properties` 与 `fabric.mod.json` **彼此自洽但双双脱离现实**的情况；
- **新增运行时闸门交叉校验** `check_runtime_version_gate()`：从 `TaCZTweaks.java` 解析
  `SUPPORTED_TACZ_VERSION` / `SUPPORTED_TACZ_VERSION_PREFIX` / `MIN_SUPPORTED_TACZ_REVISION`，
  验证 `fabric.mod.json` 声明的 TaCZ 版本**能通过这道游戏内闸门**。本线闸门仍是
  **≥R2**（1.21.11 R1 早于本模组需要的 API），26.3 是 ≥R1 —— 两边都不可互相照抄；
- **刻意没有同步 26.3 的 FLK 最低版本**：本线仍以 `>=1.13.13` 起步（这是本线实际编译用的版本）。
  26.3 因为该线上只有 `1.14.1` 才被迫改成 `>=1.14.1+kotlin.2.4.20`；照抄过来会把本线编译用的
  `1.13.13` 排除掉。回归测试 `test_copying_263_flk_range_is_rejected` 固化了这一点。
  但是「**不加上界**」这条策略两条线一致 —— 本线自己的 `<1.14.0` 也在本轮删掉了；
- **改写版本闸门测试**：`TaCZTweaksVersionTest` 现在对 `TaCZTweaks.SUPPORTED_TACZ_VERSION`
  常量求值，而不是手抄字面量 —— 26.3 那次事故正是因为测试断言了**上一条线**的期望，
  一路绿灯反而制造了「已验证」的错觉；
- **落地 5 条 GitHub Actions 流程**：`consistency` / `audit` / `compile-check` / `build`，
  外加仅由 `1.21.11_*` tag 触发的 `release`（自动创建 GitHub Release 并附上正式 jar 与示例包）。
  四条验证流程按本线改写为 **JDK 21**（26.x 未混淆线用 JDK 25），`compile-check` 额外编译测试源集；
- `check_release_consistency.py` 增加 `--require-deps`：`libs/*.jar` 不入 Git，未恢复依赖时
  快速一致性门禁打印 `SKIP` 而不是失败，只有真正恢复过依赖的 job 才强制要求它们存在。

> 跨线同步的完整工单与「不要做什么」清单在 `26.3` 分支的 `docs/CROSS_BRANCH_SYNC.md`。

---

## 仍未完成的差距

以下内容 **不能视为已完成**：

- First Aid / Sound Physics / Pillager’s Gun 的 **1.21.11 实机运行矩阵**；
- `betterMonoConversion` 的 **实机运行验证**（源码与审计例外已补，仍需用户侧带真实 1.21.11 jars/游戏进程做最终确认）；
- 多人/专服/客户端完整实机矩阵；
- 依赖真实 TaCZ / Minecraft jars 的最终 strict audit 与整仓 `./gradlew clean build` 验证；
- **新增 5 条 workflow 与新增测试源集的首次 CI 实跑**：本轮改动是在只能访问
  `api.github.com` 的沙箱里完成的，`./gradlew` 与 `api.modrinth.com` 均不可达。
  Python 侧门禁已本地跑通（`check_release_consistency.py` → OK，`test_dependency_ranges.py`
  → 13 passed），但 `TaCZTweaksVersionTest.kt` 的编译与 `check_dependency_availability.py`
  对真实上游数据的核对，要等 Actions 首次运行才算验证；
- `docs/maintenance/ci-workflow.yml`（早期提案版）已被 `.github/workflows/` 下五条真实流程取代，
  仅作存档保留，不要再安装。

这表示“**尚未完成实测验收**”，不是“Fabric/1.21.11 做不到”。

---

## 依赖

| 类别 | 依赖 | 版本 / 说明 |
|---|---|---|
| 必需 | Minecraft | `=1.21.11` |
| 必需 | Fabric Loader | `>=0.19.3`（无上界，2026-10-15 的 `0.20.0` 可用） |
| 必需 | Fabric API | `>=0.141.6+1.21.11` |
| 必需 | [UNOFFICIAL] TaCZ Refabricated | **`1.2.0+fabric.1.21.11.R<n>`，其中 n >= 2**（Minecraft、TaCZ 核心版本和 Fabric release family 严格匹配；运行时按 friendly string 验证） |
| 必需 | Fabric Language Kotlin | `>=1.13.13`（无上界；FLK 1.14.x 自身要求 Fabric Loader `>=0.19.5`） |
| 必需 | YetAnotherConfigLib (YACL) | `>=3.8.2+1.21.11-fabric`（不再精确钉死版本） |
| 必需 | Java | `>=21` |
| 可选兼容 | Sound Physics Remastered | `>=1.5.1 <1.6.0`；1.21.11 Fabric 已核实对应 `fabric-1.21.11-1.5.1` |
| 可选兼容 | First Aid New | `>=1.2.5 <1.3.0`；1.21.11 Fabric 已核实对应 `firstaid-1.2.5+fabric1.21.11-legacy.jar` |
| 可选兼容 | Pillager’s Gun (Unofficial Port) | `>=3.2.2 <3.3.0`；1.21.11 Fabric 已核实对应 `pillagers_gun-3.2.2 fabric 1.21.11.jar` |

### 可选兼容版本说明（已按 1.21.11 真实发布线核实）

- **Sound Physics Remastered**：1.21.11 Fabric 对应 **`1.5.1`**，不是 1.21.1 / 26.x 的别的发布线；
- **First Aid New**：1.21.11 Fabric 要看 **legacy** 线，即 **`firstaid-1.2.5+fabric1.21.11-legacy.jar`**；
- **Pillager’s Gun (Unofficial Port)**：1.21.11 Fabric 对应 **`3.2.2`**；`3.3.x` 是后续 26.x/更高线，**不属于本分支的 1.21.11 目标版本**。

这些范围已与 `fabric.mod.json` 的 `suggests` / `breaks` 同步。

---

## 构建

```bash
# 需要 JDK 21
python3 scripts/download_dependencies.py --check-only
python3 scripts/check_release_consistency.py
./gradlew build
# 产物：build/libs/tacztweaks-2.14.2+fabric.1.21.11.Beta-1-hotfix5.jar
# 示例包：build/distributions/tacz-tweaks-example-pack-2.14.2+fabric.1.21.11.Beta-1-hotfix5.zip
```

本分支的发布产物是 Loom **remapJar**（混淆环境），不是 26.x 的未 remap jar。

可用的发布前门禁：

```bash
python3 scripts/check_mod_icon.py
python3 scripts/audit_port.py --strict \
  --tacz-jar libs/TACZ-Refabricated-1.21.11-1.2.0+fabric.1.21.11.R2.jar \
  --minecraft-named-jar <1.21.11 named jar> \
  --minecraft-intermediary-jar <1.21.11 intermediary jar> \
  --refmap build/resources/main/tacztweaks.refmap.json
python3 scripts/check_server_log.py <dedicated-server-latest.log>
```

> `libs/` 下的 `TACZ-Refabricated-1.21.11-1.2.0+fabric.1.21.11.R2.jar`（compileOnly / testRuntimeOnly）
> 与 `yacl-fabric.jar` 需要按 BUILD.md 或 `scripts/download_dependencies.py` 下载。若已先执行 `build`，audit 也会自动尝试发现默认输出位置的 refmap。

图标门禁同时进入静态审计和 Gradle `check` / `build` 生命周期，用于锁定 `fabric.mod.json`
路径、有效 IHDR、512×512 尺寸、批准的 SHA-256 与第三方许可记录。

## 许可

- 代码：GPL-3.0（继承原项目 MUKSC/TaCZTweaks）
- 原作者：MUKSC
- 许可证总览：[`LICENSES.md`](LICENSES.md)
- 原版图标、嵌入组件、本地二进制输入来源/许可：[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)
- 本地二进制依赖来源和校验和：[`RESOURCE_IMPORT_MANIFEST.tsv`](RESOURCE_IMPORT_MANIFEST.tsv)

## 问题反馈

提交前请阅读[支持范围与问题反馈](docs/SUPPORT.md)，搜索 open 和 closed issues，并使用对应表单：

- [Bug 报告](https://github.com/q14433686-arch/TaCZTweaks_Unofficial/issues/new?template=bug_report.yml)
- [内容包 / 兼容性问题](https://github.com/q14433686-arch/TaCZTweaks_Unofficial/issues/new?template=compat_report.yml)

报告必须包含完整版本、完整日志、从新建存档或测试服务器开始的最小复现步骤、出现环境、
相关配置，以及枪包、可选兼容模组和其他第三方内容的准确名称与完整版本。“最新版”、
截图或单行报错不能代替这些资料。


### TaCZ 版本门禁

运行时接受 `1.2.0+fabric.1.21.11.R<n>`，其中 `n >= 2`；支持 R2、hotfix 以及之后的 R3、R10 等同一 release family revision。Minecraft 版本、TaCZ 核心版本和 Fabric release family 仍然严格匹配。版本门禁接受 R2 及之后的同系列 revision；具体未来构建仍需通过对应的 descriptor、客户端和服务器验证。
