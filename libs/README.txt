本目录存放 NeoForge 26.4.1 构建所需的二进制依赖（build.gradle 按文件名关键词匹配）。
完整来源、许可证、用途、是否进入发布 jar 以仓库根目录的 RESOURCE_IMPORT_MANIFEST.tsv 和
LICENSES.md 为准。jar 本身不进入 Git（见 .gitignore 的 libs/*.jar）。

校验/下载：

  python3 scripts/download_dependencies.py --check-only
  python3 scripts/download_dependencies.py

文件名匹配前会忽略 - _ . + 和空格；26.4.1 依赖还必须同时含 26.4.1（规范化后为 2641），
但 YACL 是例外：它沿用上游共享文件名，token 仍为 26.4（见下）。
名字里含 "fabric" 的文件会被故意忽略，防止误用 Fabric 版。

NeoForge 26.4.1 线需要：

1) tacz-1.2.0+neoforge.26.4.1.R1.jar                 （必需）
   来源：https://github.com/q14433686-arch/TaCZ_Renovated/releases/tag/26.4.1的mod文件_1.2.0_R1
   大小 74,274,708 B；SHA-256 c8e211bc32415c4f902dc1ee4f0f421684267bf177b3848b550aeef06cca13b1
   作用：com.tacz.guns.* / me.xjqsh.lrtactical.* API 与全部 TaCZ mixin 目标。
   不进入本项目发布 jar；玩家必须单独安装。
   说明：TaCZ 26.4.1 R1 的 neoforge.mods.toml 声明 Minecraft [26.4.1]、NeoForge
   [26.4.1.5-beta,)，本仓 gradle.properties 与其钉选一致（26.4.1 仅 beta 通道）。

2) yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar  （必需，双端）
   来源：Modrinth version RtfTksv4
   https://cdn.modrinth.com/data/1eAoo2KR/versions/RtfTksv4/yet_another_config_lib_v3-3.9.12%2B26.4-neoforge.jar
   SHA-256 f91e13da1cc8a18f5f65b87e18ef2ced1b0f4345cb458d69375d190623033508
   嵌入的 neoforge.mods.toml 声明 version 3.9.12+26.4-neoforge、Minecraft [26.4,26.5)；
   Modrinth 同一版本同时列入 26.4 与 26.4.1，没有独立的 +26.4.1 文件，因此文件名/关键词
   仍保留 26.4（build.gradle 的 yaclJar 单独按 26.4 匹配，不要误改成 26.4.1）。
   作用：配置持久化/同步基类与 NeoForge 模组列表配置屏；服务端也必须安装。

3) sound-physics-remastered-neoforge-1.5.5+26.4.1.jar  （当前编译必需，运行可选）
   来源：Modrinth version XFq40QNM
   https://cdn.modrinth.com/data/qyVF9oeo/versions/XFq40QNM/sound-physics-remastered-neoforge-1.5.5%2B26.4.1.jar
   SHA-256 e91b14fca08cf4920aaa6b6bde1ad770e81b12ab5eaa1c4c8d3d67b5a5e101bc
   嵌入的 neoforge.mods.toml 声明 version 1.5.5+26.4.1、NeoForge [26.4.0.34-beta,)、
   Minecraft [26.4,26.5)。
   作用：可选 Sound Physics mixin 目标验证；运行时由 ModList/mixin plugin 门控。

4) commons-math3-3.6.1.jar                             （编译必需）
   SHA-256 1e56d7b058d28b65abd256b8458e3885b674c1d588fa43cd7d1cbb9c7ef2b308
   TaCZ jar 内已内嵌，本项目仅在编译期需要其类型。

可选核对件（反射 + 字符串目标，构建不强制）：

5) firstaid *+neoforge26.4.1*（如存在）
   26.4.1 发行物尚未核实。元数据仍声明 >=1.3.0、<1.4.0；拿到 26.4.1 jar 后需重新核验
   1.3.x shader override。

6) pillagers_gun *neoforge 26.4.1*（如存在）
   26.4.1 发行物尚未核实；元数据仍限制 >=3.3.5、<3.4.0。

上面 1)-4) 的 SHA-256 已在维护者机器上用实际下载文件复算并写入 manifest；可选件 5)/6)
保持 pending，拿到实件后必须回填。