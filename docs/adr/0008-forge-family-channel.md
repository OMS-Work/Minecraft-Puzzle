# ADR-0008：家族内核网络频道服务（ChannelService）与 Forge SimpleChannel 委托

- 状态：**已接受（P4 阶段 F，loopback 往返落地；真实跨端连接为遗留项）**
- 日期：2026-12-19
- 关联：ADR-0003（平台家族 SPI）、ADR-0001（内核不变量 I1/I2）、重构方案 §3.5 / §4.1 阶段 F
- 范围：`src/main/java/dev/puzzle/platform/forge/family/network/`、`forge-shim/src/net/minecraftforge/network/`、`conformance/tier-a/probe-network`、`tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java`

## 1. 背景

ADR-0003 把 Forge / NeoForge 共用的中立契约下沉到家族内核 `dev.puzzle.platform.forge.family`。阶段 F 负责网络子系统。在此之前：

- Forge 侧 `NetworkRegistry` / `SimpleChannel` 只是最小骨架，仅记录通道名与协议版本，**未**绑定消息编解码器、未挂处理器、未做任何负载往返；
- 探针 `probe-network` 只能编译到骨架，运行期行为未验证；
- 家族内核还没有任何网络抽象，平台缓冲类型（`FriendlyByteBuf`）不得进入家族源码（I1 精神外延）。

目标：在不把平台/原版类型泄漏进家族源码、不使用 `defineClass` 的前提下，把频道注册、消息 id 编解码器与处理器、发送/回调派发纳入家族契约，并在 Forge shim 层完成一次真实的编码→解码→处理器往返。

## 2. 决策

### 2.1 家族内核：`ChannelService`（中立、可复用）

新增包 `dev.puzzle.platform.forge.family.network`：

- **频道**：`ChannelService.channel(channelId, protocolVersion)` 按「通道标识 + 协议版本」取或建；同一通道标识以不同协议版本再次注册视为冲突，抛 `IllegalStateException`；空标识抛 `IllegalArgumentException`。
- **消息登记**：`registerMessage(id, type, encoder, decoder, handler[, direction])`，消息 id 范围 0..255；冲突检测覆盖：重复 id、重复类型、越界 id、空参数。
- **编解码中性缓冲**：`PacketBuffer` 门面（varint / int / String / boolean / bytes 读写），`ByteArrayPacketBuffer` 为其内存实现；编解码器只依赖该门面，不接触 `FriendlyByteBuf` 或 netty。
- **派发**：`send` / `sendToServer` / `sendToClient` 把任务放入同 JVM loopback 队列，经「编码 → 字节快照 → 解码 → 处理器回调」完成往返；方向与来源（`"loopback"`）记入 `MessageContext`。
- **线程安全**：注册表用 `ConcurrentHashMap`，登记段加锁，计数器用 `AtomicInteger`，队列用 `ConcurrentLinkedQueue`。
- **边界约束**：本包源码不出现 `net.minecraft.*` / `net.minecraftforge.*` / `net.neoforged.*` / `net.fabricmc.*` 编译期依赖，不调用 `defineClass`（与 ADR-0003 §2.2 一致）。

### 2.2 Forge shim：委托到 ChannelService

`net.minecraftforge.network` 包内：

- `NetworkRegistry.ChannelBuilder` 复现 `named(rl).networkProtocolVersion(v).simpleChannel()` 入口；产出的 `SimpleChannel` 构造时即绑定对应 `ChannelService`。
- `SimpleChannel` 提供 1.21.1 常用形状：
  - `registerMessage(int, Class<MSG>, BiConsumer<MSG, FriendlyByteBuf>, Function<FriendlyByteBuf, MSG>, BiConsumer<MSG, Supplier<NetworkEvent.Context>>)`（无处理器重载）；
  - `messageBuilder(type, id)` 流式 `encoder().decoder().consumerMainThread()/consumerNetworkThread().add()`；
  - `send(MSG)` / `sendToServer` / `sendToClient` / `send(MSG, PacketTarget)`。
- `ChannelBridge`（包内私有）在两侧缓冲间复制原始字节：编码时把 FBB 内容排空写入家族缓冲，解码时把家族字节包成 FBB 再交探针解码器。
- `NetworkEvent.Context` 最小形状：记录方向、来源、发送方（loopback 下为 null）、`setPacketHandled` 标记；`PacketDistributor.PacketTarget` 枚举（SERVER / ALL / PLAYER / TRACKING_ENTITY / TRACKING_CHUNK / NEAR），当前只把目标映射到方向。

### 2.3 探针：probe-network

`ProbeNetwork` 注册 `ProbePing(sequence, greeting)`（id 0），构造时 `sendToServer` 一发；处理器回调打印 `[probe-network] roundtrip ok seq=… greeting=… direction=… origin=loopback`，作为往返与负载一致性的运行期证据。

## 3. 验证

| 验证 | 命令 | 关键结果 |
| --- | --- | --- |
| 主构建 | `./build.sh` | `BUILD_EXIT=0`，`build/puzzle.jar` 与各 demo 模组产出 |
| 内核门禁 | `./tools/kernel_gate.sh` | 边界 `[boundaries] PASS (I1/I2)`；pipeline 36 / mapping 44 / patch-rules 35 / platform-forge-family 160，`failures=0` |
| 家族网络自测 | `java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java` | `20 passed, 0 failed`，退出码 0 |
| conformance 构建 | `python tools/conformance.py build --probe probe-network` | `probe-network: compiled`，`conformance/build/mods/probe-network.jar` |
| 服务端烟测 | `./puzzle --target server --mods run-test/mods -- --nogui --port <空闲端口>` | 模组初始化、注册表/生命周期事件正常派发；崩溃仅来自端口占用等环境因素（见 §5） |

自测覆盖：频道取或建与协议版本冲突、空标识拒绝、登记计数与 id 记录、往返负载一致、方向/来源记录、计数一致、重复 id/类型/越界 id/未登记发送拒绝、多类型路由、并发发送不丢消息。

## 4. 风险与已知限制

- **loopback ≠ 真实跨端**：当前派发只在同 JVM 队列内闭环，**不**建立真实 socket，不代表客户端/服务端跨进程收发已打通；方向仅记录进上下文，不做分侧派发。
- **缓冲生命周期**：`ChannelBridge` 按需在适配器内分配 FBB；真实连接下的缓冲池化与释放尚未接入。
- **分发器未按收件人路由**：`PacketTarget` 当前只映射方向，玩家/实体/区块/距离收件人选择待平台连接接入后补全。
- **版本协商为空操作**：`clientAcceptedVersions` / `serverAcceptedVersions` 暂为 no-op，跨端协议版本比对未实现。
- **线程模型**：处理器在调用线程内同步回调；真实网络线程调度（网络线程→主线程切回）待后续波次。

## 5. 遗留与后续

1. 接平台连接与真实网络栈：跨端收发、缓冲池化、网络线程与主线程切回、按收件人路由。
2. 协议版本握手与 `acceptedVersions` 协商。
3. NeoForge payload registrar 侧镜像本家族契约（对齐 ADR-0003 家族复用方向）。
4. 把频道/消息登记挂到模组生命周期总线（common setup / mod bus），而非探针构造期直连。
5. 真实模组回归：在完整服务端环境验证含网络消息的第三方模组收发。
6. 服务端烟测在端口被占用时会 `Failed to initialize server`；烟测需选用空闲端口（本工作树首次运行即遇 25565 被遗留进程占用，换 25570 后继续）。

## 6. 集成注意

- 家族新增类型只在 `family/network` 包内；平台适配一律留在 `forge-shim` / `neoforge-shim`，不要反向在家族源码引用平台包。
- 新增消息类型必须先 `registerMessage` 再 `send`；未登记类型发送会抛 `IllegalArgumentException`。
- conformance 私有编译把网络 shim 与探针类路径接上了 MC 依赖（netty 等）；探针类路径只解析 FBB 类型与其 netty 父类型，未把数百个 MC 库展开进主命令行（私有编译走 @argfile）。
