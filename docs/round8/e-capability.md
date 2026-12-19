# round8 阶段 E 补齐：附件序列化、loopback 同步、根类方法 graft、摘除时序与泛型过滤（WS-E2）

- 分支：`p4/r8-e-capability`（基线 `1922352`）
- 日期：2026-12-19
- 范围：在 round7 已落地的 family `AttachmentService` + forge-shim capability 契约 + 构造尾部 `AttachCapabilitiesEvent` 投递之上，补齐 capability/attachment 阶段 E 的遗留缺口：中性序列化契约、附件数据 loopback 同步、原版根类 `getCapability` graft、失效/摘除时序、事件总线泛型类型过滤、`RegisterCapabilitiesEvent` 生命周期对齐评估。
- 依据：[ADR-0007](../adr/0007-forge-family-attachment.md)；[round6 阶段 E](../round6/e-capability.md) §4；[round7 对象创建钩子](../round7/e-creation-hooks.md) §4–§5；`docs/round7/e-creation-hooks.md` §4。
- 参考件：真实 Forge `52.1.21`（`forge-universal.jar` / `fmlcore` / `fmlloader`），用 JDK21 `javap` 核对 `net.minecraftforge.common.capabilities.*`、`common.util.LazyOptional`、`AttachCapabilitiesEvent`、`INBTSerializable` 形状。
- 约束：不改 `tools/kernel_gate.sh`；不删既有自测 checks；不动 `conformance/matrix-report.json`、round6/round7 文档与 `HANDOVER.md`/`FORGE_COMPAT.md`/`COMPAT_SWITCHES.md`；不改 `family.network` 包（跨端连接由并行 WS-F2 负责）。

## 1. 缺口落地一览

| # | 缺口 | 落地状态 | 主要落点 |
|---|------|----------|----------|
| 1 | CapabilityStorage 序列化持久化 | 已落地（中性契约 + 往返证据；NBT 存档读写未接，见 §5） | family `AttachmentSerializer` / `AttachmentService.export` / `importExport`；shim `INBTSerializable` / `ICapabilitySerializable` |
| 2 | 能力/附件网络同步 | 已落地（同 JVM loopback 往返；非跨进程真实连接） | family `AttachmentSyncMessage` / `AttachmentSyncService` |
| 3 | 原版根类能力方法 graft | 已落地（ASM 注入 + 探针反射调用真实对象） | compat `CapabilityMethodCompat` |
| 4 | `LazyOptional.invalidate()` 与对象摘除时序 | 已落地（监听器通知、摘除回调、异常隔离；已持有可选实例的追溯失效未做） | shim `LazyOptional` / `CapabilityAttachBridge.detach`；compat `CapabilityDetachHookCompat` |
| 5 | `AttachCapabilitiesEvent` 泛型监听过滤 | 已落地（总线按泛型类型可赋值性过滤） | shim `EventBus` |
| 6 | `RegisterCapabilitiesEvent` 投递时机对齐评估 | 已评估（顺序约束对齐；阶段/并行派发差异如实记录，未在校准范围） | shim `ForgeLifecycleDriver`（未改代码，见 §2.6） |
| 7 | probe 契约与自测保持 | 已保持并扩展：原 62 checks 保留，自测扩至 100 checks；probe.json 契约更新，verify 8/8 PASS | `tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java`；`conformance/tier-a/probe-capability/` |

## 2. 设计与实现

### 2.1 中性附件序列化契约（缺口 1）

family 层不绑定任何 Forge / NeoForge / 原版 NBT 类型：

- `AttachmentSerializer<T>`：`write(T) → Object` / `read(Object) → T`，把附件实例在运行态对象与中性可序列化形态（String / Number / Boolean / Map / List / byte[]）之间互转。
- `AttachmentService`：
  - `registerSerializer(key, serializer)` / `serializer(key)` / `serializerCount()`；
  - `export(owner)`：逐条经 serializer 写出；未注册 serializer 的条目原样透传（不保证跨进程/存档持久化，见 §5）；写失败的条目被隔离跳过，快照其余部分存活；
  - `importExport(owner, snapshot)`：经 serializer 还原后挂到目标 owner；还原条目不带移除回调（原始生命周期属于源 owner）。
- shim 侧补最小 Forge 类型（对照 52.1.21 `javap` 形状）：
  - `net.minecraftforge.common.util.INBTSerializable<T extends Tag>`：`serializeNBT(HolderLookup.Provider)` / `deserializeNBT(HolderLookup.Provider, T)`；
  - `net.minecraftforge.common.capabilities.ICapabilitySerializable<T extends Tag>`：同时继承 `ICapabilityProvider` 与 `INBTSerializable<T>`。

> 说明：真实 Forge `CapabilityDispatcher` 直接向 `CompoundTag` 序列化全部 provider；本批只在 family 中性契约与 shim 类型契约上对齐，**未接存档读写与注册表回填**。

### 2.2 附件数据 loopback 同步（缺口 2）

- `AttachmentSyncMessage(ownerRef, key, payload)`：中性 owner 标识 + 附件键 + 字符串载荷；构造期校验非空。
- `AttachmentSyncService`：
  - 家族 `ChannelService` 频道 `puzzle:attachment`（协议 `1`）；
  - `registerMessages()` 幂等登记消息 id 0：编码器写 ownerRef/key/payload 三个字符串，解码器还原消息，接收端处理器经 `importExport` 应用到已注册 owner；
  - owner 注册表（`registerOwner` / `owner`）；`sentCount()` / `appliedCount()` 计数器；
  - `sendAttach(owner, key, payload)` 登记 owner 后经 loopback 发出。

**诚实限制**：当前只派发同 JVM loopback 队列，**不建立真实跨进程 socket**；方向仅记录进消息上下文，不做客户端/服务端分侧派发。真实网络接入与线程调度在后续波次（并行 WS-F2）；本服务只消费家族网络契约，未修改 `family.network` 包。

### 2.3 根类 `getCapability` graft（缺口 3）

`CapabilityMethodCompat` 为以下四个根类注入 Forge 风格方法：

```
public LazyOptional<T> getCapability(Capability<T>, Direction)
```

- 字节码：`ALOAD 0 / ALOAD 1 / ALOAD 2 / INVOKESTATIC CapabilityAttachBridge.resolve(...) / ARETURN`；
- 委托 `CapabilityAttachBridge.resolve(owner, capability, side)`，遍历 owner 附件中的 provider，首个 present 的 `LazyOptional` 胜出；
- 幂等：已存在同名同描述符方法的根类跳过；帧计算走 `FrameSafeWriter` 按游戏类加载器补帧；
- 目标：`net.minecraft.world.entity.Entity`、`net.minecraft.world.level.block.entity.BlockEntity`、`net.minecraft.world.item.ItemStack`、`net.minecraft.world.level.Level`。

探针编译期只对 plain mojmap 游戏 jar，因此通过反射在运行期定位并调用已 graft 的方法；调用失败只打印诊断，不中断探针。

### 2.4 失效与摘除时序（缺口 4）

- `LazyOptional`：
  - `addListener(Consumer<LazyOptional<T>>)` / `removeListener(...)` / `listenerCount()`；
  - `invalidate()` 清缓存后以本可选实例通知全部监听器；单个监听器抛异常被隔离，不破坏其余通知；
  - 已被调用方持有的可选实例缓存不在摘除路径上追溯失效（见 §5）。
- `CapabilityAttachBridge.detach(owner)`：
  1. 取出并运行经 `AttachCapabilitiesEvent.addListener` 登记的摘除监听器（逐条隔离）；
  2. `AttachmentService.clear(owner)` 清空条目并逐条触发移除回调；
  3. 之后 `resolve(owner, ...)` 返回空。
- `CapabilityDetachHookCompat` 在移除/卸载入口尾部注入 `detach(this)`：
  - `Entity#remove(RemovalReason)`；
  - `BlockEntity#setRemoved()`；
  - `Level#close()`。
  - 同样幂等；`BlockEntity` 与 `Level` 共用 `()V` 描述符，按方法名区分，避免互钩。

### 2.5 事件总线泛型类型过滤（缺口 5）

- `EventBus.Listener` 增加 `genericFilter` 字段；`post()` 派发时，事件为 `GenericEvent` 且监听器带过滤器时，按 `getGenericType()` 是否可赋值给过滤类型决定是否跳过；
- 登记路径：接口既有泛型 `addGenericListener(Class<F>, …)` 保留；另在 `EventBus` 暴露非泛型 `addGenericListenerRaw(genericFilter, priority, receiveCancelled, eventType, consumer)`，供已持有原始事件类、不想依赖类型推断的调用方使用（方法名刻意区分，避免与接口泛型重载擦除冲突）。

### 2.6 `RegisterCapabilitiesEvent` 生命周期对齐评估（缺口 6）

**现状**：`ForgeLifecycleDriver.fire()` 在 `FMLCommonSetupEvent` 之前，向各 mod bus 顺序投递 `RegisterCapabilitiesEvent`。

**对照真实 Forge 52.1.21**：该事件为 mod bus 事件，在 common setup 之前的能力注册阶段投递；能力 token 必须在 common setup / 世界加载前注册。本 shim 的顺序满足「common setup 前完成注册」这一硬约束。

**如实记录的差异**：

1. 真实阶段为独立的能力注入阶段（具备并行派发语义）；shim 把它折叠进顺序生命周期遍历，未做并行；
2. 真实 `register(Class)` 配合 `@AutoRegisterCapability` 注解扫描；shim 提供显式 provider 注册契约（`register(Class, name, provider)`），二者 API 形状不同；
3. 未做迟来容器（late container）的二次事件投递。

**结论**：可校准项（独立阶段、并行派发）不在本批范围；当前顺序与「common setup 前注册」语义对齐，差异在此记录，不伪造对齐。

## 3. 自测与探针证据

### 3.1 内核 gate（`tools/kernel_gate.sh`，EXIT 0）

| 自测套件 | checks | failures |
|----------|-------:|---------:|
| kernel-pipeline | 36 | 0 |
| patch-rules | 35 | 0 |
| kernel-mapping | 44 | 0 |
| platform-forge-family | 160 | 0 |
| platform-forge-family-registry | 111 | 0 |
| platform-forge-family-attachment | 100 | 0 |
| platform-forge-family-network | 20 | 0 |
| **合计** | **506** | **0** |

- 基线 round7 为 468 / 0；本批 attachment 由 62 扩至 100（+38），既有 checks 未删。
- 新增覆盖：序列化往返（带 serializer / 无 serializer 透传）、`LazyOptional` 监听器触发与摘除、失败监听器隔离、shim NBT 契约类型存在性与继承关系、bridge 摘除后 resolve 空、移除回调隔离、泛型过滤互斥、loopback 同步应用、未知 owner 拒绝、graft compat 目标面与 bridge 签名一致性。

### 3.2 一致性探针（`conformance.py build → run --timeout 120 --port 27101 → verify`）

- `build`：compiled=8 skipped=0；
- `run`：pass（ok）；
- `verify`：**pass=8 skip=0 fail=0 total=8**（probe-linkage / probe-at / probe-mixin / probe-lifecycle / probe-registry / probe-capability / probe-network / probe-resource 全部 PASS）。

probe-capability 运行日志摘录（去重后）：

```
[probe-capability] constructed
[probe-capability] capability registered: probe-capability:probe token=CapabilityToken[...ProbeImpl]
[probe-capability] attached keys=[probe-capability:probe]
[probe-capability] attachment snapshot keys=[probe-capability:probe]
[probe-capability] resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ItemStack resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ServerLevel resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ChestBlockEntity resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=SpawnerBlockEntity resolve present=true instance=ProbeImpl[probe]
[probe-capability] real-attach type=ItemEntity resolve present=true instance=ProbeImpl[probe]
[probe-capability] graft getCapability present=true type=ItemStack
[probe-capability] graft getCapability present=true type=ServerLevel
[probe-capability] graft getCapability present=true type=ChestBlockEntity
[probe-capability] graft getCapability present=true type=SpawnerBlockEntity
[probe-capability] graft getCapability present=true type=ItemEntity
[probe-capability] serialization roundtrip present=true instance=ProbeImpl[probe]
[probe-capability] attachment-sync roundtrip key=probe-capability:probe payload=ProbeProvider@… direction=CLIENT_TO_SERVER applied=true
```

- 四个根类家族均在真实创建对象上走通 `attach → 存储 → 解析`；`ServerLevel` 验证 Level 家族，`ItemEntity` 验证 Entity 家族，`ChestBlockEntity`/`SpawnerBlockEntity` 验证 BlockEntity 家族，`ItemStack` 验证物品栈家族；grafted `getCapability(Capability, Direction)` 在上述对象上反射调用均返回 present 可选。
- 序列化往返与 loopback 同步在同一运行期完成；同步载荷在未注册 serializer 的条目上以 provider 对象身份打印（对象标识，非持久化形态，见 §5）。

## 4. 改动文件清单

### 4.1 新增（A）

| 文件 | 作用 |
|------|------|
| `src/main/java/dev/puzzle/platform/forge/family/attachment/AttachmentSerializer.java` | 中性附件序列化契约 |
| `src/main/java/dev/puzzle/platform/forge/family/attachment/AttachmentSyncMessage.java` | 附件同步消息记录 |
| `src/main/java/dev/puzzle/platform/forge/family/attachment/AttachmentSyncService.java` | loopback 频道登记 / 编码 / 解码 / 接收应用 |
| `src/main/java/dev/puzzle/compat/CapabilityMethodCompat.java` | 根类 `getCapability` ASM graft |
| `src/main/java/dev/puzzle/compat/CapabilityDetachHookCompat.java` | 移除/卸载入口 detach 钩子 |
| `forge-shim/src/net/minecraftforge/common/util/INBTSerializable.java` | Forge NBT 序列化接口形状 |
| `forge-shim/src/net/minecraftforge/common/capabilities/ICapabilitySerializable.java` | 能力 provider + NBT 序列化组合接口 |
| `docs/round8/e-capability.md` | 本文档 |

### 4.2 修改（M）

| 文件 | 改动 |
|------|------|
| `src/main/java/dev/puzzle/platform/forge/family/attachment/AttachmentService.java` | serializer 注册表 + `export` / `importExport` / 计数 |
| `forge-shim/src/net/minecraftforge/common/util/LazyOptional.java` | 失效监听器注册/移除/通知与异常隔离 |
| `forge-shim/src/net/minecraftforge/impl/CapabilityAttachBridge.java` | `detach(owner)`、摘除监听器登记、`hasDetachListeners` |
| `forge-shim/src/net/minecraftforge/eventbus/EventBus.java` | 泛型过滤器字段、派发过滤、`addGenericListenerRaw` |
| `src/main/java/dev/puzzle/compat/CompatPatches.java` | 仅追加两行 compat 注册（method graft / detach hook） |
| `tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java` | 保留原 62 checks，新增 38 项 |
| `conformance/tier-a/probe-capability/probe.json` | 契约 / 阻塞项 / 预期日志更新 |
| `conformance/tier-a/probe-capability/src/dev/puzzle/conformance/capability/ProbeCapability.java` | 四类泛型过滤监听、graft 反射调用、序列化往返、loopback 同步证据 |
| `conformance/report.json` | 本次 build/run/verify 再生结果（既有跟踪产物） |

## 5. 诚实限制与未做项

1. **跨进程网络未接**：附件同步消息仅走同 JVM loopback 队列；无真实 socket、无客户端/服务端分侧派发、无重连/重放。跨端连接由并行 WS-F2 负责。
2. **已持有 `LazyOptional` 的追溯失效未实现**：`detach` 只摘除附件与触发回调；调用方此前拿到并缓存的可选实例不会被统一失效。真实 Forge `CapabilityDispatcher.invalidate()` 会遍历其持有的全部可选实例通知监听器，本桥接未复刻该追溯语义。
3. **NBT 持久化未接**：`INBTSerializable` / `ICapabilitySerializable` 仅提供类型契约；未接存档读写、磁盘回填、世界加载时反序列化。
4. **未注册 serializer 的条目原样透传**：`export`/`importExport` 对这类条目保留运行态引用，跨进程/存档不可靠；持久化形态必须经 `AttachmentSerializer` 转换。
5. **生命周期阶段差异**：`RegisterCapabilitiesEvent` 未独立成能力注入阶段，未做并行派发与迟来容器二次投递；见 §2.6。
6. **Level 卸载钩子**：挂在 `Level#close()`；关卡卸载的其它可行路径（维度卸载、世界关闭流程）未逐一覆盖。
7. **探针环境覆盖**：本次运行期证据来自服务端启动流程；Entity 家族以启动后生成的 `ItemEntity` 为样本，BlockEntity 以 chest/spawner 为样本，未遍历全部实体/方块实体类型（本批未观测到 Sheep 等生物实体被实例化）。

## 6. 共享文件交集与合并注意点

- `CompatPatches.java`：本批只追加两行 `PatchTransformer` 注册（`CapabilityMethodCompat`、`CapabilityDetachHookCompat`），未改动既有顺序与规则集；
- 未改 `tools/kernel_gate.sh`、`tools/conformance.py`、`family.network` 包、`forge-shim/network` 包；
- 未改 `docs/HANDOVER.md`、`docs/FORGE_COMPAT.md`、`docs/COMPAT_SWITCHES.md`、`docs/round6/*`、`docs/round7/*`、`conformance/matrix-report.json`；
- `conformance/build/`、`run-test/`、`build/` 均在 `.gitignore` 内；`conformance/report.json` 为既有跟踪产物，随本次验收再生。
