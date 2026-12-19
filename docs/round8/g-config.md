# Round 8 · 阶段 G：资源包/数据包重载监听与 CLIENT/SERVER 配置档

> 工作流：WS-G2（依据 `docs/round7/README.md` §4–§5、`docs/round6/g-config-ci.md` §1.1/§1.2/§3、`docs/adr/0009-forge-family-config-ci.md`）。
> 分支：`p4/r8-g-config`，从基线 `1922352` 检出。

## 1. 范围与现状

阶段 G 遗留两项：

1. **资源重载路径**：probe-resource 原先经探针 jar 类加载器资源流回读数据包条目，未走服务端真实 `ResourceManager` / 数据包重载路径，也未接上 Forge 重载监听触点。
2. **配置档位**：此前只验证了 COMMON 档在专用服务端的落盘回读；CLIENT / SERVER 档、`ModConfigEvent` 回调、档位隔离、重载监听均未回归。

本 lane 在不改动 `platform/.../attachment`、`network` 等其它工作流区域的前提下，补齐上述缺口。

## 2. 实现内容

### 2.1 资源包 / 数据包重载与监听

- **`net.minecraftforge.event.AddReloadListenerEvent`**（forge-shim 新增）：Forge 1.21.1 服务端数据包重载监听器注册事件，实现 `IModBusEvent`；`addListener(...)` 把监听器交给 `ForgeReloadListeners` 收集。
- **`net.minecraftforge.impl.ForgeReloadListeners`**（forge-shim 新增）：
  - 收集经 `AddReloadListenerEvent` 注册的服务端重载监听器；
  - 若存在 `ReloadableResourceManager`（如客户端），走原生 `registerReloadListener` 安装；
  - 提供 `installAndInvokePending(ResourceManager)` 桥接入口：在专用服务端，vanilla 不创建 `ReloadableResourceManager` 包装（专用服务端引导使用 `MultiPackResourceManager`），监听器在服务端资源管线完成后由桥接程序化安装并回调一次；
  - 暴露 `registeredCount()` / `installedCount()` 供探针与自测诊断。
- **`ForgeReloadManagerCompat`**（compat 新增，已在 `CompatPatches` 注册）：挂钩 `ReloadableResourceManager` 构造器，把存活的管理器 attach 到收集器（与既有 `ReloadManagerCompat` 同构；专用服务端该包装类不加载，此挂钩为客户端路径保留）。
- **事件触发窗口**：`ForgeLifecycleDriver` 在 `FMLCommonSetupEvent` 之后、`InterModEnqueueEvent` 之前向每个 Forge mod bus 投递 `AddReloadListenerEvent`；晚加载容器（`fireLate`）在 common setup 之后同样投递一次。
- **探针侧**：probe-resource 经 `AddReloadListenerEvent` 注册服务端重载监听器；在 `MinecraftForge.EVENT_BUS` 的 `ServerStartedEvent` 上调用 `installAndInvokePending(server.getResourceManager())`，回调内按 `ResourceLocation probe-resource:probe.json` 从真实管理器定位条目并打印 namespace / path / 字节数 / packType / source。管理器未命中时回退探针 jar 类加载器条目，并显式标注 `source=classloader-fallback`，不把回退冒充成管理器命中。
- **客户端资源包（CLIENT_RESOURCES）**：探针同时经既有 `RegisterClientReloadListenersEvent` 注册客户端重载监听器；专用服务端不触发该事件，客户端路径在本环境无回归运行（见 §5 限制）。
- **mod jar 装入服务端数据包仓库**：`PuzzleModPacks.install` 原先仅在 `puzzle.side=client` 时把 mod jar 装入资源包仓库；本 lane 解除该侧限制，使专用服务端数据包仓库也登记 mod jar（保留显式关闭开关 `-Dpuzzle.packs=false`）。`JarPackResources` 默认暴露 `SERVER_DATA` 条目，可用 `-Dpuzzle.packs.data.disabled=true` 关闭。

### 2.2 CLIENT / SERVER 配置档

- **三份独立 `ForgeConfigSpec`**：probe-resource 注册 COMMON / CLIENT / SERVER 三份 spec，分别落盘 `config/probe-resource-common.toml`、`probe-resource-client.toml`、`probe-resource-server.toml`。
- **独立加载 / 纠偏 / 落盘 / 回读**：`ForgeConfigRegistry` 把原 `loadEntry` 拆为 `applyEntry`（NightConfig 读取 → 校验纠偏 → `acceptConfig` → `afterReload` → 落盘）；新增 `reloadRegistered(modId, type)` 对已加载档重新读取并投递 `ModConfigEvent.Reloading`；新增 `loadedConfigs(modId)` 输出本侧实际加载的档位快照，供探针 / 自测断言隔离。
- **`ModConfigEvent` 回调**：加载完成投递 `Loading`，重加载投递 `Reloading`；事件经 mod bus 按档位与 mod 触发，并把 `ModConfig` 记录到 `ModContainer.addConfig`（既有去重）。
- **档位隔离（真实 Forge 语义）**：
  - 专用服务端：加载 COMMON + SERVER，跳过 CLIENT；
  - 客户端：加载 COMMON + CLIENT，跳过 SERVER；
  - 跳过的档位在日志显式标注 `skipped on <side>`，其 spec 读取回退到声明默认值。
- **探针证据**：`FMLCommonSetupEvent` 监听器打印三档实时值；对 COMMON 做一次写-存-清缓存-回读往返；触发一次 SERVER 档重加载以证明 `Reloading` 回调。

## 3. 自测

新增 `tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java`（未挂 `tools/kernel_gate.sh`，按要求在报告给出命令）：

- spec 构建 / 注册 / 加载：默认值回读、TOML 落盘存在；
- 档位隔离：专用服务端加载 COMMON + SERVER，CLIENT 被跳过；
- 重加载路径：已激活 SERVER 档可重加载；被跳过的 CLIENT 档不可重加载；写-存-回读往返与二次重载保留持久值；
- 事件面：`Loading` / `Reloading` 暴露的 `ModConfig` 含 type / modId / fileName；
- 档位枚举后缀：`common` / `client` / `server` / `startup`。

**手动命令**（与 gate 同类路径解析）：

```bash
"$PUZZLE_JAVA_HOME/bin/java" -cp "build/classes;libs/*;run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
  tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java
```

## 4. 实测基线（本 worktree）

| 命令 | 结果 |
| --- | --- |
| `./build.sh` | EXIT 0，`build/puzzle.jar` 产出，8 个探针 demo mod 打包 |
| `./tools/kernel_gate.sh` | EXIT 0，总 checks 468，failures 0（round7 基线 468 / 0 未回归） |
| `py -3 tools/conformance.py build` | compiled=8 skipped=0 |
| `py -3 tools/conformance.py run --timeout 120 --port 27103` | run: pass (ok)，服务端启动到 `Done` |
| `py -3 tools/conformance.py verify` | pass=8 skip=0 fail=0 total=8（8/8 PASS） |
| `PlatformForgeFamilyConfigSelfTest` | 22 passed, 0 failed |

### 4.1 probe-resource 关键证据行（取自 `conformance/run.log`）

```
[probe-resource] constructed
[probe-resource] config event=Loading type=COMMON mod=probe-resource file=probe-resource-common.toml
[Puzzle] config probe-resource-client.toml (CLIENT) skipped on server
[probe-resource] config event=Loading type=SERVER mod=probe-resource file=probe-resource-server.toml
[probe-resource] config common enabled=true ticksPerSecond=21
[probe-resource] config client showOverlay=true clientVolume=0.5
[probe-resource] config server maxProbes=4 announceJoin=true
[probe-resource] config roundtrip ticksPerSecond=22
[probe-resource] config event=Reloading type=SERVER mod=probe-resource file=probe-resource-server.toml
[probe-resource] config server reloadTriggered=true maxProbes=4
[13:13:43] [Puzzle] mod resource packs loaded: 8 pack(s)
[13:13:43] Found new data pack puzzle/probe-resource.jar, loading it automatically
[13:13:51] [probe-resource] manager reload #1 probe=probe-resource bytes=200 path=data/probe-resource/probe.json packType=SERVER_DATA location=probe-resource:probe.json source=ResourceManager
```

## 5. 诚实限制

1. **SERVER → CLIENT 配置同步未实现**：真实 Forge 会把专用服务端 SERVER 配置同步到客户端；本 lane 未触碰 `network` 工作流区域，跨端同步留待网络 lane 覆盖。
2. **专用服务端无 `ReloadableResourceManager` 包装**：vanilla 1.21.1 专用服务端引导使用 `MultiPackResourceManager`，不创建持有监听器列表的 `ReloadableResourceManager`；服务端监听器由 `ServerStartedEvent` 桥接在资源管线完成后程序化安装并回调一次，并非 vanilla reload 管线自动调用。
3. **`/reload` 命令未程序化触发**：本 lane 仅证明启动重载 + 桥接触发的一次监听器回调；命令式重载（`/reload`）与二次以上重载链路未在本环境回归。
4. **CLIENT_RESOURCES 路径无客户端运行回归**：探针注册了客户端重载监听器，但本环境只启动专用服务端，客户端资源包定位路径未在真实客户端验证。
5. **回退路径**：若管理器未命中数据包条目，探针回退类加载器读取并标注 `source=classloader-fallback`；本次 conformance 运行管理器命中（`source=ResourceManager`）。

## 6. 共享文件交集与合并注意点

| 文件 | 性质 | 增量说明 |
| --- | --- | --- |
| `forge-shim/.../fml/event/lifecycle/ForgeLifecycleDriver.java` | 共享（任务要求最小增量） | 仅新增 1 个 import 与两处 `AddReloadListenerEvent` 投递（`fire` 主链路 + `fireLate` 晚加载容器）；未改动既有事件顺序与回调签名。 |
| `src/main/java/dev/puzzle/compat/CompatPatches.java` | 共享 | 仅在补丁清单中注册 `ForgeReloadManagerCompat`，未改动既有补丁。 |
| `neoforge-shim/.../client/PuzzleModPacks.java` | 共享（neoforge-shim） | 解除 install 的 `puzzle.side=client` 单侧限制；保留 `-Dpuzzle.packs=false` 显式关闭开关。 |
| `neoforge-shim/.../client/JarPackResources.java` | 共享（neoforge-shim） | `SERVER_DATA` 默认暴露；可用 `-Dpuzzle.packs.data.disabled=true` 关闭。注意：旧文档记载 95-mod 全量服务端曾在数据包解析阶段崩溃，全量回归前需复核该默认开关对既有模组的影响。 |
| `conformance/report.json` | 生成产物 | 每次 run / verify 重写，含易变时间戳与对象地址；本 lane 未提交该文件，按约定由主代理整合时统一更新矩阵报告。 |

**新增文件**：

- `forge-shim/src/net/minecraftforge/event/AddReloadListenerEvent.java`
- `forge-shim/src/net/minecraftforge/impl/ForgeReloadListeners.java`
- `src/main/java/dev/puzzle/compat/ForgeReloadManagerCompat.java`
- `tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java`

**未改动**：`tools/kernel_gate.sh`、`tools/conformance.py`、`docs/round6/*`、`docs/round7/*`、`docs/HANDOVER.md`、`docs/FORGE_COMPAT.md`、`docs/COMPAT_SWITCHES.md`、`conformance/matrix-report.json`，以及 `platform/.../attachment`、`network` 区域。
