# 阶段 F（网络）补齐 — round8

> 工作流 WS-F2：在 round7 阶段 F「同 JVM loopback 队列编码→字节→解码→处理器往返」的基础上，
> 补齐**跨端真实连接（目标 B：跨进程 TCP 往返）**与 **payload 分侧派发 / 方向 / 握手 / 路由**。
> 依据：`docs/round6/f-network.md` §5、`docs/round7/README.md` §4-§5、`docs/adr/0008-forge-family-channel.md`。

## 1. 本轮目标与达成层级（诚实记录）

| 目标 | 状态 | 说明 |
| --- | --- | --- |
| 既有 loopback 往返不退化 | 达成 | 既有 20 条 loopback 检查全部保留；origin 仍为 `loopback`，编解码与处理器回调路径不变。 |
| 目标 B：跨进程 / 跨 JVM 真实 TCP 字节往返 | 达成 | 新增 `SocketTransport`（仅依赖 JDK `java.net`）；独立服务端 / 客户端两进程经 localhost TCP 完成 C2S ping → S2C pong 双向往返。 |
| 目标 A：真实 Minecraft 客户端↔服务端 Netty 连接 | **未达成** | 本轮未把家族频道桥接到 `ClientPacketListener` / `ServerGamePacketListenerImpl` 的 Netty 通道；conformance 运行期只起专用服务端 JVM，无真实客户端进程。留待后续波次由 shim 层接入真实平台连接。 |
| 分侧派发与方向拒绝 | 达成 | `CLIENT_TO_SERVER` 仅在服务端处理、`SERVER_TO_CLIENT` 仅在客户端处理；错误侧别入站帧被拒绝并计入 `rejectedCount`。 |
| 协议版本握手 | 达成 | `clientAcceptedVersions` / `serverAcceptedVersions` 比对；精确相等匹配，通配符 `*` 接受任意版本；不匹配抛错拒绝。版本范围表达式（如 `[1,2)`）待接入真实平台协商后补全。 |
| 收件人路由（玩家 / 实体 / 区块 / 距离） | 部分 | `PacketDistributor.PacketTarget` 已映射方向；收件人对象在 API 形状上保留，**尚未做真实过滤**（单连接传输下不参与选择）。 |
| 线程模型 | 如实记录 | 入站处理器当前运行在套接字读取线程（网络线程）；**主线程切回未做**。 |

## 2. 设计与实现

### 2.1 传输抽象（家族内核，中立契约）

`dev.puzzle.platform.forge.family.network` 新增：

- `NetworkTransport`：出站 `send(NetworkFrame)` / 入站 `attach(InboundConsumer)` 契约。
- `NetworkFrame`：消息 id + 方向 + 负载字节的中立信封。
- `LoopbackTransport`：既有同 JVM 内存队列，保留历史行为。
- `SocketTransport`：跨进程 TCP 套接字传输。帧格式：`varint 消息id` · `byte 方向序号` · `varint 负载长度` · `负载字节`；后台读取线程回灌入站帧。
- `LogicalSide`：`CLIENT` / `SERVER` 逻辑侧别（不引用平台类型）。
- `ProtocolVersion`：握手版本集合与匹配判定（精确相等 / 通配符）。

`ChannelService` 扩展：

- 侧别感知端点：`endpoint(channelId, version, side[, clientAccepted, serverAccepted])`，与静态 `channel(id, version)` 旧 loopback 通道并存；旧通道不记录侧别，保留历史不做分侧拦截。
- `attachTransport(...)`：挂载后出站帧经传输层送出；未挂载时退化为 loopback 队列。
- 分侧拦截：登记方向与接收侧别不符的入站帧拒绝并计数；未知消息 id 同样拒绝计数。
- 握手：`acceptsVersion(remote)` / `assertHandshake(remote)`。
- `MessageContext` 增加 `side` 与 `handled` 字段（`setPacketHandled` 语义），保留双参便捷构造器。

### 2.2 Forge shim 层

`forge-shim/src/net/minecraftforge/network/`：

- `NetworkRegistry.ChannelBuilder`：记录侧别、`clientAcceptedVersions` / `serverAcceptedVersions`；按侧别构造家族端点通道。
- `SimpleChannel`：透传 `attachTransport` / `acceptsVersion` / `assertHandshake` / `getSide`；登记可带方向；`messageBuilder` 增加 `direction(...)`。
- `PacketDistributor`：`PacketTarget` → 方向映射（`SERVER` 走 C2S，其余走 S2C）；收件人路由为预留桩。
- `NetworkEvent.Context`：暴露 `getSide()` / `getOrigin()` / `getRecipient()`，保留 `setPacketHandled` / `isPacketHandled`。

### 2.3 自测与证据工具

- `tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java`：只增不改既有断言；新增 12 条检查（分侧接受/拒绝 ×4、握手匹配/拒绝/通配符 ×3、TCP 两端点往返 ×3、handled 标记 ×2）。
- `tools/kernel_selftest/NetworkSocketRoundTrip.java`：独立两进程往返工具，模式 `server <port>` / `client <port>` / `self`。
- `tools/network_transport_check.sh`：一键拉起服务端 / 客户端两个独立 JVM，校验 C2S ping 与 S2C pong 均往返；日志落 `build/network-tcp/`（gitignored）。
- `conformance/tier-a/probe-network/`：探针在保留既有 loopback 证据的基础上，增加侧别 / 握手 / 真实 TCP 两端点往返证据；`probe.json` 契约字段保持一致，`expectedRuntimeLog` 基线保留，新增 `expectedLines`。

## 3. 边界约束

- 家族内核 `network` 包源码不出现 `net.minecraft.*` / `net.minecraftforge.*` / `net.neoforged.*` / `net.fabricmc.*` / `dev.architectury.*` 编译期依赖；`check_boundaries.py` I1/I2 必须 PASS。
- 未修改 `platform/.../attachment`、`config` 等其它工作流区域；未改 `tools/kernel_gate.sh`。

## 4. 实测记录

环境：Windows，JDK 21.0.9（`/d/forge/runtime/jdk-21.0.9+10`），NeoForge 1.21.1 21.1.268 专用服务端运行期。

| 命令 | 结果 |
| --- | --- |
| `./build.sh` | EXIT 0（`built build/puzzle.jar` 等） |
| `./tools/kernel_gate.sh` | EXIT 0；boundaries PASS（I1/I2，violations=0）；总检查 **480 passed, 0 failed**（round7 基线 468，网络 20→32，新增 12） |
| 网络自测 | `[platform-forge-family-network] 32 passed, 0 failed` |
| `./tools/network_transport_check.sh 27197` | PASS：服务端日志 `server received ping seq=1 direction=CLIENT_TO_SERVER origin=socket`；客户端日志 `client received pong seq=1 direction=SERVER_TO_CLIENT origin=socket`；EXIT 0 |
| `python tools/conformance.py build` | EXIT 0；compiled=8 skipped=0 |
| `python tools/conformance.py run --timeout 120 --port 27102` | EXIT 0；`run: pass (ok)` |
| `python tools/conformance.py verify` | EXIT 0；`pass=8 skip=0 fail=0 total=8`，`probe-network: PASS` |

探针运行日志关键行（`conformance/run.log`）：

```
[probe-network] roundtrip ok seq=1 greeting=puzzle-loopback direction=CLIENT_TO_SERVER origin=loopback
[probe-network] side-aware channel side=SERVER version=1
[probe-network] handshake accepted remote=1 -> true
[probe-network] handshake rejected remote=2 -> false
[probe-network] socket C2S ping received seq=1 direction=CLIENT_TO_SERVER origin=socket
[probe-network] socket S2C pong received seq=1 direction=SERVER_TO_CLIENT origin=socket
[probe-network] socket round-trip complete=true
```

## 5. 未完成 / 后续波次

1. 桥接真实 Minecraft 客户端 / 服务端 Netty 通道（`ClientPacketListener` / `ServerGamePacketListenerImpl`），在真实 MC 连接上复现 C2S / S2C 双向往返。
2. 入站处理器主线程切回（网络线程 → 主线程调度队列）。
3. 收件人真实路由：玩家 / 实体追踪 / 区块追踪 / 距离范围选择。
4. 版本范围表达式协商（区间语义），与平台 `accepts` 对齐。
5. 真实 MC 连接上的握手拒绝与版本不匹配报错联调。
