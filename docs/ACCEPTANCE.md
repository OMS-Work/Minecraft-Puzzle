# 验收报告（Minecraft Puzzle 0.1.0）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

环境：macOS (arm64)、JDK 21、Minecraft 1.21.1、无 NeoForge/Fabric 运行时。

## 1. 专用服务端启动

```bash
./build.sh
./puzzle --game-dir run-test --mods run-test/mods --accept-eula -- --nogui
```

预期：
- 首次运行去混淆原版 jar（约 4–8 秒），之后走缓存；
- `Done (x.xxs)! For help, type "help"`；
- 进程可用 SIGTERM 干净停止。

实测：`Done (1.03s)`（世界已存在时 0.9–1.0s）。

## 2. PulMod 原生模组 + Mixin

`demo.PulMod`（PulMod 原生格式）、`mixindemo.PulMod`（注入 `MinecraftServer.tickServer`）：

```
[Puzzle] mixin ready (N config(s), side server)
[mixin/INFO] Mixing MinecraftServerMixin ... into net.minecraft.server.MinecraftServer
[Puzzle] mixin hook: MinecraftServer.tickServer reached 100 ticks
```

## 3. Fabric 模组

`appleskin.jar`（真实模组 3.0.6，Fabric 格式）：

```
[Puzzle] remapped Fabric mod appleskin.jar -> ...
[Puzzle] loading AppleSkin 3.0.6+mc1.21 (appleskin, Fabric)
[Puzzle] initialised appleskin in 69 ms
```

其 3 个 mixin 配置被加载并应用，`refmap` 已剥离，0 注入错误。

## 4. Fabric API：生命周期事件

`fabdemo.jar`（Fabric 格式，仅用 loader + lifecycle API）：

```
[FabDemo] initialised
[FabDemo] SERVER_STARTED fired
[FabDemo] END_SERVER_TICK 100
[FabDemo] END_SERVER_TICK 200
```

实现方式：内部 mixin 注入 `MinecraftServer.tickServer`，扇出到
`ServerLifecycleEvents.SERVER_STARTED` 与 `ServerTickEvents.END_SERVER_TICK`。

## 4.5 NeoForge 模组（加载 + 事件）

`neodemo.jar`（NeoForge 格式，`@Mod` + `DeferredRegister` + `ServerStartedEvent`）：

```
[Puzzle] NeoForge mod neodemo -> net.neodemo.NeoDemo
[Puzzle] registry entry queued: neodemo:puzzle_test_item
[NeoDemo] constructed
[NeoDemo] server started: DedicatedServer
Done (1.028s)
```

- 已支持：`neoforge.mods.toml` 解析、`@Mod` 类定位、构造注入 `IEventBus`、
  `NeoForge.EVENT_BUS` + `ServerStartedEvent`。
- **已支持真正的注册表写入**：注入 `BuiltInRegistries.bootStrap()` 头部，在冻结前 flush 队列，
  物品真实进入 `BuiltInRegistries.ITEM`（日志 `registered neodemo:puzzle_test_item`）。

## 4.6 客户端启动

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home
./puzzle --target client --game-dir run-client --mods run-client/mods
```

实测（macOS arm64，JDK 21）：

```
[Render thread/INFO]: Setting user: Puzzle
[Render thread/INFO]: Backend library: LWJGL version 3.3.3+5
[Render thread/INFO]: OpenAL initialized on device ...
[Render thread/INFO]: Sound engine started
[Render thread/INFO]: Created: 1024x512x4 minecraft:textures/atlas/blocks.png-atlas
```

- 资源索引 `17`、natives（`lwjgl-...-natives-macos-arm64`）由启动器自动解析并解压。
- macOS 必须 `-XstartOnFirstThread`：Minecraft Puzzle 在客户端目标下自动追加。
- 客户端进程进入主菜单后保持运行，需手动结束。

## 4.7 内嵌 jar（JiJ）

Fabric 模组常把依赖打进 `META-INF/jars/`。Minecraft Puzzle 会递归发现、解包并再次走适配器链：

```
mod: appleskin | fabric
mod: cloth-config | fabric
mod: cloth-basic-math | fabric
JIJ CHECK PASSED
```

## 4.8 客户端带模组

```
[Puzzle] Puzzle 0.1.0 | 5 mod(s) | client
[Puzzle] mixin ready (4 config(s), side client)
[Puzzle] initialised appleskin in 45 ms
[FabDemo] initialised
[Render thread/INFO]: Sound engine started
[Render thread/INFO]: Created: 1024x512x4 minecraft:textures/atlas/blocks.png-atlas
```

- 5 个模组（含嵌套 jar）在客户端加载并重映射，mixin 配置就绪，进程进入主菜单且**无崩溃**。
- 已补：`FabricLoader.getEntrypointContainers` / `EntrypointContainer` / `ModContainer` / `ModMetadata`，
  AppleSkin 的 client 入口点现在可以执行；`class::method`（静态无参）入口点已支持。
- 已知缺口：带参数的 `class::method` 入口点、`ClientPlayNetworking` 仍为空实现。
- 失败隔离依旧生效：入口点异常只记录该模组失败，客户端继续运行。

## 4.9 Fabric registry

```
[FabDemo] registered fabric_item directly
[Puzzle] registered neodemo:puzzle_test_item
Done (1.006s)
```

模组初始化被延后到 `BuiltInRegistries.bootStrap()` 内部执行，因此 Fabric 的
`Registry.register(...)`（以及 `new Item(...)` 触发的注册表访问）都落在
"已 bootstrap、未冻结"的窗口里，直接生效。

## 5. 失败隔离

- 单个模组入口点抛异常：记录并以 `ModLoadingException` 之外的方式隔离，其余模组继续。
- Mixin 应用失败：记录 `mixin failed on X, loading untransformed`，类以未转换形式加载，游戏继续。
- 适配器无法识别的 jar：只在日志里记一条，不影响启动。

## 6. 性能

| 指标 | 实测 |
|---|---|
| 去混淆 8269 类（首次 / 缓存） | 4–8 s / 跳过 |
| 模组发现 + Fabric 重映射（热缓存） | 23–50 ms |
| 类索引 | ~8.3k 类 |
| 进入 Bootstrap → 调用游戏主类 | 113–280 ms |
| 服务端 Done | 0.9–1.1 s |

## 7. 已知限制（未满足验收的部分）

| 项 | 说明 |
|---|---|
| Fabric API 网络 | ✅ 端到端验证：客户端连接 → 服务端发送 → 客户端收到（`received payload: hello from the server`） |
| Fabric registry / 更多模块 | 未实现（模组初始化早于 bootstrap，需调整初始化顺序或给注册表打补丁） |
| NeoForge 模组 | 仅识别并给出原因，未加载 |
| Forge 模组 | 同上 |
| 客户端启动 | 代码路径存在，未验证 |
| 内嵌 jar（JiJ） | ✅ 已支持（≤2 层） |
| 访问转换（AW/AT） | 未实现 |

## 8. 复现命令

```bash
./build.sh
./puzzle --game-dir run-test --mods run-test/mods --accept-eula -- --nogui
# 另开终端：
grep -E "Done|FabDemo|mixin hook|initialised appleskin" run-test/logs/latest.log
```

## 9. 自动化回归（Reference Image）

```bash
./check.sh
# [reference] server: PASS / client: PASS / network: PASS / jij: PASS / integrity: PASS
# [reference] 5/5 passed
```

从干净构建（`rm -rf build`）开始跑通全部 5 个场景；机制说明见
[docs/REFERENCE.md](REFERENCE.md)。

## 10. 兼容性体检（离线）

`tools/compat_scan.py` 对 92 个 jar 的 NeoForge 整合包扫描结果：86 NeoForge / 5 Fabric / 1 未知，
仅 6 个 jar 无缺失 API 引用。**"任意 mod 都能跑"不成立**，量化差距与提升顺序见
[docs/COMPATIBILITY.md](COMPATIBILITY.md)。


## 11. 黄金截图（Reference Image）

`image` 场景让客户端进入固定的 `ReferenceScreen` 并截图，与 `reference/images/scene.png` 比对：

```
IMAGE PASS image 1708x960 vs 1708x960, mean diff 0.00% (threshold 1.00%)
```

两次独立运行的差异为 0.00%；配合行为日志，构成"行为 + 画面"双层回归检查。
此外修复了客户端 `--assetsDir` / `--assetIndex` 被参数过滤器误删导致的背景资源缺失问题。
