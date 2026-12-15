# 客户端 UI：创意栏分页与 Minecraft Puzzle 模组菜单

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

Minecraft Puzzle 不用 NeoForge 打过补丁的原版类，所以 NeoForge 那套创意栏分页和自带的模组列表在 Minecraft Puzzle 下
并不存在。这里记录 Minecraft Puzzle 自己的实现方式。

## 1. 创意物品栏分页

**问题**：原版创意栏只有 5 列 × 2 行 = 10 个标签位。模组注册的自定义标签（`CreativeModeTab`）
在原版里拿到的 `column()` 往往 ≥ 5，会和已有标签重叠，后面的标签直接点不到。

**实现**（`neoforge-shim/.../client/gui/CreativeTabsPaging.java` +
`src/main/java/dev/puzzle/compat/CreativeTabsPagingCompat.java`）：

- 兼容补丁只替换 `CreativeModeInventoryScreen.getTabX/getTabY` 两个方法体，改成
  `ALOAD 0; ALOAD 1; INVOKESTATIC CreativeTabsPaging.tabX/tabY; IRETURN`。
  屏幕本身的分页、渲染、点击判定全部复用原版逻辑，没有 second-guess 原版。
- `CreativeTabsPaging` 把所有标签按 `(row, column)` 排序后逐行重新分配格子：
  每行 5 列，超出进下一页；`tabX` 返回该标签在当前页的列坐标，`tabY` 沿用原版
  `-32 / imageHeight` 两行约定（因此标签贴图朝向仍然正确）。
- 不在当前页的标签返回 `-10000`：画不到、也点不到，不会和当前页标签叠在一起。
- `minecraft:search` 与 `minecraft:inventory` 两个标签固定在首页、保持原列号——它们是导航入口，
  不能翻走。
- 翻页按钮由 `PuzzleScreenHooks.tick()` 在打开创意栏时追加两个普通 `Button`（`<` / `>`），
  点击只改当前页号，不重建屏幕。
- `imageWidth`/`imageHeight` 是 `protected` 字段，用反射读一次后缓存（缺省 195/136）。

## 2. Minecraft Puzzle 模组菜单

**实现**：`neoforge-shim/.../client/gui/PuzzleModsScreen.java`，一个普通 `Screen` 子类：

- 数据源是 `ModList.get().getMods()`（即加载器真正启动的模组），每行显示名称 / id / **加载器** / 版本；
  加载器标签按生态着色（Fabric / NeoForge / Forge / Minecraft Puzzle）。
- 加载器名字由内核发布：`ModLoaderImpl` 在构造每个 `ModInfo` 前通过反射调
  `net.neoforged.fml.ModList.setLoader(modId, loader)`（内核不直接依赖 shim，反射失败时列表显示 `?`）。
  启动日志会打印 `[Puzzle] mod list knows the loader of N mod(s)` 便于确认。
- 支持输入筛选（id 或名称子串）、滚轮翻页、Esc / 「返回」回到上一屏。
- 「返回」按钮 + `isPauseScreen() == true`，从游戏内打开时世界照常暂停。

入口由 `PuzzleScreenHooks` 在 `TitleScreen` 与 `PauseScreen` 上追加一个右上角「模组」按钮。

## 3. 挂载方式

- `src/main/java/dev/puzzle/compat/MinecraftTickCompat.java`：在 `Minecraft.tick()` 头部插入
  `INVOKESTATIC PuzzleScreenHooks.tick()V`。每 tick 检查当前屏幕，需要时补按钮（用屏幕实例
  做幂等标记，屏幕重建后自然重新加）。
- `Screen.addRenderableWidget` 是 `protected`，跨包用反射调用一次并缓存 `Method`；
  调用失败只是没有按钮，不影响屏幕本身。

## 4. 为什么不用 NeoForge 的补丁类

`neoforge-21.1.264-client.jar` 里确实有打过补丁的 `CreativeModeInventoryScreen`，可以直接
overlay 字节码。但那份类依赖 NeoForge 的整套 `CreativeTabsScreenPage` / 搜索树 / tooltip 链路，
等于把 NeoForge 客户端也搬进来；而 Minecraft Puzzle 的原则是「Minecraft Puzzle 原生实现」，所以这里只重写了
坐标计算这一处，其余交给原版。

## 5. 验证

```bash
./build.sh
python3 tools/reference_check.py            # 11/11，其中 client / world 覆盖客户端启动与渲染
./pdt status                                # server/client 均 booted=True、failed=0
```

创意栏分页与模组菜单是交互功能，自动化场景只覆盖「客户端能起来、能进世界渲染」；
视觉与点击需要人工确认（打开创意栏看翻页箭头、点右上角「模组」）。

## 4. 诊断开关

| 开关 | 作用 |
| --- | --- |
| `-Dpuzzle.debug.creative=true` | 首次打开创意栏时把分页布局逐标签打印到日志（页号 / 行列 / 是否常驻）。 |
| `[Puzzle] mod list opened: N mod(s)` | 模组菜单打开时必打印，用于确认入口真的被点开。 |
| `[Puzzle] register event driver: start` / `fired register events for N registries ...` | 确认 NeoForge 注册事件有没有跑（Registrate 时代的方块/物品依赖它）。 |

> 构建脚本现在以「先写临时文件再 mv」的方式落盘 `build/puzzle.jar` 与根目录 `puzzle.jar`，
> `tools/scl_launch.py` 启动前会做一次 zip 完整性校验并拒绝半成品 jar —— 避免"构建过程中启动游戏"读到旧/坏 jar。

## 5. 资源包与创意栏分页（2026-11-28 收尾）

- 模组资源包默认开启（只挂 `CLIENT_RESOURCES`：贴图、模型、语言）；数据包（配方/战利品/世界生成）默认关闭，
  `-Dpuzzle.packs.data=true` 才把 `SERVER_DATA` 暴露出来——目前部分模组数据包在 1.21 解析失败会阻止进档。
- 创意栏翻页按钮按 NeoForge 布局：`<` 在 `(leftPos, topPos-50)`、`>` 在 `(leftPos+imageWidth-20, topPos-50)`，20×20，
  仅当页数 > 1 时出现；换页后若当前标签不在新页，自动选中新页第一个标签。
- 客户端入口点（Fabric `ClientModInitializer` / NeoForge client extension）在**首个客户端 tick** 派发，
  通过反射 `dev.puzzle.api.Puzzle.getLoader()` 取 loader（shim 看不到 `dev.puzzle` 实现类）。

## 6. 资源包开关（2026-11-29）

- 默认 **关闭**：`-Dpuzzle.packs=true` 才把模组 jar 作为客户端资源包加载。
- 原因：puzzleslib 系模组（visualworkbench / easymagic 等）通过 Fabric API 注册
  dynamic pack，其数据生成器调用 `net.minecraft.data.models.model.ModelTemplate`
  的私有方法（NeoForge 对这些 data 类是二进制补丁，不是 AT），在 Minecraft Puzzle 下抛
  `IllegalAccessError`。该异常发生在 `MultiPackResourceManager` 构造期，会让
  原版反复 rollback 资源包重载，表现为卡在加载界面。
- 已知影响：关闭后模组贴图/语言不加载（创意栏紫黑格）。修复方向：
  1) 给 data 类补 AT 或在 `ModelTemplate` 上加公开访问器；
  2) 在 `PackRepository` 层过滤掉 dynamic pack。

## 7. 实体/方块实体渲染器空 key

- `EntityRenderersDriver.install()` 写入 vanilla `PROVIDERS` 时过滤 `null` key/value。
  若干模组把未注册的 `EntityType`/`BlockEntityType` 交给渲染器事件（guardvillagers、
  create 系），否则 `createEntityRenderers` 抛 `null key in entry` 导致客户端渲染崩溃。

## 8. 资源包默认关闭的原因与开启方式

- 资源包机制本身已可用（`PuzzleModPacks` + `JarPackResources`），开启后 aether 等模组的贴图、模型与中文语言都能正常显示。
- 默认关闭的原因：NeoForge 的 `RegisterSpriteSourceTypesEvent` 尚未完整支持（见 §9），dynamictrees 的 `minecraft:atlases/blocks.json` 引用 `dynamictrees:thick_branch_rings` 时解析失败，原版会进入「重载失败 → 重试」循环。
- 手动开启：`-Dpuzzle.packs=true`（不要与 `-Dpuzzle.packs.data=true` 同时开，数据包解析仍有已知问题）。
- 已补：`net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent` shim + `SpriteSourcesDriver`（把注册项写入 `SpriteSources.TYPES`），以及扫描 `META-INF/*.accesswidener`（NeoForge 模组的 AW）。剩余缺口是 mod 注册入口依赖 NeoForge 的 mod-bus 注入点。

## 9. Changed: Port 支持进展

- `NeoForgeRegistryLoader`/`DeferredRegister` 已支持 mod 自定义注册表：`NewRegistryEvent` + `RegistryBuilder`（`maxId`/`onAdd`/`onBake`/`onClear`/`withIntrusiveHolders` 等），Changed 的 13 个自定义注册表已创建。
- `DeferredRegister` 增加注册表代理解包（`ForgeRegistry.delegate`）与最多 4 轮注册重试；Changed 注册条目从 152 条提升到 902 条，失败从 753 降到 8（剩余为流体/药锅类）。
- 模型层：NeoForge 的事件表 `RendererRegistry.LAYERS` 在资源重载时只合并了 334/539 条，Changed 的盔甲层供应商抛 `ClassCastException: CubeListBuilder cannot be cast to ...CubeListBuilderExtender`（依赖 NeoForge 对原版 `CubeListBuilder` 的二进制扩展）。
- 兜底：`EntityModelSetCompat` 对 `changed:*` 层注入标准人形骨架（head/body/arms/legs 等），避免 `No model for layer` 直接崩溃；完整外观仍需补齐 `CubeListBuilder` 扩展（未完成）。

## 10. 缺失模型部件的兜底

- `ModelPart.getChild` / `PartDefinition.getChild` 在部件名不存在时原版直接抛 `NoSuchElementException`，任何依赖 NeoForge 二进制扩展（如 Changed 的 `CubeListBuilderExtender`）的模型都会把客户端打崩。
- `ModelPartCompat` 在两处 `getChild` 入口注入 `ensureChild`：缺失时创建一个空部件（`ModelPart` 或 `PartDefinition`，空方块列表 + `PartPose.ZERO`）并缓存进 `children`，渲染继续以不可见部件进行。
- `EntityModelSetCompat` 保留「层完全缺失 → 标准人形骨架」的兜底；两者一起使 Changed 的盔甲层不再导致 `Rendering overlay` 崩溃。
- 验证：`python3 tools/reference_check.py` = 11/11；`./pdt matrix` = 358/0；`./pdt package` = 7983 KiB。

## 11. 创意栏内容刷新（NeoForge 事件驱动）

- NeoForge 的 tab 内容 = 生成器 + `BuildCreativeModeTabContentsEvent`；原版只在首次打开时构建并缓存。
- `CreativeTabGuard.refreshIfNeeded()`（客户端首个世界 tick）把每个 `CreativeModeTab.displayItems` 置空后用 `buildSafely` 重建：重建内部 fire 上面的内容事件，再落回字段；单个 tab 失败只填空列表，不影响其它 tab。
- 实测 75 个 tab 全部重建；Changed 的 items/entities/combat/clothing/music 页分别 192/87/29/16/16 项。
- 配套 shim：`DeferredRegister.getEntries()`、`BuildCreativeModeTabContentsEvent.getParameters()`、`ItemDisplayParameters.hasPermissions()`，以及 `PlayerEvent.StartTracking` / `MobEffectEvent.Remove` / `EntityEvent.Size` / `ArrowLooseEvent` / `ItemStackedOnOtherEvent` / `GetEnchantmentLevelEvent`。
- 已知仍缺（Dragon Survival 剩余）：`net.neoforged.neoforge.common.damagesource.DamageContainer`（含 Reduction/IReductionFunction）、`registries.datamaps.AdvancedDataMapType` / `DataMapValueMerger` 的完整语义。

## 11. 延迟实体类型的刷怪蛋

- 模组通常先注册物品（刷怪蛋）、后注册实体类型，于是 `DeferredSpawnEggItem` 在构造时拿到的 `EntityType` 是 `null`。原版 `SpawnEggItem.requiredFeatures()` 直接对 `defaultType` 调 `requiredFeatures()`，创意栏构建物品栈时就会 `NullPointerException`，整页被跳过。
- `neoforge-shim/.../common/DeferredSpawnEggItem` 改为每次访问都重新解析 supplier：
  - `requiredFeatures()`：类型仍为空时返回 `FeatureFlagSet.of()`；
  - 实体类型在注册完成后自动可用，无需额外刷新。
- 效果：龙之生存的创意栏从「整页为空」变为完整出物；这也是 NeoForge 对原版 `SpawnEggItem` 做二进制补丁的等价机制。

## 12. 资源包默认开启（最终状态）

§6 的「默认关闭」已被机制补齐后撤销，现在 **mod 资源包默认加载**（`-Dpuzzle.packs=false` 可关）。补齐的机制：

- `RegisterSpriteSourceTypesEvent` + `SpriteSourcesDriver`：把模组自定义 atlas 类型（如 dynamictrees 的 `thick_branch_rings`）写进 `SpriteSources.TYPES`；
- `RegisterColorHandlersEvent`（含 `ColorResolvers`）与 `ChunkDataEvent` 事件 shim，使 dynamictrees 等模组的客户端订阅类能整体注册成功；
- `DeferredSpawnEggItem` 每次读取都重新解析延迟实体类型（§11），避免创意栏在刷怪蛋上 NPE。

结果：龙之生存创意栏出现完整贴图与中文名/tooltip（`docs/shots/dragon-survival-tab.png`）；aether 等整合包同样带贴图。验证：矩阵 358/0（双端）、RIR 11/11、`dist/Puzzle-0.1.0.zip` 8413 KiB。

## 13. 方块物品与创意栏图标兜底（Round 30）

模组直接 `new BlockItem(block, props)` 时，vanilla 不会写 `Item.BY_BLOCK`（只有 `Items.registerBlock`
会），于是 `new ItemStack(block)` 拿到空气、整页方块被创意栏丢弃、tab 图标也可能为空。

- `BlockItemByBlockCompat`：在 `BlockItem.<init>` 的 RETURN 前插入 `Item.BY_BLOCK.put(block, this)`；
  验证方式为 `CompatPatches.apply` 后用 `javap` 确认字节数变化（14514 → 14546）。
- `CreativeTabIconCompat`：把 `CreativeModeTab.getIconItem()` 整体包进 try/catch，异常时返回
  `ItemStack.EMPTY`。registrate 的 `ItemProviderEntry` 条目为 null 时，渲染 tab 按钮会
  `NullPointerException` 并让整个创意界面崩溃（按 E 即崩）；现在只丢图标，界面正常打开。

验证：`-Dpuzzle.debug.creative.open=true -Dpuzzle.debug.creative.tab=changed:blocks` 探针开屏、翻页、
截图均不再崩溃（RUN=0）。

## 14. 延迟条目解析与创意栏占位填充（Round 31）

用户实测「按 E 会崩、拿/放物品也崩」后，定位到三类同源问题，全部按「降级 + 占位」原则修掉：

- **延迟条目在最后一次 flush 之后才初始化**：registrate / `DeferredRegister` 模组的类往往在创意栏
  生成器第一次被调用时才初始化，此时其条目已经过了注册窗口。`DeferredHolder.get()` 在解析失败时
  会再触发一次 `DeferredRegister.flushAll()`（`ThreadLocal` 防重入），把队列排空后重新查注册表。
- **搜索页集合不可比较**：NeoForge 的 `BuildCreativeModeTabContentsEvent.getSearchEntries()` 用
  `ObjectAVLTreeSet(contents)` 会因 `ItemStack` 不可比较抛 `ClassCastException`，改为
  `ObjectRBTreeSet` + `(item 名, 数量, identityHashCode)` 比较器。
- **事件 API 缺成员**：`EffectiveSide.get()` 的返回类型必须是 `net.neoforged.fml.LogicalSide`
  （`isClient()/isServer()` 一并补上）；`DeferredBlock` 实现 `ItemLike`；`TabContentsAcceptCompat`
  用 visitor 注入 `accept(ItemStack,TabVisibility)`、`insertFirst/insertBefore/insertAfter`、
  `getParentEntries()`（`TabVisibility` 是 protected 嵌套类型，只能字节码注入）。

`CreativeTabRefresher` 在建完每个 tab 后补两件事：先 fire `CreativeTabContentsDriver`，再对仍为空的
模组 tab 做**占位填充**——用该 tab 命名空间下的物品填满（最多 400 个，原版 tab 永不填充）。日志形如
`[Puzzle] creative tab placeholder (create): 202 item(s)`。

验证（用户在用的 Modrinth 实例，124 个 mod jar / 171 个模块）：
- `-Dpuzzle.debug.inv=true`：造 5 组 `ItemStack`、填满背包、开/关 `InventoryScreen` → RUN=0 不崩；
- `-Dpuzzle.debug.creative.open=true`：开创意栏、选中「机械动力」页、翻页、截图 → RUN=0，0 个 tab 崩溃；
- `-Dpuzzle.debug.creative=true` 日志：36 个 registrate 页由占位填充（create 202、aether 276），
  其余页正常生成；
- 回归：矩阵 server/client 358/0、issues 0、RIR 11/11、`dist/Puzzle-0.1.0.zip` 8019 KiB。

已知残留：占位填充用的是命名空间全量物品（含技术物品），不是模组精心排序的页；根因仍是部分
registrate 条目在生成器执行时尚未落进注册表。后续按 `-Dpuzzle.debug.creative` 的
`holder still null` 日志逐条定位（目前集中在 aether 的可选实体/数据组件）。

## 15. 渲染期崩溃与刷新路径统一（Round 32）

上一轮「按 E 不崩」只覆盖了创意栏**构建**阶段；用户拿/放物品、把物品放进格子后仍会崩，栈是
`com.simibubi.create.content.equipment.armor.BacktankUtil.maxAir` →
`ItemStack.getTagEnchantments()`。

- 原因：`getTagEnchantments()` 是 NeoForge 21.1 保留的 1.20.5 前旧名，vanilla 1.21.1 已改叫
  `getEnchantments()`；Create 6 / 附属在**物品条渲染**（`Item.getBarWidth`）里调用旧名，物品一旦
  进入创意栏/背包就 `NoSuchMethodError`。
- `ItemStackEnchantmentsCompat`：给 `ItemStack` 注入
  `public ItemEnchantments getTagEnchantments()`，方法体直接 `return this.getEnchantments();`
  （`ClassWriter.COMPUTE_MAXS`，只加方法不动原字节）。
- 另一处：`CreativeTabGuard.refreshIfNeeded()` 与 shim 的 `CreativeTabRefresher.clearCachedContents()`
  原本是两套刷新循环，后一套刚写完占位填充就被前一套清空。现在 guard 优先委托 shim 刷新器
  （`Class.forName("net.neoforged.neoforge.client.CreativeTabRefresher")`），只保留一套逻辑。

验证（用户在用的 Modrinth 实例，171 个模块）：
- 开创意栏、选中「机械动力」、翻页、开 `Puzzle 模组` 界面 → RUN=0，无崩溃；
- 日志：`compat: added ItemStack.getTagEnchantments()`、`creative tab skipped` 0、占位填充 36 页；
- 截图：`screenshots/2026-11-29_12.41.40.png`（创意栏带物品）、`.../12.41.41.png`（171/171 模组列表）。

## 16. registrate 晚注册回放（Round 33）

第 14/15 节把创意栏「不崩」解决了，但页内容是**占位**。根因（子代理 `registrate-root` 反编译确认）：

- registrate 的 `Registration.register(RegisterEvent)` 只把值写进**活的注册表**，从不回写 `DeferredHolder.value`；
  holders 是纯注册表查询。因此 regstrate 行只要在那次 `RegisterEvent` 里抛异常（或事件根本没送到），
  该条目就永久为 null，而它的 `onRegisterLate` 只记 `completedRegistrations`，**没有重放**。
- 本轮机制：`DeferredHolder.get()` 在 flush 后仍为空时，若自身是 registrate 条目，则反射拿到
  `owner.registrations` 表，找到 `getDelegate() == this` 的 `Registration`，用
  `MethodHandles.privateLookupIn(...)"register"(RegisterEvent)` 回放一次注册（`Registration` 是包私有内部类，
  普通反射会 `IllegalAccessException`）。失败时从 `LATE_ATTEMPTED` 移除，等兄弟条目补齐后再试。
- 配套：`RegisterEventDriver.rank()` 改为 NeoForge `GameData` 顺序（data_component_type → attribute →
  armor_material → block → item → 其它），避免构建 item/block 时引用尚未注册的组件/属性。
- 效果（用户实例）：日志出现 2762 条 `[Puzzle] late registration: ...`；创意栏空页 36 → 32；tab 构建失败
  36 → 26。仍为空的页继续由占位填充兜底。
- 残留定位：`com.simibubi.create.AllItems.BUILDERS`、`AllBlocks.LIT_BLAZE*` 仍为 null（`makeExclusionPredicate`
  一碰就 NPE，导致「机械动力」页只出 6 项）；`BlockEntityType$Builder.of` 类条目在兄弟方块未注册时仍失败，
  这些是下一轮的精确目标。

回归（本轮终态构建）：矩阵 server/client 358/0、issues 0、RIR 11/11、`dist/Puzzle-0.1.0.zip` 9.2 MB。

## §17 运行时补丁的类名形式（Round 31 复盘）

所有 `dev.puzzle.compat` 补丁在 `GameClassLoader.findClass` 中被调用时，`name` 参数是**点号形式**
（`net.minecraft.client.renderer.ItemBlockRenderTypes`），而 ASM 内部名是斜杠形式。历史上有三处
补丁把常量写成斜杠形式并与 `name` 直接比较，导致「日志打印已生效、字节却未变」：

- `NeoForgeVanillaMembersCompat`：`visitEnd` 分支永不命中 → `setRenderLayer` 仍报
  `NoSuchMethodError`（911 次）；离线 `PatchCheck`（斜杠名）却能看到方法被加上。
- `StaticAccessorCompat.appliesTo/patch`：`/mixin/`、`access` 判断全部失配 →
  railways 的 `@Invoker` 访问器保留 `AssertionError: Should have been replaced by Mixin!`
  （536 条注册失败）。

修法：统一 `String internal = name.replace('.', '/')` 后比较；`NeoForgeVanillaMembersCompat` 打印
`patch-out <class> <before>-><after>` 便于验证（`ItemBlockRenderTypes` 17612→17950、`methods=10`）。

## §18 实列回归（Round 31）

用户实例：`/Users/e4mc/Library/Application Support/ModrinthApp/meta/versions/1.21.1-puzzle/`
（171 个模块，124 个 jar；启动命令必须显式 `--mods "$INST/mods"`）。

- `-Dpuzzle.debug.creative.open=true -Dpuzzle.debug.creative=true`
  `-Dpuzzle.debug.creative.tab=create:base`：RUN=0，开创意栏不崩。
- 占位页 36 → 24，`creative tab rebuild failed` 36 → 18；`late registration:` 2762 条
  （registrate 晚注册回放生效）。
- 剩余失败集中在 `railways`（实例访问器 `AccessorBlockEntityType` 需要 Mixin 注入到
  `BlockEntityType`，当前未实现）、`copycats`（`CubeVoxelShape` 造型依赖 mixin）、
  `create_connected`。
- `BaseFlowingFluid$Source/Flowing` 改为具体类后，`createaddition:seed_oil_bucket` 的
  `InstantiationError` 消失。


## §19 Mixin 访问器接口的实例注入（Round 32）

mixin 的实例访问器（`@Mixin(X) interface A { @Accessor("field") T get(); @Invoker("m") T call(); }`）
在真实 Mixin 下由运行期把接口注入 `X` 并生成转发方法；Minecraft Puzzle 的 mixin 引擎不注入，于是模组
`(A) x` 强转失败（`ClassCastException`）或调用时 `AbstractMethodError`（copycats、railways、caffeine 等）。

实现：`dev.puzzle.compat.MixinAccessorRegistry` + `MixinAccessorInjection`

- bootstrap 时（`Bootstrap` 构造 `LaunchPlan` 之后、任何游戏类加载之前）扫描所有模组 jar 中
  名字含 `Accessor`/`Invoker`/`/mixin/` 且字节含 `org/spongepowered/asm/mixin/Mixin` 的类，
  解析 `@Mixin` 目标与 `@Accessor`/`@Invoker` 成员，得到 `target → binding[]`。
- 目标类加载时在 `visit()` 里追加接口、`visitEnd()` 里生成方法：
  getter `GETFIELD`、setter `PUTFIELD`、invoker `INVOKEVIRTUAL`；接口方法名与目标成员名必须分开
  （`@Accessor("field") T copycats$getShape()`：方法名用 `copycats$getShape`，字段用 `field`）。
- 过滤：`<init>`/`<clinit>`、静态访问器（由 `StaticAccessorCompat` 走 bridge）、含 `name(desc)`/`name:desc`
  的注解值（Lithium 的 `@Invoker("<init>")`、部分模组的全签名写法）必须清洗，否则
  `ClassFormatError: Illegal method/field name`。

实测（用户实例 171 模块）：注入 **270 个类**，`AbstractMethodError` 归零，copycats 的
`VoxelShapeAccessor` 强转恢复；`creative tab rebuild failed` 18、占位页 24。railways 仍有 537 条
`AccessorBlockEntityType.getValidBlocks()` 空指针——其 `CRBlockEntityTypes` 在本加载器下未注册
（独立问题，与访问器实现无关）。

## 20. 创意栏翻页：移植 Fabric API 的实现

用户要求"翻页照搬 Fabric"。Fabric 的分页在 `fabric-item-group-api-v1` 模块里（`fabric-api-0.116.17+1.21.1.jar` 内嵌 `META-INF/jars/fabric-item-group-api-v1-0.116.17.jar`），我们直接按它的语义重写了自己的实现，模组侧不需要装 Fabric API。

### 20.1 取到的 Fabric 语义
- `FabricCreativeGuiComponents.TABS_PER_PAGE = 10`；`getPageCount() = ceil((全部 tab 数 - 原版 tab 数) / 10)`。
- 14 个原版 tab（`building_blocks` … `inventory`）永远留在第 0 页，保持原有 row/column；其余 tab 按注册顺序编号：
  `page = index/10 + 1`、`row = (index%10)<5 ? 顶行 : 底行`、`column = (index%10)%5`。
- 翻页按钮：NEXT 在 `leftPos+181, topPos+4`，PREVIOUS 在 `leftPos+171, topPos+4`，尺寸 **10×12**，无附加页时隐藏。
- 不可见页的 tab 不渲染图标/提示、不可点击；切页后若当前选中 tab 不在本页，自动选中该页 column 最小的可见 tab。

### 20.2 我们的改动
- `neoforge-shim/src/net/neoforged/neoforge/client/gui/CreativeTabsPaging.java`：
  `PINNED` 列表（14 个原版 key）、`layout()` 按上面公式分配、`pageCount()`、`currentPage()` 首次访问时反射读 `selectedTab` 的页、`nextPage/previousPage` 改为夹紧到 `[0, pageCount-1]`、`selectFirstOnPage()` 改为 column 优先。
- `PuzzleScreenHooks`：两个按钮 bounds 改为 `(left+171, top+4, 10, 12)` / `(left+181, top+4, 10, 12)`。
- 差异：Fabric 用 `fabric:textures/gui/creative_buttons.png` 画箭头贴图，我们用原版按钮样式 + `<`/`>` 文本，避免引入 Fabric 的资源包；其余布局与切换逻辑一致。

### 20.3 验证
- 用户实例（171 个模块，60 个 tab）：`creative tabs: 60 tab(s), 6 page(s)`；第 0 页 14 个原版 tab；第 1 页 `aeroworks:main` + 9 个 aether 页；第 2 页起为其余模组。
- 截图：`docs/shots/fabric-paging-page0.png`（原版页 + 右上角翻页按钮）、`docs/shots/fabric-paging-page1.png`（模组页，行 5×2）。
- 回归：`./pdt matrix` server `loaded=358 failed=0` (30.5s)、client `loaded=358 failed=0` (121.0s)。
