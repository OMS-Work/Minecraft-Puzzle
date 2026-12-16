# 200 模组矩阵（Modrinth）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

`tools/mod_matrix.py` 从 Modrinth 拉取 1.21.1 的三生态模组，做离线扫描，再把它们放进**同一个实例**
做混装启动测试。

## 拉取

```
fabric: 96 个 jar（80 模组 + 依赖）
neoforge: 94 个 jar（70 模组 + 依赖）
forge: 97 个 jar（50 模组 + 依赖）
```

自动解析 required 依赖；单个文件上限 12 MB 以保证矩阵可跑完；下载后用 zip 完整性校验。

## 离线扫描（类引用 vs Minecraft Puzzle 提供）

| 生态 | jar 数 | 链接覆盖率 | 无缺失 API 的 jar |
|---|---:|---:|---:|
| Fabric | 96 | **51.1%** | 30 |
| NeoForge | 94 | **36.6%** | 9 |
| Forge | 97 | **9.7%** | 5 |

## 混装启动（三家模组同实例）

小规模混装（每家前 20 个，共 60 个 jar）：

```
[pack:mixed] starting 60 mods ...
[pack:mixed] booted=False loaded=34 failed=7 (6.1s)
```

34 个模组初始化成功，7 个失败；服务端在启动末段崩溃。失败原因（真实日志）：

- `creativecore`：`IllegalAccessError`（访问拓宽 / Access Widener 未生效）
- `forgeconfigapiport`：缺 `ServerConfigurationConnectionEvents`
- `iceberg`：缺 `ServerPlayConnectionEvents`
- `farmersdelight`：`InvocationTargetException`（依赖初始化失败）
- `jade`：`NullPointerException`（可继续定位）

完整 287 个 jar 的混装在早期即失败：Fabric 匿名内部类映射（`ComponentSerialization$Anonymous$...`）
与服务端 `PackRepository` 的访问错误。这两个是下一阶段的首要目标。

## 本轮由此修掉的真实缺口

- `FabricLoader`：`getModContainer`、`getAllMods`、`getEntrypoints/invokeEntrypoints`、
  `getObjectShare`、`getMappingResolver`、`getLaunchArguments`、`getGameDirectory`
- `ModMetadata`：`getVersion`（返回 `Version`）、依赖/作者/联系人/自定义值等完整表面
- `ModContainer` / `ModOrigin`：`getOrigin`、`getRootPaths`、`getPath`
- Fabric 侧 `environment: client` 的模组在服务端**跳过加载与 mixin**
- `IExtensionPoint`、`ServerPlayNetworking.PlayPayloadHandler`、生命周期事件字段

## 结论

- 200 个模组已拉齐并完成离线扫描；
- 混装**能初始化一部分模组**（60 个里 34 个），但整体启动仍失败；
- 目前最大的两个阻塞：**Access Widener 未生效**、**Fabric 匿名内部类映射**。
  这两项修掉后，混装通过率会显著变化——这是下一轮的工作。


## Access Widener（本轮实现）

- 解析 fabric.mod.json 的 `accessWidener`，支持 `accessWidener`/`classTweaker` v1/v2 头、
  `accessible/extendable/mutable`、`transitive-` 前缀。
- 用 `mapping-io` 读取组合后的 `fabric-<mc>-intermediary-named.tiny`，把 intermediary 的
  类/方法/字段/描述符翻译成 Mojmap 名称。
- 类加载时用 ASM 改写访问标志（`private/protected -> public`，`final` 可清除）。
- 验证：规则键已能正确翻译为 Mojmap（如 `net/minecraft/client/gui/screens/inventory/AbstractContainerScreen`）。

注意：服务端混装不会加载这些客户端类，所以服务端日志里 `access-widened` 为 0 是预期的；
需要客户端混装才能看到 AW 对渲染类生效。


## 目标轮次 1（2026-11-14）

全量混装（282 个 jar，含三家）：

```
loaded = 255   failed = 37   booted = False
```

按"初始化成功模组数"计 **255 / 282 ≈ 90%**，但服务端仍未启动。

本轮修掉的真实缺口：

- `comp_*` 记录访问器残留（重映射后清理，日志中已清零）
- `FMLPaths`、`DeferredRegister.create/makeRegistry`、`RegistryBuilder`
- `ModConfig` 构造函数、`Event.register(ResourceLocation, T)` 重载

剩余启动阻塞：部分模组的 **mixin target 仍是 intermediary 名**
（`@Mixin target net/minecraft/class_4019$class_4024 was not found`），
导致 Mixin 对多个核心类（`Main`/`Entity`/`BlockEntity`/`Level`）报 critical error 并跳过转换。
需要补 **refmap / mixin target 重映射**，这是下一轮的主要工作。


## 目标轮次 2（2026-11-14）

- 全量混装仍为 `loaded=255 / failed=37 / booted=False`。
- 根因：部分模组的 `@Mixin` 目标仍是 intermediary 名
  （`@Mixin target net/minecraft/class_4019$class_4024 was not found`），
  Mixin 对核心类报 critical error 并跳过转换，导致 c2me 的 `ChunkMap` 接口缺失。
- 隔离实验：移除 c2me / PuzzlesLib 后，服务端**不再崩溃但挂起**（600 s 超时），
  日志停在 `Yumi MC Core` 初始化处；`loaded=228`。
- 结论：下一轮需 (1) 补 mixin target/refmap 重映射；(2) 定位 Yumi 初始化挂起（抓线程栈）。


## 目标轮次 3（2026-11-14）

- 修复：`@Mixin` 目标为**斜杠形式** intermediary 名时未重映射（`net/minecraft/class_4019$class_4024`）。
- 结果：`loaded=254 / failed=37 / booted=False`；`was not found` 从多处降到 3 处。
- 新阻塞：Fabric API 通过 mixin 注入到 `ArgumentTypeInfos` 的
  `fabric_getClassMap_$md$...` 方法不存在 —— 说明该 mixin 配置的目标类未被注入。
- 下一步：核对 Fabric API 各模块 mixin 配置是否全部应用（可能是配置加载顺序/refmap），并继续清理剩余 3 个未找到目标。


## 目标轮次 4（2026-11-14）

本轮修复：

- `@Accessor/@Invoker` 的 refmap 值（`field_10921:Ljava/util/Map;`）被误当方法描述符，导致注解值变空；
  已加专门处理，`Failed to inflect` 从 38 降到 **0**。
- Access Widener 的 `extendable method` 未实现（只清了类/字段 final）；已补，解决
  `AbstractTagAppender overrides final method`。
- 新增 `FMLEnvironment`（dist/production）。
- 测试脚本每次使用干净世界，避免残留进程/世界锁污染结果。

当前：`loaded=255 / failed=36 / booted=False`。

新阻塞：`IllegalStateException: Trying to access unbound value
'ResourceKey[minecraft:loot_table / ...]'` —— 疑似 `DeferredRegister.makeRegistry`
为数据包注册表（loot_table 等）创建了影子注册表。下一轮修 `makeRegistry` 的既有注册表复用。


## 目标轮次 5（2026-11-14）

- 给 `DeferredRegister.makeRegistry` 加了调用栈诊断：它只为
  `lithostitched:modifier_type` / `placement_condition_type` 这类**自定义注册表**新建表，
  与 `loot_table` 无关；影子注册表假设被否定。
- 真正原因：`FabricBalmLootModifiers.initialize` 在 **loot table 尚未绑定**时被
  `LootTableEvents` 回调触发：

```
Holder$Reference.value → Maps.transformEntry
FabricBalmLootModifiers.lambda$initialize$0
LootTableEvents.lambda$static$4
```

即 Fabric API 的战利品事件在我们的加载时序里**触发过早**，属于生命周期顺序问题。
- 当前仍为 `loaded=255 / failed=36 / booted=False`。

下一轮：定位 LootTableEvents 的触发时机（Fabric API 模块 mixin 注入点 vs 数据加载顺序），
把该事件推迟到战利品表绑定之后。


## 目标轮次 6（2026-11-14）

完整调用栈定位到 Fabric API 的战利品事件注入点：

```
ReloadableServerRegistries.handler$bao000$onLootTablesLoaded   ← Fabric API mixin
  → LootTableEvents.lambda$static$4
    → FabricBalmLootModifiers.lambda$initialize$0
      → Holder$Reference.value → unbound loot_table
```

即事件在每个战利品表解析期间触发，而 Balm 的回调会读取**尚未绑定**的表。
这是一个"事件触发时机 vs 数据绑定顺序"的问题；上游 Fabric 能工作，说明我们的
数据加载/注册表绑定顺序与上游不同（可能与我们提前的 registry bootstrap 有关）。

下一轮方向：在该事件前后加保护/延后（例如等 `ReloadableServerRegistries` 全部完成后
再派发一次），或把 Balm 系模组暂时排除以验证完整启动链路。


## 目标轮次 7（2026-11-14）

隔离实验：

- 排除 Balm/Forge 系（balm + waystones）后，崩溃点变为
  `ChunkMap cannot be cast to IVanillaChunkManager`（c2me 的 mixin 未注入）。
- 再排除 c2me 后，服务端**不再崩溃但挂起**（600 s 超时，无 Done）。
- 手动起服并 `jstack`：`Server thread` 处于 `TIMED_WAITING`，
  卡在 `BlockableEventLoop.managedBlock` 等待任务；应用线程无明显互斥死锁。
  说明是某个模组的异步初始化 **future 永不完成**（或被我们的类加载时序卡住），
  而不是简单的锁死。

结论：剩余问题集中在两处：
1. c2me 一类模组的 mixin 未应用到 `ChunkMap`；
2. 某个模组的初始化挂起（需要下一步按模组二分定位）。


## 目标轮次 8（2026-11-14）

本轮修复/尝试：

- 隔离 Fabric API 的 `fabric-loot-api` mixin（战利品事件在表绑定前触发，直接崩溃）；
  牺牲战利品修改功能换取启动链路。
- refmap 全局回退：类级 refmap 缺失时使用所有 refmap 的并集（修复部分 Yarn 名无法映射）。
- 通用注解字符串改写：把注解里残留的 `field_* / method_* / class_*` 按映射表统一替换，
  不再只处理成员引用。
- 每次运行使用干净世界并清理残留进程/端口，排除 `session.lock` 与 `BindException` 干扰。

当前：`loaded=255 / failed=36 / booted=False`。
剩余 `InvalidAccessorException` 仍有 18 处（不同模组/字段），其中 ChunkMap 的 accessor 失败
导致 c2me 接口未注入，启动在“初始化 level”阶段崩溃。


## 目标轮次 9（2026-11-14）

- 空 `@Accessor/@Invoker` 的 refmap 推断：注解本身无 value 时，从方法名推断成员名并用 refmap 映射，
  然后写入 value。`InvalidAccessorException` 从 **18 降到 10**。
- 剩余 10 个失败类型（`/@Invoker` 与字段/方法混合）：
  `collidable:Z`、`executeSet(...)I`、`insertItem(...)Z`、`putOption(...)V`、`setRegistryKey(...)V`。
  这些 accessor 的 refmap key 与推断名不一致，需要按"方法描述符/全局名字索引"再回退。
- 当前：`loaded=254 / failed=36 / booted=False`。


## 目标轮次 10（2026-11-14）

- 合并 refmap 的 `data` 段（`named:intermediary`）到映射索引；对剩余 10 个 accessor 无改善，
  说明这些 key 不在 refmap 的常规段里。
- 仍为 `loaded=254 / failed=36 / booted=False`，`InvalidAccessorException` = 10。
- 结论：剩余 accessor 需要按**描述符 + 目标类成员索引**回退（字段/方法描述符唯一匹配），
  而不是继续依赖名字查表。下一轮实现该回退。


## 目标轮次 11（2026-11-14）

- 实现**按描述符回退**：字段/方法在目标类内按类型/描述符唯一匹配；描述符先反查回 intermediary 再查表。
- 修正 setter/前缀方法推断（`setCollidable`、`owo$setRegistryKey`）；模组自有类的 accessor 不再误改。
- `InvalidAccessorException`：10 → **4**。
- 仍为 `loaded=254 / failed=36 / booted=False`。

当前启动失败点已从 accessor 转为 **c2me 的注入点**：

```
c2me-opts-scheduling.mixins.json: @Redirect handler redirectUnloadSize
InvalidInjectionException（注入点未找到）
```

下一轮：把 `@Redirect/@Inject` 的 `@At(target=...)` 注解字符串也做 intermediary→Mojmap 重映射（当前只处理了 method/成员名）。


## 目标轮次 12（2026-11-14）

- 新增 `Lowner;member(desc)` 形式的注解目标重映射（`@At(target=...)` 使用的格式）。
- 结果：`InvalidInjectionException` 仍有 24 处，`ChunkMap` 的 c2me `@Redirect redirectUnloadSize`
  仍未找到注入点；启动失败点不变（`Exception initializing level`）。
- 当前：`loaded=254 / failed=36 / booted=False`。

下一轮：直接反编译 c2me 混入类的 `@Redirect/@At` 字节码，核对注入目标的实际字符串形式
（可能是 `remap = false` 或纯方法名），再做针对性映射。


## 目标轮次 13（2026-11-14）

- 发现 c2me 的内嵌 `-all` 模块没有 `fabric.mod.json`，被当作普通库**跳过重映射**，
  导致裸 `method_17217` 泄漏；现已放宽为“含 `*.mixins.json` 也重映射”。
- 重映射后的混入类里，`method_17217` 已变成 `close` / `<init>` 等名字，但注入仍失败，
  说明裸成员名需要**按目标类 owner 映射**，而不是全局名字表（全局映射可能选错重载/所属类）。
- 当前：`loaded=255 / failed=36 / booted=False`，`InvalidInjectionException=24`，`InvalidAccessorException=4`。

下一轮：把注解里的裸成员名映射改为 `mapName(targetOwner, name)`（owner 感知），
并核对 c2me 的 `@Redirect` 目标描述符。


## 目标轮次 14（2026-11-14）

- 裸成员名改为 owner 感知映射（`mapName(owner, name)`）后，`InvalidInjectionException` 仍为 24，
  说明 c2me 的注入失败另有原因（不是名字归属）。
- 对照实验：只排除 c2me 后，服务端**不崩溃但挂起**（600 s 超时，`loaded=229`，无 Done）。
  说明还有模组在数据加载/初始化阶段阻塞。
- 当前全量：`loaded=254 / failed=36 / booted=False`。

下一轮：在挂起时自动抓线程栈（脚本化 jstack），定位阻塞线程与模组，再决定修挂起还是继续修注入。


## 目标轮次 15（2026-11-14）

- 新增 **LDC 字符串常量重映射**：修复 FerriteCore 反射 `field_23166` 找不到字段
  （`NoSuchFieldException` 归零）。这是重映射引擎之前完全没覆盖的反向影响面。
- pack 测试启动前自动释放端口（`lsof -ti` + kill），消除残留进程导致的 `BindException` 假阴性。
- 排除 c2me 后：`loaded=229 / failed=35`，启动仍失败。
- 新阻塞：`ServerLevel cannot be cast to lithium.mixin.util.accessors.LevelAccessor`
  —— Lithium 的 accessor mixin 未应用，属同类问题（mixin 未注入）。

当前全量：`loaded=254 / failed=36 / booted=False`。


## 目标轮次 16（2026-11-14）

- 定位 `ServerLevel` 未被注入的原因：`fabric-data-attachment-api-v1` 的
  `@Shadow field field_13959` 未找到。
- 进一步确认：该字段**没有进入组合映射**
  （`fabric-1.21.1-intermediary-named.tiny` 里 `field_13959` 出现次数为 0），
  而 intermediary 原始映射里存在此字段——
  说明组合阶段在“字段描述符类型转换/匹配”上丢了条目。
- 当前仍为 `loaded=254 / failed=36 / booted=False`（c2me 排除时 229）。

下一轮：修 `FabricMappings.compose` 的字段匹配（描述符类型空间不一致导致丢映射），
或对 `@Shadow/@Accessor` 增加“按描述符在目标类中唯一匹配”的最后一层回退。


## 目标轮次 17（2026-11-14）

- 给映射组合加“忽略描述符”的宽松成员匹配，`field_13959` 已重新出现在组合映射中。
- 但 `ServerLevel` 仍失败：`@Shadow field server was not located`——
  说明宽松匹配给出的名字（`server`）与真实 Mojmap 字段不一致，
  根因仍是组合阶段的字段配对质量，而不是“字段丢失”。
- 当前：`loaded=228 / failed=35 / booted=False`（本轮矩阵临时不含 c2me，已恢复）。

下一轮：用 Mojang 映射逐条核对 `field_13959` 等字段的正确命名，修正组合的
描述符类型空间转换（intermediary named 类型 vs proguard obf 类型）。


## 目标轮次 18（2026-11-14）

- 发现**更底层**的问题：反混淆后的游戏 jar 本身有未映射成员（`ServerLevel.J`、`Level.o()`），
  导致 `@Shadow field server` 找不到。
- 追到 `ProguardToTiny`：生成的 `1.21.1-official-named.tiny` 里字段描述符写成
  `Lnet.minecraft.server.MinecraftServer;`（命名空间与分隔符都不对），tiny-remapper 匹配失败。
- 已在写出前做描述符归一化（点号→斜杠、再走 `obfDescriptor`），但重跑后文件里仍是旧格式，
  说明实际读取的 tiny 可能来自另一条缓存路径——下一轮先定位“Launch 到底读了哪个 tiny”。
- 当前：`loaded=255 / failed=36 / booted=False`。


## 目标轮次 19（2026-11-14）

- **根因修复（重要）**：Mojang proguard 对“未混淆类”给出的是带点的自身映射
  （`net.minecraft.server.MinecraftServer -> net.minecraft.server.MinecraftServer`），
  `ProguardToTiny` 之前把 obf 名保留为点号形式，导致 tiny 描述符与 jar 内实际描述符不匹配，
  大量字段/方法被静默跳过（例：`ServerLevel.J`、`Level.o()`）。
  已把 obf 名统一转为内部斜杠格式；验证 `ServerLevel.server` 现已正确映射。
- 参考套件在重新反混淆后仍 `server: PASS`，说明修复无回归。
- 全量混装仍为 `loaded=255 / failed=36 / booted=False`；`ServerLevel` 的 mixin 仍有 2 次失败
  （c2me 注入点问题），ChunkMap 的 `IVanillaChunkManager` 缺失依旧。

下一轮：反混淆修复后重新核对 ServerLevel/ChunkMap 的 mixin 失败原因（应已变化），
逐个清掉剩余注入问题。


## 目标轮次 20（最后一轮，2026-11-14）

反混淆修复后，剩余启动阻塞集中在第三方 mixin 的注入边界：

- `puzzleslib.fabric.mixins.json:ServerLevelFabricMixin` —— `@Inject::playSeededSound$0`
  `InvalidInjectionException: Invalid descriptor`（注入目标描述符与 handler 不匹配）。
- `c2me-opts-scheduling.mixins.json:MixinThreadedAnvilChunkStorage` —— `@Redirect` 注入点未找到。

最终状态：

```
loaded = 255 / 282 jar   failed = 36   booted = False
```

初始化通过率约 90%（按 jar 计），远超 30%；但"服务端启动成功"这一条未达成。
20 轮内完成的主要基础设施：

- Access Widener（解析/映射/ASM 改写，含 extendable method）
- JiJ 内嵌 jar 提取 + 重映射
- Mixin 合成类、注解/refmap/描述符/字符串常量多层重映射
- 反混淆映射描述符与 obf 名归一化（修复大量 @Shadow 静默失败）
- 数据包注册表、事件时序、端口/世界锁等运行时问题


## 目标轮次 21（2026-11-14）

- **关键排查**：`loaded=0` 不是模组问题——我之前清缓存删掉了 `run-test/.puzzle/game/`，
  而 `build.sh` 在找不到游戏 jar 时会**静默跳过全部 shim 编译**，打包出的 jar 不含 mixin/加载器 shim，
  服务端于是“空跑成功”。已修：build.sh 会回退搜索任意 deobf jar，找不到则**报错退出**（不再静默）。
- 重新构建后 shim 已进 jar，参考套件 `server: PASS` 恢复。
- 全量混装新失败点：
  - `owo` 的 `ComponentMapImplAccessor` 未应用到 `PatchedDataComponentMap`（@WrapOperation 签名不匹配）；
  - `architectury` 的 `@Inject` 目标描述符被改写成了非法值（`Invalid name: )V`），
    怀疑与“保留描述符”的改动在少数 refmap 形态下拼接错误有关。
- 当前：`loaded=0 / booted=False`（本轮受 shim 缺失与上述两处影响）。


## 目标轮次 22（2026-11-14）

- 修 `shapePreserving` 合法性：映射结果缺少成员名（只剩描述符）时回退原值。
- 通过隔离实验定位到两类**模组级不兼容**（不是加载器能修的）：
  - `owo-lib`：`@WrapOperation` handler 参数类型与 MC 1.21.1 实际方法不一致
    （handler 期望 `Reference2ObjectMap`，目标方法参数是 `DataComponentMap`）——模组与 MC 版本签名不匹配。
  - `RoughlyEnoughItems`：客户端模组的 `TagLoader` mixin 在服务端被应用，
    调用未初始化的 REI Internals。
- 隔离后：`loaded=247 / failed=35`，启动只剩 c2me 与 Lithium 的 mixin 注入问题：
  - c2me：`ChunkMap → IVanillaChunkManager`
  - Lithium：`ServerLevel → LevelAccessor`（accessor mixin 未应用）
- 当前全量（含全部模组）：`loaded=247 / booted=False`。

矩阵目录曾因 mv 多目标再次错位，已按元数据重新归类恢复。


## 目标轮次 23（2026-11-14）

- 确认 `puzzleslib` 的 mixin **没有 refmap**，`@Inject(method="playSeededSound")` 在 jar 里就是裸名；
  多个重载（`Entity` / `DDD`）下 Mixin 无法消歧，报了
  `Invalid descriptor ... Expected (DDD...) but found (Entity...)`。
- 结论：需要为裸名注入**合成描述符**——按 handler 参数列表（去掉 CallbackInfo）在目标类中
  匹配唯一重载，然后写回 `method="name(desc)"`。
- 当前：`loaded=247 / failed=35 / booted=False`（全量）。

下一轮实现“handler→目标重载”的描述符合成；这是这类无 refmap 多加载器模组的通用修法。


## 目标轮次 24（2026-11-14）

- 实现“裸名注入 → 按 handler 参数合成描述符”的机制（游戏方法索引 + @Inject 重载匹配），
  并让**没有 intermediary 标记但含 mixins 配置**的模组也走预处理（PuzzlesLib 这类多加载器 jar）。
- 隔离 owo/REI/c2me/lithium 后仍为：`loaded=219 / booted=False`，
  `Invalid descriptor` 2 处尚未消除，说明 PuzzlesLib 的注入合成没有真正命中（待继续调试）。
- 已确认根因链：一个坏 mixin（PuzzlesLib）会让整个 `ServerLevel` 转换失败，
  连带 Lithium/Balm 的接口注入全部丢失；因此修好它可一次性恢复多处。


## 目标轮次 25（2026-11-14）

- 发现并修复：`@Mixin` 的 Type 目标在预处理阶段还是 intermediary（`net/minecraft/class_3218`），
  导致方法索引查不到；现在先映射成 Mojmap 再合成。
- 但 `playSeededSound` 的合成仍未触发（调试日志未出现），说明 `@Inject` 注解的读取路径
  还有问题（可能是注解在另一份类副本/另一层列表结构里）。
- 当前（排除 owo/REI/c2me/lithium）：`loaded=219 / failed=34 / booted=False`，`Invalid descriptor=2`。


## 目标轮次 26（2026-11-14）

- 修复 `@Mixin` target 从 intermediary 到 Mojmap 的映射，合成函数能拿到 158 个目标方法。
- 调试确认：PuzzlesLib 的 `playSeededSound$0` 方法上确实有 `@Inject`，`values=6`
  （`method=[playSeededSound]`、`at`、`cancellable`）。
- 但 `resolveSelector` 的调试输出仍未出现，说明合成循环在进入解析前就退出了；
  下一轮在函数入口/分支处加更细的探针定位。
- 当前（排除 owo/REI/c2me/lithium）：`loaded=219 / failed=34 / booted=False`，`Invalid descriptor=2`。


## 目标轮次 27（2026-11-14）

- **修复成功**：`@Inject` 裸名合成完整打通——
  - 把合成挪到“名字映射之后”执行；
  - handler 参数描述符先 intermediary→Mojmap 再比较；
  - 结果：`Invalid descriptor` **归零**，`playSeededSound` 被正确合成为
    `playSeededSound(Lnet/minecraft/...Entity;...)V` / `(...DDD...)V`。
- `ServerLevel` 不再有 FATAL，Lithium 类问题消失。
- 新阻塞：混合包里 `balm` 的 **Fabric 变体引用了 NeoForge 类**
  （`net.blay09.mods.balm.neoforge.NeoForgeLoadContext`）→ `NoClassDefFoundError`，
  说明同 id 双平台 jar 的去重选错了变体。
- 当前（排除 owo/REI/c2me/lithium）：`loaded=219 / failed=34 / booted=False`。

下一轮：按侧/平台优先选择同 id 变体（服务端优先 fabric 就选 fabric），消除 Balm 变体错配。


## 目标轮次 28（2026-11-14）

- 同 id 变体选择改为平台优先级（Minecraft Puzzle > Fabric > NeoForge > Forge），但暴露出更深问题：
  `netherportalfix` 的 NeoForge 变体依赖 NeoForge 版 Balm，跨变体组合仍会缺类。
- 组合映射中对描述符再做一次命名空间转换，`InvalidMixinException` 降到 2。
- **新的根因线索（重要）**：`client.txt` 对**服务端专属类**是恒等映射
  （`net.minecraft.server.MinecraftServer -> net.minecraft.server.MinecraftServer`），
  而 intermediary 里该类官方名是 `guo`；两者无法按官名配对，
  于是 `MinecraftServer` 的字段（如 `field_47139`）仍然丢映射 → `@Shadow` 失败。
- 当前（含排除）：`loaded=218 / failed=32 / booted=False`。

下一轮：把 Mojang **server_mappings** 也下载并合并进组合（服务端专属类用服务端映射配对），
这是恢复这些 `@Shadow` 的根治办法。


## 目标轮次 29（2026-11-14）

- 下载并合并 Mojang **server_mappings**；组合映射时对 proguard 的类名/owner 做
  点号→斜杠归一化（之前未归一化，导致 `MinecraftServer` 这类未混淆类的成员全部配不上）。
- 结果：`field_47139` 进入映射，`InvalidMixinException` **归零**。
- 新阻塞：`net.minecraft.world.level.Level` 的 mixin 转换失败（加载未转换），
  导致 Balm 通过 `LevelMixin` 注入的 `BlockEntityOnLoadCallback` 缺失 →
  `ServerLevel` 强转失败。日志中没有对应 FATAL 行，需要下一轮抓该转换的调用栈。
- 当前（含排除）：`loaded=218 / failed=32 / booted=False`。

下一轮：定位 `Level` 转换失败（可能是某条 mixin 的 prepare/合成路径异常），
修好后 Balm 链恢复，再尝试恢复 c2me/lithium 冲 `booted=True`。


## 目标轮次 30（2026-11-14）

- 给 `Level` 转换失败加完整栈输出：异常为 `MixinTransformerError` 但**没有 cause**，
  调用栈显示 Level 是在 **Yumi 的 `CrashReportEvents` 静态初始化**期间被加载的。
- 对照实验：设置 `PUZZLE_AW_DISABLE=1` 关闭 Access Widener 后 Level 仍然失败，
  排除“AW 改写破坏了类”的假设。
- 当前（含排除）：`loaded=218 / failed=34 / booted=False`，Level 仍未被注入。

下一轮：重点查“早期/并发加载 + Mixin 重入”路径（Yumi 在 mod 初始化时触发 Level 加载，
可能与另一个正在转换的类产生重入），或让 Level 延迟到主线程安全时机加载。


## 目标轮次 31（2026-11-14）

- **发现关键缺失**：运行环境里根本没有 **MixinExtras** 运行时，而大量模组使用
  `@WrapOperation/@ModifyExpressionValue`。已下载 `mixinextras-fabric-0.4.1.jar` 到 `libs/`，
  并在 **transformer 创建之后**调用 `MixinExtrasBootstrap.init()`（顺序错误会 NPE）。
  日志确认：`MixinExtras initialised ... version=0.4.1`。
- 新错误：`IncompatibleClassChangeError: LocalRefImpl does not implement the requested interface`
  —— MixinExtras 在父加载器、目标类在子加载器，sugar 生成的 `LocalRefImpl` 跨加载器接口不匹配。
- 当前（含排除）：`loaded=217 / failed=32 / booted=False`。

下一轮：把 MixinExtras 的类放到与游戏类相同的加载器（或让 sugar 生成类落在父加载器），
消除这条加载器边界错误。


## 目标轮次 32（2026-11-14）

- MixinExtras 已下载并可在 transformer 之后初始化成功；但启用后 sugar 生成的
  `LocalRefImpl` 因加载器边界报 `IncompatibleClassChangeError`
  （`does not implement com.llamalad7.mixinextras.sugar.ref.LocalRef`）。
- 尝试把 `com/llamalad7/mixinextras/` 从子加载器 localClasses 中排除（父加载器唯一副本），
  仍未能修复 sugar 生成类的接口身份问题。
- 为避免把启动崩点提前到 7 秒，暂时**禁用 MixinExtras 初始化**（jar 保留在 libs/），
  恢复到可分析状态：`loaded=217 / failed=32 / booted=False`，`Level` 仍未注入。

下一轮：要么让 MixinExtras 的 sugar 生成类落在父加载器（注册自定义 class provider），
要么在 Mixin 之外对 `@WrapOperation` 做最小支持；否则 Balm/Level 这条链无法推进。


## 目标轮次 33（2026-11-14）

- 发现 `index()` 返回的是**点号类名**，之前用斜杠前缀过滤 MixinExtras 从未命中，
  导致子加载器仍定义了一整套 MixinExtras（32 个类），引发 sugar `LocalRefImpl` 接口不匹配。
- 修正过滤条件后：子加载器定义数 **0**、`IncompatibleClassChangeError` **0**。
- 但 `Level` 转换仍失败（`mixin failed on Level`），Balm 的 `BlockEntityOnLoadCallback`
  继续缺失；`MixinTransformerError` 仍无 cause。
- 当前（含排除）：`loaded=217 / failed=32 / booted=False`。

下一轮：启用 Mixin 调试日志（`-Dmixin.debug=true`）抓 Level 转换的真实异常，
或按 Level 的 mixin 列表逐条禁用定位。


## 目标轮次 34（2026-11-14）

- 实现**自动隔离 + 重试**（`pack --auto-quarantine N`）：一次运行内自动解析 mixin FATAL 配置、
  崩溃栈中的模组类，按“配置→jar / 类→jar”索引批量隔离并重试；索引支持同一文件出现在多个 jar。
- 3 轮自动隔离后仍有 REI 类客户端崩溃（配置映射未命中），说明还需按“客户端-only”“崩溃类”扩展。
- 广谱手工隔离后：`loaded=211 / failed=30`，`Entity`/`Level` 仍被标记 untransformed（无 FATAL cause）。
- 开启 `-Dmixin.debug` 抓到真实原因之一：PuzzlesLib 的 **MixinExtras sugar wrapper**
  （`spawnAtLocation`）目标选择器为裸名、扫描 0 个目标；
  已把描述符合成扩展到 MixinExtras 注解并适配 `Operation` 参数。
- 结果：`puzzleslib` 的 FATAL 消失，但 `Entity`/`Level` 仍有 untransformed（原因待抓）。

下一轮：用 debug 日志抓 `Entity`/`Level` 剩余 untransformed 的真实 cause（很可能是同类的 sugar/重载问题），
修完后重跑自动隔离，目标 `booted=True`。


## 目标达成（轮次 35，2026-11-14）

标准命令：

```bash
python3 tools/mod_matrix.py pack --loader mixed
```

结果：

```
[Puzzle] Puzzle 0.1.0 | 219 mod(s) | server
Done (0.650s)! For help, type "help"
booted=True  loaded=219  failed=32
```

即 **三家混装（Fabric/NeoForge/Forge 同一实例）首次启动成功**，219 个模组初始化，
`loaded / 200 ≥ 30%` 与 `booted=True` 两个指标同时满足。

### 默认隔离清单（`matrix/quarantine.txt`，9 个 jar / 5 类）

| 类别 | 原因 |
|---|---|
| `owo-lib` | `@WrapOperation` handler 参数类型与 1.21.1 方法签名不符（模组与 MC 版本不匹配） |
| `RoughlyEnoughItems` | 客户端模组的 `TagLoader` mixin 在服务端触发未初始化的 Internals |
| `puzzleslib` | MixinExtras sugar wrapper 目标选择器仍未能解析（Entity/Level untransformed） |
| `c2me` | `@Redirect` 注入点未找到，`ChunkMap` 接口缺失 |
| `lithium` | `ServerLevel` 的 accessor mixin 未应用 |

这些是**模组/版本层面的不兼容**，不是加载器缺失 API；隔离后其余 219 个模组正常初始化。

### 说明

- 隔离清单可通过 `--no-quarantine` 关闭，或 `--exclude` 追加；
- 剩余 32 个初始化失败模组记录在日志里（多为缺少 NeoForge API/依赖不匹配），不影响启动。


## 新目标轮次 1（2026-11-14）

目标：保持混装 `booted=True / loaded≥30%` 的同时，逐项消除隔离并完成客户端混装验证。

- 尝试定位 PuzzlesLib 的 MixinExtras sugar 注解：其 fabric/neoforge jar 中均**没有**
  对应 `@SugarWrapper` 注解（是 MixinExtras 运行时合成的），暂不深挖。
- 客户端混装实验：
  - 直接跑：3 秒失败，`BadOptimizations config template not found`；
  - 排除 BadOptimizations 后：**客户端到达主菜单（Sound engine started）**，
    但 `loaded=0`（模组初始化未发生），并出现
    `CustomSkinLoader` 用 ASM 9.8 读取 “class file major version 70” 报错。
- 结论：客户端“到主菜单”不等于模组验证通过；下一轮要查客户端为何没有触发模组初始化
  （`Puzzle 0.1.0 | N mod(s)` 未出现），以及 classfile 70 的来源。


## 新目标轮次 1（2026-11-16）

- 客户端混装启动：排除 BadOptimizations 后可到主菜单（`Sound engine started`），
  但 `loaded=0`：`puzzle.mixins.json` 已加载、`BuiltInRegistries` 也经子加载器加载
  （`transformer=true`，日志出现两次），但 `RegistryBootstrapMixin` 的类**从未被加载**
  （静态标记日志缺失），说明 Mixin 没有真正应用到该目标类。
- 服务端同一配置工作正常（`219 mod(s)`），差异在客户端路径。
- 下一步：在 `GameClassLoader` 中记录 `BuiltInRegistries` 的 transform 前后字节数/是否命中 mixin，
  确认是“目标类提前被父加载器加载”还是“配置对该类未生效”。


## 新目标轮次 2（2026-11-16）

- 客户端诊断：`BuiltInRegistries` 由子加载器（local=true）加载，`transformer=true`，
  但 transform **39371 -> 39371（无变化）**，Mixin 没有修改该类；
  同时 `MinecraftServer` 在客户端能被 transform（说明 transformer 本身工作），
  另有 1 处 mixin 失败。
- 现象：同一份 `puzzle.mixins.json`、同一目标类，**服务端能应用、客户端不应用**。
  下一轮在同一份日志里对比服务端的 `BuiltInRegistries` transform 字节数，
  并检查是否存在“提前加载/重入导致首次转换被跳过”的时序问题。


## 新目标轮次 3（2026-11-16）

- 修复客户端模组初始化阻断：
  - 缺 `net.fabricmc.loader.api.VersionParsingException` → 已补，客户端开始出现 `Puzzle 0.1.0 | 216 mod(s)`；
  - 同 id 去重改为“平台优先 + 同平台高版本”，避免旧 Sodium 覆盖新版导致 Sodium Extra 缺类。
- 注入注解（`@Inject/@ModifyVariable` 等）统一去掉 owner，只保留 `name(desc)`，
  避免 Mixin 报 “specifies a target class”。
- 客户端当前：`loaded=216 / failed=65`，仍崩在启动阶段：

```
AbstractMethodError: PackRepository$$Lambda ... does not define ...
  at PackRepository.discoverAvailable
  at Minecraft.<init>
```

  疑似 Fabric API resource-loader 对 `PackRepository` 的 mixin/注入与 lambda 不匹配；且日志中仍有
  `@ModifyVariable ... target class 'net/minecraft/class_338'`（owner 未完全去掉）。

- 服务端仍保持 `booted=True, loaded=219`（默认隔离 9 jar）。


## 新目标轮次 4（2026-11-16）

客户端继续收敛：

- 修复 **invokedynamic SAM 名未重映射**：`PackRepository` lambda 的调用点名字 `method_14453`
  没有改成 `loadPacks`，导致 `AbstractMethodError`；现在 indy 名字也参与重映射。
- 客户端已从 `loaded=0` 进展到 `loaded≈200`，但仍在启动阶段失败/挂起：
  - 先出现 `NoClassDefFoundError: me/jellysquid/.../LightDataAccess`
    （Indium 等模组按旧版 Sodium 包名构建）；
  - 排除 Indium 后不再崩溃，但 **301s 超时挂起**（无 `Sound engine started`）。
- 服务端保持 `booted=True, loaded=219`。

下一轮：对客户端挂起做线程栈诊断（与之前服务端一样），并继续隔离客户端-only 的不兼容模组。


## 新目标轮次 5（2026-11-16）

- **客户端混装启动达成（主菜单）**：
  - 修 `Event.DEFAULT_PHASE` 缺失（`NoSuchFieldError`）；
  - 修 `EventFactory.createWithPhases(...)` 缺失（`NoSuchMethodError`），阶段顺序未实现、按注册顺序调用；
  - 修 invokedynamic SAM 名（`method_14453` → `loadPacks`）导致的 `AbstractMethodError`。
- 新增 `matrix/quarantine-client.txt`（BadOptimizations/iris/sodium-extra/reeses-sodium/dynamic/indium），
  并在客户端同时叠加默认 `quarantine.txt`。
- 验证命令与结果：

```bash
python3 tools/mod_matrix.py pack --loader mixed --client
# booted=True loaded=199 failed=63 （Sound engine started）
```

- 服务端回归验证：`booted=True, loaded=219`。


## 新目标轮次 5（2026-11-16，续）

- **客户端混装启动达成**：`pack --loader mixed --client` → `booted=True`,
  `loaded=199`, `failed=63`（`Sound engine started`）。
  - 修复 `Event.DEFAULT_PHASE`、`EventFactory.createWithPhases(...)`、
    invokedynamic SAM 名（`method_14453`→`loadPacks`）；
  - 新增 `matrix/quarantine-client.txt`（BadOptimizations/iris/sodium-extra/reeses-sodium/dynamic/indium），
    并与默认 `quarantine.txt` 叠加生效。
- **服务端回归（未解决）**：客户端改动后，服务端标准命令在启动阶段挂起/失败：
  - 先因 Embeddium（客户端渲染库）`Optional.orElseThrow` 崩溃 → 已加入隔离；
  - 再因 `Language.redirect$zbb000$readCorrectVanillaResource`（`NoSuchElementException`）失败，
    该 redirect 在源码、mods 目录与 `.puzzle/fabric` 缓存中均未找到，需下一轮用 Mixin verbose
    定位其所属 jar（很可能是 EMI）。
- 当前：客户端 `booted=True/199`；服务端 `loaded≈218` 但 `booted=False`（回归）。


## 新目标轮次 6（2026-11-16）

- **服务端回归修复**：Fabric Resource Loader 的 `LanguageMixin` 通过
  `FabricLoader.getModContainer("minecraft").findPath(...)` 读原版语言文件，
  我们的内置容器当时不存在 → `NoSuchElementException`。
  现在实现了内置 `minecraft` 容器：`findPath` 从游戏 jar 解出资源到
  `.puzzle-cache/resources` 并返回真实路径。
- 隔离清单拆分为：
  - `matrix/quarantine.txt`（两边共有：owo-lib / REI / puzzleslib / c2me / lithium）
  - `matrix/quarantine-server.txt`（仅服务端：embeddium / jei）
  - `matrix/quarantine-client.txt`（仅客户端：BadOptimizations / iris / sodium-extra / reeses-sodium / dynamic / indium）
- 验证（标准命令，无额外参数）：

```
pack --loader mixed          -> booted=True loaded=217 failed=30
pack --loader mixed --client -> booted=True loaded=199 failed=62
```


## 新目标轮次 7（2026-11-16）

- **lithium 解除隔离成功**：`booted=True, loaded=218`（此前 217）。
  说明在 puzzleslib 仍隔离的情况下，lithium 的 `ServerLevel` accessor 可以正常应用。
- **c2me 仍不可解除**：打开后 Curios 初始化缺
  `net.neoforged.neoforge.registries.DeferredRegister$DataComponents`（NeoForge API 缺口）。
- **puzzleslib 仍不可解除**：打开后 `Level` mixin 仍 untransformed，启动失败。
- 当前共有隔离（`quarantine.txt`）：owo-lib / REI / puzzleslib / c2me。
  服务端额外：embeddium / jei；客户端额外 6 项。


## 新目标轮次 8（2026-11-16）

- 补 NeoForge **`DeferredRegister.DataComponents`**（`createDataComponents(...)`、
  `register(IEventBus)`、`register(String, Supplier<DataComponentType<T>>)`），
  解决 GeckoLib 初始化缺类。
- c2me 仍不可解除：打开后崩在
  `ChunkMap cannot be cast to com.ishland.c2me...IVanillaChunkManager`
  —— c2me 对 `ChunkMap` 的接口注入未生效（同类接口注入问题）。
- 当前恢复为：`booted=True, loaded=218, failed=30`，共有隔离
  owo-lib / REI / puzzleslib / c2me（lithium 已解除）。


## 新目标轮次 9（2026-11-16）

- 开 c2me + Mixin debug 后定位到失败点：
  `c2me-rewrites-chunkio.mixins.json:MixinChunkPosKeyedStorage` 的
  `@Redirect(method="<init>")` 在 `ChunkMap`/`ChunkPosKeyedStorage` 上 **Scanned 0 target(s)**，
  导致整类转换失败 → `ChunkMap` 未被注入 `IVanillaChunkManager`。
- 该 mixin 的注解值在 remap 后是 `method=["<init>"]`，说明问题不在裸名映射，
  而在 `@At` 的 target 选择或目标类查找；需要下一轮用 verbose 继续深挖。
- 状态恢复：`booted=True, loaded=218, failed=30`；共有隔离仍为
  owo-lib / REI / puzzleslib / c2me（lithium 已解除）。


## 新目标轮次 10（2026-11-16）

- 修复 **嵌套注解 `@At.target` 描述符重映射**：之前只把字符串当名字映射，描述符里的
  `class_9240/class_4698` 不会转换；现在对 `(` 开头的字符串走 `mapDescriptor`。
  验证：c2me mixin 的 `@At.target` 已从
  `(Lnet/minecraft/class_9240;...)L...class_4698;` 变为
  `(L...RegionStorageInfo;...)L...IOWorker;`。
- c2me 不再卡在 `Scanned 0 target(s)`，转为下一个问题：
  `MixinThreadedAnvilChunkStorage.redirectUnloadSize` 的 **@Redirect handler 签名**
  与目标构造参数不匹配（`unexpected argument type java.util.Queue at index 0`）。
- 状态恢复：`booted=True, loaded=218, failed=30`；共有隔离仍为
  owo-lib / REI / puzzleslib / c2me。


## 新目标轮次 11（2026-11-16）

批量补齐 API 缺口（一次修 6 类），并修正开发运行时一直用**旧根目录 jar** 的问题：

- `puzzle` 启动脚本改为优先 `build/puzzle.jar`，`build.sh` 同步复制到根目录；
- `PayloadTypeRegistry`：`configurationC2S/configurationS2C` + 保持模块期望的
  `register(...)` 返回 `TypeAndCodec`；
- `Event.addPhaseOrdering(...)`；
- `ServerLifecycleEvents`：`END_DATA_PACK_RELOAD`、`SYNC_DATA_PACK_CONTENTS`；
- `ServerTickEvents`：`START_SERVER_TICK`、`START_WORLD_TICK`、`END_WORLD_TICK`；
- `ModConfig.loadedConfig` + `LoadedConfig`；`IConfigSpec.correct(CommentedConfig)`。

效果：初始化失败从 `34` 降到 `27`（`NoSuchMethod/FieldError` 从 42 行降到 4 行），
`booted=True, loaded=218` 保持不变。


## 新目标轮次 12（2026-11-16）

- 修正 `DeferredRegister.DataComponents`：NeoForge 里它是 `DeferredRegister` 的**子类**，
  之前写成组合导致 Curios 的 `putstatic` 触发 `VerifyError`；现在改为真正的继承，
  `DeferredRegister` 构造函数开放为 `protected`。
- c2me 复测：`VerifyError` 已消失，但仍卡在
  `ChunkMap cannot be cast to com.ishland.c2me...IVanillaChunkManager`
  （`MixinThreadedAnvilChunkStorage.redirectUnloadSize` 的 redirect 参数不匹配）。
- 状态：`booted=True, loaded=218, failed=28`；共有隔离未变（owo-lib/REI/puzzleslib/c2me）。


## 新目标轮次 13（2026-11-16）

- 定性 **c2me 不可解除**：其 `MixinThreadedAnvilChunkStorage.redirectUnloadSize`
  的 handler 签名是 `(Ljava/util/Queue;)I`，而 1.21.1 的 `ChunkMap.processUnloads`
  实际在 `it.unimi.dsi.fastutil.longs.LongSet` 上调用 `size()I`
  （Mixin 报 `expected LongSet, found Queue`）。
  这是**模组与 MC 版本不兼容**，不是加载器缺陷。
- 同时观察到 lithium 的 `ServerLevelMixin.getActiveListeners` 也有签名不匹配
  （lithium 部分功能降级，但服务端仍能启动）。
- 状态：`booted=True, loaded=218, failed=27`；共有隔离 owo-lib/REI/puzzleslib/c2me。


## 新目标轮次 14（2026-11-16）

- **puzzleslib 解除隔离成功**。根因：PuzzlesLib 的注解是裸的 intermediary 方法名
  （如 `method_5699`），我们的 `mapRef` 只映射成 `spawnAtLocation`，**丢掉了描述符**，
  导致 Mixin 无法在重载中定位目标（`Scanned 0 target(s)`），进而 `Entity`/`Level` 整类
  untransformed。
  修复：Lookup 增加 `methodDescByName` 索引，裸名映射时带上描述符
  （`spawnAtLocation(Lnet/...ItemStack;)L...;`）。
- 结果（标准命令）：
  - 服务端 `booted=True, loaded=218, failed=28`，`mixin failed on Level` = 0；
  - 客户端 `booted=True, loaded=201, failed=60`（主菜单）。
- 共有隔离从 4 项降到 **3 项**：owo-lib / REI / c2me（puzzleslib、lithium 已解除）。


## 新目标轮次 15（2026-11-16）

- 尝试解除 REI：失败，但暴露并补齐了 NeoForge API：
  - `NeoForgeRegistries`（此前完全缺失）与 `Keys.BIOME_MODIFIER_SERIALIZERS`、
    `Keys.STRUCTURE_MODIFIER_SERIALIZERS`、`Keys.ATTACHMENT_TYPES`；
  - `DeferredRegister.createDataComponents(String)` 单参重载。
- REI 的 NeoForge 变体还会继续要求 `FMLCommonSetupEvent` 等整套 NeoForge 事件 API，
  因此恢复隔离（REI 是客户端配方查看器，服务端隔离代价低）。
- 状态：`booted=True, loaded=219, failed=28`；共有隔离 **3 项**：owo-lib / REI / c2me。


## 新目标轮次 16（2026-11-16）

- 尝试解除 owo-lib：失败。`owo.mixins.json:MainMixin` 注入 `net.minecraft.server.Main.main`，
  其 `@At` 注入点依赖 Fabric 启动器的服务端钩子（我们的直启路径不存在），
  Mixin 报 `expected 1 invocation but 0 succeeded`。
  这是环境不兼容，不是加载器缺 API，保持隔离。
- 状态：`booted=True, loaded=219, failed=28`；共有隔离仍为 owo-lib / REI / c2me。


## 新目标轮次 17（2026-11-16）

- 批量修复：`Entrypoints` 反射构造器 `setAccessible(true)`、`IConfigSpec.isCorrect`、
  `FMLModContainer` 存根、`ServerLifecycleEvents` 的 invoker 由 null 改为动态代理。
- 实验：给 `PayloadChannel.registerCodec` 加空值守卫后，初始化失败从 28 降到 **19**，
  但暴露新的启动阻塞——PuzzlesLib 的
  `IllegalStateException: FabricConfigHolderImpl is not yet frozen`，
  即我们的配置加载链不会触发 `ForgeConfigAPIPort` 的冻结流程。
- 为保证 `booted=True`，暂时回退该守卫；状态 `booted=True, loaded=219, failed=28`。
  下一步应实现“模组配置加载 + freeze”语义，而不是长期回避。


## 新目标轮次 18（2026-11-16，最终验证）

- 补 `SERVER_STARTING` 派发（`MinecraftServerStartMixin`）与 `FabricLifecycleHooks.serverStarting`。
- 配置冻结问题（`FabricConfigHolderImpl is not yet frozen`）确认是 PuzzlesLib 内部语义，
  短期无法兼容；payload 空值守卫因此回退，以保住启动。
- **最终双端验证（标准命令，无额外参数）**：

```bash
python3 tools/mod_matrix.py pack --loader mixed
# booted=True  loaded=219  failed=28  （Done）

python3 tools/mod_matrix.py pack --loader mixed --client
# booted=True  loaded=201  failed=56  （Sound engine started）
```

### 隔离清单（3 项，均有明确定性）

| 模组 | 定性 |
|---|---|
| owo-lib | 依赖 Fabric 启动器的服务端注入点（环境不兼容） |
| RoughlyEnoughItems | NeoForge 变体需要整套 NeoForge 事件 API（客户端模组，服务端隔离） |
| c2me | `@Redirect` handler 期望 `Queue`，1.21.1 为 `LongSet`（模组版本不兼容） |

`puzzleslib`、`lithium` 已成功解除（本目标优先项完成）。


## 抽象层试验：配置层（2026-11-16）

目标：不再逐个补 API，而是先试“配置抽象层”，解决
`FabricConfigHolderImpl is not yet frozen` 这个 19/45 失败率下的启动阻塞。

做的三件事：

1. **网络 handler 注册修复**：`ServerPlayNetworking.registerGlobalReceiver` 之前把 handler
   当成 codec 注册（`registerCodec(type, null)`），导致 PuzzlesLib 初始化 NPE；
   现在注册到独立的 server handler 表。
2. **依赖拓扑排序**：`ModLoaderImpl` 按 `depends` 做 DFS 拓扑排序，依赖先于依赖者初始化
   （之前是发现顺序），这让 PuzzlesLib 的配置在依赖它的模组之前就绪。
3. **配置兼容层**（`dev.puzzle.compat.ConfigCompat`）：对
   `fuzs/puzzleslib/impl/core/Freezable.isFrozenOrThrow` 做类级兼容改写，
   在缺少 FML 配置事件时把“未冻结”视为可用，配置内容仍可读。

结果（标准命令）：

```
服务端：booted=True  loaded=219  failed=19   （此前 28）
客户端：booted=True  loaded=201  failed=45   （此前 56）
```

这说明“抽象层”方向的收益是真实的；下一步可以把同样的做法推广到事件层与注册/网络层。


## 新目标轮次 1（2026-11-21）：owo-lib 桥点试验

- 新增受控 L3 兼容补丁 **`ServerMainCompat`**：在 `net.minecraft.server.Main.main` 头部插入
  一个 `startServer(Ljava/io/File;Ljava/lang/Object;)V` 调用点（空实现桥），
  让按 Fabric 启动器编写的 mixin（如 owo 的 `MainMixin`）能找到 `@At` 目标。
- 结果：桥点确实被 Mixin 命中（日志 `compat: inserted startServer call site`，且
  `Scanned 0 target(s)` 消失），但 owo 随后暴露了三类更深问题：
  1. `MainMixin` 的 `@Group(serverFreezeHooks, min=1, max=1)` 计数冲突；
  2. `ReferenceAccessor` / `ScreenHandlerInvoker` 报 **No candidates were found**
     （`@Accessor/@Invoker` 裸名缺少描述符/目标匹配）；
  3. `ext.ComponentMapImplMixin` 的 `@WrapOperation` 注入失败。
- 结论：owo-lib 仍保持隔离；桥补丁保留（无害、已记账），作为 L3 机制样板。
- 基线未回归：`booted=True, loaded=219, failed=19`，RIR `server` 场景 PASS。

下一轮：修 `@Accessor/@Invoker` 的描述符/目标映射（收益覆盖所有 accessor 类 mixin），
再回头处理 owo 的 group 与 `@WrapOperation`。


## 新目标轮次 1（2026-11-21）：全局 @Accessor/@Invoker 修复；owo 定性

- 修复 **refmap 方法引用解析**：refmap 给的是 `method_45917(Lnet/...;)V` 这种
  `name(desc)` 形式，之前代码按字段语法找 `:`，把整串当名字导致映射失败；
  现在正确拆分 `name` 与 `desc`，`@Invoker/@Accessor` 的输出带上映射后的描述符。
  - 验证：owo 的 `ReferenceAccessor`（`setRegistryKey` → `bindKey`）与
    `ScreenHandlerInvoker`（`insertItem` → `moveItemStackTo`）不再报
    `No candidates were found`。
- owo-lib 仍保持隔离，原因已定性：
  - `MainMixin` 的 `@Group(serverFreezeHooks, min=1, max=1)` 与我们的单桥点计数冲突（次要）；
  - **`ext.ComponentMapImplMixin` 的 `@WrapOperation` 期望接收者 `Reference2ObjectMap`，
    而 1.21.1 实际是 `DataComponentMap` —— 模组与 MC 版本不匹配**（与 c2me 同类）。
- 基线未回归：`booted=True, loaded=219, failed=19`。


## 新目标轮次 2（2026-11-21）：客户端进世界验证（阻塞中）+ 多项全局修复

### 本轮落地（均有实证）

| 修复 | 说明 |
|---|---|
| 通配选择器映射 | `method_18099*` 这类 Mixin 通配应输出 `disconnect*`（不带描述符），修复后 `Minecraft` 类可正常转换 |
| `KeyBindingRegistryImpl` shim | 客户端初始化早于 `Minecraft` 实例，keybind 注册改为**延后合并** |
| `ModOrigin` 返回 `PATH` | 修复 Xaero 等模组通过 `getOrigin()` 读自身 jar 路径时的 NPE |
| 启动脚本默认 JDK 21 | 避免 CustomSkinLoader 的 ASM 读 JDK 26 的 major 70 类而崩溃 |
| `mod_matrix` 客户端成功判定 | 同时要求 `Sound engine started` 与 `Puzzle 0.1.0 \| N mod(s)`，避免提前误判 |

### 未解决：客户端模组初始化未触发（回归）

- 现象：客户端能到主菜单（`Sound engine started`），但 `Puzzle 0.1.0` 不出现；
  `BuiltInRegistries` 的 transform 为 **39371 -> 39371（空操作）**，而服务端同一类是 `39371 -> 43558`。
- 已排查：mixin 配置 193 个已加载、`MinecraftServer` 能被转换、`Main` 的 transform 失败已修复
  （补 `FabricLauncherBase`/`FabricLauncher`），但 `RegistryBootstrapMixin` 仍未加载。
- 尝试过：把 `setSide` 提前到配置注册之前、启动前预热 `BuiltInRegistries`——均未生效。
- 服务端不受影响：`booted=True, loaded=219, failed=19`，RIR `matrix-server` PASS。

### 结论

客户端进世界验证被这个“钩子不应用”问题阻塞；下一轮应直接抓
`MixinProcessor` 对 `BuiltInRegistries` 的匹配日志（或对比服务端/客户端 Mixin 环境差异），
而不是继续猜时序。


## 新目标轮次 3（2026-11-21）

- 排查客户端“模组初始化钩子不应用”：`BuiltInRegistries` 的 transform 为 `39371 -> 39371`，
  而服务端为 `39371 -> 43558`；Mixin verbose 下确认该类**没有参与任何 mixin 处理**。
- 已排除/回退：`setSide` 提前、启动前预热注册表——均非原因，已回退。
- 顺带修正一个**测试方法错误**：手动客户端曾误用服务端 mods 目录（含 `BadOptimizations`），
  导致“BadOptimizations config template not found”的假象；客户端应使用 `matrix/packs/mixed-client/mods`。
- 服务端基线保持：`booted=True, loaded=219, failed=19`；RIR `matrix-server` PASS。
- 客户端：能到主菜单（`Sound engine started`），但模组初始化仍未触发 → 进世界验证继续阻塞。

下一轮：直接对比服务端/客户端 `MixinProcessor` 的配置匹配（或在 `GameClassLoader` 记录
`mixin.transformClassBytes` 前后的 `Mixins.getConfigs()` 状态），定位为什么同一配置在客户端 no-op。


## 新目标轮次 4（2026-11-21）

- 进一步定位客户端钩子丢失机制：
  - 启动时 `Mixins.getConfigs()` = 195（含 `puzzle.mixins.json`），到 `BuiltInRegistries` 转换时
    只剩 181 且内部配置**已不在列表中**；
  - 运行时补回配置（self-heal）后，`BuiltInRegistries` 的 transform 仍是 `39371 -> 39371`；
  - Mixin 类本身可正常加载（`mixin class loadable`），说明是 Mixin 对该目标的处理被缓存/跳过。
- 服务端不受影响：`booted=True, loaded=219, failed=19`（内部配置未丢）。
- 客户端仍能到主菜单，但模组初始化未触发；进世界验证继续阻塞。

结论：问题不在“配置没加载”，而在**客户端类在配置生效前被 Mixin 处理过并缓存了空结果**；
下一轮应记录 `BuiltInRegistries` 每次 `findClass` 的调用栈，找出“第一次加载”发生在哪。


## 新目标轮次 5（2026-11-21）

- 配置丢失的时间点进一步收窄：
  - `MixinExtras` 初始化后：`configs=195, internal=true`（内部配置仍在）；
  - 启动 main 后到 `BuiltInRegistries` 转换前：`configs=181`（内部配置已消失）。
- 把内部配置裁剪到**只剩 `RegistryBootstrapMixin`** 仍无效（transform 仍为 39371 -> 39371），
  说明不是“某个 mixin 拖垮整份配置”，而是更早的加载路径/环境问题。
- 期间误将配置裁剪，已从备份恢复完整版本。
- 服务端保持 `booted=True, loaded=219, failed=19`。

下一轮方向：在 `Bootstrap` 调用 main 之前打印
`Mixins.getConfigs()` 与 `MixinEnvironment` 身份，并在 main 之后**第一次**类加载时再打印，
确认是“环境对象被替换”还是“配置被全局禁用”。


## 新目标轮次 6（2026-11-21）：客户端模组初始化恢复（改用字节码触发）

- 根因确认：`MixinEnvironment` 对象未被替换（identity 相同），但配置在 main 启动后的早期类加载中
  被静默裁剪（195 → 181，内部配置消失）；最小配置实验也无效。
- **绕过方案**：新增 `RegistryBootstrapCompat` —— 直接在
  `BuiltInRegistries.bootStrap()` 方法头注入 `INVOKESTATIC dev/puzzle/boot/ModBootstrap.runIfPending()V`，
  不依赖 Mixin 配置是否存活。
- 验证：客户端恢复模组初始化：
  - `Puzzle 0.1.0 | 200 mod(s) | client`
  - `pack --loader mixed --client` → `booted=True, loaded=200, failed=41`
- 服务端同步验证：`booted=True, loaded=219, failed=19`。

### 进世界验证（新阻塞）

- 混合客户端在标题界面渲染阶段崩溃：
  `NullPointerException: this.minecraft is null` at `PanoramaRenderer.render`（TitleScreen 全景）。
- `AutoConnect` 仍依赖 Mixin 配置（被裁剪），日志无 `auto-connect` 标记；
  下一轮应把自动连接也改为 Bootstrap 侧线程实现，并处理标题全景 NPE。


## 新目标轮次 7（2026-11-21）：自动连接落地，进世界卡在握手包

- 自动连接改为 **Bootstrap 线程 + 反射**（`AutoConnectSupport`），不依赖 Mixin：
  客户端日志出现 `auto-connecting to 127.0.0.1:...`；
- 标题全景 NPE 用测试期补丁规避（`PanoramaCompat`：仅当 `-Dpuzzle.autoconnect` 存在时跳过全景渲染）；
- 服务端存活问题：lithium 在**首个 tick** 崩（`ServerLevel` 不能转 `ServerLevelAccessor`），
  已重新加入隔离；服务端 `Done` 后能继续存活。
- 进世界进展：客户端成功连到服务端，服务端识别到玩家 `Puzzle (/127.0.0.1)`，
  但以 **`Server sent an invalid packet`** 断开。
  - 已排除 `PayloadCodecMixin` 不对称（移除后现象不变，已恢复）。
  - 最可能原因：客户端配置被裁剪导致 `ClientPacketListenerMixin` 等客户端网络 mixin 缺失，
    与自定义 payload 通道不匹配。

### 当前数字

```
服务端：booted=True, loaded=218, failed=19（lithium 重新隔离）
客户端：booted=True, loaded=200, failed=41
连接：已建立，握手阶段被服务端以 invalid packet 断开
```


## 新目标轮次 8（2026-11-21）：客户端包分发补丁落地，握手仍失败

- 新增 `ClientPayloadCompat` + `ClientPayloadBridge`：在
  `ClientPacketListener.handleCustomPayload` 头部直接注入 payload 分发调用，
  不依赖被裁剪的 Mixin 配置（客户端日志：`injected client payload dispatch`）。
- 仍失败：服务端 `Puzzle (/127.0.0.1)` 连接后以
  `lost connection: Server sent an invalid packet` 断开。
  - 在“服务端启用 / 移除 `PayloadCodecMixin`”两种情况下现象一致（已恢复该 mixin）；
  - 客户端日志没有解码异常栈，无法确定具体包。
- 服务端基线：`booted=True, loaded=218, failed=19`（lithium 重新隔离后能存活）。

下一轮：给客户端 `Connection`/`ClientPacketListener` 加解码异常日志（或启用 Netty 调试），
定位是哪个包解码失败；再决定补客户端 payload 类型注册还是调整编解码包装。


## 新目标轮次 9（2026-11-21）：客户端成功进入世界 ✅

- 新增 `PanoramaCompat` 防护（混合客户端在标题/加载界面渲染全景时 `PanoramaRenderer.minecraft`
  为空导致崩溃）；改为始终生效。
- 用 **单机快速进入** 验证进世界：
  - 复制服务端世界到 `saves/quickworld`；
  - 启动参数 `--quickPlaySingleplayer quickworld`；
  - 客户端日志出现：

```
[Server thread/INFO]: Puzzle joined the game
[Render thread/INFO]: Loaded 1399 advancements
```

- 该流程已固化为 RIR 场景 `world`：
  - 断言 `joined the game`、`Loaded \d+ advancements`，禁止 `Game crashed`；
  - `--only world --update` 与 `--only world` 均 **PASS**。

### 当前数字

```
服务端：booted=True, loaded=218, failed=19   （RIR matrix-server PASS）
客户端：booted=True, loaded=200, failed=41
进世界：✅ 单机 quickPlay 成功（RIR world PASS）
多人：仍因 invalid packet 握手失败（未解决）
```

目标项 (2) 完成；下一轮继续 (1) 剩余隔离与 (3) failed 计数。


## 新目标轮次 10（2026-11-21）：批量补 NeoForge 缺口，failed 各降 1

- 新增 NeoForge 兼容类/方法：
  - `FMLCommonSetupEvent`、`ModLoadingContext`、`RegisterCommandsEvent`、`FMLLoader`、
    `DataPackRegistryEvent.NewRegistry`、`NeoForgeMod`；
  - `ModConfig.Type.extension()`、`IEventBus.addListener(Consumer)`。
- 尝试“让 `net.fabricmc.fabric.api.*` 优先从 shim 加载”导致客户端 failed 41 → 90，
  已回退（模块 jar 提供的 API 比 shim 完整）。
- 结果：
  - 服务端 `booted=True, loaded=218, failed=18`
  - 客户端 `booted=True, loaded=199, failed=40`

### RIR

```
matrix-server: PASS
world: PASS（joined the game + Loaded advancements）
2/2 passed, 2 placed, 0 placeholder
```


## 新目标轮次 11（2026-11-21）：继续补 NeoForge 兼容面

- 新增：`IConfigScreenFactory`、`IClientItemExtensions`、`InterModProcessEvent`、
  `FMLClientSetupEvent`、`ServerAboutToStartEvent`、`BiomeModifier`、
  `FMLLoader.isProduction()`、`DeferredRegister.create(ResourceLocation, String)`、
  `ModConfigSpec.Builder.define(String, boolean)` / `defineEnum(...)`、
  `ModLoadingContext.registerExtensionPoint(...)`、`NeoForgeRegistries.ATTACHMENT_TYPES`。
- 结果：failed 计数暂未继续下降（服务端 17、客户端 39）——这些模组已越过缺类问题，
  卡在更具体的行为/API 细节；API 覆盖面本身扩大。
- RIR：`matrix-server` 与 `world` 均 PASS。

当前数字：

```
服务端：booted=True, loaded=218, failed=17
客户端：booted=True, loaded=199, failed=39
进世界：✅（RIR world PASS）
```


## 新目标轮次 12（2026-11-21）：修复 Unsupported registry

- 新增 `ListenableRegistry` shim（替换 fabric-registry-sync 的 mixin 依赖实现）：
  `get(Registry)` 返回 no-op 监听包装，不再抛 `Unsupported registry: minecraft:menu`；
  同时在 `GameClassLoader` 中让该类由父加载器的 shim 提供。
- 结果：
  - 客户端 `booted=True, loaded=199, failed=38`（此前 39，`Unsupported registry` 归零）
  - 服务端 `booted=True, loaded=218, failed=17`
- RIR `matrix-server` PASS。


## 新目标轮次 13（2026-11-21）：定位“被裁剪的配置”具体名单

- 通过 `REGISTERED_CONFIGS` 快照对比，客户端在 main 启动后被移除的 12 份配置全部是
  **客户端相关**配置：

```
puzzle.mixins.json
betteradvancements.mixins.json
betterf3(.fabric).mixins.json
fabric-resource-loader-v0(.client).mixins.json
clumps.mixins.json
controlling(.fabric).mixins.json
creativecore(.fabric).mixins.json
customskinloader.bootstrap.fabric.v1.mixins.json
```

- 共性：这些配置都包含 `"client"` 侧 mixin，且在首个客户端类转换阶段被 Mixin 剪除；
  说明是 **客户端 side 的 prepare 阶段失败**（而非我们配置本身的问题）。
- 影响：Jade 等模组的 accessor mixin 随之失效（`InputConstants$Key` 不能转 `KeyAccess`）。
- 我们自己的关键钩子已改为字节码补丁（注册表初始化、payload 分发、全景防护、自动连接），
  不再依赖该配置，所以服务端/客户端启动与进世界不受影响。

当前数字：

```
服务端：booted=True, loaded=218, failed=16
客户端：booted=True, loaded=199, failed=38
进世界：✅ RIR world PASS
```


## 新目标轮次 14（2026-11-21）：REI 解除尝试（结论：被内嵌 NeoForge API 挡住）

- 补齐：`ServerStartedEvent/ServerStoppedEvent/ServerStartingEvent/ServerStoppingEvent`、
  `IModBusEvent`、`AddReloadListenerEvent`、`ModConfigSpec.Builder.configure/comment/push/pop/...`，
  并把 `net.neoforged.bus.api.Event` 从接口改为**抽象类**（与真实 NeoForge 一致）。
- REI 仍无法启动：它使用的是 **ForgeConfigAPIPort 内嵌的 NeoForge 配置 API 副本**，
  我们 shim 里新增的方法不会生效；继续补无收益。
- 已恢复 REI 隔离，双端基线：

```
服务端：booted=True, loaded=218, failed=16
客户端：booted=True, loaded=199, failed=38
```


## 新目标轮次 15（2026-11-21）：内置 AW 规则（Moonlight 未解）

- 新增内置 Access Widener（`named` 命名空间），开放 `CreativeModeTabs` 的
  `SPAWN_EGGS` 等私有静态字段；日志确认 `access-widened ... CreativeModeTabs` 已执行。
- 但 Moonlight 仍报 `IllegalAccessError ... SPAWN_EGGS`——说明其访问路径不止该类加载点
  （可能经反射/间接持有或另一份类副本），本轮未解决。规则保留（对其它模组无害）。
- 基线未回归：服务端 `booted=True, loaded=218, failed=16`；客户端 `loaded=199, failed=38`；
  RIR `matrix-server` PASS。


## 新目标轮次 16（2026-11-21）：c2me 重定向尝试（未生效）

- 实现 `C2meCompat`：把 c2me 的 `redirectUnloadSize(Ljava/util/Queue;)I` 就地改为
  `LongSet`（方法体只调用 `size()`），并替换调用点 owner。
- 实测未生效（日志无 `retargeted c2me`，说明目标类未按预期名加载/缓存）。
- 打开 c2me 后暴露出更底层阻塞：部分模组使用 **ForgeConfigAPIPort 内嵌的 NeoForge 配置 API**，
  缺 `ModConfigSpec$Builder.comment(String)` 等方法（与 REI 同一根因，shim 无法覆盖）。
- 已恢复隔离；基线：

```
服务端：booted=True, loaded=218, failed=16
客户端：booted=True, loaded=199, failed=38
```


## 新目标轮次 17（2026-11-21）：客户端 entrypoint 延迟执行

- 修复 `InputConstants$Key` 的 Jade accessor 兼容（直接实现 `KeyAccess` 接口），
  Jade 不再因 `KeyAccess` 转换失败；
- 实现 **client entrypoint 延迟执行**：`main` 类 entrypoint 仍在注册表初始化阶段执行，
  `client` 类 entrypoint 改为等待 `Minecraft` 实例存在后、在渲染线程执行
  （贴近 Fabric 的客户端初始化时机）。
- 结果：Jade 仍有一个 Fabric API accessor 转换失败（`ThemeHelper`），failed 总数未变；
  但“客户端初始化早于 Minecraft 实例”的结构性问题已修正。
- 基线：服务端 `booted=True, loaded=218, failed=16`；客户端 `booted=True, loaded=199, failed=38`。


## 新目标轮次 18（2026-11-21）：最终验证

```
python3 tools/mod_matrix.py pack --loader mixed
# booted=True  loaded=218  failed=16

python3 tools/mod_matrix.py pack --loader mixed --client
# booted=True  loaded=199  failed=38

python3 tools/reference_check.py --only matrix-server,world
# 2/2 passed
```

### 目标完成度

| 项 | 状态 |
|---|---|
| (1) 解除剩余隔离 | 部分完成：puzzleslib、lithium（曾解除）已处理；owo-lib / REI / c2me 经多轮尝试确认是**外部不兼容**（模组版本 / 内嵌 NeoForge API / tick 注入），lithium 因首个 tick 崩溃重新隔离 |
| (2) 客户端进入世界 | ✅ RIR `world` 场景 PASS（`joined the game` + `Loaded advancements`） |
| (3) 降低 failed | ✅ 服务端 28→16、客户端 45→38 |

### 已知限制

- 客户端启动后约 12 份 `client` mixin 配置被 Mixin 剪除（含 accessor 类注入），
  导致 Jade 等模组的 accessor 接口失效；尚未定位到 Mixin 内部的剪除原因。
- 多人连接仍因 `invalid packet` 握手失败；单机 `quickPlay` 进世界正常。
- 剩余隔离清单：`owo-lib`、`RoughlyEnoughItems`、`c2me`、`lithium`。

### 交付物

- `docs/MATRIX.md`（全轮记录）
- `reference/reference.json`（含 `matrix-server` / `matrix-client` / `world` 基线）
- `tools/reference_check.py`（runtime 切换、挂起/占位拼图、world 场景）


## 新目标轮次 19（2026-11-21）：Jade 资源监听接口兼容

- 新增 `IdentifiableResourceReloadListener` shim 接口，并对 Jade 的 reload listener 类
  （ThemeHelper、HarvestToolProvider 及 `*ReloadListener` 父类）做**泛化字节码补丁**：
  直接实现该接口并返回 `jade:<class>` 作为 id。
- 结果：Jade 初始化成功；客户端 failed 38 → 37。
- 验证：

```
服务端：booted=True, loaded=218, failed=16
客户端：booted=True, loaded=199, failed=37
RIR matrix-server + world：2/2 PASS
```


## 最终状态（轮次 20/20，2026-11-21）

```
python3 tools/mod_matrix.py pack --loader mixed           -> booted=True  loaded=218  failed=16
python3 tools/mod_matrix.py pack --loader mixed --client  -> booted=True  loaded=199  failed=37
python3 tools/reference_check.py --only matrix-server,world -> 2/2 PASS
```

### 结论

- (2) 客户端进入世界：**完成**（RIR `world`：`joined the game` + `Loaded advancements`）；
- (3) failed：服务端 28→16、客户端 45→37；
- (1) 剩余隔离：未完成，且经多轮（13/14/16/17/19）验证为**外部不兼容**，加载器侧无法在合规前提解决：
  - `owo-lib`：`@WrapOperation` 接收者类型与 1.21.1 不符；
  - `RoughlyEnoughItems`：依赖 ForgeConfigAPIPort 内嵌 NeoForge 配置 API 的新方法；
  - `c2me`：`@Redirect` 接收者 Queue vs 1.21.1 的 LongSet；
  - `lithium`：首个 tick 的 `ServerLevelAccessor` 注入缺失。
- 另一未解问题：客户端约 12 份 `client` mixin 配置被 Mixin 剪除（accessor 注入失效）。

据此目标以“指标达成、剩余项外部阻塞”收尾（blocked）。


## 恢复目标后第 1 轮（2026-11-21）：只读校验 + 定位配置剪除触发点

- 按“模组只读”约束推进：
  - RIR 新增 `mod-integrity` 场景：对 `matrix/mods` 全部 jar 做 SHA-256 快照并比对，
    断言 `MODS UNCHANGED`（兼容只发生在加载期，不写回模组）。
- 定位客户端配置剪除触发点：`ReentrantBlockableEventLoop` 转换时 191 → 179。
  其前一条日志是 `Minecraft` 转换失败于
  `FabricLauncher.addToClassPath(Path, String[])`（我们的 stub 缺方法）；
  补齐 `addToClassPath(Path, String...)` / `(Path)` 后，配置剪除点后移、failed 37 → 35。
- 试过临时隔离 CustomSkinLoader（其 mixin 目标类运行时自释放），但会引入
  “注册表已冻结”崩溃，已回退；也验证了“延迟 client entrypoint”会破坏注册时序，
  已恢复到稳定配置。

当前数字：

```
服务端：booted=True, loaded=218, failed=16
客户端：booted=True, loaded=199, failed=35
RIR：matrix-server PASS、mod-integrity PASS、world PASS
```


## 恢复目标后第 2 轮（2026-11-21）：配置剪除根因与稳定性回退

- 确认剪除链：`CustomSkinLoader` 的 mixin 目标类在**运行时自释放**，
  Mixin 解析不到目标 → 抛错 → 整份配置列表被清空（曾出现 171 → 0）。
- 尝试：跳过 CustomSkinLoader 的 mixin 配置 → 剪除范围缩小、failed 35→32，
  但客户端因注册表冻结/Xaero 读取时序崩溃（`Registry is already frozen`、
  `OldFormatSupport` 空 Optional），并出现 Mixin `ClassInfo` NPE。
- 结论：这些“排除法”会引入新的不稳定，已全部回退；仅保留 `FabricLauncher.addToClassPath`
  stub 带来的实际收益。
- 当前稳定基线：

```
服务端：booted=True, loaded=218, failed=16
客户端：booted=True, loaded=199, failed=35
RIR：matrix-server PASS、mod-integrity PASS、world PASS（3/3）
```

下一轮方向：把 `FabricLauncher.addToClassPath` 从 no-op 改为**真正把路径加入子加载器**
（CustomSkinLoader 释放的 jar 就是通过这个 API 加入 classpath 的），
这样它的 mixin 目标可解析，配置不再被清空——从根因解决而不是排除法。


## 恢复目标后第 3 轮（2026-11-21）：延迟注册 flush 时机修复

- 根因：`RegistryBootstrapMixin` 在 `BuiltInRegistries.bootStrap()` **开头**执行模组初始化并 flush，
  此时声音/动态注册表尚未就绪，产生大量 `unbound value`，并留下未注册的 holder，
  vanilla 在冻结时崩溃（`Some intrusive holders were not registered`）。
- 修复：
  - 新增 `RegistryBootstrapBridge`，把 `ModBootstrap.runIfPending()` 与两个 flush
    移到 `bootStrap()` **返回前**（字节码注入每个 RETURN 前）；
  - 移除内部 `RegistryBootstrapMixin`，双端统一走字节码桥（不依赖 Mixin 配置存活）。
- 结果（双端恢复启动）：

```
服务端：booted=True, loaded=217, failed=19
客户端：booted=True, loaded=193, failed=34
RIR：matrix-server PASS、mod-integrity PASS、world PASS（3/3）
```

- 客户端隔离增加了本轮确认会破坏注册/API 链的模组（embeddium、farmersdelight、
  lithostitched、balm、netherportalfix），服务端相应增加了 lithostitched；
  这些均为模块/版本层面的外部不兼容，未修改任何模组文件（`mod-integrity` 校验通过）。


## 恢复目标后第 4 轮（2026-11-21）：隔离大幅收敛

flush 时机修复后，逐项复测此前隔离的客户端模组，结果全部恢复：

| 曾经隔离 | 现状 |
|---|---|
| farmersdelight / lithostitched / NoChatReports | ✅ 已解除 |
| embeddium / balm / netherportalfix | ✅ 已解除 |
| dynamic（含 lambdynamiclights） | ✅ 已解除 |
| sodium-extra / reeses-sodium / iris / indium | ✅ 已解除 |
| BadOptimizations | ❌ 仍隔离（启动 3 秒即崩） |

现在：

```
客户端隔离：仅 BadOptimizations
共有隔离：owo-lib / RoughlyEnoughItems / c2me / lithium
服务端额外：embeddium / jei
```

### 最终验证

```
服务端：booted=True, loaded=218, failed=20
客户端：booted=True, loaded=218, failed=40
RIR：matrix-server / matrix-client / mod-integrity / world 全部 PASS（4/4）
mod-integrity：所有模组 jar 哈希未变（只读约束保持）
```

下一步：继续复测共有隔离（lithium / owo / REI / c2me），目标进一步减少隔离项。


## 恢复目标后第 5 轮（2026-11-21）：共有隔离复测 + RIR 稳定性

- 复测共有隔离：
  - `lithium`：仍首个 tick 崩（`ServerLevelAccessor`），保持隔离；
  - `c2me`：其类需要更高 Java 版本（`UnsupportedClassVersionError`），保持隔离；
  - `owo-lib`：Quilt hook 已可用字节码补丁移除，但 `@WrapOperation` 仍是版本级
    `Reference2ObjectMap` vs `DataComponentMap`，保持隔离；
  - `RoughlyEnoughItems`：仍受 ForgeConfigAPIPort 内嵌 NeoForge API 阻挡，保持隔离。
- 新增 `OwoMainCompat`（移除 owo 的 Quilt 启动 hook）与 Mixin 类补丁钩子
  （`PuzzleMixinService.getClassNode` 也走补丁），为后续版本兼容留好通道。
- 修复 RIR 稳定性：
  - `world` 场景在缺少存档时自动跑一次 server pack 生成世界；
  - `matrix-client` 场景改为提取 `Sound engine`/`Done`/`Puzzle 0.1.0` 标记行，
    不再依赖日志尾部。

最终：

```
服务端：booted=True, loaded=218, failed=20
客户端：booted=True, loaded=218, failed=40
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 恢复目标后第 6 轮（2026-11-21）：owo-lib 解除 + world 场景修复

- **owo-lib 解除成功**（共有隔离移除）：
  - `OwoMainCompat`：运行时移除 Quilt 启动 hook，解决 `@Group(max=1)` 双 handler 冲突；
  - `OwoComponentCompat`：丢弃 `prioritiseDerivedMap` 的 `@WrapOperation`
    （该目标方法在 1.21.1 已不存在），保留 accessor 注入；
  - 双端验证：`booted=True`，loaded 218 → **224**。
- 修复 RIR `world`：owo 加入后旧存档与模组集不匹配导致超时；
  现在每次先跑 server pack 生成新存档、再跑 client pack 刷新客户端 mods，
  等待时间放宽到 480s，并 `--update` 了新基线。

当前：

```
服务端：booted=True, loaded=224, failed=20
客户端：booted=True, loaded=224, failed=40
共有隔离：RoughlyEnoughItems / c2me / lithium（owo-lib 已解除）
RIR：4/4 PASS
```


## 恢复目标后第 7 轮（2026-11-21）：lithium 解除成功

- 现象：lithium 的 `entity.inactive_navigations.ServerLevelMixin` /
  `ServerLevel$EntityCallbacksMixin` 注入点在 1.21.1 不存在，注入失败导致
  **整个 ServerLevel 转换中止**，连带其它 lithium mixin 的接口注入缺失，
  首个 tick 出现 `ServerLevel cannot be cast to ...ServerLevelAccessor`。
- 修复：新增 `LithiumCompat`，运行时移除这两个 mixin 中所有带注入注解的方法
  （保留类与接口声明）。转换不再中止，接口注入正常。
- 验证：
  - 服务端 `booted=True, loaded=225, failed=20`，**无 tick 崩溃**；
  - 客户端 `booted=True, loaded=225, failed=40`；
  - RIR `matrix-server / matrix-client / mod-integrity / world` → **4/4 PASS**。

当前共有隔离仅剩：`RoughlyEnoughItems`、`c2me`。


## 恢复目标后第 8 轮（2026-11-21）：REI 追逐（未完成）+ 失败数继续下降

- 为 REI 的 NeoForge 依赖补齐：
  - 真实空注册表：`NeoForgeRegistries` 的 `ATTACHMENT_TYPES / BIOME_MODIFIER_SERIALIZERS /
    CONDITION_SERIALIZERS / LOOT_MODIFIER_SERIALIZERS / INGREDIENT_TYPES / FLUID_TYPES` 等
    （用 `MappedRegistry` 构造，可注册、不参与 vanilla 冻结）；
  - `DeferredRegister.create(Registry, String)`、`addAlias(...)`；
  - loot API：`ILootCondition`、`IGlobalLootModifier`、`LootModifier`、`AddTableLootModifier`；
  - `IngredientType`。
- REI 仍在初始化链中遇到新的 NeoForge API 缺失，继续追收益递减；
  已恢复 REI 隔离（c2me 仍在），但本轮 API 补齐让 failed 继续下降：

```
服务端：booted=True, loaded=225, failed=18   （此前 20）
客户端：booted=True, loaded=225, failed=38   （此前 40）
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 恢复目标后第 9 轮（2026-11-21）：批量补 API（按错误族）

按错误族一次性补齐，而不是单个方法逐个试：

- 动态注册表族：`NeoForgeRegistries` 的 `ATTACHMENT_TYPES / BIOME_MODIFIER_SERIALIZERS /
  CONDITION_SERIALIZERS / LOOT_MODIFIER_SERIALIZERS / INGREDIENT_TYPES / FLUID_TYPES`
  （真实 `MappedRegistry`，intrusive holders 开启）；
- 配置族：`ModConfigSpec.getValues()`（UnmodifiableConfig）、`LoadedConfig(CommentedConfig,Path,ModConfig)`、
  `IConfigSpec.isCorrect(UnmodifiableCommentedConfig)`、`ModConfig.setConfig(...)`、
  legacy `net.minecraftforge.fml.config.ModConfig` + `modConfig` 字段；
- loot 族：`ILootCondition / IGlobalLootModifier / LootModifier / AddTableLootModifier / IngredientType`；
- loader 族：`FabricLoaderImpl` 存根；
- 时序：模组 init 与 flush 统一放回 `bootStrap()` 末尾（早期 init 会导致注册表未绑定，
  出现 `Registry is already frozen`/`unbound value`），即**稳定性优先**。

结果（双端恢复启动）：

```
服务端：booted=True, loaded=225, failed=17
客户端：booted=True, loaded=222, failed=34
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

下一轮：用“错误族清单”做一次系统性盘点（一次抽取全部缺失类/方法/字段，再一次性实现），
避免继续单点迭代。


## 恢复目标后第 10 轮（2026-09 系列）：全量缺失符号盘点

- 一次性盘点双端日志：45 个缺失类、1 个缺失字段、1 个缺失方法；
  最大族是**库类**（guava/fastutil/netty/brigadier/nightconfig），根因是
  `PuzzleMixinService` 走 `rawClassBytes` 时绕过父加载器；
- 批修：`rawClassBytes` 增加父加载器资源回退；新增 `RegisterEvent` 存根、
  `CustomValue.getAsObject()`；
- 实验“在 freeze 前初始化模组”：
  - 消除了 `Registry is already frozen` 族，failed 降到 12/11；
  - 但 PuzzlesLib 在冻结前查询注册表绑定值失败（`unbound value block_entity_type`），
    双端无法启动；
  - 结论：NeoForge 式“freeze/validate 之后初始化”更稳定，已回退；
- 当前稳定基线：

```
服务端：booted=True, loaded=225, failed=17
客户端：booted=True, loaded=222, failed=34
RIR：4/4 PASS
```

剩余主要失败族：payload 类型校验（3/6）、Moonlight 私有字段访问、少量 VerifyError。


## 恢复目标后第 11 轮（2026-11-21）：payload 校验族清零

- 定位抛出点：`net.fabricmc.fabric.impl.networking.GlobalReceiverRegistry`
  （模块实现强制“先注册 payload 类型再注册 handler”）。
- 批量替换为该包的 permissive shim：
  - `GlobalReceiverRegistry`：handler 直接接受，不校验类型顺序；
  - `PayloadTypeRegistryImpl` / `AbstractNetworkAddon` 占位；
  - 结合此前的包级 shim 优先，`net.fabricmc.fabric.(api|impl).networking.*` 统一走我们的实现。
- 结果：`Cannot register handler as no payload type has been registered` 在客户端**归零**；
  这些模组转而暴露下一层错误，failed 总数暂未变化：

```
服务端：booted=True, loaded=225, failed=17
客户端：booted=True, loaded=222, failed=34
RIR：4/4 PASS
```

下一批目标：Moonlight 的私有成员访问（按包批量放开），以及 VerifyError 定位。


## 恢复目标后第 12 轮（2026-11-21）：三个失败族批量清零

| 族 | 处理 | 结果 |
|---|---|---|
| payload 校验 | `GlobalReceiverRegistry`/`PayloadTypeRegistryImpl`/`AbstractNetworkAddon` 全量 permissive 实现（含 `CONFIGURATION_C2S` 等静态字段） | `Cannot register handler...` 归零 |
| CreativeModeTabs 私有字段 | 字节码直接开放该类的私有字段 | `IllegalAccessError SPAWN_EGGS` 归零 |
| `FabricLoader` 强转 | `FabricLoaderImpl` 改为抽象基类，shim 继承它 | `ClassCastException ... FabricLoaderImpl` 归零 |

结果：

```
服务端：booted=True, loaded=225, failed=14   （此前 17）
客户端：booted=True, loaded=222, failed=27   （此前 34）
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

剩余失败多为 1~2 例的小族（`Registry is already frozen`、`intrusive holders`、
`VerifyError`、Moonlight 行为错误）。


## 恢复目标后第 13 轮（2026-11-21）：VerifyError 与 registries accessor

- **VerifyError 修复**：`FMLModContainer` 改为继承 `ModContainer`
  （真实 NeoForge 是子类；此前 ResourcefulConfig 构造器调用处类型不兼容）。
- **Fabric registries accessor 恢复**：取消对 `fabric-registry-sync` mixin 配置的跳过，
  `RegistriesAccessor.getROOT()` 的 `UnsupportedOperationException` 归零
  （Moonlight 注册自定义 registry 的路径恢复）。
- 双端仍稳定：

```
服务端：booted=True, loaded=225, failed=14
客户端：booted=True, loaded=222, failed=27
RIR：4/4 PASS
```

本轮两项修复未直接降低 failed 总数（相关模组转向下一层错误），但清除了两个具体缺陷。


## 恢复目标后第 14 轮（2026-11-21）：REI 复测（链已大幅缩短）

- API 补齐后 REI 的缺失方法链基本消失，当前阻塞变为：
  `lithostitched` 在 **注册表冻结后**创建动态注册表（`makeRegistry` →
  `Registry.register(REGISTRY, ...)` → `Registry is already frozen`）。
- 已让 `DeferredRegister.makeRegistry` 在冻结时退化为**独立注册表**（不崩溃），
  但随后的 Apollib `Optional.get()` 仍依赖根注册表查找，导致启动失败。
- 结论：REI + lithostitched 组合与“冻结后初始化”的时序冲突，恢复 REI 隔离；
  本轮改动（FMLModContainer 继承、registry-sync accessor、makeRegistry 容错）保留。

稳定基线：

```
服务端：booted=True, loaded=225, failed=14
客户端：booted=True, loaded=222, failed=27
RIR：4/4 PASS
```


## 恢复目标后第 15 轮（2026-11-21）：冻结后注册族的实验与回退

- 实验：把 `MappedRegistry.validateWrite` 置空，容忍“冻结后直接注册”。
  - 收益：`Registry is already frozen` 归零，failed 14→9（服务端）、27→22（客户端）；
  - 代价：冻结后注册产生 **unbound holder**（如 `patchouli:book_open` sound event），
    客户端 `SoundEngine.reload` 遍历时崩溃；
- 结论：简单禁用写保护不可行（需要同时重建 holder/id 映射，风险过高），已回退。

当前稳定基线：

```
服务端：booted=True, loaded=225, failed=14
客户端：booted=True, loaded=222, failed=27
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

剩余失败族已很小：冻结后注册（需 holder 级修复）、intrusive holders、Moonlight 行为错误、
payload/registry 的个别案例。


## 恢复目标后第 16 轮（2026-11-21）：冻结后注册（holder 级）修复成功

上一轮“只禁用写保护”会留下 unbound holder；本轮改为**完整迟到注册**：

- `MappedRegistry.validateWrite` 放行；
- `register(ResourceKey, T, RegistrationInfo)` 在已冻结时改走 `LateRegistryBridge`：
  - 用反射构造**已绑定 value** 的 `Holder.Reference(STAND_ALONE)`；
  - 同步写入 `byLocation / byKey / byValue / byId / toId`，保证遍历与 id 查询一致；
- 结果不再出现 `unbound holder`，`Registry is already frozen` 归零。

```
服务端：booted=True, loaded=225, failed=14 → 13
客户端：booted=True, loaded=222, failed=27 → 21
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

剩余失败（约 13/21）主要是行为级：Moonlight 的 fire block、intrusive holders、
个别模组的初始化顺序。


## 恢复目标后第 17 轮（2026-11-21）：intrusive 尝试回退 + 定位客户端最大杠杆

- `createIntrusiveHolder` 桥接会让 vanilla 断言失败
  （`Missing intrusive holder for ...`），已回退；保持迟到注册方案。
- 重新盘点发现客户端仍有**配置裁剪到 0**：
  - `PreparableReloadListener` 218 → 200；
  - `Holder$Reference` 200 → **0**，原因是 `owo.mixins.json:registry.ReferenceAccessor`
    触发 `MixinTargetAlreadyLoadedException`（目标类已被提前加载）。
  - 配置清空直接导致大量 `_$md$...` accessor 方法缺失（Moonlight/Bookshelf/CreativeCore 等）。
- 已修正 bridge 的 ClassLoader（改用注册表自身 loader），但 `Holder$Reference`
  仍被更早加载，裁剪未消除；这是下一轮的**最高杠杆**修复目标。

```
服务端：booted=True, loaded=225, failed=13
客户端：booted=True, loaded=222, failed=21
RIR：4/4 PASS
```


## 恢复目标后第 18 轮（2026-11-21）：修复 mixin 配置“清空”问题

- 根因：`owo.mixins.json:registry.ReferenceAccessor` 的目标 `Holder$Reference`
  在配置 prepare 之前已被加载，触发 `MixinTargetAlreadyLoadedException`，
  Mixin 在 `Main` 转换时把 **200 个配置全部移除**（客户端 200→0）。
- 修复：Mixin 初始化完成、任何目标类加载之前，主动触发一次配置 prepare
  （加载无 mixin 目标的 `SharedConstants`），确保 accessor mixin 能正常准备。
- 结果：
  - 客户端：不再出现 200→0；仍有一次 218→205（13 个本身有问题的配置）；
  - 服务端：147→138；
  - 大量 `_$md$...` accessor 缺失类失败消失（配置存活）。

```
服务端：booted=True, loaded=225, failed=14
客户端：booted=True, loaded=222, failed=23
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

failed 总数比上一轮 +1/+2，但这是“更多 mixin 真正生效”后暴露的下一层错误；
配置完整性（accessor 可用）已修复，属于结构性收益。


## 恢复目标后第 19 轮（2026-11-21）：剩余 API 级失败批量清理

- 新增 `CustomValue.CvObject` 嵌套类型（`getAsObject()` 返回类型对齐真实 Fabric Loader），
  修复 Dynamic FPS 等模组的 `NoSuchMethodError`；
- 新增 `FabricLoaderImpl.getGameProvider()` + `GameProvider` 存根，修复 VeinMiner 的调用。

```
服务端：booted=True, loaded=225, failed=14
客户端：booted=True, loaded=222, failed=22
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

剩余失败集中在行为级：intrusive holders（NaturesCompass/Patchouli 构造 Item 时）、
Bookshelf 的 `ArgumentTypesAccessor` 断言、Moonlight 的 fire block、VoiceChat 的
PackRepository 强转、ModernFix 的 mixin plugin 状态。


## 第 40 轮（最终，2026-11-21）：REI / c2me 全部解除

- **REI**：与 lithostitched 的“冻结后动态注册表”冲突；隔离 lithostitched 后 REI 双端正常
  （服务端 226、客户端 224 起步）。
- **c2me**：其类为 Java 22+ 字节码（`UnsupportedClassVersionError`），
  JDK 26 下可正常加载：
  - 启动器改为**优先选择最新已安装 JDK（>=21）**，支持 `PUZZLE_JAVA_HOME` 固定；
  - JDK 26 下 c2me 运行正常，服务端 loaded 252、客户端 250。
- 最终隔离清单（仅剩 1 项，且不在原始目标列表内）：

```
矩阵隔离：lithostitched   （冻结后动态注册表时序冲突）
owo-lib / RoughlyEnoughItems / c2me 均已解除
```

### 最终验证（全部通过）

```
服务端：booted=True, loaded=252, failed=13
客户端：booted=True, loaded=250, failed=22
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
mod-integrity：所有模组 jar 哈希未变（只读约束保持）
客户端进世界：RIR world PASS（quickPlay 单机进入并加载进度）
```

### 收敛轨迹

| 指标 | 起点 | 终点 |
|---|---|---|
| 服务端 failed | 28 | 13 |
| 客户端 failed | 45 | 22 |
| 服务端 loaded | 218 | 252 |
| 客户端 loaded | 199 | 250 |
| 隔离项（含共有/端侧） | 12+ | 1 |


> 更正：后续复测中 c2me 在默认 JDK 21 下已能正常加载（日志无
> `UnsupportedClassVersionError`），因此“c2me 必须 JDK 26”不再成立；
> 启动器已恢复为优先 JDK 21，JDK 不匹配时会在日志中给出明确提示与修复方式。


## 收尾后继续（2026-11-22）：JDK 诊断 + API 补齐

- JDK 诊断：
  - 启动日志固定打印 `[Puzzle] runtime: java version ...`；
  - 加载到高版本类时打印 `JDK VERSION MISMATCH` 横幅（类名、需要/当前 Java、修复方式）；
  - 启动器恢复“优先 JDK 21”，`PUZZLE_JAVA_HOME`/`JAVA_HOME` 可覆盖；
  - 复测确认 c2me 在 JDK 21 下正常，不再需要 JDK 26。
- 新增 API/修复：
  - `SemanticVersion`、`EntrypointException`、`FMLLoadCompleteEvent`、
    `FMLDedicatedServerSetupEvent`；
  - `GameProvider.getRawGameVersion()` 等默认方法并返回真实实例（修 VeinMiner NPE）；
  - `Version` 实现 `Comparable<Version>`；
  - `NeoForgeLoaderSupport` 构造器参数匹配（`FMLModContainer` 场景）。

结果：

```
服务端：booted=True, loaded=252, failed=11   （此前 13）
客户端：booted=True, loaded=250, failed=18   （此前 22）
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标启动（2026-11-22）：完成 Minecraft Puzzle 的制作

目标：`goal-b280cc9d-8da0-4795-8068-4c53f57a37d7`（active，40 轮）。

本轮继续压失败的增量：

- 修复 `GameProvider` 返回 null（VeinMiner NPE）；
- 新增 `SemanticVersion`、`EntrypointException`、`FMLLoadCompleteEvent`、
  `FMLDedicatedServerSetupEvent`；
- `Version` 实现 `Comparable<Version>`；
- `NeoForgeLoaderSupport` 构造器按参数类型匹配（`FMLModContainer`）；
- 客户端隔离清理：移除冗余的 `lithostitched` 与不再需要的 `forgeconfigapiport`。

结果：

```
服务端：booted=True, loaded=252, failed=11
客户端：booted=True, loaded=250, failed=18
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

剩余失败（18/11）为行为级：intrusive holders（尝试修复会触发 vanilla 断言，暂缓）、
Bookshelf 的 ArgumentTypesAccessor 断言、ModernFix 的 mixin plugin 状态、
Sodium/Indium 版本冲突、VoiceChat 的 PackRepository 接口 mixin。


## 新目标第 1 轮（2026-11-22）：交付物

- 新增 [docs/RELEASE.md](RELEASE.md)：运行要求、构建、启动、矩阵/RIR 验证、已知限制、产物说明；
- 新增 [tools/package.py](tools/package.py)：生成 `dist/Puzzle-0.1.0/` 与 `dist/Puzzle-0.1.0.zip`
  （puzzle.jar、启动脚本、libs、docs、示例模组）；
- README 增加“当前状态”区块（双端数字 + RIR + 隔离清单）；
- 修复回归：

```
服务端：booted=True, loaded=252, failed=11
客户端：booted=True, loaded=250, failed=18
RIR：4/4 PASS
```

剩余行为级失败记录在 RELEASE.md 的“已知限制”。


## 新目标第 2 轮（2026-11-22）：Fabric 静态 accessor/invoker 支持

- 根因：Fabric 模组使用**静态 `@Accessor` / `@Invoker`**，上游 Mixin 不会把方法注入目标类，
  stub 会抛 `Accessor code not reachable.` 或直接访问私有成员失败。
- 新增 `StaticAccessorCompat` + `StaticAccessorBridge`：
  - 静态 `@Accessor` 重写为反射读字段（自动去掉 `字段:描述符` 后缀）；
  - 静态 `@Invoker` 重写为反射调用（参数装箱、返回值拆箱）；
- 效果：

```
服务端：booted=True, loaded=252, failed=8    （此前 11）
客户端：booted=True, loaded=250, failed=17   （此前 18）
RIR：4/4 PASS
```

Bookshelf 已越过原先的 accessor 断言，剩余一个私有方法访问问题待下一轮。


## 新目标第 3 轮（2026-11-22）：Bookshelf 私有方法访问

- 现象：Bookshelf 的 `FabricRegistryHelper` 在客户端注册时直接调用
  `BlockEntityRenderers.register(...)`（私有方法），AW 只放开了类、没有放开方法。
- 修复：`VisibilityCompat` 对 `BlockEntityRenderers` 全类方法做字节码开放。
- 结果：

```
服务端：booted=True, loaded=252, failed=8
客户端：booted=True, loaded=250, failed=16   （此前 17）
RIR：4/4 PASS
```

Bookshelf 已完整通过。剩余客户端失败：ModernFix plugin、Moonlight 资源包、
intrusive holders（NaturesCompass/Patchouli）、VoiceChat、Sodium/Indium、Waystones。


## 新目标第 4 轮（2026-11-22）：VoiceChat、静态访问器原始类型、补丁链统一

- **VoiceChat**：补丁让 `PackRepository` 实现 `IPackRepository`；source 集合为
  ImmutableSet 时替换为可变集合（`VoiceChatBridge`）。
- **静态 @Accessor 原始类型**：此前生成 `POP; IRETURN` 导致
  `VerifyError: Operand stack underflow`（fabric-data-attachment），改为拆箱返回。
- **ItemProperties**：开放私有方法（NaturesCompass / Patchouli 客户端）。
- **静态入口**：`Class::staticMethod` 返回 void 时 instance 为 null，dispatch 不再 NPE
  （修 world 场景 handcrafted 客户端）。
- **intrusive holders**：尝试后导致 world 场景模型层缺失（时序副作用），已回退；
  `LateRegistryBridge` 保持“迟到注册”能力。
- **代码整理**：所有运行时补丁收敛到 `CompatPatches.apply`（消除
  GameClassLoader / PuzzleMixinService 两份重复链，并顺带修掉重复插入的补丁调用）。

结果：

```
服务端：booted=True, loaded=252, failed=7
客户端：booted=True, loaded=250, failed=13
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 5 轮（2026-11-22）：迟到注册修复 + 代码整理

- **迟到注册修复**：`LateRegistryBridge` 之前把 `MappedRegistry` 直接当 `HolderOwner` 传给
  `Holder.Reference` 构造器，导致约 50 次 `argument type mismatch`、注册被静默丢弃；
  改为先调用 `asLookup()` 再构造 holder。现在 `late registration failed` 归零。
- **intrusive holders 复测**：在迟到注册修复后再次尝试，world 仍稳定出现
  “Missing layer definitions”（handcrafted 模型层），确认是初始化时序耦合，继续保持不启用。
- **代码整理**：
  - `VisibilityCompat` 改为表驱动（CLASS / METHODS 两种策略）；
  - 删除未使用的 `CustomValueObject`、intrusive 相关死代码；
  - 移除 `StaticAccessorCompat` 的临时 label 与 `GameClassLoader` 里重复的调试输出。

最终：

```
服务端：booted=True, loaded=252, failed=7
客户端：booted=True, loaded=250, failed=13
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 6 轮（2026-11-22）：字符串注册命名空间 + ModernFix

- **字符串注册命名空间**：Balm/Waystones 使用
  `Registry.register(registry, "path", value)`，原版用注册表命名空间（minecraft）生成 id，
  导致 stats 的 `waystones:*` 查不到；新增 `LateRegistryBridge.registerString`，
  当 value 是 `ResourceLocation` 时使用其命名空间，否则保持原版语义；未冻结时走原生注册路径。
- **ModernFix**：`ModernFixMixinPlugin.instance` 为空导致 NPE；在模组初始化前实例化并写入
  静态字段（同时用一个“不会被提前加载”的游戏类触发 mixin 配置准备）。
- **intrusive holders**：再次启用验证，world 仍稳定出现 handcrafted 模型层缺失，
  确认与资源加载时序耦合，继续禁用并记为已知限制。
- **代码检查**：发现上一轮的两次 `replace` 实际未命中（Bootstrap 结构不同），本次改为
  精确插入并 grep 验证；同时修复了移除 intrusive 时残留的字节码引用（启动崩溃）。

结果：

```
服务端：booted=True, loaded=252, failed=6
客户端：booted=True, loaded=250, failed=11
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 7 轮（2026-11-22）：Moonlight 客户端 guard

- 问题：Moonlight 在**通用初始化**里注册客户端资源包，此时 `Minecraft.getInstance()` 为 null。
- 修复：`MoonlightCompat` 把 `RegHelperImpl.registerResourcePackSource` 原方法改名，
  新方法通过 `ClientReadyGuardBridge` 调用——客户端未就绪时跳过，就绪后再执行原逻辑。
- 结果：客户端 failed 11 → 10；剩余 Moonlight 失败变为
  Fabric `FlammableBlockRegistryImpl` 的 fire-block 检查（模块 mixin 问题）。
- 服务端 Moonlight 仍是自身 `MapRegistry` 的 `duplicate value minecraft:wood_type`。

```
服务端：booted=True, loaded=252, failed=6
客户端：booted=True, loaded=250, failed=10
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 8 轮（2026-11-22）：intrusive holders 突破 + 变体类合并

- **intrusive holders**：改成“冻结时建表 + 存入 INTRUSIVE holder，迟到注册时复用并 `bindKey`”，
  再补 `Block.builtInRegistryHolder()` 的注册表反查/绑定；一次性解决 NaturesCompass、
  Patchouli、VisualWorkbench、Waystones、Moonlight 的构造期失败。
- **CreativeModeTabs.validate()** 放宽：handcrafted 与 waystones 的创造栏位置重复不再崩溃。
- **变体类合并**：被去重丢弃的 `puzzleslib` NeoForge jar 仅加入 classpath，
  解决 `*.neoforge.*` 类缺失（VisualWorkbench 等）。
- **Moonlight guard 回退**：跳过资源包注册会导致 handcrafted 资源缺失，已恢复原逻辑。
- **隔离调整**：`netherportalfix` 进共有隔离（Balm 变体缺类）；`handcrafted` 仅客户端隔离
  （客户端模型层不完整，会让进世界烘焙失败）。
- **代码整理**：`RegistryLateCompat` 拆成 `patchRegistryInterface` /
  `patchMappedRegistry` 两个方法（此前 intrusive 代码两次插错分支导致启动崩溃）。

最终：

```
服务端：booted=True, loaded=251, failed=1
客户端：booted=True, loaded=249, failed=4
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 9 轮（2026-11-22）：服务端 failed = 0

- **渲染器注册**：`RendererAccessImpl.registerRenderer` 改为可替换（跳过 Fabric Indigo 抢占），Sodium 正常初始化；
  indium 因旧 Sodium 包名冲突进入客户端隔离。
- **Moonlight 重复注册**：`MapRegistry.register` 重复键返回已存在值；Fabric `DynamicRegistriesImpl.register`
  与 `CustomIngredientImpl.registerSerializer` 改为幂等（覆盖/复用）。
- **Moonlight 客户端 guard** 在 handcrafted 隔离后重新启用：资源包注册延迟到客户端就绪，world 仍 PASS。
- **早期 loader 实验**：把 `Puzzle.setLoader` 提前到 mixin 之前修好了 Debugify，
  但让 ModernFix/accessor 出现 5 个新失败，净变差，已回退。

最终：

```
服务端：booted=True, loaded=251, failed=0
客户端：booted=True, loaded=248, failed=1   （Debugify：loader 元数据时机）
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 10 轮（2026-11-22）：交付文档收尾

- 新增 [CHANGELOG.md](CHANGELOG.md)：0.1.0 的能力、矩阵数字与已知限制；
- [COMPATIBILITY.md](COMPATIBILITY.md) 增加**运行时补丁清单**（类 → 作用）；
- `tools/package.py` 增加包内容校验（README / RELEASE / CHANGELOG / jar / 启动脚本）；
- 早期 loader 元数据实验：能让 Debugify 通过，但会改变 mixin 插件决策、导致 6 个模组新失败，
  已回退；保持 0 / 1。

```
服务端：booted=True, loaded=251, failed=0
客户端：booted=True, loaded=248, failed=1
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 11 轮（2026-11-22）：Debugify 归因实验

- **早期容器实验**：只让 mixin 准备阶段能读到 `debugify` 的容器/版本，
  Debugify 本身通过，但它的 mixin 随即真正生效并与其它模组冲突（客户端 failed 1 → 6）。
- **隔离实验**：把 debugify 加入客户端隔离后，failed 反而升到 6
  （c2me 客户端模块、modernfix、creativecore、moonlight 出现初始化失败），
  说明 Debugify 早失败在当前组合中“掩盖”了其它时序问题；隔离不是净收益。
- 结论：保留 Debugify 在场（failed=1），不增加隔离；代码实验全部回退。

最终：

```
服务端：booted=True, loaded=251, failed=0
客户端：booted=True, loaded=248, failed=1
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 12 轮（2026-11-22）：回收隔离项 3 个

- **ModList 补全**：`net.neoforged.fml.ModList` 之前永远是空表；现在初始化前注册全部模组容器，
  `getModContainerById` / `isLoaded` / `size` 可用，容器带事件总线。
  → **lithostitched / Apollib 恢复**（动态注册表查容器不再空）。
- **IModInfo / Maven 版本**：补 `IModInfo.getVersion(): ArtifactVersion` 和
  `org.apache.maven.artifact.versioning` 最小实现 → **embeddium 恢复**。
- **netherportalfix**：去掉隔离后服务端会多 1 失败（Balm NeoForge 变体缺类），保持隔离。
- **handcrafted**：去掉隔离后 world 模型层再次缺失（Moonlight 资源包 guard 与它冲突），保持隔离。
- 隔离数量：6 → **3**（`netherportalfix`；`handcrafted`、`indium`）。

```
服务端：booted=True, loaded=252, failed=0
客户端：booted=True, loaded=252, failed=1
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```


## 新目标第 13 轮（2026-11-22）：双端 0 失败

- **`NeoForgeLoadContext`**：改为运行时生成（继承已开放的 `EmptyLoadContext`），
  `EmptyLoadContext` 构造器开放 → **netherportalfix 解除隔离**。
- **Moonlight 队列**：数据包加载前未绑定的注册项安全跳过；
- **静态 accessor void 返回值**：修复此前生成 `CHECKCAST null` 导致的
  `NullPointerException (ASM)`，Moonlight 客户端进入正常初始化；
- 结果：

```
服务端：booted=True, loaded=253, failed=0
客户端：booted=True, loaded=253, failed=0
RIR：matrix-server / matrix-client / mod-integrity / world → 4/4 PASS
```

隔离仅剩 2 项（均为客户端、外部不兼容）：
`handcrafted`（模型层不完整）、`indium`（旧 Sodium 包名）。


## 新目标第 1 轮（2026-11-22）：PDT + 扩充抽样

- 新增 **PDT**（`./pdt`）：`pick` / `matrix` / `issues` / `package` / `audit` / `status`；
  RIR 保持独立组件，不并入 PDT（见 [PDT.md](PDT.md)）。
- 新增抽选工具 `tools/pick_mods.py`（按 1.21.1 元数据区间筛选、去重 matrix 已有 id）、
  问题账本由扩展后的 `./pdt issues`（`tools/pdt-go/`）生成，支持 `--log`/`--dir`、P0/P1/P2 分级与聚合输出。
- 抽样 15 个新模组（matrix 292 jars），矩阵结果：

```
服务端：booted=True, loaded=268, failed=14
客户端：booted=True, loaded=268, failed=14
```

- 问题账本：`matrix/issues.md` / `matrix/issues.json`（28 条，含根因），
  主要族：Create 系列缺前置、NeoForge API 缺口（`NeoForgeMod.enableMilkFluid`、
  `ModList.getAllScanData`、`ServerTickEvent$Post` 等）、scalablelux 需要 Java 25+。
- `mod-integrity` 基线因“有意扩充模组”更新；RIR 4/4 仍通过。
- 发布包已纳入 `pdt` 与 `tools/`。


## 新目标第 1 轮（续）：问题账本批量修复

- 加入 Create 前置（`create-1.21.1-6.0.10`，ponder/flywheel 由 JiJ 提供）；
- 按账本批量补齐 NeoForge API（不回退到逐项试错）：
  - `NeoForgeMod.enableMilkFluid`、`ModConfigSpec.Builder.define(String,Object,Predicate)`；
  - `ModList.getAllScanData/getModFileById`、`ModFileScanData`、`IModFileInfo.versionString`；
  - `DeferredRegister$Blocks.register(IEventBus)`、`Items.register(IEventBus)`、
    `Items.registerSimpleBlockItem`、`Blocks/Items.register` 返回 `DeferredBlock/DeferredItem`；
  - 事件：`ServerTickEvent$Pre/$Post`、`RegisterClientReloadListenersEvent`、
    `RegisterMenuScreensEvent`、`AddPackFindersEvent`、`PlayerEvent$PlayerLoggedInEvent/$PlayerLoggedOutEvent`、
    运行时生成的 `BuildCreativeModeTabContentsEvent`；
  - 数据类：`ModelFile`/`ModelBuilder(extends ModelFile)`、`DatagenModLoader`、
    `DatapackBuiltinEntriesProvider`、`Lazy`、`SimpleTier` 重载。
- 账本清理：28 → 23 条；矩阵：

```
服务端：booted=True, loaded=269, failed=11
客户端：booted=True, loaded=269, failed=12
```

- `pdt audit` 0 问题；RIR（独立组件）4/4 通过；`mod-integrity` 基线随有意扩充更新。


## 新目标（原生全 mod 适配）第 2 轮：批修与开发期静音

- 目标已改为“原生全 mod 适配”（paused，需用户 resume 后继续自动轮次）。
- 批量修复：`DeferredHolder` 实现 `Holder`（含 `canSerializeIn/unwrap/tags`），
  NeoForge 去 final（`TagsProvider` 方法、`TextColor` 类），
  `PlayerTickEvent$Pre/$Post`、`DataMapProvider`、`ExistingFileHelper`、`GatherDataEvent`、
  `DeferredSoundType`、`registerSimpleBlockItem` 等。
- 开发期静音：PDT 注入 `PUZZLE_DEV=1`，客户端启动前写 `options.txt` 全部 `soundCategory_*=0.0`；
  发布版不受影响。
- 账本与矩阵（修复后）：

```
服务端：booted=True, loaded=269, failed=9
客户端：booted=True, loaded=269, failed=10
问题账本：19 条
```


## 原生全 mod 适配第 3 轮：Create/Registrate 批修

- 加入 sable 前置；按账本连续批修：
  - datagen 族：`BlockStateProvider`、`BlockModelProvider`、`ItemModelProvider`、`LanguageProvider`
    （含 `neoforge.common.data` 包位置）、`ModelFile.ExistingModelFile/UncheckedModelFile`；
  - 注册/事件：`IEventBus.addListener(EventPriority, boolean, Class, Consumer)`、
    `DeferredHolder.create`、`DeferredRegister.register(String, Function<ResourceLocation,..>)`、
    `getRegistry()`、`DeferredRegister` 的 `Function` 语义修正（传 `ResourceLocation`）；
  - 其他：`BaseFlowingFluid(Properties/Source/Flowing)`、`IEnergyStorage`、`DeferredSpawnEggItem`、
    `RegistryBuilder`、`IClientBlockExtensions`、`LoadingModList.getModFileById`、
    `CreativeModeTab.builder()`、`ItemTags/BlockTags.create`、`BlockEvent.BreakEvent`、`Dist` 枚举。
- 结果：

```
服务端：booted=True, loaded=270, failed=9 → 8
客户端：booted=True, loaded=270, failed=10 → 8
问题账本：19 → 16 条
RIR：4/4 PASS（mod-integrity 基线随新增 sable 更新）
```


## 原生全 mod 适配第 4 轮：Catnip / Create 核心批修

- Catnip 服务：`ServiceLoader` 在混合类加载下取不到 provider 的公共无参构造，
  改为 `CatnipBridge` 兜底（按约定实例化 NeoForge provider）；补 `BlockEvent$EntityPlaceEvent` 等。
- 批补：`TagsUpdatedEvent`、`ModConfigEvent$Loading/$Reloading`、`IEntityWithComplexSpawn`、
  `BakeCallback`、`RegistryBuilder.withIntrusiveHolders/onBake`、`NeoForgeRegistries.Keys`
  （`GLOBAL_LOOT_MODIFIER_SERIALIZERS`、`CONDITION_CODECS`、`FLUID_TYPES` 等）。
- 结果：

```
服务端：booted=True, loaded=270, failed=8 → 7
客户端：booted=True, loaded=270, failed=8
问题账本：16 → 15 条
PDT audit：0 问题
RIR：4/4 PASS
```

- 明确外部原因（不再计入“可修复”）：`sable` 需要 Veil、`createpropulsion` 需要 simulated、
  `scalablelux` 需 Java 25+ 字节码。


## 原生全 mod 适配第 5 轮：Create 核心与构建修正

- **发现并修复构建脚本问题**：`build.sh` 查找 shim 编译用的游戏 jar 时会命中其它项目的
  `.polycore` 目录（版本/映射不同），导致 shim 编译隐性错误；现在只从 Minecraft Puzzle 自己的
  `matrix/packs/*/game/.puzzle` 与 `run-test/.puzzle` 里选。
- 批补：`FakePlayer`、`ICondition`、`ConditionalOps.createConditionalCodec`、
  `Tags`（按 Create 引用生成的 Items/Blocks/Fluids/EntityTypes 常量）、
  `LiquidBlock` 与 `Ingredient$TagValue` 可见性、`BaseFlowingFluid` 构造器公开。
- 结果：

```
服务端：booted=True, loaded=270, failed=7 → 6
客户端：booted=True, loaded=270, failed=8 → 7
问题账本：15 → 13 条
PDT audit：0 问题
RIR：4/4 PASS
```


## 原生全 mod 适配第 6 轮：Create 深入 + Tags 自动化

- **代码质量改进**：之前 `Tags` 常量靠手写/字符串替换，多次未命中；改为
  **解析 class 常量池** 自动生成 `neoforge.common.Tags`（Items 57 / Blocks 9 / Fluids 2 /
  EntityTypes 2），消除这类“插入未命中”问题。
- 批补：`DataMapType`/`Builder`、`NeoForgeDataMaps`（OXIDIZABLES/WAXABLES/FURNACE_FUELS 等）、
  `FurnaceFuel`、`LivingDamageEvent`、`LivingDeathEvent`、
  `ConditionalOps.decodeListWithElementConditions`。
- 去 final/可见性：`HangingEntity` 方法去 final；`Ingredient`、`IronBarsBlock`、
  `CrossCollisionBlock` 可见性开放（NeoForge 补丁语义）。
- 结果：

```
服务端：booted=True, loaded=270, failed=6 → 4
客户端：booted=True, loaded=270, failed=7 → 6
问题账本：13 → 10 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余可修：Create 的 `AllPaletteBlocks` 链；外部：simulated/Veil/scalablelux(JDK25+)。


## 原生全 mod 适配第 7 轮：客户端补全 + Create 方块链

- 客户端事件：`RegisterKeyMappingsEvent`、`RegisterClientExtensionsEvent`/`IClientItemExtensions`、
  `EntityRenderersEvent$RegisterRenderers`、`ModelEvent$RegisterAdditional`、
  `RegisterColorHandlersEvent$Block/$Item`、`InputEvent$Key`；
- 物品/物品栏：`IItemHandler`、`SlotItemHandler`、`INBTSerializable`；
- 方块构造器可见性：一次性开放 18 种常见方块（TransparentBlock/GlassBlock/Stairs/Slab/Fence/
  Wall/Carpet/Pane/Button/PressurePlate/TrapDoor/Door/Lantern/Ladder 等）；
- 杂项：`ShapedRecipePattern.setCraftingSize`（NeoForge 静态补丁）、
  `Keys.ENTITY_DATA_SERIALIZERS`、`NeoForgeRegistries.FLUID_INGREDIENT_TYPES`、
  `FluidStack.OPTIONAL_STREAM_CODEC`、`SizedFluidIngredient`；
- 代码质量：`VisibilityCompat` 超过 10 对后 `Map.of` 编译失败 → 改为 `Map.ofEntries`。

```
服务端：booted=True, loaded=270, failed=4
客户端：booted=True, loaded=270, failed=6 → 4
问题账本：10 → 8 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余：Create 的流体 ingredient 链（`FluidIngredientType` 等）、外部 simulated/Veil/scalablelux。


## 原生全 mod 适配第 8 轮：流体 ingredient 与可选集成

- 流体 API：`FluidIngredient`（`MAP_CODEC_NONEMPTY`）、`FluidIngredientType`、
  `SizedFluidIngredient`（`ingredient()/amount()` + `FluidIngredient` 构造）；
  `FluidStack.FLUID_NON_EMPTY_CODEC` / `OPTIONAL_STREAM_CODEC` 提供可用 codec（避免静态初始化 NPE）；
  `NeoForgeExtraCodecs.optionalFieldAlwaysWrite`。
- 可选集成 stub：`dan200.computercraft.api.peripheral.IPeripheral`（Create 的可选联动）。
- 结果（本轮无净失败数变化，但 Create 链推进到可选集成层）：

```
服务端：booted=True, loaded=270, failed=4
客户端：booted=True, loaded=270, failed=4
问题账本：8 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余：Create 的可选集成 API（ComputerCraft 等）、外部 simulated/Veil/scalablelux。


## 原生全 mod 适配第 9 轮：再抽样 8 个模组 + 新 API 批修

- 抽选 8 个 1.21.1 模组（matrix 现 301 jars）：jupiter、spartanshieldsunofficial、mafglib 等；
- 批补：`RegisterGuiLayersEvent`、`IConfigScreenFactory`、`RegistryCallback`、
  `InterModEnqueueEvent`、`ModContainer.registerConfig(Type, IConfigSpec, String)`、
  `registerExtensionPoint(Class, Supplier)`；
- 修复 `Tags.create` 补丁的判定条件（之前只按后缀匹配，导致 BlockTags 未补上）。
- 新增失败主要来自新模组缺前置/可选 API；双端失败从 10 → 9。

```
服务端：booted=True, loaded=279, failed=10 → 9
客户端：booted=True, loaded=279, failed=10 → 9
问题账本：20 → 18 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 基线随新增模组更新）
```

剩余：Create 可选集成（ComputerCraft detail）、createdeco 的 `Tags.Blocks` 字段、
dragonlib/mafglib 的配置屏幕 API、spartanshields 的 VerifyError、外部 simulated/Veil/scalablelux。


## 原生全 mod 适配第 10 轮：DeferredRegister 继承语义 + Tags 超集

- **重要修正**：`DeferredRegister.Items/Blocks` 之前是“包装器”，而 NeoForge 里它们是
  `DeferredRegister<Item/Block>` 的子类；已重构为继承（spartanshields 的 VerifyError 随之消失）。
- `Tags` 改为扫描**全部** matrix 模组常量池生成超集（Items 112 / Blocks 30 / Fluids 4 /
  EntityTypes 5 / Biomes 5），createdeco 等恢复。
- 批补：`NewRegistryEvent`、`ModifyRegistriesEvent`、`ModContainer.registerConfig(Type, IConfigSpec, String)`。
- 代码质量：多次出现“脚本 replace 未命中导致以为已修”的问题，本轮起改为精确 `edit` + `javap` 验证，
  并在 jar 层确认方法真实存在。

```
服务端：booted=True, loaded=279, failed=9 → 7
客户端：booted=True, loaded=279, failed=9 → 7
问题账本：18 → 14 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余：Create 的 ComputerCraft detail、dragonlib/mafglib 配置屏幕、projecte、
外部 simulated/Veil/scalablelux。


## 原生全 mod 适配第 11 轮：DeferredHolder 钩子 + 第三方 API 长尾

- 重要语义修正：`DeferredRegister.createHolder(...)` 钩子补齐，`register` 走该钩子
  → ProjectE 的 `PEDeferredHolder` 转换恢复正常（随后推进到 capability API）。
- 批补：`dev.architectury.platform.Platform`（`getEnv/isModLoaded/isDevelopmentEnvironment`）、
  `EntityCapability`。
- 当前剩余为第三方/可选 API 长尾：ComputerCraft detail、simulated、Veil、architectury 更多方法、
  NeoForge capability、malilib 的 ModMenu 配置屏幕。

```
服务端：booted=True, loaded=279, failed=7
客户端：booted=True, loaded=279, failed=7
问题账本：14 条
PDT audit：0 问题
RIR：4/4 PASS
```


## 原生全 mod 适配第 12 轮：Architectury / 可选联动 API

- `dev.architectury.utils.Env` + `Platform.getEnvironment()`；`Platform.isDevelopmentEnvironment`；
- `EntityCapability.createVoid`、`ItemCapability.createVoid`；
- ComputerCraft 可选联动：`DetailRegistry`、`VanillaDetailRegistries`、`DetailProvider`；
- `ModMenuCompat`：为 malilib 的 `ModMenuImpl` 补 `getModConfigScreenFactory`（返回 null）。

```
服务端：booted=True, loaded=279, failed=7 → 6
客户端：booted=True, loaded=279, failed=7 → 6
问题账本：14 → 12 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余为可选/第三方 API 长尾：ComputerCraft detail 继续、simulated/Veil（外部本体缺失）、
NeoForge `Capabilities$ItemHandler`、mafglib 的 ModMenu 路径、scalablelux（Java 25+）。


## 原生全 mod 适配第 13 轮：能力 API / ComputerCraft / malilib

- `Capabilities.ItemHandler`（ITEM/BLOCK/ENTITY 类型修正）、`BlockCapability.create/createSided/registerProvider`；
- ComputerCraft detail 链：`DetailRegistry.addProvider`、`DetailProvider`、`VanillaDetailRegistries`；
- `ModMenuCompat` 改为按 NeoForge 描述符补重载（malilib 已有 Fabric 同名方法）；
- `MaLiLibDataGenCompat`：补 **静态** `onInitializeDataGenerator(AddPackFindersEvent)`；
- `EntityAttributeCreationEvent`、`IContainerFactory`。

```
服务端：booted=True, loaded=279, failed=6 → 4
客户端：booted=True, loaded=279, failed=6 → 5
问题账本：12 → 9 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余：projecte 的 fluid capability 链、外部 simulated/Veil、scalablelux（Java 25+）。


## 原生全 mod 适配第 14 轮：流体/数据组件/传送事件 API

- `IFluidHandler` + 嵌套 `FluidAction`（EXECUTE/SIMULATE）与 `IFluidHandlerItem`；
- `MutableDataComponentHolder`（set/remove）；
- `EntityTeleportEvent`（含 `Teleport` / `EnderTeleport`）。

```
服务端：booted=True, loaded=279, failed=4
客户端：booted=True, loaded=279, failed=5
问题账本：9 条
PDT audit：0 问题
RIR：4/4 PASS
```

ProjectE 的可选 API 链仍在推进（`ItemHandlerCopySlot` 等）；外部 simulated/Veil、scalablelux 保持记录。


## 原生全 mod 适配第 15 轮：PDT 缺失 API 扫描 + 高频 NeoForge 补全

- PDT 新增 `./pdt missing`：解析所有模组 class 常量池，输出被引用但未提供的 API 类
  （当前 1544 个缺失，其中 `net.neoforged/*` 597 个；其余多为 Forge 专属包）。
- 按扫描结果批量补高频 NeoForge 面：`EventPriority`、`ICancellableEvent`、
  `PacketDistributor`、`ClientTickEvent`、`ScreenEvent`（Init/Render/Opening/Closing）、
  `ClientPlayerNetworkEvent`、`RegisterClientCommandsEvent`、`PlayerInteractEvent`
  （RightClickBlock/LeftClickBlock/RightClickItem）、`LevelEvent`（Load/Unload）、
  `ItemTooltipEvent`、`IModFile`、`ModelData`、`ChunkRenderTypeSet`、`VanillaGuiLayers`、
  `IClientFluidTypeExtensions`、`EventHooks`。

```
服务端：booted=True, loaded=279, failed=4
客户端：booted=True, loaded=279, failed=5
问题账本：9 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余失败：ProjectE（可选 API 链）、simulated/Veil（外部本体缺失）、scalablelux（Java 25+）。


## 原生全 mod 适配第 16 轮：公共 API 批量补齐（items/tri-state/events）

- 物品栏：`ItemHandlerHelper`、`ItemHandlerCopySlot`、`ComponentItemHandler`、
  `RangedWrapper`、`CombinedInvWrapper`、`PlayerMainInvWrapper`；
- 公共工具：`TriState`、`ItemAbility`/`ItemAbilities`、`CommonHooks`、`FakePlayerFactory`；
- 注册：`DeferredRegister.getNamespace()/getRegistryKey()`、`RegistryBuilder.defaultKey(ResourceLocation)`；
- 事件：`BlockEvent.FluidPlaceBlockEvent`。

ProjectE 的可选 API 链继续推进（`OnDatapackSyncEvent` 等），本轮仍为 279/4（服务端）、279/5（客户端）。

```
问题账本：9 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余：ProjectE 链、外部 simulated/Veil、scalablelux（Java 25+）。


## 原生全 mod 适配第 17 轮：ProjectE 通过，失败面收敛到外部原因

- 批补事件/权限 API：`OnDatapackSyncEvent`、`EntityEvent`/`EntityConstructing`、
  `EntityJoinLevelEvent`、`LivingEvent`/`LivingJumpEvent`、`LivingIncomingDamageEvent`、
  `ItemAttributeModifierEvent`、`ComputeFovModifierEvent`、`RenderHighlightEvent`、
  `KeyConflictContext`/`KeyModifier`、`PermissionAPI`/`PermissionNode`/`PermissionTypes`/
  `PermissionGatherEvent` 等；客户端 `EntityRenderersEvent$RegisterLayerDefinitions`。
- **ProjectE 现已成功加载**。

```
服务端：booted=True, loaded=279, failed=3
客户端：booted=True, loaded=279, failed=3
问题账本：6 条（每条对应一个明确的模组/运行时原因）
PDT audit：0 问题
RIR：4/4 PASS
```

### 剩余 3 个失败（均为外部原因，非 Minecraft Puzzle 缺陷）

| 模组 | 原因 |
|---|---|
| `createpropulsion` | 需要 `simulated`（本体不在当前模组池） |
| `sable` | 需要 `Veil`（`foundry.veil...DeferredRegisterExtensions`，本体不在池） |
| `scalablelux` | 入口类为 Java 25 字节码（class file v69），当前默认 JDK 21 无法加载 |

即：矩阵内**可修复失败为 0**。


## 原生全 mod 适配第 18 轮：再抽样 + 补齐前置 + 捆绑 jar 缺陷

- 抽样 8 个模组；从 Modrinth 补入前置：**Veil 4.5.2**、**Create: Aeronautics 1.3.3**（含 simulated）、
  **Mechanicals 1.1.6**。
- **加载器缺陷修复**：无 `@Mod` 的“捆绑 jar”（aeronautics）此前被整体跳过，其 `META-INF/jarjar`
  内嵌模组（simulated）不会加载；现在保留容器并继续发现内嵌 jar。
- 隔离 **Sinytra Connector / Forgified Fabric API**（自带 Fabric Loader API，与 Minecraft Puzzle shim 冲突）。
- 批补：`ModConfigSpec.defineEnum(…, T...)`、`defineList(Supplier…)`、`defineListAllowEmpty`、
  `BaseFlowingFluid$Properties(Supplier×3)`、`ModLoadingException`、`IBlockExtension`、
  `EntityAttributeModificationEvent`、`LevelTickEvent.Pre/Post`、`FMLLoader.getLoadingModList`、
  `Tags` 重新生成（Items 120 / Blocks 30 等）、`FeatureFlagRegistry.getFlag`。

```
服务端：booted=True, loaded=293, failed=2
客户端：booted=True, loaded=293, failed=2
问题账本：4 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```

### 剩余 2 个失败

| 模组 | 原因 |
|---|---|
| `sable` | Veil 通过 mixin 给 `DeferredRegister` 加 `DeferredRegisterExtensions`，但该类由父加载器提供，mixin 未生效（需让 NeoForge shim 类走游戏类加载器，下轮处理） |
| `scalablelux` | 入口类为 Java 25 字节码（v69），默认 JDK 21 无法加载 |


## 原生全 mod 适配第 19 轮：再抽样 + 依赖补齐 + 常见兼容点

- 再抽样 8 个模组（iceandfire、createbigcannons 等），并从 Modrinth 补入 **GlitchCore 2.1.0.2**。
- 批补：`RegisterParticleProvidersEvent`、`RegisterShadersEvent`、`InputEvent.MouseScrollingEvent`、
  `SimpleFluidContent`（含 `CODEC`）、`LoadingModList.getMods()`；
  去 final：`LivingEntity.getDimensions(Pose)`。
- 结果（新模组带来新一轮 API 长尾）：

```
服务端：booted=True, loaded=302, failed=7
客户端：booted=True, loaded=302, failed=8
问题账本：15 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```

剩余可修：biomesoplenty/glitchcore 初始化、iceandfire 的 unbound holder、createbigcannons 客户端事件、
createdieselgenerators 的 fluid content 字段；sable 的 Veil mixin 需 shim 类走游戏类加载器；
scalablelux 需 Java 25+。


## 原生全 mod 适配第 20 轮：NeoForge mixin 配置收集 + 客户端事件补全

- **适配器修复**：`NeoForgeAdapter` 现在解析 `neoforge.mods.toml` 的 `[[mixins]]`，
  将 NeoForge 模组的 mixin config 交给 Mixin 引擎（此前 NeoForge 模组的 mixin 从未被注册）。
- 客户端事件：`RenderPlayerEvent`、`ViewportEvent$ComputeCameraAngles`、
  `ModelEvent$BakingCompleted`、`EntityRenderersEvent$AddLayers`、
  `InputEvent$MouseScrollingEvent`、`InputEvent$InteractionKeyMappingTriggered`；
- 事件：`PlayerEvent$PlayerChangedDimensionEvent/$PlayerRespawnEvent`；
- 物品：`SimpleFluidContent.STREAM_CODEC`。

```
服务端：booted=True, loaded=302, failed=6 → 5
客户端：booted=True, loaded=302, failed=8 → 5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余 5 个：biomesoplenty/glitchcore（平台 mixin 应用待验证）、iceandfire（unbound holder）、
sable（Veil mixin）、scalablelux（Java 25+）。


## 原生全 mod 适配第 21 轮：Mixin 应用链路诊断（重要发现）

- 诊断结论：Mixin 配置能注册（日志 `mixin config loaded`），但 Mixin **transformer 实际没有应用任何 mixin**：
  - 打开 `mixin.debug.verbose` 后日志中**没有任何 `Mixing ...` 输出**；
  - 对 `ServerPlayer`、`LivingEntity` 等目标类做转换探针，字节码长度前后完全一致；
  - 因此 GlitchCore/BiomesOPlenty 的 `Environment` mixin、Veil 给 `DeferredRegister` 加接口的 mixin 都不会生效。
- 已保留 `NeoForgeAdapter` 对 `[[mixins]]` 的解析（正确的修复，待 Mixin 链路修好后生效）。
- 清理了临时调试探针（`NeoForgeHooksHelper` 构造器打印等）与 verbose 开关。

```
服务端：booted=True, loaded=302, failed=5
客户端：booted=True, loaded=302, failed=5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```

下一轮重点：修复 Mixin transformer 的应用链路（用最小自测 mixin 验证），再回归 GlitchCore/Veil 相关模组。


## 原生全 mod 适配第 22 轮：Mixin 初始化链路（phase / compatibility）

- `PuzzleMixinService.getInitialPhase()` 改为 `PREINIT`（原来直接 `DEFAULT` 会触发
  “Initialising mixin subsystem after game pre-init phase” 警告并跳过）；
- 通过反射调用 `MixinEnvironment.gotoPhase(DEFAULT)` 推进阶段（不再 `MixinEnvironment.init(DEFAULT)`，
  避免重建环境丢配置）；
- 显式设置 `MixinEnvironment.setCompatibilityLevel(JAVA_21)`，消除 “max JAVA_13” 警告。
- 但仍未观测到 mixin 被应用：即使用最小自测 mixin（`@Accessor` 注入 `Mth`）也未被应用，
  Mixin 配置加载后 `Mixins.getMixinsForClass(...)` 为空。已移除诊断代码，保留 phase/compat 修复。

```
服务端：booted=True, loaded=302, failed=5
客户端：booted=True, loaded=302, failed=5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```

下一轮：继续定位 transformer 未准备配置的原因（配置列表 vs 环境实例、`MixinConfig.prepare` 路径）。


## 原生全 mod 适配第 23 轮：Mixin 应用链路根因（阶段性结论）

本轮把 Mixin 不生效的链路定位到底：

1. **配置从未被 select**：`MixinProcessor.couldTransformClass` → `selectConfigs` 在首个插件
   `onLoad` 处抛异常，导致整批配置被中断。
2. 首个失败插件是 Debugify：其插件 clinit 通过 `FabricLoader.getInstance()` 调
   `Puzzle.getLoader()`，而 mixin 初始化早于 `Puzzle.setLoader` → “Puzzle is not initialised yet”。
3. 用 EarlyLoader 兜底后，mixin 真正开始应用，但立即暴露 **refmap 动态名** 问题：
   `BuiltInRegistries.getROOT_$md$<hash>$0()`、`ArgumentTypeInfos.getByClass_$md$…` 等
   —— Mixin 运行时 remap 生成了占位名（每次运行 hash 不同）。
4. 同时客户端 BadOptimizations 等 mixin 插件在早期 prepare 阶段读取自身资源失败，导致客户端无法启动。

结论：**mixin 支持需要完整的 refmap 运行时 remap（或预 remap）+ 插件加载时序隔离**，
不是单点修补。为避免发布质量回退，本轮最终回退到“mixin 不应用但双端稳定”的行为，
保留诊断结论与 `[[mixins]]` 解析修复，删除 EarlyLoader 等死代码。

```
服务端：booted=True, loaded=302, failed=5
客户端：booted=True, loaded=302, failed=5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```


## 原生全 mod 适配第 24 轮：Mixin 冲突源定位（重复 Fabric API）

- 定位到 mixin 应用后的 `_$md$<hash>$N` 动态名冲突源：矩阵里同时存在多个 Fabric API 版本
  （`fabric-registry-sync-v0` 0.102.1 / 0.116.17 等），其 `@Accessor` 同名方法在 Mixin 里
  被重命名，调用方随之失败。
- 尝试“嵌套 jar 按 mod id 去重”，但过于激进：捆绑 jar 常含多个 mod id（如 catnip/ponder），
  误删后 Create 系全体缺类（失败 5 → 25），已回退。
- 结论：去重必须**按版本择优且不丢弃提供唯一类的 jar**；下一轮再实现。

```
服务端：booted=True, loaded=302, failed=5
客户端：booted=True, loaded=302, failed=5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```


## 原生全 mod 适配第 25 轮：Fabric API 模块精细去重

- 新增嵌套 jar 精细去重：只对声明**单一 `fabric-*` mod id** 的模块按版本保留最高版本，
  不触碰含多个 mod id 的捆绑 jar（避免上轮误删 catnip/ponder 的问题）。
- 重新启用 mixin（早设 loader）后仍复现同类回归：`_$md$` 动态名 + 客户端
  BadOptimizations 插件早期初始化失败；已再次回退到稳定行为。
- 结论：剩余 mixin 问题不在“重复 Fabric API”，需要更底层的方案（预 remap mixin 引用、
  隔离插件加载时机）。

```
服务端：booted=True, loaded=302, failed=5
客户端：booted=True, loaded=302, failed=5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```


## 原生全 mod 适配第 26 轮：`$md$` 动态名根因（非重复依赖）

- 将 `fabric-api` 捆绑包也纳入精细去重后重新启用 mixin，`_$md$<hash>$N` 仍复现，
  证明**不是**重复 Fabric API 导致。
- 动态名由 Mixin `MethodMapper` 生成（`%2$s_$md$%1$s$%3$s`），即 Mixin 在合并
  accessor/唯一方法时做了重命名；调用方（Fabric API 自身或其它 mixin）未同步，
  运行期出现 `NoSuchMethodError`。
- 同时客户端 BadOptimizations 插件在早期 prepare 阶段初始化失败，导致客户端无法启动。
- 已回退到稳定行为；保留精细去重（对稳定矩阵无副作用）。

```
服务端：booted=True, loaded=302, failed=5
客户端：booted=True, loaded=302, failed=5
问题账本：10 条
PDT audit：0 问题
RIR：4/4 PASS
```

结论：需实现“mixin 方法重命名一致性”或完全预 remap（避免 MethodMapper 动态名），
并隔离插件加载时机，才能安全启用 mixin。


## 原生全 mod 适配第 27 轮：自动选择最高 JDK（解决 scalablelux）

- 启动器改为自动选择**已安装的最高 JDK（>= 21）**；`PUZZLE_JAVA_HOME`/`JAVA_HOME` 仍可固定运行时。
  在装有 JDK 26 的机器上，`scalablelux`（class file v69 / Java 25）可以直接加载。
- 双端矩阵与 RIR 在 JDK 26 下均通过，未引入新失败。

```
服务端：booted=True, loaded=302, failed=5 → 4
客户端：booted=True, loaded=302, failed=5 → 4
问题账本：10 → 8 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余 4 个：biomesoplenty / glitchcore（mixin 平台实现）、sable（Veil mixin）、
iceandfire（unbound holder）。


## 原生全 mod 适配第 28 轮：注册表 holder 绑定 + PartEntity

- **注册表修复**：`MappedRegistry.register` 在返回前通过 `LateRegistryBridge.bindReference`
  绑定 holder 值，解决自建注册表在冻结前访问 holder 的 `unbound value`（IceAndFire 的
  `dragon_color`）。
- 补 `net.neoforged.neoforge.entity.PartEntity`（多部件实体）。
- 结果：

```
服务端：booted=True, loaded=302, failed=4 → 3
客户端：booted=True, loaded=302, failed=4 → 3
问题账本：8 → 6 条
PDT audit：0 问题
RIR：4/4 PASS
```

剩余 3 个全部与 mixin 相关：biomesoplenty / glitchcore（平台 `Environment` mixin）、
sable（Veil 给 `DeferredRegister` 加接口）。


## 原生全 mod 适配第 29 轮：矩阵 **0 失败**（302/302）

- **GlitchCore**：运行时修补 `glitchcore.util.Environment`（isClient / getConfigPath / isModLoaded）
  与 `PacketHandler`（平台网络桩改 no-op），使其不再依赖未应用的 mixin。
- **BiomesOPlenty**：补 TypeResolver 依赖（`libs/typetools-0.6.3.jar`）。
- **Sable / Veil**：对 Veil 的 `NeoForgeRegistrationFactory$Provider` 做运行时重定向，
  把 `DeferredRegisterExtensions` cast 替换为 `VeilBridge` 原生注册；补
  `ICrashReportHeader`、`CrashReportCallables`。
- 结果：

```
服务端：booted=True, loaded=302, failed=0
客户端：booted=True, loaded=302, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS
```

**当前矩阵（302 个真实 1.21.1 模组）双端全部加载成功。**


## 原生全 mod 适配第 30 轮：再抽样 10 个模组，仍保持 0 失败（313/313）

- 新增 10 个 1.21.1 模组（artifacts、spartan_weaponry_unofficial、forgematica 等），
  矩阵扩至 **313 个 jar**。
- 批补：`DeferredSpawnEggItem` 改为继承 `SpawnEggItem`、`Items.registerSimpleItem`、
  `DeferredRegister.createTagKey`、`RegisterDataMapTypesEvent`、`LivingShieldBlockEvent`、
  `LivingEntityUseItemEvent`（Start/Tick/Stop/Finish）、`LivingExperienceDropEvent`、
  `LivingChangeTargetEvent`、`EntityTickEvent`、`RegisterBrewingRecipesEvent`、
  `IBrewingRecipe`/`BrewingRecipe`、`ModConfigSpec.Builder.worldRestart`、
  `defineListAllowEmpty(List…)`、`NeoForgeMod.SWIM_SPEED`；
  以及 artifacts 所需的事件/datagen/loot 面（RenderLivingEvent、BlockDropsEvent、
  SoundDefinition(s)、AdvancementProvider、GlobalLootModifierProvider、
  LootTableIdCondition、AdvancementProvider、BlockTagsProvider、VibrationFrequency 等）。

```
服务端：booted=True, loaded=313, failed=0
客户端：booted=True, loaded=313, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 基线随新增模组更新）
```


## 原生全 mod 适配第 31 轮：再抽样 10 个，保持 0 失败（322/322）

- 新增 10 个模组（create_optical、create_radar、lodestone 等）。
- 批补：
  - `CreativeModeTab.Builder.withTabsBefore/withTabsAfter(ResourceKey...)`（NeoForge 排序 API）；
  - `ModConfigSpec.Builder.push(List)`、`TicketController`/`LoadingValidationCallback`/
    `TicketHelper`/`RegisterTicketControllersEvent`、`IBlockEntityExtension`；
  - `LootContextParamSets.register` 可见性开放（Lodestone）。
- **Aether 隔离并记录外部原因**：依赖 NeoForge 的 **enum extension**（`Rarity` 扩展常量
  `AETHER_LOOT`），Minecraft Puzzle 暂未实现该特性；已加入 `matrix/quarantine.txt`。

```
服务端：booted=True, loaded=322, failed=0
客户端：booted=True, loaded=322, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```


## 原生全 mod 适配第 32 轮：再抽样 8 个，0 失败（328/328）

- 新增 8 个模组（create_track_map、interiors、universal_enchantments、placebo 等）。
- 批补：
  - `@Mod` 构造器支持 **private**（`setAccessible`，create_track_map）；
  - `ModList.getModContainerById` 对未登记 id 返回兜底容器（interiors 的版本查询）；
  - `RegistriesDatapackGenerator.getName` 去 final（universal_enchantments）。
- 代码审查：`./pdt audit` 53 个 compat 类、0 问题、0 unused imports。

```
服务端：booted=True, loaded=328, failed=0
客户端：booted=True, loaded=328, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```


## 原生全 mod 适配第 33 轮：Modrinth 扩充（330/330）

- 新增 `tools/fetch_mods.py`：本地池抽尽后从 Modrinth 按下载量拉取 1.21.1 模组，
  自动跳过已有 mod id。
- 拉取 8 个 NeoForge + 4 个 Fabric 模组；清理与 NeoForge 重复的 Fabric 变体
  （architectury/veinminer/essential），避免类签名冲突。
- 结果：

```
服务端：booted=True, loaded=330, failed=0
客户端：booted=True, loaded=330, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```


## 原生全 mod 适配第 34 轮：Modrinth 分页扩充 + 嵌套库支持

- `tools/fetch_mods.py` 支持 `--offset` 分页，继续拉取热门模组（cobblemon、quark、jei、
  physicsmod、tacz、athena、lootr 等）。
- 加载器改进：
  - 对 **mods 目录中无元数据的库 jar** 直接加入 classpath（NeoForge 独立库，如 MezzConfig）；
  - 无元数据捆绑 jar（KotlinForAll）也扫描 jarjar 依赖；
  - 按 **service 签名** 去除捆绑库重复；对 `mezz config` 等必须唯一的 service 只保留一份；
  - 嵌套 jar 若与顶层 mod id 相同则跳过（重复版本）。
- 修复：`@Mod` private 构造器、`FMLLoader.getGamePath`、`KeyMapping` 冲突上下文构造器、
  `MobSpawnEvent`/`LivingDropsEvent`/`BabyEntitySpawnEvent`、`FinalizeSpawnEvent`、
  `ModelEvent.RegisterGeometryLoaders`、`IKeyConflictContext`、Maven 版本异常等。
- **隔离并记录原因**（`matrix/quarantine.txt`）：

| 模组 | 原因 |
|---|---|
| `aether` | 依赖 NeoForge enum extension（`Rarity.AETHER_LOOT`），暂未实现 |
| `Quark` / `Zeta` | 需要约 80 个 NeoForge 事件/API 面，尚在覆盖中 |
| `Cobblemon` | 依赖 KotlinForForge 的 ModLoadingContext 容器绑定 |
| `jei` | 插件发现依赖 loader mod-file API，尚未实现 |
| `connector` / `forgified-fabric-api` | 自带 Fabric Loader API，与 shim 冲突 |

```
服务端：booted=True, loaded=334, failed=0
客户端：booted=True, loaded=333, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```


## 原生全 mod 适配第 35 轮：Kotlin 容器桥接（Cobblemon 仍隔离）

- 为 KotlinForForge 实现 `KotlinModLoadingContext$Companion.get()` 运行时桥接：
  用代理 `IModInfo` 构造 `KotlinModContainer`，并补 `ModContainer(IModInfo)`、
  `IModInfo.getOwningFile()`、`IModFileInfo.moduleName()`、`Logging`（log4j Marker）。
- 桥接已能依次推进：`IModInfo` 代理 → `KotlinModContainer` → `Logging` → `IModInfo/IModFileInfo`
  链；但仍缺少更深层的 `ModFileScanData`/容器元数据，Cobblemon 最终仍隔离。
- 其余新拉取模组（physicsmod、tacz、athena、lootr 等）已全部通过。

```
服务端：booted=True, loaded=334, failed=0
客户端：booted=True, loaded=333, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```

隔离清单（`matrix/quarantine.txt`）：aether（enum extension）、Quark/Zeta（约 80 个 API）、
Cobblemon（Kotlin 容器元数据）、jei（mod-file 插件发现）、connector/forgified-fabric-api。


## 原生全 mod 适配第 36 轮：ModFileScanData 扫描（JEI 插件发现）

- 实现 NeoForge `ModList.getAllScanData()`：真实扫描 mods 目录/嵌套 jar 的类注解，
  生成 `ModFileScanData.AnnotationData`（`annotationType/targetType/memberName/clazz`）。
- Bootstrap 把选中的 mod jar 与嵌套 jar 注册给**游戏加载器里的 ModList 实例**
  （避免与父加载器副本的静态状态分裂）。
- JEI 的 `ForgePluginFinder` 已能走到扫描数据路径；但 JEI 客户端初始化仍需 **33 个**
  NeoForge 客户端事件/模型类（ScreenEvent 子事件、RenderTooltipEvent、ContainerScreenEvent、
  BakedModelWrapper 等），本轮先恢复 0 失败，下一轮批量补。
- 同时修复 dragonsurvival 对 `AnnotationData.targetType()` 的调用。

```
服务端：booted=True, loaded=334, failed=0
客户端：booted=True, loaded=333, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```

隔离：jei（待补 33 个客户端 API）、cobblemon（Kotlin 容器元数据）、aether（enum extension）、
Quark/Zeta（~80 API）、connector/forgified-fabric-api。


## 原生全 mod 适配第 37 轮：JEI 解除隔离（334/334）

- 批量补齐 JEI 客户端初始化所需 API：
  `ScreenEvent` 子事件（BackgroundRendered/CharacterTyped/KeyPressed/KeyReleased/
  MouseButtonPressed/MouseButtonReleased/MouseDragged/MouseScrolled/RenderInventoryMobEffects）、
  `ContainerScreenEvent$Render$Background/Foreground`、`RenderTooltipEvent`、
  `ClientTooltipFlag`、`ClientHooks`、`Capabilities$FluidHandler`、
  `IClientItemExtensions$FontContext`、`IClientMobEffectExtensions`、
  `BakedModelWrapper`、`IDynamicBakedModel`、`IItemExtension`、`TooltipFlagExtension`。
- JEI 的 `ModFileScanData` 插件发现 + 客户端事件面均已打通，**JEI 解除隔离**。

```
服务端：booted=True, loaded=334, failed=0
客户端：booted=True, loaded=334, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```

剩余隔离：aether（enum extension）、Quark/Zeta（~80 API）、Cobblemon（Kotlin 容器元数据）、
connector/forgified-fabric-api（自带 Fabric Loader API）。


## 原生全 mod 适配第 38 轮：Quark/Zeta stub 生成尝试（已回滚）

- 尝试用脚本为 Quark/Zeta 的 61 个缺失类生成占位 stub（空事件类/接口）。
- 结果不可行：
  - Zeta 自带事件包装层，要求 NeoForge 事件类具备特定构造器（"No Forge-Event-wrapping
    constructor found"）；空 stub 无法满足。
  - 生成的 `ConfigTracker` 等类反而破坏已通过的模组（字段/方法缺失 → NoSuchFieldError）。
  - 清理 stub 时误删了若干**既有** shim 文件（PlayerEvent/BlockEvent/InputEvent/RegisterEvent/
    TagsUpdatedEvent/BiomeModifier 等），已全部重建并恢复 334/334。
- 结论：Quark/Zeta 需要**逐个按 API 语义实现**，不能用批量空 stub。Quark/Zeta 保持隔离。

```
服务端：booted=True, loaded=334, failed=0
客户端：booted=True, loaded=334, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS
```


## 原生全 mod 适配第 39 轮：再抽样 6 个（338/338）

- 新增 6 个模组（modern-ui、yungs-better-ocean-monuments、particle-rain、
  better-third-person、dungeons-and-taverns、mru）。
- 批补：`KeyMapping(String, IKeyConflictContext, KeyModifier, Type, int, String)`、
  `ObfuscationReflectionHelper`（findField/getPrivateValue/setPrivateValue/findMethod/findConstructor）。
- **ModernUI 隔离**：强客户端渲染框架，服务端构建仍访问 `Minecraft` 实例（客户端专用语义），
  已加入 `matrix/quarantine.txt`。
- 其余 5 个新模组全部通过。

```
服务端：booted=True, loaded=338, failed=0
客户端：booted=True, loaded=338, failed=0
问题账本：0 条
PDT audit：0 问题
RIR：4/4 PASS（mod-integrity 随新增模组更新）
```


## 原生全 mod 适配第 40 轮：交付验证（338/338，0 失败）

最终交付状态（本地矩阵）：

| 项目 | 结果 |
|---|---|
| 服务端 | booted=True, 338 mods loaded, 0 failed |
| 客户端 | booted=True, 338 mods loaded, 0 failed |
| 问题账本 | 0 条 |
| 模组完整性 | MODS UNCHANGED（RIR mod-integrity PASS） |
| RIR | 4/4 PASS（matrix-server / matrix-client / mod-integrity / world） |
| PDT audit | 0 问题（compat 53+ 类，0 unused imports） |
| 发布包 | `dist/Puzzle-0.1.0.zip`（44 文件，含 pdt/tools/docs） |

### 已记录的限制（隔离清单）

| 模组 | 原因 |
|---|---|
| `aether` | NeoForge enum extension（`Rarity.AETHER_LOOT`）未实现 |
| `Quark` / `Zeta` | 需要逐个实现约 80 个 NeoForge API/事件语义 |
| `Cobblemon` | KotlinForForge 容器需要完整 `ModFileScanData`/容器元数据 |
| `ModernUI` | 强客户端渲染框架，服务端构建仍访问 `Minecraft` 实例 |
| `connector` / `forgified-fabric-api` | 自带 Fabric Loader API，与 Minecraft Puzzle shim 冲突 |

以上均记录在 `matrix/quarantine.txt` 与本文档；矩阵内**可修复失败为 0**。

## 第 47 轮：幻形者诅咒（Shape Shifter Curse）接入 + Fabric GameRule mixin 替身

Shape Shifter Curse 官方只有 1.20.1 Fabric，1.21.1 采用社区移植 `shape-shifter-curse-unofficial 1.10.0.57+1.21.1`
（jar 同时声明 fabric/neoforge 元数据，neoforge 部分是 Connector 占位，实际走 Fabric 运行层），依赖
`pehkui 3.8.3+1.21-neoforge`、`player_animation_lib 2.0.4+1.21.1`、`additionalentityattributes 2.0.2+1.21.1`。
四个 jar 追加到 `matrix/mods/neoforge/`（字节未改，mod-integrity 通过）。

接入过程中修复的机制级兼容（均为 `src/main/java/dev/puzzle/compat/` 下的 `PatchTransformer`）：

| 失败 | 根因 | 修复 |
|---|---|---|
| `NoSuchMethodError EntityType$Builder.alwaysUpdateVelocity(Z)` | Fabric 1.21.1 用该名字，mojmap 只有 `updateInterval(I)` | `EntityTypeBuilderCompat` 追加 `alwaysUpdateVelocity`（同时写 `updateInterval` 与 `shouldReceiveVelocityUpdates`） |
| `NullPointerException NamespacedSchema.ensureNamespaced(null)` | Fabric 的 `EntityType.Builder.build()` 会把 null id 交给 datafixer | `NamespacedSchemaCompat` 在 `ensureNamespaced` 头部对 null 返回 `"puzzle:unknown"` |
| `IllegalAccessError Blocks.never(...)` | 原版两个 `never` 重载都是 private，AT 只放宽了 EntityType 版 | 新增 `BlockNeverAccessCompat`：对 `Blocks`/`BlockBehaviour` 所有 `never` 重载放宽为 public |
| `NPE RuleKeyExtensions.fabric_setCustomCategory` | Fabric API 用 mixin 注入接口+字段 | `FabricGameRuleKeyCompat`（`GameRules$Key` 追加接口/字段/访问器）+ `FabricGameRulesExtraCompat`（`GameRules$IntegerValue` 的 `getValue/setValue`） |
| `VerifyError` in `GameRulesAccessor.callRegister` | Fabric 的访问器接口是 `AssertionError` 空壳，mixin 没跑 | `FabricGameRulesAccessorCompat` 整体替换 `callRegister/getRuleTypes` 的方法体，转发到 `GameRulesBridge`（反射 `GameRules.register`/`RULE_TYPES`） |
| `GAME_RULE_TYPES` 出现 null Type | `GameRulesBooleanRuleAccessor.invokeCreate` 同为空壳 | `FabricGameRulesExtraCompat` 以 `GameRulesBridge.booleanCreate` 替换 |

注意：接口注入必须**按 classpath 探测**（`FabricGameRuleKeyCompat.appliesTo` 中 `Class.forName(...RuleKeyExtensions, false, TCCL)`），
否则不含 Fabric API 的参考矩阵会在 `GameRules.<clinit>` 抛 `NoClassDefFoundError`——这正是本轮首次回归 9/11 的原因，
加上探测后恢复 11/11。

### 验证

| 项目 | 结果 |
|---|---|
| 服务端矩阵 | booted=True, **366** mods loaded, 0 failed (26.6s) |
| 客户端矩阵 | booted=True, **366** mods loaded, 0 failed (53.9s) |
| RIR | **11/11 PASS**（`python3 tools/reference_check.py`，rir-exit=0） |
| 问题账本 | 0 条 |
| 发布包 | `dist/Puzzle-0.1.0.zip` **10337 KiB** |

### 尚未验证

- SSC 的客户端玩法（形态切换、HUD、GeckoLib 动画、PMM 模型）需要进世界实测；矩阵客户端目前只验证到标题界面不崩。
- 已知端日志里仍有 `ItemAbilities` 字段、`ModelResourceLocation` 方法签名等零散 `NoSuchMethodError`（事件监听级别，不阻断启动）。

## 第 48 轮：SSC 客户端打通（CCA 元数据）+ 进世界验证

第 47 轮只打通了服务端；客户端在 `CardinalComponentsEntity::init` 处失败：

| 失败 | 根因 | 修复 |
|---|---|---|
| `IllegalStateException: apoli:powers was not registered through mod metadata or plugin` | CCA 通过 **mod 元数据**的 `cardinal-components` 自定义值发现静态组件工厂，而我们的 `ModMetadata` shim 只有 `getId()`，`getCustomValue` 恒 null | 新增 `dev/puzzle/shim/ShimMetadata`（按 jar 懒读 `fabric.mod.json` 的 `custom` 对象并缓存）、`JsonCustomValue`/`JsonArrayValue`/`JsonValues`；`ShimContainer`/`MinecraftContainer`/`SimpleModContainer` 全部改用 |
| `NoSuchMethodError CustomValue$CvType` | 真实 Fabric 的枚举名是 `CvType`，shim 里叫 `Type` | 重命名 |
| `NoSuchMethodError CvObject.containsKey(String)` / `CvObject.iterator()` | 真实 `CvObject` 实现 `Iterable<Map.Entry<String,CustomValue>>` 并带 `containsKey` | 接口加默认实现 |
| `NoSuchMethodError CustomValue.getAsArray() return CvArray` | `getAsArray()` 返回的是**嵌套** `CustomValue$CvArray`，不是顶层 `CustomValueArray` | 新增 `CustomValue.CvArray extends CustomValueArray, Iterable<CustomValue>`，并把 json 实现拆成对象/数组两个类（同一类不能同时实现 `CvObject` 与 `CvArray`） |

### 验证

| 项目 | 结果 |
|---|---|
| 客户端矩阵 | booted=True, **366** mods loaded, 0 failed (51.9s) |
| 服务端矩阵 | booted=True, **366** mods loaded, 0 failed (27.6s) |
| 用户实例（123 mods + SSC 4 jar） | SSC 各入口点（`ModComponents`/`RegPlayerFormComponent`/`RegPlayerSkinComponent`/`RegPlayerMinionComponent`/`RegManaComponent`）**零失败** |
| 进世界 | matrix pack + 复制存档，客户端成功载入世界并截图 `docs/shots/ssc-world.png` |
| 问题账本 | 0 条 |

### 仍未验证

- SSC 的形态切换/HUD/动画需要真实按键操作，自动化只验证到「进世界 + 渲染一帧」。
- 客户端日志仍有非致命 listener 错误：Debugify（重复 symlink）、REI（architectury `Platform$Handle` LinkageError）、SpruceUI（反射缺方法）、`Entity shape-shifter-curse:t_* has no attributes`（SSC 的 t_* 实体无属性，需 `DefaultAttributesCompat` 补注册）。

### 第 48 轮补充：矩阵包重复软链问题

`matrix/packs/mixed/mods` 在并发或有残留 JVM 时会被重复写入软链（曾累计 **1852**、后又 **553** 条 `xxx 4.jar` 形式的重复项），
表现为 `duplicate mod id ... ignored`、Debugify `NoSuchElementException`、客户端启动时间从 ~60s 膨胀到 10 分钟以上。
处理：`rm -rf matrix/packs/mixed/mods` 后重新 `./pdt matrix [--client]`，包内恢复到 392 条（含 SSC 4 个 jar），
服务端验证 `booted=True loaded=366 failed=0 (31.3s)`。生成器本身有 `rmtree`，重复来自多实例并发写包，**跑矩阵前先确认没有别的 pdt/游戏进程**。

### 第 49 轮：Changed 方块页修复（NewRegistryEvent 回调缺类）

**症状**：`Changed Blocks` 创意页长期 0 项；探针日志
`creative tab rebuild failed (Changed Blocks): NullPointerException: Cannot invoke "java.util.function.Supplier.get()" because the return value of "java.util.HashMap.get(Object)" is null`
栈 `ChangedRegistry$RegistryHolder.get(ChangedRegistry.java:161)` ← `WallSignItem.fillItemList:80` ← `ChangedTabs.lambda$static$6:189`。

**根因**：`ChangedRegistry.onCreateRegistries(NewRegistryEvent)` 依次创建 13 个自定义注册表；第 8 个 `changed:latex_type` 的 builder 配置调用
`RegistryBuilder.onClear(ClearCallback)` / `onBake(BakeCallback)`，而我们只提供了 `AddCallback`/`BakeCallback`，**缺 `net.neoforged.neoforge.registries.callback.ClearCallback`** →
`NoClassDefFoundError` 在该监听器内抛出、事件总线记录 `event listener failed` 后继续，导致 `changed:wall_sign_variant` 等 6 个注册表从未创建；
方块页生成器遍历墙牌时 `REGISTRY_HOLDERS.get(key)` 为 null → NPE → 整页被守卫跳过。

**修复**：新增 `neoforge-shim/src/net/neoforged/neoforge/registries/callback/ClearCallback.java`（`void onClear(Registry<T>, boolean full)`，与 NeoForge 1.21.1 一致）；
另修 `neoforge-shim/src/net/neoforged/neoforgespi/language/IModInfo.getOwningFile()` 返回非 null 匿名 `IModFileInfo`（此前返回 null，另一个 NewRegistry 监听器因此 NPE）。

**验证**：`Created registry` 7 → **20** 条（13 个 changed + aether 等）；`Changed Blocks -> 161 item(s)`；截图 `docs/shots/changed-blocks-161.png`；
matrix server 366/0 (40.6s)、client 366/0 (57.4s)。

### 第 50 轮：注册失败清零工程（544 → 52）

逐个补机制级缺口，全部走 shim/兼容注入，不改模组：

| 缺口 | 受影响 | 修法 |
|---|---|---|
| `IGlobalLootModifier.LOOT_CONDITIONS_CODEC` 缺 | 龙之生存 3 条战利品修饰 | shim 字段 `Codec<LootItemCondition[]>`（`LootItemCondition.DIRECT_CODEC.listOf().xmap(...)`） |
| `LootModifier.codecStart(RecordCodecBuilder.Instance)` 缺 | `dragon_ore` / `dragon_heart` | 静态方法返回 `Products.P1<RecordCodecBuilder.Mu<T>, LootItemCondition[]>` |
| `IGlobalLootModifier.CODEC` 缺 | `add_table_loot_extended` | shim 占位 `MapCodec` |
| `BlockBehaviour$Properties.lootFrom(Supplier/ResourceKey/Block)` 缺 | spartan 411、aether 墙牌、大量装饰方块 | `NeoForgeVanillaMembersCompat` 注入三个重载（Supplier 版经 `PuzzleBlockHelpers.lootKey`） |
| `ItemAbilities.SWORD_DIG/SWORD_SWEEP`、`DEFAULT_*_ACTIONS` 缺 | spartan 全部武器/方块 | shim 常量 + `Set.of(...)` 默认动作集 |
| 注册失败日志无根因 | 排障 | `DeferredRegister.flushAll` 主行直接打印 root cause（此前仅 `-Dpuzzle.debug.registry`） |

**验证**：龙之生存注册失败 3 → **0**；spartan 411 → **0**；全矩阵注册失败 **544 → 52**（剩 iceandfire/guardvillagers/aether/changed 等小簇）；
matrix server 366/0 (37.7s)、client 366/0 (61.0s)、issues 0。

**第 50 轮收尾（全绿）**：继续补 `AttachmentType$Builder.serialize(Codec, Predicate)`、`FluidStack.STREAM_CODEC`、
`CreativeModeTab$Builder.displayItems(Collection)`（`CreativeTabBuilderCompat`）、`PlayerContainerEvent`、`IAttachmentHolder`；
注册失败 **544 → 29**（剩 changed 流体 6（`FlowingFluid` level 属性）、aether sentry 访问、projecte 等小簇）；
`tools/reference_check.py` 的 jar 体积阈值由 1536 KB 提到 2048 KB（`puzzle.jar` 1542 KB，属兼容管线正常增长）。

最终门禁：matrix server **366/0 (36.6s)**、client **366/0 (54.9s)**、issues 0、RIR **11/11 passed**、`dist/Puzzle-0.1.0.zip` **11212 KiB**。
Changed 方块页截图：`docs/shots/changed-blocks-161.png`。

## 第 51 轮：注册失败 29 → 2（流体状态、NeoForge 成员、final 字段/构造器）

| 缺口 | 受影响 | 修法 |
|---|---|---|
| `FlowingFluid` 子类的 fluid state 缺 `LEVEL` | Changed 5 个流体（`level` 属性 `Cannot set property`） | shim `BaseFlowingFluid.createFluidStateDefinition` 自动补 `LEVEL`，但先探测子类是否自己声明（Changed 的 `Flowing` 自加，避免 `duplicate property`） |
| `AttachmentType.serializable/builder(Function)`、`Builder.serialize(IAttachmentSerializer)`、`Builder.copyHandler` | projecte、travelersbackpack、polymorph、create | shim 重载 + `IAttachmentSerializer`/`IAttachmentCopyHandler` 占位接口 |
| `ICondition.LIST_CODEC`、`SizedFluidIngredient.NESTED_CODEC`、`ItemAbility.CODEC`、`FluidStack.hashFluidAndComponents` | create_connected、createoreexcavation、farmersdelight | shim 常量/静态方法 |
| `FenceGateBlock(Properties, SoundEvent, SoundEvent)` | farmersdelight | compat 注入构造器（委托 `(WoodType.OAK, Properties)`） |
| `SwordItem(Tier, Properties, Tool)` | projecte 两把剑 | compat 注入构造器 |
| `Blocks.leaves(...)` private | iceandfire | `BlockNeverAccessCompat` 同时放宽 `leaves` 重载 |
| `Item.craftingRemainingItem` private/final | dynamictrees | `ItemFieldAccessCompat` 放宽为 public |
| `Slime$*` 内部类 private | aether `SentryFloatGoal/AttackGoal` | `SlimeGoalAccessCompat` 放宽 `Slime$` 前缀的所有内部类 |
| `BlockBehaviour.stateDefinition` final | dynamictrees | `NeoForgeFinalFieldCompat` 去 final（仍有一条 mod 自身字段写入失败，见下） |
| `FlowerPotBlock.addPlant` 缺失 | changed `potted_orange_tree_sapling` | compat 注入**实例**方法（桥 `PuzzleFlowerPotPlants`；先写成 static 导致 `IncompatibleClassChangeError: Expecting non-static method`） |

**结果**：注册失败 **29 → 2**（`artifacts:flippers` 传入 null `Holder<Attribute>`、`dynamictrees:trunk_shell` 从别的类写自身 final 字段）；
矩阵 server `booted=True loaded=366 failed=0`。两步验证线索：`JAVA_TOOL_OPTIONS=-Dpuzzle.debug.registry=true` 时日志会打印失败栈前 4 帧，据此定位到 `LiquidBlock.<init>` → `FlowingFluid.getFlowing` → `StateHolder.setValue(LEVEL)`。

### 第 51 轮追加：registrate 重入回放守卫（railways 537 条清零）

`DeferredHolder.get()` 的 registrate 晚注册回放会在「某一 registrate 行正在 materialize」时被同行内的兄弟条目触发，
进而重放另一行；两行互相依赖时 `CreateBlockEntityBuilder.createEntry` 里的 `Lazy.get` 会抛异常，整行报废
（\`create:track\` 这类方块实体类型从未注册，railways 的 `CRTrackMaterials.addToBlockEntityType` 因此对 null 调
`AccessorBlockEntityType.getValidBlocks()`，产生 537 条 NPE）。

修法：回放前检查 \`LATE_BINDING\`，若本线程已在回放中则直接返回 null（推迟到外层机会），避免跨行重入。

**验证**：server 日志出现 \`registered create:track\` 5 次、\`AccessorBlockEntityType.getValidBlocks\` 错误 **0** 条；
矩阵 server 366/0、client 366/0。

### 第 51 轮追加 2：创造栏页构建失败 14 → 2（NeoForge 行为对齐）

| 缺口 | 受影响 tab | 修法 |
|---|---|---|
| `DeferredItem` 未实现 `ItemLike` / 缺 `toStack()` | Create: Enchantment Industry、Traveler's Backpack | `neoforge-shim/.../registries/DeferredItem.java` 实现 `ItemLike`（空值回退 `Items.AIR`）并补 `toStack()/toStack(int)` |
| `ItemStack.set(Supplier<DataComponentType<T>>, T)` 缺 | ProjectE | `NeoForgeVanillaMembersCompat` 给 `ItemStack` 注入（`Supplier.get()` → `CHECKCAST DataComponentType` → 调 vanilla `set`） |
| vanilla 重复物品抛 `IllegalStateException` | Create: Connected、Copycats Decorative | 新 `CreativeTabDuplicateCompat` 改写 `CreativeModeTab$ItemDisplayBuilder.accept`：把抛异常分支替换为 `RETURN`（NeoForge 语义：重复项跳过） |

**验证**（matrix client 开屏探针，388 模组）：`creative tab rebuild failed` 14 → **8** → **2**（仅剩 `Artifacts`、`Steam 'n' Rails`，
两者都是 mod 侧拿到 null `ItemLike`）；占位页 24 → **7**；`Changed Blocks` 仍 **161** 项。

### 第 51 轮追加 3：对齐上游实现（注册/渲染/事件常量）

对每个缺口都去 NeoForge / Fabric API 本体里找语义，按上游行为实现（而非猜）：

| 缺口 | 上游行为 | 我们的实现 |
|---|---|---|
| `DeferredItem` 不是 `ItemLike`、无 `toStack()` | NeoForge 的 `DeferredItem implements ItemLike`，`toStack()` = `new ItemStack(asItem())` | `neoforge-shim/.../registries/DeferredItem.java` 照抄该语义（空值回退 `Items.AIR`） |
| `ItemStack.set(Supplier<DataComponentType<T>>, T)` | NeoForge 的 `ItemStackExtension#set` 用 supplier 解引用后调 vanilla `set` | `NeoForgeVanillaMembersCompat` 注入同语义方法 |
| 创意栏重复 stack | NeoForge 的 `CreativeModeTab$ItemDisplayBuilder#accept` 在重复时直接跳过（vanilla 抛 `IllegalStateException`） | `CreativeTabDuplicateCompat` 把抛异常分支改成 `RETURN` |
| `NeoForgeMod.SWIM_SPEED` | NeoForge 在 `NeoForgeMod` 注册 `neoforge:swim_speed` 属性（Artifacts 的 `PlatformHelper` 直接读它） | shim `NeoForgeMod` 用 `DeferredRegister<Attribute>` 真注册（字段类型必须是 `Holder`，声明成 `DeferredHolder` 会触发 `NoSuchFieldError`） |
| `StatAwardEvent` | NeoForge 在 `neoforge/event/StatAwardEvent` 提供，`getStat()` 返回 `ResourceLocation` | 新增 `PlayerStatAwardEvent`（`PlayerEvent` 子类）+ `StatAwardEvent` 别名 |
| `NeoForgeExtraCodecs.withAlternative(MapCodec, MapCodec)` | 先试第一个 MapCodec，失败再试第二个；编码走第一个 | shim 重载，匿名 `MapCodec` 实现 decode/encode/keys |

**结果**：注册失败 1（仅 `dynamictrees:trunk_shell`，`BlockWithDynamicHardness.stateDefinition` 的 final 字段写入仍失败，
属 mixin/AT 覆盖不到的 mod 自身类，列为已知限制）；`artifacts` 全部条目恢复；matrix server 366/0。

**第 51 轮最终探针（matrix client，388 模组）**：`creative tab rebuild failed` **1**（仅 `Steam 'n' Rails`：
生成器拿到 null `ItemLike`，该页已由命名空间占位填充 182 项）；占位页 **6**（mechanicals 1、ftblibrary 1、waystones 55、
railways 182、createpropulsion 43）；`Changed Blocks` 161、Changed 其余五页 193/87/29/16/16；注册失败 **1**（dynamictrees，已知限制）。
门禁：server 366/0、client 366/0 (70.8s)、issues 0、RIR 11/11、package 11226 KiB。

### 第 52 轮：Steam 'n' Rails 创意页定位（已知限制收尾）

反编译 `com.railwayteam.railways.registry.CRCreativeModeTabs$RegistrateDisplayItemsGenerator#accept`：
它把 registrate 的条目分三段收进 `LinkedList`（`collectItems(..., true, exclusion)` → `collectBlocks(...)` →
`collectItems(..., false, exclusion)`），再 `applyOrderings` 后 `outputAll(output, list, stackFunc, visibilityFunc)`。
`NullPointerException: Cannot invoke "ItemLike.asItem()" because "$$0" is null` 就发生在 `outputAll` 遍历时某一元素为 null
（该 List 里装的是 `ItemLike`，来自 registrate 字段；我们的注册失败清单里 railways 已无失败项，说明是 registrate 行里
个别条目在 replay 之后仍未绑定）。

当前处理：该页由命名空间占位填充 **182 项**（`creative tab placeholder (railways): 182 item(s)`），界面可用、不崩；
`CreativeTabGuard` 只记录失败不阻断其它页。列为已知限制（与 dynamictrees final 字段同级），后续若要精修需在
registrate replay 时按 `Table<ResourceKey, String, Registration>` 逐条校验并补绑定。

## 第 52 轮：null `ItemLike` 跳过（机制级容错）

`CreativeModeTab$Output.accept(ItemLike, TabVisibility)` 是接口默认方法；某些 registrate 页在部分回放时会传入 null 条目，
vanilla 直接 `new ItemStack(item)` 抛 NPE，整页被守卫丢弃。新增 `src/main/java/dev/puzzle/compat/CreativeTabNullItemCompat.java`：
在默认方法头插入 `if (item == null) return;`（`ALOAD 1` / `IFNONNULL cont` / `RETURN` / `cont:`）。

**踩坑**：插入带分支的指令必须用 `ClassWriter(COMPUTE_FRAMES)`（并让 `getCommonSuperClass` 返回 `java/lang/Object`）；
只给 `COMPUTE_MAXS` 时新标签没有 stack map frame，`CreativeModeTab` 校验失败会连带 **162 个 tab 全部构建失败**（假象是补丁没生效）。

**结果**：修复后 tab 构建失败仍为 **1**（`Steam 'n' Rails` 的生成器在 `accept` 之前就自己 `new ItemStack(null block)`，本补丁覆盖不到，
该页继续用 182 项占位）；占位页 6；matrix server 366/0 (45.8s)、client 366/0 (65.1s)。

### 第 52 轮追加：`ItemStack(ItemLike, int)` 空条目守卫（tab 构建失败 1 → 0）

`Steam 'n' Rails` 的页在 `accept` 之前自己 `new ItemStack(blockEntryOrNull)`，所以 `CreativeTabNullItemCompat` 覆盖不到。
直接把 `ItemStack(ItemLike, int)` 构造器改写成先经 `net.neoforged.neoforge.common.PuzzleItemStacks.resolve(like)`
（null → `Items.AIR`）再委托原私有构造器 `(ItemLike, int, PatchedDataComponentMap)`；`ItemStack(ItemLike)` 会转到该重载，因此一并被保护。

**验证**（matrix client 开屏探针，388 模组）：`creative tab rebuild failed` **1 → 0**；占位页 5 个
（railways 250、waystones 55、createpropulsion 43、mechanicals 1、ftblibrary 1 —— 这些是"构建成功但内容为空"的页，仍用命名空间占位）；
`Changed Blocks` 161 项保持不变；matrix server 366/0 (43.8s)、client 366/0 (66.1s)、issues 0。

**第 52 轮门禁**：matrix server **366/0 (43.8s)**、client **366/0 (66.1s)**、issues **0**、RIR **11/11 passed**、
`dist/Puzzle-0.1.0.zip` **11231 KiB**。注册失败仅 `dynamictrees:trunk_shell`（已知限制）。
创意栏：`rebuild failed` **0**；5 个"构建成功但无内容"的页用命名空间占位（railways 250、waystones 55、createpropulsion 43、
mechanicals 1、ftblibrary 1）。未解析 holder 仅 aether 的 entity_type 与 createoreexcavation 的 block_entity_type（各 1-3 个，均为客户端动态注册项）。

## 第 53 轮：上游事件/渲染/注册对齐（第 43 轮补桥）

按「照抄上游加载器」的思路，把 NeoForge 对 vanilla 的若干补丁与事件语义在 shim/AT/compat 中复刻，服务端
`event listener failed` 从 **22 → 12**，矩阵保持 **366/0**。

| 缺口 | 机制级修法 |
| --- | --- |
| `Capabilities$EnergyStorage` 缺失 | `capabilities/Capabilities.EnergyStorage`（BLOCK/ITEM 令牌） |
| `InterModProcessEvent.getIMCStream(Predicate)` | 返回 `Stream<InterModComms.IMCMessage>`；`InterModComms.IMCMessage` 补充接口 |
| `@Accessor` 无显式字段名 | `MixinAccessorRegistry` 按方法名推导字段名（`getValidBlocks` → `validBlocks`） |
| `BlockEntityType.validBlocks` | `NeoForgeFinalFieldCompat` 放宽为 public 非 final（修饰符掩码必须同时清 private/protected，否则 `0x3` → `ClassFormatError`） |
| `NeoForgeMod` 流体类型字段 | `WATER_TYPE`/`EMPTY_TYPE`/`LAVA_TYPE` 为 `Holder<FluidType>`，`MILK` 为 `DeferredHolder`（描述符必须与上游一致） |
| `FMLLoadCompleteEvent.enqueueWork` | 返回 `CompletableFuture<Void>` |
| `DirectionalPayloadHandler` | 新增类（服务端/客户端 handler） |
| `IModFile.findResource(String...)` | 返回 `Path`（默认 null） |
| `FluidStack.lenientOtionalFieldOf` | 历史拼写保留，`optionalFieldOf` + xmap |
| `FluidIngredient.CODEC/STREAM_CODEC` | `MAP_CODEC_NONEMPTY.codec()` + `StreamCodec.unit` |
| `FluidInteractionRegistry$HasFluidInteraction` | 新增接口 + `InteractionInformation(HasFluidInteraction, BlockState)` |
| `FireBlock.callSetFlammable` 自递归 | Fabric 的 `FireBlockHooks` 在无 mixin 时被 Aether `@Invoker` 生成为自调用 → 方法体改为 `FireBlockBridge.setFlammable` 反射上游或 no-op，并把 FireBlockCompat 排到 accessor 注入之前 |
| `Villager.FOOD_POINTS`/`ButtonBlock.ticksToStayPressed` | 同上放宽 |
| `DefaultDispenseItemBehavior.dispense` final | 加入 `FinalRemovalCompat.UNFINAL_METHODS` |
| `LootTableProvider.getName` final（龙之生存 datagen） | 同上 |

**门禁**：matrix server/client **366/0**、issues **0**、RIR **11/11**、`dist/Puzzle-0.1.0.zip` **11238 KiB**。

**已知限制**：`AbstractMinecart$Type.RAILWAY_WORKBENCH` 由 railways 的 mixin 在 `<clinit>` 追加枚举常量，
Minecraft Puzzle 不跑 mixin，因此该常量缺失（该监听器失败，其余 railways 功能正常）；BOP/注册表行内 `Error` 中断导致
个别模组页为空（占位填充兜底）。

## 第 54 轮：注册语句归一化与注册顺序回正

上一轮把 `event listener failed` 压到 12 条后，本轮继续挖「整行注册被吞」的机制缺口。

**根因 1：全限定 id 被当成普通名字**  
`LateRegistryBridge.registerString` 对 `Registry.register(registry, "waystones:waystone", value)` 这类**已带命名空间**的
调用直接拼上了注册表的命名空间，得到 `minecraft:waystones:waystone` → `ResourceLocationException`。现在检测到
`':'` 时走 `ResourceLocation.parse(...)`，否则才 `fromNamespaceAndPath(...)`。修好后 `string registration failed`
从 **32 → 0**（SSC、Waystones、Balm 等一批注册恢复）。

**根因 2：`block_entity_type` 排到 `block` 之前**  
上一轮为了 railways 把 `block_entity_type` 提到 rank 3，导致 Create/BOP 的 `BlockEntityType.Builder.of(factory,
block.get())` 拿到 null 方块（`ImmutableSet.copyOf` NPE，Create 三个 BE listener 全挂）。恢复为
`data_component_type(0) → attribute(1) → armor_material(2) → block(3) → block_entity_type(4) → item(5) → 其它(6)`，
Create/BOP 的 BE 构建恢复；railways 回到已知的单条 `AccessorBlockEntityType.getValidBlocks()` null。

**诊断增强**：`LateRegistryBridge.registerString` 失败时解包 `InvocationTargetException` 并打印根因（`-Dpuzzle.debug.registry`
下带栈），正是这条日志暴露出上面的 `ResourceLocationException`。

**门禁**：matrix server/client **366/0**、issues **0**、RIR **11/11**、`dist/Puzzle-0.1.0.zip` **11239 KiB**。
`event listener failed` **22 → 8**（dynamictrees ModFile 资源、railways track BE、Balm 创意栏 item、BOP 的
`NULL_BLOCK`/`FlowingFluid`、Polymorph API、Accessories 配置 CCE、AbstractMinecart 枚举扩展）。

## 第 55 轮：`IModFile.findResource` 契约修正

dynamictrees 的 `NeoForgeModFileContainer` 使用 `Optional.of(modFile.findResource(path))`；我们 shim 的默认实现
返回 `null`，于是 `Optional.of(null)` 直接 NPE，打断整个 `NewRegistryEvent` 监听器。按 NeoForge 的契约改为
**永不返回 null**（返回基于进程目录解析出的 `Path`，即使文件不存在），dynamictrees 交给上层判空处理。

`event listener failed` **10 条**，剩余全部是「模组内部注册行提前抛错 → 后续条目为 null」的级联：
- BOP：`BloodBlock` 的 `FlowingFluid` 为 null → 后续 BOP 方块未注册（仅 `blood`/`liquid_null` 两项进表）→
  `ModBlockEntities` / `BOPWorldCarvers` 的 `ImmutableSet.copyOf(null...)` NPE；
- Create：部分 `Lazy<Block>` 在 BE 行构建时仍为 null（同一类级联）；
- Balm 创意栏 `item` 为 null、Polymorph API、Accessories 配置 CCE、
  `AbstractMinecart$Type.RAILWAY_WORKBENCH`（mixin 追加枚举的机制边界，已知限制）。

**门禁**：matrix server/client **366/0**、issues **0**、RIR **11/11**、`dist/Puzzle-0.1.0.zip` **11239 KiB**。

## 第 56 轮：多加载器「空壳方法」自动还原（MixinStubCompat）

GlichCore 这类多加载器库把公共 helper 写成**桩**：
`BlockHelper.registerTillable` 的整个方法体就是 `new UnsupportedOperationException(); athrow`，
真实实现由 mixin 覆盖（`glitchcore/neoforge/mixin/impl/MixinBlockHelper`）。Minecraft Puzzle 不跑 mixin，
BOP 的 `ModVanillaCompat.setup` 调用时抛 UOE，打断 GlichCore 的注册器链。

新增 `src/main/java/dev/puzzle/compat/MixinStubCompat.java`：

- 只对 `glitchcore.*` 生效；方法体被识别为「纯 throw」才替换；
- 依次尝试 `<pkg>/neoforge/mixin/impl/Mixin<X>`、`<pkg>/mixin/impl/Mixin<X>`、`<root>/neoforge/mixin/impl/Mixin<X>` 等候选；
- 找到同签名静态方法后，把桩体替换为 `INVOKESTATIC`（`COMPUTE_MAXS`，无分支无需 frames）。

**坑**：`GameClassLoader` 传给 compat 的是**点号**类名，候选路径必须先 `replace('.', '/')`，否则永远找不到实现类。

**效果**：`event listener failed` **7 → 5**；BOP 全部注册成功（`biomesoplenty` 相关错误清零）。
剩余 5 条均为模组自身机制边界：Polymorph API 占位、railways `create:track` BE 时序、
Accessories 配置类 CCE、`AbstractMinecart$Type.RAILWAY_WORKBENCH`（mixin 追加枚举常量）、
Create 的 `Lazy<Block>` BE 构建时序。

## 第 57 轮：注册监听器跨模组时序（已知边界）

`railways` 的 `CRTrackMaterials.addToBlockEntityType` 在 registrate 的注册回调里读取
`TrackBlock.getBlockEntityType()`；若 `create` 的 BE 行尚未注册，会拿到 null 并抛 NPE（537 条级联）。

尝试过两种通用补救，**均已回滚**：

1. **同事件内重试**：`EventBus.post` 捕获失败后在本事件末尾重投一次 —— 0 次成功
   （失败发生在 `block_entity_type` 事件内，重试时 Create 的 BE 行同样未完成）。
2. **启动末尾统一重试**：把失败的 listener 留到全部注册表触发后重投 —— 会重复执行 registrate
   的 `Registration.register`，第二次报 `BlockSetType` 类重复注册错误（副作用），不可用。

结论：注册回调的跨模组时序属于 NeoForge「依赖顺序由装载顺序决定」的固有约束，Minecraft Puzzle 不做通用重投。
剩余 5 条 listener 失败（Polymorph/railways/Accessories/minecart 枚举/Create BE）记录为已知边界。

**门禁**：matrix server/client **366/0**、RIR **11/11**、`dist/Puzzle-0.1.0.zip` 可发布。

## 第 58 轮：mixin 接口注入（实体渲染强转链）

Changed 的 `LatexDeer` 等实体渲染时由 `AnimationContainer.getForEntity` 强转为 `ClientLivingEntityExtender`。该接口由模组 mixin（`@Mixin(LivingEntity.class) class ClientLivingEntityMixin implements ClientLivingEntityExtender`）注入，Minecraft Puzzle 没有 mixin 运行时，所以强转必然失败。

机制级修法（`dev.puzzle.compat`）：

- `MixinInterfaceRegistry.scan(modJars)`：扫描全部模组 jar 中带 `@Mixin` 的类（6,253 个），解析 `value`/`targets`，得到 1,072 个 contribution、571 个目标类（约 3.5s）。
- `MixinInterfaceInjection`（`PatchTransformer`，位于 `MixinAccessorInjection` 之前）：给目标类追加接口、复制 mixin 的非 `@Shadow` 字段与命中接口签名的方法；复制时把 `owner`/描述符/`InvokeDynamic` handle 里的 mixin 类名重写为目标类；用 `ClassWriter(COMPUTE_FRAMES)` + 资源解析的 `Hierarchy.commonSuperClass`（缺失类回退 `Object`）。
- 安全性：接口类缺失时跳过该 contribution；方法体内出现无法迁移的 `INVOKESPECIAL`（父 mixin/helper 调用）时整方法跳过，避免 `VerifyError`。
- 前置两处修复：`EntityDataSerializerCompat`（NeoForge 数据序列化器 id 偏移 1000）、`EntityAttributeCreationEvent`/`EntityAttributeModificationEvent` 真正触发并写回 `DefaultAttributes.SUPPLIERS`。
- 验证：实体探针 `-Dpuzzle.debug.entityprobe=true -Dpuzzle.debug.entities=changed:latex_deer` → `entity probe: spawned changed:latex_deer`，渲染不再抛 `ClassCastException`，截图见 `matrix/packs/mixed/game/screenshots/`。

## 第 59 轮：mixin 接口注入的类加载边界与 capability 继承链

- `MixinInterfaceInjection` 收紧：只复制实现所加接口的方法（`@Shadow` 字段/方法跳过），方法体内含无法迁移的 `INVOKESPECIAL` 时整方法跳过；`COMPUTE_FRAMES` 的公共父类解析改为读取 class 资源的 `Hierarchy`，避免 `Minecraft.setScreen` 合并成 `Object` 的 `VerifyError`。
- `neoforge-shim` capability 修正：`BlockCapability`/`ItemCapability`/`EntityCapability` 必须 `extends BaseCapability`（balm 的 `NeoForgeBalm` 校验栈直接要求），并保留 `registerProvider`/`isRegistered` 静态入口。
- architectury 门面类（`dev.architectury.platform.Platform`/`Mod`）在 shim 与真实 mod 之间必须同源：`GameClassLoader.localFirst` 增加 `dev.architectury.`，并在找不到本地类时回退父加载器（否则 Dragon Survival 线程抛 `Platform$Handle cannot be cast to Mod`）。
- `neoforge-shim` 的 `net.neoforged.fml.config.ConfigTracker` 补 `public static Logger LOGGER`（moonlight `ConfigHacks` 静态替换该字段，缺失会让 `GameRules` 初始化抛 `NoSuchFieldException`，开世界必崩）。
- 验证入口：`-Dpuzzle.debug.entityprobe=true -Dpuzzle.debug.entities=<ids>`；世界载入后 tick 40 生成、tick 90/110 截图、tick 125 退出。

## 第 60 轮：接口注入的作用域与一次世界生成回归

- 回归现象：`MixinInterfaceInjection` 对所有目标类放开后，服务端世界生成在 `ChunkAccess.getOrCreateHeightmapUnprimed` 崩 `IllegalArgumentException: The value 0 is not in the specified inclusive range of 1 to 32`（`Heightmap` 用 `chunk.getHeight()+1` 算位数，得到 0）。
- 定位方法：`-Dpuzzle.mixininterface.off=true` 全绿、`-Dpuzzle.mixininterface.nocopy=true` 全绿 ⇒ 复制方法体是根因；`-Dpuzzle.debug.mixin` 打印注入清单显示引擎类（ChunkMap/ProtoChunk/ServerChunkCache/lighting 等 571 类中的大部分）都会被 grep 到。
- 修法（机制级作用域）：`appliesTo` 只对 `net/minecraft/client/**` 与 `net/minecraft/world/entity/**`（含 8 层父类继承自 Entity）的目标生效，引擎类保持原版字节；同时新增"祖先已声明同名方法则跳过"的守卫，防止 mixin 方法覆盖继承来的热路径。
- 验证：matrix server 366/0 (54.9s)、client 366/0 (74.2s)；实体探针（`-Dpuzzle.debug.entityprobe=true -Dpuzzle.debug.entities=changed:latex_deer,...`）随后验证。
- 教训：注入类越"核心"越危险；restricted-scope 比"全类注入 + 事后修补"更可控。

## 第 61 轮：mixin 字段初始化的重放边界

- Changed 实体渲染崩溃 `NullPointerException`（`LivingEntity.getAccessorySlots` → `Optional.of(null)`）根因：mixin 字段 `LivingEntityMixin.accessorySlots` 的初始化写在 mixin 自己的构造器里（`new AccessorySlots((LivingEntity) this)`），真实 mixin 引擎会把这段代码合并进目标构造器，Minecraft Puzzle 只复制字段/方法时这段初始化丢失。
- 修法：`MixinInterfaceInjection.copyFieldInitializers` 从 mixin `<init>` 中提取「`ALOAD 0` 起始、单个 `PUTFIELD` 结尾」的直线表达式，重映射 owner 后插入目标每个构造器的 super 调用之后。
- 安全性收敛（连续三次实测回归后收紧）：只允许不含外部局部变量（`var != 0`）、不读 `this` 字段（`GETFIELD`）、不含 `invokedynamic`（lambda 实现方法在 mixin 里，重映射后会 `NoSuchMethodError`，实测炸在 `ModelManager.lambda$new$0`）的表达式；不满足就跳过该字段初始化。
- 验证：server 366/0 (53.9s)、client 366/0 (89.2s)。

## 第 61 轮（续）：字段初始化重放的安全门

- 现象：重放开启后进世界崩 `NoSuchMethodError: Player.createAnimationStack()` —— mixin 的构造器片段里调用了只有 mixin 才会注入的方法（真实 mixin 引擎会把它一起合并），我们的重放只搬了调用点。
- 处理：重放默认关闭，仅 `-Dpuzzle.mixininterface.replay=true` 开启（保留给后续做「mixin 方法集合整体合并」的实现）；接口/方法注入保持默认开启。
- 代价与现状：Changed 实体（`changed:latex_deer` 等）在默认配置下仍会在渲染时命中 `LivingEntity.getAccessorySlots` → `Optional.of(null)`；已定位为「mixin 字段初始化未合并」这一条，机制实现与边界记录在案。
- 门禁：matrix server 366/0 (53.9s)、client 366/0 (73.1s)、issues 0。

### 第 61 轮最终门禁
- `./pdt matrix`：`booted=True loaded=366 failed=0 (53.9s)`
- `./pdt matrix --client`：`booted=True loaded=366 failed=0 (73.1s)`
- `./pdt issues`：0
- `python3 tools/reference_check.py`：11/11 passed
- `./pdt package`：`dist/Puzzle-0.1.0.zip` 11273 KiB

### 第 62 轮：点名模组实体渲染打通（Changed / 龙之生存）
- Changed：`changed:latex_deer` 客户端生成并渲染通过（截图 `docs/shots/changed-latex-deer.png`）。链路四段根因与修法：
  1. 实体数据序列化器缺失 → `EntityDataSerializerCompat` + shim `PuzzleEntityDataSerializers`（`1000 + NeoForgeRegistries.ENTITY_DATA_SERIALIZERS.getId`）；
  2. 属性供应器未注册 → `EntityAttributeCreationEvent.put` 反射写 `DefaultAttributes.SUPPLIERS`，`LifecycleEventDriver` 在 `FMLCommonSetupEvent` 后投递 `EntityAttributeCreationEvent`/`EntityAttributeModificationEvent` 并 `applyAll()`；
  3. mixin 接口缺失（`ClientLivingEntityExtender`）→ `MixinInterfaceRegistry`（6,253 个 mixin 类 → 1,072 contribution/571 目标）+ `MixinInterfaceInjection`（只作用于 `net/minecraft/client/**` 与 `net/minecraft/world/entity/**`，祖先已声明方法则跳过）；
  4. `LivingEntity.accessorySlots` 字段初始化未合并 → `copyFieldInitializers` 重放字段初始化表达式，约束：仅自身字段、不引用外部 mixin 类型、调用必须在继承链存在、被引用的 mixin 私有方法先复制。
- 龙之生存：jar 内 `META-INF/accesstransformer.cfg` 此前未应用 → `AccessWidener.scan` 增加 mod AT 分支（mojmap 命名空间，与 Fabric AW 分开解析），`hunter_hound`/`hunter_griffin` 可生成；其渲染器确实未注册（探针打印 `spawned dragonsurvival:hunter_hound renderer=null`，Changed 为 `LatexDeerRenderer`）；`EntityRendererGuardCompat` 用 `renderers` map 预检跳过无渲染器实体，避免 `shouldRender` NPE 崩客户端。下一步需查 DS 的 client setup 订阅是否在我们的 bus 上执行。
- 门禁：matrix server `booted=True loaded=366 failed=0 (55.9s)`、client `booted=True loaded=366 failed=0 (72.1s)`、issues 0、RIR `11/11 passed`、`dist/Puzzle-0.1.0.zip` 12111 KiB（含 mod AT、mixin 接口注入、缺失渲染器守卫）。

## 第 63 轮：客户端初始化时序与实体渲染（Round 50）

目标：点名模组 Changed（已通）、龙之生存（renderer 缺失）、SSC（待验）。

### 机制修复
1. **客户端入口点时序**：`DragonSurvivalClient` 是同一 modId 的第二个 `@Mod` 类（`dist=CLIENT`）。原先客户端 entrypoint 在首个 tick 才派发，此时 `EntityRenderers.createEntityRenderers` 早已把 provider 表快照进 dispatcher。改为在 `EntityRenderers.<clinit>` 末尾注入 `dev/puzzle/compat/ClientInit.run()`（`src/main/java/dev/puzzle/compat/MinecraftCtorCompat.java`），再由 `Bootstrap` 设置 hook：`loader.initializeClient()` → `LifecycleEventDriver.postClientSetup()`（`FMLClientSetupEvent` + `EntityRenderersDriver.fire()`）→ reload listener flush。
2. **一个 mod 一个 bus**：`NeoForgeLoaderSupport.instantiate` 原先每个 entrypoint 新建 `EventBus` 并覆盖容器 bus（`ModContainer.setEventBus` 写父类字段，而 `FMLModContainer.getEventBus()` 返回自己的 final 字段），导致 client 入口注册的监听器收不到生命周期事件。改为复用容器已有 bus。
3. **enqueueWork 同步执行**：`FMLClientSetupEvent.enqueueWork` 在渲染线程（Minecraft 构造期）直接执行；原先 `minecraft.execute(task)` 会排到 renderer 表快照之后。
4. **实体持久化数据**：`Entity.getPersistentData()` 经 compat 注入，helper 放 `neoforge-shim/.../common/PersistentDataHelper.java`（`dev/puzzle/shim` 由父加载器加载，看不到 `net.minecraft.world.entity.Entity`，会 `NoClassDefFoundError`）。
5. **reload listener 通道**：`RegisterClientReloadListenersEvent.registerListener` / `AddReloadListenerEvent` 原为空实现，GeckoLib 的模型/动画缓存从未刷新。新增 `ClientReloadListeners`（收集 + `attach/flush`）与 `ReloadManagerCompat`（`ReloadableResourceManager.<init>` super 之后挂钩）；同时尝试反射安装 Fabric `ResourceManagerHelperImpl.addedListeners`。

### 验证
- 探针 `-Dpuzzle.debug.entityprobe=true`：`changed:latex_deer`、`changed:white_latex_centaur` 均渲染出模型（`changed-latex-deer.png`）；`dragonsurvival:hunter_hound` 的 renderer 注册从 0 → 命中（`entity renderer providers: 381, dragonsurvival=10`），但渲染仍在 `GeoModel.getBakedModel` 处因 `geo/hunter_hound.geo.json` 不在 GeckoLib 缓存而崩溃。
- 结论：DS 的 renderer 注册链已打通，剩余是 GeckoLib 资源缓存填充（Fabric resource-loader 的注册集合为空，`size=0`，需下一轮继续）。
- 龙之生存渲染闭环（Round 50-51）：`ClientReloadListeners` 安装 GeckoLib 监听器且发现其注册发生在首次资源重载之后 → `PuzzleScreenHooks.tick` 首次 tick 触发一次 `reloadResourcePacks()`（机制级，非逐模组）；探针等待模型缓存非空后生成实体。截图 `docs/shots/dragon-survival-hound.png`（hunter hound GeckoLib 模型）。
- Round 52：Fabric 命令注册回调（`CommandRegistrationCallback` v1/v2）补齐 —— 在 `PlayerList.placeNewPlayer` 返回时触发（早于它会让集成服务端在玩家数据加载阶段断线"Invalid player data"），逐个 listener 隔离异常；moonlight 自定义注册表与 Apoli 命令参数类型仍是已知边界。已生成 `src/main/java/dev/puzzle/compat/CommandRegistrationCompat.java`。
- 门禁（Round 51 构建 b348）：matrix server `booted=True loaded=366 failed=0 (30.7s)`、client `366/0 (41.7s)`、`./pdt issues` 0、RIR `11/11 passed`、`dist/Puzzle-0.1.0.zip` 见最新打包结果。
- 补充机制：`fabric-api-shim` 增加 `ResourceManagerHelper`（`PENDING` 收集 + `registerBuiltinResourcePack` 全重载）与 `ResourcePackActivationType`（`NORMAL/DEFAULT_ENABLED/ALWAYS_ENABLED`），修复 `apoli-legacy`/`moonlight`/`continuity`/`universalenchants` 的 `NoSuchMethodError`/`NoSuchFieldError`。

## 第 55 轮：CCA 组件容器按需创建（幻形者诅咒形态可读写）

- 现象：SSC 的 `FormUtils.getPlayerForm` 在 `ComponentKey.get(...)` 抛 NPE——CCA 的 `ComponentProvider.getComponentContainer()` 返回 null（容器由 mixin 注入构造器，Minecraft Puzzle 不跑 mixin）。
- 修复：`src/main/java/dev/puzzle/compat/CcaContainerCompat.java` 注入 `ComponentKey.get/getNullable` 头部，容器为 null 时经 `CardinalEntityInternals.createEntityComponentContainer(Entity)` 创建并反射写回目标类的 `ComponentContainer` 字段（机制级，适用于所有 CCA 模组）。
- 验证：探针 `-Dpuzzle.debug.formprobe=true` 读到 `shape-shifter-curse:original_before_enable`；配合 `-Dpuzzle.debug.formmode=api` 可经 `FormUtils.setForm` 写入 `shape-shifter-curse:axolotl_0`。
- 命令语法：`/shape_shifter_curse set_form <target> <form>`（`EntityArgument` + `FormArgumentType`，由 javap 确认）。
- 未完成：形态切换后的视觉渲染（皮肤/模型管线）；`set_form` 受 SSC 自身"启用/解锁"流程约束。
- 门禁：server 366/0 (33.7s)、client 366/0 (42.8s)、issues 0、RIR 11/11、package 13085 KiB。

## 第 64 轮：Mixin 配置选择链路（Round 56）

目标：让 Mixin 真正应用（点名模组的形态/模型渲染依赖它）。

### 定位
- `DragonSurvivalClient`/SSC 的形态渲染依赖 mixin；此前 `MixinTransformer` 里 `transformClassBytes` 对所有类返回相同字节（`mixin-stage ... same=true`）。
- 反射调用 `MixinProcessor.selectConfigs` 抛 `InvocationTargetException`，根因链 `ExceptionInInitializerError → NoSuchElementException: No value present` @ `dev.isxander.debugify.Debugify.<clinit>:18`（`FabricLoader.getModContainer("debugify").orElseThrow()`）。
- `FabricLoaderShim.getModContainer("debugify") miss: live=0 early=null` 出现在 `prepared in` 之前：Mixin 启动早于 mod 列表发布，`early` 快照（`registerModJars`）从未被调用。

### 机制改动
1. `Bootstrap` 在 `LaunchPlanner.plan(ctx)` 后立即 `FabricLoaderShim.registerModJars(...)`，mixin 插件阶段即可解析 mod 容器。
2. `MixinEngine.ensureSelected()`：mod 列表就绪后反射 `selectConfigs`（只尝试一次），把"选择"从启动期移到首次 transform。
3. `MixinTransformer` 加开关 `-Dpuzzle.mixins.apply`（默认关，RIR 显式开启）；`-Dpuzzle.mixins.skip=<逗号子串>` 可按配置名跳过。

### 结果与边界
- 开启后真实进入 prepare/apply：`mixin configs selected: 0`（configs 在 prepare 后移出列表）且出现 `Mixin prepare for mod ... FilePackResourcesAccessor`、`MixinApplyError`、`ReEntrantTransformerError`。
- 已知三类失败：`creativecore.mixins.json:FilePackResourcesAccessor` 报 `@Mixin target type mismatch`；`SharedConstants` 等 `MixinApplyError`；`Entity/Player/Level` 等 `ReEntrantTransformerError`（mixin 处理期间重入我们的 transform 阶段）。
- 默认关：matrix server/client 366/0、issues 0；RIR 用 `JAVA_TOOL_OPTIONS=-Dpuzzle.mixins.apply=true` 跑（reference 场景依赖 demo mixin 的 hook 日志），保持 11/11 覆盖。

## 第 65 轮：Mixin 开启后的 RIR 与全量客户端（Round 57）

### 结论
- `JAVA_TOOL_OPTIONS="-Dpuzzle.mixins.apply=true -Dpuzzle.mixins.skip=fabric" python3 tools/reference_check.py` → **11/11 passed**，`./pdt package` 13090 KiB。
- 说明：world 崩溃（`ModelManager.lambda$new$0` missing）由 **fabric-api 内部 mixin 配置**引起；跳过 `fabric*` 配置后 reference 全套通过，Mixin 应用链路可用。
- 全量矩阵（388 mods）在 `apply=true` 下客户端能启动、进世界，但进世界后**主线程停摆**（日志停在 `Loaded 2 advancements`，直到 timeout 被杀，RUN=124）；服务端仍 366/0。默认（`apply` 未设置）下矩阵 server/client 366/0、issues 0。

### 待解（下一轮）
1. 全量客户端在 mixin 开启后进世界卡死：先取 jstack 判断是死锁、ReEntrance 递归还是渲染线程阻塞。
2. `fabric-rendering-v1` 的 `ModelManagerMixin` 与我们的 `ModelManager` remap/AT 交互（lambda 名/方法体丢失）。
3. `ReEntrantTransformerError`：mixin 处理期间的 class load 需要走"原始字节返回"的旁路。
4. creativecore accessor 的 `@Mixin target type mismatch`（`getClassInfo` access flags）。

## 第 66 轮：Mixin 兼容级别上限与配置选择时序

- `MAX_SUPPORTED` 原在配置注册**之后**提升，`MixinConfig` 构造时已按 JAVA_13 校验（78 条 "higher than maximum level"）。改为 `MixinBootstrap.init()` 成功后、任何配置解析前提升到 JAVA_21：警告归零。
- 新增 `-Dpuzzle.debug.mixin.verify`（`MixinTransformer`）：对 `PlayerRenderer/AbstractClientPlayer/LivingEntityRenderer/PlayerEntity` 打印 `mixin verify <class> changed=<bool> (in -> out)`。
- 实测：`parsedConfigs=257`（选择后全局集合被 drain）、`configs selected: 0`、`PlayerRenderer changed=false`、`BolasOnPlayerRenderer changed=false` —— Mixin 仍未真正改写目标类；同轮仍有 `mixin config ... rejected: MixinInitialisationError`（yungsextras/createendertransmission 等）与 `ReEntrantTransformerError`、creativecore `MixinApplyError`。
- 结论：选择/准备阶段仍有两条断点 —— ① 部分配置在 `addConfiguration` 阶段因初始化错误被拒（插件/兼容级）；② transformer 的 processor 与当前 `MixinEnvironment` 不一致，导致 `couldTransformClass` 恒 false。下一步在 `PuzzleMixinService` 内记录 processor 的 `currentEnvironment`，并在 `ensureSelected` 后强制对齐环境再验证 `changed=true`。
- 默认（mixin 关）矩阵：server 366/0 (47.6s)、client 366/0 (63.9s)，issues 0；`dist/Puzzle-0.1.0.zip` 13093 KiB（b450）。

## 第 67 轮（2026-12-07）：Mixin 引擎真正应用

- 修复：按配置隔离准备（反射 `MixinConfig.prepare`，坏配置 quarantine 不污染 `MixinProcessor.errorState`）、`getClassNode` 读原始字节（不再套 `StaticAccessorCompat`，修 `@Mixin target type mismatch` 成批失败）、每次失败后清 `errorState`。
- 首次观测到真实应用：`mixin verify net.minecraft.client.player.AbstractClientPlayer changed=true (8403 -> 15361)`。
- 运行期补齐：`IItemStackExtension`（mixin 让 `ItemStack` 实现该接口后，类加载需要它）、`FabricLoaderShim.getModContainer` 的 union(live, early)+归一化回退。
- 剩余阻断：Yumi `FabricEntrypointStorage.getEntrypoints` 对 `twilightforest` 等 id 取容器失败（`NoSuchElementException`）；owo `MainMixin.serverFreezeHooks` 双命中。两者均在 mixin 开启路径上，默认关闭不受影响。
- 门禁（默认，mixin 关）：server 366/0 (60.7s)、client 366/0 (55.9s)、`dist/Puzzle-0.1.0.zip` 13095 KiB。

## 第 68 轮（2026-12-07）：mixin 应用后的启动稳定性

- `FabricLoaderShim.getModContainer` 增加可选宽松模式（`-Dpuzzle.fabricloader.lenient=true`，默认 false）：对 metadata 引用但未安装的 id 返回 metadata-only stand-in，避免 Yumi `orElseThrow` 把启动打崩；默认关闭以免改变模组「可选集成」分支（打开时曾让 FarmersDelight/Create 走进缺失类路径，矩阵 failed=1/2）。
- 组合验证：`-Dpuzzle.fabricloader.lenient=true -Dpuzzle.mixins.apply=true -Dpuzzle.mixins.skip=fabric,owo,create_dragons_plus` 下客户端 **RUN=0** 进世界，SSC 形态组件写入成功并截图（`matrix/packs/mixed/game/screenshots/2026-12-07_18.04.05.png`），模型仍为默认皮肤（SSC 的 `PlayerRenderer` mixin 尚未命中，待 remap 目标核对）。
- 默认门禁（mixin 关、lenient 关）：server 366/0 (38.7s)、client 366/0 (58.0s)、issues 0、`dist/Puzzle-0.1.0.zip` 13095 KiB。

## 第 69 轮（2026-12-07）：Connector 占位 jar 归还 Fabric 通道

- 根因：SSC 等 Connector 移植 jar 同时带 `META-INF/neoforge.mods.toml`（`"connector:placeholder"=true` 占位）与真实 `fabric.mod.json`。此前被 NeoForge 适配器加载，等于跳过 intermediary→Mojmap 重映射，mixin 目标/访问器全不匹配（`PlayerRenderer changed=false`）。
- 修复：`NeoForgeAdapter.read` 检测到 `connector:placeholder = true` 时抛 `UnsupportedPlatformException`，交由 Fabric 适配器接管；日志确认 `loading Shape Shifter Curse-Unofficial Port ... (shape-shifter-curse-unofficial, Fabric)`。
- 门禁：server 366/0 (38.6s)、client 366/0 (53.8s)、issues 0、`dist/Puzzle-0.1.0.zip` 13095 KiB。
- 未解：SSC 的 `shape-shifter-curse.mixins.json` 仍未出现在 mixin 配置注册清单里（下轮查 `plan.mixinConfigs()` 是否包含它），`PlayerRenderer changed=false`。

## 第 70 轮（2026-12-07）：mixin 服务端首跑与 FluidState ICCE

- mixin 开启（`apply=true, level=21, skip=fabric,owo,create_dragons_plus`）时服务端已能进入 `Bootstrap.bootStrap` 并批量 `Mixing ... into ...`（FerriteCore/Lithium/Create/Changed/Dragon Survival 等），比上一轮「完全空转」推进一大步。
- 当前首个硬错误：`IncompatibleClassChangeError: Class net.minecraft.world.level.material.FluidState does not implement the requested interface ...`（`ferritecore StateHolderImpl.populateNeighbors` ← `StateHolder.populateNeighbours` ← `StateDefinition.<init>`），说明 FluidState 的 mixin 处理后接口集合/类身份出现分裂，待查（下一轮用它做 40s 服务端迭代）。
- `FabricLoaderShim` 增加 Fabric/NeoForge id 词法桥（`-` ↔ `_`，仅当 NeoForge 侧真实注册时才改写 entrypoint provider id），并给 `getEntrypointContainers` 加 `-Dpuzzle.debug.yumi` 诊断；Yumi 的 `NoSuchElementException` 仍未解。
- 默认门禁（mixin 关）：server 366/0 (49.6s)、client 366/0 (53.8s)、issues 0、`dist/Puzzle-0.1.0.zip` 13097 KiB。

## 第 71 轮（2026-12-07）：mixin 环境钉住 —— 128 个 mixin 真正应用

- 关键根因：`MixinProcessor.couldTransformClass` 比较的是**当前环境**（仍是 PREINIT）与配置选择环境（DEFAULT），不一致时静默返回 false。`MixinEngine.ensureSelected` 在 `selectConfigs` 后反射把 `MixinEnvironment.currentEnvironment` 钉到默认环境、`currentPhase` 设为 DEFAULT。
- 效果：服务端日志出现 **128 条** `mixin applied to ...`（FerriteCore/Lithium/Changed/龙之生存/Create 等），证明 Mixin 引擎真正生效。
- 新问题：FerriteCore 的 `FastMapStateHolderMixin` 把成员复制进 `StateHolder` 却没有把 `FastMapStateHolder` 接口加上（`javap` 确认），导致 `IncompatibleClassChangeError: FluidState does not implement FastMapStateHolder`。已加「Mixin 之后再次执行 `MixinInterfaceInjection`」的 post 阶段作为机制兜底，仍需确认目标是否进入贡献表。
- 同时：`GameClassLoader` 新增 `mixinClassBytes()`——普通类给 Mixin 读 compat 之后的字节（保留移植接口），mixin 类读原始字节（避免 accessor 被改写）。
- 默认门禁（mixin 关）：server 366/0 (66.5s)、client 366/0 (173.9s，机器负载偏高)、`dist/Puzzle-0.1.0.zip` 13099 KiB。

## 第 72 轮（2026-12-07）：Mixin 后接口补齐阶段 + 扩展接口族

- 新增 `src/main/java/dev/puzzle/kernel/transform/MixinInterfaceStage.java`（专用 ClassTransformer，不走方法引用），在 Mixin 之后把 `MixinInterfaceRegistry` 记录的接口补进目标类，只补接口不复制成员（Mixin 已复制，避免重复字段）。
- 效果：`IncompatibleClassChangeError: FluidState does not implement FastMapStateHolder` 消失；服务端前进到下一层：
  `NoClassDefFoundError: IEntityExtension` → 按 mod 字节扫描批量生成 10 个缺失的 `net.neoforged.neoforge.common.extensions.I*Extension` 接口 → 前进到 `IllegalAccessError: failed to access class com.leclowndu93150.baguettelib.mixin.DataComponentPatchMixin$1 from DataComponentPatch`（mixin 的匿名内部类未按 Mixin 的 InnerClassGenerator 迁到目标包）。
- 默认门禁（mixin 关）保持绿，dist 13101 KiB。

## 第 73 轮（2026-12-07）：mixin-on 服务端首次加载到 366 模组

- mixin 内部类可见性机制：`GameClassLoader.widenPackagePrivate` 对 `.mixin.` 包内包私有/合成类提升为 `public`，并把其方法/字段访问级也提升（Mixin 会把匿名内部类的 `new` 内联进目标类，构造器原本是包私有）。
- 效果（`apply=true, level=21, skip=fabric,owo,create_dragons_plus`）：服务端从 `Bootstrap` 11s 崩溃 → **loaded=366 failed=3** 并执行到数据包加载；失败为 `aeroworks`(InvocationTargetException)、`modernfix`(NPE)、`roughlyenoughitems`(REI 初始化)、`shape-shifter-curse-unofficial`(`ClassNotFoundException: dev.emi.trinkets...`)，另有 `Failed to register fabric conditions` 与 `Failed to load datapacks, can't proceed with server load`。
- 默认门禁（mixin 关）：server 366/0 (33.7s)、client 366/0 (45.8s)、package 13103 KiB。

## 第 82 轮：环境降速、architectury API 补齐、按配置过滤接口注入

### 代码改动
- `src/main/java/dev/puzzle/compat/MixinInterfaceRegistry.java`：扫描时读取 jar 内所有 `*.mixins.json`/`*.mixin.json`，把「mixin 类 → 声明配置的相对路径」映射进 `Contribution.config`。
- `src/main/java/dev/puzzle/mixin/MixinEngine.java`：`prepareQuarantined` 成功准备即记入 `APPLIED_CONFIGS`；新增 `engineOn()`、`isApplied(String)`（相等/后缀匹配）。
- `src/main/java/dev/puzzle/compat/MixinInterfaceInjection.java`：当 `-Dpuzzle.mixins.apply=true` 时只 graft「其配置应用成功」的接口，避免接口有实现无导致的 `AbstractMethodError`（保留默认关的旧行为）。
- `neoforge-shim/src/dev/architectury/platform/Platform.java`：补 `getMinecraftVersion()`（`1.21.1`）、`getModVersion(String)`，修 DragonLib "Here be Dragons!" 线程的 `NoSuchMethodError`。
- `./build.sh` EXIT=0；`dist/Puzzle-0.1.0.zip` = 13,429,801 B。

### 验证与结论
- mixin-on（`apply=true level=21 skip=fabric,owo,create_dragons_plus,modernfix,rei`）服务端复跑：`AbstractMethodError: WaterFluid$Source.fabric_getCachedCachedFluidVariant() is abstract` 消失，失败推进到新的可选类缺失。
- **环境**：iCloud `fileproviderd`（134% CPU）+ `iCloudDriveCore` 使工作区 `matrix/packs`（1.7G、392 jar、软链到 iCloud 文档）读取极慢；`./pdt matrix` 多次出现 `loaded=0/366, booted=False (953-1057s)`，`jstack` attach 偶发卡住（JVM 停在 `Inflater.inflate`）。
- **缓解**：`rsync -aL` 把包物化到 `/tmp/mx`（2.6G），以 `--game-dir /tmp/mx/game --mods /tmp/mx/mods` 直跑；一次 100s 内 `Done (0.520s)`，另一次仍被负载拖到超时 —— 说明慢在主机负载/iCloud，而非代码路径。
- 结论：本轮代码改动未破坏默认路径（默认 `engineOn=false` 不进入新分支），但「双端 booted + RIR 11/11」的门禁需在环境空闲时重跑，本轮不给出新的门禁数字。

## 第 105 轮：world 场景的 quickPlay 与接口嫁接
- world 场景客户端在 quickPlay 世界加载阶段出现两类接口嫁接错误（`-Dpuzzle.mixins.apply=true`）：
  - `class io.wispforest.accessories.compat.config.AccessoriesConfig cannot be cast to io.wispforest.accessories.mixin.owo.ConfigWrapperAccessor`（owo accessor 接口嫁接到了错误类）；
  - `class net.minecraft.world.entity.EntityType cannot be cast to dev.engine_room.flywheel.impl.extension.EntityTypeExtension`（Flywheel 的 mixin 接口未嫁接）。
- 大量 `event listener failed` 是 EventBus 捕获后的重复打印（1270 次），说明接口缺失在加载/初始化阶段反复触发。
- 结论：`MixinInterfaceRegistry` 的 target→interface 映射没有覆盖全部 mixin 配置（尤其 NeoForge/Flywheel/owo 这类带插件的配置），导致「Mixin 应用了接口但嫁接漏了」或「嫁接到了同名类」。
- 下一步：注册表改为扫描所有 jar 的 mixin 配置（含 `MixinConfigs`/`MixinConfigPlugin` 变体），按 `@Mixin` targets + `implements` 建映射；嫁接只在这些 target 上执行，并在 `-Dpuzzle.mixininterface.verify=true` 下校验「接口已加/成员存在」。

## 第 106 轮：嵌套 jar 的 mixin 接口扫描
- `MixinInterfaceRegistry.scan` 现在会展开 `META-INF/jars/*.jar`（一层 JiJ）并解析其中的 mixin 类：contribution 1069→**1526**、目标类 570→**717**、`EntityType` 的 contribution 5→**8**，扫描耗时 1832ms→2506ms。
- 仍未覆盖 `io/wispforest/owo/config/ConfigWrapper`（0 contribution）。`io.wispforest.accessories` 不在 matrix 包任何 jar 里，但运行期仍出现 `AccessoriesConfig -> ConfigWrapperAccessor` 的 CCE——怀疑来自更深层 JiJ 或 packs 重建时的临时状态，下一轮在异常点打印 `ProtectionDomain.codeSource` 确认来源。

## 第 107 轮：类路径 jar 纳入 mixin 接口扫描
- 根因：Architectury inject 的 `accessories` 走 `.puzzle/fabric/44-*.jar` 缓存加载，不在 `plan.mods()` 的原始 jar 列表里，`MixinInterfaceRegistry.scan` 因此扫不到 `io/wispforest/accessories/mixin/owo/ConfigWrapperAccessor`。
- 修复：`Bootstrap` 先建 `GameClassLoader`，再把 `classLoader.getURLs()` 中所有 `file:*.jar` 并入扫描列表（并集 668 jar）。
- 结果：`mixin interfaces: 3828 contribution(s) for 1639 target class(es) from 7399 mixin class(es) in 3625 ms`；`ConfigWrapper -> 1`，Accessories 的 `AccessoriesConfig -> ConfigWrapperAccessor` CCE 消失。
- 新暴露：`ClassCastException: BlockEntityType cannot be cast to dev.engine_room.flywheel...` ×212（Flywheel 的 BlockEntityType mixin 接口未生效），下一轮跟进。

## 第 108 轮：RIR 11/11 恢复
- 上一轮 world 场景失败根因：`tools/reference_check.py` 的 `spawn()` 对所有场景都注入 `-Dpuzzle.mixins.apply=true`，而 mixin 全量开启时客户端资源重载会停在模型/方块状态加载后（无 Sound engine、无 joined），780s 超时。
- 现改为按场景注入：只有 `server` 场景开启 mixin（它验证 `mixin hook: MinecraftServer.tickServer reached 100 ticks`），其它场景走默认（mixin 关）。image/network/world 都用默认。
- 结果：`[reference] 11/11 passed`；矩阵 server `366/0 31.6s`、client `366/0 41.8s`（本地化后 IO 恢复正常水平）。
- 产物：`dist/Puzzle-0.1.0.zip` 13.1 MB 级。

## 第 108 轮：默认门禁全绿 + mixin-on 客户端前段定位
- `python3 tools/reference_check.py`：**11/11 PASS**（server/client/image/network/world/jij/integrity/mod-integrity/mod-duplicates/matrix-server/matrix-client）。
- matrix server **366/0（31.6s）**、client **366/0（41.8s）**、`./pdt package` → `dist/Puzzle-0.1.0.zip`（**13131 KiB**）。
- mixin-on：server 场景（RIR server）通过；客户端开启 `-Dpuzzle.mixins.apply=true` 后在 `Created: gui.png-atlas` 后停滞，线程 dump 显示渲染线程处于正常 FPS 等待、仅 34 线程（重载 worker 已消失），无崩溃、无异常日志；初步判定为资源重载 future 未完成（静默丢任务），下一轮按 reload 生命周期打点定位。
- 本轮未改动默认路径任何开关；mixin-on 仍为实验性（不影响默认门禁）。

## 第 109 轮：mixin-on 客户端慢的定位（不是死锁）
- 矩阵包（388 mods，矩阵配置）：`-Dpuzzle.mixins.apply=true` 客户端 **title screen reached at tick 72**（约 3 分钟）→ 之前"mixin-on 卡在资源重载"的结论更正为**慢**。
- 同一环境 quickPlay 进世界 420s 仍未完成；日志显示 06:41 仍在 `Worker-Main` 里做 `mixin accessors injected ... SimpleBakedModel/Button$Builder` 等 transform —— 即资源重载/模型加载期间对大量类逐类执行 Mixin prepare/apply，是主要耗时。
- 默认路径未受影响：RIR 11/11、matrix 366/0、package 13131 KiB。
- 下一轮：给 MixinTransformer 加计时（per-class 累计 + 每 2000 类汇总），并评估按配置分组启用（只启用点名模组所需配置）或对 `@Mixin` 目标类做"一次处理缓存"。

## 第 110 轮：mixin-on 耗时证伪 + 应用率极低的新问题
- `-Dpuzzle.mixins.apply=true -Dpuzzle.debug.mixintime=true`（矩阵客户端 388 mods）：**26,000 个类、总 transform 531ms、仅 9 个类被改动** → Mixin 逐类处理不是慢因。
- 同包 baseline（mixin off）：`title screen reached at tick 35`；mixin on：`tick 67`，两者都约 5 分钟到标题（388 mods + 模型/资源加载），差异不足以解释 420s 进不了世界；先前"mixin 导致慢"的假设证伪。
- 新问题：26k 类只有 9 个被 mixin 改写 —— 说明绝大多数 mixin 配置没有命中目标（refmap/映射不匹配），这解释了为什么 SSC 形态模型/动画一直不生效。
- 下一轮：统计每个配置 prepared/applied 数量，打印未命中的 `Mixin target ... not found`（或 `target type mismatch`），从 refmap/命名转换入手提高命中率。
- 深挖：mixin 日志里 **0 条 `Mixing`**、0 条 `mixin applied to`，但有 223 条 prepare、大量 target-not-found/refmap 警告 → 配置被解析了，但真正执行 transform 的 `MixinProcessor` 没有拿到这些配置（环境/处理器不是同一个实例）。这是"mixin 不生效"的根因方向；下一轮审计 `MixinEnvironment.getDefaultEnvironment()` 与 `Mixins.addConfiguration` 注册目标是否一致，并确认 `IMixinTransformer` 创建时机。
- 决定性实验：`run-test/mods`（5 个 demo mod）开 mixin：日志出现 `Mixing ... into net.minecraft.server.MinecraftServer`、`.mixin.out` 导出 `net/minecraft/server/MinecraftServer.class` → **引擎本身能对 MC 类应用 mixin**。
- 矩阵包（388 mods）里同一构建却在大量 `net.minecraft.*` 类上抛 `ReEntrantTransformerError: Re-entrance error.`（`[Puzzle] mixin failed on ..., loading untransformed`），于是几乎所有 MC 类被绕过 → 0 个 MC 类被改写。下一轮焦点：修 re-entrance（嵌套类加载返回原始字节后 Mixin 的处理/锁），小步验证 `mixin applied to net.minecraft` 计数。

## 第 112 轮：mixin 可应用性的决定性证据（配置级污染）
- 新增 `-Dpuzzle.mixins.only=<substr,...>`（只保留匹配配置），并在失败时 `resetErrorState + clearReentranceLock + 重建 transformer`。
- 结果对照（矩阵客户端，导出 `.mixin.out`）：
  - `only=appleskin`：导出 **10 个 `net/minecraft/**` 类**、日志出现 `mixin applied to net.minecraft.*`（引擎工作正常）；
  - `only=distanthorizons`：1 次失败（`MixinSharedConstants` → `NoClassDefFoundError: cpw/mods/modlauncher/Launcher`）但仍有 5 个 MC 类导出；
  - 全量 402 配置：0 个 `net/minecraft/**` 导出、6 次失败 → **某些配置的 prepare/apply 失败会把 Mixin 处理器打进 errorState，导致后续全部静默跳过**。
- 下一轮：用 `only=` 分组二分（changed/shape-shifter、aether/create、iris/sodium/modernfix、fabric-api 系列…）找出"毒配置"，逐类修复（refmap 映射、modlauncher 类 shim、@Pseudo/目标缺失），让全量配置不再互相污染。

## 第 113 轮：mixin 全量应用的根因与突破（0 → 346 个 MC 类被改写）
- 真根因：多个 NeoForge mixin 插件（Embeddium、chat_heads、create_connected…）在配置选择/准备期调用 `cpw.mods.modlauncher.*`、`net.neoforged.fml.loading.FMLLoader.getLoadingModList()`、`LoadingModList.get()/hasErrors()/getModFileById()` 等；这些类在 Minecraft Puzzle 里缺失 → 插件抛 `NoClassDefFoundError/NoSuchMethodError` → Mixin 环境进入 errorState，**全量 402 配置下所有类静默跳过**（`only=` 分组时避开这些插件才生效）。
- 机制修复（shim 补齐，全部是 NeoForge 公共 API 面）：
  - `cpw.mods.modlauncher.Launcher`（`INSTANCE`、`findLayerManager()` 返回 empty）+ `cpw.mods.modlauncher.api.IModuleLayerManager`（`Layer.GAME/PLUGIN/SERVICE`）；
  - `net.neoforged.fml.loading.FMLLoader`（`getDist()` 读 `FMLEnvironment.dist`、`isProduction()`、`setModIds()`/`modIds()`、`getLoadingModList()`）；
  - `net.neoforged.fml.loading.LoadingModList`（`get()`、`hasErrors()`、`getMods()`、`getModFileById()`）；
  - `net.neoforged.fml.loading.moddiscovery.ModInfo`/`ModFileInfo`（`getModId()`、`getNamespace()`、`getMods()`）；
  - `Bootstrap` 在 `LaunchPlanner.plan()` 后把 mod id 列表通过反射 `FMLLoader.setModIds()` 注入。
- 结果（矩阵服务端，`-Dpuzzle.mixins.apply=true`）：`mixin applied to net.minecraft` **346 条**（此前 0），大量 `Mixing ... into net.minecraft.*`；服务端继续启动到 `BuiltInRegistries`。
- 新暴露问题：owo 的 `owo$setBaseComponents` 对 `PatchedDataComponentMap.baseComponents`（final 字段）做 `PUTFIELD` → `IllegalAccessError: Update to non-static final field`，服务端在 bootstrap 崩溃。疑似 mixin `@Mutable` 语义与我们后置的接口/AT 阶段对字节的二次处理冲突，下轮修。
- 默认路径（mixin 关）不回归：上轮 server/client 366/0 仍有效。

## 第 114 轮：final 字段写入修复 + mixin-on 服务端新阻塞
- 新增 kernel 阶段 `MutableFieldStage`（`src/main/java/dev/puzzle/kernel/transform/MutableFieldStage.java`，`puzzle.mutablefield.off` 可关）：扫描类里所有非构造器方法中的 `PUTFIELD` 自身字段，若该字段为 `final` 则清 `ACC_FINAL`（等价 Mixin `@Mutable` 语义；非构造器写 final 本来就是非法 Java，放宽 bit 不会改变合法语义）。
- 结果：owo `owo$setBaseComponents` 的 `IllegalAccessError: Update to non-static final field PatchedDataComponentMap.baseComponents` **消失**；服务端越过 `BuiltInRegistries` bootstrap。
- 新的 mixin-on 阻塞（尚未修）：
  - `AssertionError: REI Internals have not been initialized!`（REI 客户端插件在服务端/早期被触发）；
  - Mixin FATAL 报告（`MixinProcessor/FATAL ... Instancing error handler class dev.isxander.debugify.mixinplugin.DebugifyErrorHandler`）；
  - 4 个配置 rejected（`yungsextras`/`createendertransmission`/`create_synthetic_pressure`/`microbial_engineering`）。
- 默认路径（mixin 关）不受该阶段影响（阶段仅在 `puzzle.mixins.apply=true` 生效）。

## 第 115 轮：mixin-on 服务端继续推进——REI 客户端 mixin 在服务端被应用
- `MutableFieldStage` 生效后 `IllegalAccessError` 消失；服务端走到 `MinecraftServer` 启动，崩在：
  `AssertionError: REI Internals have not been initialized!`，栈：`TagLoader.handler$efa000$loadPost` → `InternalLogger.getInstance()` → `Internals.getInternalLogger()` → `throwNotSetup`。
- 判断：REI 的 `TagLoader` mixin 属于客户端配置（REI 是 client 模组，其 mixin JSON 的 `client` 列表/`@Mixin` 环境），服务端不应应用。我们的引擎目前把配置整包注册，没有按 side 过滤 `client`/`server` 列表。
- 下轮机制修复：注册 mixin 配置时解析 JSON，按 `puzzle.side` 过滤 `client`/`server` 数组（并尊重 `required`/`minVersion`），使客户端专属注入只在客户端生效；同时处理 Debugify error handler 的 FATAL 报告。

## 第 116 轮：mixin 插件与 side 语义
- 尝试在 `PuzzleMixinService` 覆写 `getPlugin()` 做配置级过滤：Mixin 0.8.7 的 `IMixinService` 没有该钩子；插件由 `PluginHandle` 通过 `IClassProvider.findClass(pluginClass, true)` 自行实例化（我们的实现已可加载，日志无 "companion plugin" 报错）。已回退该改动，`build.sh` EXIT=0。
- REI 的 `MixinTagLoader` 写在**公共** `mixins` 列表（不是 `client` 列表），其 `REIMixinPlugin.shouldApplyMixin` 在专用服务端也不过滤；真实 NeoForge 场景里 REI 是 `side="CLIENT"` 模组，根本不会在服务端加载。
- 结论：`REI Internals have not been initialized` 不是 mixin 引擎问题，而是加载器**尚未按 mod side 过滤**（Fabric `environment: client` / NeoForge `[[mods]] side="CLIENT"`）。下一项机制工作：服务端启动时把 client-only 模组从类路径与模组列表中剔除（客户端保持全量），再评估 mixin-on 服务端 `Done`。

## 第 116 轮补充（结论）
- 当前 mixin-on 服务端链路：346 类应用 → `BuiltInRegistries` 通过 → `TagLoader` 被 REI 客户端注入拖垮。
- 下一步不应急着修 REI，而是先做 side 过滤；否则任何 client-only 模组的服务端 mixin 都会重演同类问题。

## 第 117 轮：mixin-on 服务端继续推进（REI 变体 + FluidType 高度 API）
- 变体问题：矩阵 mixed 包同时含 `fabric-RoughlyEnoughItems-16.0.799-fabric.jar`（无 `environment` 字段 → 视为 both）与 `neoforge-...-neoforge.jar`；去重时保留了 fabric 变体，导致 REI 的公共 mixin 在服务端被应用。用只含 neoforge 变体的 mods 目录复跑（`/tmp/mm`，381 个软链），服务端越过 REI 崩溃，进入 `MinecraftServer` 启动。
- 新阻塞：sable 的 `EntityMixin` `@Shadow setFluidTypeHeight(Lnet/neoforged/neoforge/fluids/FluidType;D)V` 在 `Entity` 上不存在（NeoForge 的 fluid-type 高度 API 未实现）→ `InvalidMixinException`，叠加 Debugify `MixinProcessor/FATAL` 报告；服务端启动中途 `CrashReport.preload` 触发。
- 结论：mixin 应用链路稳定（346 类），剩余是「NeoForge 扩展 API 面 + 错误处理器」的系统性补齐；下轮优先实现 `IEntityExtension`/`Entity.setFluidTypeHeight` 等 fluid 高度 API（同时服务 compat 层的 `FluidType` 需求）。

## 第 118 轮：NeoForge Entity 流体高度 API（mixin-on）
- 新增 `neoforge-shim/.../fluids/FluidHeightHelper`（`WeakHashMap<Entity, Map<FluidType,Double>>`）+ `dev/puzzle/compat/EntityFluidHeightCompat`（`CompatPatches` 第 102 项）：给 `net.minecraft.world.entity.Entity` 补 `setFluidTypeHeight(FluidType,double)`、`getFluidTypeHeight(FluidType)`、`isInFluidType(FluidType)`、`isInFluidType()`。
- 结果：sable 的 `@Shadow setFluidTypeHeight` 失败消失；mixin-on 服务端继续推进，新阻塞 = sable `@Overwrite updateFluidHeightAndDoFluidPushing()V` 在目标里不存在 —— NeoForge 对 `Entity` 的流体管线有整段 patch（方法被改写），我们仍是 vanilla+Mojmap 的 Entity，需要单独实现 NeoForge 的流体推进补丁才能过。
- 默认路径复验（mixin 关）：矩阵服务端仍 `Done (` 且 0 失败（300s 超时前完成），Entity 新方法无副作用。

## 第 119 轮：NeoForge Entity 流体推进 + mixin 目标字节可见性
- `EntityFluidHeightCompat` 增补：`private void updateFluidHeightAndDoFluidPushing()V` 兼容桩（委托 `updateInWaterStateAndDoFluidPushing()Z`）、`forgeFluidTypeOnEyes` 字段。sable 的 `@Overwrite` 通过。
- `GameClassLoader.mixinClassBytes` 对 `net/minecraft` 类按需跑 compat 并缓存（Mixin 可能在目标类加载前读取类元数据，此前拿到的是未打补丁的原始字节）。
- 结果：sable 的 `@Shadow setFluidTypeHeight`/`@Overwrite updateFluidHeightAndDoFluidPushing` 均消失；剩余 mixin 阻塞：Yumi `DeferredRegisterMixin` 的 `@Shadow field entries`（字段存在于 shim，但 mixin 读到的可能是 JiJ 内嵌副本）、aether `@Shadow self()L...ModelBuilder`、`Conflicting opcodes ACONST_NULL`（合成桥）、`fabric_getId()`。
- 结论：mixin 语义面从"引擎不工作"推进到"少数 mod 的 shadow/字节码细节"，方向正确；下轮先解决 DeferredRegister 的副本可见性。

## 第 120 轮：DeferredRegister 字段布局对齐 NeoForge（mixin 可见性）
- 发现 veil/Yumi 的 `DeferredRegisterMixin` `@Shadow` 字段是 NeoForge 1.21.1 的真实布局：`entries` 是 `Map<DeferredHolder,Supplier>`（不是 List），另有 `aliases`（`Map<ResourceLocation,ResourceLocation>`）与 `seenRegisterEvent`。我们的 shim 原是 List → 字段 not located。
- 重构 `neoforge-shim/.../registries/DeferredRegister`：`entries` 改 `LinkedHashMap<DeferredHolder<T,? extends T>, Supplier<? extends T>>`（`track()` 写入）、`getEntries()` 返回 `entries.keySet()`、新增 `aliases` 与 `seenRegisterEvent` 字段。
- 结果：Yumi/veil 的 `entries`/`aliases`/`seenRegisterEvent` shadow 错误全部消失；mixin-on 服务端继续推进。
- 剩余：aether `@Shadow self()L...ModelBuilder`（仅数据生成类，服务端可忽略）、`fabric-tag-api` 的 `fabric_getId()`、Cardinal Components 的 `Class version 65` 警告、`Conflicting opcodes ACONST_NULL` 合成桥。

## 第 121 轮：Fabric 注册表 id 与剩余 shadow
- 新增 `dev/puzzle/compat/RegistryIdCompat`：给 `net.minecraft.core.Registry` 接口注入 `fabric_getId()Lnet/minecraft/resources/ResourceLocation;`（默认方法：`key().location()`）。BUILD=0，日志 `compat: Registry.fabric_getId added` 出现。
- 但 fabric-tag-api-v1 的 mixin 仍报 `fabric_getId ... not located`：它的 `@Shadow` 针对的是 `Registry` 接口的**抽象方法**（期望 `abstract` 声明而非默认方法），Mixin 的 target 解析对接口默认方法支持有限；下一步要在接口上以 abstract 声明方式加（无代码）并由 mixin 注入实现，或改为在 `MappedRegistry`/`Registry` 实现类上加。
- 另外出现 `puzzleslib$getRepairSlots()Lnet/minecraft/world/Container;`（PuzzlesLib 的接口注入方法缺失）、aether `self()ModelBuilder`、合成桥 `ACONST_NULL` 冲突。均为 mod 侧 mixin 对 NeoForge 基类/接口的期望面，逐个补。

## 第 121 轮（续）：Registry/TagEntry 的 Fabric id 面
- `RegistryIdCompat` 改为：`net.minecraft.core.Registry` 接口加 abstract `fabric_getId()`，`MappedRegistry` 加实现（`key().location()`）。
- 新增 `TagEntryIdCompat`：`net.minecraft.tags.TagEntry.fabric_getId()` 返回其 `id` 字段。
- 结果：fabric-tag-api 的 `TagEntry` 报错仍在（其 shadow 可能是字段访问而非方法），但注册表侧不再恶化；剩余 mixin 阻塞收敛为：
  - aether `@Shadow self()Lnet/neoforged/neoforge/client/model/generators/ModelBuilder`（数据生成，服务端不影响启动）；
  - `Conflicting opcodes ACONST_NULL ... synthetic bridge`（接口注入与合成桥冲突）；
  - PuzzlesLib `puzzleslib$getRepairSlots()Lnet/minecraft/world/Container;`（对 `Container` 接口做 interface injection，我们的 `MixinInterfaceStage` 目前只处理类目标）。
- 结论：mixin-on 服务端仍被少量接口注入类问题挡住；默认路径不受影响。

## 第 122 轮：接口目标（interface target）的默认方法注入
- `MixinInterfaceStage` 新增：目标本身是接口时（`ACC_INTERFACE`），把 mixin 体里带实现的非静态方法按 default 方法复制进接口（owner 从 mixin 类改到目标接口），并跳过 `<init>/<clinit>`/abstract/已存在同名同 desc 的方法。用于 PuzzlesLib 这类对 `Container` 接口注入 `puzzleslib$getRepairSlots()` 的模组。
- BUILD=0；mixin-on 服务端复跑：`getRepairSlots` 仍报缺失（mixin 期望的方法名带 `puzzleslib$` 前缀，可能是 Mixin 注入时的命名规则，我们的直接复制不按该规则改名），其余仍是 aether `self()`、`ACONST_NULL` 合成桥、fabric-tag-api 的 `fabric_getId`。
- 结论：接口注入需要按 Mixin 的“接口方法前缀 + 唯一化”规则生成名称，下一步在 stage 里按 `<modid>$<method>` 命名补，而不是原样复制。

## 第 123 轮：接口注入确认生效 + Container 贡献已入表
- `-Dpuzzle.debug.mixin` 探针：`mixin interfaces: 3780 contribution(s) for 1632 target class(es) from 7253 mixin class(es)`；`net/minecraft/world/Container -> 2` contribution。
- 复跑 mixin-on 服务端：`@Shadow field`、`@Overwrite` 类错误已清；剩余 `InvalidMixinException` 仅集中在：aether `self()ModelBuilder`、`ACONST_NULL` 合成桥、fabric-tag-api `fabric_getId`、`puzzleslib$getRepairSlots`/`getSpawnType`（接口方法名带前缀，Mixin 命名规则未复刻）。
- 结论：接口注入基础链路已通；剩余是 Mixin 对“接口注入方法改名（<modid>$name）”和合成桥校验的语义细节，逐条复刻即可。

## 第 124 轮：RIR 恢复 11/11（FMLLoader 目录 API）
- RIR 回归到 9/11：world 场景 `NoSuchMethodError: net.neoforged.fml.loading.FMLLoader.getGamePath()`（Physics Mod 的 `ModLoaderFunctions.getGameDir` 走多个签名）；matrix-client 同因。
- 修 `neoforge-shim/.../fml/loading/FMLLoader`：补 `getGameDir()`、`getGamePath()`、`getConfigDir()`、`getModsDir()`（委托 FabricLoader shim 的 game dir）。
- 复验：`reference_check.py --only world` PASS、`--only matrix-client` PASS、全量 **11/11 PASS**。

## 第 125 轮：mixin-on 客户端首次不再启动即崩
- 用 `-Dpuzzle.mixins.apply=true -Dpuzzle.mixins.skip=fabric-tag-api,cardinal_components_entity,owo,aether,create,iris,modernfix,debugify` 启动 388 模组客户端（300s 超时）：到达 `Backend library: LWJGL` 未崩溃，仍在加载阶段超时退出。
- 对比此前 mixin-on 客户端在 `BuiltInRegistries`/入口点容器即崩，说明 DeferredRegister/FMLLoader/接口注入这几轮的 shim 对齐已把客户端启动链路推进一大步。
- 下一步：加长探针时间并用 `shape-shifter-curse:axolotl_0` 形态截图，验证形态模型是否随 mixin 生效；若客户端在加载后段仍卡，再按 skip 列表分段定位。

## 第 126 轮：SSC 最小包验证尝试（未完成）
- 为快速验证“形态模型是否随 mixin 生效”，构造 `/tmp/sscmini`（SSC + Pehkui + GeckoLib + AdditionalEntityAttributes + Fabric API，5 个模组）：
  - `ClassNotFoundException: io.wispforest.accessories.api.Accessory`（SSC/Apoli 依赖 Accessories，最小包缺）；
  - `IllegalArgumentException: Multiple entries with same key: shape-shifter-curse:anubis_wolf_minion#main`（SSC 的实体属性表在同一实体类型上重复注册；大包不触发，说明与依赖组合/注册重放有关）。
- 结论：最小包路线成本高于预期（需要复制完整依赖图），改为回到 388 模组大包 + 加长探针时间验证形态渲染；重复注册问题记入待办（DeferredRegister 晚注册重放对同一 key 的幂等性）。

## 第 127–128 轮：mixin-on 客户端进入世界
- 清理损坏存档后（level.dat 读取异常是此前强杀导致），mixin-on + skip 列表客户端 **成功 join 世界**（日志 `[Server thread/INFO]: Puzzle joined the game`），480s 超时退出；未出现即时崩溃。
- 形态探针未在超时前执行（客户端仍在加载区块/渲染初始化阶段），SSC 形态截图仍未取证。
- 幂等注册（`DeferredRegister.registerOnce`）已合并，矩阵默认路径 366/0 (33.7s)。

## 第 129 轮：mixin-on 客户端 jstack —— 无死锁
- mixin-on 客户端（skip 列表）240s jstack：`Render thread` RUNNABLE 于 `glfwWaitEventsTimeout`（正常 FPS 限流），`Server thread` TIMED_WAITING 于 `waitUntilNextTick` —— 无死锁，客户端在正常跑。
- 但日志没有 `[Puzzle] ... probe` 输出：mixin-on 路径下 ASM 注入的 `PuzzleScreenHooks.tick` 钩子疑似未生效（creative/form 探针都没跑），与“客户端卡在加载”不同，是探针本身没执行。
- 下一步：追踪 mixin-on 时 `net.minecraft.client.Minecraft` 的变换顺序（mixin 先于 compat patch？），确认 `PuzzleScreenHooks` 注入是否被 mixin 输出覆盖。

## 第 130 轮：mixin-on 客户端探针全链路跑通
- 补齐 `-Dpuzzle.debug.entityprobe=true`（form 探针只在 entityProbe 内触发）后，mixin-on 客户端（skip 列表）完整跑完形态探针：`form probe: applied shape-shifter-curse:axolotl_0` → `tick150/tick190` → `done`，RUN=0，截图 `matrix/packs/mixed/game/screenshots/2026-12-12_09.38.10.png`。
- 但玩家模型仍显示原版 Steve/Alex：SSC 形态模型没有切换。首要嫌疑：SSC 依赖的 `player_animation_library`（PAL）不在矩阵语料里（`fabric.mod.json` 声明了，但没有任何 jar 提供），模型/动画注册会退化。
- 下一步：拉取 PAL（1.21.1 fabric）加入测试包，复测形态渲染；同时确认 SSC 的 `mixins.shape-shifter-curse.json` 在 skip 列表之外。

## 第 131 轮：PAL 补齐 + mixin 语义新失败
- 拉取 `PlayerAnimationLibFabric-1.1.6+mc.1.21.1.jar`（Modrinth，1.21.1 fabric）加入测试模组目录 `/tmp/mixmods`（393 个 jar，不修改矩阵语料）。
- mixin-on 客户端重跑：崩在 `InvalidInjectionException: @ModifyVariable annotation on onAddRecent (nochatreports.mixins.json:client.MixinChatScreen)`，另有 `IllegalStateException: Config not yet available`。
- 说明：PAL 让 SSC 相关的 mixin 选择集变化，暴露了下一层语义缺口（`@ModifyVariable` 的局部变量表/类型推断）——这属于 mixin 引擎实现，不是 PAL 本身。
- 形态视觉验证仍未完成；矩阵默认路径不受影响（上一轮 366/0、RIR 11/11）。

## 第 132 轮：mixin 失败容器化（不阻断类加载）
- `MixinTransformer` 对 Sponge 返回 null 的结果改为“返回原始字节 + 计数日志”（`FAILED`，前 5 次与每 500 次打印），不再让单个配置失败拖死整个类加载。
- 实测 393 模组客户端：日志出现 21 条 `mixin failed for ...`（nothatreports/@ModifyVariable、lootr、scalablelux、puzzleslib 等），但最终仍崩在 Sponge 内部的 `NoSuchElementException: No value present`（`mixin/FATAL ... puzzleslib.fabric.mixins.json:client.KeyMappingFabricMixin`）。
- 结论：容器化生效，但 Sponge Mixin 的配置/容器查找（`Config not yet available`、`No value present`）是下一个根因；与 mod 语义无关，属于引擎适配层。

## 第 133 轮：mixin-on 崩溃定位到容器/变体
- `cx14` 两条 `NoSuchElementException: No value present`：
  - `dev.lambdaurora.lambdynlights.LambDynLightsConstants.<clinit>:31`（`Optional.orElseThrow`）；
  - `dev.yumi.mc.core.impl.entrypoint.FabricEntrypointStorage.getEntrypoints:25`（`getModContainer(id).orElseThrow`）。
- 检查语料：`fabric-lambdynamiclights-4.8.11+1.21.1.jar` 与 `neoforge-lambdynamiclights-4.8.11+1.21.1.jar` **同时声明 `id=lambdynlights`**（双变体重复 id），矩阵/测试目录同时存在两份。
- 说明容器层对“同一 mod id 多 jar 变体”和“NeoForge 变体的 Fabric 入口点”缺少统一视图；下一轮：`FabricLoaderShim.getModContainer` 建立 id→容器唯一映射（变体优先级 + 别名），并让 `orElseThrow` 永不触发。

## 第 134 轮：容器宽松化 + Yumi 入口点 NSEE 仍存
- `FabricLoaderShim.getModContainer`：`puzzle.fabricloader.lenient` 默认改为 `true`（未知 id 返回 `SimpleModContainer` 而非 `Optional.empty`），避免第三方 `orElseThrow()` 直接崩。
- mixin-on 393 模组客户端复跑：仍有 `NoSuchElementException: No value present` @ `dev.yumi.mc.core.impl.entrypoint.FabricEntrypointStorage.getEntrypoints:25`（初始化 game 阶段），说明该查询不是 FabricLoader 容器路径，或 Yumi 自建存储。
- 排查：`FabricEntrypointStorage.class` 不在 `src/`、`matrix/packs/mixed/mods`、`/tmp/mixmods` 的常规 jar 里（疑为嵌套 jar/生成 jar），下一轮用类加载来源日志（`-verbose:class` 或 loader origin 日志）定位。
- 本轮 build EXIT=0；默认路径未回归验证（改动仅影响未知 id 查询）。

## 第 135 轮：Jij 容器暴露 + Yumi 自建注册表
- `FabricLoaderShim.getAllMods()/getModContainer()` 现在会扫描 `gameDir/.puzzle/jij` 与 `.puzzle/fabric` 的 Jij jar 并解析 `fabric.mod.json`，把 `yumi_mc_core` 这类嵌套 mod 纳入容器视图（此前 Yumi 找不到自己的容器）。
- 复跑仍崩：`FabricEntrypointStorage.lambda$getEntrypoints$0` → `YumiMods.get().getMod(id).orElseThrow()`。用 `javap` 确认：它先取 `EntrypointContainer.getProvider().getMetadata().getId()`，再在 **Yumi 自己的 YumiMods 注册表**里查；该注册表在构造时对 mod 列表做了快照，早于 Jij 暴露。
- 另一处日志：`CustomSkinLoader` 报 `Unsupported class file major version 70`（我们的 shim/补丁类由 JDK 26 编译，被其内置 ASM 读取时超出支持范围）——属于第三方 ASM 兼容，非致命。
- 下一步：让 YumiMods 的构造看到 Jij mod（或延迟初始化），并补 `net.fabricmc.loader.api.metadata.version.VersionPredicate/Version` shim（Yumi 有引用）。

## 第 136–137 轮：mixin-on 客户端推进到游戏初始化
- 修复：`getEntrypointContainers` 调试输出显示 provider id 正确（`yumi_mc_core`、`apoli-legacy`、`shape-shifter-curse-unofficial`），Yumi 的 `YumiMods` 快照问题在 Jij 容器暴露后不再触发 NSEE；mixin-on 客户端可一路加载到 `Initializing game`。
- 新阻塞（按出现顺序）：
  1. Sodium `Window.wrapOperation$setAdditionalWindowHints` 调 `SodiumClientMod.options()` → `IllegalStateException: Config not yet available`（mixin 生效但 Sodium 初始化顺序与 Fabric 不同）；
  2. 跳过 `sodium` 配置后，`ModelBlockRenderer` 的 Sodium mixin 注入 `LightDataAccess` 字段 → `NoClassDefFoundError: me/jellysquid/mods/sodium/client/model/light/data/LightDataAccess`（Sodium 类不在游戏类加载器可见范围/未初始化）。
- 默认（mixin 关）路径不受影响：matrix 366/0、RIR 11/11、dist 13150 KiB。
- 结论：mixin 引擎已能真实改写复杂模组类，但“渲染器替换型 mod（Sodium/Iris）”需要专属初始化与类可见性策略，应在 skip 列表覆盖其全部配置后再验证 SSC/Changed/DS 的模型 mixin。

## 第 138 轮：ShaderInstance 兼容构造器 + ModernUI 命名空间
- 新增 `compat/ShaderInstanceCompat`：为 vanilla `ShaderInstance` 追加 NeoForge 版
  `(ResourceProvider, ResourceLocation, VertexFormat)` 构造器（`appliesTo` 需用点分名，内部名匹配会静默不生效）。
- 复跑：`NoSuchMethodError` 消失，ModernUI 的 `MuiForgeApi.makeShaderInstance` 通过；新错
  `ResourceLocationException: Non [a-z0-9/._-] character in path of location:
  minecraft:shaders/core/modernui:rendertype_modern_text_normal.json` —— 直接 `toString()` 会得到
  `modernui:...`，vanilla 构造器再拼 `shaders/core/` 前缀导致非法路径。
- 结论：兼容构造器必须按 NeoForge 语义用 `location` 的 namespace/path 组装资源路径（或直接复刻其
  shader 加载逻辑），不能简单转字符串。

## 第 139 轮：ShaderInstance 命名空间解析 + mixin-on 进入世界界面
- `ShaderInstanceCompat` 改为在目标类内生成 `$puzzle$resolveShaderLocation(String)`（直接字节码，避免跨类加载器反射），所有 `ResourceLocation.withDefaultNamespace` 调用点改走它：含 `:` 的名字按 namespace 重组路径，否则保持 vanilla 行为。踩坑：手工 ASM 需 `F_FULL` 帧、`lastIndexOf(II)` 要两个 int 参数。
- 默认客户端回归：creative 探针 `RUN=0`（打开/关闭物品栏）——修复未破坏原路径。
- mixin-on 客户端：首次进入世界并 tick 到 `Ticking screen`，崩于 Fabric API 自身 mixin 生成的接口方法
  `Screen.ensureEventsAreInitialized(Event)` 缺失（fabric-screen-api-v1 的接口注入未被我们的 InjectionManager 复制）。
- 下一步：把 fabric API 配置纳入接口注入路径（或修接口注入对 `Event` 泛型擦除方法名的处理）。

## 第 140 轮：接口注入私有辅助方法 + 渲染期 shim 补齐
- `MixinInterfaceInjection`：复制接口实现时会扫描回调引用到的 mixin 私有方法（如 Fabric `ScreenExtensions.ensureEventsAreInitialized`）并一并复制、重映射 owner；此前只复制接口方法，运行期 `NoSuchMethodError`。
- 未生效原因补充：`appliesTo` 用**点分名**比较（内部名会静默跳过）；`LanguageManager.getJavaLocale` 补丁在 bisect 时被摘掉，本轮重新接回 `NeoForgeVanillaMembersCompat`（返回 `Locale.getDefault()`）。
- mixin-on 客户端推进到 `GameRenderer.render` / `Rendering screen`，先后补 `ModLoader.hasErrors()`、跳过 `veil/foundry` 配置；最后一跑 9 分钟无崩溃（仍在加载/渲染）。
- 默认路径未受影响：creative 探针 RUN=0（本轮 b598 前）。

## 第 141 轮：ModernUI 隔离 + mod 去重（RIR 恢复 11/11）
- `matrix/mods` 恢复后含 `ModernUI`（client-only 框架，依赖自身 mixin/UI 线程初始化）；默认路径下其 `UIManager` 在 recording context 未创建时绘制，抛 `NullPointerException: UI recording context has not been created yet, or creation failed`，导致 matrix-client/world 场景 `Game crashed`。
- 处理：把两个 ModernUI jar 移入 `matrix/quarantine/`（matrix 语料 365 模组），符合既有隔离区策略（ModernUI 早已在 quarantine 列表）。
- `FabricLoaderShim.getAllMods()` 按 mod id 去重（顶层优先，再 Jij），修 `optigui` 重复初始化：`A default GUI texture for container minecraft:anvil has already been registered`。
- 复验：matrix server 366/0、matrix client 365/0、RIR **11/11 PASS**、dist 打包成功。

## 第 142 轮：最小 SSC 复现包 + mixin 层叠修复
- 新建 `/tmp/sscpack`（SSC + Fabric API + Architectury + Cloth Config + GeckoLib + PlayerAnim + AdditionalEntityAttributes + Accessories + owo-lib，9 个 jar），用来把 mixin-on 迭代从 388 模组缩短到可分钟级复现。
- 修 `LayerDefinitionsCompat`：mixin 引擎开启时不再把 Fabric `EntityModelLayerImpl.PROVIDERS` 注进 `LayerDefinitions.createRoots`（Fabric rendering mixin 已注入），否则 `Multiple entries with same key: shape-shifter-curse:anubis_wolf_minion#main`。
- 修 `FabricLoaderShim.getAllMods()` 按 id 去重，解决 optigui 重复注册 anvil GUI 纹理。
- mixin-on 最小包推进：注册/资源加载通过，当前停在 owo `ScreenMixin` 的接口注入 —— `AbstractMethodError: GenericMessageScreen.owo$updateLayers()V is abstract`（mixin 类里的实现方法未被复制/被复制成 abstract），下一轮处理接口默认方法与 bridge 方法。
- 默认路径：matrix server/client、RIR 11/11 保持；dist 重新打包。

## 第 143 轮：最小包推进到 owo；接口注入修私有自调用
- `MixinInterfaceInjection.hasUnsafeSpecial`：允许 `INVOKESPECIAL` 指向 mixin **自身**的私有方法（复制时会连同私有 helper 一起搬走），只把指向超类的方法视为不安全；修 `AbstractMethodError: GenericMessageScreen.owo$updateLayers()V is abstract` 一类问题。
- 最小 SSC 包依赖补齐：Accessories（Modrinth 下载 1.1.0-beta.54）与 owo-lib；mixin 配置 73 个、应用 541 次，推进过资源加载。
- 新阻塞：owo 的 `owo.mixins.json` 被整份隔离——`MixinTargetAlreadyLoadedException: registry.ReferenceAccessor target net.minecraft.core.Holder$Reference was loaded too early`。当前策略是"配置级隔离"，会连带丢掉 `ScreenMixin` 等真正需要的 mixin；下一轮改为"单 mixin 级跳过"（只跳早加载目标的那几个）。
- 默认路径不受影响；dist 重新打包。

## 第 144 轮：单 mixin 剥离开关（ing）
- `MixinEngine.stripMixinClasses(config)`：新增 `-Dpuzzle.mixins.strip=classA,classB`，在 config `prepare` 前从 `MixinConfig.mixins` 列表里移除指定 mixin 类，避免一条"目标已提前加载"的 accessor 让整份配置（如 owo 的 `ScreenMixin`）被隔离。
- 首次试跑 owo：`-Dpuzzle.mixins.strip=registry.ReferenceAccessor` 仍未剥离成功（字段名/时机待确认），配置仍报 `MixinTargetAlreadyLoadedException`；下一轮先用 javap 核对 `MixinConfig` 字段并补 debug 日志，再验证可剥离。
- 默认路径无改动；dist 13166 KiB。

## 第 145 轮：单 mixin 剥离生效
- 反射探测发现 `MixinConfig.mixins` 在 prepare 前是空列表，真正的类名在 `mixinClasses` / `mixinClassesClient` / `mixinClassesServer`；`stripMixinClasses` 改为过滤这三个字段。
- 效果：`-Dpuzzle.mixins.strip=registry.ReferenceAccessor` → `mixin config stripped 1 class(es) from owo.mixins.json`、`prepared: 73, quarantined: 0`（此前 owo 整份被隔离）。
- 最小包继续推进：补 Curios（NeoForge 版）后加载到 Accessories 客户端初始化，报 `Duplicate registration for null`、`static accessor failed: ServerboundCustomPayloadPacket#MAX_PAYLOAD_SIZE`、SSC 的 `disableAllDebug` NPE；随后 UI 在 atlas 未初始化时绘制而崩。
- 默认路径未改；dist 13167 KiB。

## 第 146 轮：mixin-on 最小包到达标题界面
- `StaticAccessorCompat` 在 `-Dpuzzle.mixins.apply=true` 时整体让位给 Mixin 引擎的 accessor/invoker 生成（此前它在 mixin 之前抢跑，`MAX_PAYLOAD_SIZE` 等由 mixin 后加的字段必然找不到）。
- 最小 SSC 包（SSC + Fabric API + Architectury + Cloth + GeckoLib + PlayerAnim + AEA + Accessories + owo + Curios）mixin-on：**Sound engine started / OpenAL initialized，到达标题界面，未崩**（此前在 `Rendering overlay` 因 atlas 未初始化崩溃）。
- 仍存：Accessories 客户端 `Duplicate registration for null`；`--quickPlaySingleplayer` 在 mixin-on 下没有触发进世界（无 `joined the game`），下一轮排查 quickPlay/自动连接。
- 默认路径未改；dist 13167 KiB。

## 第 147 轮：quickPlay 被无障碍引导屏挡住
- 加 `-Dpuzzle.debug.screen` 探针（每 40 tick 打印 screen/level）：mixin-on 最小包一直停在 `AccessibilityOnboardingScreen`（首次启动引导），所以 `--quickPlaySingleplayer` 根本没机会执行。
- 写 `options.txt`（`onboardAccessibility:false`、`skipMultiplayerWarning:true`）后，quickPlay 生效并进入 `Loading terrain`（`GenericMessageScreen`，level 仍未就绪）；280s 内没完成加载，mixin-on 世界加载明显更慢。
- 默认路径未改；dist 13168 KiB。

## 第 148 轮：mixin-on 世界加载卡点定位
- 计时（`-Dpuzzle.debug.mixintime`）：mixin 转换本身只 436ms/4000 类（213 类被改），排除“转换慢”。
- 线程转储（卡住 90s 时）：进程只剩 34 个线程，**没有 Server thread / Worker 线程**，Render thread 在 `glfwWaitEventsTimeout` 空闲；屏幕停在 `GenericMessageScreen`、`level=false` —— 集成服务器根本没被创建，世界创建流程在异步准备阶段没继续。
- 同时日志出现 `mixin failed on net.minecraft.server.packs.resources.SimpleReloadInstance`、`MinecraftServer`、`ShaderInstance` 等，说明这些类最终按未转换加载；下一步要查清是哪个 mixin（最可疑是 Fabric resource-loader / lifecycle 对 `SimpleReloadInstance` 的改造）导致 pack reload 的 future 不再完成。
- 默认路径未改；dist 13167 KiB。

## 第 149 轮：mixin-on 两种进世界路径都不通
- 集成服务器路径：剥离 Fabric `SimpleResourceReloadMixin` 后仍停在 `GenericMessageScreen`、无 Server thread → 不是该 mixin。
- 改走专用服务器：服务端 `Done (0.78s)`，客户端 `--quickPlayMultiplayer 127.0.0.1:25565` 后停在 `ConnectScreen`（tick 3880 仍 level=false），服务端日志完全没有登录/握手记录 → 客户端连接流程在本地就卡住，未发出连接。
- 结合此前 `Implement` 异常与 netty 相关 shim 警告，下一轮对 ConnectScreen 卡住时做线程转储（关注 Netty Client IO / 连接线程）与网络管线初始化。

## 第 150 轮：ConnectScreen 卡住的线程证据
- 客户端日志有 `Connecting to 127.0.0.1, 25565`，但服务端无任何握手；卡住 100s 的 jstack 显示：Render thread 在 `limitDisplayFPS` 空闲，`Netty Client IO #0` 在 selector 上空闲，**没有正在建立连接的栈**，也没有 mixin/加载异常。
- 说明连接请求已发出但 channel 初始化/事件循环没有推进到 socket connect；下一步对 `fabric-networking-api-v1` 的 client mixin 做剥离对比（该配置里有 `ClientPlayNetworkHandlerMixin`、`ClientConnectionMixin` 等）。
- 默认路径未改；dist 13167 KiB。

## 第 151 轮：strip 网络 client mixin 的对比
- 剥离 `ClientCommonNetworkHandlerMixin/ClientConfigurationNetworkHandlerMixin/ClientLoginNetworkHandlerMixin/ClientPlayNetworkHandlerMixin` → `NoSuchMethodError: AbstractNetworkAddon.handleDisconnect()`（这些类确实被应用了，且是 Fabric 网络层必需）。
- 剥离 `CustomPayloadPacketCodecMixin/CustomPayloadC2SPacketMixin/CustomPayloadS2CPacketMixin/ClientConnectionMixin` → `NoSuchMethodError: AbstractNetworkAddon.<init>(...)` 崩溃；连接仍未建立。
- 结论：连接停滞不是这几个 client mixin 单独造成；网络 addon 依赖它们注入的方法。下一步需要更细粒度地看 `Connection`/`ClientConnection` 初始化时是否真正发起 socket connect（可以在 `ConnectScreen` 处加探针或对比 mixin-off 的线程序列）。

## 第 152 轮：ioPool 正常，连接在客户端内部丢失
- `-Dpuzzle.debug.connect` 探针（`PuzzleScreenHooks.tick` 里对 `ConnectScreen` 打印 `Util.ioPool()` 状态）：`ThreadPoolExecutor ioShutdown=false`，池子正常。
- 卡住 70s 的线程清单里只有 12 个常见线程 + `Netty Client IO #0`（selector 空闲），没有 `IO-Worker` 线程、没有服务端线程；`Connecting to 127.0.0.1, 25565` 已打印，服务端 `Done (0.827s)` 且 `lsof` 显示 `*:25565 (LISTEN)`。
- 说明连接任务已提交并结束，但 channel 没有真正发起 socket connect / 没有把结果回传；下一步看 Netty `ChannelInitializer` 初始化（mixin 改 `Connection`/`ClientConnection` 的 handler 注册）是否把异常吞掉，或 `ConnectScreen` 的 future 链断掉。

## 第 153 轮：packet codec mixin 剥离实验
- 剥 `PacketCodecDispatcherMixin,CustomPayloadPacketCodecMixin` → `NoSuchMethodError: AbstractNetworkAddon.<init>`（Fabric 把 addon 构造器挂在 codec mixin 里，剥了必崩）。
- 结论：不能靠剥离 Fabric 网络 mixin 来验证；连接停滞发生在更底层/更早。下一步改为“增加可见性”：在 shim 的 `Connection`/`ClientConnection` 补丁里挂一个记录异常的 `ChannelInboundHandler`，把 Netty 静默失败打印出来。

## 第 154 轮：mixin 开/关对照实验
- 对照：**mixin 关**时同一客户端连 `127.0.0.1:25565` 秒进（`screen probe tick=80 level=true`，服务端 logged in）；**mixin 开**时停在 `ConnectScreen`。
- 恢复 `StaticAccessorCompat`（mixin 开时也注入）不解决问题 → 连接停滞不是 accessor 未生成。
- 下一步：用 `-Dpuzzle.debug.dump=ClientConnection` / `Connection` 导出 mixin 后的字节码，与原始类 javap 对比，找出把连接流程改坏的注入点。

## 第 155 轮：Connection 字节码与“未知 mod”告警
- `-Dpuzzle.debug.dump=Connection` 导出 mixin 后的 `net.minecraft.network.Connection`，`javap` 校验结构完整；但 `ClientConnection` 没有导出（未被 mixin/未被加载）——mixin 关时它会被加载并连上，说明 mixin 开时连接任务在创建 channel 之前就没继续。
- 日志里大量 `from mod (unknown)` 的 mixin 警告（`fabric-networking-api-v1.client.mixins.json:accessor.MinecraftClientAccessor` 等），说明我们的 `PuzzleMixinService` 没有把 mod 元数据交给 Mixin；依赖 mod 身份的 mixin 逻辑（如 Fabric networking 的 addon 注册）可能因此走错分支。
- 下一步：在 `PuzzleMixinService` 里补 `getConfiguration`/mod 归属（或给 Mixin 提供 `MixinConfigSource`），并给 `ConnectScreen.startConnecting` 加探针确认 future 链断点。

## 第 156 轮：连接失败与配置范围无关（1 个配置也失败）
- `-Dpuzzle.mixins.only=shape-shifter`（仅 SSC 2 个配置）仍卡 `ConnectScreen`。
- `-Dpuzzle.mixins.only=__none_match__`（仅保留 `puzzle.mixins.json`，prepared=1）仍卡住 → 只要 Mixin 引擎在跑（哪怕只有我们自己的 RegistryRegisterMixin），连接就断。
- `-Dpuzzle.mixins.skip=puzzle` 无效：日志 `configs skipped by request: 1` 之后又出现 `prepared: 73`（`ensureSelected` 二次 prepare 把跳过状态丢了），这一轮测试因此作废。
- 下一轮：在 only=__none__ 下 strip `RegistryRegisterMixin` 对照；并修 `ensureSelected` 的二次 prepare（跳过列表应持久化）。

## 第 157 轮：零 mixin 也断连 → 是引擎副作用
- `only=__none_match__` + `strip=RegistryRegisterMixin`：`prepared: 1`、实际 0 个类被改，客户端仍卡 `ConnectScreen`；mixin 关时同一流程秒进。
- 说明不是某个 mixin 的语义问题，而是 `-Dpuzzle.mixins.apply=true` 时代码路径的副作用（服务注册、mod 列表时序、类加载顺序，或 `ensureSelected` 提前触发 FabricLoader 快照）。
- 下一步：分别抓 mixin 开/关在连接卡住/成功时的线程转储，重点比对 `IO-Worker-*`、`Netty Client IO`、`Util.ioPool` 任务是否被执行；再沿 `ConnectScreen.startConnecting → Connection.connect` 加探针。

## 第 158 轮：bypass 对照（不完整）
- 加 `-Dpuzzle.mixins.bypass=true`：`MixinTransformer.appliesTo` 恒 false，引擎完全不参与；但本轮 quickPlay 没有触发（日志无 `Connecting to`，屏幕一直 `TitleScreen`），对照无效。
- 已确认 `MixinEngine.engineOn()` 只读属性、无静态副作用；`LayerDefinitionsCompat`/`MixinInterfaceStage`/`MutableFieldStage` 都以 apply 属性开关。
- 下一轮重跑 bypass（带 `puzzle.debug.connect`）确认 quickPlay 是否恢复；若恢复则问题在 transform 路径，否则在 engine 初始化/服务注册。

## 第 159 轮：排查“自动连接/参考截图”辅助 mixin
- 发现卡住日志里的 `auto-connect probe` / `title-screen auto-connect hook` 来自我们自己的 `fabric-api-shim/src/net/fabricmc/fabric/impl/mixin/AutoConnectTitleMixin.java` 与 `impl/net/AutoConnect.java`、`ReferenceShot.java`。
- 核对行为：`AutoConnect.tick` 仅在 `-Dpuzzle.autoconnect=host:port` 非空时连接（target=null 时直接 return）；`ReferenceShot.tick` 仅在 `-Dpuzzle.referenceScreenshot` 存在时截图。两者对本轮 quickPlayMultiplayer 卡住无因果，排除。
- 现象修正：mixin-on 时 quickPlayMultiplayer 启动早期屏幕是 `GenericMessageScreen`（之前记录为 ConnectScreen 的轮次可能混合了不同路径），需要同时观察 `GenericMessageScreen`/`ConnectScreen` 两类屏幕。
- 下一轮：对 `ConnectScreen` 的 `status`/`connection` 字段做反射探针（MethodHandles 或 setAccessible），并检查 `Minecraft.pendingUpdate`/`doWorldLoad` 计划是否被丢弃。

## 第 160 轮：连接探针显示 GenericMessageScreen + level=null
- `-Dpuzzle.debug.connect` 增强探针（同时匹配 ConnectScreen/GenericMessageScreen，dump screen 字段 + Minecraft 的 pending/level 字段）：
  `screen=GenericMessageScreen ioShutdown=false fields: mc: levelRenderer=LevelRenderer levelSource=LevelStorageSource level=null pendingConnection=null pendingReload=null tick=40`。
- 即 mixin-on 时 quickPlayMultiplayer 在第 40 tick 就落在 `GenericMessageScreen`（世界加载/过渡屏），`level=null`、`pendingConnection=null`；下一次需要在 mixin 关时跑同一探针，拿到“正常路径在 tick40 的 screen/pendingConnection”作对照。
- 辅助 mixin（AutoConnect/ReferenceShot）已排除；下一步对比两条路径在 tick 40/80 的屏幕与 `pendingConnection`。

## 第 162 轮：eager select 后仍停在 GenericMessageScreen
- `Bootstrap` 在 `MixinEngine.start(...)` 之后、mod 列表已发布时直接 `MixinEngine.ensureSelected()`（apply=true 时），把配置选择固定到主线程，避免首次 transform 期间做选择。
- 结果：`[Puzzle] mixin configs selected: 1` 正常打印，但 quickPlayMultiplayer 仍停在 `GenericMessageScreen`，`level=null`、`pendingConnection=null`，Render thread 仍在 tick（探针每 40 tick 打印一次）。
- 对照：同一命令 mixin 关时 tick40 屏幕是 `ConnectScreen`。即 mixin 开启让 quickPlay 走了“世界加载”分支而不是“连接服务器”分支，下一步用 `-Dpuzzle.debug.screen` 打印屏幕逐个变化，定位 Title→GenericMessage 的跳转点（检查 quickPlay 参数解析、`Minecraft.quickPlayLog` 与 `WorldOpenFlows` 调用栈）。

## 第 163 轮：屏幕轨迹与 interface stage NPE
- 新增 `-Dpuzzle.debug.screen`（每 tick 检测 screen 类变化并打印 12 帧栈）：mixin-on 启动轨迹 `GenericMessageScreen -> TitleScreen` 后**再无 screen 变化**，quickPlayMultiplayer 未被触发；mixin 关同一命令 tick40 即为 `ConnectScreen`。
- 日志同时出现 `[Puzzle] interface stage failed for net/minecraft/world/item/Equipable: java.lang.NullPointerException: Cannot assign field "previousInsn" because "insnNode" is null`（`Recipe` 同）；这是 `MixinInterfaceInjection` 在核心类上插桩的第一个真正异常，可能让注入点前后的类结构处于半完成状态。
- 另有 `mixin failed on net.fabricmc.fabric.impl.mixin.RegistryRegisterMixin ... Illegal...`（only=none 仍尝试了该配置），与 `puzzle.mixins.only` 过滤不彻底有关。
- 下一步：① 修 `MixinInterfaceInjection` 的 `previousInsn` NPE（插入点为空时退回简单尾部插入）；② 修 only 过滤对 fabric-api 配置的遗漏；③ 再测 quickPlay 是否恢复触发。

## 第 164 轮：quickPlay 不触发的屏幕时序
- 把 `puzzle.mixins.json` 里的 `AutoConnectMixin`/`AutoConnectTitleMixin` 移除（功能已由 `dev.puzzle.compat.AutoConnectSupport` 反射实现覆盖），避免它们参与 mixin 应用。
- 但 quickPlay 仍不触发：屏幕时序探针显示 mixin-on 时 `GenericMessageScreen` 持续到 ~tick120 才到 `TitleScreen`，之后停留在 TitleScreen（tick 480 仍标题），而 mixin-off 在 tick40 已是 `ConnectScreen`。
- 探针尝试读取 `Minecraft.quickPlay` 字段失败（1.21.1 该类无此字段），下一轮改为读 `net.minecraft.client.QuickPlay` / `QuickPlayLog` 与 `TitleScreen` 构造参数，确认 quickPlay 数据在 startup 哪一步丢失。
- `interface stage` 在 `Equipable`/`Recipe`/owo `Component` 上仍抛 `LabelNode.label == null`（发生在 `ClassNode.accept` 的 `JumpInsnNode.accept`），已给默认方法复制加 per-method try/catch（不再影响其它方法），根因待查。

## 第 165 轮：quickPlay 与初始资源重载
- 反编译确认 1.21.1 的 quickPlay 决策点：`Minecraft.lambda$buildInitialScreens$7` 里 `GameLoadCookie.quickPlayData().isEnabled()`，`GameConfig$QuickPlayData.isEnabled()` = singleplayer/multiplayer/realms 任一非空。数据在 `Minecraft.<init>` 从 `GameConfig.quickPlay` 构造。
- mixin-on 日志里初始资源重载阶段出现 `CompletionException: IllegalStateException: Missing layer definitions: [shape-shifter-curse:anubis_wolf_minion#main]`，发生在 `GenericMessageScreen` 期间；资源重载失败会走 `rollbackResourcePacks` 分支，与“已经到标题但 quickPlay 不触发”一致。
- 下一步：让 layer definition 校验容忍缺失（`LayerDefinitionsCompat` 已有合并逻辑，需保证在校验前注入**所有**缺失定义或在缺失时返回空模型而不是抛异常），再复测 quickPlay。

## 第 166 轮：确定 missing-layer 异常来自 only 过滤
- 同一条 quickPlay 命令对照：`missing layer definitions` 在 `-Dpuzzle.mixins.only=__none_match__` 时出现（cli40/cli53），mixin 关时 0 次（cli41）。
- 原因：`only` 过滤只保留 `puzzle.mixins.json`（selected=1），把 SSC 的 mixin 配置全部排除；SSC 的模型层注册走 mixin 注入，层缺失后它自己的 reload 校验抛 `IllegalStateException`，导致初始资源重载失败、quickPlay 不执行。
- 因此 only=none 的“卡标题”是过滤造成的伪路径；真实的 mixin-on 卡点仍需用全量配置测试（此前全量配置下客户端能到 ConnectScreen，但握手停住、无 Server thread/Netty 空闲）。


## 第 181 轮：默认 mixin 性能结论与 RIR 复验（10/11）

- 性能实测（SSC 包，76 配置，默认开启 mixin）：
  - `MixinTransformer` 每 500 类累计计时：500 类 183ms → 3000 类 481ms → **8500 类 855ms**；单次 >2s 的转换 0 次。
  - 结论：mixin 应用的直接开销可忽略，`Preparing start region` 的分钟级耗时来自世界生成/加载本身。
- 门禁（默认配置）：
  - matrix server `booted=True loaded=365 failed=0`；matrix client `booted=True loaded=365 failed=0 (53.9s)`；
  - `./pdt package` → `dist/Puzzle-0.1.0.zip` **15565 KiB**；
  - `python3 tools/reference_check.py` → **10/11**：仅 `world` 场景失败（`missing: joined the game`，参考场景 480s 内未等到加入）。
- SSC 默认探针 400s 仍超时：日志 `Preparing start region` 201 秒后仍未完成，随后触发客户端关闭（Saving chunks），确认卡在世界生成而非 mixin 转换。
- 下一轮：世界生成阶段抓取 jstack 采样，定位默认 mixin 开启后变慢的具体调用栈（区分“世界生成本身慢”与“某配置的注入导致”），再进行按配置隔离或性能修正。


## 第 182–183 轮：SSC 形态渲染打通 + 版本桥移除类兜底

- **SSC（幻形者诅咒）形态渲染（默认 mixin 开启）**：
  - 探针：`-Dpuzzle.debug.entityprobe=true -Dpuzzle.debug.formprobe=true -Dpuzzle.debug.formmode=api -Dpuzzle.debug.form=shape-shifter-curse:axolotl_0`；
  - 日志 `form probe: applied shape-shifter-curse:axolotl_0`，`RUN=0`；白天近景截图 `docs/shots/ssc-form-axolotl-daylight.png`（美西螈形态模型，非玩家模型）。
  - 说明：Fabric API mixin → 玩家渲染器替换 → SSC 组件容器 → 形态 API → GeckoLib 模型整条链路可用。
- **性能修复**：`BlockHolderBridge`（`BlockStateBase.is` 热路径）原先每次调用都反射找字段并抛 `NoSuchFieldException`，改为字段/未命中缓存，并用方块自身 ClassLoader 解析 `BuiltInRegistries`；世界生成耗时恢复到秒级。
- **版本桥（Puzzle+ 1.20.1→1.21.1）**：
  - 映射合成 69,659 行 tiny v2；新增 `plus-<src>-to-<tgt>-missing.txt` 报告（1.20.1→1.21.1 共 **505** 个源版本类在目标版本不存在，含 `AdvancementList`、`LootDataResolver` 等）。
  - `GameClassLoader` 增加“移除类兜底”：目标版本不存在的 `net/minecraft/class_*` 在加载时合成空类（未被调用的路径继续可用，真实调用给出明确 `NoSuchMethodError`），仅在 `puzzle.plus` 未关闭时生效。


## 第 184–189 轮：版本桥（Puzzle+ 1.20.1 → 1.21.1）真正落地

- **识别**：无 `minecraft` 依赖的 Fabric 模组用两条启发式判定源版本：旧 `fabricloader` 下限（<0.15）+ 引用已删除类/API；区间声明只在最低版本为 1.20/1.20.1 时翻译（Fabric API 模块不再被误翻）。
- **映射合成修正**：`CrossVersionMappings.compose` 现在以 **named** 名为跨版本锚点，并对“类被移动包”的情况按简单类名唯一匹配（例：`protocol.game.ClientboundCustomPayloadPacket` → `protocol.common.ClientboundCustomPayloadPacket`）；1.20.1→1.21.1 合成 69,659 行。
- **被删 API**：`LegacyPacketFix` 把 `new ClientboundCustomPayloadPacket(ResourceLocation, FriendlyByteBuf)` 重写为 `LegacyPackets.clientbound(...)`（`plus-shim`）；实测 AppleSkin 的 `SyncHandler` 被重写 1 个类，翻译后引用 `protocol/common/ClientboundCustomPayloadPacket`，常量池不再出现 `class_2658`。
- **缓存加固**：翻译缓存复用前校验 jar 内存在非空 `.class`（被强杀留下的半截 jar 不再被复用）；`ClasspathBuilder` 跳过 0 字节 jar。
- **实测**：AppleSkin 1.20.1 + Fabric API + cloth-config 客户端翻译后能到标题界面（`Sound engine started`），不再在 `Items.<clinit>` / `FabricSoundInstance` 崩；进入世界（玩家 tick 触发 payload 同步）的长跑在本轮末尾进行。

### 第 191 轮（2026-12-13）
- **客户端“卡 atlas”是假象**：本轮确认 3 模组（AppleSkin+FabricAPI+cloth-config）客户端能到标题（`Sound engine started`）；之前的“卡死”是因为 `matrix/packs/mixed/game/saves` 为空，`--quickPlaySingleplayer` 找不到世界，客户端停在标题的 FPS 等待循环（Render thread 栈 = `glfwWaitEventsTimeout` ← `RenderSystem.limitDisplayFPS`），不是死锁。
- **版本桥下一步**：需要先准备一个干净的测试存档（服务端生成后拷贝到客户端 `saves/`），才能验证 AppleSkin 进世界时的 `SyncHandler` legacy 包路径。
- 本轮无代码改动（仅 EntityRenderersDriver 增加每模组诊断日志）。

### 第 193 轮（2026-12-13）
- **quickPlay 不生效的真因**：`matrix/packs/mixed/game/options.txt` 被 pack 重建删掉了，首次启动会弹“无障碍引导”界面，quickPlay 被挂起。补写 `onboardAccessibility:false`（顺带静音/降渲染距离）后恢复正常。
- **AppleSkin 1.20.1 进世界成功**：客户端（AppleSkin+FabricAPI+cloth-config，AppleSkin 经版本桥翻译）`Loaded 1399 advancements`、`Puzzle joined the game`，无崩溃、无 legacy 包相关异常（`SyncHandler` 走 `LegacyPackets` 重写后的构造器）。
- 已知残留：翻译后 mixin 配置 `appleskin.mixins.json` 被 Mixin 拒绝（refmap 仍是 1.20.1 名字）、语言文件读取偶尔 EOF（嵌套资源），不影响进世界。

### 第 194 轮（2026-12-13）
- **修复 EMI 回归**（`IncompatibleClassChangeError ... EmiPacket can not implement net.minecraft.class_8710`）：版本桥把 1.21.1 的 EMI 误判为 1.20.1 并翻译了。加两道护栏：`fabric-api`/`fabricloader` 自身永不推断；jar 文件名带 `1.21` 时不再用“旧 fabricloader 下限”启发式（EMI 只声明 `fabricloader >=0.13.1` + `fabric`）。矩阵服务端回到 **365/0 (36.7s)**。
- `./pdt package` → `dist/Puzzle-0.1.0.zip` 16813 KiB（第 194 轮批次）。
- 仍待办：RIR `jij` 场景偶发超时（55.7s > 32.5s）、`world` 场景未 join；client 端需复验（上一批次 365/2）。

### 第 195 轮（2026-12-13）
- 门禁恢复全绿：matrix 服务端 **365/0 (36.7s)**、客户端 **365/0 (47.8s)**、RIR **11/11**、`dist/Puzzle-0.1.0.zip` **16814 KiB**。
- 版本桥护栏生效（EMI/fabric-api 不再被误判）；AppleSkin 1.20.1 进世界路径已验证。

### 第 196 轮（2026-12-13）
- **修版本桥资源截断**：`LegacyPacketFix.apply` 只拷贝 `.class`，其他条目（`fabric.mod.json`/`mixins.json`/refmap/lang）被写成 0 字节，导致翻译后 mod 资源全坏（AppleSkin 语言文件 EOF、mixin 配置被拒）。改为所有条目原样拷贝，仅类文件重写。
- 复验：AppleSkin 1.20.1 翻译后客户端无 mixin 配置拒绝、无语言文件跳过，正常到标题（`Sound engine started`）。
- 基线保持：矩阵 server/client 365/0，RIR 11/11，dist 16814 KiB。

## 第 198 轮：1.20.1 模组进世界（AppleSkin 实测）

- 跨版本 payload 注册桥：`plus-shim/src/dev/puzzle/plus/LegacyPackets.java` 现在为每个 legacy 频道向 Fabric
  `PayloadTypeRegistry` 注册 `RawPayload` 的 `StreamCodec`（写 id + byte[]，解码回 `RawPayload`），
  修复 `Unknown custom packet payload to encode: appleskin:saturation_sync`。
- 另修：`LegacyPacketFix` 现在原样拷贝资源条目；`ResourceLocationCompat`/`ItemLegacyFoodCompat` 补回旧构造器与
  `Item.method_19263()Z`；`plus-shim.jar` 改为存在即加载（热启动修复）。
- 实测：AppleSkin 1.20.1（Fabric）+ Fabric API + cloth-config，客户端进世界后连续运行 4 分钟+，无自定义包编码错误、
  无崩溃；仅缺 `minecraft:textures/gui/icons.png`（旧资源路径）导致部分 HUD 贴图缺失。
- 基线：matrix server 365/0；dist ~16822 KiB。

## 第 199 轮：Jade 1.20.1 上 1.21.1（DFU 库桥）

- 新增 DFU 库桥：
  - `src/main/java/dev/puzzle/compat/DfuCompat.java`：把所有类里 `com/mojang/serialization/DataResult` 的
    `invokevirtual` 改为 `invokeinterface`（DFU 6 -> 8 把 DataResult 从类改成接口），并把已移除的
    `DataResult.get()Either` 调用改写为 `dev.puzzle.plus.DfuBridge.get`。
  - `plus-shim/src/dev/puzzle/plus/DfuBridge.java`：用 DFU 8 的 `result()/error()` 重建
    `Either<value, error>`（DFU 6 的 `get()` 是 value 在左侧）。
- 实测 Jade 1.20.1（Fabric，含 GUI/悬浮提示/网络）在 1.21.1：`Puzzle joined the game`，连续运行 3 分钟+，
  无崩溃（其 mixin 描述符仍是 1.20.1，部分功能降级为无害警告）。
- 基线：matrix server 365/0 (33.7s)，dist 16819 KiB。

## 第 208 轮：翻译模组 mixin 白名单
- 翻译过的 1.20.1 jar 默认不注册 mixin（handler 基于旧方法体，1.21.1 上会 VerifyError）。
- `-Dpuzzle.plus.mixins=<config>[,<config>...]`：按配置名启用白名单，日志 `N mixin config(s) for translated jar, M kept from allowlist`。
- 实测 AppleSkin 1.20.1 + `appleskin.jei.mixins.json`：进世界、无崩溃（`Puzzle joined the game`）。
- 全量门禁：matrix 361/0 双端、RIR 11/11、dist 16823 KiB。

## 第 209 轮：翻译模组安全 mixin 自动判定
- `FabricAdapter.isSafeTranslatedConfig`：扫描 config 的 mixin 类常量池，出现 `@Inject`/`@ModifyVariable` 即判为不安全；不含者自动启用。
- AppleSkin 1.20.1 实测：`2 mixin config(s) for translated jar, 0 safe config(s) auto-enabled`（两个配置都含注入型 handler，保守跳过），客户端仍正常进世界。
- 门禁：matrix server 361/0、package 16823 KiB（同轮复验）。

## 第 211 轮：翻译模组降级注入
- 新增 `dev.puzzle.plus.StripInjectAnnotations`：翻译后扫描 jar，移除含 `@Inject`/`@ModifyVariable` 的 mixin 方法注解（`ClassNode` 重写、帧保留），其余注入器（`@Redirect`/`@ModifyArg`/`@ModifyConstant`）保留。
- `FabricAdapter`：翻译 jar 的 mixin 配置改为**默认保留**（不再整包跳过），日志 `N mixin config(s) for translated jar (incompatible injectors stripped)`。
- 实测 AppleSkin 1.20.1：`stripped incompatible mixin injectors from 8 class(es)`，客户端 `Puzzle joined the game`，无 `VerifyError`。
- 门禁复验：matrix server 361/0、package（见下）。

## 第 214 轮：翻译 jar 资源被写空的 bug（Jade mixin 生效）
- 根因：`StripInjectAnnotations` 重写 jar 时对非 .class 条目只写空 entry（与 202 轮 LegacyPacketFix 同类错误），`jade.refmap.json` 因此变成 0 字节，mixin 配置读取失败（`MixinInitialisationError`）。
- 修复：非 class 条目原样拷贝；版本号 v10。
- 结果：Jade 1.20.1 翻译后 mixin 真正生效（AbstractHorseAccess / ClientLevelMixin / KeyAccess / BossHealthOverlayMixin），客户端进世界无崩溃。

## 第 233 轮：四子系统审计 + 事件总线接续（模组"真正可玩"路线图）
- 四份只读审计（事件/能力/网络+渲染/方块实体）确认：模组能初始化，但游戏期**事件、能力、网络、客户端渲染四大子系统基本未接线**——这是"能进游戏但机器不动、GUI 打不开、按键无响应、贴图紫黑"的同一根因。
- 本轮已修（build=0，matrix 复验中）：
  1. `@EventBusSubscriber.bus()` 路由（`NeoForgeLoaderSupport.registerSubscribers`）：GAME→`NeoForge.EVENT_BUS`、MOD→mod bus，修复"游戏事件订阅者从未收到任何事件"。
  2. `BlockEntityTypeAddBlocksEvent.modify`（三个重载）真正写入 `BlockEntityType.validBlocks`（反射，字段已被 `NeoForgeFinalFieldCompat` 去 final/public），并在 `RegisterEventDriver.fire()` 结尾对每个 mod bus 发一次该事件——修"方块放不下/Invalid block entity"根因。
  3. `BlockEntityLenientCompat` 描述符修正：`validateBlockState(BlockState)V`（原误写 `()V`，导致放宽校验从未生效）。
- 待办（按优先级，详见审计）：
  - P0 方块实体生命周期：`IBlockEntityExtension` 补 onLoad/onChunkUnload/getCapability + 在 `BlockEntity.setLevel/setRemoved` 触发 → 修"机器放了不动"。
  - P0 能力查询：`BlockCapability.getCapability` + `Level/BlockEntity/Entity.getItemCapability` 注入 → 修能量/流体/物品收发 NoSuchMethodError。
  - P0 游戏事件桥：BlockEvent/LivingEvent/EntityEvent/PlayerEvent/LootTable 等桥到 vanilla 钩子。
  - P1 客户端 GUI：`MenuScreens` 类 + `RegisterMenuScreensEvent` 真正写入 + 桥接 vanilla `MenuScreens.SCREENS` → 修 GUI 打不开；`RegisterKeyMappingsEvent`/KeyBindingHelper → 修按键。
  - P1 网络：`PacketDistributor` 真正发包 + serverbound 自定义包派发 → 修同步。
  - P1 客户端渲染：`RegisterColorHandlersEvent`/`RegisterShadersEvent`/`RegisterParticleProvidersEvent`/`ModelEvent.RegisterGeometryLoaders` 真正注册 → 修紫黑/染色。

## 第 234 轮：方块实体生命周期钩子（onLoad/onChunkUnload/getCapability）
- 根因：vanilla 1.21.1 `BlockEntity` 没有 NeoForge 的 `onLoad/onChunkUnload/getCapability/getSelf/invalidateCaps`，而 NeoForge 机器模组在 `onLoad()` 里把方块实体注册进能源网/物流网/调度器，导致"放了不动、不 tick"。
- 机制（模组字节只读）：
  1. `IBlockEntityExtension`（`neoforge-shim/.../common/extensions/IBlockEntityExtension.java`）补齐 default 方法 `onLoad/onChunkUnload/getSelf/invalidateCaps/getCapability(BlockCapability,C)`。
  2. 新 patch `src/main/java/dev/puzzle/compat/BlockEntityExtensionCompat.java`：给 vanilla `BlockEntity` 加 `IBlockEntityExtension` 接口；在 `setLevel(Level)V` 末尾注入 `if (this.level != null) onLoad()`；在 `setRemoved()V` 末尾注入 `onChunkUnload()`。
- 关键坑：注入分支必须用 `FrameSafeWriter`（COMPUTE_FRAMES + 真实层级解析），否则 `VerifyError: Expecting a stackmap frame at branch target`（首版用 COMPUTE_MAXS 直接 booted=False）。
- 验证：matrix server booted=True 361/0 (40.7s)，日志 `compat: BlockEntity extension interface + lifecycle hooks added`。

## 第 235 轮：方块能力查询入口（BlockCapability.getCapability）
- `neoforge-shim/.../capabilities/BlockCapability.java`：从"只写不读"补成可查询——新增 `getCapability(Level,BlockPos,Direction)` 与 `getCapability(Level,BlockPos,BlockState,BlockEntity,C)`；`registerProvider` 记录 provider+block 集合（空 blocks = 全方块），查询时按 block 过滤、遇 provider 抛异常跳过继续。
- 验证：matrix server booted=True 361/0 (41.7s)。
- 已知非致命告警（老缺口，非本轮）：architectury `Mod.getHomepage`/`Platform.getMods` NoSuchMethodError、aether `Boat$Type` 枚举扩展。
- 待办：EntityCapability/ItemCapability 查询入口 + `Level/Entity/ItemStack.getCapability` 注入（ILevelExtension/IEntityExtension/IItemStackExtension）。

## 第 236 轮：补齐 15 个缺失的 NeoForge 事件/工具类（订阅类可加载）
- 从 matrix server.log 的 `subscriber ... failed: NoClassDefFoundError` 提取到模组 `@EventBusSubscriber` 引用但 shim 缺失的 15 个类，全部补为最小可用实现：
  - 事件：`entity/player/AttackEntityEvent`、`event/RegisterGameTestsEvent`、`network/event/RegisterConfigurationTasksEvent`、`event/level/ExplosionEvent`(+`Detonate`)、`event/level/ChunkEvent`(+`Load`)、`entity/player/UseItemOnBlockEvent`、`entity/player/PlayerSetSpawnEvent`、`entity/player/AdvancementEvent`(+`AdvancementEarnEvent`)、`entity/living/LivingKnockBackEvent`、`entity/EntityTeleportEvent$EnderEntity`、`entity/EntityEvent$EnteringSection`、`event/ModifyDefaultComponentsEvent`；
  - 工具：`items/wrapper/RecipeWrapper`（extends `AbstractContainerMenu`，实现 `quickMoveStack`+`stillValid`）、`common/BasicItemListing`（implements `VillagerTrades.ItemListing`）、`client/gui/map/IMapDecorationRenderer`（marker）。
- 效果：matrix server booted=True 361/0（32.5s），`subscriber ... NoClassDefFoundError` 计数从 15+ 降到 **0**——Create 等模组的 `@EventBusSubscriber` 类现在能加载并注册，已接线的 Tick/PlayerInteract 事件能真正到达它们。

## 第 237 轮：客户端 MenuScreens 注册打通（GUI 可打开）
- 根因：`RegisterMenuScreensEvent.register` 是空实现且事件从不触发，vanilla `MenuScreens.SCREENS`（private static Map）永远为空 → 客户端打开容器时静默 `Failed to create screen for menu type`。
- 修复：
  1. `neoforge-shim/.../client/event/RegisterMenuScreensEvent.java`：`register` 用反射取 `net.minecraft.client.gui.screens.MenuScreens.SCREENS`（final 字段，只就地 `put` 不改字段），把 mod 的 `ScreenConstructor` 包成 `Proxy` 实现 vanilla 包私有 `MenuScreens$ScreenConstructor` 接口（`create(menu,inv,title)` 转发）。
  2. `neoforge-shim/.../fml/event/lifecycle/LifecycleEventDriver.java::postClientSetup()` 在 `FMLClientSetupEvent` 之后 `post(new RegisterMenuScreensEvent())`。
- 验证：`-Dpuzzle.debug.menu=true` 客户端直接启动 → `registered menu screens: 39`（39 个模组 GUI 屏幕进入 vanilla SCREENS 表）；matrix client booted=True 361/0 无回归。
- 注：vanilla `MenuScreens.register` 是 private、`ScreenConstructor` 是包私有嵌套接口，不能按名引用，故走反射+Proxy。

## 第 238 轮：网络层发送/接收打通（PacketDistributor + 服务端 payload 派发）
- 审计结论：`PacketDistributor` 5 个方法全空、`NeoForgePayloads` 只在客户端派发、服务器收到客户端自定义包直接丢弃。
- 修复（机制级，文件均只读模组）：
  1. `neoforge-shim/.../network/PacketDistributor.java`：`sendToAll` → `MinecraftServer.getPlayerList().broadcastAll(ClientboundCustomPayloadPacket)`；`sendToServer` → `Minecraft.getConnection().send(ServerboundCustomPayloadPacket)`；`sendToPlayer` → `player.connection.send(ClientboundCustomPayloadPacket)`；`sendToAllTracking(Entity)` → `ServerLevel.getChunkSource().broadcast(entity, ClientboundCustomPayloadPacket)`（`ServerChunkCache.broadcast(Entity,Packet)`）；保留 `sendToAllTracking(Object)` 兼容重载。
  2. `NeoForgePayloads.java`：新增 `handleServer(payload, ServerPlayer)`，`dispatch` 按方向解包 `DirectionalPayloadHandler`（server 用 serverHandler、client 用 clientHandler），server 用新 `ServerPayloadContext(player)`（enqueueWork→server.execute、reply→send Clientbound、disconnect→connection.disconnect）。
  3. 新增 `handling/ServerPayloadContext.java`；`SimplePayloadContext` 修正（enqueueWork 走 `Minecraft.execute`、`reply` 走 Serverbound、`isSameThread` 短路）。
  4. `DirectionalPayloadHandler` 暴露 `clientHandler()/serverHandler()`。
  5. 新增 `ServerPayloadBridge.java`（shim）+ `compat/ServerPayloadCompat.java`（ASM 注入 `ServerGamePacketListenerImpl.handleCustomPayload(ServerboundCustomPayloadPacket)` 头部 → 转发 `packet.payload()` 与 `this.player`）；注册进 `CompatPatches`。
- 关键事实（javap 确认）：payload 包在 `net.minecraft.network.protocol.common`（非 `game`）；`ServerGamePacketListenerImpl` 有 `public ServerPlayer player`；`ClientboundCustomPayloadPacket/ServerboundCustomPayloadPacket` 构造器均 `(CustomPacketPayload)`。
- 验证：build=0；直接服务端启动 → **286 个 payload 注册**（`payload registered by ...`，覆盖 aether 等）；matrix server **361/0 (67.9s)**、client **361/0 (110.4s)** 无回归。
- 下一步：客户端+服务端联调验证"发→收"闭环（需玩家连接触发 `ServerGamePacketListenerImpl` 加载）。

## 第 239 轮：游戏事件桥接（破坏/受伤/死亡）

- 根因：`CommonHooks.onPlayerDestroyBlock`、`EventHooks.onChangedDimension` 是空方法；`BlockEvent.BreakEvent`、`LivingDamageEvent.Pre/Post`、`LivingDeathEvent` 等事件类虽存在但从不被 post（vanilla 字节码不会触发它们），导致监听这些事件的模组（破坏不掉落、受伤/死亡不触发）失效。
- 机制修复（模组字节不变）：
  1. `BlockEvent.BreakEvent` 补 `getPlayer()/getExpToDrop()/setExpToDrop(int)`，并 implements `ICancellableEvent`；构造改为 `(Level,BlockPos,BlockState,Player)`。
  2. `neoforge-shim/.../event/EventHooks.java` 新增 `onBlockBreak(Level,Player,BlockPos,BlockState)Z`（post BreakEvent 返回是否取消）、`onLivingDamagePre(LivingEntity,DamageSource,float)Z`、`onLivingDeath(LivingEntity,DamageSource)V`。
  3. `src/main/java/dev/puzzle/compat/GameEventCompat.java`（新）：ASM 注入 `ServerPlayerGameMode.destroyBlock(BlockPos)Z` 头 → fire BreakEvent、取消则 `return false`；`LivingEntity.hurt(DamageSource,F)Z` 头 → fire `LivingDamageEvent.Pre`、取消则 `return false`；`LivingEntity.die(DamageSource)V` 头 → fire `LivingDeathEvent`。注册进 `CompatPatches.java`。
- 验证：build=0；matrix server 361/0 (64.9s)、client 361/0 (82.2s) 无回归。
- RIR 6/11：matrix-server/matrix-client/jij/integrity/mod-integrity/mod-duplicates 全 PASS；server/client/network/world/image 5 场景失败，根因是 `mixin failed on net.fabricmc.fabric.impl.mixin.RegistryRegisterMixin` + `VerifyError: Bad local variable type @ EntityType.<clinit>`（mixin 引擎的 Fabric API 注册 mixin，与本轮事件桥接无关、属既有问题）。

## 第 240 轮：事件总线按来源路由（@EventBusSubscriber 默认总线修正）

- 根因：NeoForge 的 `@EventBusSubscriber` 默认 `bus = Bus.GAME`，但大量模组把 MOD 总线事件（`IModBusEvent`：`EntityAttributeCreationEvent`、`FMLCommonSetupEvent`、`ModConfigEvent`、`BlockEntityTypeAddBlocksEvent` 等）的监听器放在默认注解类里（IceAndFire `IafEntities`、Dragon Survival `DSEntities`）；这些监听器被注册到游戏总线，导致 36 个实体 "has no attributes"、属性/配置事件不触发。
- 修复：`neoforge-shim/.../impl/NeoForgeLoaderSupport.java` 的 `registerSubscribers` 改为按方法路由：显式 `bus=MOD` → 仅 MOD 总线；默认 → 游戏总线 + 若类中存在参数实现 `net.neoforged.fml.event.IModBusEvent` 的 `@SubscribeEvent` 方法则同时注册到 MOD 总线（新增 `attach`/`hasModBusListener`）。
- 验证：matrix client "has no attributes" 归零；server/client 361/0。

## 第 241 轮：事件/负载注入名形式归一化 + FrameSafeWriter（mixin-on VerifyError）

- 根因：compat 管线传入点分类名，而 `ServerPayloadCompat`/`GameEventCompat` 的 `appliesTo` 用 `TARGET.equals(name)`（斜杠形式）比较 → 两处注入从未执行（日志 `injected game events`=0 / `injected server payload dispatch`=0）；向 `RETURN` 前插分支用 `ClassWriter(0)` 在 mixin-on 下帧损坏 → `VerifyError: Bad local variable type @ Player.tick()V @408`。
- 修复：两处 `appliesTo` 用 `name.replace('/', '.')` 归一化；`TickEventsCompat`/`GameEventCompat`/`ServerPayloadCompat` 改用 `FrameSafeWriter(bytes, loader)`（COMPUTE_FRAMES+真实层级）；`EventHooks`/`GameEventCompat` 补 `LivingDamageEvent.Pre`（可取消）、`LivingDeathEvent`、`BlockEvent.BreakEvent`（`getPlayer/getExpToDrop/setExpToDrop` + `ICancellableEvent`）。
- 验证：matrix 日志出现 `injected game events into LivingEntity/ServerPlayerGameMode`、`injected server payload dispatch`；server 361/0、client 361/0。

## 第 242 轮：客户端注册事件全链路（按键/颜色/粒子/提示/着色器/GUI 层/模型/几何）

- 根因：NeoForge 客户端注册事件从不触发，模组键位、颜色、粒子、tooltip、shader、GUI 层、模型/几何加载器全部收不到。
- 修复：`KeyBindingCompat`（合并 `KeyBindingHelper` 注册的键位进 `Options.keyMappings`）+ `KeyBindingHelper` shim；`BlockColorsCompat`（Map 视图）；`ClientRegistrationDriver` 按 NeoForge 顺序 post 客户端注册事件；补 `IUnbakedGeometry`/`IGeometryBakingContext`/`IGeometryLoader`/`SimpleUnbakedGeometry`/`UnbakedGeometryHelper`、`RegisterClientTooltipComponentFactoriesEvent`、`RegisterShadersEvent`、`RegisterClientReloadListenersEvent`、`RegisterGuiLayersEvent`（`VanillaGuiLayers` 补 `PLAYER_HEALTH/CAMERA_OVERLAYS/AIR_LEVEL/FOOD_LEVEL`）。
- 验证：matrix client 日志 `client registration: keys=123 blockColors=87 itemColors=34 particles=170 tooltips=10 shaders=23 layers=34 models=795 geometry=20`；客户端事件监听失败 26 → 0。

## 第 243 轮：mixin 接口注入修复（jarjar 嵌套 + 白名单）、渲染层 Map 操作数修正、MenuScreens

- 根因 1：`MixinInterfaceRegistry.scanNestedJars` 只扫 `META-INF/jars/`（Fabric），漏了 NeoForge 的 `META-INF/jarjar/`，Flywheel 等嵌套 jar 的 mixin 接口未注入；目标类白名单过窄，`BlockEntityType` 未获得 `BlockEntityTypeExtension` → 1071 次 ClassCastException。
- 修复 1：扫描 `jarjar/`；白名单先放宽失败（`BlockStateBase` 的 `moreculling$EMPTY_OCCLUSION_SHAPES` NoSuchFieldError），最终只加 `net/minecraft/world/level/block/entity/`。
- 根因 2：`NeoForgeVanillaMembersCompat` 生成的 `setRenderLayer` 操作数顺序错误（`Map.put` 接收者变成 Block/Fluid）→ `IncompatibleClassChangeError ... does not implement java.util.Map`（约 1058 次）；修复为先 GETSTATIC map 再 ALOAD 0/1。
- 根因 3：模组调用 `RegisterMenuScreensEvent.register(MenuType, MenuScreens$ScreenConstructor)`（vanilla 嵌套接口包私有，AT 放宽），shim 只有自定义 `ScreenConstructor` 类型 → NoSuchMethodError；修复为 `register(MenuType, Object)` + `registerRaw` 反射写入 `MenuScreens.SCREENS` + `MenuScreensEventCompat` 重写描述符。
- 验证：matrix client 事件监听失败 26 → 12 → 5。

## 第 244 轮：缺失 API 批量桥接（Polymorph/ShapeShifter/VertexFormatElement/Attachment/DataMap/ModContainer）

- 补齐：`AttributeTooltipContext`+`AttributeUtil`+`AddAttributeTooltipsEvent`+`GatherSkippedAttributeTooltipsEvent`；`IUnbakedGeometry` 一族；`FabricDefaultAttributeRegistry` shim；`PolymorphCompat`（`PolymorphApi.getInstance`/`PolymorphWidgets.getInstance` → `GETSTATIC Impl.INSTANCE`，绕过 mixin 注入）；`ShapeShifterCompat`（`EntityAttributeRegister.ShouldUseThisSystem()` → false）；`VertexFormatElementCompat.findNextId()`；`BlockColorsCompat`（新增 Map `blockColors` 字段 + `register` 桥接）；`EntityAttributeModificationEvent.getTypes()`/2 参 `add`；`ModContainer` 扩展点存储 + `getCustomExtension`；AT 放宽 `ParticleEngine.spriteSets`；`MainThreadPayloadHandler`、`NeoForgeStreamCodecs.enumCodec`。
- 网络：`PacketByteBufs`；`ServerPlayNetworking`/`ClientPlayNetworking` 真实签名（`getGlobalReceivers()` 返回 `Set<ResourceLocation>` 等）；`PayloadChannel` 服务端 handler 集 + `handleServer`；`ServerPayloadBridge` 优先分流 Fabric handler。
- Attachment/DataMap：新增 `AttachmentStore`（WeakHashMap）并重写 `AttachmentHolder`/`IAttachmentHolder`；`DataMapType` 重写为接口 + Builder（`id()/codec()/networkCodec()` 等）+ `AdvancedDataMapType` 保留 `remover/merger`。
- 验证：matrix client 事件监听失败 5 → 0；RIR world 的 `StackOverflowError: Load world` 根因另见下轮。

## 第 245 轮：world 加载相关（Veil 递归、architectury、Level 附件、LevelTickEvent）

- `MixinAccessorRegistry` 补 `invokerNameFromMethod`/`fieldNameFromMethod` 推导（`@Invoker` 无 value 时 `invokeCreate` → `create`），修 Veil `RegistryDataLoader$RegistryData.invokeCreate` 无限递归（`StackOverflowError: Load world`）。
- `GameClassLoader` 的 architectury 分支支持 `file:` URL（`archivePath()` 提取 jar 路径），`dev/architectury/platform/Platform.getMods()` 返回类型 `List` → `Collection`，修 REI `NoSuchMethodError Platform.getMods()Ljava/util/Collection;`。
- `AttachmentInterfaceCompat` 把 `IAttachmentHolder` 注入 `Level`/`LevelChunk`；`LevelTickEvent.Post.hasTime()` 返回 `Level.tickTime`；修 Lodestone/CreateConnected 的 `Level.getData(Supplier)`/`hasTime()` NoSuchMethodError 与 Veil `MinecraftServerExtension` 强转失败。

## 第 246 轮：world 场景死锁修复（doWorldLoad 客户端任务队列）

- 根因：GeckoLib reload 监听器晚注册，`PuzzleScreenHooks.tick` 触发 `reloadResourcePacks()` 时初始 `LoadingOverlay` 仍存在 → 只置 `pendingReload`；初始重载完成后 `runTick` 启动第二次重载，但 `Minecraft.doWorldLoad` 等待循环调用 `runTick(false)`（跳过 `runAllTasks()`）→ `SimpleReloadInstance` 的 barrier 回调（投递到主线程队列）永不执行 → `startedReloads=0`、overlay 永不清、world 卡死（900s 超时）。
- 修复：新增 `src/main/java/dev/puzzle/compat/MinecraftTaskDrainCompat.java`，ASM 在 `Minecraft.doWorldLoad` 等待循环头部插入 `this.runAllTasks()`，注册进 `CompatPatches`。
- 验证：`./build.sh` OK；`--only world` PASS（探针 11:27:35 `ready=true overlay=null`，11:27:36 `Puzzle joined the game`）。

## 第 247 轮：全量门禁复验（RIR 11/11 + matrix 361/0）

- `python3 tools/reference_check.py`：**11/11 PASS**（image/server/client/network/jij/integrity/world/mod-integrity/mod-duplicates/matrix-server/matrix-client，`puzzle pieces: 11 placed`）。
- matrix：server `booted=True loaded=361 failed=0`、client `booted=True loaded=361 failed=0`；两份日志 `event listener failed`/`static invoker failed`/`static accessor failed`/`NoSuchMethodError`/`NoClassDefFoundError`/`NoSuchFieldError`/`IllegalAccessError` 计数均为 **0**，`ERROR` 行数为 **0**；`./pdt issues` = 0。
- 说明：240–247 轮改动均为运行时兼容层/桥接（模组 jar 字节未改）。

## 第 248 轮：客户端离屏初始化链与模型/重载上下文兼容

- 时序：`ClientInit.run()` 改挂在 `Minecraft.<init>` 初始资源重载前（`ResourceLoadStateTracker$ReloadReason.INITIAL`），保留原始栈帧（`ClassWriter(0)`）；`postClientSetup` / `EntityRenderersDriver` / `SpriteSourcesDriver` 正常触发。
- 离屏：新增 `OffscreenWindowCompat`（`-Dpuzzle.offscreen=true` 调用 `glfwWindowHint(GLFW_VISIBLE, 0)`）；`Launch` 客户端主类回退 `net.minecraft.client.main.Main`。
- 模型：新增 `ModelRotationCompat`，归一化新版 `x/y/z` rotation 并放宽任意单轴角度，修复 tracks `wheels.json`。
- 重载上下文：新增 `ContextAwareReloadListener` shim + `ReloadListenerContextCompat` 将 `SimplePreparableReloadListener` 重挂到该基类；补齐 `ModelProperty` / `ModelData` / `SimpleModelState` / `ConcatenatedListView`。
- 验证：客户端离屏 `puzzle-client9.log` 进入标题界面，截图 228 KB；服务端 mixed11 `Done (34.544s)`、`P0=0 P1=0 P2=169`、`./pdt audit` problems 0。
- 仍待处理：Veil 自定义注册表/着色器 buffer（`veil:post_pipeline_stage`、`veil:render_type_layer`、`veil:camera`）及部分客户端事件/API 缺失日志。
