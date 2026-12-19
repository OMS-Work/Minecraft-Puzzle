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

## 6. round7 追加（阶段 E 对象创建钩子）

- 状态：已接受（2026-12-19，round7 工作流 WS-2，基线 `b632183`，分支 `p4/e-creation-hooks`）。本节为追加，不改动 §1–§5 的历史结论。
- 范围：新增 `forge-shim/src/net/minecraftforge/impl/CapabilityAttachBridge.java`；新增 `src/main/java/dev/puzzle/compat/AttachCreationHookCompat.java`；`CompatPatches` 注册该 transformer；扩充 `PlatformForgeFamilyAttachmentSelfTest`；`probe-capability` 增加真实对象创建证据行；`AttachCapabilitiesEvent` 文档同步。

### 6.1 决策

1. **桥接层（shim）**：`CapabilityAttachBridge` 暴露 `onEntity / onBlockEntity / onItemStack / onLevel` 四个静态入口，由注入的原版字节码在构造尾部调用。每个入口：
   - 廉价早停：游戏总线无 `AttachCapabilitiesEvent` 监听者时直接返回，避免高频 `ItemStack` 构造路径在无能力 mod 时付出重开销；
   - 异常隔离：事件投递与监听者失败被捕获并打印，不破坏原版构造路径；
   - 事件类型取 `obj.getClass()`，桥接层不持有 `net.minecraft.*` 类型引用，避免在门禁 classpath（不含 MC 依赖库）下触发传递类加载；
   - **对象级 resolver**：`resolve(owner, capability, side)` 读取 family `AttachmentService` 上该 owner 的全部条目，`instanceof ICapabilityProvider` 后经 `CapabilityManager.resolve` 解析，首个 present 的 `LazyOptional` 胜出；自动挂载（创建钩子投递）与显式挂载（监听者直接 `addCapability`）的 provider 走同一存储与解析路径。
2. **字节码补丁（compat）**：`AttachCreationHookCompat` 按目标根类映射到桥接方法，在符合条件的 `<init>` 尾部最后一条 `RETURN` 前注入 `ALOAD 0` + `INVOKESTATIC`：
   - `net/minecraft/world/entity/Entity`：唯一构造器 `(EntityType<?>, Level)`；
   - `net/minecraft/world/level/block/entity/BlockEntity`：唯一构造器 `(BlockEntityType<?>, BlockPos, BlockState)`；
   - `net/minecraft/world/level/Level`：唯一受保护构造器（`ServerLevel` / `ClientLevel` 经继承复用）；
   - `net/minecraft/world/item/ItemStack`：仅注入最深委托基类构造器 `(ItemLike, int, PatchedDataComponentMap)`，跳过 `(Void)` 空栈单例；公开委托构造器经基类收口，保证一个真实栈只触发一次挂载。
   - 幂等：方法内已存在指向桥接类的 `INVOKESTATIC` 时跳过；帧由 `FrameSafeWriter` 经游戏类加载器解析公共父类补齐。
3. **时序**：钩子在构造尾部（对象已初始化）触发，与真实 Forge `gatherCapabilities` 在实体/方块实体/物品栈/关卡构造阶段收集能力的位置对齐；本波次不做构造器内部字段级插桩。

### 6.2 验证（round7 实测）

- `./build.sh`：退出码 **0**；仅既有 `Unsafe` 预览 API 告警，无新增编译错误。
- `./tools/kernel_gate.sh`：退出码 **0**；边界 I1/I2 PASS；`[platform-forge-family-attachment] 62 passed, 0 failed`（基线 58，本轮新增 4 项桥接/resolver 检查；其余自测计数未退化：family 160、registry 106、network 20、patch-rules 35）。
- `python tools/conformance.py build`：**compiled=8 skipped=0**。
- `python tools/conformance.py run --timeout 75 --port 26902`：**pass (ok)**。
- `python tools/conformance.py verify`：**pass=8 skip=0 fail=0 total=8**；`probe-capability` 关键证据行（真实对象创建路径）：

  ```
  [probe-capability] real-attach type=ItemStack resolve present=true instance=ProbeImpl[probe]
  [probe-capability] real-attach type=ServerLevel resolve present=true instance=ProbeImpl[probe]
  [probe-capability] real-attach type=MinecartChest resolve present=true instance=ProbeImpl[probe]
  [probe-capability] real-attach type=ChestBlockEntity resolve present=true instance=ProbeImpl[probe]
  [probe-capability] real-attach type=SpawnerBlockEntity resolve present=true instance=ProbeImpl[probe]
  ```

  合成 owner 基线证据（`attached keys=[probe-capability:probe]`、`attachment snapshot keys=[probe-capability:probe]`、`resolve present=true instance=ProbeImpl[probe]`）保留。
- 默认服务端烟测（`--game-dir run-test --mods run-test/mods-rebase`，timeout 45）：退出码 **124**（超时终止，预期）；`ERROR` 计数 **0**；`Done (1.415s)!`。日志中四个目标根类各安装 1 个构造器钩子；既有 CoordinatesDisplay/BoxLib 服务端配置初始化 NPE 为 mod 侧环境问题，与本波次钩子无关。

### 6.3 round7 遗留（移交后续波次）

1. **失效生命周期**：对象摘除/卸载时的 `LazyOptional.invalidate()`、能力 dispatcher 摘除与附件回调真实时序未接；当前回调仅在替换/显式移除时触发。
2. **存储/序列化/同步**：未实现 Forge `CapabilityStorage`、能力存档序列化与网络一致性；附件只在运行期存在于 `AttachmentService`。
3. **vanilla 根类能力方法**：尚未向 Entity/BlockEntity/ItemStack/Level 移植 Forge 风格 `getCapability(Capability, Direction)`；当前对象级解析经 `CapabilityAttachBridge.resolve` 完成。
4. **泛型事件过滤**：本总线不按 `GenericEvent#getGenericType()` 过滤，`AttachCapabilitiesEvent<Entity>` 监听者同样会收到 BlockEntity/ItemStack/Level 事件；与真实 Forge 泛型分派的差异待 Tier B 回归校准。
5. NeoForge attachment 桥、Tier B 真实 mod 回归矩阵维持 §5 遗留，本轮未展开。
