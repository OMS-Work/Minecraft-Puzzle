# Changelog

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍是早期开发中的原型，功能不完整、已知问题较多，请勿用于日常游玩。以下为开发过程快照，部分数字/结论已过期；最新状态见 README 与 docs/MATRIX.md。

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

## 未发布（Unreleased）

### 2026-12-26 · 全量包进世界与客户端兼容修复

- 修复全量 123 模组客户端包启动/进世界链路：mixin 目标类应用 AccessWidener、mixin 失败归因与隔离重试、资源重载/标题界面超时、QuickPlay 进存档、模型烘焙与贴图缺失等。
- 新增/补齐大量运行期 shim：`BlockGeometryBakingContext`、`BlockModel.customData`、`ClientHooks` 几何/渲染钩子、`ModelDataManager`、`AuxiliaryLightManager`、`IClientFluidTypeExtensions`、`AbstractWidget` 前景色 API、`IQuadTransformer`、`EntityFluidCompat`、`PlayerDigSpeedCompat`、`FabricResourcePackProfileCompat`、`NetworkRegistry`、配置与 payload API。
- 移除进世界调试用临时 `QuickPlayDebugCompat`；全量测试改用 `/tmp/qp-long.txt` 长时间挂机脚本。
- 验证：`build.sh` EXIT 0；`kernel_gate.sh` EXIT 0（需设置 `PUZZLE_META` / `PUZZLE_VERSION_JSON`）；`pdt audit` 0 problems；全量包 devkit `full42` 进世界稳定运行 120 秒 + `full43` 30 秒复测 PASS，正常草地/物品贴图（详见 `docs/HANDOVER.md` 顶部批次记录与 `docs/PROGRESS.md`）。

### 2026-12-20 晚 · 主线稳定性修复

- **PowerShell 入口**：`puzzle.ps1` 自动把首个非启动器参数归入游戏参数，修复 PowerShell 丢弃裸 `--` 后游戏参数被忽略的问题（`c43c789`）。
- **JDK 选择**：`Find-PuzzleJdk` / `puzzle_find_jdk` 优先显式 `PUZZLE_JAVA_HOME` / `JAVA_HOME`；未指定时启动器和构建优先主版本恰为 21 的 JDK，否则退回最高 >=21（`2c36dbc`）。
- **真实 Fabric API 共存**：手写 `ListenableRegistry`、`RegistryEntryAddedCallback`、`RegistryIdRemapCallback`、`RegistryAttribute`、`RegistryAttributeHolder`、`FabricRegistry`、`CommonLifecycleEvents`，删除对应 6 个生成空桩并更新 `puzzle-stubs.json`（`e56acbd`）；`ClasspathBuilder` 将 shim 放到模组与嵌套模块之后，`GameClassLoader` 仅对网络与 `ArgumentTypeRegistry` 保留 shim 优先（`fdfcba8`）。
- **Lithium 兼容**：新增 `ChunkHolderCompat` 注入 `ChunkHolder.currentlyLoading`（`6671955`）。
- **验证**：`build.ps1` EXIT 0；27 模组三加载器包加 `fabric-api-0.116.12+1.21.1.jar` 专用服务端 `Done (28.879s)! For help`，无 Fabric API 字段 / 方法缺失；Lithium 最小包确认字段补丁生效且无 `NoSuchFieldError`。C2ME 未单独实测；`framedblocks` Mixin 注入失败与 `mechanicals` 缺 `catnip` 仍为非致命警告。

### Forge 长尾块上游同步（2026-12-20，PR 分支 `longtail/forge`）

- **分支与合并**：从 `forge-compat-p4-round6` @ `693e7c1` 新建独立 worktree `E:\Minecraft-Puzzle-wt\forge-pr` / 分支 `longtail/forge`，合并 `upstream/main` @ `266b771`（已含 PR #15：L0/L3/L1、`EventBridgeRules`、`gen_shims.py` / `src-gen` / `StubTracker`、`probe-eventbridge`、加载器扩展与 Apache-2.0 许可）。`git diff --stat upstream/main..HEAD` 仅含 Forge 长尾块相关的 191 个文件，无旧谱系噪声。
- **冲突与语义合并**：非 Forge delta 冲突（含旧谱系大范围头注释差异）取 `upstream/main`；50 个与 Forge delta 相交的冲突文件逐个语义合并——`GameClassLoader` 取上游最新（外部 transformer、`puzzle.plus.stubRemoved`）并保留 `ClientOnlyClassGuard` 跳过/降级挂点；`AccessWidener` 取上游最新（Quilt `access_widener`、`classTweaker` v1/v2 头、`transitive-*`）并接入 `AtSrgMapper` SRG→Mojmap 映射；`CompatPatches` 保留上游 `EventBridgeRules` 并加入 `AttachmentNbtHookCompat` / `ConfigPhaseCompat` / `BoxLibClientCompat`，删除被 PR #15 取代的 4 个旧 compat 类（`ForgePlayInteractCompat`、`ForgePlayLeftClickCompat`、`ForgePlayRightClickEmptyCompat`、`ForgeXpEventCompat`），不重新带回引用；`tools/kernel_gate.sh` 保留上游 `EventBridgeRuleSelfTest` / `StubTrackerSelfTest` 并登记全部 Forge 长尾自测；`tools/reference_check.py` 保留上游 `[Puzzle] client-ready` / `_version_json_args`，同时保留 ForgeDemo、network-version 与渲染探针期望。
- **许可证**：Forge delta 内 169 个仍带旧头的文件（`forge-shim/src` 等 Java、脚本、文档）统一改写为 Apache-2.0 + WIP 头；`git diff upstream/main..HEAD` 中无旧许可证头残留（仅上游既有的历史说明文件保持原样）。
- **最终门禁（合并树）**：`./build.sh` EXIT 0；`./tools/kernel_gate.sh` **1011 checks / 0 failed**（pipeline 36、patch-rules 35、event-bridge 40、stub-tracker 10、mapping 44、family 169、at-srg 34、registry 108、attachment 122、network 44、payload-channel 41、config 33、config-socket 13、reload 4、fluid-item-handler 158、eventbus-semantics 28、architectury-support 55、client-only-guard 14、bookshelf-shim 23）；conformance `build` compiled=9 → `run --port 27416` pass → `verify` **9/9 PASS**（含 `probe-eventbridge`）；`./pdt issues --fail-on P0` EXIT 0；`./pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）。
- **最终矩阵**：在合并树复跑 Tier B 23 样本专用服务端矩阵（runner 端口 28200+），写入 `conformance/matrix-report.json` 的 `tier_b_round12_forge`：`entered_world` 23/23，success 17，skipped 6，failed 0（样本名单见 `docs/FORGE_COMPAT.md` §7.6；仅专用服务端、无玩家进服交互、样本级探针 N/A）。
- **收尾文档**：主检出 5 个已修改文档（`README.md`、`docs/CHANGELOG.md`、`docs/FORGE_COMPAT.md`、`docs/HANDOVER.md`、`docs/ROADMAP.md`）与 4 个未跟踪文档（`docs/LOADER_FEATURES.md`、`docs/LONGTAIL_FORGE_W0.md`、`docs/LONGTAIL_NONFORGE_ISOLATION.md`、`docs/LONGTAIL_PLAN.md`）及 `docs/longtail/` 9 份证据一并审阅入库；同步修正 `LOADER_FEATURES` 旧判定（合并上游后为 12 已有/等价、4 半有、1 没有/不建议 1:1）与 `LONGTAIL_PLAN` / `LONGTAIL_NONFORGE_ISOLATION` 中「PR #15 未合入」的旧口径。

### 长尾文档（随上游同步收尾）

- 更新 `docs/LOADER_FEATURES.md`（17 项加载器扩展机制，以合并后代码重新复核）；`docs/LONGTAIL_PLAN.md` / `docs/LONGTAIL_FORGE_W0.md` / `docs/LONGTAIL_NONFORGE_ISOLATION.md` 与 `docs/longtail/*-evidence.md` 记录 Forge 长尾块收尾、round10→round12 矩阵证据与诚实限制。

### Forge API 层最小闭环（M4.1）

- `ForgeAdapter`：完整读取 `META-INF/mods.toml`（`modLoader` / `[[mods]]` / `[[dependencies.x]]` / `[[mixins]]`），扫描 `@Mod`、`@Mod.EventBusSubscriber`（`modid` / `bus` / client-only）与 `@OnlyIn(Dist.CLIENT)`；`modLoader` 非 javafml/lowcodefml 时明确拒绝。Forge 50+ 运行时即 Mojmap，1.21.1 Forge 模组无需重映射。
- 新增 `forge-shim/`：`net.minecraftforge.eventbus.api`（`IEventBus` / `EventBus` / `Event` / `@SubscribeEvent` …，`addListener(Consumer)` 用 TypeResolver 还原事件类型）、`net.minecraftforge.fml`（`@Mod`、`ModContainer`、`ModList`、`FMLJavaModLoadingContext`）、FML 生命周期事件、服务器生命周期事件、`ForgeRegistries` / `IForgeRegistry` / `DeferredRegister` / `RegistryObject` / `RegisterEvent`。
- 加载链路：`GameClassLoader` 把 `net.minecraftforge.` 纳入 local-first；`ModLoaderImpl` 对 `Platform.FORGE` 走 `ForgeLoaderSupport`（每模组独立事件总线、构造器注入 `IEventBus` / `ModContainer` / `FMLJavaModLoadingContext` / `Dist`、`@Mod.EventBusSubscriber` 静态订阅）；`RegistryBootstrapBridge` 驱动 `ForgeRegisterEventDriver` 与 `ForgeLifecycleDriver`；`FabricLifecycleHooks` 把服务器生命周期转发到 `MinecraftForge.EVENT_BUS`；`Bootstrap.fireClientSetup` 触发 `FMLClientSetupEvent`。
- 新增 `forge-demo/`（`modId=forgedemo`）：`DeferredRegister` 注册物品 + `FMLCommonSetupEvent` / `FMLLoadCompleteEvent` 模组总线监听 + `MinecraftForge.EVENT_BUS` 监听 `ServerStartedEvent`，在服务端与客户端离屏冒烟中均验证通过（0 ERROR）。
- `Launch`：客户端主类替换新增 `cpw.mods.bootstraplauncher.` / `cpw.mods.modlauncher.` 前缀，NeoForge/Forge 合并版版本 json 可直接启动不再需要改 `mainClass`。

### Forge 真实模组兼容：Mouse Tweaks 2.26（首个真实样本）

- `ForgeAdapter`：读取 `META-INF/MANIFEST.MF`（折行展开）把 `MixinConfigs` 并入 mixin 配置列表；顶层标量只取首个 `[[block]]` 之前；支持未加引号的 `clientSideOnly=true`；`${file.jarVersion}` 用 `Implementation-Version` 替换（缺省 `0.0NONE`）。
- `clientSideOnly` 模组：服务端清空入口点与 mixin 并输出 warning；客户端延迟到 `Minecraft.<init>` 的 `ClientInit` → `ModLoaderImpl.initializeClient()` 再构造，订阅者合并为 `clientSubscriber` 同批注册，构造后由 `ForgeLifecycleDriver.fireLate(container)` 补发 FML 早段生命周期事件。
- 新增 `net.minecraftforge.client.event.ScreenEvent`（`MouseButtonPressed` / `MouseButtonReleased` / `MouseDragged` / `MouseScrolled` 及 Pre/Post，Pre 带 `@Cancelable`）；`Event.isCancelable()` 按 `@Cancelable` 注解自动判定；`MinecraftForge.registerConfigScreen(Function/BiFunction)` 接收配置屏工厂。
- 屏幕输入桥：新增 `ForgeScreenEvents` 与客户端 mixin `ForgeScreenInputMixin`（`AbstractContainerScreen`）、接口 mixin `ForgeContainerInputMixin`（`ContainerEventHandler`），`ThreadLocal` 防 `super` 嵌套重复派发，Pre 取消后不触发 Post；调试开关 `-Dpuzzle.debug.forge.screen=true`。
- 验证：Mouse Tweaks 2.26 服务端 `clientSideOnly -> skipped` + `Done (1.152s)!`；客户端离屏加载 mixin、生成 `run-test/config/MouseTweaks.cfg`、`fired late forge lifecycle events for mousetweaks`、`title screen reached at tick 35`，0 ERROR。
- 新增 `docs/FORGE_COMPAT.md`（兼容方案：现状、架构、API 分层 P0–P4、里程碑 F0–F5、风险与下一步）；`tools/pdt-go/audit.go` 的 `extraRoots` 加入 `forge-shim/src`。

### Forge 兼容第二批：EventBus 语义、配置层、客户端输入与五模组矩阵

- **EventBus**：监听器带 `priority` / `receiveCanceled` / owner，按 `HIGHEST → ... → MONITOR` 派发；事件取消后仅 `receiveCanceled=true` 的监听器继续；`@SubscribeEvent` 属性生效；`unregister(Object)` 按 owner 移除；新增 `BusBuilder` / `IEventExceptionHandler`。
- **FML API**：新增 `DistExecutor`（SafeSupplier/SafeRunnable/SafeCallable/SafeReferent）、`InterModComms`、`IExtensionPoint.DisplayTest`、`LogicalSide`、`FMLEnvironment`、`FMLPaths`、`FMLConfig`、`FMLLoader`、`IConfigSpec`、`ModConfigEvent`、`ForgeConfigSpec`（NightConfig 3.8.1）与 `ModLoadingContext.registerConfig / registerExtensionPoint`；`ForgeLifecycleDriver` 加载 `config/<modid>-<type>.toml` 并投递 `ModConfigEvent`。
- **ForgeConfigSpec**：`Builder.define / defineInRange / defineList / comment / translation / push / pop / build / configure` 与 Boolean/Int/Double/ConfigValue 齐全；`ModLoadingContext.registerExtensionPoint` 支持 `ConfigScreenHandler.ConfigScreenFactory`。
- **客户端输入与网络**：新增 `InputEvent`（`Key`、`MouseButton.Pre/Post`）、`ClientPlayerNetworkEvent`（`LoggingIn/LoggingOut/Clone`）、`KeyModifier`、`IKeyConflictContext`、`KeyConflictContext`、`ForgeInputEvents`；新增 mixin `ForgeKeyboardHandlerMixin`（`KeyboardHandler`）、`ForgeMouseHandlerMixin`（`MouseHandler`），`ClientPacketListenerMixin` 投递登录/登出；`ClientTickBridge` 驱动 `TickEvent.ClientTickEvent.Pre/Post`。
- **ScreenEvent 键盘**：`ScreenEvent.KeyPressed / KeyReleased` Pre/Post；Post 取消按键算 handled；新增 `ForgeScreenKeyMixin`（`Screen`），`ForgeContainerInputMixin` 增加 `keyReleased` 注入。
- **客户端事件/API**：新增 `RegisterKeyMappingsEvent`（`ForgeLifecycleDriver.postClientSetup()` 开头发出，委托 NeoForge 注册事件）、`TickEvent`（1.21.1 完整形状）、`ConfigScreenHandler`、`RenderTooltipEvent.GatherComponents`、`CustomizeGuiOverlayEvent.Chat`、`BuildCreativeModeTabContentsEvent`、`MutableHashedLinkedMap`；后三类目前仅类形状、暂无触发桥。
- **ModList / ModContainer / ForgeAdapter**：`ModList` 增加 `getModObjectById` / `getModContainerByObject` / `forEachModContainer` / `forEachModInOrder` / `applyForEachModContainer`；`ModContainer` 增加 `getMod / setMod / getNamespace` 与元数据；`ForgeAdapter` 支持一个 jar 多个 `[[mods]]` 条目并过滤内置依赖（`forge` / `minecraft` / `java`）。
- **KeyMappingCompat**：同时补 NeoForge 与 Forge（`net/minecraftforge/client/settings/IKeyConflictContext` + `KeyModifier`）两套 KeyMapping 构造描述符，修复 DayCount 的 `NoSuchMethodError`。
- **forge-demo F1 验收**：新增 `PriorityDemoEvent` / `CancelableDemoEvent` / `UnregisterDemoEvent`，服务端日志验证优先级顺序、`receiveCanceled`、注销与 `DistExecutor`。
- **真实模组矩阵**：`MouseTweaks-forge-mc1.21-2.26`、`guiscalekeys-forge-1.21.1-1.0.0.1`、`tagtooltips-forge-1.21.1-1.2.0`、`1.21.1-macrokeybinds-1.3.1`、`DayCount-1.6.2-Forge-mc1.21` 五个模组离屏客户端全部加载并注册五个按键、读取 DayCount 配置到 `Loading daycount client config`、`title screen reached at tick 35`，0 ERROR；服务端 `tagtooltips` / `mousetweaks` 按 `clientSideOnly` 跳过，`Done (1.121s)!`。`CoordinatesDisplay-forge-13.2.0` 依赖外置 BoxLib，暂移出独立矩阵。
- **文档**：`docs/FORGE_COMPAT.md` 更新 F1–F3 状态、API 分层与下一步；`docs/COMPATIBILITY.md`、`docs/HANDOVER.md` §17 同步。

### Forge 兼容第三批：事件桥主体、渲染期事件、客户端构造时序对齐

- **EventBus**：新增 `HasResult` 接口与 `Event.Result { DENY, DEFAULT, ALLOW }`，`Event.hasResult()` 按接口判定。
- **服务端事件桥**：`TickEvent.ServerTickEvent` / `LevelTickEvent` / `PlayerTickEvent`（Pre/Post，逐层逐玩家）、`PlayerEvent.PlayerLoggedInEvent` / `PlayerLoggedOutEvent`（`PlayerList` 补丁）、`LivingHurtEvent` / `LivingDeathEvent`（`LivingEntity.hurt` 补丁，改量与取消生效）、`BlockEvent.BreakEvent`（`ServerPlayerGameMode.useItemOn` 补丁，取消即拒绝破坏）、`RegisterCommandsEvent`、`TagsUpdatedEvent`，新增 `EntityEvent` / `LivingEvent` / `PlayerInteractEvent` 类层次。
- **客户端**：`RenderTooltipEvent.GatherComponents` 真正触发（`ItemStack.getTooltipLines` 注入，vanilla `Component` 与 `Either<FormattedText, TooltipComponent>` 双向转换）、`CustomizeGuiOverlayEvent.Chat`（`ChatComponent.render` 偏移生效）、`ScreenEvent.Init.Post`（`Screen.init` RETURN）；新增 `ForgeClientEvents` 与 `RegisterClientCommandsEvent` 形状类。
- **创造模式标签页**：`BuildCreativeModeTabContentsEvent` 真正触发（`accept(ItemStack/ItemLike/Supplier)`），无监听器时零影响。
- **客户端构造时序**：改为**客户端侧所有 Forge 模组统一延迟到 `Minecraft.<init>`（`ClientInit`）构造**，对齐真实 Forge `ClientModLoader` 时序（CoordinatesDisplay 的 `Minecraft.getInstance()` NPE 因此消除）；构造后补发 `RegisterEvent` 与 `DeferredRegister.flushAll`。专用服务端保持 bootstrap 期构造。
- **vanilla 侧补方法**：`BucketItem.getFluid()`、`EntityType.getTags()` 通过运行时补丁提供（Forge 用 AT 加的方法）；新增 `ForgeMod` 最小桩与 `ObfuscationReflectionHelper`。
- **验证**：服务端 6 个 Forge 模组加载 `Done (1.328s)!`，事件桥实跑 `[ForgeDemo] commands registering` / `tags updated` / `level tick` / `server tick`；离屏客户端六模组 + BoxLib 全部构造、13 个按键注册、`title screen reached at tick 37`、0 ERROR；`[ForgeDemo] screen init post` / `tooltip gather fired` / `tooltip probe lines=1` 证明渲染期事件确有派发。

### Forge 兼容 rebase 上游 main 并提交 PR #4（2026-12-18 晚）

- 5 个 Forge 提交重放到上游 `main` `fd86407` 之上；仅 `HANDOVER.md` 一处文档冲突（保留上游更新后的遗留待清理说明，再接 Forge §15–§18 正文），其余干净落地，无冲突标记残留。
- 与上游 `f278e7d` MixinExtras locals / refmap / engine bootstrap 修复合并后复验：构建仅既有 deprecation / unchecked 告警；服务端 `Done (1.236s)!`，0 ERROR；离屏客户端六模组 + BoxLib 全部构造、13 个按键注册、标题屏 tick 45，0 ERROR，未发现回归。
- 对外贡献：PR `SodiumMC/Minecraft-Puzzle#4`（已合并；后续 #7 / #8 / #15 亦已合并）。
- 文档：`docs/FORGE_COMPAT.md` §7 重构为剩余缺口清单（进服场景未覆盖 / 形状桩与桥接不全 / 未接事件 / 能力网络流体空白 / 注册与生命周期语义 / 模组级缺陷 / 验证工具链）；`docs/HANDOVER.md` §19、`docs/COMPATIBILITY.md`、`docs/ROADMAP.md` 同步。

### Forge 兼容第四批：服务端玩法事件、客户端屏幕/渲染事件、总线结果与注册语义

- **总线结果语义**：`@Cancelable` / `@HasResult` 改为沿父类链识别（`ClassValue` 缓存）；`Event.HasResult` 为 `Event` 内嵌注解（对齐真实 FQN），`Result` 初始 `DEFAULT`；总线不跨监听器合并 DENY/ALLOW，胜负由消费方读 `getResult()` 裁决；`post` 返回取消标志按真实 eventbus 6.2.31 语义。
- **服务端玩法事件**：`LivingDamageEvent`（`LivingEntity, DamageSource, float`，`@Cancelable`）在 `hurt` 头部与 `LivingHurtEvent` 并列触发、改量/取消回写；`PlayerInteractEvent` 补齐 `EntityInteractSpecific` / `EntityInteract` / `RightClickEmpty` / `LeftClickBlock`（`Action` 枚举 + `convert`，`useBlock/useItem` 三态）；`BlockEvent.EntityPlaceEvent` / `EntityMultiPlaceEvent` + `BlockSnapshot` 形状（核对 52.1.21 后确认 1.21.1 无 `BlockEvent.PlaceEvent`）；`LootTableLoadEvent`、`AttachCapabilitiesEvent` 类形状就位。
- **客户端屏幕/渲染事件**：`ScreenEvent.Opening`（`Minecraft.setScreen` HEAD，取消可阻止开屏）与 `ScreenEvent.Render.Pre/Post`（`Screen.render` HEAD/RETURN）真正接桥；新增 mixin `ForgeScreenOpenMixin`（`Minecraft`）、`ForgeScreenRenderMixin`（`Screen`），登记 `puzzle.mixins.json` client 列表。`RegisterMenuScreensEvent` / `RegisterColorHandlersEvent` / `EntityRenderersEvent` / `RenderGuiOverlayEvent` / `RenderLevelStageEvent` / `RegisterClientReloadListenersEvent` / `RegisterParticleProvidersEvent` 为委托 NeoForge shim 的形状桩。
- **生命周期/注册余项**：`ParallelDispatchEvent` / `FMLClientSetupEvent.enqueueWork` 入 vanilla 客户端任务队列（渲染线程/服务端内联，`Runnable→CompletableFuture<Void>`、`Supplier→CompletableFuture<T>`，异常 `completeExceptionally`）；`DeferredRegister.register(bus)` 订阅 mod bus `RegisterEvent` 逐条注册，统一 `flushAll` 启动窗口兜底；`ModContainer` / `ModLoadingContext` / `ModConfigEvent` 补状态、扩展点、配置登记与 `IConfigEvent`；新增 `ModLoadingStage` 枚举。
- **验证**：统一构建 EXIT=0；服务端六模组 + BoxLib `Done (1.188s)!`，0 ERROR（仅 `CoordinatesDisplay` 专用服务端已知 NPE，非致命）；离屏客户端六模组 + BoxLib 全部构造、13 个按键注册、两个新 mixin 注入成功，`title screen reached at tick 35`，0 ERROR；F1 验收（优先级 HIGHEST→LOWEST、取消、`receiveCanceled`、注销、DistExecutor）与 DayCount 配置读取、`tooltip gather fired` 均无回归。
- **剩余缺口**：`EntityInteract` / `LeftClickBlock` 触发点、`LootTableLoadEvent` / `AttachCapabilitiesEvent` / `EntityPlaceEvent` 派发未接；形状桩事件尚未 post 到 Forge mod bus（当前复用 NeoForge 注册聚合，Forge 监听器不被调用）；`Opening` 监听器 `setNewScreen` 替换尚未回写；`RegisterClientCommandsEvent` 仍无触发桥；tooltip `Either.right` 不回写；能力/网络/流体/物品处理整块空白。

### Forge 兼容第五批：客户端注册事件派发、交互/战利品触发点、总线取消语义

- **客户端注册事件派发到 Forge mod bus**：`ForgeLifecycleDriver.postClientSetup()` 在 `RegisterKeyMappingsEvent` 之后、`FMLClientSetupEvent` 之前，逐 Forge mod bus 派发 `RegisterColorHandlersEvent.Block/Item/ColorResolvers`、`RegisterParticleProvidersEvent`、`RegisterMenuScreensEvent`、`EntityRenderersEvent.RegisterLayerDefinitions/RegisterRenderers/AddLayers`、`RegisterClientReloadListenersEvent`；`Minecraft` 实例与私有字段反射读取全部 null 安全，专用服务端/测试容忍空注册表。
- **玩法交互补丁触发点**：新增 `ForgePlayInteractCompat`（`Player#interactOn` → `EntityInteract`；`Entity#interactAt` / `ArmorStand#interactAt` → `EntityInteractSpecific`）、`ForgePlayLeftClickCompat`（`ServerPlayerGameMode#handleBlockBreakAction` → `LeftClickBlock`）、`ForgePlayLootTableCompat`（`LootDataType#deserialize` 每个返回前交桥，取消丢弃/替换回写）；三个 stage 登记进 `CompatPatches.stages`。
- **字节码口径**：交互/左键补丁沿用 `PlayerInteractEventCompat` 的布尔取消钩子 + 固定 `InteractionResult.FAIL` + `ClassWriter(0)` + 显式 `F_SAME` 帧，不新增局部；既有 `FrameSafeWriter` + COMPUTE_FRAMES 包络不接纳新局部（帧计算会抛 `NegativeArraySizeException`）。
- **总线取消语义**：`Event.setCanceled` 对不可取消事件抛 `UnsupportedOperationException`（携带事件类规范名）、MONITOR 相位之后取消抛 `IllegalStateException`；总线按优先级单调盖戳 `phase`（`seenPhase` 判定），`setPhase` 拒 null、回溯到更早/等相位抛 `IllegalArgumentException`。
- **生命周期/注册余项**：`ModList` 补 5 个 forgespi 形状桩（`getModFiles` / `getModFileById` / `getAllScanData` / `forEachModFile` / `applyForEachModFile`，空列表/空流/null/no-op）；`RegisterEvent.getForgeRegistry()` 保留 null 占位并补阻塞说明。
- **验证**：统一构建 EXIT=0（仅既有 `DataPackRegistryDriver` Unsafe 告警）；服务端六模组 + BoxLib `Done (1.361s)!`，0 ERROR（仅 `CoordinatesDisplay` 专用服务端已知 NPE，不变）；三个新 compat 补丁加载期干净落表，无 `VerifyError` / `NegativeArraySizeException` / `NoClassDef` / `NoSuchMethod` / `NoSuchField`；离屏客户端六模组 + BoxLib 全部构造、客户端注册事件 post、实体渲染器事件逐家派发、13 个按键注册，F1 探针（优先级/取消/`receiveCanceled`/注销/DistExecutor）全部在跑，`title screen reached at tick 41`，0 ERROR。
- **语义决策（已定）**：`EntityInteract` / `EntityInteractSpecific` / `LeftClickBlock` 维持布尔取消 + 固定 `FAIL`，不接 `cancellationResult` 三态映射（ASM 包络不接纳新局部、矩阵无监听器使用该结果；与既有 `RightClickItem/RightClickBlock` 口径一致）；`RightClickEmpty`、`AttachCapabilitiesEvent`、`BlockEvent.EntityPlaceEvent` 仍为类形状；能力/网络/流体/物品处理整块空白。

## 0.1.0 — 首个可交付版本

### 加载与运行时

- 两阶段启动（`Launch` 安装/去混淆 → `Bootstrap` 类加载/模组），服务端与客户端均验证。
- Fabric 适配器：intermediary → Mojmap 重映射（内容寻址缓存）、注解/refmap/描述符/indy 重写、
  Access Widener v1/v2、Mixin 0.8.7 + MixinExtras。
- NeoForge 适配器与 shim：事件总线、`DeferredRegister`、动态注册表、config、loot、网络等。
- 运行时补丁管线统一为 `CompatPatches.apply`（类加载器与 Mixin 服务共用同一顺序）。
- 现代 JDK 诊断：启动打印运行时版本；类版本不匹配时输出 `JDK VERSION MISMATCH` 横幅与修复方式。

### 兼容性（模组矩阵，mixed 包）

- PulMod 原生模组格式：`.PulMod` 归档后缀（兼容旧 `.jar`），元数据 `META-INF/puzzle.mod.json`。
- 服务端 / 客户端：361 个模组混装可启动；准确 initialized / failed 以日志 `mod-summary` 为准（旧版把发现数 361 误报为 loaded=361、0 失败）。
- 参考镜像回归（RIR）：11/11 场景通过（含 `matrix-server` / `matrix-client` / `mod-integrity` / `world`）。
- 单机进入世界验证通过；模组文件只读（SHA-256 校验）。

### 已知限制

- Forge 仅识别与解释，不加载。
- 隔离项：`lithostitched`、`netherportalfix`（共有）；`BadOptimizations`、`embeddium`、
  `handcrafted`、`indium`（客户端）。
- 多人游戏连接仍不完整；单机进世界已验证。

### 工具

- `tools/mod_matrix.py`：混合加载器模组矩阵（服务端/客户端、隔离、报告）。
- `tools/reference_check.py`：RIR 场景、基线更新、挂起诊断。
- `tools/package.py`：生成 `dist/Puzzle-<version>/` 与 zip。
