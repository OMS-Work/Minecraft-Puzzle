# 加载器扩展机制对照（Loader Feature Matrix）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

> 对照基线：主 checkout `E:\Minecraft-Puzzle` `26c91ab`（round8 汇总，分支 `forge-compat-p4-round6`），2026-12-19 核对；**2026-12-20 最终 Forge 长尾块收尾后复核**：17 项判定无变化（7 已有/等价、3 半有、7 没有），Forge-only 长尾改动只补 API/事件/能力/网络/长尾样本形状（Bookshelf、Architectury starter、EventBus 语义、payload handler、能量/FluidUtil/ItemStackHandler、客户端入口守卫），未引入 `classtweaker`/`transitive-*`/AT SRG 映射/preLaunch/LanguageAdapter/NeoSPI/早期加载画面；非 Forge 的 L0/L3/L1 生成器、声明式事件桥与 L2 客户端主线隔离在 `longtail/non-forge` PR #15，不并入本分支。状态会随代码变动，合入后请按 §8 复核。

## 1. 这份清单是什么

社区/评审里流传一份"加载器扩展机制"清单，把 **Fabric / Quilt / Forge / NeoForge / ModLauncher / Mixin** 六家的扩展点混在一起列成 17 项，并标注本项目"没实现"。逐条对代码后，结论要分三类：

| 分类 | 数量 | 条目 |
|---|---:|---|
| 已有 / 能力等价 | 7 | AccessWidener、Mixin、IMixinConfigPlugin、JarInJar、EventBus、自定义入口点、GamePatch（等价） |
| 半有（只做了部分语义） | 3 | AccessTransformer、Interface Injection、Extensible Enum |
| 真没有 | 7 | ClassTweaker 新格式、ASMTransformer 对外扩展点、preLaunch、NeoSPI、LanguageAdapter、早期加载画面、MCML SPI（后两条不必 1:1 复刻） |

一句话结论：**"没实现"的含金量差很多**——有的只是同一能力的另一个名字（AW / AT、上游 Mixin 自带 plugin），有的是解析有了但真实样本会空转（AT 的 SRG 名），真正缺的是 6 条值得补的（§5）+ 1 条不建议 1:1 的（§6）。内核已有 `TransformPipeline`（7 阶段可归因）、`GameClassLoader`、上游 Mixin 0.8.7 + MixinExtras、两套 shim，补这些不需要动架构。

## 2. 对照总表

| # | 条目 | 来源 | 是什么 | 现状（代码依据） | 判定 |
|---|---|---|---|---|---|
| 1 | **AccessTransformer** | Forge / NeoForge | `META-INF/accesstransformer.cfg`：把原版类 / 字段 / 方法改成 public / protected、去 final（`-f`） | `AccessWidener.scan`（启动计划见 `boot/plan/LaunchPlanner.java:48`）读 mod 的 `META-INF/accesstransformer.cfg` 与内置 `dev/puzzle/aw/neoforge.accesstransformer.cfg`，`AccessWidener.parseAt`（`aw/AccessWidener.java:277`）解析 → `AccessWidenerTransformer`（ACCESS 阶段）；另有 opt-in 家族桥 `AccessTransformerBridge` → `AccessChangeTable` → `AccessChangeTransformer`（`-Dpuzzle.platform.family.access=true`）。**坑**：`parseAt` 按 Mojmap 名直接匹配，**没有 SRG→Mojmap 映射**；真实 Forge 1.21.1 模组的 AT 仍常写 SRG 名，见 §5.2 | **半有**（语法有、真实样本会空转） |
| 2 | **AccessWidener** | Fabric | `accessWidener v1/v2` 文件：class / method / field 的 accessible / extendable / mutable | `aw/AccessWidener.parse` + `AccessWidenerTransformer`（ACCESS/0）；`fabric.mod.json` 的 `accessWidener`（`FabricAdapter.java:129`）、`*.accesswidener`、嵌套 jar 两层都扫；intermediary 名经 `FabricMappingIndex` 映射；named 命名空间原样用。`AccessWidener.parse` 不认 `transitive-*` 前缀（action 匹配不上，静默忽略） | **有**（缺 `transitive-*`） |
| 3 | **Mixin** | SpongePowered | 加载期字节码注入（`@Inject` / `@Redirect` / `@Overwrite`…） | 真跑上游 Mixin 0.8.7 + MixinExtras 0.4.1（`libs/`）；`mixin/MixinEngine`（`Mixins.addConfiguration` 逐配置注册）→ `MixinTransformer`（MIXIN 阶段）→ `GameClassLoader` 流水线。自研注入器 `kernel/mixin/self/*` 是备用路线 | **有** |
| 4 | **ClassTweaker** | Fabric | AW 更名升级后的新格式（`.classtweaker` 文件，头 `classTweaker v1/v2 <namespace>`）：AW 全部 + `inject-interface` + `extend-enum` + `transitive-*`（Loader 0.18+ / Mixin 枚举扩展 0.19+） | `AccessWidener.parse` 只认 `accessWidener` 头，`classtweaker` 文件会按默认 intermediary 误读；`inject-interface` / `extend-enum` / `transitive-*` 行 action 不认识 → 静默忽略。零件有：接口嫁接 `MixinInterfaceStage` + `MixinInterfaceInjection`；枚举扩展 `EnumExtensionLoader`（只跑 NeoForge `META-INF/enumextensions.json`） | **没有** |
| 5 | **ASMTransformer** | Forge 老 coremod / ModLauncher 一类 | 自己注册原始 ASM 类变换器改任意类字节码（老 Forge `ASMTransformer` / `IClassTransformer`、ModLauncher `ILaunchPluginService`） | 内核能力在、**对外入口没有**：`TransformStage`（`REMAP→PATCH→ACCESS→MIXIN→DIST→FRAMES→POST`）+ `TransformPipeline`（stage / priority / owner 归因）+ `CompatPatches.stages` 177 个 `PatchTransformer` + `PatchRules` 全是项目自用；没有第三方注册 transformer 的 SPI / 元数据字段。`docs/FORGE_COMPAT.md` §2 把"coremod / 自定义 ITransformer / 旧版 ASM 核心修改"列为暂不做 | **没有**（能力有、入口无） |
| 6 | **preLaunch** | Fabric Loader | 最早入口点：`fabric.mod.json` 的 `preLaunch` key（`PreLaunchEntryPoint.onPreLaunch()`），游戏 Main 之前调用 | `ModLoaderImpl.initialize()` 只派发 `main` + 侧 `server`，客户端侧在 `ModLoaderImpl.initializeClient()` 派发 `client`；`net/fabricmc/loader/api/entrypoint/` 只有 `EntrypointContainer`，没有 `PreLaunchEntryPoint`；全仓 grep 无 preLaunch | **没有** |
| 7 | **IMixinConfigPlugin** | Mixin | 配置插件接口（mixins.json 的 `"plugin"`）：`onLoad` / `shouldApplyMixin` / `getMixins` / `preApply` / `postApply` | 走上游 Mixin 自带：配置经 `Mixins.addConfiguration` 交给 0.8.7；`MixinEngine.selectConfigsIndividually` 逐配置 `MixinConfig.select/onSelect`（注释明确写"plugin 抛 Error 要单配置隔离""mixin plugins resolve mod containers"） | **有** |
| 8 | **NeoSPI** | NeoForge | `net.neoforged.neoforgespi.*` SPI（`META-INF/services` 发现）：`ICoreMod` / `ITransformer`、`IDependencyLocator`、`IModFileCandidateLocator` 等 | **没有发现机制**。neoforge-shim 只有被 mod 引用到的形状桩：`neoforgespi.language.*`（IModInfo / IModFileInfo / ModFileScanData / IConfigurable）与 `neoforgespi.locating.*`（IModFile / ModFileDiscoveryAttributes）；没有 `ICoreMod`，没有 ServiceLoader 读 services | **没有** |
| 9 | **GamePatch** | Fabric Loader 内部 | `net.fabricmc.loader.impl.game.patch.GamePatch`：类加载前用 ASM 改游戏类（EntrypointPatch / BrandingPatch 等），不是给模组的公开 API | **形式不同、能力等价**：Puzzle 走自己的 `Launch→Bootstrap→GameClassLoader` + 主类替换 + 同一条 TransformPipeline，不走 Fabric 的 GameProvider / GamePatch | **等价**（不算缺口） |
| 10 | **LanguageAdapter** | Fabric（Forge 侧 `ILanguageAdapter`） | `fabric.mod.json` 的 `languageAdapter` + `net.fabricmc.loader.api.LanguageAdapter`：让 Kotlin 等非 Java 模组用对象 / 伴生对象当入口点 | 全仓无 LanguageAdapter；`FabricMeta.entrypoint()` 只认字符串与 `{value:...}`，不认 `{adapter:..., value:...}`；Kotlin 目前只有 `KotlinContextBridge`（KotlinForForge 容器桥） | **没有** |
| 11 | **MCML SPI** | MC ModLauncher（BootstrapLauncher） | `ITransformerDiscoveryService` / `ITransformationService` / `ILaunchPluginService`，`META-INF/services` 发现；Forge / NeoForge coremod 挂这层 | **没有，且架构上已换掉**：Puzzle 用自己的 `Launch→Bootstrap` 顶替 BootstrapLauncher，有自己的 `kernel.spi.PlatformAdapter`；shim 只有 `cpw.mods.modlauncher.api.IModuleLayerManager` / `LambdaExceptionUtils` 与 `cpw.mods.jarhandling.*` 形状桩 | **没有**（不建议 1:1） |
| 12 | **JarInJar** | Fabric `META-INF/jars/`，Forge/NeoForge `META-INF/jarjar/` | 依赖 jar 嵌套进 mod jar，递归解出上 classpath、发现嵌套 mod | 有：`AdapterRegistry` 递归读两家嵌套 jar，`NestedJarExtractor` / `ClasspathBuilder` 解出上 classpath，`AccessWidener.scan` 也向下两层，`FabricLoaderShim` 的 nested mods API 有。收尾项：`${file.jarVersion}` 替换、nested 路径细节待真实 JarJar 样本验证 | **有**（剩收尾；2026-12-20 复核 `outerjardemo` 进世界但 `constructed=false`，`${file.jarVersion}` / nested 路径细节仍未单独验证） |
| 13 | **EventBus** | Forge / NeoForge | `@SubscribeEvent` / `@EventBusSubscriber`、优先级、可取消、receiveCanceled、mod bus / game bus | 有：forge-shim `net.minecraftforge.eventbus.EventBus` + `eventbus.api.*`；neoforge-shim `net.neoforged.bus.api.*`；家族侧 `platform/forge/family/lifecycle/EventBus` + `DualBus`；native `dev.puzzle.api.EventBus`。事件载荷按真实模组持续补（round9 补 `PlayerXpEvent` 等） | **有** |
| 14 | **Interface Injection** | Fabric ClassTweaker `inject-interface`；Mixin `implements` | 给已有类挂接口 | **半有**：Mixin `implements` 走上游 Mixin 生效，`MixinInterfaceStage`（MIXIN 后补一次）+ `MixinInterfaceInjection` compat；但 `inject-interface` 指令没解析（同 #4） | **半有** |
| 15 | **Extensible Enum** | NeoForge `IExtensibleEnum` / `EnumProxy` + `META-INF/enumextensions.json`；Forge 老式 `IExtensibleEnum.createEnum`；Fabric `extend-enum` | 给已加载枚举加常量 | **NeoForge 路线有、其余没有**：`boot/EnumExtensionLoader`（`Bootstrap.java:288` 调度）读 `META-INF/enumextensions.json`（JSON 字面量 / `{class,field}` EnumProxy / `{class,method}` 三种参数，`MethodHandles.privateLookupIn` + `findConstructor` + Unsafe，bootStrap 后 / 构造 mod 前，刷新 MobCategory / Rarity / GrassColorModifier 缓存；另有 `BUILTIN_EXTENSIONS` 两个矿车类型常量）；neoforge-shim 有 `IExtensibleEnum` / `EnumProxy`。缺 `net.minecraftforge.common.IExtensibleEnum` 与 Fabric `extend-enum`；aether `Boat$Type` 枚举扩展告警仍是老缺口（`docs/MATRIX.md` 第 235 轮记录） | **半有** |
| 16 | **早期加载画面** | Forge / NeoForge FML early window | mod 加载阶段（游戏主窗前）就弹出的独立进度窗：`fml.toml` 的 `earlyWindowProvider`，NeoForge 另有 `IEarlyLoadingScreenExtension` 供改画面；Fabric 无内置 | **没有**：mod 发现 / AW / Mixin 选择 / classpath 组装全在游戏 Main 之前，纯控制台日志、无窗口 | **没有** |
| 17 | **自定义入口点** | Fabric `entrypoints` 任意 key | 入口点不限于内置 key：`fabric.mod.json` 的 `entrypoints` 可写任意 key，别的 mod 用 `FabricLoader.getEntrypoints("key", Type.class)` 取 | **Fabric 路线基本有**：`FabricMeta` 把任意 key 全量读进 map（`entrypoints` 字段）；`FabricLoaderShim.getEntrypointContainers(key, type)` 按任意 key 取。没有的：内置 key 只派发 `main` / `client` / `server`（`preLaunch` 不派发，见 #6）；native `dev.puzzle.api.Loader` 没暴露按 key 取入口点；PulpMod 元数据只约定内置 kind | **有**（缺 Loader API） |

## 3. 已有 / 等价（7 条，不算缺口）

| 条目 | 说明 |
|---|---|
| AccessWidener | 走 `AccessWidener.parse` + `AccessWidenerTransformer`；唯一缺口是 `transitive-*` 前缀（§4.1） |
| Mixin | 上游 Mixin 0.8.7 + MixinExtras 0.4.1 真实运行，不是自研壳 |
| IMixinConfigPlugin | 上游 Mixin 配置插件生命周期照常走（选择延后到 mod list 存在、单配置隔离） |
| JarInJar | Fabric `META-INF/jars/` 与 Forge/NeoForge `META-INF/jarjar/` 递归发现 + 解包上 classpath；剩 `${file.jarVersion}` / nested 路径收尾（`outerjardemo` 在最终 round12 矩阵中进世界但 `constructed=false`，收尾项未在 Forge 长尾块中改动） |
| EventBus | Forge / NeoForge / 家族 / native 四种总线并存 |
| 自定义入口点 | Fabric 任意 key 的声明与查询都能用；只差 native Loader API 与内置 key 派发 |
| GamePatch | Fabric Loader 内部机制，Puzzle 用自己的主类替换 + TransformPipeline 等价实现；只有要兼容 Fabric GameProvider 插件才需 1:1 |

## 4. 补丁面：半有 3 条 + AW `transitive-*`

### 4.1 AccessWidener 缺 `transitive-*`（已有，小缺口）

`AccessWidener.parse` 的 `while (action.endsWith("-"))` 只剥末尾连字符，`transitive-accessible` / `transitive-extendable` / `transitive-mutable` 这类前缀会原样落进 action 比较 → 不匹配任何分支 → 静默忽略。修法：解析开头先剥 `transitive-`（运行时语义与普通条目一致，所有 AW 条目都会应用）。

### 4.2 AccessTransformer 的 SRG 名问题（半有，见 §5.2）

### 4.3 Interface Injection / Extensible Enum（半有）

底层零件都在（§2 #14、#15），缺的只是 `classtweaker` 指令解析与 Fabric / Forge 老写法的入口，归到 §5.1 一起补。

## 5. 真缺的 6 条：落地路径（按性价比排）

### 5.1 ClassTweaker 新格式（连带 `transitive-*` / Interface Injection / Extensible Enum）

- **改哪里**：`aw/AccessWidener.parse`（文件头识别 + 前缀剥离 + 新指令）、`AccessWidenerTransformer`（class `visit` 里加接口）、`boot/EnumExtensionLoader`（复用其 MethodHandle + Unsafe 造枚举常量的路子）。
- **怎么做**：
  - 头：识别 `classTweaker v1/v2 <namespace>`（Fabric Wiki 现行写法：开发态多为 named，运行态 intermediary / official 都要能落；另兼容旧 `accessWidener` 头）。
  - `transitive-*`：剥前缀后与普通条目同路。
  - `inject-interface <target> <interface>`（含 `transitive-inject-interface`）：`AccessWidenerTransformer.visit` 往 `interfaces` 末尾加一项（去重），归因记在 `AccessWidenerTransformer` 名下；顺带覆盖 `MixinInterfaceStage` 只管 mixin 源码声明的场景。
  - `extend-enum <target> <CONST>`（含 `transitive-extend-enum`）：按枚举构造器造常量（`privateLookupIn` + `findConstructor`），追加进 `values` 与相关缓存——直接复用 `EnumExtensionLoader` 现有逻辑，把来源从 `enumextensions.json` 扩展到 classtweaker 行。
- **工作量**：inject-interface / transitive / 头 → 小；extend-enum → 中。
- **验收**：自造 classtweaker 样本（含 `inject-interface` 的类；`extend-enum` 另配一条枚举样例）跑 `kernel_gate` + 一条自测。

### 5.2 AccessTransformer 的 SRG→Mojmap 映射

- **现状证据**：`run-test/mods/Controlling-forge-1.21.1-19.0.7.jar` 的 `META-INF/accesstransformer.cfg` 是 `protected net.minecraft.client.gui.screens.options.controls.KeyBindsList$Entry m_338442_()V # refreshEntry`；`NoChatReports-FORGE-1.21.1-v2.9.1.jar` 是 `public ... OptionsSubScreen f_337426_ #list`。运行时游戏是 Mojmap 名（`run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar`），`parseAt` 存下的 `m_338442_()V` / `f_337426_` 不会命中 → **静默空转**。`docs/FORGE_COMPAT.md` §7.5 的"缺真实模组 AT 样本验证"就是这个坑。
- **改哪里**：`AccessWidener.parseAt`（或 `platform/forge/family/bridge/AccessTransformerBridge` + `AccessChangeTable` 这条 opt-in 家族链）。
- **怎么做**：补一张 SRG→Mojmap 成员名映射（数据来源：MCPConfig / Forge srg 映射文件；或从 `# mojmap 名` 注释回退，仅覆盖手写注释的模组）；`parseAt` 解析成员名时先按映射换成 Mojmap 名再入规则。
- **工作量**：小（有映射数据后是纯查表）。
- **验收**：用 Controlling / NoChatReports 的 AT 行做单测，断言 `AccessWidener` 规则里出现 `list` / `refreshEntry()V`。

### 5.3 对外 ASMTransformer / coremod SPI（并承载 NeoSPI 的 `ICoreMod` / `ITransformer`）

- **改哪里**：新增 `dev.puzzle.api.ClassTransformer` 对外接口（与 `kernel.ClassTransformer` 对齐：`stage()` 默认 PATCH、`priority()`、`targets()`、`transform(String, byte[])`）；`TransformPipeline` 已经按 `(stage, priority, owner)` 归因，直接把外部 transformer 挂进 PATCH 阶段即可；发现方式二选一——`puzzle.mod.json` / `fabric.mod.json` 的 `transformers` 列表，或 `ServiceLoader` 读 `META-INF/services/dev.puzzle.api.ClassTransformer`。
- **NeoSPI 适配**：`ICoreMod` → 把它产出的 transformer 包成上面的接口；`IModFileCandidateLocator` / `IDependencyLocator` → 接 `AdapterRegistry` 的发现 / 依赖阶段（`IModFile` / `ModFileDiscoveryAttributes` 桩已存在，补 SPI 入口与 services 读取）。
- **工作量**：中。
- **备注**：`docs/FORGE_COMPAT.md` §2 现写"coremod / 自定义 ITransformer 暂不做"——做完这条后把该行改掉。

### 5.4 preLaunch 入口点 + 自定义入口点 Loader API

- **改哪里**：`boot/ModLoaderImpl`（在 mod 依赖排序后、反射调游戏 Main 之前派发 `preLaunch`）、`src/main/java/net/fabricmc/loader/api/entrypoint/`（补 `PreLaunchEntryPoint` 接口）、`api/Loader`（补 `getEntrypoints(key, type)` / `getEntrypointContainers(key, type)` 或等价方法）。
- **注意**：`preLaunch` 早于 `BuiltInRegistries.bootStrap`，要保证类加载环境已就绪且不触碰注册表；按侧过滤可先只做通用 key。
- **工作量**：小。

### 5.5 LanguageAdapter

- **改哪里**：新增 `net.fabricmc.loader.api.LanguageAdapter`（`createInstance` / `invokeEntrypoint` 形状对齐 Fabric Loader）；`adapter/fabric/FabricMeta` 解析 `languageAdapter` 字段与 `{adapter, value}` 对象入口点；`ModLoaderImpl.dispatch` 遇到非 Java 入口点交给 adapter。
- **怎么做**：Fabric Language Kotlin 等模组自带 adapter 类，只要 loader 调它即可；Forge 侧 `ILanguageAdapter`（Kotlin for Forge）对象模型不同，另行适配。
- **工作量**：中。

### 5.6 早期加载画面

- **现状**：所有 mod 准备都在游戏 Main 之前完成，无窗口。
- **可选方案**：
  - A. Bootstrap 阶段用 AWT `SplashScreen`（或独立小窗）显示阶段进度（发现 / AW / Mixin 准备 / classpath），游戏主窗出现前关闭；headless 服务端与 `-Dpuzzle.offscreen=true` 跳过。
  - B. 接原版 `SplashOverlay` / `LoadingOverlay` 把加载进度画进 Minecraft 自带加载界面（但那已不算"早期"）。
  - C. 要兼容 Forge 的 `earlyWindowProvider` / `IEarlyLoadingScreenExtension` 生态则需另仿 FML 的 early window API，成本更高，暂不建议。
- **工作量**：中-大。

## 6. 不应按缺口算的 2 条

| 条目 | 为什么不 1:1 |
|---|---|
| **GamePatch** | Fabric Loader 内部类（`net.fabricmc.loader.impl.game.patch.GamePatch`），模组不直接调；Puzzle 的 `Launch→Bootstrap→GameClassLoader` + 主类替换 + TransformPipeline 已覆盖同等职责。只有要兼容自定义 Fabric GameProvider 插件时才需要 |
| **MCML SPI** | 那是 MC ModLauncher 的启动期 SPI（`ITransformationService` / `ILaunchPluginService` …），依赖 securejarhandler 的 module layer；Puzzle 用自己的 `Launch→Bootstrap` 替代了 ModLauncher，有自己的 `kernel.spi.PlatformAdapter`。真需要 coremod 支持走 §5.3 的原生 SPI，不背 ModLauncher 兼容包袱 |

## 7. 连带缺口（核查时顺手发现，建议一并修）

| 缺口 | 位置 | 说明 |
|---|---|---|
| AW `transitive-*` 前缀被忽略 | `aw/AccessWidener.java` `parse` | 见 §4.1 |
| AT 的 SRG 名空转 | `aw/AccessWidener.java` `parseAt` | 见 §5.2 |
| `FabricMeta.entrypoint()` 不认 `{adapter, value}` | `adapter/fabric/FabricMeta.java` | 与 LanguageAdapter 一起补（§5.5） |
| NeoSPI 只有形状桩、无 services 发现 | `neoforge-shim/src/net/neoforged/neoforgespi/*` | 与 §5.3 一起补 |
| `EnumExtensionLoader` 只认 NeoForge `enumextensions.json` | `boot/EnumExtensionLoader.java` | 与 §5.1 的 `extend-enum` 合并 |
| aether `Boat$Type` 枚举扩展告警 | `docs/MATRIX.md` 第 235 轮记录 | 老缺口，非致命；Aether 的 `Rarity.AETHER_LOOT` 已由 `EnumExtensionLoader` 覆盖 |
| JarJar `${file.jarVersion}` / nested 路径 | `adapter/*` / `NestedJarExtractor` | round9 tier-b 在做 nested verify，合入后复核 |

## 8. 复核方法（下次状态变动时照做）

```powershell
# 1) AW / classtweaker / transitive
Select-String -Path "src\main\java\dev\puzzle\aw\AccessWidener.java" -Pattern "transitive-|classtweaker|extend-enum|inject-interface"
# 2) AT 的 SRG 名现状（应能搜到真实样本里的 m_/f_ 名字）
Select-String -Path "docs\HANDOVER.md","docs\FORGE_COMPAT.md" -Pattern "accesstransformer"
# 3) preLaunch / LanguageAdapter / NeoSPI / 早期加载画面（当前应全部 0 命中）
Get-ChildItem -Recurse -Include *.java -Path src,forge-shim,neoforge-shim,fabric-api-shim |
  Select-String -Pattern "preLaunch|PreLaunchEntryPoint|LanguageAdapter|ICoreMod|EarlyLoading|SplashScreen"
# 4) 现有实现锚点
Select-String -Path "src\main\java\dev\puzzle\boot\ModLoaderImpl.java" -Pattern "kinds.add"
Select-String -Path "src\main\java\dev\puzzle\boot\GameClassLoader.java" -Pattern "postStages|accessTransformersEnabled"
```

| 锚点 | 事实 |
|---|---|
| `boot/plan/LaunchPlanner.java:48` | `AccessWidener.scan(ctx.modsDir())` 在发现之前 |
| `boot/GameClassLoader.java` 的 `postStages` | `AccessWidenerTransformer` → `MixinTransformer` → 若干 PostStage → `MixinInterfaceStage` → `MutableFieldStage` → `AbstractDefaultMethodCompat`（+ opt-in `FamilyRuntime.accessTransformer()`） |
| `mixin/MixinEngine.java` | `Mixins.addConfiguration` 注册配置；`selectConfigsIndividually` 逐配置 `select/onSelect` |
| `boot/ModLoaderImpl.java` | `kinds = main + side`；`initializeClient()` 派发 `client` |
| `shim/FabricLoaderShim.java` | `getEntrypointContainers(key, type)` 支持任意 key |
| `aw/AccessWidener.java` `parseAt` | 只认 `public` / `protected`，按名入规则、无映射 |

## 9. 版本记录

- 2026-12-19 初版：对照 `26c91ab`（round8 汇总）逐条核对 17 项机制；新增本文档并同步 `README.md`、`ROADMAP.md`、`HANDOVER.md`、`FORGE_COMPAT.md` §2/§7.5、`CHANGELOG.md`。
- 2026-12-20 最终复核：Forge 长尾块（round10–round12 集成、5 条下一轮分支）收尾后重新核对 17 项，判定不变；本文档随最终收尾文档提交入库，并标注 JarJar 收尾项的真实样本现状（`outerjardemo` `constructed=false`）。