<!-- Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete. -->

# Puzzle 交接文档（给接手的 GPT / 开发者）

> ⚠️ **未完成（WIP）/ 实验性**：Puzzle 仍是早期开发版本，功能不完整、已知问题很多，**请勿用于日常游玩**。
> 本文档写于 2026-12-15 18:2x（Round 21 进行中），记录现状、修改、未决问题与踩坑，方便无缝接手。

## 0. 一句话现状

- **项目**：Puzzle —— 从零实现的 Minecraft 1.21.1 独立模组加载器，原生承载 Fabric / Forge / NeoForge 与自有格式；**不修改模组文件**（mods 字节级只读，靠运行时 ASM/AT/AW/compat 适配）。
- **许可/版权**：AGPL-3.0-or-later + 商业双许可（`LICENSE` / `COMMERCIAL.md` / `NOTICE.md`），版权 **OMS Work!**；所有源码文件头带 AGPL + WIP 标注，请保持。
- **仓库**：https://github.com/SodiumMC/Puzzle （本地 `/Users/e4mc/Documents/Puzzle`，分支 `main`）。
  - 本地提交：`d7ecb6c`（新 Logo，**尚未 push**；网络故障，重试日志 `/tmp/push_redo.log`）。远端最新为 `534e18e`。
- **当前阶段**：Round 21「真机可玩」审计修复（goal-7dd42267）。核心验收：真实整合包（123 个 mod jar）能进入世界、开创造栏、取物/放置并正确渲染；同时逐项消灭事件监听/注册失败。
- **最近一次可玩基线**：r22（17:36，**不带** `-Dpuzzle.packs.data=true`）进世界 + 创造栏 + 放置 `create:cogwheel` **SUCCESS**；17 监听失败 / 2 订阅失败。
- **r30（18:24，带 `-Dpuzzle.packs.data=true`）**：枚举扩展提前 + Rarity id 修正 + ModConfigSpec 修正均已生效（日志：`enum cache refreshed for MobCategory (decodes aether:aether_surface_monster: Optional[AETHER_AETHER_SURFACE_MONSTER])`；无 `Unknown element` / `ConfigValue` CCE），但世界加载在数据包解析阶段**中止**（错误界面「当前选中的数据包中出现了错误…」）：致命 `NoClassDefFoundError: net.neoforged.neoforge.common.crafting.CompoundIngredient`（Create 序列装配配方解码），另有 `neoforge:fluid_ingredient_types` 空表导致 `neoforge:compound` ingredient 解析失败。详见 §5。

## 1. 本轮已改未提交（7 个文件）

`git status --short`：`M neoforge-shim/.../ModConfigSpec.java`、`M src/main/java/dev/puzzle/boot/{Bootstrap,EnumExtensionLoader,ModBootstrap}.java`、`M src/main/java/dev/puzzle/compat/{DimensionDataStorageCompat,RegistryBootstrapBridge,RegistryBootstrapCompat}.java`；未跟踪 `docs/.DS_Store`（建议删除/忽略）。

1. **`ModConfigSpec`（neoforge-shim）**
   - `correct(CommentedConfig)` 真正按默认值填充/纠正（修 OPAC `PlayerConfigGroupManagerIO.loadFromConfig` 的空 ISE → 进而修 OPAC 14 个 NPE）。
   - `getValues()` 返回 **`ConfigValue` 叶子树**（Aether `ConfigSerializationUtil.deserialize` 做 `Boolean → ConfigValue` cast，之前 CCE 导致 placed_feature 解析失败）。
   - `getSpec()` 返回 **`ValueSpec` 叶子树**（Moonlight `NeoforgeConfigBridge.walkSpec/leaf` 需要 `getTranslationKey/getComment/restartType/getDefault`）；`ValueSpec` 增加 `RestartType restartType`；Builder 的 `comment/translation/worldRestart/gameRestart` 会附加到对应 `ValueSpec`。
   - 还需注意：`ValueSpec.getRange()` 等少数方法其它 mod 仍可能调用（r22 未报）。
2. **`DimensionDataStorageCompat`**：`readTagFromDisk(String, DataFixTypes, int)` 在 `DataFixTypes==null` 时跳过 `update`（修 aeronautics 的气球存档 NPE）。
3. **枚举扩展时序**：`RegistryBootstrapCompat` 在 `BuiltInRegistries.bootStrap()` 头部插 `onBootStrapStart()`；`RegistryBootstrapBridge` 实现 `ModBootstrap.runEnumExtensionsIfPending()`；`Bootstrap` 提前 `ModBootstrap.scheduleEnumExtensions(...)`，把原「bootStrap 末尾」任务改为 `runEnumExtensionsIfPending()`。效果：枚举刷新 10.7s、结构/生物群系 12.4s 才初始化 → Aether `aether_surface_monster` 不再报 Unknown element。
4. **`EnumExtensionLoader`**：新增 `refreshCaches()`（刷新 `MobCategory.CODEC`、`Rarity.CODEC/BY_ID/STREAM_CODEC` 等缓存）与 `applyEntry` 里把 `Rarity` 实例 `id` 改为新 ordinal（Aether 的 `AETHER_LOOT` 传 `-1`，ByIdMap 连续校验失败）。
5. **`Bootstrap`**：除枚举调度外，还包含之前 `publishModList`（把 mod 列表/路径同时发给父加载器与 `GameClassLoader` 里的 `FMLLoader`，修 `LoadingModList` known=0）与 devkit 相关注入。

## 2. 环境 / 常用命令

- JDK：`/Library/Java/JavaVirtualMachines/jdk-26.jdk`（`build.sh` 默认 `jdk-21.jdk` 回退 21；当前机器 jdk-21 未装，构建用 `JAVA_HOME` 指向 26 或走脚本内候选）。`JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home ./build.sh`。
- 构建：`./build.sh` → 产出 `build/puzzle.jar`、`puzzle.jar`（启动器）、`plus-shim.jar`；**`build.sh` 第 9 行会 `rm -rf build`**，且 RIR 的 `build/reference` 在 build 下会被清（RIR 相关不要与 build 并发）。构建需要 Mojmap jar：`/Users/e4mc/Library/Application Support/ModrinthApp/meta/.puzzle/game/minecraft-1.21.1-mojmap.jar`（已缓存；缺失时构建脚本会跳过部分 shim 并有回退逻辑）。
- 真机 devkit（关键验证手段，**必须串行**）：
  ```
  python3 tools/devkit/run.py tools/devkit/scripts/items-probe.txt --save "新的世界" --timeout 420
  ```
  - 实例 mods：`/Users/e4mc/Library/Application Support/ModrinthApp/meta/versions/1.21.1-puzzle/mods`（123 jar）。
  - 游戏输出：`/tmp/puzzle-devkit/session.log`；devkit 启动日志：`/tmp/devkit-rNN.log`。存档在 `/tmp/puzzle-devkit/game/saves/`（首次会从实例 saves 复制 `新的世界`）。
  - `run.py` 会自动写 `options.txt`（关声音、fov 0、渲染距离 6 等）；devkit 结束看 `[devkit] PASS/FAIL`。
  - 追加 JVM 参数：`JAVA_TOOL_OPTIONS="..."`；常用：`-Dpuzzle.packs.data=true`（让服务端/WorldLoader 的 PackRepository 包含 mod 的 `data/`，否则 OPAC/BOP 等数据包内容缺失）。
- devkit 脚本命令（`neoforge-shim/.../client/gui/DevKitDriver.java`）：
  `wait_player`、`wait N`、`log <msg>`、`open_creative`、`close`、`page prev|next`、`tab <filter>`（**已知失效**：缺 `net.neoforged.neoforge.client.gui.CreativeTabsScreenPage`，`NoClassDefFoundError`）、`pick <itemId>`、`creative`、`place <itemId>`、`use`、`setblock <blockId>`、`click <button label>`（需当前有界面）、`chat <msg>`、`screenshot <name>`、`quit`。
  - 不要用 AutoPuzzle 的 `%` 命令做 devkit 脚本（结束会 `System.exit`）。
  - `quit` 常因 spark 关闭触发 SIGSEGV，退出码 134；功能已 PASS 时属已知无害。
- 其它工具：`tools/autopuzzle`（游戏内 `%` 自然语言测试代理，`tools/AUTO_PUZZLE.md`）、`tools/reference_check.py`（RIR，需 `reference/reference.json` + 语料）、`tools/mod_matrix.py`（Modrinth 矩阵/语料）、`tools/pdt.py`（`pdt` wrapper）、`tools/compat_scan.py`、`tools/missing_apis.py`、`tools/fetch_mods.py`、`tools/pick_mods.py`。
- **matrix 语料已删除**（15:53 用户要求清理冒烟垃圾）：`matrix/`、`run-test/`、`logs/`、`dist/`、`build/` 不在 git 中；`./pdt issues` 因缺 `matrix/issues.json` 会报 FileNotFoundError；RIR/矩阵回归要先重建语料（需联网 `tools/mod_matrix.py`）。

## 3. 调试开关（系统属性，用 `JAVA_TOOL_OPTIONS` 传入）

- `-Dpuzzle.debug.events=true`：事件监听器异常打印完整栈 + 事件总线 subscribe 日志（`EventBus.java:66-70`）。
- `-Dpuzzle.debug.mixin=true` / `-Dpuzzle.debug.mixin.configs=true`：mixin 注入/配置日志。
- `-Dpuzzle.debug.graft=<SimpleClassName>`：把 graft 后的类 dump 到 `/tmp/graft-<Class>.class`。
- `-Dpuzzle.debug.classsource=true` + `-Dpuzzle.debug.classsource.match=<prefix>`：打印某前缀类的来源（`GameClassLoader`）。
- `-Dpuzzle.debug.modlist`：打印 mod 列表发布日志。
- `-Dpuzzle.packs.data=true`：服务端/WorldLoader 启用 mod 数据包（`JarPackResources.includeData`）。
- `-Xlog:class+init=info:stdout`：看 enum 类初始化顺序（排查枚举扩展时序）。
- 组合示例：`JAVA_TOOL_OPTIONS="-Dpuzzle.packs.data=true -Dpuzzle.debug.events=true" python3 tools/devkit/run.py ...`

## 4. 架构速查（详见 `docs/ARCHITECTURE.md`、`README.md`）

- 两阶段：`dev.puzzle.launch.Launch`（选 JDK、mappings、deobf、构造 Plan、spawn 游戏 JVM）→ `dev.puzzle.boot.Bootstrap`（GameClassLoader、mod 发现、mixin、client/server 入口 → `net.minecraft.client.main.Main` / `net.minecraft.server.Main`）。
- `GameClassLoader`（`src/main/java/dev/puzzle/boot/GameClassLoader.java`）：`net.fabricmc.fabric.*`、`net.neoforged.*`、`dev.architectury.placeholder.*` 以及 `localClasses`（mod/库/合并 jar 暴露的类）child-first；其余父优先；`rawClassBytes` 会过 `compatTransformer`（`CompatPatches` 全部 ASM 补丁）。
- `compat/`：178 个 `*Compat` 类；新增兼容优先写 `XxxCompat` 并在 `CompatPatches` 注册（注意 `PatchTransformer` 签名与 `GameClassLoader` 调用方式；`KeyBindingCompat` 等是模板）。`shim` 目录：`neoforge-shim/`（NeoForge API 模拟）、`fabric-api-shim/`（Fabric API 子集）、`plus-shim/`。
- 加载流程：`adapter/`（Fabric/NeoForge/Forge/native）解析 → `ModDescriptor`/`ModResolver`/`Plan`（`boot/plan/`）→ `ModLoaderImpl` 分发入口、事件；`api/EventBus` 为自有总线，`neoforge-shim` 提供 `IEventBus`/`NeoForge.EVENT_BUS` 兼容层。
- 注册表/生命周期：`RegistryBootstrapCompat` 钩 `BuiltInRegistries.bootStrap()`（头：`onBootStrapStart` → 枚举扩展；尾：`onBootStrapEnd` → `ModBootstrap.runIfPending` 等）；事件桥（`*Bridge`）把 NeoForge 事件发到各 mod bus 与 `NeoForge.EVENT_BUS`。
- Mixin：`mixin/`（`MixinEngine`、`PuzzleMixinService`、`MixinInterfaceInjection`、`MixinAccessorInjection`）——真实 Mixin 默认关闭（refmap 动态名限制），兼容主要靠 ASM 补丁；`MixinInterfaceInjection` 会把 mixin 的接口/字段/方法 graft 到目标类（如 `MinecraftServer` 的 `IOpenPACMinecraftServer`、`IMinecraftServer` 等）。
- 控件/图形：`GuiHeightsCompat`、`BlockColorsCompat`、`ParticleEngineCompat`、`RenderTargetStencilCompat`、`KeyBindingCompat`、`GuiLayersCompat`、`ClientRegistrationDriver`（统一 post 客户端注册事件）、`LifecycleEventDriver`（生命周期事件；客户端 `FMLLoadCompleteEvent` 延后到 `postClientSetup` 末尾）。
- 数据包/资源包：`PuzzleModPacks`（client 自动把 mod jar 作为资源包；`-Dpuzzle.packs.data=true` 时才包含 `data/`）；`JarPackResources`（`serves` 过滤）。
- 枚举扩展：`EnumExtensionLoader`（NeoForge `IExtensibleEnum`；`applyEntry` 调 `IExtensibleEnum.createEnum`；刷新 `MobCategory`/`Rarity` 缓存；Rarity `id` 修正）。
- 存档/映射/AT/AW：`AccessWidener`（可递归嵌套 jar，支持 `*.accesswidener` 与 `META-INF/accesstransformer.cfg`，见 `src/main/resources/dev/puzzle/aw/neoforge.accesstransformer.cfg`）；`MinecraftInstall` 解析固定布局；`tools/scl_launch.py` 是 SCL 启动封装。

## 5. 当前未决问题（按优先级；来自 r22/r30 日志）

- [x] **r30 结果确认（18:24–18:29）**：①枚举/ModConfigSpec 修改生效——`MobCategory` 可解码 `aether:aether_surface_monster`（`Optional[AETHER_AETHER_SURFACE_MONSTER]`），Aether 生物群系/placed_feature 的 `Unknown element` 与 `Boolean→ConfigValue` CCE 均消失；②世界加载**中止**在数据包错误界面（非卡死），原因是**自定义 ingredient / 流体 ingredient 支持缺失**：
  - **致命**：`ExecutionException: NoClassDefFoundError: net/neoforged/neoforge/common/crafting/CompoundIngredient` ← `com.simibubi.create.content.processing.sequenced.SequencedRecipe.initFromSequencedAssembly(SequencedRecipe.java:49)`（调 `CompoundIngredient.of(Ingredient[])`）← `SequencedAssemblyRecipeSerializer` 的 codec ← `RecipeManager.apply` → `Failed to load level data or datapacks, can't proceed with server load`（`WorldOpenFlows.loadWorldDataBlocking`）。见 `session.log:13528`。
  - **非致命但成片**：`Parsing error loading recipe create:milling/compat/atmospheric/forsythia` → `Failed to parse either. First: Failed to parse either. First: Unknown registry key in ResourceKey[minecraft:root / neoforge:fluid_ingredient_types]: neoforge:compound; Second: ...`（Create `ProcessingRecipe` 的 ingredients 用 `Codec.either(流体 SIZED_FLUID_INGREDIENT, 物品 Ingredient)`；第 1 支因 `FLUID_INGREDIENT_TYPES` 空表失败，第 2 支 vanilla `Ingredient.CODEC` 不认 `type: neoforge:compound`）。
- [ ] **NeoForge 自定义 ingredient / 流体 ingredient 支持（当前头号阻塞，带数据包时）**：
  - shim 缺类（mod 已引用）：`CompoundIngredient`、`DataComponentIngredient`、`BlockTagIngredient`、`IntersectionIngredient`、`DifferenceIngredient`（`net.neoforged.neoforge.common.crafting`）、`DataComponentFluidIngredient`、`TagFluidIngredient`（`net.neoforged.neoforge.fluids.crafting`）。现仅有 `ICustomIngredient`/`IngredientType`/`RecipeTypeBridge`/`FluidIngredient`/`FluidIngredientType`/`SizedFluidIngredient`。
  - 需在 `NeoForgeRegistries` 注册内置 `fluid_ingredient_types` 条目（`neoforge:fluid/single/tag/compound/...`）并让 `FluidIngredient.MAP_CODEC_NONEMPTY` 真正解码；物品 `Ingredient` 需按 `type` 分派（`neoforge:compound/single/tag/difference/block_tag/components`；mod 配方 JSON 统计：compound 510、single 187、tag 40、difference 4、block_tag 1、components 1067）——目前只 patch 了 `Ingredient.LIST_CODEC_NONEMPTY` 与 `SwordItem.createAttributes`。
  - 快速止血：仅加 `CompoundIngredient.of(Ingredient.../List<Ingredient>)` 即可消掉致命 NDE（其余 ingredient 解析失败只是 `Parsing error` 日志，不中止加载），可先确认世界能进，再逐类补齐。
  - 对照：不带 `-Dpuzzle.packs.data=true` 时 r22 基线可正常进世界（mod 的 `data/` 不进 WorldLoader）；r30 大量 `Couldn't parse element minecraft:loot_table/... - Unknown registry key ... minecraft:item: <mod:item>` 是 mod 初始化失败未注册物品导致的告警（非致命）。
  - 注意：r30 中 OPAC 的 `Initializing Open Parties...` / `Loaded player configs!` 未及出现（世界数据加载在 OPAC 初始化前就中止），故 ModConfigSpec 修复对 OPAC 的实际效果尚待数据包可加载后验证。
- [ ] `ItemBlockRenderTypes` 缺 `setRenderLayer(Block, ChunkRenderTypeSet)` 与 `getRenderLayers(BlockState)`；`ChunkRenderTypeSet` 缺 `isEmpty()`/`iterator()`（PuzzlesLib/iris/travelersbackpack/copycats/aeronautics 调用；见 `NeoForgeVanillaMembersCompat.renderLayer`、`neoforge-shim/.../client/ChunkRenderTypeSet.java`）。
- [ ] `ClassCastException: FluidType cannot be cast to AeroFluidType`（aeronautics；2×）——查 aeronautics 的 fluid type 注册/查找路径。
- [ ] railways `AccessorBlockEntityType.getValidBlocks()` NPE（`type` null；`Registration.register` 传 `creator.get()`，查 railways 代码）。
- [ ] `PonderPlugin.registerTags` ISE（依赖的事件/注册顺序）。
- [ ] CCA `org/ladysnake/cca/api/v3/component/ComponentKey` NoClassDefFoundError（Create `DeployerFakePlayer`、DS `DragonEntity` 两个订阅者失败）——CCA 不在实例中，疑似多加载器 jar 的 Fabric 分支被加载。
- [ ] 2× 空 `IllegalStateException` 监听失败（需 `-Dpuzzle.debug.events=true` 取栈定位）。
- [ ] Aether `VanillaLeftTitleScreen` 写 `TitleScreen.logoRenderer`（非静态 final）→ `IllegalAccessError`（Aether 菜单功能；需去 final 或特殊处理）。
- [ ] OPAC（Open Parties and Claims）14 NPE + 1 chunkProtection NPE：根因链已修（ModConfigSpec.correct），r30 确认。
- [ ] `biomesoplenty:end_wilds` 等缺失 biome（需 `-Dpuzzle.packs.data=true` 下确认）。
- [ ] 提交并 push：`docs/HANDOVER.md` + 7 个修改文件；`d7ecb6c` 待推（网络恢复后 `git push origin main`）。

## 6. 已知限制 / 硬约束（必须遵守）

- **禁止修改任何 mod jar**；也不要为了让测试通过去改用户实例里的 mods（只读）。兼容必须落在 `compat/`、shim、AW/AT、运行时桥接。
- 禁止删除/改掉 AGPL + WIP 头与 `LICENSE`/`COMMERCIAL.md`/`NOTICE.md` 版权（OMS Work!）。
- 不要并发跑 devkit（共享 `/tmp/puzzle-devkit` 与 `session.log`，并发会互相覆盖日志/抢存档锁 → 看似“卡标题/无输出”）。先 `pkill -f "tools/devkit/run.py"` + `pkill -f "Dpuzzle.home=/Users/e4mc/Documents/Puzzle"` 再启动。
- 不要把 `build/`、`run-test/`、`logs/`、`dist/`、`matrix/` 提交进 git（.gitignore 已覆盖大部分；`puzzle.jar`/`plus-shim.jar` 目前在 gitignore 中，构建后出现属正常）。
- `matrix/` 已删；PDF/视频/宣传素材相关临时文件也在 `/tmp` 清理过，只剩 `/tmp/logo/`（旧版 Logo 生成脚本与草稿，可删）。
- GitHub 网络当前不稳定（push 多次超时）；重试脚本见 `/tmp/push_redo.log`。
- 用户偏好：少烧额度、批量修一批再跑一次验证、每步汇报；界面/结果要诚实（WIP 声明）。

## 7. 关键文件 / 目录索引

- `README.md`、`docs/ARCHITECTURE.md`、`docs/MATRIX.md`、`docs/PROGRESS.md`、`docs/ROADMAP.md`、`docs/COMPATIBILITY.md`、`docs/PDT.md`、`docs/SCL.md`、`docs/afdian/*`、`docs/logo/*`。
- 入口：`src/main/java/dev/puzzle/launch/Launch.java`、`src/main/java/dev/puzzle/boot/{Bootstrap,GameClassLoader,ModLoaderImpl,ModBootstrap,EnumExtensionLoader}.java`、`src/main/java/dev/puzzle/boot/plan/*`。
- 平台适配：`src/main/java/dev/puzzle/adapter/{fabric,neoforge,forge,nativeformat}/*`。
- 补丁/桥：`src/main/java/dev/puzzle/compat/*`（178 文件；`CompatPatches.java` 集中注册）、`neoforge-shim/src/**`、`fabric-api-shim/src/**`、`plus-shim/src/**`。
- 构建/启动：`build.sh`、`puzzle`、`pdt`+`tools/pdt.py`、`check.sh`。
- 测试/工具：`tools/devkit/{run.py,scripts/*}`、`tools/autopuzzle/*`、`tools/reference_check.py`、`tools/mod_matrix.py`、`tools/compat_scan.py`、`tools/missing_apis.py`。
- 本轮临时调试资料（/tmp，可能随时清）：`/tmp/opac/all`（OPAC 解包）、`/tmp/cp.py`、`/tmp/cpdist.py`、`/tmp/scan4.py`、`/tmp/scan5.py`、`/tmp/scan_gv.py`、`/tmp/b_*.log`（各次构建日志）、`/tmp/devkit-r2*.log`、`/tmp/puzzle-devkit/session.log`。

## 8. 上手建议（前三步）

1. 先定路线：**A. 支持数据包**（推荐，OPAC/BOP/配方等都要它）：先加 `CompoundIngredient`（最小修复：`of(Ingredient...)`/`of(List<Ingredient>)`，可用 `Ingredient.of(Stream<ItemStack>)` 合并）→ 重建 → 串行 devkit（`JAVA_TOOL_OPTIONS="-Dpuzzle.packs.data=true"`）验证能否进世界，再补流体/物品 ingredient codec 与其余缺失类；**B. 临时回基线**：不带 `-Dpuzzle.packs.data=true` 跑 r22 基线确认枚举/ModConfigSpec 改动无回归（17 监听失败 / 2 订阅失败、place SUCCESS）。
2. 数据包路线稳定后，按 §5 清单继续（ItemBlockRenderTypes/ChunkRenderTypeSet、AeroFluidType CCE、railways、Ponder、CCA ComponentKey、空 ISE）。
3. 每批修完 `./build.sh` → 串行 devkit → 汇总 `[Puzzle] event listener failed`/`subscriber failed` → 确认无回退再提交；push 前先 `git diff` 检查 WIP/版权头。

## 9. 交接检查清单

- [ ] `git status`：确认 7 个修改 + `docs/HANDOVER.md` 已提交（或明确交接未提交状态）；`docs/.DS_Store` 已删/忽略。
- [ ] `./build.sh` EXIT=0。
- [ ] devkit 串行复跑一次，记录 listener/subscriber 失败数量与 place 结果。
- [ ] 告知接手者：网络 push 状态、matrix 语料已删、`pdt issues` 不可用、devkit 并发禁忌、`-Dpuzzle.packs.data=true` 的作用。
