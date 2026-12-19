# 内核重写设计（"完全互通，完全兼容"）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

> 目标：把 Minecraft Puzzle 加载器**内核**（两阶段启动、类加载、适配器 SPI、重映射、生命周期、Mixin/AW）
> 从"打补丁"式实现重写为一套架构干净、可扩展、可归因的实现。
> **范围**：只动 `dev.puzzle.launch` / `dev.puzzle.boot` / `dev.puzzle.adapter` /
> `dev.puzzle.mixin` / `dev.puzzle.aw` / `dev.puzzle.api` / `dev.puzzle.compat` /
> `dev.puzzle.shim`。**不动**：`net.fabricmc.*`（src/main/java 下的 Fabric Loader API shim）、
> `fabric-api-shim/src`、`neoforge-shim/src`（这三处是"API 表面"，不是内核）。
> **硬约束不变**：模组文件字节级只读（mod-integrity）、两阶段启动、四适配器契约、
> 双端 booted=True、RIR 4/4 不回归、真实模组矩阵失败数不回升。

## 实施进度（2026-11-23）

| 阶段 | 内容 | 状态 |
|---|---|---|
| P0 | 基线锁定 | ✅ 352/4·6 + RIR 4/4 |
| P1 | 类加载管线骨架（ClassTransformer/TransformPipeline，findClass 走 pipeline） | ✅ |
| P2 | Bootstrap 拆分（BootstrapContext/LaunchPlanner/ClasspathBuilder/NestedJarExtractor/LibraryDeduper） | ✅ |
| P3 | 解析数据化（`ModResolver`，去 `puzzleslib` 硬编码） | ✅ |
| P4 | 调试清理（`Diag`，MixinEngine/ModLoaderImpl 静音，删 `registerNeoForgeMods`） | ✅ |
| P5 | compat 迁为命名 `PatchTransformer`（40 条 `appliesTo` 谓词 + `stages()` 数据化，删 `CompatTransformer`） | ✅ |
| P6 | 收尾（audit / 文档 / 发布包） | ✅ |

- 新增 `dev.puzzle.kernel`：`ClassTransformer`、`TransformPipeline`、`Diag`、`transform/{AccessWidenerTransformer,MixinTransformer,PatchTransformer}`。
- 新增 `dev.puzzle.boot.plan`：`BootstrapContext`、`LaunchPlan`、`Classpath`、`ClasspathBuilder`、`NestedJarExtractor`、`LibraryDeduper`。
- 新增 `dev.puzzle.adapter.ModResolver`。
- 最终验证（2026-11-23）：`./build.sh` EXIT=0；RIR `--only matrix-server,matrix-client,mod-integrity,world` = **4/4 PASS**；
  `./pdt status` = server 352/4 · client 352/6 · issues 11 · package yes；`./pdt audit` = 0 problems。

## 1. 现状（2026-11-23）

| 层 | 文件 | 行数 | 状态 |
|---|---|---|---|
| 阶段一入口 | `launch/Launch.java` | 222 | 手写 argv 解析，可读 |
| 阶段一安装 | `launch/MinecraftInstall.java` | 365 | 可读，含 account 替换与下载 |
| 阶段一去混淆 | `launch/GameRemapper.java` | 117 | 干净 |
| 阶段二入口 | `boot/Bootstrap.java` | 546 | **上帝方法**，内联库过滤/JiJ/去重/客户端线程/静音 |
| 阶段二类加载 | `boot/GameClassLoader.java` | 278 | **补丁堆**：CompatPatches/GeneratedClasses/AW/mixin 全硬编码 + 大量调试探针 |
| 阶段二加载 | `boot/ModLoaderImpl.java` | 223 | 含死代码 `registerNeoForgeMods()`（自我递归） |
| 适配器 SPI | `adapter/*.java` | — | 干净，但 `AdapterRegistry` 硬编码 `puzzleslib` 合并 |
| 适配器实现 | `adapter/fabric/*` | 846(max) | FabricMixinSupport 巨大 |
| Mixin | `mixin/MixinEngine.java` | 159 | 大量调试打印 |
| 兼容补丁 | `compat/*.java` | 50+ 类 | **要被吸收进转换管线** |
| 自有 API | `api/*.java` | — | 干净 |

### 现状的具体问题（重写动机）

1. **`GameClassLoader.findClass`（L170-277）是抓斗**：硬编码顺序
   `rawClassBytes → CompatPatches.apply → mixin.generateClass → GeneratedClasses.generate →
   AccessWidener.apply → mixin.transformClassBytes → defineClass`，还夹着
   `MC_LOADS`/`LAST_CONFIGS` 调试计数器（L22-24、L214-235）、
   `BuiltInRegistries` 自愈探针（L171-212）、CustomSkinLoader 特判（L74-93、L121-124）。
2. **`Bootstrap.main`（L78-382）是 300 行上帝方法**：库过滤只收 `datafixerupper`（L163-165）、
   JiJ 抽取 + fabric 模块去重 + service 去重全部内联（L210-302）、客户端初始化线程（L339-359）、
   自动连接（L360-363）、静音（L364-368）。
3. **`dev.puzzle.compat` 50+ 类是"打补丁"**：`CompatPatches.apply(name, bytes, loader)` 按类名
   做字节码改写，用户明确要求换成干净架构。
4. **散落硬编码**：`AdapterRegistry` 里 `puzzleslib` 合并（L84-89）、`MixinEngine` 里
   `fabric-loot-api` 跳过（L77-81）、`Bootstrap` 里 5 处"跳过某类"（L179-194 等）。
5. **死代码**：`ModLoaderImpl.registerNeoForgeMods()` L74-84 自我递归，从未被调用。

## 2. 目标架构

### 2.1 核心抽象：类加载 = ClassSource + ClassTransformer 管线

```
findClass(name):
  bytes = classSource.load(name)                    // 按序询问，命中即停
  for t in transformers where t.appliesTo(name):    // 按序变换
      bytes = t.transform(name, bytes)
  defineClass(name, bytes)
```

```java
package dev.puzzle.kernel;

/** 按顺序提供原始字节：jar / 目录 / 生成的类 / Mixin 合成类。 */
public interface ClassSource {
    byte[] load(String internalName);               // 未命中返回 null
}

/** 按顺序变换字节：AW 拓宽、Mixin 注入、兼容改写。 */
public interface ClassTransformer {
    boolean appliesTo(String internalName);
    byte[] transform(String internalName, byte[] bytes);
}

public final class TransformPipeline {
    public byte[] apply(String internalName, byte[] bytes);  // 遍历 transformers
}
```

内置 ClassSource（`dev.puzzle.kernel.source`）：
- `JarClassSource(Path)`：jar/目录 + 预建类索引（替代 `index()` 散落逻辑）；
- `GeneratedClassSource`：包装现有 `GeneratedClasses`；
- `MixinGeneratedSource`：`transformer.generateClass(...)`；
- （迁移期）`CompositeClassSource`：把现有 `rawClassBytes` 的父回退 / CustomSkinLoader 扫描
  收敛为可插拔 Provider，CustomSkinLoader 变为一个 `OptionalClassSource`，不再侵入 `findClass`。

内置 ClassTransformer（`dev.puzzle.kernel.transform`）：
- `AccessWidenerTransformer`：包装 `AccessWidener.apply`；
- `MixinTransformer`：包装 `IMixinTransformer.transformClassBytes`，失败降级为未变换字节；
- `CompatTransformer`：迁移期包装 `CompatPatches.apply`，逐个 patch 迁走后删除；
- 未来：`AdapterTransformer`（每个适配器可声明自己的字节变换，互不污染）。

### 2.2 Bootstrap 拆分：计划 + 执行器

```
dev.puzzle.boot
  Bootstrap          // 薄入口：解析 argv → BootstrapContext → LaunchPlanner → run
  BootstrapContext   // record(gameJar, modsDir, gameDir, mainClass, side, mcVersion, cacheDir)
  LaunchPlanner      // 产出 LaunchPlan：发现/重映射/库/JiJ/去重，纯函数
  LaunchPlan         // record(urls, localClasses, mods, mergedJars, nestedJars, mixinConfigs)
  GameClassLoader    // 只消费 LaunchPlan + TransformPipeline，不再内联任何特殊分支
  ModLoaderImpl      // 入口点分发（去掉 registerNeoForgeMods 死代码）
  ModBootstrap       // 不变
```

```java
record LaunchPlan(List<URL> urls, Set<String> localClasses, List<ModDescriptor> mods,
                  List<Path> mergedJars, List<Path> nestedJars, List<String> mixinConfigs) {}
```

从 `Bootstrap.main` 拆出的单一职责类（`dev.puzzle.boot.plan`）：
- `ClasspathBuilder`：game jar + 版本库 + puzzle.jar + mod jar + merged + nested + 普通 lib；
- `NestedJarExtractor`：JiJ（`META-INF/jars` / `META-INF/jarjar`），带深度/去重；
- `LibraryDeduper`：fabric 模块取最新版、service 签名去重（把散落逻辑集中）；
- `ClientInitSupport` / `AutoConnectSupport` / `AudioMute`：客户端专用，移到独立类。

### 2.3 解析：策略数据化，去硬编码

```
dev.puzzle.resolve
  ModResolver        // 发现结果 → 去重 + 合并，规则来自策略表
  DedupPolicy        // 平台优先级 + 同平台取高版本（把 platformRank/compareVersions 移来）
  MergePolicy        // 按 id 声明"合并其平台类"，替代 AdapterRegistry 里硬编码 puzzleslib
```

`AdapterRegistry` 只负责"逐适配器尝试 + 并行 + 失败隔离"，去重/合并交给 `ModResolver`。
`puzzleslib` 变成 `MergePolicy` 表里的一条数据，不是 if 分支。

### 2.4 移除调试探针

- 删除 `GameClassLoader` 的 `MC_LOADS`/`LAST_CONFIGS`/`BuiltInRegistries` 自愈探针；保留的
  诊断统一走一个 `Diag` 门面（`-Dpuzzle.debug.*` 才输出）。
- `MixinEngine` 的逐条 `System.out` 打印收敛为 `-Dpuzzle.debug.mixin` 下输出，默认只留一行
  `mixin ready (N configs)`。

## 3. 迁移计划（每步：build + matrix + RIR 不回归）

原则：**行为不变，结构先动，补丁后迁**。任何一步都不能让矩阵失败数回升。

1. **P0 基线锁定**：先跑 `./pdt matrix` + `python3 tools/reference_check.py` 记录当前 352/4·6
   基线，确认从干净状态开始。
2. **P1 骨架落地**：新增 `dev.puzzle.kernel` 包（ClassSource/ClassTransformer/TransformPipeline/
   ClassSource 实现），`GameClassLoader.findClass` 改为调用管线，但管线内顺序与旧代码完全一致
   （CompatPatches/GeneratedClasses/AW/mixin 顺序逐一映射）。旧 `rawClassBytes` 逻辑保留为
   CompositeClassSource 的一部分。验证：矩阵 + RIR 不回归。
3. **P2 Bootstrap 拆分**：`LaunchPlanner`/`ClasspathBuilder`/`NestedJarExtractor`/`LibraryDeduper`
   从 `Bootstrap.main` 抽出，`main` 变薄。验证不回归。
4. **P3 解析数据化**：`ModResolver` + 策略表，去 `AdapterRegistry.puzzleslib` 硬编码。
5. **P4 调试清理**：删探针，收敛 Diag；删 `registerNeoForgeMods` 死代码。
6. **P5 compat 迁移**：`CompatPatches` 里的每条 patch 逐个迁为命名 `ClassTransformer`
   （带 `appliesTo` 谓词），迁移一条删一条，直到 `CompatTransformer` 可为空。
7. **P6 收尾**：`pdt audit`、文档（ARCHITECTURE/COMPATIBILITY/MATRIX）、发布包、问题账本。

## 4. 不回归验收（每步）

1. `./pdt matrix`：server 352/4、client 352/6 **不回升**（失败只降不升）。
2. `python3 tools/reference_check.py`：RIR 4/4（matrix-server / matrix-client / mod-integrity / world）。
3. `mod-integrity`：所有模组 SHA-256 不变（字节级只读）。
4. 双端 booted=True。
5. `./pdt package` 仍产出 `dist/Puzzle-0.1.0.zip`（含 scl_launch.py + docs）。

## 5. 本轮不做（显式排除）

- 不重写 `net.fabricmc.*` / `fabric-api-shim` / `neoforge-shim` 的 API 表面（那是"兼容层"，
  不是"内核"；后续单独推进）。
- 不引入新依赖（tiny-remapper / mixin / ASM / gson 维持现状）。
- 不改变两阶段进程边界与 `tools/scl_launch.py` 契约。

## 6. 后续架构方向：共享 Minecraft + 生态子沙盒 + shim 桥（2026-11-23）

> 结论：**"先补桥，再谈隔离"**。现在缺的是桥（API 表面），不是沙盒。

### 6.1 为什么 Minecraft 不能被沙盒化

MC 全局状态是**静态单例**：`BuiltInRegistries` / `Blocks` / `Items` / `Minecraft` 全是
`static`。若把各生态分别放进独立类加载器，每个沙盒会**各自定义一份**
`net.minecraft.world.level.block.Block`、`BuiltInRegistries`、`Blocks.AIR`，导致
Fabric 模组手里的 `Blocks.AIR` ≠ NeoForge 模组手里的 `Blocks.AIR` →
`instanceof`/cast 全崩（ClassCastException）、注册表数据分叉、物品 ID 对不上、存档损坏。
**这正是 Fabric Loader / NeoForge / Forge 都不敢把 Minecraft 分开加载的原因。**

### 6.2 目标架构

```
父加载器（共享，只此一份）
  ├── net.minecraft.*        ← 游戏本体，唯一
  ├── log4j / netty / ASM / mixin / datafixerupper
  └── 所有模组都从这里拿 Minecraft 类

子沙盒 A（Fabric）   = fabric-api-shim（桥）+ Fabric 模组
子沙盒 B（NeoForge） = neoforge-shim（桥）+ NeoForge 模组
子沙盒 C（Forge）    = forge 兼容层（桥）+ Forge 模组
子沙盒 D（Puzzle 自有格式）
```

"兼容桥"即已有的 `fabric-api-shim` / `neoforge-shim`——它们把各生态 API 翻译到共享的那份
Minecraft 上（同 Fabric Loader 的 Knot、Sinytra Connector 的模式）。

### 6.3 实施顺序（渐进，每步回归 352/4·6）

1. **补桥**：补全 `neoforge-shim` / `fabric-api-shim` API 表面，消掉矩阵 11 条 issue +
   隔离区（Quark/Zeta ~80 个 NeoForge API、Cobblemon、aether、ModernUI、connector）+
   3 个 RIR demo 失败（server night-config / network 命令参数 / jij 路径）。
2. **隔离**：在桥补全、失败数逼近 0 之后，再把单一 `GameClassLoader` 拆成
   "共享 Minecraft 父加载器 + 各生态子类加载器"，作为加固项渐进引入。
   ⚠️ 现在大拆会回归——352 个在跑模组里跨生态互访（Sinytra Connector 让 Fabric 模组
   看见 NeoForge 类）会立刻崩。

## 7. 兼容桥战果：352/0·0 → 357/0·0（2026-11-28）

> §6.3 第 1 步"补桥"已落地。矩阵 **server 357/0、client 357/0、issues 0**，
> RIR 4/4 回归通过。隔离区 8 个 jar 解禁 6 个，剩余 2 个判定不可行。

### 7.1 隔离区处置结果

| 模组 | 结果 | 主要缺口 / 修复 |
|---|---|---|
| Cobblemon | ✅ 解禁 | KotlinForForge 上下文桥（`KotlinContextBridge` stub `getOwningFile().moduleName()`）、NeoForge 核心 AT（545 行 `accesstransformer.cfg` → `AccessWidener.parseAt`）、15 个事件/工具类 |
| Zeta | ✅ 解禁 | 20 个缺失 API 类、`MobSpawnEvent`/`FinalizeSpawnEvent` 层级按 NeoForge 重写、`ScreenEvent`/`ContainerScreenEvent` 全套内类、`Event.isCanceled` 基类能力 |
| Quark | ✅ 解禁 | `NeoForgeAdapter.parseDependencies`（解析 `[[dependencies.*]]`，修 Zeta-before-Quark 顺序）、`IModFileInfo.getFile`、`BlockEntityTypeAddBlocksEvent` |
| ModernUI | ✅ 解禁 | `@Mod.dist`/`@OnlyIn` 入口区分（ASM `visitArray`/`visitEnum`）、`ModConfigSpec.defineList(Supplier,Predicate)` |
| Create 三附属 | ✅ 解禁 | `ConditionalOpsCompat`（运行时改父类为 `RegistryOps`）、`ModContainer implements IModInfo`、`RecipeType.simple`、`NeoForgeExtraCodecs.withAlternative`、`DataMapType.synced`、`DeferredItem.createItem` |
| aether | ✅ 解禁 | NeoForge 枚举扩展（`IExtensibleEnum`/`EnumProxy` shim + `EnumExtensionLoader` 读 `META-INF/enumextensions.json`，MethodHandles 造枚举常量 + `Unsafe` 追加 `$VALUES`）、26 个缺失类、命名空间木种（`SheetsCompat`/`SheetsBridge` 处理 `aether:skyroot`） |
| connector / forgified-fabric-api / ConnectorExtras | ❌ 不可行 | 自带完整 Fabric Loader 运行时，与 Minecraft Puzzle 的 Launch/类加载/注册表接管根本冲突；需重写为"在 Minecraft Puzzle 内嵌一个 Fabric Loader"，等价于合并两个加载器，不在本路线内 |

### 7.2 新引入的通用机制（可复用）

- **NeoForge 枚举扩展**（`EnumExtensionLoader`）：读 mod jar 的 `META-INF/enumextensions.json`，
  支持 JSON 字面量 / `{class,field}`（EnumProxy）/ `{class,method}` 三种参数形式；server 侧跳过
  `net.minecraft.client.*` 枚举；必须在 `BuiltInRegistries.bootStrap` 之后、mod 构造之前执行。
- **NeoForge 核心 AT**：`src/main/resources/dev/puzzle/aw/neoforge.accesstransformer.cfg`，
  由 `AccessWidener.parseAt` 在解析 mod AW 前加载；AT 的 method 条目是 `name(desc)` 单 token。
- **命名空间木种**：`SheetsCompat` + `SheetsBridge`（`Sheets.createSignMaterial`、
  `ModelLayers.createSignModelName` / `createHangingSignModelName`）。
- **杂项桥**：`GeckoLibClientCompat`（补 `init()`）、`PackRepositoryAccessorCompat`
  （PuzzlesLib Fabric accessor 接口）、`LoadingModList.getModFileById` 对未知 id 返回 null
  （否则所有 `isModLoaded` 恒真）、`MixinTransformer` 跳过 `*Accessor`/`*Invoker`。

### 7.3 最终验证（2026-11-28）

- **矩阵**：server `booted=True loaded=357 failed=0`，client `loaded=357 failed=0`，`./pdt issues` = 0。
- **RIR 全量 11/11 PASS**（image / server / client / network / jij / integrity / world /
  mod-integrity / mod-duplicates / matrix-server / matrix-client）。
- `./pdt audit` = 0 problems；`./pdt package` 重建 `dist/Puzzle-0.1.0.zip`（5131 KiB）。
- 基线（352/0·0）→ **357/0·0**，失败数只降不升，模组字节级只读（mod-integrity PASS）。
- 发现并修复的回归：`PackRepositoryAccessorCompat` 无条件嫁接 PuzzlesLib accessor 接口，
  导致无 PuzzlesLib 的 demo 场景 `NoClassDefFoundError`；现改为仅当
  `loader.getResource("fuzs/puzzleslib/fabric/mixin/accessor/PackRepositoryFabricAccessor.class")`
  存在时才打补丁。

## 8. 事件分发补齐与客户端 UI（2026-11-28）

### 8.1 真实的事件分发

调查用户实例（1.21.1-puzzle，124 模组，Create 生态）按 E 打开创意栏崩溃时发现：Minecraft Puzzle 只 fire
过 `GameStartingEvent` / `RegisterCapabilitiesEvent` / `RegisterPayloadHandlersEvent` /
`ServerStartedEvent`，而 **`RegisterEvent` 与全部 FML 生命周期事件从未 fire**。

后果：`registrate`（Create 及其附属的注册框架）通过
`AbstractRegistrate.registerEventListeners(IEventBus)` → `event.register(ResourceKey,
Consumer<RegisterHelper>)` 注册方块/物品，事件不来就全都留在 PENDING 里，注册表里没有；
`AeroworksBlocks.GYROSCOPE.asItem()` 拿到 null → 原版 `CreativeModeTab.buildContents` NPE → 崩溃。

补齐内容：

| 组件 | 位置 | 说明 |
| --- | --- | --- |
| `RegisterEvent` | `neoforge-shim/.../registries/RegisterEvent.java` | 按 NeoForge 真实签名重写；`RegisterHelper` 是 **interface**（registrate 走 invokeinterface） |
| `RegisterEventDriver` | `neoforge-shim/.../registries/RegisterEventDriver.java` | 遍历 `BuiltInRegistries.REGISTRY`，对每个 mod 的 bus 各 post 一次 |
| `LifecycleEventDriver` | `neoforge-shim/.../fml/event/lifecycle/LifecycleEventDriver.java` | `FMLCommonSetupEvent` → `InterModEnqueueEvent` → `InterModProcessEvent` → `FMLClientSetupEvent` / `FMLDedicatedServerSetupEvent` → `FMLLoadCompleteEvent` |
| `IEventBus` / `EventBus` | `neoforge-shim/.../bus/api/` | `addListener(Consumer)` 等重载不再 no-op，用 `TypeResolver.resolveRawArgument` 解析事件类型 |
| `DeferredRegister.flushAll()` | `neoforge-shim/.../registries/DeferredRegister.java` | 改为可重复调用（生命周期事件里模组会继续 queue） |

两条必须记住的教训：

- **`IEventBus.addListener(Consumer)` 长期是空实现**。它比"事件没 fire"更隐蔽：listener 注册成功
  但永远收不到事件，日志里也看不出异常。补全后矩阵的注册量从 `items 1677 / blocks 1377`
  涨到 `items 3213 / blocks 1852`。
- **registrate 会把注册交给"错误的"注册表事件**（实测
  `wanted minecraft:sound_event during event for create:mounted_item_storage_type`）。
  NeoForge 下这种错位不会发生，所以 registrate 没有防御。处理方式：不再丢弃，按
  `key.location()` 从 `BuiltInRegistries.REGISTRY` 找到真正的注册表再注册。

### 8.2 Create 自定义注册表的 intrusive holder

Create 用 `Registry.createIntrusiveHolder(...)` + `withIntrusiveHolders` 建自有注册表。部分 holder
没人绑定，原版 `MappedRegistry.freeze()` 会 `IllegalStateException: Some intrusive holders were not
registered` 直接中断服务器启动。

`src/main/java/dev/puzzle/compat/MappedRegistryFreezeCompat.java` 在 `freeze()` 入口把
`unregisteredIntrusiveHolders` 置 null（丢几个条目，而不是起不来）。

> 踩坑：同一位置尝试过给 `register()` 插"重复注册返回已有 holder"的分支，
> 直接让 `BuiltInRegistries.<clinit>` `VerifyError`——在 `ClassWriter(0)` 下插分支会破坏
> StackMapTable。带分支的插桩必须 `ClassWriter(COMPUTE_FRAMES)` + 自定义
> `getCommonSuperClass`（返回 `java/lang/Object`）。

### 8.3 渲染器 null 注册

事件补齐后模组开始真正注册渲染器，暴露一类崩溃：模组把查不到的 `BlockEntityType` / `EntityType`
（null）传给 `BlockEntityRenderers.register` / `EntityRenderers.register`，原版把 null 键塞进 map，
随后 `createEntityRenderers` 抛 `Failed to create model for null`，整个客户端挂掉。

`BlockEntityRenderersCompat` / `EntityRenderersCompat` 在两个 `register` 头部插
`ALOAD 0; IFNONNULL; RETURN`（`COMPUTE_FRAMES`），丢弃 null 注册而不是崩溃。
（注意：静态方法里参数从局部变量 0 开始——第一版写成 `ALOAD 1` 等于检查 provider，永远不会触发。）

### 8.4 全景图与界面挂载

- `PanoramaCompat`：模组可能让 `Screen` 早于 `Minecraft` 实例初始化，`PanoramaRenderer` 缓存的
  `minecraft` 字段为 null → `renderPanorama` NPE。改为在 `render()` 头部刷新该字段（先去掉
  `ACC_FINAL`），实例仍为空时跳过这一帧。
- `MinecraftTickCompat` 在 `Minecraft.tick()` 头部挂 `PuzzleScreenHooks.tick()`，由它给
  `TitleScreen` / `PauseScreen` 加「模组」按钮、给创意栏加翻页按钮。
- 详见 `docs/CLIENT_UI.md`。

### 8.5 验收

```bash
./build.sh                                   # EXIT=0
python3 tools/reference_check.py             # 11/11 PASS
./pdt status                                 # server 357/0、client 357/0、issues 0
./pdt audit                                  # 0 problems
```

## 9. Forge 块路线纠正 — P1/P2 内核原语与链接审计（2026-12-18）

> 依据《Forge 块路线纠正与重构方案》（`C:\Users\Administrator\Doubao\chats\2026-12-18\new-chat-6\forge块重构方案.md`），
> 按 Strangler 方式先落 P1（内核 Pipeline 原语 + 边界门禁）与 P2 的链接审计器。不变量与平台语义见
> `docs/adr/0001-kernel-invariants.md`。

### 9.1 已落地

| 项 | 落点 | 说明 |
|---|---|---|
| 变换阶段契约 | `dev.puzzle.kernel.TransformStage` | `REMAP → PATCH → ACCESS → MIXIN → DIST → FRAMES → POST`，枚举序即契约 |
| 上下文/侧/层级解析 | `TransformContext`、`TransformSide`、`HierarchyResolver` | `TransformContext` 携带类名、loader、逻辑侧、平台串、`commonSuperClass` 解析器 |
| 归因异常 | `TransformException` | 失败时带 stage/owner/transformer 与归因报告文本 |
| 流水线原语 | `TransformPipeline` | 按 `(stage, priority, 注册序)` 稳定排序；归因（仅记录发生字节变化的步骤，`-Dpuzzle.debug.transform=true` 记录全部）；`-Dpuzzle.dump.transform=<dir>` 落盘每步 before/after（含 `failed/`）；冲突检测（同阶段重名 / 非 0 同优先级跨 owner）；可选缓存 `-Dpuzzle.transform.cache=true`（键含类名/侧/平台/快照哈希/输入哈希） |
| 扩展点 | `ClassTransformer` 默认方法 | 新增 `stage()/priority()/owner()/name()/transform(TransformContext,byte[])`，旧实现零改动兼容 |
| 兼容补丁接入 | `PatchTransformer` | 默认 `PATCH/0/compat:<name>`，另有显式 stage/priority/owner 构造器 |
| 类加载接线 | `GameClassLoader` | `compat`/`post` 两条管线带阶段元数据构造；`defineClass` 捕获 `VerifyError/ClassFormatError/IllegalAccessError/NoClassDefFoundError` 时打印归因报告并落盘最终字节。阶段归类后顺序与旧硬编码链逐项一致：compat 全 `PATCH`；post = `ACCESS(AW) → MIXIN → POST(BlockPostStage, BlockEntityTypePostStage, DimensionDataStoragePostStage, MixinInterfaceStage, MutableFieldStage, AbstractDefaultMethodCompat)` |
| 平台 SPI（薄层） | `dev.puzzle.kernel.spi.{PlatformAdapter,PlatformAdapters,RegistryMode}` | 四个适配器同时实现 `PlatformAdapter`（Forge/NeoForge=`STAGED`，Fabric/Native=`EAGER`）；`AdapterRegistry` 静态注册；`Bootstrap` 把活跃平台集合写入 `puzzle.platform`（混合包用 `+` 连接） |
| 链接审计器（kernel-diag） | `dev.puzzle.diag.{LinkageAuditor,LinkageReport,LinkageAuditMain}` + `tools/linkage_audit.sh` | ASM 扫描 mod jar 类/方法/字段/indy 引用，与运行时（game jar + build/classes + libs + libraries 目录递归）做差集，按 `patch-rule`（原版成员）/`shim`（平台 API）/`unsupported` 归类，输出 `linkage-report.json` |

### 9.2 门禁（G1 / G2 / G5）

```bash
./build.sh                 # EXIT=0
./tools/kernel_gate.sh     # I1/I2 边界扫描 + G2 pipeline 自测（36 项）
python3 tools/check_boundaries.py --json
# 链接审计（G5，只报告不阻断）：
java -cp "build/classes;libs/*" dev.puzzle.diag.LinkageAuditMain \
  --mods run-test/mods --runtime run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar \
  --runtime build/classes --runtime libs --runtime "<PUZZLE_META>/libraries" \
  --game-jar run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar --out linkage-report.json
```

- `check.sh` 在 `./build.sh` 后自动执行 `./tools/kernel_gate.sh`。
- G1 结果：`dev.puzzle.kernel`（含 `kernel.transform`、`kernel.spi`）零平台/原版类型依赖（I1 PASS）；全仓 `defineClass(` 仅 `GameClassLoader` 一处（I2 PASS）；advisory：kernel 仍有 3 个文件引用 `dev.puzzle.{compat,mixin,aw}`（后续迁出）。
- G2 结果：`KernelPipelineSelfTest` 36 项检查全过（阶段/优先级排序、冲突检测、归因、失败报告、dump、幂等、缓存、上下文与 null 语义）。
- G5 实跑（`run-test/mods` 14 个 mod，含 6 个真实 Forge 模组）：缺失 25 项 = `patch-rule` 8 + `unsupported` 17 + `shim` 0。
  - 8 项 patch-rule 全部是 Forge 打在原版类上的扩展成员：`KeyMapping` 的 `hasKeyModifierConflict/setKeyModifierAndCode/setToDefault` 与 Forge 构造器、`CommandSourceStack#getUnsidedLevel`、`EntityType#getTags`、`BucketItem#getFluid`、`GuiGraphics#drawString(Font,String,FFIZ)`；
  - 17 项 unsupported 为可选联动/传递依赖或库版本差异（Searchables、ModMenu/ClothConfig 联动类、Guava `ImmutableList.toImmutableList`、DFU `DataResult.getOrThrow`）。

### 9.3 尚未做（P2 尾/P3/P4/P5）

- kernel-mapping 迁出（`FabricRemapper` 仍在 adapter）、invokedynamic/lambda 重写、refmap 读写；
- kernel-patch 数据化：`CompatPatches` 仍为 207 类注册表，按审计清单逐条转为声明的 `PatchRuleSet`；
- P3 Mixin 决策门（上游 Mixin 0.8.7 与 MixinExtras 0.4.1 已 vendored，`IMixinEngine` 抽象与差分测试未建）；
- P4 `platform-forge-family` 重建：RegistrService 暂存/冻结、双总线、能力/网络、AT/AW 统一访问变更表、DistCleaner；
- Tier A 探针 mod（`probe-linkage` 等 8 个）与 Tier B 8 个真实 mod 的 CI 矩阵；
- HANDOVER / FORGE_COMPAT 中的批次 6 事项未动。
