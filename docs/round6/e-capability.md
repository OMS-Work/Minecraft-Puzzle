# 阶段 E：capability / 附件（AttachmentService + Forge 能力契约）

- 分支：`p4/e-capability`（基线 `forge-compat-p4-stage-bch` 440e676）
- 日期：2026-12-19
- 范围：family 层附件底层抽象；forge-shim 最小真实能力契约；`probe-capability` 探针；独立自测
- 依据：《Forge 块路线纠正与重构方案》§3.5 / §4.1；[ADR-0003](../adr/0003-platform-forge-family.md) 阶段 E；[ADR-0007](../adr/0007-forge-family-attachment.md)

> **round7 注记（2026-12-19，WS-2）**：本文件 §4 诚实限制第 1 条所述「对象创建钩子未补丁」已在 round7 阶段 E 补齐——Entity / BlockEntity / ItemStack / Level 构造尾部经 `CapabilityAttachBridge` 投递 `AttachCapabilitiesEvent`，并提供对象级 resolver；详见 [../round7/e-creation-hooks.md](../round7/e-creation-hooks.md) 与 ADR-0007 §6。失效摘除、序列化/网络同步、泛型事件过滤等限制仍未解除，沿用本文件 §4 与 round7 文档 §4。

## 1. 设计

### 1.1 分层

| 层 | 落点 | 职责 |
|---|---|---|
| family 底层抽象 | `dev.puzzle.platform.forge.family.attachment.AttachmentService` | 按 **owner + key** 挂载/查询/移除附件；线程安全；不可变快照；可选移除回调；owner 弱引用；不绑定任何 Forge/NeoForge/原版类型，不 `defineClass` |
| forge-shim 能力契约 | `net.minecraftforge.common.capabilities.*`、`net.minecraftforge.common.util.LazyOptional` | `Capability<T>` / `CapabilityToken<T>` / `CapabilityManager` 注册表；`ICapabilityProvider#getCapability(Capability, Direction)`；`RegisterCapabilitiesEvent` 生命周期事件 |
| 事件接线 | `net.minecraftforge.event.AttachCapabilitiesEvent` | `addCapability` 镜像进入 `AttachmentService.global()`；`getCapability` 在已挂载 provider 链上按 token 解析 |

### 1.2 数据流

1. **注册**：FML 生命周期在 `FMLCommonSetupEvent` 之前，向每个 mod bus 投递 `RegisterCapabilitiesEvent`；mod 调 `event.register(...)` 把 `Capability` 句柄登记进 `CapabilityManager`（name → capability、token → capability 两份索引，返回不可变快照）。
2. **挂载**：`AttachCapabilitiesEvent#addCapability(ResourceLocation, ICapabilityProvider)` 先记入事件自身的不可变视图，再镜像到 `AttachmentService`（owner = 被构造对象，key = 能力命名标识）。
3. **解析**：`AttachCapabilitiesEvent#getCapability(Capability, Direction)` 遍历已挂载 provider，首个 present 的 `LazyOptional` 胜出；`CapabilityManager.resolve(...)` 为单 provider 解析helper。
4. **移除**：替换条目或显式 `remove` 时触发被移除条目的回调；回调异常被隔离，不破坏存储。owner 被回收后其附件条目随之清除（弱键）。

### 1.3 与 ADR-0003 阶段 E 对应

- ✅ capability 落到 `AttachmentService` 抽象之上；`RegisterCapabilitiesEvent` 接 mod bus。
- ✅ 探针 `probe-capability` 走通 挂载 → 存储 → 按 token 解析，并打印证据。

## 2. 接入点（文件清单）

### 新增

| 文件 | 职责 |
|---|---|
| `src/main/java/dev/puzzle/platform/forge/family/attachment/AttachmentService.java` | family 附件服务：`attach/get/has/remove/entries/snapshot/clear/ownerCount`；`Entry` 不可变记录；全局单例 `global()`；并发安全；弱键 |
| `forge-shim/src/net/minecraftforge/common/capabilities/CapabilityToken.java` | 能力类型 token（不可变身份句柄，持实例类型 `Class<T>`） |
| `forge-shim/src/net/minecraftforge/common/capabilities/Capability.java` | 已注册能力句柄：name / token / 默认实例 / provider；按 token 身份判等 |
| `forge-shim/src/net/minecraftforge/common/capabilities/CapabilityManager.java` | 注册表：`register / byName / byToken / registered / resolve`；线程安全；快照不可变 |
| `forge-shim/src/net/minecraftforge/common/capabilities/RegisterCapabilitiesEvent.java` | mod bus 生命周期事件（继承 `ModLifecycleEvent`）；`register(...)` 委托 `CapabilityManager` 并返回句柄；`registered()` 快照 |
| `forge-shim/src/net/minecraftforge/common/util/LazyOptional.java` | 最小 `LazyOptional<T>`：`of / empty / resolve / isPresent / ifPresent / orElse / map / cast / invalidate` |
| `tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java` | 独立自测（单文件源码模式，`X passed, Y failed`，失败退出码 1） |

### 修改

| 文件 | 改动 |
|---|---|
| `forge-shim/src/net/minecraftforge/common/capabilities/ICapabilityProvider.java` | 由标记接口演进为带默认 `getCapability(Capability<T>, Direction)`（返回空 `LazyOptional`）；保持旧默认兼容 |
| `forge-shim/src/net/minecraftforge/event/AttachCapabilitiesEvent.java` | `addCapability` 镜像 `AttachmentService`；新增 `getCapability(Capability, Direction)` 解析；Javadoc 更新阶段 E 接线与诚实限制 |
| `forge-shim/src/net/minecraftforge/fml/event/lifecycle/ForgeLifecycleDriver.java` | `fire()` / `fireLate()` 在 common setup 前投递 `RegisterCapabilitiesEvent`（复用既有 `postEach` / `postOne`） |
| `conformance/tier-a/probe-capability/src/dev/puzzle/conformance/capability/ProbeCapability.java` | mod bus 注册能力 token；game bus 挂载 provider；合成 owner 走 attach→存储→解析并打印证据 |
| `conformance/tier-a/probe-capability/probe.json` | 状态/契约/阻塞项/期望日志更新为阶段 E 实测口径 |

## 3. 验证命令与关键输出

环境变量（Windows，Git Bash）：

```bash
export PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10
export PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"
export PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"
```

### 3.1 全量构建

```bash
./build.sh
```

- 退出码：**0**（`BUILD_EXIT=0`）；仅既有 `Unsafe` 预览 API 告警，无新增编译错误。

### 3.2 内核门禁（既有自测，未改动共享文件）

```bash
./tools/kernel_gate.sh
```

- 退出码：**0**（`GATE_EXIT=0`）；边界 I1/I2 PASS；`[platform-forge-family] 160 passed, 0 failed`。

### 3.3 新增独立自测

```bash
java -cp "build/classes;libs/*;run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
  tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java
```

- 退出码：**0**（`SELFTEST_EXIT=0`）；`[platform-forge-family-attachment] 58 passed, 0 failed`。
- 覆盖：AttachmentService 挂载/查询/移除/快照/不可变/回调/owner 隔离/参数校验/并发冒烟/全局单例；LazyOptional 全表面；CapabilityManager 注册/按名按 token 查找/快照/解析；`RegisterCapabilitiesEvent` 委托与 `IModBusEvent` 归属；`AttachCapabilitiesEvent` 结构表面。

### 3.4 探针编译打包

```bash
py tools/conformance.py build --probe probe-capability
```

- 退出码：**0**；`[conformance] probe-capability: compiled`；产物 `conformance/build/mods/probe-capability.jar`（含 `ProbeCapability` + `ProbeImpl` + `ProbeProvider` + `META-INF/mods.toml`）。

### 3.5 服务端烟测（6 模组 + BoxLib + 探针）

```bash
bash run_smoke_e.sh
```

- 退出码：**124**（`timeout 45` 超时终止，预期）；`ERROR_COUNT=0`；`Done (1.511s)! For help, type "help"`。
- 探针证据（日志关键行）：

```
[probe-capability] constructed
[probe-capability] capability registered: probe-capability:probe token=CapabilityToken[dev.puzzle.conformance.capability.ProbeCapability$ProbeImpl]
[probe-capability] attached keys=[probe-capability:probe]
[probe-capability] attachment snapshot keys=[probe-capability:probe]
[probe-capability] resolve present=true instance=ProbeImpl[probe]
[Puzzle] fired forge lifecycle events (server)
```

> 备注：本机 25565 端口被遗留 java 进程占用，烟测临时改用 25599 端口（`server.properties` 已还原）；该端口冲突与本波次改动无关。

## 4. 诚实限制

1. **对象创建钩子未补丁**：实体 / 方块实体 / 物品栈 / 关卡构造路径尚未投递 `AttachCapabilitiesEvent`；探针用合成 owner 直接走事件/API 契约，不代表真实构造时序已接通。
2. **失效摘除未接**：对象失效时能力 dispatcher 的摘除、`LazyOptional.invalidate()` 与附件回调的完整生命周期未接真实路径；当前回调在替换/显式移除时触发。
3. **存储为内存映射**：未实现 Forge 真实 `CapabilityStorage`、能力序列化与网络同步；附件只在运行期存在于 `AttachmentService`。
4. **未对齐 NeoForge attachment**：NeoForge 侧 `AttachmentType` / attachment-data 桥本轮未改，后续阶段再对齐同一抽象。
5. **事件派发顺序**：`RegisterCapabilitiesEvent` 安排在 common setup 之前；与真实 Forge 各注册窗口的精确时序差异待 Tier B 回归校准。

## 5. 集成注意（合并点）

- 本波次**未修改** `RegistryService` / `FamilyRuntime` / `EventBus` / `DualBus` / 既有 `PlatformForgeFamilySelfTest.java` / `kernel_gate.sh`；新代码集中在新包 `family.attachment` 与 shim capability 包。
- 若并行分支也在 `net.minecraftforge.common.capabilities` 下新增同名类型（`Capability` / `CapabilityManager` 等），合并时以本分支契约为准；`ICapabilityProvider` 由标记接口演进为带默认方法，旧实现不受影响。
- 新自测**尚未挂进** `kernel_gate.sh`（按要求不改共享门禁）；后续把 `PlatformForgeFamilyAttachmentSelfTest.java` 加入门禁列表即可。
- `build_verify_conf/` 为 conformance 私有编译产物，`conformance/build/` 为探针产物，均不入库；`run-test/`、`*.log` 已被 `.gitignore` 排除。
