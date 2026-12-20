# Forge W2-2 Architectury 支持起步 — 证据文档

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

- 分支：`longtail/forge-w2-2`
- 基线集成 commit：`6b38d8b5f935eb6593e624b19f6fa2128e3c78bb`（`longtail/forge-integration-3` ff 入主检出）
- 工作树：`E:\Minecraft-Puzzle-wt\forge-w2-2`（独立 worktree；未触碰主检出 `E:\Minecraft-Puzzle` 及其它 worktree）
- 范围：Forge 线 Architectury 13.x 起步切片（Platform / Env / Event / Network / Registry），形状对齐真实 Architectury API，能委托既有 Forge-family shim / 事件总线 / 注册表 / 网络桥的一律委托。

## 1. 盘点

### 1.1 改动前仓内已有 Architectury 资产

`neoforge-shim/src/dev/architectury/` 下仅有三个文件：

| 文件 | 内容 |
| --- | --- |
| `platform/Platform.java` | 平台门面：`getEnv()` / `getEnvironment()` / `isModLoaded` / `getMod` / `getMods` / `isFabric` / `isForge` / `isNeoForge`，Mod 句柄 `Handle` |
| `platform/Mod.java` | Mod 接口：`getModId` / `getVersion` / `getName` / `getDescription` / `getAuthors` / `getFilePath` / `getMetadata` |
| `utils/Env.java` | 枚举 `CLIENT` / `SERVER` |

仓内 `dev.architectury` 引用盘点：

- `src/main/java/dev/puzzle/boot/GameClassLoader.java`：`dev.architectury.**` 作为独立前缀排除在降级/分类之外（既有规则，本次未改）。
- `tools/check_boundaries.py`：architectury 前缀出现在边界白名单/排除列表中（既有规则，本次未改）。
- 除此之外，仓内没有其它对 `dev.architectury.**` 的编译引用；本次切片是首批落地的 Architectury 门面实现。

### 1.2 参考 jar（只读，javap / 解包对照）

| jar | 用途 |
| --- | --- |
| `E:\Minecraft-Puzzle-wt\l0-ledger\matrix\mods\architectury-13.0.12-fabric.jar` | Fabric 13.0.12 API 形状对照 |
| `E:\Minecraft-Puzzle-wt\r9-g-config\run-test\g-modpack-review\default\mods\architectury-13.0.8-neoforge.jar` | NeoForge 13.0.8 API 形状与语义对照 |

已用 `javap -p` 核对的真实签名/语义：

- `networking/NetworkManager`：`Side` 枚举（`S2C` / `C2S`）；`NetworkReceiver<T>`（`receive(T, PacketContext)`）；`PacketContext`（`getPlayer` / `queue(Runnable)` / `getEnvironment` / `registryAccess` / 默认 `getEnv()`）；`registerReceiver(side, id, receiver)` 与 `registerReceiver(side, Type<T>, StreamCodec<RegistryFriendlyByteBuf,T>, NetworkReceiver<T>)`；`sendToPlayer` / `sendToPlayers` / `sendToServer`（buffer 与 payload 两组重载）；`canServerReceive` / `canPlayerReceive`（id 与 Type 两组）；`s2c()` / `c2s()` / `serverToClient()` / `clientToServer()`；`toPacket` / `toPackets`。
- `networking/NetworkChannel`：`create(ResourceLocation)`；`register(Class<T>, BiConsumer<T,FriendlyByteBuf>, Function<FriendlyByteBuf,T>, BiConsumer<T, Supplier<PacketContext>>)`；`sendToPlayer` / `sendToPlayers` / `sendToServer`；`canServerReceive` / `canPlayerReceive`；`MessageInfo` 记录。
- `registry/registries`：`OptionalSupplier<T>`（`isPresent` / `getOrNull` / `toOptional` / `ifPresent` / `orElse` / `orElseGet` …）；`DeferredSupplier<T>`（`getRegistryId` / `getId` / 默认 `getRegistryKey` / `getKey`）；`RegistrySupplier<T>`（`getRegistrarManager` / `getRegistrar` / 默认 `listen`，并继承 `Holder<T>`）；`Registrar<T>`（`delegate` / `wrap` / `register` / `getId` / `getRawId` / `getKey` / `get` / `byRawId` / `contains` / `containsValue` / `getIds` / `entrySet` / `key` / `getHolder` / `listen`）；`RegistrarManager`（`get(modId)` / `get(ResourceKey)` / `get(Registry)` / `forRegistry` / `builder` / `getModId`）；`RegistrarBuilder<T>`（`build` / `option` / 默认 `syncToClients`）；`DeferredRegister<T>`（`create` / `register` 两组 / `register()` / `iterator` / `getRegistrarManager` / `getRegistrar`）；`options/RegistrarOption` 标记接口。
- `event`：`Event<T>`（`invoker` / `register` / `unregister` / `isRegistered` / `clearListeners`）；`EventFactory`（`of` / `createLoop` / `createEventResult` / `createCompoundEventResult` / `createConsumerLoop` / `createEventActorLoop` / `attachToForge*`）；`EventResult`（`pass` / `interrupt(Boolean)` / `interruptTrue` / `interruptDefault` / `interruptFalse` / `interruptsFurtherEvaluation` / `value` / `isEmpty` / `isPresent` / `isTrue` / `isFalse` / `asMinecraft`）；`CompoundEventResult<T>`（工厂 + `result` / `object` / `asMinecraft`）；`EventActor<T>`（`act(T)`）；`EventHandler`（`init()`）。
- `utils`：`EnvExecutor`（`runInEnv` / `getInEnv` 的 `Env` 与 `Dist` 重载 / `getEnvSpecific`）；`GameInstance`（`getClient` / `getServer`）。

### 1.3 Tier B 样本常量池扫描（真实引用驱动取舍）

扫描两个 mods 目录下非 architectury 的样本 jar 常量池，命中 `dev/architectury/**` 的样本及方法调用频次：

| 样本 jar | 高频引用 |
| --- | --- |
| `ftb-quests-neoforge-2101.1.22.jar` | `sendToServer` 41、`sendToPlayer` 19、`sendToPlayers` 2 |
| `ftb-teams-neoforge-2101.1.9.jar` | `sendToServer` 10 |
| `ftb-library-neoforge-2101.1.30.jar` | `sendToPlayer` 4、`sendToServer` 2、`registerReceiver` 1、`registerS2CPayloadType` 1 |

事件/注册表/平台面在 FTB 库与 `EventFactory` / `EventResult` / `EventActor` / `RegistrySupplier` / `Registrar` / `RegistrarManager` / `DeferredRegister` / `Platform` 上的引用同样在样本池中检出。结论：起步切片优先覆盖 NetworkManager / NetworkChannel、RegistrySupplier 链、EventFactory 链、Platform 补齐，与任务建议优先级一致。

## 2. 切片取舍

### 2.1 本次落地的切片（形状 + 语义 + 自测）

1. **Platform 补齐**：在既有 `Platform` 上补 `isForgeLike()` / `isMinecraftForge()` / `getModIds()`；家族判定与既有 `isForge` / `isNeoForge` 一致，Mod 列表仍走既有 `net.neoforged.fml.ModList`。
2. **Env / EnvExecutor**：`OptionalSupplier` 默认方法实现；`EnvExecutor` 侧感知运行/解析，侧判定委托 `Platform`（`puzzle.side`）。
3. **Event 模型**：`Event` 列表监听器语义；`EventFactory` 提供 `of` / consumer loop / actor loop / result / compound result 聚合；`EventResult` 三态值 + `asMinecraft()` 映射（`PASS` / `CONSUME` / `FAIL`）；`CompoundEventResult` 携带对象并映射到 `InteractionResultHolder`；`EventActor` 函数式接口。
4. **Network**：`NetworkManager` 维护 side×id / side×Type 接收器注册表；出站委托既有 Forge-family `PacketDistributor`（无连接时安全空转）；`NetworkChannel` 维护每消息编解码与消费者，出站编码后转交 `NetworkManager`；提供探针/桥接钩子（`bufferReceiver` / `payloadReceiver` / `dispatchForProbe`）。
5. **Registry**：`DeferredSupplier` / `RegistrySupplier` / `Registrar` / `RegistrarManager` / `RegistrarBuilder` / `DeferredRegister` / `RegistrarOption`；`VanillaBackedRegistrar` 经既有 family `RegistryService`（STAGED→land→freeze）暂存并解析，回退 vanilla registry；`RegistrySupplier.HolderBacked` 委托解析出的 vanilla `Holder`，`Holder` 方法做 null 安全默认实现。
6. **GameInstance**：`getServer()` 委托既有 `ServerLifecycleHooks.getCurrentServer()`；`getClient()` 按既有 shim 约定惰性解析客户端实例。

### 2.2 委托与形状桩划分

- **真实委托**：Platform 家族/Mod 列表 → `ModList`；EnvExecutor 侧判定 → `Platform`；Network 出站 → `PacketDistributor`；Registry 暂存/解析 → family `RegistryService`；Holder 视图 → vanilla registry holder。
- **形状桩（代码内注释 + 本节登记残余）**：
  - `EventHandler.init()`：真实 Architectury 在此订阅 Forge 事件总线并桥接生命周期/玩家/tick/gui 事件；本切片为刻意空操作，避免调用崩溃。
  - `EventFactory.attachToForge` / `attachToForgeEventActor` / `attachToForgeEventActorCancellable`：返回原事件；总线桥接未接。
  - `registerS2CPayloadType`（id 与 Type/Codec 两个重载）：类型/Codec 留存用于 API 对齐，入站分发未接。
  - `RegistrarBuilder.option` / `syncToClients`：选项种类未桥接，builder 仍按 registry key 回退 vanilla-backed registrar。
  - `Registrar.listen`：已存在条目立即触发；暂存条目在 family landing 后触发的回调挂接未接（见残余 R3）。

## 3. 改动文件清单

### 3.1 新增（`neoforge-shim/src/dev/architectury/`）

| 文件 | 职责 |
| --- | --- |
| `event/Event.java` | 事件监听器注册/聚合接口 |
| `event/EventFactory.java` | 事件工厂（含内部 `EventImpl` 列表实现） |
| `event/EventResult.java` | 三态事件结果 + vanilla 映射 |
| `event/CompoundEventResult.java` | 结果 + 附着对象 |
| `event/EventActor.java` | 事件 actor 函数式接口 |
| `event/EventHandler.java` | 事件总线桥接入口（空操作桩） |
| `networking/NetworkManager.java` | side 接收器注册表 + 出站委托 + 探针钩子 |
| `networking/NetworkChannel.java` | 每消息编解码注册 + 出站编码 + 探针分发 |
| `registry/registries/DeferredSupplier.java` | 延迟供应者键接口 |
| `registry/registries/RegistrySupplier.java` | RegistrySupplier 接口 + `HolderBacked` 实现 |
| `registry/registries/Registrar.java` | Registrar 接口 |
| `registry/registries/VanillaBackedRegistrar.java` | vanilla / family service 后备 Registrar 实现 |
| `registry/registries/RegistrarManager.java` | 按 modId 缓存 Registrar 管理器 + builder 实现 |
| `registry/registries/RegistrarBuilder.java` | RegistrarBuilder 接口 |
| `registry/registries/DeferredRegister.java` | 延迟注册累加器 |
| `registry/registries/options/RegistrarOption.java` | 选项标记接口 |
| `utils/OptionalSupplier.java` | 可选供应者默认方法 |
| `utils/EnvExecutor.java` | 侧感知运行/解析 |
| `utils/GameInstance.java` | 游戏实例访问（服务端委托既有生命周期持有） |

### 3.2 修改

| 文件 | 改动 |
| --- | --- |
| `neoforge-shim/src/dev/architectury/platform/Platform.java` | 补 `isForgeLike()` / `isMinecraftForge()` / `getModIds()` |
| `tools/kernel_gate.sh` | 接入新增 `ArchitecturySupportSelfTest.java`（gate 段：architectury-support starter slice） |
| `conformance/report.json` | conformance 运行后刷新（既有流程重写，非手工编辑） |

### 3.3 共享内核挂点

**本次未修改 `src/main/**` 共享内核**（`git diff --name-only` 无 `src/main`）。

Architectury 门面类全部位于 `neoforge-shim`（与既有 `Platform` / `Mod` / `Env` 同根）。对既有代码的复用均为 shim 侧调用，不反向改内核：

- 注册表暂存/解析：`net.minecraftforge.registries.ForgeRegistryBridge.service()`（family `RegistryService`，既有桥）。
- 网络出站：`net.minecraftforge.network.PacketDistributor`（既有 Forge-family 分发）。
- 服务端实例：`net.neoforged.neoforge.server.ServerLifecycleHooks`（既有生命周期持有）。

无跨 neoforge-shim / forge-shim / 共享内核的额外挂点需要单独回退回归。

## 4. 门禁输出（全量绿）

环境：Windows 主机；bash 经 `E:\Git\bin\bash.exe`；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`，`PUZZLE_META=/e/_puzzle-scratch/mcmeta`，`PUZZLE_VERSION_JSON=/e/_puzzle-scratch/mcmeta/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json`，`GOROOT=/e/_puzzle-scratch/go/go`，`PATH=$GOROOT/bin:/e/Minecraft-Puzzle-wt/pywrap:$PATH`，`unset _JAVA_OPTIONS`。

### 4.1 构建

- `./build.sh` → **EXIT 0**（最终复核日志：`E:\_puzzle-scratch\w2-2\build_final.log`；早期迭代日志：`build_after7.log`）。

### 4.2 kernel gate（before → after）

基线（改动前 `E:\_puzzle-scratch\w2-2\kernel_gate_before.log`）：**792 checks / 0 failed**。
本次最终复核（`E:\_puzzle-scratch\w2-2\gate_final.log`）：**847 checks / 0 failed**，新增 `architectury-support` 切片 **55 passed / 0 failed**（早期迭代日志：`kernel_gate_after4.log`）。

分项断言数（after）：

| gate 段 | checks | failed |
| --- | --- | --- |
| kernel-pipeline（G2） | 36 | 0 |
| kernel-patch（patch-rules） | 35 | 0 |
| kernel-mapping | 44 | 0 |
| platform-forge-family | 169 | 0 |
| platform-forge-family AT SRG→Mojmap | 34 | 0 |
| platform-forge-family registry（phase D） | 108 | 0 |
| platform-forge-family attachment（phase E） | 122 | 0 |
| platform-forge-family network（phase F） | 44 | 0 |
| platform-forge-family payload channel（w2-13） | 18 | 0 |
| platform-forge-family config（phase G） | 33 | 0 |
| platform-forge reload listeners | 4 | 0 |
| platform-forge fluid/item handler | 106 | 0 |
| platform-forge eventbus lifecycle/builder/dispatch | 28 | 0 |
| **architectury-support（W2-2，新增）** | **55** | **0** |
| kernel client-only class guard | 11 | 0 |

### 4.3 conformance（Tier A 8 探针）

- `python tools/conformance.py build` → compiled=8 skipped=0，EXIT 0（日志：`E:\_puzzle-scratch\w2-2\conf_build_final.log`）。
- `python tools/conformance.py run --timeout 180 --port 27422` → `[conformance] run: pass (ok)`，EXIT 0（日志：`conf_run_final.log`）。
- `python tools/conformance.py verify` → **pass=8 skip=0 fail=0 total=8**，EXIT 0（日志：`conf_verify_final.log`）。

探针结果：probe-linkage / probe-at / probe-mixin / probe-lifecycle / probe-registry / probe-capability / probe-network / probe-resource 全部 **PASS**。刷新后的 `conformance/report.json` 已随本切片提交。

### 4.4 PDT 静态门禁

- `./pdt issues --fail-on P0` → `P0=0 P1=0 P2=0`，**No issues matched**，EXIT 0。
- `./pdt audit` → tools checked=86，java files scanned=1177，compat classes=220，**problems: 0**，EXIT 0。

## 5. 探针 / 样本验证记录

### 5.1 内核自测（真实执行，非空桩）

新增 `tools/kernel_selftest/ArchitecturySupportSelfTest.java`，经 `kernel_gate.sh` 接入并实际跑过：**55 passed / 0 failed**。覆盖：

- **Platform**：forge-like / 非 vanilla Forge / 非 Fabric / 未知 mod 未加载 / mod id 集合非空 / 环境与分布侧一致（dedicated server）。
- **EnvExecutor**：server 侧 runnable 执行、client 侧不执行；server 侧 supplier 解析、client 侧留空；`getEnvSpecific` 选 dedicated 侧。
- **Event**：consumer loop 多监听器转发；注册/注销/已注册判定/清空；actor loop 首个中断结果胜出并停止后续；`EventResult` pass / interruptTrue / interruptFalse / interruptDefault 取值与 `asMinecraft` 映射；`CompoundEventResult` 附着对象保留并映射到 `InteractionResultHolder`。
- **Network**：S2C buffer 接收器注册与 `canPlayerReceive` 判定；非 C2S 接收器判定；探针钩子取到接收器并解码探针负载；typed C2S 接收器注册与 `canServerReceive` 判定；`NetworkChannel` 消息编解码注册、探针分发解码投递、消息包装为 vanilla packet。
- **Registry**：supplier 的 entry id / registry id / entry key 推导；Holder 匹配 id / 解包 key / kind；已存在条目 listener 触发；`DeferredRegister` 跟踪两个 supplier 且可解析；registrar 包含暂存条目、识别值、暴露 ids 与 entry set；manager 对同一 key 返回同一 registrar。

### 5.2 参考 jar 对照层级（不夸大）

- 已核对到的层级：类/方法签名、枚举值、工厂方法形态、结果映射语义（`EventResult.asMinecraft` ↔ `InteractionResult`）。
- 未核对/未在真实模组内跑通的层级：真实 FTB 模组经本切片加载、Forge 事件总线→Architectury 事件的发布链、网络连接建立后的双向收发、family landing 后注册表条目对监听器的触发。参考 jar 仅用作 API 形状对照，未作为运行期依赖加载。
- 本次未新建独立 Tier B 探针模组；切片验证以内核自测为准。若需矩阵单样本复测，runner 可基于 `E:\_puzzle-scratch\int3\tier_b_run_forge_int3.py` 改 ROOT / 输出目录 / 端口（输出放 `E:\_puzzle-scratch\w2-2\`）。

### 5.3 日志与临时脚本路径

- 构建：`E:\_puzzle-scratch\w2-2\build_final.log`（早期：`build_after7.log`）
- kernel gate：`E:\_puzzle-scratch\w2-2\gate_final.log`（before：`kernel_gate_before.log`；早期：`kernel_gate_after4.log`）
- conformance：`conf_build_final.log` / `conf_run_final.log` / `conf_verify_final.log`
- PDT：`pdt_issues_final.log`（P0=0）、`pdt_audit_final.log`（problems=0）
- 参考 jar 解包：`E:\_puzzle-scratch\w2-2\af\`（neoforge 13.0.8）
- 样本扫描脚本：`E:\_puzzle-scratch\w2-2\scan_arch.py`、`scan_methods.py`
- javap 脚本：`E:\_puzzle-scratch\w2-2\javap.sh`、`javap2.sh`

## 6. 残余缺口与诚实限制

- **R1 Forge 事件总线桥接未接**：`EventHandler.init()` 为空操作；`attachToForge*` 为身份桩。生命周期/玩家/tick/gui/聊天/命令/实体等 Architectury 事件目前不会从 Forge-family 总线发布出来。
- **R2 网络入站分发未接**：`NetworkManager` 接收器注册表与出站委托已落地，但既有 Forge-family payload 连接收到包后尚未路由到 Architectury 接收器；`registerS2CPayloadType` 的类型/Codec 留存未参与分发。探针分发钩子仅自测使用。
- **R3 注册表暂存→落地回调未接**：`Registrar.listen` 对已存在条目立即触发；暂存条目在 family landing 完成后触发监听器的回调挂接尚未接入。本切片暂存条目经 family `RegistryService` 进入 STAGED→land→freeze 路径，但自测环境未走完整落地生命周期。
- **R4 未覆盖的 Architectury 面**：`item` / `block` / `entity` / `renderer` / `keymappings` / `client` / `server` / `command` / `fluid` / `inventory` / `creative_tab` / `client_gui` / `client_player` / `client_tick` / `client_raw_input` / `lifecycle` / `player` / `tick` / `chat` / `command_registration` / `entity_event` 等事件与注册子系统本次未落地；`EnvExecutor` 的 `Dist` 重载、`GameInstance.getClient` 的真实客户端实例链路仅按既有 shim 约定占位。
- **R5 样本覆盖有限**：真实引用扫描覆盖两个本地 mods 目录的 FTB 系样本；其余 Architectury 依赖模组（JEI/Create/Jade/Curios 等）在 1.21.1 Forge 渠道缺失或下载失败，未纳入本轮对照。
- **R6 兼容面**：本切片面向 Forge 1.21.1 + Architectury 13.x API 形状；未与 Architectury 14/15 或其它加载器 API 对齐。

## 7. 交付约束核对

- 全部改动提交到分支 `longtail/forge-w2-2`，未 push。
- 工作树提交后保持 clean；未修改主检出 `E:\Minecraft-Puzzle` 或其它 worktree。
- 未改动顶层 `README` / `CHANGELOG.md` / `docs/FORGE_COMPAT.md` / `docs/HANDOVER.md` / `docs/ROADMAP.md`。
- 新增 shim 文件头已随 `longtail/forge` 合并统一为 Apache-2.0 + WIP 头注释，与同目录既有文件一致。
