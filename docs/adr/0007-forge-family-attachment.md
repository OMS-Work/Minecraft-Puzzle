# ADR-0007：Forge family AttachmentService 与 capability 契约（P4 阶段 E）

- 状态：已接受（2026-12-19，P4 阶段 E）
- 适用范围：`src/main/java/dev/puzzle/platform/forge/family/attachment/**`；`forge-shim/src/net/minecraftforge/common/capabilities/**`、`forge-shim/src/net/minecraftforge/common/util/LazyOptional.java`；`forge-shim/src/net/minecraftforge/event/AttachCapabilitiesEvent.java`；`conformance/tier-a/probe-capability/**`；`tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java`
- 依据：《Forge 块路线纠正与重构方案》§3.5 / §4.1；[ADR-0003](0003-platform-forge-family.md) 阶段 E；[ADR-0004](0004-forge-family-dispatch-and-access.md) 双总线/生命周期派发基础
- 关联：[ADR-0001](0001-kernel-invariants.md) I1 内核零平台/原版类型、I4 平台总线由适配器自实现

## 1. 背景

ADR-0003 阶段 E 要求：capability 落到一个平台无关的附件抽象之上，`RegisterCapabilitiesEvent` 接 mod bus。落地前的现状：

- `ICapabilityProvider` 只是空标记接口，没有 `getCapability` 解析路径；
- `AttachCapabilitiesEvent` 收集 provider 到不可变视图，但不接任何后端存储；
- Forge 侧没有 `Capability` / `CapabilityToken` / `CapabilityManager` 注册表，能力句柄无法按类型或名称查找；
- family 层尚无附件原语，后续 NeoForge attachment 桥缺少可对齐的共享抽象。

方案 §3.5 要求 family 层不出现 `net.minecraft.*` / `net.minecraftforge.*` / `net.neoforged.*` 编译期依赖，也不调用 `defineClass`。

## 2. 决策

### 2.1 family 层：`AttachmentService` 为底层抽象

- 键模型：**owner + key**；owner 为被挂载对象，key 为能力命名标识（约定 `modid:capability`）。
- 存储：`WeakHashMap<Object, Map<String, Stored>>`，owner 弱引用，被回收后条目随之清除；所有读写在同一内部锁内完成。
- 快照：`entries(owner)` / `snapshot(owner)` 返回不可变副本；调用方无法反向修改内部表。
- 回调：挂载时可选注册移除回调；替换条目、显式移除、清空 owner 时触发被移除条目的回调；回调抛出的异常被隔离并打印，不中断存储操作。
- 零平台约束：源码仅依赖 `java.util` / `java.util.function`；不做类加载、不 `defineClass`；不感知 Forge/NeoForge/原版类型。
- 全局实例：`AttachmentService.global()` 供 shim 层接线；同时保留公开构造器，便于自测与未来多实例。

### 2.2 shim 层：最小真实能力契约（1.21.1 形状）

| 类型 | 决策 |
|---|---|
| `CapabilityToken<T>` | 不可变身份句柄，持实例类型 `Class<T>`；能力按 token 身份判等，而非类相等 |
| `Capability<T>` | 已注册句柄：name / token / 可选默认实例 / provider；`equals` 按 token 身份 |
| `CapabilityManager` | 静态注册表：`register(Class, String, ICapabilityProvider[, defaultInstance])`；`byName` / `byToken` / `registered`（不可变快照）；`resolve(provider, capability, side)` 单 provider 解析；线程安全 |
| `ICapabilityProvider` | 由标记接口演进：默认 `getCapability(Capability<T>, Direction)` 返回空 `LazyOptional`；旧二进制/源码兼容 |
| `RegisterCapabilitiesEvent` | 继承 `ModLifecycleEvent`（即 `IModBusEvent`）；`register(...)` 委托 `CapabilityManager` 并返回句柄；`registered()` 快照；由 FML 生命周期在 `FMLCommonSetupEvent` 之前派发到每个 mod bus（`fire()` 全量、`fireLate(container)` 晚到容器） |
| `LazyOptional<T>` | 最小实现：`of(T)` / `of(Supplier)` / `empty` / `resolve` / `isPresent` / `ifPresent` / `orElse` / `map` / `cast` / `invalidate`；实例解析后缓存，失效后下次访问重新解析 |

### 2.3 事件接线

- `AttachCapabilitiesEvent#addCapability(ResourceLocation, ICapabilityProvider)`：先记入事件自身不可变视图，再 `AttachmentService.global().attach(obj, key.toString(), cap)`。
- `AttachCapabilitiesEvent#getCapability(Capability, Direction)`：遍历已挂载 provider，首个 present 的 `LazyOptional` 胜出，空则返回 `LazyOptional.empty()`。
- 事件仍由探针/驱动按契约直接投递；对象创建钩子补丁属于后续阶段（见遗留）。

### 2.4 探针

`probe-capability`：mod bus 监听 `RegisterCapabilitiesEvent` 注册能力 token；game bus 监听 `AttachCapabilitiesEvent` 挂载 provider；另用合成 owner 走一遍 挂载 → `AttachmentService` 存储 → 按 token 解析，打印注册名、token、挂载键、快照键、解析实例证据。

## 3. 验证

- `./build.sh`：退出码 **0**；无新增编译错误（仅既有 `Unsafe` 预览 API 告警）。
- `./tools/kernel_gate.sh`：退出码 **0**；边界 I1/I2 PASS；既有 family 自测 **160 passed, 0 failed**（共享自测与门禁脚本未改）。
- 新增自测 `tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java`：退出码 **0**；**58 passed, 0 failed**；失败时退出码非 0。
- 探针：`py tools/conformance.py build --probe probe-capability` 退出码 **0**，`compiled`，jar 含探针类与 `META-INF/mods.toml`。
- 服务端烟测（6 模组 + BoxLib + 探针）：退出码 **124**（timeout 45 预期），`ERROR_COUNT=0`，`Done (1.511s)!`；日志含 `capability registered ... token=...`、`attached keys=[probe-capability:probe]`、`attachment snapshot keys=[probe-capability:probe]`、`resolve present=true instance=ProbeImpl[probe]`、`fired forge lifecycle events (server)`。

## 4. 风险与取舍

1. **弱键回收时机**：`WeakHashMap` 不保证附件何时随 owner 回收；长生命周期 owner 上的附件仍由本服务持有。当前以内存安全为先，未做显式引用追踪。
2. **回调异常隔离**：回调失败只打印不抛出，避免附件存储被破坏；代价是回调失败对调用方不可见，后续需要接入诊断计数。
3. **事件派发顺序**：`RegisterCapabilitiesEvent` 排在 common setup 前；与真实 Forge 各注册窗口的精确先后未做逐事件比对，待 Tier B 真实 mod 回归校准。
4. **契约最小化**：未实现 Forge `CapabilityStorage`、能力序列化、网络同步与附件持久化；探针证据只覆盖运行期挂载与解析，不代表存档/多人一致性已验证。
5. **类型擦除**：provider 以 token 类型做兼容判断，`cast()` 由调用方保证；与真实 LazyOptional 一致，不做运行期双重检查。

## 5. 遗留（移交后续波次）

1. 对象创建钩子补丁：Entity / BlockEntity / ItemStack / Level 构造路径投递 `AttachCapabilitiesEvent`，替换探针的合成 owner 路径。
2. 失效生命周期：对象摘除时 `LazyOptional.invalidate()`、附件回调与 dispatcher 清理按真实时序接通。
3. 能力存储/序列化/同步：对齐 Forge `CapabilityStorage` 与存档、网络一致性要求。
4. NeoForge attachment 桥：把 `AttachmentType` / attachment-data 适配到同一 `AttachmentService` 抽象（阶段 H）。
5. 门禁接入：将 `PlatformForgeFamilyAttachmentSelfTest.java` 加入 `kernel_gate.sh` 自测列表（本轮按约束未改共享门禁）。
6. Tier B 真实 mod 回归矩阵：在 6 模组 + BoxLib 之外，验证真实 mod 的能力挂载/解析路径。
