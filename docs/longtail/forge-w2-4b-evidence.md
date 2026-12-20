# Forge W2-4b 缺类补齐证据（基线 87009ff）

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

范围：Tier B 四个 failed 样本的下一层 blocker。所有改动均为 forge-shim 形状/语义类（Forge-only），
未改共享内核。第三方库（MezzConfig / BoxLib / Bookshelf）类仅作为“未安装依赖 mod 时的回退形状”，
真实库 jar 存在时由 GameClassLoader 的本地类优先加载。

## 改动类

- `net.minecraftforge.event.network.CustomPayloadEvent` + `$Context`：按 Forge 52.1.21 参考件复刻
  `getChannel/getPayloadObject/getPayload/getSource/getLoginIndex` 与 `Context.isClientSide/isServerSide/
  getSender/getConnection/attr/setPacketHandled/getPacketHandled/enqueueWork`。`SimpleChannel` 的
  consumer 第二参数改为 `CustomPayloadEvent.Context`（1.21.1 真实签名），`MessageBuilder.add()` 返回
  `SimpleChannel`；`ForgePayloadBridge` + `InboundPeer` + `RealConnectionDispatcher` 为真实入站派发
  捕获并透传 Connection / ServerPlayer，使 `getSender()` 在服务端返回真实玩家。
- `net.mezzdev.config.api.Configs`（及 `IConfigRegistration` / `IConfigSchema` /
  `IConfigSchemaBuilder` / `IConfigCategoryBuilder` / `IConfigValueBuilder` / `IConfigValue`）：
  JEI 服务端配置路径的最小内存实现（布尔值保留声明默认值，schema 无落盘路径）。
- `dev.boxadactle.boxlib.gui.config.BOptionScreen` / `BOptionEntry` / `BOptionHelper`：
  BoxLib 14.4.2 形状，父子屏与抽象方法签名与 CoordinatesDisplay `ConfigScreen` 对齐；
  客户端交互控件未实现。
- `net.darkhax.bookshelf.common.api.service.Services` + `net.darkhax.bookshelf.common.api.util.IPlatformHelper`：
  `Services.PLATFORM.isPhysicalClient()` 依据 `FMLEnvironment.dist`；其它 Bookshelf 服务未实现。

## 门禁（2026-12-20，本分支 HEAD 前工作树）

- `./build.sh` → EXIT 0（`built build/puzzle.jar`）
- `./tools/kernel_gate.sh` → EXIT 0；checks=556（36+35+44+169+108+100+42+22），0 failed
- `python tools/conformance.py build && run --timeout 180 --port 27204 && verify` → 8/8 PASS；
  probe-network 输出 `roundtrip ok seq=1 greeting=puzzle-loopback serverSide=true clientSide=false handled=true`
- `./pdt issues --fail-on P0` → EXIT 0（P0=0 P1=0 P2=0）
- `./pdt audit` → EXIT 0（problems: 0，1130 java files scanned）

## Tier B 单样本复测（server，隔离 run 目录，入世判定 `Done (`）

| 样本 | before | after |
|---|---|---|
| asteorbar-forge-1.21.1-1.5.3 | 构造失败：`NoClassDefFoundError: net/minecraftforge/event/network/CustomPayloadEvent$Context`（conformance/build/tier-b-run-forge-w24，w2-4 基线） | **success**：constructed=true world=true，无 mod failed（conformance/build/tier-b-run-forge-w24b） |
| jei-1.21.1-forge-19.76.1.484 | 构造失败：`NoClassDefFoundError: net/mezzdev/config/api/Configs`（forge-matrix w0） | failed，但 `Configs` CNFE 已消除，下一层为 `NoSuchMethodError: net.minecraftforge.network.ChannelBuilder.payloadChannel() -> PayloadConnection`；constructed=true world=true |
| CoordinatesDisplay-forge-13.2.0 | 构造失败：`NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`（forge-matrix w0） | failed，但 `BOptionScreen` CNFE 已消除，下一层为专用服务端缺失客户端类 `NoClassDefFoundError: net/minecraft/client/gui/screens/Screen`（`ConfigScreen` transform attribution） |
| enchdesc-forge-1.21.1-21.1.11 | 构造失败：`NoClassDefFoundError: net/darkhax/bookshelf/common/api/service/Services`（forge-matrix w0） | **success**：constructed=true world=true，无 mod failed |

汇总：entered_world=4/4，success=2（asteorbar、enchdesc），failed=2（jei、CoordinatesDisplay，均为更深的下一层 blocker）。

## 残余缺口 / 诚实限制

- JEI：`ChannelBuilder.payloadChannel()` 及 `PayloadConnection` 整条 1.21.1 新 payload 通道 API 未实现；
  MezzConfig 仅覆盖服务端布尔配置注册路径，客户端 schema（addString/addEnum/add* 等）未实现。
- CoordinatesDisplay：`BOptionScreen` 形状已补齐，但专用服务端没有 `Screen`；只要 `ConfigScreen`
  被转译器加载就会在 `extends Screen` 处失败，需要“客户端类在服务端跳过转译/加载”的机制而非补类。
- Bookshelf：`Services` 仅提供 `PLATFORM` 与 `load/loadMany`，其它服务字段/SavedData/网络未实现；
  enchdesc 在专用服务端构造通过，客户端路径未验证。
- BoxLib 客户端控件（`BBooleanButton`/`BConfigScreenButton`/`BConfigButton` 等）未补齐，配置界面不可用。
- CustomPayloadEvent 仅提供事件类形状与 Context 语义，未接入 Forge 新式 `EventBus<CustomPayloadEvent>.BUS`。