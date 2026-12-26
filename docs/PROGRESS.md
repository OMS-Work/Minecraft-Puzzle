# 进度记录

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

## 2026-12-26 · 全量包进世界与客户端兼容修复

- 在 `dev/latest-sync`（基线 `56b275a`）上打通全量 123 模组客户端包启动 → 标题界面 → 进入存档 → 正常渲染的链路，并移除临时 `QuickPlayDebugCompat`。
- 主要修复：mixin 目标字节应用 AccessWidener（`Entity.collide` LVT）；mixin 隔离重试上限 64 与 `*.json` 失败归因；`ModelBakerImpl`/`BlockModel.customData` 模型烘焙补丁；`ClientHooks` 几何/渲染钩子；`ModelDataManager`/`AuxiliaryLightManager`；流体、AbstractWidget 前景色、`IQuadTransformer`、`NetworkRegistry`、配置与 payload shim；`ShaderInstance` 构造器顺序与 UI 初始化时序。
- 验证：`./build.sh` EXIT 0；`PUZZLE_META=... PUZZLE_VERSION_JSON=... bash tools/kernel_gate.sh` EXIT 0；`./pdt audit` EXIT 0（problems 0，92 tools / 1387 Java / 228 compat）；全量包 devkit `full42` 进世界 120 秒 PASS、`full43` 30 秒复测 PASS（77,811 行日志，Xaero `IQuadTransformer` 错误归零），截图正常显示草地与快捷栏物品。
- 已知限制：仍有 96 个唯一 skipped mixin、Sodium/Curios 2 处局部 mixin 失败和约 2,328 条资源/告警日志；Dragon Survival 首进存档会打开其自有 `DragonAltarScreen`；未跑逐模组交互矩阵。详见 `docs/HANDOVER.md` 顶部 2026-12-26 批次记录。

## 2026-12-20 晚 · 主线稳定性修复

- **PowerShell 参数**：`puzzle.ps1` 自动把首个非启动器参数归入游戏参数，裸 `--` 可用；重名时仍建议 `'--'`（`c43c789`）。
- **JDK 选择**：启动器与构建优先使用 `PUZZLE_JAVA_HOME` / `JAVA_HOME`；未指定时优先主版本恰为 21 的 JDK，否则退回最高 >=21（`2c36dbc`）。
- **真实 Fabric API**：手写 Registry / 生命周期 shim 替换 6 个自动生成空桩；类路径让真实嵌套模块优先，仅网络与 `ArgumentTypeRegistry` 保留 shim 优先（`e56acbd`、`fdfcba8`）。
- **Lithium 字段**：`ChunkHolderCompat` 注入 `currentlyLoading`（`6671955`）。
- **验证**：`build.ps1` EXIT 0；27 模组三加载器包加真实 `fabric-api-0.116.12+1.21.1.jar` 服务端启动到 `Done (28.879s)! For help`；Lithium 最小包确认 `[Puzzle] compat: added ChunkHolder.currentlyLoading`，无 `NoSuchFieldError`。C2ME 未单独实测，全量门禁本轮未重跑。

## 2026-10-31 · M1 Mixin 引擎（可用）

### 结果

原生模组的 mixin 已经真实生效：注入 `MinecraftServer.tickServer`，服务端每 100 tick 打印一次。

```
[mixin/INFO] SpongePowered MIXIN Subsystem Version=0.8.7 ... Service=Puzzle Env=SERVER
[mixin/INFO] Mixing MinecraftServerMixin from puzzlemix.mixins.json into net.minecraft.server.MinecraftServer
[Puzzle] mixin transformed net.minecraft.server.MinecraftServer (94255 -> 95178 bytes)
[Puzzle] mixin hook: MinecraftServer.tickServer reached 100 ticks
... 800 ticks
```

### 接入方式

- `PuzzleMixinService`：实现 `IMixinService` + `IClassProvider` + `IClassBytecodeProvider` +
  `IClassTracker` + `ITransformerProvider`，类字节来自 Minecraft Puzzle 的 `GameClassLoader`。
- `PuzzleGlobalPropertyService`：Mixin 需要的全局属性服务（`META-INF/services` 注册）。
- `PuzzleMixinBootstrap`：`mixin.bootstrapService` 指向它。
- `MixinEngine.start()`：设置系统属性 → `MixinBootstrap.init()` → `Mixins.addConfiguration(...)` →
  **在配置注册之后**创建唯一的 `MixinTransformer` → 交给类加载器。
- `GameClassLoader.findClass()`：`defineClass` 之前调用 `transformClassBytes`。

### 踩到的三个坑（都已在代码里注释）

1. Mixin 在 `MixinTransformer` 构造时**快照配置列表**：先建 transformer 再加配置 → mixin 永远不生效
   （表现是 `94255 -> 94255`，字节数不变）。
2. `MixinTransformer` 是单例语义：创建第二个会抛 `Terminating MixinTransformer instance`。
   因此 `offer()` 只保存工厂，配置齐全后创建一次。
3. 缺 `asm-analysis` 时 Mixin 的分析器抛 `NoClassDefFoundError`，且**静默跳过**注入。

### 遗留

- 日志有 `Initialising mixin subsystem after game pre-init phase!`：Minecraft Puzzle 直接以 `DEFAULT` 阶段初始化，
  没有 launch plugin 推进 PREINIT → INIT → DEFAULT。当前可用，但不是标准姿势。
- 配置里 `compatibilityLevel: JAVA_21` 会触发 "maximum supported (JAVA_13)" 警告（不影响应用）。
- Fabric 模组的 mixin 还不能用：注解里是 Yarn 名，需要 refmap → intermediary → Mojmap 的改写。

## 2026-10-31 · M1 续：Fabric 模组 mixin 打通

AppleSkin 的 3 个 mixin 配置全部加载并应用，0 注入错误，`refmap` 已从配置中剥离。

### 做法

1. 读 `fabric.mod.json` 指向的 mixin 配置 → 解析 `refmap`（Yarn 名 → intermediary 引用）。
2. 预处理一份 jar：把注解字符串保持原形状地换成 intermediary（裸名仍是裸名、
   全限定仍是全限定），并删除配置里的 `refmap` 键。
3. 用组合出的 tiny 映射（intermediary → Mojmap）再做第二段映射，包括：
   - 类名（含 `@Mixin(targets=...)` 的点分名）
   - 成员名：先按 `owner|name` 查，查不到再退回**全局唯一名索引**
     （继承成员在 refmap 里按子类 owner 引用，声明在父类，必须走这条回退）
   - 描述符里的类型
4. tiny-remapper 只负责字节码，注解字符串已经终态。

### 四个坑

1. 缓存键不带管线版本 → 旧产物被复用，改了代码也不生效（现已加 `PIPELINE_VERSION`）。
2. `@Mixin` 是 `RetentionPolicy.CLASS`，在 `invisibleAnnotations` 里，只扫 visible 会拿不到目标类。
3. 引用形状不能变：`@Inject(method="x")` 换成 `Lowner;x()` 会被 Mixin 当成"目标类选择器"而报错。
4. `addNonClassFiles` 传了原始 jar → 剥离过 refmap 的配置被原配置覆盖，Mixin 又在运行时重映射了一遍。

### 结果

- 服务端 `Done` 0.99s，mixin 注入钩子 800+ tick 正常。
- AppleSkin 入口点仍停在 `PayloadTypeRegistry`（Fabric API，M2）。

## 2026-10-31 · M2 起步：AppleSkin 完整初始化

```
[Puzzle] loading AppleSkin 3.0.6+mc1.21 (appleskin, Fabric)
[Puzzle] initialised appleskin in 55 ms
[20:55:30] Done (1.026s)
```

### 补的三块

1. **重映射兜底**：tiny-remapper 会漏掉部分接口/记录成员（`method_56479`、`method_56484` 等）。
   重映射后增加一遍 ASM 清理：把残留的 `method_*`/`field_*` 用全局唯一名索引映射。
2. **Fabric API 网络 shim**：`PayloadTypeRegistry`（`playS2C/playC2S/register`）与
   `ServerPlayNetworking.send`（no-op）。注册被接受，数据不真正发送——文档里如实标注。
3. **shim 的类加载位置**：shim 在 Minecraft Puzzle 自己的 jar 里，但引用了 Minecraft 类型，必须由
   **游戏类加载器**定义（否则 `ClassNotFoundException: CustomPacketPayload$TypeAndCodec`）。
   于是 `net.fabricmc.fabric.*` 走子优先并加载自 Minecraft Puzzle jar；`net.fabricmc.api.*` 仍父优先，
   保证 `instanceof ModInitializer` 的类身份一致。

### 现状

- Fabric：识别 / 重映射 / mixin / 入口点 / 基础 API shim 全部可用；网络是空实现。
- 下一步：registry 与 lifecycle 事件；然后是 NeoForge 最小层。

## 2026-10-31 · M2：Fabric 生命周期事件

```
[FabDemo] SERVER_STARTED fired
[FabDemo] END_SERVER_TICK 100
```

- 内部 mixin 配置 `puzzle.mixins.json` 注入 `MinecraftServer.tickServer`，扇出 `SERVER_STARTED` / `END_SERVER_TICK`。
- 内部 mixin 类放在独立包 `net.fabricmc.fabric.impl.mixin`：Mixin 禁止直接引用"mixin 包"里的类，
  桥接类必须住在普通包里（这条是实际报错踩出来的）。
- Fabric 格式的 `fabdemo.jar` 走完整链路：识别 → 无需重映射（Mojmap 原生检测）→ 入口点 → API 注册 → 事件回调。

## 2026-10-31 · M3 起步：NeoForge 适配器

```
[Puzzle] NeoForge mod neodemo -> net.neodemo.NeoDemo
[Puzzle] registry entry queued: neodemo:puzzle_test_item (not applied yet: registries are frozen by vanilla)
[NeoDemo] constructed
[NeoDemo] server started: DedicatedServer
Done (1.028s)
```

- 新增 `net.neoforged.*` shim：`@Mod`、`IEventBus`/`EventBus`、`SubscribeEvent`、
  `NeoForge.EVENT_BUS`、`ServerStartedEvent`、`DeferredRegister`/`DeferredItem`。
- 适配器解析 `neoforge.mods.toml` 并用 ASM 找 `@Mod` 类；NeoForge 模组不需要重映射（同为 Mojmap）。
- 事件通路打通：内部生命周期桥 → `NeoForge.EVENT_BUS` → `ServerStartedEvent`。
- **注册未落地**：原版在 `Bootstrap.bootStrap()` 里冻结注册表，而 Minecraft Puzzle 没有注册表事件注入点；
  目前条目"排队并记录"，不假装成功。真正的注册需要 mixin 到 `Bootstrap` 的冻结前时机（下一步）。
- 踩坑：在冻结前碰 `BuiltInRegistries` 会让类初始化失败并被 JVM 永久标记为错误，
  连带把服务端启动搞崩——所以现在完全不触碰注册表，只排队。

## 2026-10-31 · M3：NeoForge 注册真正落地

```
[NeoDemo] constructed
[Puzzle] registered neodemo:puzzle_test_item
Done (1.015s)
[NeoDemo] server started: DedicatedServer
```

- 关键注入点：`@Inject(method="bootStrap", at=@At("HEAD"))` 打在 `BuiltInRegistries` 上，
  在**冻结之前**调用 `DeferredRegister.flushAll()`。这正是 NeoForge 自己用的窗口。
- 之前失败的原因：在 `bootStrap` 之前碰 `BuiltInRegistries`，类初始化抛错后 JVM 永久标记错误，
  连带服务端启动崩溃。现在只在其 `bootStrap` 头部触碰，且只碰一次。
- `DeferredItem` 在 flush 时回填真实实例，模组可以在注册后拿到它。

## 2026-10-31 · 客户端验收

```
[Render thread/INFO]: Setting user: Puzzle
[Render thread/INFO]: OpenAL initialized on device ...
[Render thread/INFO]: Sound engine started
[Render thread/INFO]: Created: 1024x512x4 minecraft:textures/atlas/blocks.png-atlas
```

- natives 在 1.21.1 是独立 artifact（`lwjgl-...-natives-macos-arm64.jar`），不是旧格式的 classifiers，
  启动器已改为按文件名识别并解压。
- macOS 的 GLFW 要求进程首线程：客户端目标下自动追加 `-XstartOnFirstThread`。
- 资源索引 `17` 与 `meta/assets` 直接复用启动器缓存。

## 2026-10-31 · 新目标第 1 轮：内嵌 jar（JiJ）

```
[Puzzle] remapped Fabric mod cloth-config-fabric-15.0.127-fabric.jar -> ...
mod: appleskin | fabric
mod: cloth-config | fabric
mod: cloth-basic-math | fabric
JIJ CHECK PASSED
```

- `AdapterRegistry` 现在会递归处理 `META-INF/jars/*.jar`（最多两层），解包到 `.puzzle/nested/<hash>/`，
  再交给完整适配器链；嵌套 jar 若是 Fabric 模组会照常重映射。
- 按 mod id 去重，重复 id 只记一条 note。

### Fabric `Registry.register`：本轮尝试失败，原因明确

- 给 `Registry.register` 加了 HEAD 注入，在未 bootstrap 时排队、冻结前回放。
- 但 Fabric 模组在 `onInitialize` 里创建 `new Item(...)` 时**就会触碰 `game_event` 注册表**，
  早于我们注入的 `Registry.register`，直接抛 "Not bootstrapped"。
- 根因：Minecraft Puzzle 在 `Bootstrap.bootStrap()` 之前跑模组初始化；Fabric 是在 bootstrap 之后跑，
  并且给注册表打了"允许晚注册"的补丁。
- 结论/下一步：要么把模组初始化挪进 bootstrap 窗口，要么给 `MappedRegistry` 打允许晚注册的补丁。
  这两条都需要动初始化顺序，放到下一轮，先保证现有链路不回归（本轮已验证：NeoForge 注册、FabDemo 事件、
  AppleSkin 初始化全部正常，`Done 0.868s`）。

## 2026-10-31 · 新目标第 1 轮（续）：客户端带模组

```
[Puzzle] Puzzle 0.1.0 | 5 mod(s) | client
[Puzzle] mixin ready (4 config(s), side client)
[Puzzle] initialised appleskin in 45 ms
[FabDemo] initialised
[Render thread/INFO]: Sound engine started
[Render thread/INFO]: Created: 1024x512x4 minecraft:textures/atlas/blocks.png-atlas
```

- 客户端带 5 个模组（AppleSkin + 其内嵌 cloth-config/cloth-basic-math + FabDemo + mixindemo）启动到主菜单，**无崩溃**。
- 补了 `ClientPlayNetworking`（`registerGlobalReceiver` / `PlayPayloadHandler` / `Context`）空实现。
- AppleSkin 的 **client 入口点**仍失败：`NoSuchMethodError: FabricLoader.getEntrypointContainers(String, Class)`。
  这是 Fabric loader API 的下一步（需要暴露 `EntrypointContainer` 与按 entrypoint key 枚举），已列入清单。
- cloth-config 的入口点字符串是 `类名::方法名` 形式（Fabric 的静态方法入口点），当前调度器按类名处理会失败；
  需要支持 `class::method` 语法。

## 2026-10-31 · 新目标第 2 轮：Fabric registry 时序修复

```
[FabDemo] registered fabric_item directly
[Puzzle] registered neodemo:puzzle_test_item
[Puzzle] initialised appleskin in 1 ms
Done (1.006s)
```

- **把模组初始化挪进了 `BuiltInRegistries.bootStrap()` 窗口**：
  `ModBootstrap.schedule(...)` 由 `RegistryBootstrapMixin` 在 HEAD 处执行，
  顺序是「模组初始化 → 回放队列 → 原版冻结」。
- 这样 Fabric 模组在 `onInitialize()` 里直接 `Registry.register(...)` / `new Item(...)` 就落在
  注册表可写、且 `isBootstrapped=true` 的窗口内，不再需要排队。
- NeoForge 的 `DeferredRegister` 继续在初始化之后 flush，行为不变。
- 顺带解决了 `new Item(...)` 触碰 `game_event` 注册表导致的 "Not bootstrapped"。
- 待复核：客户端路径未在改动后重跑（同一套流程，风险低但未验证）。

## 2026-10-31 · 新目标第 3 轮：入口点 API 补全

```
[Puzzle] initialised appleskin in 1 ms
[Puzzle] initialised appleskin in 14 ms      <- main + client 入口点都跑到了
[FabDemo] initialised
[Render thread/INFO]: Sound engine started
```

- 补了 `FabricLoader.getEntrypointContainers(String, Class)`、`EntrypointContainer`、`ModContainer`、
  `ModMetadata` 最小实现；AppleSkin 的 client 入口点不再 `NoSuchMethodError`。
- 支持 `class::method` 形式的入口点（静态无参方法）。
- 已知：cloth-config 的示例入口点方法带参数，当前不支持（会记录明确失败而不是传 null 触发 NPE）。
- 客户端带 5 模组到主菜单，无崩溃。

## 2026-10-31 · 新目标第 4 轮：网络管线（实现完成，待联调）

- `ServerPlayNetworking.send` 现在真的发包：`player.connection.send(new ClientboundCustomPayloadPacket(payload))`。
- `ClientPlayNetworking.registerGlobalReceiver` 注册到表；新增 mixin
  `ClientPacketListenerMixin` 在 `handleCustomPayload` HEAD 分发并 cancel 原版处理。
- `PayloadTypeRegistry.register` 记录 codec（供后续编码/注册表补丁使用）。
- 离线 codec 探针没有跑通：在游戏外初始化 `ResourceLocation`/`BuiltInRegistries` 会因缺少启动上下文失败，
  所以"payload 能否穿过原版 codec"必须在真实客户端+服务端连接里验证，不能离线断言。
- 结论：管线代码齐了，但**没有双端实测**，因此不算验收通过。下一轮做客户端自动连接
  （`--quickPlayMultiplayer`）联调，预计 2–3 次运行。

## 2026-10-31 · 新目标第 5 轮：网络双端联调（未完成）

尝试：服务端 + 客户端 `--quickPlayMultiplayer 127.0.0.1:25595` 自动连接，
`fabdemo` 在玩家加入后发 `DemoPayload`，客户端接收器打日志。

结果：
- 客户端能到主菜单、模组初始化、客户端接收器注册成功（`[FabDemo] client receiver registered`）。
- 但 **没有连上服务器**：日志里没有 join / sent payload / received payload。
- 期间修掉了两个真实启动器 bug：
  1. 版本 JSON 里 `--quickPlay*` 是 `rules.features` 门控参数，之前被无条件加入，导致
     `MultipleArgumentsForOptionException`。现在跳过所有 feature 门控参数。
  2. 未解析的 `${...}` 占位符不再传给游戏。
- 自动连接没触发的原因还没定位（可能还缺 `--quickPlayPath` 或其它前置参数）。

结论：网络管线代码就绪，但**双端收发仍未验证**，本项不算完成。下一轮改用更直接的连接方式
（例如直接构造 `ConnectScreen` 参数，或接受手动点击"加入服务器"的验证方式）。

## 2026-10-31 · 新目标第 6 轮：payload 编解码层（离线验证通过）

定位到上一轮双端联调失败的真正原因：原版 `ClientboundCustomPayloadPacket` 只认识自己的 payload 类型，
未知类型会被当成 `DiscardedPayload`，直接编码会抛
`ClassCastException: ... cannot be cast to DiscardedPayload`。**这也是为什么必须给 codec 打补丁。**

本轮实现：
- `WrappedPayloadCodec`：先查 Minecraft Puzzle 注册表，命中则写 id + 用模组的 codec 编码；否则委托原版。
- `PayloadCodecMixin`：在 `ClientboundCustomPayloadPacket.<clinit>` 的 TAIL 替换 `GAMEPLAY_STREAM_CODEC`。
- `PayloadChannel` 现在按 `ResourceLocation` 暴露 codec。

离线验证（真实 MC 类 + 真实 codec，不启动游戏）：

```
decoded payload class: NetProbe$Payload
PAYLOAD SURVIVED
```

即：注册过的 payload 能完整走完 encode → decode，且还原成原类型。
**仍需真机双端联调**确认 mixin 生效与 socket 实际收发；本轮未启动游戏。

## 2026-10-31 · 新目标第 7 轮：codec 包装在真实游戏内验证通过

在 `SERVER_STARTED` 里用原版静态字段 `ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC`
对 `DemoPayload` 做真正的 encode → decode（同一服务端 JVM）：

```
[FabDemo] in-game codec round-trip: DemoPayload
```

这条日志同时证明了三件事：
1. `PayloadCodecMixin` 在真实游戏进程里**确实替换了** `GAMEPLAY_STREAM_CODEC`
   （否则未注册类型会抛 `ClassCastException: ... DiscardedPayload`）；
2. `WrappedPayloadCodec` 的编码/解码路径正确；
3. 模组的 payload 类型在运行时注册表里可用。

尚未验证：客户端/服务端两个进程之间的真实 socket 传输与客户端分发
（上一轮 quickPlay 自动连接未触发，仍需一次手动或更可靠的连接验证）。

## 2026-10-31 · 新目标第 8 轮：端到端联调仍未成功

两次尝试，均未建立连接：

1. `--quickPlayMultiplayer` + `--quickPlayPath`：客户端到主菜单，但没有发起连接（日志无 Connecting）。
2. 自研调试开关 `-Dpuzzle.autoconnect=host:port`（mixin 进 `Minecraft.tick`，标题界面时调用
   `ConnectScreen.startConnecting`）：日志里连 `[Puzzle] auto-connecting` 都没出现，
   说明要么属性没传到子 JVM，要么 mixin 未按预期触发——本轮没有足够预算继续二分。

服务端侧一切正常（`Done`、mixin、模组初始化），缺的只是"客户端主动连上去"这一步。
结论：网络端到端**仍未验证**；建议由用户手动连一次本地服务端，看
`[FabDemo] received payload` 是否出现，这比反复起客户端便宜得多。

## 2026-10-31 · 新目标第 9 轮：网络端到端打通 ✅

调试发现自动连接只在 `Minecraft.tick` 的首帧看到 `GenericMessageScreen`，之前限制"必须是 TitleScreen"
导致永远不触发；改为"只要 screen 非空且设置了目标就连接"后成功。

```
[Puzzle] auto-connecting to 127.0.0.1:25601
[Server] Puzzle[/127.0.0.1:52344] logged in with entity id 25
[Server] Puzzle joined the game
[FabDemo] sent payload to Puzzle
[FabDemo] received payload: hello from the server
```

这条链路验证了：客户端连接 → 服务端 `ServerPlayNetworking.send` →
`PayloadCodecMixin` 包装后的 codec 编码 → 客户端 `handleCustomPayload` mixin 分发 →
模组接收器拿到原始 `DemoPayload`。

至此新目标的 5 项全部完成。


## 2026-11-07 · 背景图修复 + P3 能力层

- **背景图丢失**：客户端启动参数里的 `--assetsDir` / `--assetIndex` 值被"含 `${}` 就丢弃"的过滤器误删，
  导致资源目录/索引没传进游戏。已修复，并在日志与 Reference 中断言：
  `[Puzzle] client assets: .../meta/assets index 17`。
- **P3 能力层基础类**：`FluidStack`、`IFluidHandler`、`IItemHandler`、`ItemStackHandler`。
  链接覆盖率 35.2% → 46.8%（缺失引用 29,549 → 24,250）。
- **真实模组再抓一例**：AppleSkin 在 HUD 渲染时调用
  `EventFactory.createArrayBacked(Class, Function)`，缺失导致联机后崩溃；补上该重载后网络场景恢复。


## 2026-11-07 · 真正的 Reference Image（黄金截图）

- 新增 `ReferenceScreen`：纯色块 + 固定文字，程序控制，避开全景/天气/玩家输入。
- 客户端钩子：等待启动 Logo 覆盖层结束、跳过无障碍引导页后截图。
- 新增 `tools/ImageDiff.java` 与 `image` 场景：基准图 `reference/images/scene.png`，容差 1%。
- 实测两次运行差异 **0.00%**；同时修掉 `--assetsDir` 参数被误删（背景资源丢失）的根因。
- 另修复 `EventFactory.createArrayBacked(Class, Function)` 精确重载缺失导致的联机崩溃。


## 2026-11-08 · P3/P4：能力层与 payload 注册

- 能力层：`BlockCapability`、`RegisterCapabilitiesEvent`、`ICapabilityProvider`、
  `IBlockCapabilityProvider`、`IItemHandlerModifiable`、`FluidType`、`FluidTank`、`IFluidTank`。
- 网络注册：`PayloadRegistrar`、`RegisterPayloadHandlersEvent`、`IPayloadHandler`、
  `NeoForgePayloads`（复用共享 payload channel 做编解码与客户端分发）。
- 其他：`ModList`、`EventBusSubscriber`、`AttachmentType`、`DataMapType`。
- **真实模组抓错**：`net.fabricmc.fabric.api.event.Event` 被写成了 interface，
  而真实 API 是抽象类；AppleSkin 字节码 expecting class → `IncompatibleClassChangeError`。已改为抽象类。
- 链接覆盖率 46.8% → **57.1%**（缺失引用 19,563），Reference 6/6。


## 2026-11-08 · 200 模组矩阵（Modrinth）

- 新增 `tools/mod_matrix.py`：fetch（含 required 依赖、大小上限、zip 完整性校验）、
  scan、pack（单生态/混装）。
- 拉取 200 个模组：Fabric 96 / NeoForge 94 / Forge 97 个 jar。
- 离线扫描覆盖率：Fabric 51.1%、NeoForge 36.6%、Forge 9.7%。
- 混装小样本（60 jar）：34 个模组初始化成功、7 个失败；服务端仍崩溃。
- 真实缺口：Access Widener 未生效（`IllegalAccessError`）、Fabric 匿名内部类映射、
  `ServerPlayConnectionEvents`/`ServerConfigurationConnectionEvents` 缺失。


## 2026-11-08 · Access Widener 实现

- 新增 `dev.puzzle.aw.AccessWidener` 与 `FabricMappingIndex`：AW 解析、intermediary→Mojmap
  翻译（mapping-io）、ASM 访问标志改写。
- 修复 mapping-io 反射访问（`setAccessible`）导致的翻译失败；规则键现已是 Mojmap 名称。
- 剩余：CreativeCore 的私有 `MenuType` 构造器访问不在其 AW 里；`ServerPlayConnectionEvents` /
  `ServerConfigurationConnectionEvents` 仍缺；混装服务端仍未通过。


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


## 2026-12-20 · 跨平台脚本、贡献者整理与三加载器混合包

- 补齐 `.sh` 入口对应的 PowerShell 版本（`build.ps1`、`puzzle.ps1`、`check.ps1`、`pdt.ps1`、`tools/*.ps1`），Windows 无需 Git Bash；macOS/Linux 继续使用 `.sh`。
- 许可统一为 Apache-2.0（旧版本历史说明见 `COMMERCIAL.md`）；`CONTRIBUTORS.md` 更正为 `LJHs2`，并清除历史提交中的 `Co-Authored-By: Doubao` 误署名。
- 新建本地混合测试包 `run-mixed-3way`（27 个 mod：Fabric 10 / NeoForge 10 / Forge 4，另有 3 个多加载器），服务端 `Done (27.565s)!`。
- 实测发现：带真实 `fabric-api` jar 时 `RegistryEntryAddedCallback` 空 stub 报 `NoSuchMethodError`；`c2me`、`lithium` 依赖缺失字段 `ChunkHolder.currentlyLoading`。当前测试包按 Puzzle shim 路线不装真实 Fabric API。
