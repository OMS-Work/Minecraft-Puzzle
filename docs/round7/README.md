# Round7：P4 阶段 D 切默认 + 阶段 E 对象创建钩子 + Tier B 默认参数回归

> 基线：`forge-compat-p4-round6` HEAD `b632183`（round6 整合 `c1fc706` + 上游 `e054000`/`afba371` 许可证头统一）。
> 本轮三条工作流：WS-1 阶段 D 注册表委托切默认、WS-2 阶段 E 对象创建钩子、WS-3 整合树默认参数 Tier B 回归。
> 各工作流细节见：`d-default.md`、`e-creation-hooks.md`、`tier-b-report.md`；上一轮见 [round6/README.md](../round6/README.md)。
> **后续进展见 [round8/README.md](../round8/README.md)**：P5 清理第一批已删除 `puzzle.platform.family.registry` 开关与旧注册表直写/Pending 回退路径（family `RegistryService` 成为唯一注册路径）；本文中 `=false` 回退记录为 round7 历史事实。

## 1. 工作流与提交

| 工作流 | 分支 | 提交 | 基线 | 交付 |
|---|---|---|---|---|
| WS-1 阶段 D 切默认 | `p4/d-default` | `f98a15f` | `b632183` | `puzzle.platform.family.registry` 默认启用（显式 `=false` 退回旧路径）；`RegisterEvent.getForgeRegistry()` 最小真实 `IForgeRegistry` 视图；family 路径构造绑定 NeoForge `DeferredHolder`（不入 Pending 队列）；registry 自测 106→111；`docs/round7/d-default.md`、`COMPAT_SWITCHES.md`、ADR-0006 注记 |
| WS-2 阶段 E 对象创建钩子 | `p4/e-creation-hooks` | `235ccac` | `b632183` | `AttachCreationHookCompat`（构造器尾部注入）+ `CapabilityAttachBridge`（四类对象事件投递/解析）+ `CompatPatches` 注册；Entity/BlockEntity/ItemStack/Level 创建时自动挂载 provider；attachment 自测 58→62；`docs/round7/e-creation-hooks.md`、ADR-0007 注记、probe-capability 真实对象证据 |
| WS-3 整合 + Tier B 默认回归 | `p4/round7-tierb` | `dde7412`（merge `f9220e9` + `dde7412`）→ 本文档提交 | `b632183` | 合并 WS-1 + WS-2；默认参数（不传任何 `-Dpuzzle.*`）重跑 round6 同 18 样本 Tier B；`conformance/matrix-report.json` 追加 `tier_b_round7`（保留 `tier_b_round6`）；`docs/round7/tier-b-report.md`；round6/7 索引与 HANDOVER 更新 |

## 2. 整合后改动文件清单（相对 `b632183`；27 文件：A 6 / M 21 / D 0）

**新增（A）**
- `forge-shim/src/net/minecraftforge/impl/CapabilityAttachBridge.java`
- `src/main/java/dev/puzzle/compat/AttachCreationHookCompat.java`
- `docs/round7/d-default.md`
- `docs/round7/e-creation-hooks.md`
- `docs/round7/tier-b-report.md`
- `docs/round7/README.md`

**修改（M）**
- 阶段 D：`forge-shim/src/net/minecraftforge/registries/{ForgeRegistryBridge,DeferredRegister,RegistryObject,RegisterEvent}.java`、`forge-shim/src/net/minecraftforge/impl/ForgeRegisterEventDriver.java`、`tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java`、`conformance/tier-a/probe-registry/src/dev/puzzle/conformance/registry/ProbeRegistry.java`、`conformance/tier-a/probe-registry/probe.json`、`docs/COMPAT_SWITCHES.md`、`docs/adr/0006-forge-family-registry.md`
- 阶段 E：`src/main/java/dev/puzzle/compat/CompatPatches.java`、`forge-shim/src/net/minecraftforge/event/AttachCapabilitiesEvent.java`、`tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java`、`conformance/tier-a/probe-capability/src/dev/puzzle/conformance/capability/ProbeCapability.java`、`conformance/tier-a/probe-capability/probe.json`、`docs/adr/0007-forge-family-attachment.md`、`docs/round6/e-capability.md`、`conformance/report.json`
- 索引/矩阵（WS-3）：`docs/HANDOVER.md`、`docs/round6/README.md`、`docs/round6/tier-b-report.md`、`conformance/matrix-report.json`

> 两个分支改动文件无交集；新增文件在 `b632183`（已含 `afba371` 标准头）基线上直接按新 AGPL 标准头编写，无需像 round6 那样补头。

## 3. 整合后实测（本机，2026-12-19）

环境：Windows + Git Bash；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`；`PUZZLE_META` / `PUZZLE_VERSION_JSON` 指向本机 1.21.1-NeoForge 21.1.268；`unset _JAVA_OPTIONS`。

| 项 | 结果 |
|---|---|
| `./build.sh` | **EXIT=0** |
| `./tools/kernel_gate.sh` | **EXIT=0**：边界 `kernel files=34 violations=0 advisories=13` PASS；`kernel-pipeline` 36/0；`patch-rules` 35/0；`kernel-mapping` 44/0；`platform-forge-family` 160/0；**registry 111/0**（+5 开关语义）；**attachment 62/0**（+4 钩子/解析）；`network` 20/0 → 合计 **468 checks / 0 failed**（round6 459，未退化） |
| `python tools/conformance.py build` | **EXIT=0** `compiled=8 skipped=0` |
| `python tools/conformance.py run --timeout 90 --port 26931` | **EXIT=0** `run: pass (ok)`；`Done (5.537s)`（整合树实测；WS-1 独立树为 `Done (5.013s)`） |
| `python tools/conformance.py verify` | **EXIT=0** `pass=8 skip=0 fail=0 total=8`（8/8 PASS）；`probe-registry` 输出 `family delegation=enabled frozen=true staged=1 landed=1 snapshot=1`、`postFreezeRejected=true`、`item present=true resolved=probe-registry:probe_item`、`forgeRegistry=non-null`；`probe-capability` 输出 5 条 `real-attach type=... resolve present=true`（ItemStack / ServerLevel / MinecartChest / ChestBlockEntity / SpawnerBlockEntity） |
| 默认服务端烟测（6 模组+BoxLib，默认参数） | `SMOKE_EXIT=124`（timeout 预期）、`ERROR` 0、`Done (1.113s)!`；日志含 `platform-forge-family registry delegation enabled (... default-on; =false falls back to legacy path); staging through RegistryService (STAGED)`、`family registry landed 1 entry for minecraft:item`、`registry frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0` |
| 显式 `-Dpuzzle.platform.family.registry=false` 回退（WS-1 独立树） | probe-registry：`family delegation=disabled frozen=false staged=0 landed=0 snapshot=0`、`item present=true resolved=probe-registry:probe_item`、`forgeRegistry=non-null`；旧路径烟测 `Done (1.351s)`、ERROR 0 |
| **Tier B 默认参数回归**（18 样本，隔离服务端端口 26651–26668） | 18/18 到 `Done (`；**构造/注册成功 9、构造失败 4、客户端专属跳过 5**——与 round6 逐样本一致、无回归；11/18 日志含 `registry delegation enabled` + `registry frozen: staged=0 resolved=0 landed=0 snapshot=0 failures=0`、0 个 `disabled`；其余 7 个未进入 `ForgeRegisterEventDriver`（round6 同一集合亦如此）；详见 `tier-b-report.md` |

## 4. 诚实限制（沿用并更新各工作流）

- **D（默认启用）**：`RegisterEvent.getForgeRegistry()` 为最小 `IForgeRegistry` 视图（未建模 Forge 注册表生命周期回调/快照/委托持有者/标签管理器）；family 路径的 NeoForge `DeferredHolder` 仅构造绑定、不入 NeoForge Pending 队列（依赖 NeoForge `entries` / registrate `lateBindRegistrate` 的机制仍不适用）；跨注册表写入时序沿用 `freeze()` 兜底；客户端晚构造 Forge mod 的 `fireForLateBuses` 未在客户端验证；`=false` 回退路径只做了探针+6 模组烟测，未重跑完整 Tier B。
- **E（创建钩子）**：四类对象创建时自动投递 `AttachCapabilitiesEvent` 并挂入 `AttachmentService`，经 `CapabilityAttachBridge.resolve(...)` 按对象解析；**未**向原版根类 graft Forge `getCapability(Capability, Direction)` 方法；对象摘除/卸载的 `LazyOptional.invalidate()` 与 dispatcher 摘除时序未接；无 `CapabilityStorage`/序列化/网络同步；事件总线未按泛型类型过滤 `AttachCapabilitiesEvent<Entity>` 等监听者。
- **Tier B**：仅服务端隔离矩阵，客户端专属样本的真实界面/交互未做离屏客户端回归；4 个失败归因与 round6 完全一致（MezzConfig/Bookshelf 缺依赖、BoxLib GUI 依赖组合不完整、`PlayerXpEvent$PickupXp` 缺事件载荷），非阶段 D 回归；9 个 Modrinth jar 复用缓存并校验 SHA-256（9/9 一致），未重新下载；7 个样本（与 round6 同集合）未触发 Forge 注册事件驱动，默认路径未在这 7 个样本上实际执行。
- **既有问题**：`CoordinatesDisplayForge` 在专用服务端构造期 NPE（BoxLib `ClientUtils.getClient()` 为 null）在默认路径与 `=false` 旧路径同位置复现，属既有问题；ERROR 级日志计数为 0。

## 5. 本轮明确未做 / 后续

- **未删除 P5 旧 shim / `compat.*`**，未改 `docs/P5_CLEANUP_PLAN.md` 退役门槛（按用户要求放在 D 默认 + Tier B 回归 + E 钩子之后）。
- 未实现阶段 E 序列化/网络同步/原版能力方法 graft；阶段 F 跨端真实连接与分侧派发、阶段 G ResourceManager 重载与 CLIENT/SERVER 配置档、P3 自研注入器仍遗留；`PlayerXpEvent$PickupXp` 等 Tier B 缺口仍在 shim 补齐清单。
- 未 push、未建/改 PR（PR #7 保持 round6 状态）；整合分支 `p4/round7-tierb` 留待主代理 rebase 到 `afba371` 并统一处理。