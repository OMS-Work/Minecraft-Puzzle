# Tier B 真实 Forge 1.21.1 mod 回归报告（第六轮）

> **round7 复测（默认参数、阶段 D 默认启用）见 [../round7/tier-b-report.md](../round7/tier-b-report.md)**：同一 18 样本，结果 9 成功/4 失败/5 客户端跳过、18/18 到 `Done (`，与本文一致，无回归。

- 执行范围：方案 §8.3 首批真实 1.21.1 Forge mod 回归；隔离服务端逐模组启动。
- 执行分支：`p5/cleanup-tierb`（基于 `forge-compat-p4-stage-bch` 440e676）。
- 运行目标：`--target server`；每模组独立 game-dir；独立端口 `25650+n`；超时 120s；JDK 21；
  版本 JSON / libraries 来自本机 `.minecraft`（`PUZZLE_VERSION_JSON` / `PUZZLE_META`）。
- 判定口径：`Done (` 表示服务端进入世界；`initialised <modId>` / 注册事件投递表示模组构造成功；
  `clientSideOnly` 跳过不计失败；`mod <id> failed` 记为构造失败并归因到缺失类/异常。
- 大文件 jar 与运行日志均在 `conformance/build/`（git 忽略区），不入库；本报告与 `conformance/matrix-report.json` 的 `tier_b_round6` 块互为对照。

## 1. 方案 §8.3 原始目标可得性（Modrinth 渠道）

| Slug | 1.21.1 最新版 | Modrinth 标签 | 结论 |
|---|---|---|---|
| `jei` |  | forge | 可得（Forge 渠道） |
| `create` | 6.0.10+mc1.21.1 | neoforge | 不可得：no Forge 1.21.1 channel on Modrinth |
| `architectury-api` | 13.0.12+fabric | fabric,neoforge | 不可得：no Forge 1.21.1 channel on Modrinth |
| `curios` | 9.6.1+1.21.1 | neoforge | 不可得：no Forge 1.21.1 channel on Modrinth |
| `jade` | 15.11.1+fabric | fabric,neoforge,quilt | 不可得：no Forge 1.21.1 channel on Modrinth |
| `appleskin` | 3.0.9+mc1.21 | fabric,neoforge | 不可得：no Forge 1.21.1 channel on Modrinth |
| `patchouli` | 1.21.1-93-neoforge | fabric,neoforge,quilt | 不可得：no Forge 1.21.1 channel on Modrinth |
| `farmers-delight` | 1.21.1-1.3.4 | neoforge | 不可得：no Forge 1.21.1 channel on Modrinth |

说明：Create / Curios / Farmer's Delight 在 Modrinth 仅有 neoforge 标签；Architectury / Jade / AppleSkin / Patchouli 为 fabric/neoforge(/quilt)。Forge 构建通常发布在 CurseForge，本轮无 CurseForge API 凭据，未伪造下载记录。按方案 §8.3“不可得者合理替换并记录来源 URL/版本/哈希/许可”，从 Modrinth Forge 1.21.1 渠道选取可下载样本补足队列。

## 2. 实测队列矩阵（18 个）

| # | 模组 (modId) | 版本 | 来源 | 许可 | 侧 | 状态 | 进世界 | 耗时(s) | 归因 / 关键日志 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | Just Enough Items (`jei`) | 19.76.1.484 | https://modrinth.com/mod/jei | MIT | BOTH | 构造失败 | 是 | 40.3 | [Puzzle] mod jei failed in mezz.jei.forge.JustEnoughItems: java.lang.reflect.InvocationTargetException |
| 2 | Dynamic FPS (`dynamic_fps`) | 3.11.4 | https://modrinth.com/mod/dynamic-fps | MIT | CLIENT | 构造/注册成功 | 是 | 42.4 |  |
| 3 | BetterF3 (`betterf3`) | 11.0.3 | https://modrinth.com/mod/betterf3 | MIT | BOTH | 构造/注册成功 | 是 | 42.4 |  |
| 4 | Clumps (`clumps`) | 19.0.0.1 | https://modrinth.com/mod/clumps | MIT | BOTH | 构造失败 | 是 | 50.4 | [Puzzle] mod clumps failed in com.blamejared.clumps.Clumps: java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp |
| 5 | EnchantmentDescriptions (`enchdesc`) | 21.1.11 | https://modrinth.com/mod/enchantment-descriptions | LGPL-2.1-only | BOTH | 构造失败 | 是 | 48.4 | [Puzzle] mod enchdesc failed in net.darkhax.enchdesc.forge.ForgeMod: java.lang.reflect.InvocationTargetException |
| 6 | Searchables (`searchables`) | 1.0.2 | https://modrinth.com/mod/searchables | MIT | BOTH | 构造/注册成功 | 是 | 47.1 |  |
| 7 | ShulkerBoxTooltip (`shulkerboxtooltip`) | 5.1.9+1.21.1-forge | https://modrinth.com/mod/shulkerboxtooltip | MIT | BOTH | 构造/注册成功 | 是 | 50.3 |  |
| 8 | EntityCulling (`entityculling`) | 1.12.3 | https://modrinth.com/mod/entityculling | LicenseRef-tr7zw-Protective-License | BOTH | 客户端专属·服务端跳过 | 是 | 54.4 | [Puzzle] Forge mod entityculling is clientSideOnly -> skipped on server |
| 9 | Cloth Config v14 API (`cloth_config`) | 15.0.166+forge | https://modrinth.com/mod/cloth-config | LGPL-3.0-only | BOTH | 构造/注册成功 | 是 | 50.4 |  |
| 10 | Macro Keybinds (`macrokeybinds`) | 1.3.1 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 42.4 |  |
| 11 | BoxLib (`boxlib`) | 14.4.2 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 42.4 |  |
| 12 | Controlling (`controlling`) | 19.0.7 | 本地仓 `run-test/mods` |  | CLIENT | 客户端专属·服务端跳过 | 是 | 42.3 | [Puzzle] Forge mod controlling is clientSideOnly -> skipped on server |
| 13 | Coordinates Display (`coordinatesdisplay`) | 13.2.0 | 本地仓 `run-test/mods` |  | BOTH | 构造失败 | 是 | 81.5 | [Puzzle] mod coordinatesdisplay failed in dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge: java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen |
| 14 | Day Count (`daycount`) | 1.6.2-Forge-mc1.21 | 本地仓 `run-test/mods` |  | BOTH | 客户端专属·服务端跳过 | 是 | 99.7 | [10:43:18] [Server thread/INFO]: client side mod, ignoring server side |
| 15 | Gui Scale Keys (`guiscalekeys`) | 1.0.0.1 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 48.6 |  |
| 16 | Mouse Tweaks (`mousetweaks`) | 2.26 | 本地仓 `run-test/mods` |  | BOTH | 客户端专属·服务端跳过 | 是 | 53.3 | [Puzzle] Forge mod mousetweaks is clientSideOnly -> skipped on server |
| 17 | No Chat Reports (`nochatreports`) | 1.21.1-v2.9.1 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 46.3 | [10:45:36] [mixin/INFO] Renaming synthetic method lambda$onWriteJsonWithCodec$1(Ljava/lang/Object;Ljava/lang/String;)Lio/netty/handler/codec/EncoderException; to md63e5ee$lambda$onWriteJsonWithCodec$1$0 in mixins/common/nochatreports.mixins |
| 18 | Tag Tooltips (`tagtooltips`) | 1.2.0 | 本地仓 `run-test/mods` |  | CLIENT | 客户端专属·服务端跳过 | 是 | 46.6 | [Puzzle] Forge mod tagtooltips is clientSideOnly -> skipped on server |

## 3. 逐模组明细

### 1. Just Enough Items (`jei`) — 构造失败

- 版本：`19.76.1.484`；来源：https://cdn.modrinth.com/data/u6dRKJwZ/versions/K0i4bPez/jei-1.21.1-forge-19.76.1.484.jar；项目：https://modrinth.com/mod/jei
- 许可：MIT；SHA-256：`f6b48751a774c5a7ac03522caab9181502704abb741d2a087cf9ed9b6d4237c7`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：40.3s
- 错误/异常关键行：
  - `[Puzzle] mod jei failed in mezz.jei.forge.JustEnoughItems: java.lang.reflect.InvocationTargetException`
  - `java.lang.reflect.InvocationTargetException`
  - `Caused by: java.lang.NoClassDefFoundError: net/mezzdev/config/api/Configs`
  - `Caused by: java.lang.ClassNotFoundException: net.mezzdev.config.api.Configs`
- 日志：`conformance\build\tier-b-run\jei\server.log`

### 2. Dynamic FPS (`dynamic_fps`) — 构造/注册成功

- 版本：`3.11.4`；来源：https://cdn.modrinth.com/data/LQ3K71Q1/versions/ImqRkFSf/dynamic-fps-3.11.4%2Bminecraft-1.21.0-forge.jar；项目：https://modrinth.com/mod/dynamic-fps
- 许可：MIT；SHA-256：`ab83d617faab2f7231a00634522c0c452b331206f4f76a9318c5e2578d0e671c`
- 侧目标：CLIENT；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：42.4s
- 日志：`conformance\build\tier-b-run\dynamic-fps\server.log`

### 3. BetterF3 (`betterf3`) — 构造/注册成功

- 版本：`11.0.3`；来源：https://cdn.modrinth.com/data/8shC1gFX/versions/VdCTYQJE/BetterF3-11.0.3-Forge-1.21.1.jar；项目：https://modrinth.com/mod/betterf3
- 许可：MIT；SHA-256：`0cbfbb44f6aff15d6202aee65c4dd81441fa128492cabf04707591076c7e7437`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：42.4s
- 日志：`conformance\build\tier-b-run\betterf3\server.log`

### 4. Clumps (`clumps`) — 构造失败

- 版本：`19.0.0.1`；来源：https://cdn.modrinth.com/data/Wnxd13zP/versions/aeoQuGBI/Clumps-forge-1.21.1-19.0.0.1.jar；项目：https://modrinth.com/mod/clumps
- 许可：MIT；SHA-256：`e1de425ddd6f2b5c195c37a008d9fbc2c00c32fe1e214d76c63ab35446d13c19`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：50.4s
- 错误/异常关键行：
  - `[Puzzle] mixin failed on com.blamejared.clumps.mixin.ExperienceOrbAccess, loading untransformed: org.spongepowered.asm.mixin.transformer.throwables.IllegalClassLoadError: Illegal classload request for com.blamejared.clumps.mixin.ExperienceOrbAccess. Mixin is d`
  - `[Puzzle] mod clumps failed in com.blamejared.clumps.Clumps: java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `Caused by: java.lang.ClassNotFoundException: net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`
- 日志：`conformance\build\tier-b-run\clumps\server.log`

### 5. EnchantmentDescriptions (`enchdesc`) — 构造失败

- 版本：`21.1.11`；来源：https://cdn.modrinth.com/data/UVtY3ZAC/versions/J8R9lskv/enchdesc-forge-1.21.1-21.1.11.jar；项目：https://modrinth.com/mod/enchantment-descriptions
- 许可：LGPL-2.1-only；SHA-256：`0e6f354a790b548ca93092ead68ae4eb8abb983c6720b9b61acd344799fe25ff`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：48.4s
- 错误/异常关键行：
  - `[Puzzle] mod enchdesc failed in net.darkhax.enchdesc.forge.ForgeMod: java.lang.reflect.InvocationTargetException`
  - `java.lang.reflect.InvocationTargetException`
  - `Caused by: java.lang.NoClassDefFoundError: net/darkhax/bookshelf/common/api/service/Services`
  - `Caused by: java.lang.ClassNotFoundException: net.darkhax.bookshelf.common.api.service.Services`
- 日志：`conformance\build\tier-b-run\enchantment-descriptions\server.log`

### 6. Searchables (`searchables`) — 构造/注册成功

- 版本：`1.0.2`；来源：https://cdn.modrinth.com/data/fuuu3xnx/versions/lfKshk9l/Searchables-forge-1.21.1-1.0.2.jar；项目：https://modrinth.com/mod/searchables
- 许可：MIT；SHA-256：`b784112fc913ad7057c2114e7399db9c1278f8db721398ca3895ee17aff95a22`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：47.1s
- 日志：`conformance\build\tier-b-run\searchables\server.log`

### 7. ShulkerBoxTooltip (`shulkerboxtooltip`) — 构造/注册成功

- 版本：`5.1.9+1.21.1-forge`；来源：https://cdn.modrinth.com/data/2M01OLQq/versions/3dlXcI0n/shulkerboxtooltip-forge-5.1.9%2B1.21.1.jar；项目：https://modrinth.com/mod/shulkerboxtooltip
- 许可：MIT；SHA-256：`10b40a6e8b2866079a12849a1a237af43fe0ec90ddb328e606b4c318b9d91a1f`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：50.3s
- 日志：`conformance\build\tier-b-run\shulkerboxtooltip\server.log`

### 8. EntityCulling (`entityculling`) — 客户端专属·服务端跳过

- 版本：`1.12.3`；来源：https://cdn.modrinth.com/data/NNAgCjsB/versions/JUfHV6S2/entityculling-forge-1.12.3-mc1.21.1.jar；项目：https://modrinth.com/mod/entityculling
- 许可：LicenseRef-tr7zw-Protective-License；SHA-256：`13dcf9ecaaf4d3d419f3f3be5b1421138e9e33ae15e72bbd0b9a841839c8997e`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：54.4s
- 跳过关键行：
  - `[Puzzle] Forge mod entityculling is clientSideOnly -> skipped on server`
  - `[Puzzle] Forge mod transition is clientSideOnly -> skipped on server`
  - `[Puzzle] Forge mod trender is clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run\entityculling\server.log`

### 9. Cloth Config v14 API (`cloth_config`) — 构造/注册成功

- 版本：`15.0.166+forge`；来源：https://cdn.modrinth.com/data/9s6osm5g/versions/kqcGv3Y5/cloth-config-15.0.166-forge.jar；项目：https://modrinth.com/mod/cloth-config
- 许可：LGPL-3.0-only；SHA-256：`b356891c1d5c72c66ca5558d4fd4efa386ba565f5b4cad1acfd1e2052e0bfd46`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：50.4s
- 日志：`conformance\build\tier-b-run\cloth-config\server.log`

### 10. Macro Keybinds (`macrokeybinds`) — 构造/注册成功

- 版本：`1.3.1`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：42.4s
- 日志：`conformance\build\tier-b-run\1.21.1-macrokeybinds-1.3.1\server.log`

### 11. BoxLib (`boxlib`) — 构造/注册成功

- 版本：`14.4.2`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：42.4s
- 日志：`conformance\build\tier-b-run\Boxlib-forge-14.4.2\server.log`

### 12. Controlling (`controlling`) — 客户端专属·服务端跳过

- 版本：`19.0.7`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：CLIENT；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：42.3s
- 跳过关键行：
  - `[Puzzle] Forge mod controlling is clientSideOnly -> skipped on server`
  - `[Puzzle]   warning: clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run\Controlling-forge-1.21.1-19.0.7\server.log`

### 13. Coordinates Display (`coordinatesdisplay`) — 构造失败

- 版本：`13.2.0`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：81.5s
- 错误/异常关键行：
  - `[Puzzle] mod coordinatesdisplay failed in dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge: java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`
  - `java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`
  - `Caused by: java.lang.ClassNotFoundException: dev.boxadactle.boxlib.gui.config.BOptionScreen`
- 日志：`conformance\build\tier-b-run\CoordinatesDisplay-forge-13.2.0\server.log`

### 14. Day Count (`daycount`) — 客户端专属·服务端跳过

- 版本：`1.6.2-Forge-mc1.21`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：99.7s
- 跳过关键行：
  - `[10:43:18] [Server thread/INFO]: client side mod, ignoring server side`
- 日志：`conformance\build\tier-b-run\DayCount-1.6.2-Forge-mc1.21\server.log`

### 15. Gui Scale Keys (`guiscalekeys`) — 构造/注册成功

- 版本：`1.0.0.1`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：48.6s
- 日志：`conformance\build\tier-b-run\guiscalekeys-forge-1.21.1-1.0.0.1\server.log`

### 16. Mouse Tweaks (`mousetweaks`) — 客户端专属·服务端跳过

- 版本：`2.26`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：53.3s
- 跳过关键行：
  - `[Puzzle] Forge mod mousetweaks is clientSideOnly -> skipped on server`
  - `[Puzzle]   warning: clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run\MouseTweaks-forge-mc1.21-2.26\server.log`

### 17. No Chat Reports (`nochatreports`) — 构造/注册成功

- 版本：`1.21.1-v2.9.1`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：46.3s
- 错误/异常关键行：
  - `[10:45:36] [mixin/INFO] Renaming synthetic method lambda$onWriteJsonWithCodec$1(Ljava/lang/Object;Ljava/lang/String;)Lio/netty/handler/codec/EncoderException; to md63e5ee$lambda$onWriteJsonWithCodec$1$0 in mixins/common/nochatreports.mixins.json:common.MixinFr`
- 日志：`conformance\build\tier-b-run\NoChatReports-FORGE-1.21.1-v2.9.1\server.log`

### 18. Tag Tooltips (`tagtooltips`) — 客户端专属·服务端跳过

- 版本：`1.2.0`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：CLIENT；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：46.6s
- 跳过关键行：
  - `[Puzzle] Forge mod tagtooltips is clientSideOnly -> skipped on server`
  - `[Puzzle]   warning: clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run\tagtooltips-forge-1.21.1-1.2.0\server.log`

## 4. 失败归因分组

### 4.1 缺第三方 API / 依赖库（JarInJar 未随样本提供）
- **jei**：缺 MezzConfig API（`net.mezzdev.config.api.Configs`，JarInJar 未随包提供）
  - `Caused by: java.lang.NoClassDefFoundError: net/mezzdev/config/api/Configs`
  - `Caused by: java.lang.ClassNotFoundException: net.mezzdev.config.api.Configs`
- **enchdesc**：缺 Bookshelf 库（`net.darkhax.bookshelf.common.api.service.Services`，JarInJar 未随包提供）
  - `Caused by: java.lang.NoClassDefFoundError: net/darkhax/bookshelf/common/api/service/Services`
  - `Caused by: java.lang.ClassNotFoundException: net.darkhax.bookshelf.common.api.service.Services`
- **coordinatesdisplay**：缺 BoxLib GUI 类（`dev.boxadactle.boxlib.gui.config.BOptionScreen`，单模组隔离运行时依赖组合不完整）
  - `[Puzzle] mod coordinatesdisplay failed in dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge: java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`
  - `java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`
  - `Caused by: java.lang.ClassNotFoundException: dev.boxadactle.boxlib.gui.config.BOptionScreen`

### 4.2 缺 Forge 事件类（shim 未覆盖的事件总线载荷）
- **clumps**：缺 Forge 事件载荷 `net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`
  - `[Puzzle] mod clumps failed in com.blamejared.clumps.Clumps: java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `Caused by: java.lang.ClassNotFoundException: net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`

### 4.3 客户端专属，服务端按侧跳过（非失败）
- **entityculling**：[Puzzle] Forge mod entityculling is clientSideOnly -> skipped on server
- **controlling**：[Puzzle] Forge mod controlling is clientSideOnly -> skipped on server
- **daycount**：[10:43:18] [Server thread/INFO]: client side mod, ignoring server side
- **mousetweaks**：[Puzzle] Forge mod mousetweaks is clientSideOnly -> skipped on server
- **tagtooltips**：[Puzzle] Forge mod tagtooltips is clientSideOnly -> skipped on server

## 5. 与方案目标对比

- 队列规模：18（Modrinth 下载 9，本地仓样本 9）。
- 构造/注册成功：9；构造失败：4；客户端专属跳过：5；服务端进入世界（`Done (`）：18。
- 方案 §8.3 口径“至少 6/8 可启动并进世界”：原始 8 个目标中 7 个在 Modrinth 无 Forge 1.21.1 渠道，该口径本轮无法在原样本上直接度量；可下载样本中 JEI 因缺 MezzConfig API 构造失败。替换 + 本地样本队列内，9/18 完成构造/注册并随服务端进入世界。
- 诚实性说明：服务端 `Done (` 不代表模组全部客户端功能可用；客户端专属 mod 的真实表现需离屏客户端矩阵（本轮未执行）。

## 6. 产物与复现

- 下载元数据：`conformance/build/tier-b-mods/_fetch.json`（含版本/URL/许可/SHA-1/SHA-256）。
- 逐模组日志：`conformance/build/tier-b-run/<slug>/server.log`。
- 结构化结果：`conformance/build/tier-b-run/_results.json`；矩阵报告：`conformance/matrix-report.json` → `tier_b_round6`。
- 复现命令（Git Bash，JDK 21 + `PUZZLE_META`/`PUZZLE_VERSION_JSON`）：
```bash
./build.sh
./tools/kernel_gate.sh
./puzzle --target server --game-dir <隔离目录> --mods <模组目录> \
  --version-json "$PUZZLE_VERSION_JSON" --libraries-dir "$PUZZLE_META/libraries" --accept-eula
```
