# 兼容性体检（离线）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

`tools/compat_scan.py` 不启动游戏，直接扫描任意 mods 目录：

- 按元数据识别生态（`fabric.mod.json` / `neoforge.mods.toml` / `mods.toml`）；
- 抽取每个 class 对 `net/neoforged/`、`net/minecraftforge/`、`net/fabricmc/` 的引用；
- 与 Minecraft Puzzle 实际提供的类集合（`build/puzzle.jar` + 反混淆后的游戏 jar）比对，统计缺失。

```bash
python3 tools/compat_scan.py "/path/to/mods"
```

## 对当前 NeoForge 整合包的扫描结果（92 个 jar）

```
summary: {"neoforge": 86, "fabric": 5, "unknown": 1}
no missing API refs: 6/92
```

缺失引用最多的 API：

| 引用次数 | 缺失类 |
|---:|---|
| 3137 | `net/neoforged/neoforge/registries/DeferredHolder` |
| 2620 | `net/neoforged/neoforge/fluids/FluidStack` |
| 1311 | `net/neoforged/neoforge/network/handling/IPayloadContext` |
| 1228 | `net/neoforged/api/distmarker/Dist` |
| 991 | `net/neoforged/neoforge/items/IItemHandler` |
| 817 | `net/neoforged/neoforge/common/ModConfigSpec$Builder` |

## 本轮改进（可量化）

补齐高频缺失类后重新扫描：

| 指标 | 补齐前 | 补齐后 |
|---|---:|---:|
| 缺失 API 引用总数 | 41,077 | **19,563**（−52.4%） |
| 链接覆盖率 | — | **57.1%**（26,046/45,609） |
| 无缺失引用的 jar | 6/92 | 7/92 |
| 已提供的类 | — | `Dist`、`OnlyIn`、Deferred 家族、`ModConfigSpec`/`ModContainer`、`EventFactory`、`FluidStack`/`IFluidHandler`/`IItemHandler`/`ItemStackHandler`/`FluidTank`/`FluidType`、`BlockCapability`/`RegisterCapabilitiesEvent`/`ICapabilityProvider`、`PayloadRegistrar`/`RegisterPayloadHandlersEvent`/`IPayloadHandler`、`ModList`、`EventBusSubscriber`、`AttachmentType`、`DataMapType` |

"无缺失引用的 jar"没有变化，因为每个真实模组都同时引用几十个不同 API——这也说明兼容性是
**逐个模块收敛**的过程，而不是一次开关。

可以用预算模式把它变成防回退的门槛：

```bash
python3 tools/compat_scan.py "/path/to/mods" --max-missing=35000
```

## 结论（必须直说）

**"任何 mod 都能跑"不成立**，这份扫描就是证据：92 个 jar 里只有 6 个没有缺失 API 引用。
当前 Minecraft Puzzle 的 NeoForge 层只覆盖 `@Mod`、事件总线、`DeferredRegister`；真实整合包里常见的
`DeferredHolder`、`FluidStack`、`ModConfigSpec`、`IItemHandler`、Capability 都还没有实现。

因此现阶段的可运行范围是：

- **PulMod（Minecraft Puzzle 原生）模组**：完整；
- **Fabric 模组**：loader / lifecycle / 网络 / 注册表可用；Fabric API 的渲染、按键、Transfer 等模块缺失；
- **NeoForge 模组**：只覆盖"注册 + 事件"的最小面；大型模组会在链接期失败；
- **Forge 模组**：仅识别，不加载（此为 2026-11 扫描时状态；2026-12-18 起已进入最小闭环，见文末「Forge API 层最小闭环」）。

## 提升路径（按扫描结果排序）

1. `Dist` / `OnlyIn`（客户端侧注解，成本低、影响面大）
2. `DeferredHolder`（补全 DeferredRegister 的返回类型与语义）
3. `ModConfigSpec`（配置系统）
4. `FluidStack` / `IFluidHandler`、`IItemHandler`（能力层）
5. `IPayloadContext` / `PayloadRegistrar`（网络注册）
6. Capability 体系

每补一模块，重新跑 `tools/compat_scan.py` 就能看到"无缺失引用"的比例上升——这是可量化的兼容性指标。


## 混合实例最终状态（2026-11-21）

### 验证命令与结果

```bash
python3 tools/mod_matrix.py pack --loader mixed
# booted=True  loaded=218  failed=16

python3 tools/mod_matrix.py pack --loader mixed --client
# booted=True  loaded=199  failed=38

python3 tools/reference_check.py --only matrix-server,world
# 2/2 passed（world: joined the game + Loaded advancements）
```

### 默认隔离（均为外部不兼容）

| 模组 | 定性 |
|---|---|
| `owo-lib` | `@WrapOperation` 接收者类型与 1.21.1 不符（Reference2ObjectMap → DataComponentMap） |
| `RoughlyEnoughItems` | NeoForge 变体依赖 ForgeConfigAPIPort 内嵌 NeoForge 配置 API 的新方法 |
| `c2me` | `@Redirect` 接收者 Queue vs 1.21.1 的 LongSet |
| `lithium` | `ServerLevelAccessor` 接口注入在首个 tick 缺失导致崩溃 |

### 已知限制

- 客户端 Mixin 配置约 12 份被剪除，accessor 注入失效（Jade `ThemeHelper` 等）；
- 多人连接握手 `invalid packet`；单机 `quickPlay` 进世界正常；
- 剩余客户端失败 38、服务端 16，多为上述两类外部原因。

## 运行时兼容补丁清单（0.1.0）

所有补丁都在类加载时应用，模组文件保持不变。

| 类 | 作用 |
|---|---|
| `CompatPatches` | 统一补丁链（GameClassLoader 与 Mixin 服务共用） |
| `RegistryLateCompat` | 冻结注册表的迟到注册、字符串注册命名空间 |
| `LateRegistryBridge` | holder 复用/绑定、入侵式 holder、注册表索引维护 |
| `BlockHolderCompat` | `Block.builtInRegistryHolder()` 注册表反查与绑定 |
| `StaticAccessorCompat` | Fabric 静态 `@Accessor` / `@Invoker` 反射转发 |
| `VisibilityCompat` | 指定 vanilla 类的成员可见性 |
| `CreativeTabsCompat` | 创造栏字段可见性、重复位置容错 |
| `CreativeTabsCompat` / `RendererAccessCompat` | 渲染器注册可替换 |
| `FireBlockCompat` / `FireBlockBridge` | Fabric 火焰可燃接口 |
| `VoiceChatCompat` / `VoiceChatBridge` | VoiceChat 资源包仓库接口 |
| `DynamicRegistriesCompat` / `RecipeSerializerCompat` | 重复注册幂等 |
| `MoonlightCompat` / `MoonlightRegistryCompat` | 客户端资源包延迟、MapRegistry 重复容错 |
| `OwoMainCompat` / `OwoComponentCompat` | owo Quilt hook 与过期组件包装 |
| `LithiumCompat` | 失效注入裁剪 |
| `C2meCompat` / `JadeKeyCompat` / `JadeThemeCompat` | 定向适配 |
| `ConfigCompat` / `ConfigSpecCompat` | 配置冻结与新 API |
| `ClientPayloadCompat` | 客户端 payload 桥接 |


## 命令参数类型注册修复（2026-11）

症状：进入世界时 `Failed to decode packet 'clientbound/minecraft:commands'`，
`NegativeArraySizeException: -1`。

原因：NeoForge 模组通过 `ArgumentTypeInfos.registerByClass` 注册参数类型，但该类映射没有
对应 `BuiltInRegistries.COMMAND_ARGUMENT_TYPE` 条目，服务端序列化时写出参数类型 id `-1`，
客户端读到错位数据。

修复：
- `ArgumentTypeInfosCompat` 为原版类补上 `registerByClass` 入口；
- `ArgumentTypeCompat.repair()` 在 `BuiltInRegistries.bootStrap` 末尾把缺失的映射补注册进
  命令参数类型注册表；
- 诊断开关：`-Dpuzzle.debug.commands=true`（打印节点/参数类型解码信息）。

## Forge API 层最小闭环（2026-12-18，M4.1）

Forge 50+（1.20.6 起）运行时使用 Mojmap，1.21.1 Forge 模组与 Puzzle 运行的游戏命名空间一致，
因此不需要重映射：`ForgeAdapter` 读取 `META-INF/mods.toml`，扫描 `@Mod` / `@Mod.EventBusSubscriber`，
由 `forge-shim` 提供 `net.minecraftforge.*` 最小 API。

当前**已提供**（可按真实模组签名编译、在加载期被调用）：

| 模块 | 类 |
|---|---|
| 事件总线 | `eventbus.api.IEventBus` / `Event` / `EventPriority` / `GenericEvent` / `@SubscribeEvent` / `IEventListener`，`eventbus.EventBus`（同步实现） |
| 模组上下文 | `fml.common.Mod`（含 `@EventBusSubscriber`）、`fml.ModContainer`、`fml.ModList`、`fml.ModLoadingContext`、`fml.javafmlmod.FMLJavaModLoadingContext`、`common.MinecraftForge.EVENT_BUS` |
| 生命周期事件 | `FMLCommonSetupEvent`、`FMLClientSetupEvent`、`FMLDedicatedServerSetupEvent`、`InterModEnqueueEvent`、`InterModProcessEvent`、`FMLLoadCompleteEvent`（`enqueueWork` 同步执行） |
| 服务器事件 | `ServerAboutToStartEvent`、`ServerStartingEvent`、`ServerStartedEvent`、`ServerStoppingEvent`、`ServerStoppedEvent` |
| 注册表 | `ForgeRegistries`（24 个常用 `IForgeRegistry` + `Keys`）、`IForgeRegistry`、`DeferredRegister`、`RegistryObject`、`RegisterEvent` |

当前**未提供**（真实 Forge 模组链接期会因此失败）：Capability 体系、`SimpleChannel` 网络、
`ForgeConfigSpec`、数据组件/附件、`ForgeEventFactory`、客户端注册事件（`RegisterClientExtensionsEvent` 等），
以及 `net.minecraftforge.*` 的其余包。

冒烟验证（`forge-demo`，`modId=forgedemo`）：服务端 `Done (3.559s)`、客户端离屏到标题界面，0 ERROR；
`ForgeRegisterEventDriver` 对 90 个注册表投递 90 次，`forgedemo:puzzle_forge_item` 注册成功，
模组总线 `FMLCommonSetupEvent` / `FMLLoadCompleteEvent` 与游戏总线 `ServerStartedEvent`（监听器与静态订阅两条路径）均有输出。

### Forge 真实模组验证（Mouse Tweaks 2.26，2026-12-18）

首个真实 Forge 1.21.1 模组验收样本 `MouseTweaks-forge-mc1.21-2.26.jar`（仅放在本机 `matrix/forge/mods`，不入库）：
服务端识别 `clientSideOnly=true` 并跳过（`Done (1.152s)!`，0 ERROR）；客户端离屏完整加载并到达标题界面
（`title screen reached at tick 35`，0 ERROR），模组生成 `run-test/config/MouseTweaks.cfg`。

本轮为真实模组补齐的能力：

- `ForgeAdapter`：读取 `META-INF/MANIFEST.MF` 折行展开后的 `MixinConfigs`（旧式 ForgeGradle mixin 声明）；顶层标量只取首个 `[[block]]` 前；
  支持未加引号的 `clientSideOnly=true`；`${file.jarVersion}` 用 `Implementation-Version` 替换；
- `clientSideOnly` 模组：客户端延迟到 `Minecraft.<init>` 的 `ClientInit` → `ModLoaderImpl.initializeClient()` 构造并发 `clientSubscriber`，
  构造后由 `ForgeLifecycleDriver.fireLate(container)` 补发 FML 早段事件；服务端清空入口点与 mixin 并输出 warning；
- `net.minecraftforge.client.event.ScreenEvent`：`MouseButtonPressed` / `MouseButtonReleased` / `MouseDragged` / `MouseScrolled` 及 Pre/Post
  （Pre 带 `@Cancelable`）；`Event.isCancelable()` 依据 `@Cancelable` 注解自动判定；
- 屏幕输入注入：`ForgeScreenInputMixin`（`AbstractContainerScreen`）+ `ForgeContainerInputMixin`（接口 mixin `ContainerEventHandler`）
  → `ForgeScreenEvents`，`ThreadLocal` 防止 `super` 嵌套重复派发，Pre 取消后不触发 Post；调试开关 `-Dpuzzle.debug.forge.screen=true`；
- `MinecraftForge.registerConfigScreen(Function)` / `registerConfigScreen(BiFunction)`（记录到 `CONFIG_SCREENS`，暂不实际渲染配置屏）。

### Forge 兼容第二批验证（五模组矩阵，2026-12-18）

在 Mouse Tweaks 基础上新增四个真实 Forge 1.21.1 模组样本（`matrix/forge/mods`，不入库）：`guiscalekeys-forge-1.21.1-1.0.0.1.jar`、`tagtooltips-forge-1.21.1-1.2.0.jar`、`1.21.1-macrokeybinds-1.3.1.jar`、`DayCount-1.6.2-Forge-mc1.21.jar`。

- 离屏客户端五模组同时加载：全部识别并构造；DayCount 配置 `accepted Forge config daycount-client.toml` → `loaded ... for daycount (CLIENT, corrections=12)` → `Loading daycount client config`；按键注册输出 `key.daycount.day_count`、`key.guiscalekeys.decrease_scale` / `increase_scale`、`key.com.thomas7520.macrokeybinds.openoptions.desc`、`key.tagtooltips.show_tag_tooltip`；`ForgeScreenKeyMixin` / `ForgeKeyboardHandlerMixin` / `ForgeMouseHandlerMixin` 注入成功；`title screen reached at tick 35`，0 ERROR / 0 Exception。
- 服务端：`tagtooltips` / `mousetweaks` 识别 `clientSideOnly` 并跳过，其余三个正常加载，`Done (1.121s)!`，0 ERROR。
- 本轮补齐：EventBus 优先级 / `receiveCanceled` / `unregister` / `BusBuilder`；`ForgeConfigSpec` + `ModConfigEvent` + `ModLoadingContext.registerConfig`；`InputEvent` / `ClientPlayerNetworkEvent` / `KeyModifier` / `IKeyConflictContext` + `ForgeKeyboardHandlerMixin` / `ForgeMouseHandlerMixin`；`ScreenEvent.KeyPressed/KeyReleased` + `ForgeScreenKeyMixin`；`TickEvent.ClientTickEvent`（`ClientTickBridge`）；`RegisterKeyMappingsEvent`；`DistExecutor` / `InterModComms` / `FMLEnvironment` / `FMLPaths` / `FMLConfig` / `FMLLoader`；`ModList` 对象查询与 `ForgeAdapter` 多 `[[mods]]`；`KeyMappingCompat` 补 Forge 构造描述符解决 DayCount 的 `NoSuchMethodError`。
- 已知缺口：`CoordinatesDisplay-forge-13.2.0.jar` 依赖外置库 BoxLib（`dev.boxadactle.boxlib.gui.config.BOptionScreen`），暂移出独立矩阵；`RenderTooltipEvent.GatherComponents`、`CustomizeGuiOverlayEvent.Chat`、`BuildCreativeModeTabContentsEvent` 仅类形状、尚无触发桥；`Server/Level/PlayerTickEvent` 与其余通用事件待接桥。

### Forge 兼容第三批（事件桥 + 渲染期事件 + 六模组矩阵，2026-12-18）

- 服务端事件已接：`ServerTickEvent` / `LevelTickEvent` / `PlayerTickEvent`、`PlayerLoggedIn/Out`、`LivingHurt` / `LivingDeath`、`BlockEvent.BreakEvent`（取消即拒绝破坏）、`RegisterCommandsEvent`、`TagsUpdatedEvent`。
- 客户端渲染期事件已接：`RenderTooltipEvent.GatherComponents`、`CustomizeGuiOverlayEvent.Chat`、`ScreenEvent.Init.Post`；配合既有 `RegisterKeyMappingsEvent` 与 `InputEvent` 形成完整客户端事件面。
- 创造模式标签页：`BuildCreativeModeTabContentsEvent` 真正触发。
- 关键时序修复：客户端侧所有 Forge 模组改为在 `Minecraft.<init>` 构造（对齐真实 Forge），`CoordinatesDisplay` / `BoxLib` 因此可正常初始化；服务端时序不变。
- vanilla 侧补方法：`BucketItem.getFluid()`、`EntityType.getTags()`（Forge 用 AT 加的方法，Puzzle 用运行时补丁提供）。
- 矩阵：MouseTweaks / GuiScaleKeys / TagTooltips / MacroKeybinds / DayCount / CoordinatesDisplay(+BoxLib) 六模组，服务端 `Done (1.328s)!`、客户端 `title screen reached at tick 37`、0 ERROR。
- 已知限制：`PlayerTickEvent` 与创造标签页刷新需玩家进服才能覆盖；`RegisterClientCommandsEvent` 仅形状；`CoordinatesDisplay` 未声明 `clientSideOnly`，专用服务端构造期仍会失败（Puzzle 记录并继续，不致命）。

### Forge 兼容 rebase 复验与剩余缺口（PR #4，2026-12-18 晚）

- 与上游 `main` `fd86407`（含 `f278e7d` MixinExtras locals / refmap / engine bootstrap 修复）合并后重新构建复验：服务端 `Done (1.236s)!`，0 ERROR；离屏客户端六模组 + BoxLib 全部构造、13 个按键注册、标题屏 tick 45，0 ERROR，无回归。对外贡献：PR `SodiumMC/Minecraft-Puzzle#4`（已合并）。
- 剩余缺口汇总：进服场景事件（`PlayerTickEvent` / `PlayerInteractEvent` / `BlockEvent.PlaceEvent` / 创造标签页刷新 / `ClientPacketListenerMixin` 进世界 `connection` 影子字段）；形状桩与桥接不全（`RegisterClientCommandsEvent` 触发桥、tooltip `Either.right` 回写、Chat 覆盖层标题屏渲染、`enqueueWork` 队列化）；未接事件（`LivingDamageEvent` / `LootTableLoadEvent` / `AttachCapabilitiesEvent` / `ScreenEvent.Opening` / `ScreenEvent.Render` / `EntityRenderersEvent` / `RenderGuiOverlayEvent` / `RenderLevelStageEvent` 等）；能力 / 网络 / 流体整块空白；`DeferredRegister` 动态注册语义。完整清单与备注见 `docs/FORGE_COMPAT.md` §7。

### Forge 兼容第四批（玩法事件形状 + 屏幕/渲染接桥 + 总线/注册语义，2026-12-18 晚）

- **已接桥**：`LivingDamageEvent`（`hurt` 头部与 `LivingHurtEvent` 并列，改量/取消回写）；`ScreenEvent.Opening`（`Minecraft.setScreen` HEAD，取消阻止开屏）与 `ScreenEvent.Render.Pre/Post`（`Screen.render` HEAD/RETURN），新增 mixin `ForgeScreenOpenMixin` / `ForgeScreenRenderMixin`。
- **总线/注册语义**：`@Cancelable` / `@HasResult` 沿父类链识别（`ClassValue` 缓存），`Event.HasResult` 改为内嵌注解；`enqueueWork` 入 vanilla 客户端任务队列（渲染线程/服务端内联，`CompletableFuture` 完成/异常）；`DeferredRegister.register(bus)` 监听 `RegisterEvent` 逐条注册，`flushAll` 兜底。
- **形状桩（未派发 Forge 监听器）**：`LootTableLoadEvent`、`AttachCapabilitiesEvent`、`BlockEvent.EntityPlaceEvent`/`EntityMultiPlaceEvent`、`PlayerInteractEvent` 各内部类；`RegisterMenuScreensEvent`、`RegisterColorHandlersEvent`、`EntityRenderersEvent`、`RenderGuiOverlayEvent`、`RenderLevelStageEvent`、`RegisterClientReloadListenersEvent`、`RegisterParticleProvidersEvent`。
- **验证**：统一构建 EXIT=0；服务端六模组 + BoxLib `Done (1.188s)!`，0 ERROR（仅 `CoordinatesDisplay` 专用服务端已知 NPE，非致命）；离屏客户端六模组 + BoxLib 全部构造、13 个按键注册、两个新 mixin 注入成功，`title screen reached at tick 35`，0 ERROR；F1 验收与配置读取无回归。
- **仍空白**：能力/网络/流体/物品处理整块；形状桩事件尚未 post 到 Forge mod bus；`Opening` 屏幕替换回写、tooltip `Either.right` 回写未做；`DeferredRegister` 动态/数据包阶段注册不支持。

### Forge 兼容第五批：客户端注册事件派发 + 交互/战利品触发点 + 总线取消语义（2026-12-18 晚）

- **客户端注册事件 post 到 Forge mod bus**：`postClientSetup` 在 `RegisterKeyMappingsEvent` 之后、`FMLClientSetupEvent` 之前派发 `RegisterColorHandlersEvent.Block/Item/ColorResolvers`、`RegisterParticleProvidersEvent`、`RegisterMenuScreensEvent`、`EntityRenderersEvent.RegisterLayerDefinitions/RegisterRenderers/AddLayers`、`RegisterClientReloadListenersEvent`；`Minecraft` 实例与私有字段反射读取 null 安全。
- **玩法交互/战利品补丁**：`ForgePlayInteractCompat`（`Player#interactOn` → `EntityInteract`；`Entity#interactAt` / `ArmorStand#interactAt` → `EntityInteractSpecific`）、`ForgePlayLeftClickCompat`（`handleBlockBreakAction` → `LeftClickBlock`）、`ForgePlayLootTableCompat`（`deserialize` 返回前交桥，取消丢弃/替换回写），登记进 `CompatPatches.stages`。
- **总线取消语义**：`setCanceled` 对不可取消事件抛 `UnsupportedOperationException`、MONITOR 后抛 `IllegalStateException`；总线按优先级单调盖戳 `phase`；`setPhase` 拒 null、回溯抛 `IllegalArgumentException`。`ModList` 补 5 个 forgespi 形状桩；`RegisterEvent.getForgeRegistry()` 保留 null 占位。
- **字节码口径**：交互/左键补丁为布尔取消 + 固定 `FAIL` + `ClassWriter(0)` + `F_SAME` 帧，不新增局部（`FrameSafeWriter` + COMPUTE_FRAMES 不接纳新局部）。
- **验证**：统一构建 EXIT=0；服务端六模组 + BoxLib `Done (1.361s)!`，0 ERROR（仅 `CoordinatesDisplay` 专用服务端已知 NPE，不变）；三个新 compat 补丁加载期干净落表，无 `VerifyError` / `NegativeArraySizeException` / `NoClassDef` / `NoSuchMethod` / `NoSuchField`；离屏客户端六模组 + BoxLib 全部构造、注册事件 post、实体渲染器事件逐家派发、13 个按键注册，F1 探针全部在跑，`title screen reached at tick 41`，0 ERROR。
- **仍空白/限制**：交互事件按决策固定 `FAIL`，不接 `cancellationResult` 三态映射（理由见 `FORGE_COMPAT.md` §1.3）；`RightClickEmpty`、`AttachCapabilitiesEvent`、`BlockEvent.EntityPlaceEvent` 仍类形状；`RenderGuiOverlayEvent` / `RenderLevelStageEvent` / `RegisterClientCommandsEvent` 未接；能力/网络/流体/物品处理整块。

### 真实 Fabric API 共存与 Lithium 字段补丁（2026-12-20 晚）

- **问题**：puzzle.jar 自动生成的 Fabric API 空桩优先级高于嵌套的真实模块，`fabric-api-0.116.12+1.21.1.jar` 启动时先后触发 `RegistryEntryAddedCallback` 的 `NoSuchMethodError`、`CommonLifecycleEvents.TAGS_LOADED` 与 `ResourceCondition.CODEC` 缺失；Lithium / C2ME 则需要 `ChunkHolder.currentlyLoading`，原版 Mojmap 没有该字段。
- **修复**：将手写 `ListenableRegistry` 改为可用的事件桥接，新增 `RegistryEntryAddedCallback`、`RegistryIdRemapCallback`、`RegistryAttribute`、`RegistryAttributeHolder`、`FabricRegistry`、`CommonLifecycleEvents` 六个手写 shim，并从生成桩与 `puzzle-stubs.json` 移除对应空桩；`ClasspathBuilder` 把 shim jar 放到模组与嵌套模块之后，`GameClassLoader` 仅对网络与 `ArgumentTypeRegistry` 保留 shim 优先。新增 `ChunkHolderCompat` 注入 `currentlyLoading` 字段。
- **验证**：27 个三加载器混合模组加真实 `fabric-api-0.116.12+1.21.1.jar` 专用服务端启动到 `Done (28.879s)! For help`，无 Fabric API 字段 / 方法缺失错误；仅 Lithium 包日志确认 `[Puzzle] compat: added ChunkHolder.currentlyLoading` 且继续初始化，未再出现 `NoSuchFieldError`。C2ME 尚未单独实测。
- **限制**：`run-mixed-3way` 里 `framedblocks` Mixin 注入失败、`mechanicals` 缺 `net/createmod/catnip/lang/Lang` 等仍是无害警告；`gen_shims.py --eco fabric` 需要 `.puzzle-cache/refs/fabric-api-0.116.7+1.21.1.jar` 才能重生成，缺失时会清空 `src-gen`。
