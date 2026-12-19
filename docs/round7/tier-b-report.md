# Tier B 真实 Forge 1.21.1 mod 回归报告（第七轮：阶段 D 默认启用复测）

- 执行范围：与 round6 完全相同的 18 个样本（9 个 Modrinth Forge 1.21.1 下载样本 + 9 个本地仓 `run-test/mods` 样本），隔离服务端逐模组启动。
- 执行分支：`p4/round7-tierb`（整合 `p4/d-default` = 阶段 D 注册表委托默认启用 + `p4/e-creation-hooks` = 阶段 E 对象创建钩子；基线 `b632183`）。
- 关键差异：**默认参数启动**，不传 `-Dpuzzle.platform.family.registry`（缺省即走 family `RegistryService` STAGED→land→freeze 委托路径）；round6 为默认关闭（opt-in 才启用）。
- 运行方式：`dev.puzzle.launch.Launch --target server --game-dir <隔离目录>/<slug> --mods <该样本 jar> --version-json ... --libraries-dir ... --accept-eula`；独立端口 `26650+n`；`Done (` 后等待 6s 退出；单样本上限 120s；JDK 21；`unset _JAVA_OPTIONS`。
- 下载缓存：9 个 Modrinth jar 复用 round6 下载缓存，运行前逐一重算 SHA-256 与 `_fetch.json` 比对（9/9 一致）；本轮无需重新联网下载，未走代理。
- 判定口径（沿用 round6）：`Done (` 表示服务端进入世界；`initialised <modId>` / 注册事件投递表示模组构造成功；`clientSideOnly` 跳过不计失败；`mod <id> failed` 记为构造失败并归因到缺失类/异常。
- 大文件 jar 与逐模组日志在 `conformance/build/`（git 忽略区），不入库；本报告与 `conformance/matrix-report.json` 的 `tier_b_round7` 块互为对照，旧 `tier_b_round6` 块原样保留。

## 1. 结论（与 round6 对比）

- 队列规模：18（Modrinth 下载 9，本地仓样本 9）。
- **构造/注册成功 9；构造失败 4；客户端专属跳过 5；服务端进入世界（`Done (`）18/18。**
- 与 round6 对比：逐样本状态、失败归因与跳过集合 **完全一致，无回归**（见 §3 状态对比列）。
- 默认启用证据：11/18 个样本日志出现 `registry delegation enabled (... default-on; =false falls back to legacy path); staging through RegistryService (STAGED)` 与 `registry frozen: staged=0 resolved=0 landed=0 snapshot=0 failures=0`；0 个出现 `delegation disabled`。
- 未触发 Forge 驱动：7/18 个样本（`clumps`, `shulkerboxtooltip`, `entityculling`, `Controlling-forge-1.21.1-19.0.7`, `CoordinatesDisplay-forge-13.2.0`, `MouseTweaks-forge-mc1.21-2.26`, `tagtooltips-forge-1.21.1-1.2.0`）日志只有 NeoForge 驱动 `register event driver: start`，没有 `forge register event driver: start`；对照 round6 同一批日志同样如此，属既有加载路径行为而非本轮回归。
- `staged=0` 说明：隔离样本均为单模组、未通过 Forge `DeferredRegister` 新增注册表条目；默认路径的 `landed 1 entry for minecraft:item` / `staged=1` 正向证据由 `probe-registry` 与 6 模组+BoxLib 烟测提供（见 `docs/round7/README.md` §3）。

## 2. 实测队列矩阵（18 个，默认参数）

| # | 模组 (modId) | 版本 | 来源 | 许可 | 侧 | 状态 | 进世界 | 耗时(s) | 默认启用证据 | 归因 / 关键日志 |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Just Enough Items (`jei`) | 19.76.1.484 | https://modrinth.com/mod/jei | MIT | BOTH | 构造失败 | 是 | 41.5 | delegation enabled + frozen | [Puzzle] mod jei failed in mezz.jei.forge.JustEnoughItems: java.lang.reflect.InvocationTargetException |
| 2 | Dynamic FPS (`dynamic_fps`) | 3.11.4 | https://modrinth.com/mod/dynamic-fps | MIT | CLIENT | 构造/注册成功 | 是 | 46.4 | delegation enabled + frozen |  |
| 3 | BetterF3 (`betterf3`) | 11.0.3 | https://modrinth.com/mod/betterf3 | MIT | BOTH | 构造/注册成功 | 是 | 42.3 | delegation enabled + frozen |  |
| 4 | Clumps (`clumps`) | 19.0.0.1 | https://modrinth.com/mod/clumps | MIT | BOTH | 构造失败 | 是 | 48.8 | 仅 NeoForge 驱动（同 r6） | [Puzzle] mod clumps failed in com.blamejared.clumps.Clumps: java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp |
| 5 | EnchantmentDescriptions (`enchdesc`) | 21.1.11 | https://modrinth.com/mod/enchantment-descriptions | LGPL-2.1-only | BOTH | 构造失败 | 是 | 40.3 | delegation enabled + frozen | [Puzzle] mod enchdesc failed in net.darkhax.enchdesc.forge.ForgeMod: java.lang.reflect.InvocationTargetException |
| 6 | Searchables (`searchables`) | 1.0.2 | https://modrinth.com/mod/searchables | MIT | BOTH | 构造/注册成功 | 是 | 44.9 | delegation enabled + frozen |  |
| 7 | ShulkerBoxTooltip (`shulkerboxtooltip`) | 5.1.9+1.21.1-forge | https://modrinth.com/mod/shulkerboxtooltip | MIT | BOTH | 构造/注册成功 | 是 | 44.5 | 仅 NeoForge 驱动（同 r6） |  |
| 8 | EntityCulling (`entityculling`) | 1.12.3 | https://modrinth.com/mod/entityculling | LicenseRef-tr7zw-Protective-License | BOTH | 客户端专属·服务端跳过 | 是 | 48.5 | 仅 NeoForge 驱动（同 r6） | [Puzzle] Forge mod entityculling is clientSideOnly -> skipped on server |
| 9 | Cloth Config v14 API (`cloth_config`) | 15.0.166+forge | https://modrinth.com/mod/cloth-config | LGPL-3.0-only | BOTH | 构造/注册成功 | 是 | 38.3 | delegation enabled + frozen |  |
| 10 | Macro Keybinds (`macrokeybinds`) | 1.3.1 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 38.3 | delegation enabled + frozen |  |
| 11 | BoxLib (`boxlib`) | 14.4.2 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 38.3 | delegation enabled + frozen |  |
| 12 | Controlling (`controlling`) | 19.0.7 | 本地仓 `run-test/mods` |  | CLIENT | 客户端专属·服务端跳过 | 是 | 38.3 | 仅 NeoForge 驱动（同 r6） | [Puzzle] Forge mod controlling is clientSideOnly -> skipped on server |
| 13 | Coordinates Display (`coordinatesdisplay`) | 13.2.0 | 本地仓 `run-test/mods` |  | BOTH | 构造失败 | 是 | 40.3 | 仅 NeoForge 驱动（同 r6） | [Puzzle] mod coordinatesdisplay failed in dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge: java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen |
| 14 | Day Count (`daycount`) | 1.6.2-Forge-mc1.21 | 本地仓 `run-test/mods` |  | BOTH | 客户端专属·服务端跳过 | 是 | 38.3 | delegation enabled + frozen | [12:03:17] [Server thread/INFO]: client side mod, ignoring server side |
| 15 | Gui Scale Keys (`guiscalekeys`) | 1.0.0.1 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 38.3 | delegation enabled + frozen |  |
| 16 | Mouse Tweaks (`mousetweaks`) | 2.26 | 本地仓 `run-test/mods` |  | BOTH | 客户端专属·服务端跳过 | 是 | 38.3 | 仅 NeoForge 驱动（同 r6） | [Puzzle] Forge mod mousetweaks is clientSideOnly -> skipped on server |
| 17 | No Chat Reports (`nochatreports`) | 1.21.1-v2.9.1 | 本地仓 `run-test/mods` |  | BOTH | 构造/注册成功 | 是 | 40.3 | delegation enabled + frozen | [12:05:01] [mixin/INFO] Renaming synthetic method lambda$onWriteJsonWithCodec$1(Ljava/lang/Object;Ljava/lang/String;)Lio/netty/handler/codec/EncoderException; to md14e8fe$lambda$onWriteJsonWithCodec$1$0 in mixins/common/ |
| 18 | Tag Tooltips (`tagtooltips`) | 1.2.0 | 本地仓 `run-test/mods` |  | CLIENT | 客户端专属·服务端跳过 | 是 | 38.3 | 仅 NeoForge 驱动（同 r6） | [Puzzle] Forge mod tagtooltips is clientSideOnly -> skipped on server |

## 3. 逐样本 round6 → round7 对比

| # | 样本 (slug) | round6 状态 | round7 状态 | round6 进世界 | round7 进世界 | round7 elapsed(s) | 默认参数委托证据 |
|---|---|---|---|---|---|---|---|
| 1 | `jei` | 构造失败 | 构造失败 | 是 | 是 | 41.5 | enabled+frozen |
| 2 | `dynamic-fps` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 46.4 | enabled+frozen |
| 3 | `betterf3` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 42.3 | enabled+frozen |
| 4 | `clumps` | 构造失败 | 构造失败 | 是 | 是 | 48.8 | 无 Forge 驱动（同 r6） |
| 5 | `enchantment-descriptions` | 构造失败 | 构造失败 | 是 | 是 | 40.3 | enabled+frozen |
| 6 | `searchables` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 44.9 | enabled+frozen |
| 7 | `shulkerboxtooltip` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 44.5 | 无 Forge 驱动（同 r6） |
| 8 | `entityculling` | 客户端专属·服务端跳过 | 客户端专属·服务端跳过 | 是 | 是 | 48.5 | 无 Forge 驱动（同 r6） |
| 9 | `cloth-config` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 38.3 | enabled+frozen |
| 10 | `1.21.1-macrokeybinds-1.3.1` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 38.3 | enabled+frozen |
| 11 | `Boxlib-forge-14.4.2` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 38.3 | enabled+frozen |
| 12 | `Controlling-forge-1.21.1-19.0.7` | 客户端专属·服务端跳过 | 客户端专属·服务端跳过 | 是 | 是 | 38.3 | 无 Forge 驱动（同 r6） |
| 13 | `CoordinatesDisplay-forge-13.2.0` | 构造失败 | 构造失败 | 是 | 是 | 40.3 | 无 Forge 驱动（同 r6） |
| 14 | `DayCount-1.6.2-Forge-mc1.21` | 客户端专属·服务端跳过 | 客户端专属·服务端跳过 | 是 | 是 | 38.3 | enabled+frozen |
| 15 | `guiscalekeys-forge-1.21.1-1.0.0.1` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 38.3 | enabled+frozen |
| 16 | `MouseTweaks-forge-mc1.21-2.26` | 客户端专属·服务端跳过 | 客户端专属·服务端跳过 | 是 | 是 | 38.3 | 无 Forge 驱动（同 r6） |
| 17 | `NoChatReports-FORGE-1.21.1-v2.9.1` | 构造/注册成功 | 构造/注册成功 | 是 | 是 | 40.3 | enabled+frozen |
| 18 | `tagtooltips-forge-1.21.1-1.2.0` | 客户端专属·服务端跳过 | 客户端专属·服务端跳过 | 是 | 是 | 38.3 | 无 Forge 驱动（同 r6） |

## 4. 逐模组明细

### 1. Just Enough Items (`jei`) — 构造失败

- 版本：`19.76.1.484`；来源：https://cdn.modrinth.com/data/u6dRKJwZ/versions/K0i4bPez/jei-1.21.1-forge-19.76.1.484.jar；项目：https://modrinth.com/mod/jei
- 许可：MIT；SHA-256：`f6b48751a774c5a7ac03522caab9181502704abb741d2a087cf9ed9b6d4237c7`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：41.5s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 错误/异常关键行：
  - `[Puzzle] mod jei failed in mezz.jei.forge.JustEnoughItems: java.lang.reflect.InvocationTargetException`
  - `java.lang.reflect.InvocationTargetException`
  - `Caused by: java.lang.NoClassDefFoundError: net/mezzdev/config/api/Configs`
  - `Caused by: java.lang.ClassNotFoundException: net.mezzdev.config.api.Configs`
- 日志：`conformance\build\tier-b-run-r7\jei\server.log`

### 2. Dynamic FPS (`dynamic_fps`) — 构造/注册成功

- 版本：`3.11.4`；来源：https://cdn.modrinth.com/data/LQ3K71Q1/versions/ImqRkFSf/dynamic-fps-3.11.4%2Bminecraft-1.21.0-forge.jar；项目：https://modrinth.com/mod/dynamic-fps
- 许可：MIT；SHA-256：`ab83d617faab2f7231a00634522c0c452b331206f4f76a9318c5e2578d0e671c`
- 侧目标：CLIENT；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：46.4s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\dynamic-fps\server.log`

### 3. BetterF3 (`betterf3`) — 构造/注册成功

- 版本：`11.0.3`；来源：https://cdn.modrinth.com/data/8shC1gFX/versions/VdCTYQJE/BetterF3-11.0.3-Forge-1.21.1.jar；项目：https://modrinth.com/mod/betterf3
- 许可：MIT；SHA-256：`0cbfbb44f6aff15d6202aee65c4dd81441fa128492cabf04707591076c7e7437`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：42.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\betterf3\server.log`

### 4. Clumps (`clumps`) — 构造失败

- 版本：`19.0.0.1`；来源：https://cdn.modrinth.com/data/Wnxd13zP/versions/aeoQuGBI/Clumps-forge-1.21.1-19.0.0.1.jar；项目：https://modrinth.com/mod/clumps
- 许可：MIT；SHA-256：`e1de425ddd6f2b5c195c37a008d9fbc2c00c32fe1e214d76c63ab35446d13c19`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：48.8s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 错误/异常关键行：
  - `[Puzzle] mixin failed on com.blamejared.clumps.mixin.ExperienceOrbAccess, loading untransformed: org.spongepowered.asm.mixin.transformer.throwables.IllegalClassLoadError: Illegal classload request for com.blamejared.clumps.mixin.ExperienceOrbAccess. Mixin is d`
  - `[Puzzle] mod clumps failed in com.blamejared.clumps.Clumps: java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `Caused by: java.lang.ClassNotFoundException: net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`
- 日志：`conformance\build\tier-b-run-r7\clumps\server.log`

### 5. EnchantmentDescriptions (`enchdesc`) — 构造失败

- 版本：`21.1.11`；来源：https://cdn.modrinth.com/data/UVtY3ZAC/versions/J8R9lskv/enchdesc-forge-1.21.1-21.1.11.jar；项目：https://modrinth.com/mod/enchantment-descriptions
- 许可：LGPL-2.1-only；SHA-256：`0e6f354a790b548ca93092ead68ae4eb8abb983c6720b9b61acd344799fe25ff`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：40.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 错误/异常关键行：
  - `[Puzzle] mod enchdesc failed in net.darkhax.enchdesc.forge.ForgeMod: java.lang.reflect.InvocationTargetException`
  - `java.lang.reflect.InvocationTargetException`
  - `Caused by: java.lang.NoClassDefFoundError: net/darkhax/bookshelf/common/api/service/Services`
  - `Caused by: java.lang.ClassNotFoundException: net.darkhax.bookshelf.common.api.service.Services`
- 日志：`conformance\build\tier-b-run-r7\enchantment-descriptions\server.log`

### 6. Searchables (`searchables`) — 构造/注册成功

- 版本：`1.0.2`；来源：https://cdn.modrinth.com/data/fuuu3xnx/versions/lfKshk9l/Searchables-forge-1.21.1-1.0.2.jar；项目：https://modrinth.com/mod/searchables
- 许可：MIT；SHA-256：`b784112fc913ad7057c2114e7399db9c1278f8db721398ca3895ee17aff95a22`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：44.9s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\searchables\server.log`

### 7. ShulkerBoxTooltip (`shulkerboxtooltip`) — 构造/注册成功

- 版本：`5.1.9+1.21.1-forge`；来源：https://cdn.modrinth.com/data/2M01OLQq/versions/3dlXcI0n/shulkerboxtooltip-forge-5.1.9%2B1.21.1.jar；项目：https://modrinth.com/mod/shulkerboxtooltip
- 许可：MIT；SHA-256：`10b40a6e8b2866079a12849a1a237af43fe0ec90ddb328e606b4c318b9d91a1f`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：44.5s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\shulkerboxtooltip\server.log`

### 8. EntityCulling (`entityculling`) — 客户端专属·服务端跳过

- 版本：`1.12.3`；来源：https://cdn.modrinth.com/data/NNAgCjsB/versions/JUfHV6S2/entityculling-forge-1.12.3-mc1.21.1.jar；项目：https://modrinth.com/mod/entityculling
- 许可：LicenseRef-tr7zw-Protective-License；SHA-256：`13dcf9ecaaf4d3d419f3f3be5b1421138e9e33ae15e72bbd0b9a841839c8997e`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：48.5s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 跳过关键行：
  - `[Puzzle] Forge mod entityculling is clientSideOnly -> skipped on server`
  - `[Puzzle] Forge mod transition is clientSideOnly -> skipped on server`
  - `[Puzzle] Forge mod trender is clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run-r7\entityculling\server.log`

### 9. Cloth Config v14 API (`cloth_config`) — 构造/注册成功

- 版本：`15.0.166+forge`；来源：https://cdn.modrinth.com/data/9s6osm5g/versions/kqcGv3Y5/cloth-config-15.0.166-forge.jar；项目：https://modrinth.com/mod/cloth-config
- 许可：LGPL-3.0-only；SHA-256：`b356891c1d5c72c66ca5558d4fd4efa386ba565f5b4cad1acfd1e2052e0bfd46`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\cloth-config\server.log`

### 10. Macro Keybinds (`macrokeybinds`) — 构造/注册成功

- 版本：`1.3.1`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\1.21.1-macrokeybinds-1.3.1\server.log`

### 11. BoxLib (`boxlib`) — 构造/注册成功

- 版本：`14.4.2`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\Boxlib-forge-14.4.2\server.log`

### 12. Controlling (`controlling`) — 客户端专属·服务端跳过

- 版本：`19.0.7`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：CLIENT；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 跳过关键行：
  - `[Puzzle] Forge mod controlling is clientSideOnly -> skipped on server`
  - `[Puzzle]   warning: clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run-r7\Controlling-forge-1.21.1-19.0.7\server.log`

### 13. Coordinates Display (`coordinatesdisplay`) — 构造失败

- 版本：`13.2.0`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：40.3s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 错误/异常关键行：
  - `[Puzzle] mod coordinatesdisplay failed in dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge: java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`
  - `java.lang.NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`
  - `Caused by: java.lang.ClassNotFoundException: dev.boxadactle.boxlib.gui.config.BOptionScreen`
- 日志：`conformance\build\tier-b-run-r7\CoordinatesDisplay-forge-13.2.0\server.log`

### 14. Day Count (`daycount`) — 客户端专属·服务端跳过

- 版本：`1.6.2-Forge-mc1.21`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 跳过关键行：
  - `[12:03:17] [Server thread/INFO]: client side mod, ignoring server side`
- 日志：`conformance\build\tier-b-run-r7\DayCount-1.6.2-Forge-mc1.21\server.log`

### 15. Gui Scale Keys (`guiscalekeys`) — 构造/注册成功

- 版本：`1.0.0.1`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 日志：`conformance\build\tier-b-run-r7\guiscalekeys-forge-1.21.1-1.0.0.1\server.log`

### 16. Mouse Tweaks (`mousetweaks`) — 客户端专属·服务端跳过

- 版本：`2.26`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 跳过关键行：
  - `[Puzzle] Forge mod mousetweaks is clientSideOnly -> skipped on server`
  - `[Puzzle]   warning: clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run-r7\MouseTweaks-forge-mc1.21-2.26\server.log`

### 17. No Chat Reports (`nochatreports`) — 构造/注册成功

- 版本：`1.21.1-v2.9.1`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：BOTH；识别：是；构造：是；服务端进世界：是；返回码：1；耗时：40.3s
- 默认委托证据：Forge 驱动=是；`registry delegation enabled`=是；`registry frozen:`=是；`delegation disabled`=否
- 错误/异常关键行：
  - `[12:05:01] [mixin/INFO] Renaming synthetic method lambda$onWriteJsonWithCodec$1(Ljava/lang/Object;Ljava/lang/String;)Lio/netty/handler/codec/EncoderException; to md14e8fe$lambda$onWriteJsonWithCodec$1$0 in mixins/common/nochatreports.mixins.json:common.MixinFr`
- 日志：`conformance\build\tier-b-run-r7\NoChatReports-FORGE-1.21.1-v2.9.1\server.log`

### 18. Tag Tooltips (`tagtooltips`) — 客户端专属·服务端跳过

- 版本：`1.2.0`；来源：本地仓 `run-test/mods`；项目：—
- 许可：未在 Modrinth 元数据登记（本地仓样本）；SHA-256：`未计算（本地仓样本）`
- 侧目标：CLIENT；识别：是；构造：否；服务端进世界：是；返回码：1；耗时：38.3s
- 默认委托证据：Forge 驱动=否；`registry delegation enabled`=否；`registry frozen:`=否；`delegation disabled`=否
- 跳过关键行：
  - `[Puzzle] Forge mod tagtooltips is clientSideOnly -> skipped on server`
  - `[Puzzle]   warning: clientSideOnly -> skipped on server`
- 日志：`conformance\build\tier-b-run-r7\tagtooltips-forge-1.21.1-1.2.0\server.log`

## 5. 失败归因分组（与 round6 一致）

### 5.1 缺第三方 API / 依赖库（JarInJar 未随样本提供）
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

### 5.2 缺 Forge 事件类（shim 未覆盖的事件总线载荷，非阶段 D 回归）
- **clumps**：缺 Forge 事件载荷 `net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`
  - `[Puzzle] mod clumps failed in com.blamejared.clumps.Clumps: java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `java.lang.NoClassDefFoundError: net/minecraftforge/event/entity/player/PlayerXpEvent$PickupXp`
  - `Caused by: java.lang.ClassNotFoundException: net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`

### 5.3 客户端专属，服务端按侧跳过（非失败）
- **entityculling**：[Puzzle] Forge mod entityculling is clientSideOnly -> skipped on server
- **controlling**：[Puzzle] Forge mod controlling is clientSideOnly -> skipped on server
- **daycount**：[12:03:17] [Server thread/INFO]: client side mod, ignoring server side
- **mousetweaks**：[Puzzle] Forge mod mousetweaks is clientSideOnly -> skipped on server
- **tagtooltips**：[Puzzle] Forge mod tagtooltips is clientSideOnly -> skipped on server

## 6. 诚实限制

1. 服务端 `Done (` 只证明隔离服务端进入世界；客户端专属样本的真实界面/交互未做离屏客户端回归。
2. 7/18 样本（与 round6 同一集合）未触发 `ForgeRegisterEventDriver`，因此本轮默认启用路径未在这些样本上被实际执行；它们仅走 NeoForge 注册事件驱动（90 注册表投递）并正常 Done。
3. 11 个触发 Forge 驱动的样本均 `staged=0`：这些单模组样本未通过 Forge `DeferredRegister` 注册新条目；默认路径的正向 staged/landed/frozen 证据由 `probe-registry`、conformance 与 6 模组+BoxLib 烟测提供。
4. 本轮未用 `-Dpuzzle.platform.family.registry=false` 重跑完整 Tier B（回退路径已在 WS-1 用探针 + 旧路径烟测验证，见 `docs/round7/d-default.md`）；未做客户端回归；`PlayerXpEvent$PickupXp` 仍缺，按既有清单保留。
5. 9 个 Modrinth jar 未重新下载，只做 SHA-256 校验（9/9 一致）；`_fetch.json` 元数据沿用 round6。

## 7. 产物与复现

- 下载元数据：`conformance/build/tier-b-mods/_fetch.json`（含版本/URL/许可/SHA-1/SHA-256）。
- 逐模组日志与结果：`conformance/build/tier-b-run-r7/<slug>/server.log`、`conformance/build/tier-b-run-r7/_results.json`。
- 矩阵报告：`conformance/matrix-report.json` → `tier_b_round7`（保留 `tier_b_round6`、`network`、`entries`）。
- 本轮 runner 脚本位于主代理 scratch（`tier_b_run.py` / `tier_b_assemble.py` / `tier_b_finalize.py` 的 round7 适配版），硬编码本机路径，不入库。
- 复现命令（Git Bash，JDK 21 + `PUZZLE_META`/`PUZZLE_VERSION_JSON`，默认参数不传任何 `-Dpuzzle.*`）：
```bash
./build.sh
./tools/kernel_gate.sh
./puzzle --target server --game-dir <隔离目录> --mods <模组目录> \
  --version-json "$PUZZLE_VERSION_JSON" --libraries-dir "$PUZZLE_META/libraries" --accept-eula
```
