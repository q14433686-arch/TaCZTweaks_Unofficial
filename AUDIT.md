# “不能做”与完整性审计（2026-08-18；2026-09-22 补 26.3 结果）

> ⚠️ **本文主体是 2026-08-18 在 Minecraft 26.2 上做的审计，原样保留。**
> 当前分支是 26.3。26.3 的审计结果见下方「26.3 审计结果」一节；
> 与主体冲突时以该节为准。完整移植状态见
> [`docs/PORT_26_3_STATUS.md`](docs/PORT_26_3_STATUS.md)。

## 26.3 审计结果（2026-09-22）

审计基线改为 `TACZ-Refabricated-26.3-1.2.0+fabric.26.3.R1-hotfix2.jar`（tag `26.3_R1`）
与 Minecraft **26.3** 未混淆 jar。

在 CI 上执行（沙箱不可达 Maven/Mojang，本地跑不了 Gradle，故 Minecraft jar 由
Loom 在 Actions 里准备，再经 `build.gradle.kts` 的 `auditAgainstMinecraft` 任务喂给审计脚本）：

```
> Task :auditAgainstMinecraft
AUDIT(minecraft): using minecraft-merged-a1f5b1e0f5-26.3.jar
AUDIT: 0 error(s), 1 warning(s)
AUDIT(minecraft): OK
```

- **0 error** —— 全部 75 个 mixin（36 common + 39 client）的目标类/方法/descriptor 在 26.3 上都能解析，
  含此前标为最高风险的 `AvatarRendererMixin` 硬编码 descriptor。
- **1 warning** —— `LivingEntityMixin` 里 `remap=false` 的 6 参 `hurtBlockingItem`
  可选目标缺失。这是**本文下方 2026-09-07 那条修复刻意设计的行为**（可选调用点变体），
  不是回归；`scripts/test_audit_optional_targets.py` 专门锁住这个不变量。

> 📌 `audit.yml` 里那一步名为「0 error / 0 warning required」，但 `audit_port.py`
> 只在 error 非空时返回 1，**warning 不影响退出码**。步骤名与真实门禁不符，待修。

> ⚠️ **静态通过 ≠ 行为正确**：审计只核对符号存在性，不核对语义。
> `@Local(ordinal = N)` 绑的是不是原来那个局部变量、`@ModifyArgs` 命中的是不是原来
> 那次调用，**只能实机验证**，目前仍未做。

---


## 审计基线

- 原版：`MUKSC/TaCZTweaks` tag `v2.14.2`（commit `74ba2412`）；
- 当前目标：`TACZ-Refabricated-26.2-1.1.8+fabric.26.2.R2.jar` 及
  `q14433686-arch/TaCZ_Refabricated_Unofficial` 的 `26.2(main)` 源码；
- Minecraft 26.2 未混淆类文件（逐项读取 class 方法、字段和调用点）；
- 2026-08-18 的 Fabric 26.2 模组发行情况；
- 本仓库所有配置 getter、mixin JSON、Java/Kotlin 源码和三份语言文件。

可复查命令：

```bash
python3 scripts/audit_port.py --strict \
  --minecraft-jar /path/to/minecraft-merged-26.2.jar \
  --upstream-root /path/to/MUKSC-TaCZTweaks-v2.14.2
```

## 总结

用户的判断基本正确：旧文档把“原注入点/原 Forge 类型不存在”误写成了“功能不能做”。
`Identifier` 不适合承载每次播放的可变状态、`ProtectionEnchantment` 被删除、Forge 事件不存在，都只意味着需要换挂点。26.2 的 `Identifier` 实际是普通 final class，并非 record。

本轮也没有直接照收此前两个未验证 PR：逐条对字节码后发现其中存在会静默失效或逻辑不完整的实现，
例如 `AvatarRenderer` 字段 owner 写错且 `require=0`、完成后的 `SoundBuffer` 字节数未同步、弹射物保护只取
护甲最高等级、Sound Physics 上下文在异步播放前已经清除、airspace 缺 reflectivity 永远无法选中。
这些均按 26.2 实际调用链重写。

## 版本门禁修复（2026-08-22）

TaCZ R2-hotfix 将版本后缀放在 SemVer 的 build metadata 中，因此 Fabric 的依赖谓词会把它
视为与 R2 相同的 `1.1.8` 核心版本；但 TaCZ Tweaks 自身此前又比较完整 friendly string，
导致 hotfix 能通过 Fabric 依赖检查，却在 `TaCZTweaks.onInitialize` 主动崩溃。启动门禁现在
现在按当前 Minecraft 发布系列解析 `R<n>` revision，接受 `R2` 及之后的 revision（包括
`R2-hotfix` 等后缀），同时继续拒绝 pre-R2、其他 Minecraft 系列和其他 TaCZ core 版本。
R2 仍是仓库内编译和静态 descriptor 审计输入；放宽的是版本门禁，不等于已经对每个未来
R<n> 构建完成游戏内矩阵实测，版本单测覆盖了解析边界。

## 盾牌 Mixin 参数数量崩溃排查与修复（2026-09-07）

**症状**：玩家持盾格挡（如苦力怕爆炸）时游戏立即崩溃，MixinExtras 抛出
`IncorrectArgumentCountException`（内部 `throwIncorrectArgumentCount`），
信息形如 “Expected 7 but got 6”——“传入代码的数据量不正确”。

**异常机制（MixinExtras 0.5.4 源码核实）**：`@WrapOperation` 会在 mixin 类里生成
`mixinextras$bridge$<op>`，先执行
`WrapOperationRuntime.checkArgumentCount(args, argTypes.length, "[types]")`：
`argTypes` 是 **INVOKE 点实参（含接收者）**，应用 mixin 时固化；`args.length` 是 handler
里 `original.call(...)` 的实参个数。两者不等即抛异常——所以 handler 必须按
**自己所包的那个调用点**的实参个数调用 `original`。

**根因（1.21.11-neoforge 分支）**：该分支为兼容 1.21.11 专服 jar 的
`hurtBlockingItem(Level, ItemStack, LivingEntity, InteractionHand, float, int)`
（多一个 `int` 形参）形态，加了一个 6 参数调用点的 `@WrapOperation`
（`require = 0`）。但其 handler `tacztweaks$applyItemBlocking$customDurabilityServer`
把 6 参数调用点的 `Operation` 交给共享 helper `tacztweaks$customDurability`，
helper 里却是 `original.call(attacks, level, stack, entity, hand, blockedDamage)`
——**6 个值**，而该调用点生成的 bridge 期望 **7 个值**（接收者 + 6 参）。
首次盾牌格挡（苦力怕爆炸正是常见触发）即
`Expected 7 but got 6` 崩溃。`require = 0` 只保证应用期不失败，管不到运行期实参个数。

**全版本核对（六条发行线）**：

| 发行线 | 形态 | 结论 |
|---|---|---|
| 1.21.11-neoforge | 5 参 + 6 参双 wrap，`require = 0`，但 6 参 handler 委托共享 helper 以 6 值调用 7 值 `Operation` | **运行时崩溃（本次报告的 Bug）**，需在该分支修复 |
| 26.2-neoforge / 26.1.2-neoforge | 双 wrap，`require = 0`，两个 handler 各自内联、实参个数正确（4 / 7 与 4 / 6） | 正确 |
| 26.2（本分支）/ 26.1.2 / 1.21.11（Fabric） | 仅 5 参 `hurtBlockingItem` 单 wrap，默认 `require` | 对已核实的原版调用点算术正确；但调用点一旦漂移（NeoForge 26.2.x 已把调用点改成 6 参形态，见 `neoforged/NeoForge` 26.2.x 的 `BlocksAttacks`/`LivingEntity` patch；1.21.11 专服 jar 亦有多参形态）即整体硬失败 |

**本分支修复（26.2 main，Fabric）**：

- `LivingEntityMixin` 同时包住两种已知调用点：原版 5 参
  `hurtBlockingItem(...;F)V` 与多参形态 `hurtBlockingItem(...;FI)V`
  （`fixedDamage < 0` 表示不覆盖，沿用组件自带 `itemDamage` 曲线；自定义耐久
  通过该形参交还补丁后的组件体，破坏回调保持原位执行）；
- 两个 durability wrap 均 `require = 0`，且**每个 handler 只按自己调用点的实参个数**
  调用 `original.call`（6 值对 5 参点、7 值对 6 参点）；
- 6 参目标 `remap = false`：26.2 未混淆、该形参又不存在于原版编译 classpath，
  不进入 refmap 校验，运行时按原样匹配；
- 新增 `shieldDurabilityApplied` 标志与一次性告警：若盾牌规则已解析但没有任何
  durability wrap 命中（未来出现第三种形态），功能降级但游戏不崩，日志提示上报
  精确的 Minecraft/Fabric/TaCZ Tweaks 版本；
- `scripts/audit_port.py` 同步：`remap = false` 的可选目标在 strict 模式下由错误降级
  为警告（与 Mixin 自身语义一致：remap=false 目标本就可能不存在），
  并在 `audit_injection_references` 中跳过这类引用；发布文案检查改为
  “`minecraft_version` 只允许以 BRANCHES.md 已登记发行线身份出现”。

**证据来源**：`neoforged/NeoForge` 分支 `26.2.x` 的
`patches/net/minecraft/world/item/component/BlocksAttacks.java.patch`
（原版 5 参方法体 + 新增 6 参 overload）与
`patches/net/minecraft/world/entity/LivingEntity.java.patch`
（`applyItemBlocking` 内 `resolveBlockedDamage(source, damage, angle)` →
`hurtBlockingItem(this.level(), blockingWith, this, this.getUsedItemHand(), damageBlocked, ev.shieldDamage())`）；
`MinecraftForge/MinecraftForge` 分支 `26.2` 同方法上下文；
Vivecraft `Multiloader-26.2` 的 `@ModifyArg` 目标
（`resolveBlockedDamage(Lnet/minecraft/world/damagesource/DamageSource;FD)F`）。

**验证状态**：静态核实（26.2 原版调用点、descriptor、实参个数、AP/audit 行为）完成，
`python3 scripts/audit_port.py --strict` 0 错误 0 警告（本环境无 Minecraft jar，
`--minecraft-jar` 路径由 `python3 scripts/test_audit_optional_targets.py` 的模拟
classpath 检查覆盖）；**`./gradlew clean build` 与游戏内盾牌矩阵实测未做**
（本环境无 Java/网络），发布前必须补齐。
1.21.11-neoforge 分支的 6 参 handler 需在对应分支单独修复（同一修复模式）。

## 逐项结论

| 项目 | 旧结论 | 查证结果 | 本轮处理 |
|---|---|---|---|
| Stereo→mono | 误称 Identifier 为 record，进而断言不能做 | 不应把每次播放状态写入共享资源标识 | 请求级 mono 标记 + mono/stereo 独立缓存 + `SoundBuffer` 构造前 downmix；补回资源重载清理 |
| Bullet Protection | 类被删除 | JSON 附魔仍从 `EnchantmentHelper` 汇总 `damage_protection` | 按每件护甲累计 `2 × level`，并保持 `bypasses_invulnerability=false` 条件 |
| Crawl visual | PlayerRenderer 消失 | 26.2 对应 `AvatarRenderer.setupRotations` | 使用准确 descriptor、字段 owner 和 `AvatarRenderState.swimAmount`，不再 `require=0` |
| melee | Forge/FakePlayer/Share 难迁 | 枪械 `doMelee` 仍在，LRTactical 已内置稳定 `performAttack` | 两条近战链均接入方块规则和 Fabric 破坏事件 |
| shield | 无 ShieldBlockEvent | 26.2 统一改为 `BlocksAttacks` data component | 剩余伤害走 `resolveBlockedDamage`；耐久/禁用走 `hurtBlockingItem`，同时覆盖 5 参原版形态与 6 参（`…;FI)V`）形态（均 `require = 0`，按各自调用点实参个数调用 `original`，未命中形态时一次性告警） |
| predicates | “26.2 已删除” | 移到 `net.minecraft.advancements.predicates.*` | 恢复 Target/BlockTarget/EntityTarget predicate |
| tier | 无 Forge TierSortingRegistry | `ToolMaterial.incorrectBlocksForDrops` 是原版替代语义 | 恢复 wood/stone/copper/iron/diamond/gold/netherite codec 和规则 |
| burst/pellet | 合成 lambda 不稳定 | R2 提供 `runShootCycle` / `spawnProjectiles` | 恢复实体字段和选择器 |
| airspace | “SPR Forge 独占” | SPR 1.5.1+26.2 有 Fabric 发行版 | 可选 mixin，使用 SPR 实际 ray count/bounce count、occlusion、reflectivity |
| First Aid | “无 Fabric 26.2” | First Aid New 1.3.0 已发布 Fabric 26.2 | 记录 TaCZ 命中点；只在查询 `IS_PROJECTILE` 时扩展 bullets 标签 |
| Pillager’s Gun | “无 Fabric 26.2” | 非官方 3.3.5 已发布 Fabric 26.2 | 在 TaCZ 选最近目标前过滤友方袭击者并尊重 friendlyFire |
| 3P render fix | 需移植 | R2 已原生修复 | 不重复 patch，删除无效开关 |
| LSO / VS / MTS | 暂不能做 | 当前确无 Fabric 26.2 目标 | 删除无效 GUI/同步字段，保留生态结论 |

## 生态查证

- Sound Physics Remastered：
  <https://www.curseforge.com/minecraft/mc-mods/sound-physics-remastered/files/all>，
  `1.5.1+26.2` Fabric，2026-06-18；源码 `henkelmax/sound-physics-remastered` 当前
  `minecraft_version=26.2`。
- First Aid New：<https://modrinth.com/project/yNbhkSj2> /
  <https://www.curseforge.com/minecraft/mc-mods/first-aid-new>；源码
  `maoruiQa/FIrst-Aid-New/fabric26.2` 的 `EventHandler.recordProjectileHit` 与
  `handleCustomPlayerDamage` 已核对。1.3.1 实测另发现 pain/morphine fragment shader 导入未使用的
  `minecraft:dynamictransforms.glsl`，但 post chain 未提供该 uniform block，受伤时资源重载失败；
  本兼容层按同路径覆盖两个 shader，只删除该无用 import，保留痛感与吗啡画面效果。
- Pillager’s Gun (Unofficial Port)：<https://modrinth.com/project/OU2Rfx0G> /
  <https://www.curseforge.com/minecraft/mc-mods/pillagers-gun-unofficial-port/files/all>，
  `3.3.5 26.2 Fabric`，2026-06-25。
- Valkyrien Skies：<https://www.curseforge.com/minecraft/mc-mods/valkyrien-skies/files/all>，
  最新公开 Fabric 文件仍为 1.20.1。
- Legendary Survival Overhaul 非官方新版：
  <https://www.curseforge.com/minecraft/mc-mods/legendary-survival-overhaul-unofficial-port>，
  NeoForge；26.2 标注 planned/experimental。

## 代码审计额外修复

### Mixin / 运行时

- `mixinextras_version=0.4.1` 低于 mixin JSON 声明的 `0.5.0`：升级到目标端日志实际使用的 0.5.4；
- `BlockRayTraceMixin` 的静态上下文会被集成服务器的客户端线程互相覆盖：改为 ThreadLocal，并在 RETURN 清理；
- `sprintWhileReloading` 仍会被 TaCZ 的 `LocalPlayerMixin#swapSprintStatus` 取消：在同一 sprint setter 外层建立
  ThreadLocal scope，只屏蔽该来源的 `cancelReload`；
- 匍匐俯仰限制不再只依赖鼠标事件：鼠标 TAIL 保证即时限制，客户端 END tick 覆盖手柄/外部输入和
  “进入匍匐但没有移动鼠标”的情况；进入控制状态与实际 clamp 都有节流日志可验证；
- 所有本轮已确认的 hook 都设为 required，不用 `require=0` 隐藏失效；
- modifier 的 common cache/gameplay hook 与 `@Environment(CLIENT)` property-diagram hook 已拆成
  独立 mixin；审计脚本解析目标 class 的环境注解，禁止 common mixin 指向专服会剥离的方法。

### 数据驱动行为

- 方块子弹/近战破坏统一经过 `Level.mayInteract` 和 Fabric BEFORE/CANCELED/AFTER，并只在实际销毁后替换方块；
- 破坏裂纹原用 wall clock，且 stage 0 不清除、空 level map 泄漏：改回存在的 `getGameTime()`、完整清理；
- 粒子原来发到所有维度，`local` 坐标直接退化为原点：存产生维度并按子弹 forward/left/up 变换；
- 实体命中没有更新粒子基点、无方块命中的 whizz 终点为 `Vec3.ZERO`：每 tick 跟踪真实终点/命中点；
- 非法粒子字符串继续保持“记录并跳过”，不再允许视觉数据导致 ticking entity 崩服。

### 网络 / 边界

- 配置 payload 可声明任意/负长度，且复用 payload 时 `writeBytes(buf)` 会消耗 reader index：限制 1 MiB、
  使用绝对索引复制、失败回滚并释放 ByteBuf；同时恢复客户端 `syncedWithServer=true`，并用同步到
  `LocalPlayer` 的 26.2 PermissionSet 判断 OP（旧实现强转 ServerPlayer，导致所有客户端都无权保存）；
- 倾斜 C2S 只作为 40 tick 的输入租约：调度到 server thread，且服务端每次用于扩散前重新验证
  alive/removed、主手持枪和 `GunData.canSlide()`；客户端不能永久写入 gameplay 状态；
- 枪声 C2S 要求 alive + 主手持枪，namespace 只能是 TaCZ/TaCZTweaks/当前枪包；同时增加
  服务端开关、finite/range 检查、16 次/秒限流、96 格上限、double 平方和维度过滤；
- 卸弹栈拆分循环改为明确的 `while remaining > 0`，缺 ammo index 时不再先删除弹药；
- `Inventory.hasInfiniteAmmo` 的 `0..containerSize` 越界改为 `0 until containerSize`。

## 第二轮：隐藏删减 / 空实现审计

在实机暴露“视觉微调其实仅为第三人称”后，审计范围从配置可见项扩大到源码级差分：

- 对比原版 173 个 Java/Kotlin 文件与本端全部同路径文件；
- 扫描 TODO/FIXME/no-op/固定返回值/空方法/注释代码；
- 对照原版 95 个与本端 mixin 清单，并检查每个 `@At` 是否真实存在于目标方法字节码；
- 新增 `scripts/upstream_omissions.json`：57 个同路径缺失文件必须逐项有替代实现或外部阻塞理由，
  出现新的无解释缺失或过期规则时 `--upstream-root` 审计直接失败。

本轮找到并恢复的真实隐藏删减：

1. `alwaysFilterByHand` 原只强制返回 true，却没有像原版一样隐藏失效的“按手持筛选”复选框；
2. `reloadWhileShooting` 漏了空仓/战术换弹动画的弹匣+膛内联合判定；
3. 全局平衡值已影响实战和 tooltip，但改装台 `getPropertyDiagramsData/buildNormal/buildAim` 基线注入被整组跳过，
   导致图表把全局规则误显示成配件差值；现恢复 damage/headshot/armor/speed/ADS/RPM/recoil/inaccuracy 图表路径；
4. `data/old` 与旧 `bullet_interactions` codec fallback 被整块删除；现用 `Codec.either` 读取新旧格式，写出仍统一为新格式；
5. 倾斜键原版在 sprint 起始判断处阻止奔跑，本端只在 tick 尾强制停跑；现也在真实 sprint setter 前处理，避免每 tick 反复启停。

剩余同路径缺失项目前全部进入机器可检查的解释清单，不再接受“文件名不同所以大概移植了”的口头结论。

## 从 TaCZ Refabricated 26.2 当前仓库吸收的维护规则

2026-08-18 再次对照目标仓库 `26.2(main)` 的 `AGENTS.md`、
`STATE_LIFECYCLE_AUDIT.md`、版本一致性脚本及当前 Fabric API 用法后，补入以下门禁：

- **注释只作为线索**：能力结论必须由调用链、class descriptor 或实际发行物支撑；
- **编译通过不代表 mixin 安全**：审计脚本同时检查目标方法和 `@At` 方法/字段 descriptor；
- **静态状态必须有生命周期出口**：服务器停止时清理 ServerLevel/粒子/限流状态，客户端断线时
  清理 mono 与 Sound Physics 待处理队列；
- **优先当前 26.2 API**：实体标签使用 `BuiltInRegistries.*.wrapAsHolder`，数据 reload 使用
  `ResourceLoader` v1，不保留仅仅“还能编译”的 deprecated 接口；
- **版本号与文档同改**：`audit_port.py` 会要求 `gradle.properties`、README、BUILD 的发布标识唯一一致；
- **未实测不写成实测完成**：PR 在真实构建和游戏矩阵完成前保持 Draft。

## 仍需运行时矩阵

静态/字节码审计不能替代真实 Minecraft 客户端。发布前应至少验证：

1. 纯必需依赖启动客户端和专服；
2. SPR、First Aid、Pillager’s Gun 分别单装及同时安装；
3. mono 资源重载前后、四件弹射物保护、虚空弹；
4. 枪托/刺刀/LRTactical 近战，领地模组取消方块破坏；
5. 盾牌正面/背面、固定/动态耐久、禁用时长；
6. airspace 数据包、predicate、tier、burst、pellet 示例数据；
7. 多维度粒子和多人 whizz/共享枪声。
