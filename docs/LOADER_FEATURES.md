# 加载器扩展机制对照（Loader Feature Matrix）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

> **对照基线（2026-12-20 最终）**：PR 分支 `longtail/forge` = 上游 `upstream/main` @ `266b771`（已含 PR #15：L0/L3/L1、`EventBridgeRules`、`gen_shims.py`、`src-gen`、`probe-eventbridge` 与加载器扩展补齐）合并 Forge 长尾块（`693e7c1`：W2-2/W2-13b/W2-15/W3-3/W2-16 及 AT SRG→Mojmap 映射）。本文逐条以合并后的代码为准复核 17 项扩展机制：**12 项已有/等价、4 项半有、1 项没有（不建议 1:1）**。旧版（2026-12-19 对照 `26c91ab`）的「7 已有 / 3 半有 / 7 没有」已随上游加载器扩展与 AT 映射落地而过时。

## 1. 这份清单是什么

社区/评审里流传一份「加载器扩展机制」清单，把 **Fabric / Quilt / Forge / NeoForge / ModLauncher / Mixin** 六家的扩展点混在一起列成 17 项。合并 `upstream/main` 后逐条对代码复核，结论分三类：

| 分类 | 数量 | 条目 |
|---|---:|---|
| 已有 / 能力等价 | 12 | AccessTransformer、AccessWidener、Mixin、ASMTransformer、preLaunch、IMixinConfigPlugin、GamePatch（等价）、LanguageAdapter、JarInJar、EventBus、早期加载画面、自定义入口点 |
| 半有（只做了部分语义） | 4 | ClassTweaker、NeoSPI、Interface Injection、Extensible Enum |
| 真没有（不建议 1:1） | 1 | MCML SPI（`ITransformationService` / `ILaunchPluginService` 依赖 securejarhandler module layer；Puzzle 用自己的 `Launch→Bootstrap` + `AsmTransformer`/`ICoreMod` 桥替代） |

一句话结论：内核已有 `TransformPipeline`（7 阶段可归因）、`GameClassLoader`、上游 Mixin 0.8.7 + MixinExtras 与三套 shim；当前剩余缺口集中在 **ClassTweaker 的 `inject-interface` / `extend-enum` 新指令、NeoSPI 的 locator / 依赖发现、Fabric `extend-enum` 与 Forge 老 `IExtensibleEnum` 入口、FML earlyWindowProvider API、Kotlin `ILanguageAdapter` 适配**，不再存在「preLaunch / LanguageAdapter / ASMTransformer / 早期加载画面整块没有」的旧结论。

## 2. 对照总表

| # | 条目 | 来源 | 是什么 | 现状（代码依据） | 判定 |
|---|---|---|---|---|---|
| 1 | **AccessTransformer** | Forge / NeoForge | `META-INF/accesstransformer.cfg`：放宽类/字段/方法访问级、`-f` 去 final | `AccessWidener.scan` 读 mod 的 `META-INF/accesstransformer.cfg` 与内置 `neoforge.accesstransformer.cfg`；`parseAt` 已接共享 `AtSrgMapper`（外部映射文件 → version-json mappings → MCPConfig/Forge srg → AT 行内 `#` 注释提示 → 保留原样并汇总告警），支持 `public`/`protected` 与 `-f`；另有 opt-in 家族桥 `AccessTransformerBridge` → `AccessChangeTable` → `AccessChangeTransformer`。`PlatformForgeFamilyAtSrgSelfTest` 34 断言覆盖 SRG 方法/字段/描述符/未映射告警。**限制**：AT `private`/`private-f` 不处理（Puzzle 只做放宽）；外部映射缺失且无行内注释的 SRG 条目无法命中，仅记日志不报错 | **有**（SRG→Mojmap 已补） |
| 2 | **AccessWidener** | Fabric | `accessWidener v1/v2`：class/method/field 的 accessible / extendable / mutable | `AccessWidener.parse` + `AccessWidenerTransformer`（ACCESS 阶段）；支持 `accessWidener` 与 `classTweaker` v1/v2 头、`transitive-*` 前缀、`extendable`/`mutable` 隐含 accessible、Quilt `quilt.mod.json` 的 `access_widener`、`.accesswidener`/`.classtweaker` 扫描、嵌套 jar 两层；intermediary 名经 `FabricMappingIndex` 映射 | **有** |
| 3 | **Mixin** | SpongePowered | 加载期字节码注入（`@Inject` / `@Redirect` / `@Overwrite`…） | 真跑上游 Mixin 0.8.7 + MixinExtras（`libs/`）；`MixinEngine` 经 `Mixins.addConfiguration` 逐配置注册 → `MixinTransformer`（MIXIN 阶段）→ `GameClassLoader` 流水线；自研注入器 `kernel/mixin/self/*` 为备用路线 | **有** |
| 4 | **ClassTweaker** | Fabric | AW 更名升级后的新格式（`.classtweaker`，头 `classTweaker v1/v2 <namespace>`）：AW 全部 + `inject-interface` + `extend-enum` + `transitive-*` | `AccessWidener.parse` 已识别 `classTweaker` 头与 `transitive-*` 前缀；但 `inject-interface` / `extend-enum` 行没有 action 分支，会被静默忽略。零件在：接口嫁接 `MixinInterfaceStage` + `MixinInterfaceInjection`；枚举扩展 `EnumExtensionLoader`（仅 NeoForge `META-INF/enumextensions.json`） | **半有**（头/transitive 有；inject-interface/extend-enum 缺） |
| 5 | **ASMTransformer** | Forge 老 coremod / ModLauncher 一类 | 第三方注册原始 ASM 类变换器改任意类字节码 | 已有对外 SPI：`src/main/java/dev/puzzle/api/transform/AsmTransformer.java`；`ModAsmTransformers` 在构建 `GameClassLoader` 后、任何模组类加载前扫 `META-INF/services/dev.puzzle.api.transform.AsmTransformer` 并接入 PATCH 阶段（可由 `delegate.stage()` 指定阶段）；同时扫 NeoForge/Forge `ICoreMod` 服务，经 `ModLauncherTransformerAdapter` 把 `ITransformer` 包成 `ClassTransformer`（支持 CLASS/PRE_CLASS/METHOD/FIELD 目标与 vote）。**限制**：旧 Forge `IClassTransformer` 不直接适配；`ICoreMod` 走 `META-INF/services` 而非 ModLauncher 启动期 SPI | **有**（最小闭环） |
| 6 | **preLaunch** | Fabric Loader | 最早入口点：`fabric.mod.json` 的 `preLaunch` key（`PreLaunchEntrypoint.onPreLaunch()`） | `net/fabricmc/loader/api/entrypoint/PreLaunchEntrypoint` 与 `dev.puzzle.api.PreLaunchEntrypoint` 已建；`ModLoaderImpl.dispatchPreLaunch()` 在 `Bootstrap` 阶段、模组初始化前派发 `preLaunch` 入口点（`Bootstrap` 调用）；静态入口与实例入口均可。**限制**：时序在 `Bootstrap` 内（`Launch` 已解析安装并启动子进程），不是游戏 Main 之前的独立进程阶段 | **有**（时序为 Bootstrap 阶段） |
| 7 | **IMixinConfigPlugin** | Mixin | 配置插件接口（mixins.json 的 `"plugin"`）：`onLoad` / `shouldApplyMixin` / `getMixins` / `preApply` / `postApply` | 走上游 Mixin 自带：配置经 `Mixins.addConfiguration` 交给 0.8.7；`MixinEngine.selectConfigsIndividually` 逐配置 `select/onSelect`（单配置隔离） | **有** |
| 8 | **NeoSPI** | NeoForge | `net.neoforged.neoforgespi.*`（`META-INF/services` 发现）：`ICoreMod` / `ITransformer`、`IDependencyLocator`、`IModFileCandidateLocator` 等 | **部分有**：`ICoreMod` / `ITransformer` 已能经 `META-INF/services/net.neoforged.neoforgespi.coremod.ICoreMod` 发现并桥接进 PATCH 阶段（Forge `forgespi.coremod.ICoreMod` 同）；`neoforgespi.language.*` / `locating.*` 仍主要是形状桩；`IDependencyLocator` / `IModFileCandidateLocator` / `ITransformationService` 未实现 | **半有** |
| 9 | **GamePatch** | Fabric Loader 内部 | `net.fabricmc.loader.impl.game.patch.GamePatch`：类加载前用 ASM 改游戏类，不是给模组的公开 API | **形式不同、能力等价**：Puzzle 走自己的 `Launch→Bootstrap→GameClassLoader` + 主类替换 + 同一条 TransformPipeline，不走 Fabric 的 GameProvider / GamePatch | **等价**（不算缺口） |
| 10 | **LanguageAdapter** | Fabric（Forge 侧 `ILanguageAdapter`） | `fabric.mod.json` 的 `languageAdapters` + `net.fabricmc.loader.api.LanguageAdapter`：让 Kotlin 等非 Java 模组用对象 / 伴生对象当入口点 | `LanguageAdapter` / `LanguageAdapterException` API 已建；`FabricMeta` 解析 `languageAdapters` 与 `{adapter, value}` 入口点；`LanguageAdapters` / `Entrypoints.instantiate(..., adapter)` 在入口点实例化时调用适配器。**限制**：仅 Fabric 机制；Forge `ILanguageAdapter`（Kotlin for Forge 的容器对象模型）未适配 | **有**（Fabric 路线） |
| 11 | **MCML SPI** | MC ModLauncher（BootstrapLauncher） | `ITransformerDiscoveryService` / `ITransformationService` / `ILaunchPluginService`，`META-INF/services` 发现；Forge / NeoForge coremod 挂这层 | **没有，且架构上已换掉**：Puzzle 用自己的 `Launch→Bootstrap` 顶替 BootstrapLauncher，有自己的 `kernel.spi.PlatformAdapter`；shim 只有 `cpw.mods.modlauncher.api.ITransformer` 等形状与 `ICoreMod` 适配桥，没有 `ITransformationService` 启动期 SPI | **没有**（不建议 1:1） |
| 12 | **JarInJar** | Fabric `META-INF/jars/`，Forge/NeoForge `META-INF/jarjar/` | 依赖 jar 嵌套进 mod jar，递归解出上 classpath、发现嵌套 mod | 有：`AdapterRegistry` 递归读两家嵌套 jar，`NestedJarExtractor` / `ClasspathBuilder` 解出上 classpath，`AccessWidener.scan` 也向下两层，`FabricLoaderShim` nested mods API 有；`ForgeAdapter` 替换 `${file.jarVersion}`。**限制**：真实 JarJar 样本的 nested 路径边界仍按样本日志复核（`outerjardemo` 在 round12 矩阵进世界但 `constructed=false`） | **有**（收尾项随真实样本复核） |
| 13 | **EventBus** | Forge / NeoForge | `@SubscribeEvent` / `@EventBusSubscriber`、优先级、可取消、receiveCanceled、mod bus / game bus | 有：forge-shim `EventBus` + `eventbus.api.*`；neoforge-shim `net.neoforged.bus.api.*`；家族侧 `platform/forge/family/lifecycle/EventBus` + `DualBus`；native `dev.puzzle.api.EventBus`。Forge 事件族已扩到 `PatchRules` 声明式 `EventBridgeRules` + `probe-eventbridge`（上游 PR #15）；Forge 长尾 W2-9b 补 shutdown/start、type guard、异常参数、派发快照、`@Cancelable` 父类链（28 断言） | **有** |
| 14 | **Interface Injection** | Fabric ClassTweaker `inject-interface`；Mixin `implements` | 给已有类挂接口 | **半有**：Mixin `implements` 走上游 Mixin 生效，`MixinInterfaceStage` + `MixinInterfaceInjection` 兜底；但 ClassTweaker `inject-interface` 指令未解析（同 #4） | **半有** |
| 15 | **Extensible Enum** | NeoForge `IExtensibleEnum` / `EnumProxy` + `META-INF/enumextensions.json`；Forge 老式 `IExtensibleEnum.createEnum`；Fabric `extend-enum` | 给已加载枚举加常量 | **NeoForge 路线有、其余没有**：`boot/EnumExtensionLoader` 读 `META-INF/enumextensions.json`（JSON 字面量 / `{class,field}` EnumProxy / `{class,method}` 三种参数，`MethodHandles.privateLookupIn` + Unsafe，bootStrap 后 / 构造 mod 前，刷新 MobCategory / Rarity / GrassColorModifier 缓存；另有 `BUILTIN_EXTENSIONS`）；缺 Forge 老 `IExtensibleEnum` 与 Fabric `extend-enum` | **半有** |
| 16 | **早期加载画面** | Forge / NeoForge FML early window | mod 加载阶段（游戏主窗前）弹出的独立进度窗：`fml.toml` 的 `earlyWindowProvider`，NeoForge 另有 `IEarlyLoadingScreenExtension` 供改画面；Fabric 无内置 | 有：`boot/EarlyLoadingScreen`（Swing `JWindow` + 进度条，`Bootstrap` 启动时打开并更新状态；`-Dpuzzle.offscreen=true`、headless、`-Dpuzzle.earlyScreen=false` 时跳过）。**限制**：只提供内置早期画面，不复刻 FML `earlyWindowProvider` / `IEarlyLoadingScreenExtension` 生态配置点 | **有**（内置实现） |
| 17 | **自定义入口点** | Fabric `entrypoints` 任意 key | 入口点不限于内置 key：`fabric.mod.json` 的 `entrypoints` 可写任意 key，别的 mod 用 `FabricLoader.getEntrypoints("key", Type.class)` 取 | **Fabric 路线有**：`FabricMeta` 把任意 key 全量读进 map；`FabricLoader` / `FabricLoaderShim` 提供 `getEntrypoints` / `getEntrypointContainers` 按任意 key 取；内置派发已含 `main` / `client` / `server` / `preLaunch`。**限制**：native `dev.puzzle.api.Loader` 仍只约定内置入口点，未暴露按任意 key 查询的 Loader API | **有**（Fabric 路线） |

## 3. 当前真正剩余的缺口（按优先级）

### 3.1 ClassTweaker 的 `inject-interface` / `extend-enum`

- `AccessWidener.parse` 已认 `classTweaker v1/v2` 头与 `transitive-*`，缺 `inject-interface` / `extend-enum`（含 `transitive-` 形式）指令。
- 落地方向：`inject-interface` 在 `AccessWidenerTransformer.visit` 往 `interfaces` 追加（去重，归因到 AW）；`extend-enum` 复用 `EnumExtensionLoader` 的枚举常量追加逻辑，把来源从 `enumextensions.json` 扩到 classtweaker 行。
- 验收：自造 classtweaker 样例（接口 + 枚举各一）接入 `kernel_gate` 自测。

### 3.2 NeoSPI 的 locator / 依赖发现

- 已支持 `ICoreMod` / `ITransformer`（`META-INF/services`）→ `ModLauncherTransformerAdapter` → PATCH 阶段。
- 未支持 `IModFileCandidateLocator` / `IDependencyLocator` / `ITransformationService`；mod 文件发现仍由 Puzzle 自己的 `AdapterRegistry` / `ModScanner` 负责。按「真实模组报错触发」原则保留，遇到真实 NeoForge/Forge 模组依赖该 SPI 再补。

### 3.3 Extensible Enum 的非 NeoForge 路线

- 缺 Forge 老式 `net.minecraftforge.common.IExtensibleEnum` 与 Fabric `extend-enum`；NeoForge `enumextensions.json` 路线已可用。`aether Boat$Type` 告警仍是已知老问题（非致命）。

### 3.4 FML early window API / Kotlin for Forge

- 内置 Swing 早期画面已有，但未实现 FML `earlyWindowProvider` / `IEarlyLoadingScreenExtension` 扩展点。
- Fabric `LanguageAdapter` 已支持；Forge `ILanguageAdapter`（Kotlin for Forge 等）未适配；`KotlinContextBridge` 仍是独立容器桥。

### 3.5 残余收尾项

- native `dev.puzzle.api.Loader` 未暴露按任意 key 取入口点的 API。
- JarJar 嵌套路径 / `${file.jarVersion}` 已有实现，但真实 JarJar 模组（如 `outerjardemo`）仍只验证到进世界，`constructed=false`，需后续样本确认。

## 4. 复核方法（状态变动时照做）

```powershell
# 1) AW / ClassTweaker / transitive / AT SRG
Select-String -Path "src\main\java\dev\puzzle\aw\AccessWidener.java" -Pattern "classTweaker|transitive-|AtSrgMapper|inject-interface|extend-enum"
# 2) preLaunch / LanguageAdapter / ASMTransformer / ICoreMod / 早期加载画面
Get-ChildItem -Recurse -Include *.java -Path src,forge-shim,neoforge-shim,fabric-api-shim |
  Select-String -Pattern "PreLaunchEntrypoint|dispatchPreLaunch|LanguageAdapter|AsmTransformer|ICoreMod|EarlyLoadingScreen"
# 3) 生成器 / 声明式事件桥 / stub tracker（上游 PR #15）
Test-Path tools\gen_shims.py, src\main\java\dev\puzzle\kernel\patch\eventbridge\EventBridgeRules.java, conformance\tier-a\probe-eventbridge
# 4) 门禁与自测
grep -E "kernel-pipeline|at-srg|event-bridge|stub-tracker|client-only-guard|bookshelf-shim" tools\kernel_gate.sh
```

| 锚点 | 事实 |
|---|---|
| `boot/plan/LaunchPlanner.java` | `AccessWidener.scan(ctx.modsDir())` 在发现之前 |
| `aw/AccessWidener.java` `parseAt` | 已接 `AtSrgMapper`；匹配 `public` / `protected` 与 `-f`，未映射 SRG 记入 `UNMAPPED_SRG` 并在启动汇总打印 |
| `platform/forge/family/bridge/AtSrgMapper.java` | SRG→Mojmap 解析：外部映射、version-json mappings、MCPConfig/Forge srg、行内 `#` 注释提示、保留原样兜底 |
| `boot/ModLoaderImpl.java` `dispatchPreLaunch` | 派发 Fabric / Native `preLaunch` 入口点（`Bootstrap` 调用） |
| `transform/ModAsmTransformers.java` | 扫 `META-INF/services/dev.puzzle.api.transform.AsmTransformer` 与 NeoForge/Forge `ICoreMod` |
| `boot/EarlyLoadingScreen.java` | Swing `JWindow` 早期加载窗（offscreen/headless/`-Dpuzzle.earlyScreen=false` 跳过） |
| `mixin/MixinEngine.java` | `Mixins.addConfiguration` 注册配置；`selectConfigsIndividually` 逐配置 `select/onSelect` |
| `shim/FabricLoaderShim.java` | `getEntrypointContainers(key, type)` 支持任意 key |

## 5. 版本记录

- 2026-12-19 初版：对照 `26c91ab`（round8 汇总）逐条核对 17 项机制（当时 7 已有/等价、3 半有、7 没有）。
- 2026-12-20 最终复核（Forge PR 分支 `longtail/forge`）：合并 `upstream/main` @ `266b771` 后重新核对——上游加载器扩展补齐 preLaunch、ClassTweaker 头/transitive、LanguageAdapter、AsmTransformer/ICoreMod、早期加载画面，Forge 长尾补 AT SRG→Mojmap 映射（`AtSrgMapper`）；判定更新为 **12 已有/等价、4 半有、1 没有（不建议 1:1）**，并同步 `README.md`、`ROADMAP.md`、`FORGE_COMPAT.md`、`HANDOVER.md`、`CHANGELOG.md`、`LONGTAIL_PLAN.md`。