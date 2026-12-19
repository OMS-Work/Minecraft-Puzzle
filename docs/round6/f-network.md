# P4 阶段 F：家族网络频道服务（f-network）

> 重构方案 §3.5 / §4.1 阶段 F；ADR-0008 记录决策。本文记录本轮落地范围、接入点、验证命令与关键输出、诚实限制与集成注意。

## 1. 范围与目标

把 Forge 网络子系统从「只记录通道名/版本的骨架」推进到：频道按 `ResourceLocation + 协议版本` 注册，消息以整数 id 绑定编解码器与处理器，发送经同 JVM loopback 队列完成**编码 → 解码 → 处理器回调**的真实往返。家族内核不引用任何平台/原版编译期类型，不使用 `defineClass`。

不在本轮范围：真实跨进程 socket、客户端/服务端分侧派发、按收件人的分发路由、协议版本握手、NeoForge payload registrar 镜像。

## 2. 设计

### 2.1 家族内核 `dev.puzzle.platform.forge.family.network`

| 类型 | 职责 |
| --- | --- |
| `ChannelService` | 频道取或建、消息登记、loopback 派发；线程安全与冲突检测 |
| `PacketBuffer` | 中性字节缓冲门面（varint / int / String / boolean / bytes） |
| `ByteArrayPacketBuffer` | 内存实现，loopback 字节快照读写 |
| `MessageEncoder` / `MessageDecoder` / `MessageHandler` | 编解码与处理器函数式接口 |
| `MessageContext` | 回调上下文：方向、来源（`"loopback"`） |
| `NetworkDirection` | 中立方向枚举（SERVER_TO_CLIENT / CLIENT_TO_SERVER / BIDIRECTIONAL） |

- **频道冲突**：同 id 不同协议版本抛 `IllegalStateException`；空标识抛 `IllegalArgumentException`。
- **消息冲突**：重复 id、重复类型、越界 id（0..255）、空参数均拒绝。
- **派发**：`send` / `sendToServer` / `sendToClient` 入队后 drain，编码 → 字节快照 → 解码 → 处理器；`sentCount` / `deliveredCount` 计数。
- **边界**：包内源码无 `net.minecraft.*` / `net.minecraftforge.*` / `net.neoforged.*` / `net.fabricmc.*` 导入，无 `defineClass`。

### 2.2 Forge shim `net.minecraftforge.network`

- `NetworkRegistry.ChannelBuilder` → `SimpleChannel`；构造时绑定 `ChannelService`。
- `SimpleChannel`：`registerMessage(int, Class<MSG>, BiConsumer<MSG, FriendlyByteBuf>, Function<FriendlyByteBuf, MSG>, BiConsumer<MSG, Supplier<NetworkEvent.Context>>)`、`messageBuilder` 流式注册、`send/sendToServer/sendToClient/send(MSG, PacketTarget)`。
- `ChannelBridge`（私有）：FBB ↔ 家族缓冲按字节复制；编码排空 FBB 写入家族缓冲，解码把家族字节包成 FBB 交解码器。
- `NetworkEvent.Context`：方向、来源、发送方（loopback 为 null）、handled 标记。
- `PacketDistributor.PacketTarget`：目标枚举，当前仅映射方向。

### 2.3 探针 `probe-network`

`ProbeNetwork` 注册 `ProbePing(sequence, greeting)`（id 0），构造时 `sendToServer` 一发；处理器打印：

```
[probe-network] roundtrip ok seq=1 greeting=puzzle-loopback direction=CLIENT_TO_SERVER origin=loopback
```

## 3. 接入点与文件清单

### 新增（家族）

- `src/main/java/dev/puzzle/platform/forge/family/network/ChannelService.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/PacketBuffer.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/ByteArrayPacketBuffer.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/MessageEncoder.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/MessageDecoder.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/MessageHandler.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/MessageContext.java`
- `src/main/java/dev/puzzle/platform/forge/family/network/NetworkDirection.java`

### 新增 / 改写（Forge shim）

- `forge-shim/src/net/minecraftforge/network/SimpleChannel.java`（改写：委托 ChannelService）
- `forge-shim/src/net/minecraftforge/network/NetworkRegistry.java`（注释更新，builder 行为不变）
- `forge-shim/src/net/minecraftforge/network/ChannelBridge.java`（新增）
- `forge-shim/src/net/minecraftforge/network/NetworkDirection.java`（新增）
- `forge-shim/src/net/minecraftforge/network/NetworkEvent.java`（新增）
- `forge-shim/src/net/minecraftforge/network/PacketDistributor.java`（新增）

### 探针 / 自测 / 工具 / 文档

- `conformance/tier-a/probe-network/src/.../ProbeNetwork.java`（改写：注册 + 往返 + 证据日志）
- `conformance/tier-a/probe-network/probe.json`（状态 `loopback`，运行期断言与证据日志）
- `tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java`（新增独立自测）
- `tools/conformance.py`（私有 shim 编译与探针类路径接入 MC 依赖；见 §6）
- `docs/round6/f-network.md`（本文）
- `docs/adr/0008-forge-family-channel.md`（决策记录）

### 未改动的共享文件

- `tools/kernel_gate.sh`、`tools/kernel_selftest/PlatformForgeFamilySelfTest.java`、`HANDOVER`、重构落地报告及其他 ADR / 既有探针。

## 4. 验证命令与关键输出

环境：`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`，`PUZZLE_META` 指向 1.21.1 整合包 `.minecraft`。

### 4.1 主构建

```bash
./build.sh
```

退出码 `0`；产出 `build/puzzle.jar`、`run-test/mods/*.PulMod` 与各 demo 模组。

### 4.2 内核门禁

```bash
./tools/kernel_gate.sh
```

- `[boundaries] PASS (I1/I2)`
- pipeline `checks=36 failures=0`、mapping `checks=44 failures=0`、patch-rules `35 passed, 0 failed`、platform-forge-family `160 passed, 0 failed`。

### 4.3 家族网络自测（独立，未挂门禁）

```bash
. tools/shell/portable.sh
CP_LIST="build/classes"; for jar in libs/*.jar; do CP_LIST="${CP_LIST}:${jar}"; done
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" \
  tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java
```

输出：`20 passed, 0 failed`，退出码 `0`。

### 4.4 conformance 构建

```bash
python tools/conformance.py build --probe probe-network
```

输出：`probe-network: compiled`，产物 `conformance/build/mods/probe-network.jar`。

### 4.5 conformance 运行（探针往返证据）

```bash
python tools/conformance.py run --timeout 75
```

服务端启动到 `Done (`；`run.log` / 报告 `probeLines` 含 `[probe-network] roundtrip ok ...`。

### 4.6 默认链路服务端烟测

```bash
timeout 45 ./puzzle --target server --game-dir run-test --mods run-test/mods \
  --version-json "$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json" \
  --libraries-dir "$PUZZLE_META/libraries" --accept-eula -- --nogui --port 25570
```

退出码 `124`（超时预期）；日志含 `Done (…s)!`，`ERROR` 计数 `0`。

> 注意：端口被遗留进程占用时会 `FAILED TO BIND TO PORT` → `Failed to initialize server`；需选用空闲端口（本轮首次 25565 被占，换 25570 通过）。

## 5. 诚实限制

- **loopback 不是真实跨端**：派发只在同 JVM 队列闭环，不建 socket，不代表客户端/服务端跨进程收发已打通；方向仅记录进上下文，不做分侧派发。
- **缓冲生命周期**：适配器内按需分配 FBB，未池化、未接真实连接的释放路径。
- **分发器未按收件人路由**：`PacketTarget` 当前只映射方向。
- **版本协商为空操作**：`clientAcceptedVersions` / `serverAcceptedVersions` 未实现比对。
- **线程模型**：处理器在调用线程同步回调；网络线程→主线程切回待后续。
- 探针在构造期直连登记/发送；真实模组应挂生命周期总线。

## 6. 集成注意与合并冲突点

- **家族 / 平台方向**：新增类型只放 `family/network`；平台适配留在 `forge-shim` / `neoforge-shim`，不要在家族源码反向引用平台包。
- **conformance.py 改动**：私有网络 shim 编译与探针类路径接上 MC 依赖（netty 等）。私有编译走 @argfile 展开数百个 jar；探针命令行用目录通配符 `runtime-libs/*` 解析 FBB 的 netty 父类型。若后续其他探针也引用 FBB 父类型，沿用同一类路径处理。
- **可能冲突的共享文件**：
  - `tools/conformance.py`：若其他波次也调整私有编译 / 探针类路径，需合并类路径拼接逻辑。
  - `forge-shim/src/net/minecraftforge/network/`：此前为骨架，本轮整体委托 ChannelService；后续网络波次直接在此包内续作。
  - 家族 `family` 包：本轮新增 `network` 子包，不与既有 `bridge` / `lifecycle` / `registry` 子包重叠。
- **待后续波次**：真实网络栈与连接、缓冲池化、线程切回、收件人路由、版本握手、NeoForge registrar 镜像、真实模组回归。
