# 长尾兼容攻坚方案（API 长尾 / 网络 / 客户端）

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

> 对照基线：主 checkout `E:\Minecraft-Puzzle` `26c91ab`（round8 汇总，分支 `forge-compat-p4-round6`）+ `docs/round8/*` + `docs/FORGE_COMPAT.md` §7，2026-12-19 整理。**本文是方案稿，不是已完成状态**；落地后按 §6 复核并更新 §1 现状表。
>
> **2026-12-20 最终口径（Forge 长尾块收尾，合并上游前）**：按「非 Forge 越少越好」，完整 L0–L3 方案拆成两条线——**非 Forge 部分**（L0 账本、L3 形状生成器/声明式事件桥、L1 通用/其他生态网络、L2 客户端 `world` 场景）留在 `longtail/non-forge` PR #15；**Forge 分支 `forge-compat-p4-round6`** 只落地 Forge-only 子集并完成 round10→round12 23 样本矩阵。
>
> **2026-12-20 上游同步后的最终口径（PR 分支 `longtail/forge`）**：`longtail/forge` 已从 `693e7c1` 合并 `upstream/main` @ `266b771`。上游已合入 PR #15（`9afa5fd`），因此「非 Forge 部分留在 `longtail/non-forge` 未合入」的旧表述已过时：`tools/gen_shims.py`、`src-gen/`、`StubTracker`、`EventBridgeRules`、`probe-eventbridge`、Fabric/NeoForge 真连接 payload 派发与 `reference_check.py world` 场景均已在合并树中；Forge 长尾只保留 Forge-only 改动（含最小共享挂点），旧非 Forge 归档分支不合入。下文 §1–§7 保留初版 / Forge-only 过程记录，最终结论以 §8 为准。

## 1. 背景与总判断

加载器扩展机制（`docs/LOADER_FEATURES.md` 的 17 项）补完，只解决「模组能被加载器接住」；决定冷门独立模组能不能真正跑起来的，是剩下的四层漏斗。本文覆盖其中三层：**API 长尾、网络、客户端**（第四层「版本」＝只支持 1.21.1，不在本文范围）。

一句话：**不能靠再写一批手写 shim 解决，要靠「账本 + 自动骨架 + 声明式语义 + 真连接/真进世界的验收场景」把长尾变成可度量、可回归的流水线。**

| 线 | 现状一句话（2026-12-19 方案基线） | 已有资产（代码/文档锚点） | 卡点 |
|---|---|---|---|
| API 长尾 | 三套 shim + 218 个 compat 类，靠真实模组报错驱动逐个补 | `tools/compat_scan.py`、`tools/missing_apis.py`、`pdt missing --json`、`dev.puzzle.diag.LinkageAuditMain`、`conformance/` 探针、Tier B | 缺口无法量化排序；形状桩手写且会静默 no-op；`compat/CompatPatches.java` 177 个 `PatchTransformer` 多为同构样板 |
| 网络 | 平台抽象和三家 API 的 shim 都在，跨进程 TCP 自测 PASS；**真实 MC 连接没接** | `family/network/ChannelService`（16 KB）+ `NetworkTransport`/`LoopbackTransport`/`SocketTransport`；`forge-shim` `SimpleChannel`/`NetworkRegistry`/`PacketDistributor`；`neoforge-shim` `PayloadRegistrar`/`NeoForgePayloads`/`ServerPayloadBridge`；`fabric-api-shim` `ServerPlayNetworking`/`ClientPlayNetworking`/`PayloadChannel` | `docs/round8/f-network.md` §5 五条未完成；入站桥只接 Fabric + NeoForge payload，**Forge `SimpleChannel` 不在任何入站派发链里** |
| 客户端 | 离屏客户端能到标题屏（6 模组 + BoxLib，13 键位），**没进过世界** | `-Dpuzzle.offscreen=true` 离屏 harness、`tools/reference_check.py`（server/client/network/image 场景）、`tools/ImageDiff.java`、`pdt issues`、`tools/kernel_gate.sh` | 进世界 / 交互 / 渲染事件无运行期证据（`docs/round8/README.md` 诚实限制段）；Fabric `rendering-v1` 未建模块；Forge `RenderGuiOverlayEvent`/`RenderLevelStageEvent` 仍是形状桩 |

> **2026-12-20 Forge-only 更新（合入上游前快照）**：API 长尾侧 compat 类增至 221，新增 Bookshelf 21.1.60 service/registry/ingredient、Architectury 13.x starter、能量 `IEnergyStorage`、`FluidUtil` 容器子集、`ItemStackHandler` NBT、`EventBus` 语义余项；网络侧新增 payload handler 协议、`addMain` 入站排队、`NetworkProtocol.buildPacket`、跨端频道握手与 loopback TCP 往返，**仍非真实 MC Netty**；客户端侧 Forge `RenderGuiOverlayEvent`/`RenderLevelStageEvent` 已去桩（W0-1），另补 `ClientOnlyClassGuard`/客户端专属入口跳过与 BoxLib 配置目录服务端回退。合并上游后：`reference_check.py world` 场景已由 upstream 提供；Fabric `client/rendering/v1` 仍未建；Forge `ForgePayloadBridge` 已是 `ClientPayloadBridge`/`ServerPayloadBridge` 第三路入站 fall-through，但完整 Netty 管线仍未验证。

验收总口径：**样本构造成功 / 进世界成功 / 探针通过** 三级指标按轮上升，而不是「补了多少个类」。

## 2. API 长尾：从「报错驱动」改成「账本驱动 + 自动骨架 + 声明式语义」

### 2.1 建缺口账本并按命中排序

- **工具**：`tools/compat_scan.py`（离线常量池扫描）、`pdt missing --json`、`dev.puzzle.diag.LinkageAuditMain`（运行期链接审计），对长尾样本库扫全量缺类 / 缺方法 / 缺字段。
- **排序**：按 `命中样本数 × 调用次数`；同时分四类——① 纯形状（数据类 / 枚举 / 常量 / 空接口）② 要一点语义（注册表 / 事件 / 配置）③ 要行为桥（capability / 数据组件 / 流体 / 网络 / 物品处理，见 `docs/FORGE_COMPAT.md` §7.4）④ 要渲染。
- **产出**：可自动刷新的缺口账本（建议 `build/reports/api-ledger.md`，或在 `docs` 下另起），每项记：命中样本、分类、状态、对应 probe。
- **验收**：任意时刻能回答「当前前 20 大缺口是什么、卡住哪些样本」。

### 2.2 形状层机器生成（不手写）

- **新工具** `tools/gen_shims.py`：读 Forge 52.1.21 / NeoForge 21.1.x / Fabric API 官方 jar 的 classfile 签名（`javap` 或 ASM `ClassReader`），按包白名单批量生成 stub 到 `forge-shim/src-gen/`、`neoforge-shim/src-gen/`、`fabric-api-shim/src-gen/`。
- **手写与生成分离**：`src-gen/` 只放生成物，手写语义类留在原 `src/`；生成器遇到同名手写类直接跳过，不覆盖。
- **禁止静默 no-op**：每个 stub 登记进 `@PuzzleStub` 清单（或 `stub-manifest` 资源），诊断模式 / 自测模式下首次被调时打点「`mod X` 调了未实现 stub `Y`」，并计入 `pdt issues` 的 P2 类。形状对了、功能悄悄没了，比直接报错更难查。
- 第一批只生成「被样本命中且无手写类」的包（如 `net.neoforged.neoforge.common.*`、`net.minecraftforge.common.*`、`net.fabricmc.fabric.api.*` 尚未覆盖的部分）。

### 2.3 语义层声明式化

- 现有 `compat/CompatPatches.java` 有 177 个 `new PatchTransformer(` 注册、`PatchRules` 是声明式的；但每加一个事件族仍要手写一个 compat 类。把「vanilla 注入点 → 事件类 → 参数映射 → 取消 / 替换回写」抽成 `EventBridgeRule`（扩 `PatchRules`），新事件族只加一条规则 + 一个 probe，不再写整类 compat。
- Fabric API 模块按「最小可用」排优先级（与 `docs/ROADMAP.md` M2 对齐）：lifecycle / networking / object-builder（已有）→ **rendering（缺，见 §4.2）** → resource / transfer。
- 每个升级为语义实现的 API 必须带 `conformance` 探针（形状 + 行为断言）；复杂事件照 `DiffHarness` 思路在真 Fabric / NeoForge 上录行为日志做差分。**没 probe 不算完成。**

### 2.4 长尾样本矩阵

- Tier B 从 18 扩到 100–300：按下载量分层（三生态 1.21.1 独立模组，高 / 中 / 低下载段），三生态 × 客户端 / 服务端分层；带第三方前置库的样本单独标记（round8 Tier B 的 3 个失败都是样本未带 JarInJar 依赖库）。
- 自动归因：`tools/mod_matrix.py` + `pdt issues`，失败分类（缺类 / 缺方法 / 语义不符 / 客户端 / 版本）→ 回流 §2.1 账本。
- 每轮记录三级指标：构造成功、进世界成功（配合 §4）、探针通过。

## 3. 网络：把已有 `ChannelService` 接到真实 MC 连接

### 3.1 已经有什么（别重做）

| 层 | 资产 | 状态 |
|---|---|---|
| 中性核心 | `platform/forge/family/network/ChannelService`、`MessageEncoder/Decoder/Handler`、`NetworkFrame`、`LogicalSide`、`ProtocolVersion`、`NetworkTransport`/`LoopbackTransport`/`SocketTransport` | round8：loopback 往返 + 跨进程 localhost TCP 往返 + 分侧派发 + 精确版本握手 PASS（`tools/network_transport_check.sh`） |
| Forge | `forge-shim` `SimpleChannel`、`NetworkRegistry`、`PacketDistributor`、`NetworkEvent`、`NetworkDirection`、`ChannelBridge` | 形状在；`ChannelBridge` javadoc 自注「只用于同 JVM loopback」 |
| NeoForge | `neoforge-shim` `RegisterPayloadHandlersEvent`、`PayloadRegistrar`、`NeoForgePayloads`、`ServerPayloadBridge`、`PacketDistributor`、`handling/*` | payload 注册与派发链路在 |
| Fabric | `fabric-api-shim` `ServerPlayNetworking` / `ClientPlayNetworking` / `PayloadTypeRegistry` / `impl/PayloadChannel` / `GlobalReceiverRegistry` / `ClientPayloadBridge` / `WrappedPayloadCodec` | 发送侧已构造 `ClientboundCustomPayloadPacket` / `ServerboundCustomPayloadPacket` |
| 原生挂点 | `compat/ClientPayloadCompat`（`ClientPacketListener.handleCustomPayload` → `ClientPayloadBridge.handle`）、`compat/ServerPayloadCompat`（`ServerGamePacketListenerImpl.handleCustomPayload` → `ServerPayloadBridge.handle`）、`compat/PayloadCodecCompat` | **只派发 Fabric + NeoForge payload**，Forge `SimpleChannel` 不在入站链里 |

**未达成（`docs/round8/f-network.md` §5）**：① 真 MC 客户端↔服务端 Netty 通道未桥接；② 入站处理器主线程切回未做；③ 收件人真实路由（玩家 / 跟踪 / 区块 / 范围）是预留桩；④ 版本范围表达式；⑤ 真连接上的握手拒绝。

### 3.2 五步落地

1. **入站接入**：扩两个既有 `handleCustomPayload` 挂点——`ClientPayloadBridge.handle` / `ServerPayloadBridge.handle` 目前只依次尝试 Fabric `PayloadChannel` 与 `NeoForgePayloads`，要加第三路 **Forge `SimpleChannel`**（discriminator 字节解包）并统一经 `ChannelService` 分派；`ChannelService` 从「loopback 自测通道」变成真连接上的唯一路由核。
2. **主线程切回**：所有 handler 经 `server.execute(...)` / `client.execute(...)` 排队（对齐 `IPayloadContext.enqueueWork` / `NetworkEvent.Context.enqueueWork` 语义；`MainThreadPayloadHandler` 形状已有，需保证真落到主线程并补自测）。
3. **发送侧收口 + 收件人路由**：三家 send / `PacketDistributor` 统一落到 `player.connection.send(new ClientboundCustomPayloadPacket(payload))` 与 `client.getConnection().send(...)`；`PacketDistributor` 的 PLAYER / ALL / EXCEPT / TRACKING / CHUNK / DIMENSION 按 1.21.1 `ServerPlayer` / `ChunkMap` 实现。
4. **握手与版本**：`ProtocolVersion` 接进真实登录 / 配置阶段（NeoForge `PayloadRegistrar` 的 version、Forge `SimpleChannel` 通道注册与版本校验、Fabric 配置阶段通道注册）；不匹配在进世界前断开并输出可读错误；补区间表达式（对齐 round6 的 `clientAcceptedVersions` / `serverAcceptedVersions` 谓词语义）。
5. **验收**：扩 `tools/reference_check.py` 的 `network` 场景为「专用服务端 + 离屏客户端真 join」——demo mod 用三家各自 API 各发一条 C2S→S2C 往返，断言主线程 + 版本不匹配用例；`tools/network_transport_check.sh` 的「自造 socket」降为底层单测，门禁改用真 MC 连接探针。

## 4. 客户端：从「到标题屏」推进到「进世界 + 交互」

### 4.1 现状与诚实限制

- 能到标题屏（离屏 + 真窗口 macOS arm64 到主菜单）；`docs/round8/README.md` 明确列的未验证项：进服后 `PlayerTickEvent` 逐 tick、放置事件运行期、进服后创造标签页二次刷新、Chat HUD 偏移、`ScreenEvent.Opening` 真实屏替换、`enqueueWork` 非渲染线程队列排空；G 的 `CLIENT_RESOURCES` 无真实客户端回归。
- round8 离屏回归遗留：`Controlling` 4 个 mixin accessor `IllegalClassLoadError`、`dynamic-fps` 缺 `LoadingModList` shim、全新目录超时未命中 TitleScreen tick（预热复用目录可达）。
- `fabric-api-shim` 的 `api/client/` 只有 `keybinding` 与 `networking`，**没有 rendering 模块**；NeoForge 客户端事件类已在（`RegisterGuiLayersEvent`、`RegisterMenuScreensEvent`、`RegisterColorHandlersEvent`、`EntityRenderersEvent`、`RegisterParticleProvidersEvent`、`RegisterClientReloadListenersEvent` 等），需逐个确认是否接了真实调用点；Forge `RenderGuiOverlayEvent` / `RenderLevelStageEvent` 仍是委托 NeoForge shim 的形状桩（`docs/FORGE_COMPAT.md` §7.3）。

### 4.2 四步落地

1. **自动化进世界场景**：复用 `tools/reference_check.py` 的 server / network / image 机制，新增 `world` 场景：专用服务端 + 离屏客户端自动连接 → `joined the game` → 脚本化动作（等 N tick、开背包、放 / 挖方块、发命令、截图）→ 日志断言 + `tools/ImageDiff.java` 黄金图对比。§4.1 里「无运行期证据」的事件（`PlayerTickEvent`、`EntityPlaceEvent`、创造标签页刷新、Chat HUD 偏移、`ScreenEvent.Opening` 真屏替换、`enqueueWork` 排空）全部搬进该场景做断言（对应 `docs/FORGE_COMPAT.md` §7.1）。
2. **渲染 / 客户端事件面补实**：补 `fabric-api-shim` 的 `client/rendering/v1`（`HudRenderCallback`、`WorldRenderEvents`、`ScreenEvents`、`ColorProviderRegistry` 等最小集）；NeoForge / Forge 渲染事件按 `Gui.render` / `GameRenderer` / `LevelRenderer` 接真实触发点（Forge `RenderGuiOverlayEvent`、`RenderLevelStageEvent` 去桩），用探针 mod 断言每个事件触发一次。
3. **客户端报错归因闭环**：离屏客户端崩溃 / 异常走 `pdt issues` + 崩溃报告归因，逐条进 §2.1 账本修（先修 round8 遗留的 `Controlling` accessor、`dynamic-fps` 缺 `LoadingModList`）。
4. **真窗口周级冒烟**：离屏 harness 覆盖不了 GL / 窗口类模组，保留真窗口（Windows x64 / macOS arm64）到主菜单 + 进世界的周级门禁。

### 4.3 验收指标

进世界成功率、无未处理异常率、交互 / 渲染探针通过率、黄金截图差异 < 1%（复用 `ImageDiff`）。

## 5. 顺序与里程碑

| 步骤 | 内容 | 依赖 | 验收 |
|---|---|---|---|
| L0 | §2.1 缺口账本 + §2.4 样本扩到首批 100 个 | 无 | 账本可自动刷新，列出 top 20 缺口与受影响样本 |
| L1 | §3 网络五步 | L0 的样本 | `reference_check.py` 的 network 场景真 join 往返 PASS（三生态各一）；版本不匹配用例 PASS |
| L2 | §4.2-1 进世界场景 + §4.2-2 渲染事件首轮 | L1（真 join 场景） | `world` 场景进世界 + 至少 6 项 §7.1 事件运行期断言 |
| L3 | §2.2 生成器 + §2.3 声明式事件桥 + probe 覆盖 | L0 | top 50 缺口清空；每个语义 API 有 probe；样本三级指标按轮上升 |
| 持续 | §4.2-3 / 4 归因闭环 + 真窗口周级冒烟 | L1–L3 | 新样本失败 24h 内归因进账本 |

## 6. 复核方法与锚点

```powershell
# 1) 网络：入站链是否已含 Forge SimpleChannel / 是否已走 ChannelService
Select-String -Path "src\main\java\dev\puzzle\compat\ClientPayloadCompat.java","src\main\java\dev\puzzle\compat\ServerPayloadCompat.java" -Pattern "handleCustomPayload|PayloadBridge"
Select-String -Path "neoforge-shim\src\net\neoforged\neoforge\network\ServerPayloadBridge.java","fabric-api-shim\src\net\fabricmc\fabric\impl\networking\ClientPayloadBridge.java" -Pattern "PayloadChannel|NeoForgePayloads|SimpleChannel|ChannelService"
# 2) 客户端：进世界场景是否存在
Select-String -Path "tools\reference_check.py" -Pattern "world|joined|title"
# 3) Fabric rendering 模块 / Forge 渲染事件桩状态
Test-Path "fabric-api-shim\src\net\fabricmc\fabric\api\client\rendering"
Select-String -Path "docs\FORGE_COMPAT.md" -Pattern "RenderGuiOverlayEvent|RenderLevelStageEvent"
```

| 锚点 | 事实 |
|---|---|
| `docs/round8/f-network.md` §5 | 网络五条未完成（真 Netty 通道、主线程切回、收件人路由、版本范围、握手拒绝） |
| `docs/round8/README.md` 诚实限制段 | 客户端 / 事件 / 配置未验证项清单 |
| `src/main/java/dev/puzzle/platform/forge/family/network/ChannelService.java` | 中性频道服务（loopback / socket transport，分侧派发，版本握手） |
| `forge-shim/src/net/minecraftforge/network/ChannelBridge.java` | javadoc 自注「只用于同 JVM loopback」 |
| `src/main/java/dev/puzzle/compat/ClientPayloadCompat.java` | 注入 `ClientPacketListener.handleCustomPayload` → `ClientPayloadBridge.handle` |
| `src/main/java/dev/puzzle/compat/ServerPayloadCompat.java` | 注入 `ServerGamePacketListenerImpl.handleCustomPayload` → `ServerPayloadBridge.handle` |
| `fabric-api-shim/src/net/fabricmc/fabric/impl/networking/PayloadChannel.java` | Fabric payload 收发实现 |
| `neoforge-shim/src/net/neoforged/neoforge/network/ServerPayloadBridge.java` | 先 `PayloadChannel.handleServer`，再 `NeoForgePayloads.handleServer`（无 Forge `SimpleChannel`） |
| `docs/FORGE_COMPAT.md` §7.1–§7.4 | 进服事件 / 形状桩 / 网络能力缺口清单 |

## 7. 版本记录

- 2026-12-19 初版：基于 `26c91ab` + `docs/round8/*` + `docs/FORGE_COMPAT.md` §7 整理；纯方案稿，未改代码。同步 `README.md`、`docs/ROADMAP.md`、`docs/HANDOVER.md`、`docs/FORGE_COMPAT.md` §7、`docs/CHANGELOG.md`。
- 2026-12-20 最终收尾：补 Forge-only 落地口径与 §8 收尾结论；本文档随最终收尾文档提交入库。


## 8. 最终收尾结论（2026-12-20，PR 分支 `longtail/forge` 合并 `upstream/main` @ `266b771`）

### 8.1 已落地

| 方向 | 已落地 | 证据 |
|---|---|---|
| 上游同步 | `longtail/forge` 从 `693e7c1` 合并 `upstream/main` @ `266b771`（含 PR #15 `9afa5fd` 及后续提交）；保留上游 PR #15 的非 Forge L0/L3/L1、`EventBridgeRules`、加载器扩展、Apache-2.0 许可与跨平台入口；删除被 PR #15 取代的 4 个旧 compat 类；Forge delta 169 个旧头文件改写 Apache-2.0；`git diff upstream/main..HEAD` 仅 191 个 Forge 长尾块相关文件 | `docs/FORGE_COMPAT.md` §0、`docs/HANDOVER.md` §24、`docs/CHANGELOG.md` |
| 通用长尾（随上游 PR #15 保留） | `tools/gen_shims.py` + 三生态 `src-gen/`、`@PuzzleStub`/`StubTracker`、`EventBridgeRules`（5 条规则取代 4 个旧 compat 类）、`probe-eventbridge`、`tools/api_ledger.py` 与 117 样本长尾清单、Fabric/NeoForge 真连接 payload 收发/主线程队列/版本表达式、`reference_check.py world` 场景 | `kernel_gate` 1011 checks（含 event-bridge 40、stub-tracker 10）；conformance 9/9 PASS |
| Forge API 长尾 | Bookshelf 21.1.60 service/registry/ingredient 形状（`Services` / `CachedSupplier` / `ConditionType` / `ForgeRegistries.INGREDIENT_SERIALIZERS` 等）；Architectury 13.x starter（19 个 shim，55 断言）；能量 `IEnergyStorage` / `EnergyStorage` / `EmptyEnergyStorage`；`FluidUtil` 容器↔tank 子集；`ItemStackHandler` NBT 快照；`EventBus` shutdown/start、`checkTypesOnDispatch`/`markerType`、异常回调参数、派发快照、`@Cancelable` 父类链（28 断言）；AT SRG→Mojmap `AtSrgMapper`（34 断言） | `docs/longtail/forge-w2-2-evidence.md`、`forge-w2-15-evidence.md`、`forge-w2-16-evidence.md`、`forge-w2-9b-evidence.md`；`kernel_gate` 1011 checks / 0 failed |
| 网络 | payload handler 协议（`SimplePacket` / `PayloadHandlerProtocol` / `PayloadHandlerFlow`）、`addMain` 入站排队、`NetworkProtocol.buildPacket` 两重载、每连接远端频道握手与 `VersionTest`、`SocketTransport` 本地 TCP loopback 往返自测；`ForgePayloadBridge` 已作为 `ClientPayloadBridge` / `ServerPayloadBridge` 第三路入站 fall-through 并接配置阶段原始 `Connection` 握手钩子；旧整数 id `ChannelService` 保留兜底 | `docs/longtail/forge-w2-13b-evidence.md`；payload-channel 自测 41、config-socket 自测 13；`docs/FORGE_COMPAT.md` §7.4 |
| 客户端 | Forge `RenderGuiOverlayEvent` / `RenderLevelStageEvent` 去桩（W0-1）；`ClientOnlyClassGuard.clientOnlyFailureReason` 失败链归因；`ForgeLoaderSupport` 客户端专属入口安全跳过；`BoxLibClientCompat` 配置目录回退到服务端 `config` | `docs/longtail/forge-w3-3-evidence.md`、`forge-w3-2-evidence.md`；CoordinatesDisplay / BoxLib 场景日志 |
| 样本矩阵 | Tier B 23 样本专用服务端矩阵 round10（基线）→ round11（22/23，success 16 / skipped 5 / failed 2）→ round12（合并树 `longtail/forge` 复跑，最终证据）：**`entered_world` 23/23，success 17，skipped 6，failed 0** | `conformance/matrix-report.json` 的 `tier_b_round10_forge` / `tier_b_round11_forge` / `tier_b_round12_forge`；`docs/FORGE_COMPAT.md` §7.6 |
| 收尾文档 | 主检出 5 个 M + 4 个未跟踪文档 + `docs/longtail/` 9 份证据全部审阅更新并提交到 `longtail/forge`；`LOADER_FEATURES` 按合并后代码重判为 12 已有/等价、4 半有、1 没有（不建议 1:1）；`LONGTAIL_NONFORGE_ISOLATION` 更新 PR #15 已合并事实 | `README.md`、`docs/CHANGELOG.md`、`docs/FORGE_COMPAT.md`、`docs/HANDOVER.md`、`docs/ROADMAP.md`、`docs/LOADER_FEATURES.md`、`docs/LONGTAIL_FORGE_W0.md`、`docs/LONGTAIL_NONFORGE_ISOLATION.md`、`docs/longtail/` |

### 8.2 残余缺口与诚实限制

- **API 长尾**：Bookshelf `Ingredient` 为 final/private 无法继承，shim 仅表面建模；Architectury 只 starter slice，事件总线桥接 / 网络入站 / 注册落地回调 / 其余 API 面未接；能量无存档 / 网络同步 / 第三方桥接；`FluidUtil` 无世界或方块实体查询、无桶音效；`ItemStackHandler` 仅 standalone NBT，无玩家背包 `ITEM_HANDLER` / 溢出收纳；`EventBusEngine` / `IEventListenerFactory` 插件式装配未建。通用 L0 账本 / L3 生成器与声明式事件桥已随上游 PR #15 进入合并树，但未继续为 Forge 长尾扩大自动骨架覆盖面。
- **网络**：payload-channel 自测走家族中性 `SocketTransport` loopback TCP，**不是真实 MC Netty 管线**；`ForgePayloadBridge` 入站第三路已在 `ClientPayloadBridge` / `ServerPayloadBridge` 与配置阶段钩子接上，但真实 MC Netty 完整路径、`buildPacket` RawPayload 接收侧 codec、`PacketDistributor` 真实收件人路由（PLAYER/ALL/EXCEPT/TRACKING/CHUNK/DIMENSION）与真实登录阶段握手全路径验证仍缺；旧整数 id 通道为保留兜底。
- **客户端**：进服后交互 / 渲染运行期矩阵仍未建立（round12 只跑专用服务端）；BoxLib `ClientUtils.getClient()` 未提供真实客户端实例，仅配置目录回退；CoordinatesDisplay 未被显式标为 client-only skip（静态「引用即跳过」会误伤 `dynamic-fps` 类混合模组）；Forge 渲染事件已去桩并有 `reference_check.py network` 历史观测，但未进入 round12 样本矩阵；Fabric `client/rendering/v1` 仍未建（上游既有缺口）。
- **样本矩阵**：只跑专用服务端 23 个真实样本，无玩家进服交互；样本级行为探针 N/A（L3 仅系统级 kernel_gate 1011 checks + conformance 9/9）；`BuildGuide` 识别为 Fabric 重映射样本、`outerjardemo` 为 JarJar 探针样本，二者 `constructed=false`；`wthit` 亦为 success 但 `constructed=false`（未由生命周期标记确认入口点构造）；`level1_constructed` 16/23，3 个 success 样本 `constructed=false`，计入 success 仅表示 `Done` 且无样本失败链；`success` 不代表客户端功能 / 渲染已验证。
- **机制层 17 项扩展机制**：合并上游后最新判定为 **12 已有/等价、4 半有、1 没有（不建议 1:1）**，详见 `docs/LOADER_FEATURES.md`。
- **非 Forge 交付**：PR #15 已合并进 `upstream/main`（`9afa5fd`）；最终合并树中的非 Forge L0/L3/L1 与 world 场景随上游保留，旧 `longtail/non-forge` 等归档分支不合入 `longtail/forge`（详见 `docs/LONGTAIL_NONFORGE_ISOLATION.md` §5.1 / §5.6）。
