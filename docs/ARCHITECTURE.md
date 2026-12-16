# 架构

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

## 两阶段启动

| 阶段 | 进程 | 职责 |
|---|---|---|
| 一 | 系统 JVM（`dev.puzzle.launch.Launch`） | 解析安装、补库、去混淆、缓存、启动子进程 |
| 二 | 游戏 JVM（`dev.puzzle.boot.Bootstrap`） | 类加载器、模组、生命周期、调用游戏主类 |

拆成两个进程换来三件事：可靠的工作目录、独立的 JVM 参数、以及"加载器代码不污染游戏类空间"。

## 阶段一：安装准备

`MinecraftInstall.resolve(meta, cache, version)`：

1. 读 `meta/versions/<ver>/<ver>.json`；
2. 遍历 `libraries`，应用 `rules`（osx/windows/linux），定位 `meta/libraries/<path>`，
   缺失则从 `libraries.minecraft.net` 下载到 `<gameDir>/.puzzle/libraries/`（不写用户启动器目录）；
3. 客户端目标额外解压 natives 到 `.puzzle/natives/`；
4. 从 `downloads.client_mappings` 取 Mojang 映射，缓存到 `.puzzle/mappings/`。

`GameRemapper.ensure(...)`：

5. 把 proguard 映射转成 tiny v2（`official → named`）；tiny-remapper 只吃 tiny；
6. `TinyRemapper` 读取"输入 jar + 库 classpath"，做**继承关系修复**后输出；
7. 用输入 jar 的大小/mtime/版本号做摘要，命中缓存就直接复用；
8. 剥掉 `META-INF/*.SF|*.DSA|*.RSA|*.EC` 并重写 `MANIFEST.MF` —— 否则 JVM 的 `JarVerifier`
   会以 `SHA-384 digest error` 拒绝加载被改写过的类（这是实际踩到的坑）；
9. 抽出 `log4j2.xml`，通过 `-Dlog4j.configurationFile` 传给子 JVM。

## 阶段二：类加载

`GameClassLoader` 的规则只有一条：**类名在"本地集合"里就子优先，否则父优先**。

- 本地集合 = 游戏 jar 的所有条目 + 所有模组 jar 的所有条目；
- 父加载器 = 系统类加载器（加载器 API、ASM、log4j、netty、guava…）。

这样做的好处是不会因为 `com.mojang.*` 这种前缀把库类也抢过来。代价是启动时扫一遍 jar 条目（毫秒级）。

## 模组模型

Puzzle 的原生模组格式叫 **PulMod**，归档扩展名 `.PulMod`（兼容旧 `.jar`），
元数据文件为 `META-INF/puzzle.mod.json`。

```
mods/*.jar
  META-INF/puzzle.mod.json   ← PulMod 元数据
  dev/example/MyMod.class      ← 入口点
```

`ModScanner` 读取元数据，按 `depends` 做拓扑排序（`minecraft` / `puzzle` 是隐式依赖），
`ModLoaderImpl` 逐个实例化入口点并调用 `onInitialize()`。

失败隔离：单个模组初始化抛异常只记录日志并继续；不会因此阻止游戏启动。

## 生命周期

```
Puzzle.setLoader(loader)
  → 每个模组 onInitialize()
  → GameStartingEvent(mainClass, target)
  → 反射调用游戏主类
```

## 为什么不用 `-javaagent`

隐式拦截 `ClassLoader.defineClass` 对调试和错误归因都不友好，而且要处理被引导类加载器提前加载的类。
显式构造一个 `URLClassLoader` 并把游戏 jar 放进去，行为可预测得多。

## 下一步的接入点

- **Mixin**：在调用游戏主类**之前**初始化 SpongePowered Mixin，把 `GameClassLoader` 作为
  `MixinService` 的类提供者；模组元数据里声明 `mixins` 列表。
- **Fabric 适配**：`ModScanner` 认 `fabric.mod.json`；入口点适配器调用 `ModInitializer`；
  类加载前把 jar 从 intermediary 重映射到 Mojmap（上一代原型 `PolyLoader` 里的
  `MappingSet` / `Refmap` / `MixinFixer` 可以直接搬过来）。
- **Forge 适配**：需要重新实现 `net.minecraftforge.*` 的 API 表面，属于另一个量级的项目，
  详见旧原型的可行性分析。


---

# 适配器层（0.1.0 新增）

## 契约

```java
public interface ModAdapter {
    Platform platform();                                  // PUZZLE / FABRIC / NEOFORGE / FORGE
    boolean matches(Path jar);                            // 只看元数据文件是否存在
    ModDescriptor read(Path jar, AdapterContext ctx);     // 解析 + 准备（可重映射）
}
```

`ModDescriptor` 是内核唯一认识的模组表示：

```java
record ModDescriptor(String id, String version, String name, Platform platform, Path jar,
                     Map<String, List<String>> entrypoints, Map<String, String> depends,
                     List<String> mixins, List<String> warnings)
```

`jar` 指向**已经可以直接进类路径**的文件。适配器可以在这一步做任何事（重映射、解包、补文件），
内核不关心过程，只消费结果。

## 注册与并行

`AdapterRegistry` 按 `Native → Fabric → NeoForge → Forge` 顺序尝试。准备阶段跑在
`min(4, cores-1)` 的线程池里；结果按磁盘顺序回收，日志稳定。

`UnsupportedPlatformException` 有特殊语义：说明"这个 jar 我认识，但它的 API 层还没实现"，
注册表把它变成一条 note，**不再继续尝试后面的适配器**（否则 Forge 的 jar 会被当成"未知格式"）。

## Fabric 适配器

三步：

1. **组合映射**：Fabric intermediary tiny（official ↔ intermediary）+ Mojang proguard（official → named）
   合成一份 tiny v2（`intermediary → named`）。描述符统一转到 intermediary 空间，因为 tiny 要求
   描述符属于源命名空间。
2. **重映射**：tiny-remapper，`readClassPath(去混淆后的游戏 jar)` —— 这一步让继承/override 被正确修复，
   比手写 ASM 直译可靠。
3. **缓存**：`sha1(源 jar) + tiny 文件大小` 作为键，命中直接返回。

产物仍然保留 `fabric.mod.json`，所以适配器读的是"原始元数据、重映射后的类"。

## 为什么 API 层必须按生态分开

同一句 `Registry.register(...)`，在三个生态里对应三套完全不同的实现：

| 生态 | 注册入口 | 事件 | 网络 |
|---|---|---|---|
| Minecraft Puzzle | 自己的 `Loader` | 自己的 `EventBus` | 未实现 |
| Fabric | `Registry` + Fabric API | `ServerTickEvents` 等 | `PayloadTypeRegistry` |
| NeoForge | `DeferredRegister` | `IEventBus` | `RegisterPayloadHandlersEvent` |
| Forge | `DeferredRegister` + `EventBus` | `@SubscribeEvent` | `SimpleChannel` |

把它们塞进同一个适配器只会得到一个互相打架的怪物。所以每个生态一个适配器、一套 shim 包，
由内核统一调度；缺哪个模块，就只有那个生态的模组受影响。

## 失败隔离

```
适配器 read() 抛错         → 该 jar 记为失败，其他 jar 继续
入口点构造/初始化抛错      → 该模组记为失败，其他模组继续，游戏照常启动
```
