# Round6：P4 阶段 D/E/F/G + P3 差分 + P5 文档（round6 集成分支）

> **后续进展见 [round7/README.md](../round7/README.md)**：阶段 D 注册表委托已切为默认启用（`-Dpuzzle.platform.family.registry=false` 为退回口子）、阶段 E 补齐 Entity/BlockEntity/ItemStack/Level 对象创建钩子、默认参数重跑 Tier B 18 样本结果与 round6 一致（无回归）。

> 基线：上游 `main` `afba371`（含 `de93700` 合并的 PR #4 与本轮 `afba371` 许可证头统一）之上合并
> `forge-compat-p4-stage-bch`（第五轮 B/C/H）与 6 条并行工作流分支。
> 各工作流原始设计/限制见对应文件：`d-registry.md`、`e-capability.md`、`f-network.md`、
> `g-config-ci.md`、`p3-mixin-diff.md`、`p5-tierb.md`、`tier-b-report.md`。

## 1. 工作流与提交

| 工作流 | 分支（已合并） | 核心提交 | 交付 |
|---|---|---|---|
| WS-D 注册表委托（阶段 D） | `p4/d-registry` | `a5258a8` | `RegistryService` 窗口/延迟落地/冻结；`ForgeRegistryBridge`；`DeferredRegister`/`RegistryObject`/`RegisterEvent` 委托（opt-in `-Dpuzzle.platform.family.registry=true`）；自测 106；ADR-0006 |
| WS-E capability/附件（阶段 E） | `p4/e-capability` | `9a7c142` | family `attachment/AttachmentService`；shim `Capability`/`CapabilityToken`/`CapabilityManager`/`RegisterCapabilitiesEvent`/`LazyOptional`；`AttachCapabilitiesEvent` 镜像；自测 58；ADR-0007 |
| WS-F 网络（阶段 F） | `p4/f-network` | `2a0466d` | family `network/ChannelService` 等 8 类；`SimpleChannel`/`NetworkRegistry` 委托 + loopback 往返；自测 20；ADR-0008 |
| WS-G 配置/资源包 + Tier A CI（阶段 G） | `p4/g-config-ci` | `a1600f7` | `probe-resource` 数据包回读 + COMMON `ForgeConfigSpec` 落盘回读；`conformance.py verify` 契约断言；`tools/tier_a_gate.sh`；ADR-0009 |
| WS-P3 真实注入差分 + probe-mixin | `p3/mixin-diff` | `e52de70` | 修复 `probe-mixin` 注入冲突并补齐 `[probe-mixin]` 运行期证据；`tools/mixin_gate` 真实目标结构差分（11/11 consistent）；ADR-0010 |
| WS-P5 P5 文档 + Tier B | `p5/cleanup-tierb` | `649964f` | ADR-0005、`CONTRIBUTING.md`、`docs/COMPAT_SWITCHES.md`、`docs/P5_CLEANUP_PLAN.md`、Tier B 18 样本报告（18/18 到 `Done (`，构造/注册成功 9） |

## 2. 整合调整（主代理）

- 所有分支新增/修改的 35 个源码文件统一套用 `afba371` 的 AGPL 标准许可证头（Java 块注释 / shell、Python `#`），保留各自文件说明。
- `tools/kernel_gate.sh`：类路径在可用时追加反混淆游戏 jar（供 attachment/network 自测解析 `Direction`/`FriendlyByteBuf`）；接入 3 个新自测（Registry / Attachment / Network）。
- `tools/conformance.py`：合并 WS-F 的 netty 类路径 + WS-G 的 `probeContracts`/`verify`；`_probe_expected_lines` 兼容 `expectedRuntimeLog` 为字符串、列表或 ` / ` 拼接摘要（probe-capability / probe-network）。
- 删除 WS-E 遗留的本地辅助脚本 `run_smoke_e.sh`（硬编码本机路径，不入库）。
- 更新 `docs/COMPAT_SWITCHES.md`（补 `puzzle.platform.family.registry`）、`docs/P5_CLEANUP_PLAN.md` §2.6、`docs/round6/p5-tierb.md`、`docs/adr/0003` 顶部进展、`docs/HANDOVER.md` 顶部索引与 `g-config-ci.md` 整合复核注记。

## 3. 整合后实测（本机，2026-12-19）

| 项 | 结果 |
|---|---|
| `./build.sh` | **EXIT=0**（`build_round6.log`） |
| `./tools/kernel_gate.sh` | **EXIT=0**（`kernel_gate_round6.log`）：边界 `files=34 violations=0 advisories=13` PASS；pipeline 36/0；patch-rules 35/0；kernel-mapping 44/0；family 160/0；registry 106/0；attachment 58/0；network 20/0（合计 **459 checks / 0 failed**） |
| `python tools/conformance.py build` | **EXIT=0** `compiled=8 skipped=0` |
| `python tools/conformance.py run --timeout 120 --port 25931` | **EXIT=0** `run: pass (ok)`；`Done (4.828s)`；`failureLines` 为空（8 探针无注入失败） |
| `python tools/conformance.py verify` | **EXIT=0** `pass=8 skip=0 fail=0 total=8`（8/8 契约 PASS） |
| `./tools/tier_a_gate.sh`（`TIER_A_PORT=25931 TIER_A_TIMEOUT=120`） | **EXIT=0**，build→run→verify 8/8→report 全链路通过；运行后无残留进程 |
| `python tools/mixin_gate/run_gate.py` | **EXIT=0**（27 上游类 / 10 Extras 可加载） |
| `python tools/mixin_gate/diff_harness.py` | **EXIT=0** `features: total=11 consistent=11 diff=0 skip=0 failed=0` |
| 服务端烟测（默认，6 模组+BoxLib） | `SERVER_EXIT=124`（timeout 预期）、`ERROR` 0、`Done (1.235s)!`（`server_round6.log`） |
| 服务端烟测（opt-in `registry+access+profiles`） | `SERVER_EXIT=124`、`ERROR` 0、`Done (1.270s)!`；日志含 profiles registered、AT `561 entries/352 classes/558 rules` + `family AT applied` 3 类、`registry delegation enabled` / `landed 1 entry for minecraft:item` / `frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0`（`server_round6_optin.log`） |

## 4. 诚实限制（沿用各工作流）

- **D**：默认关闭（opt-in 才走 `RegistryService`）；开启属性的 6 模组+BoxLib 烟测已跑（0 ERROR），客户端未跑；`RegisterEvent.getForgeRegistry()` 仍为 null；开启后 `DeferredRegister` 不再镜像进 NeoForge `DeferredHolder`。
- **E**：能力挂载依赖合成 owner（Entity/BlockEntity/ItemStack/Level 创建钩子未补丁）；无 `CapabilityStorage`/序列化/网络同步；`RegisterCapabilitiesEvent` 时序待 Tier B 校准。
- **F**：仅同 JVM loopback 队列，不建立 socket、不做分侧/路由/线程切换/版本协商。
- **G**：数据包回读走探针 jar 类加载器资源路径（ResourceManager/重载监听未接）；配置仅验证 COMMON 档服务端读写落盘回读。
- **P3**：离线 harness 的 11 族 passthrough 结构一致不等于注入匹配；真实注入通过由 conformance `probe-mixin` 验证；自研原生注入器未实现，按 unsupported 记录；默认引擎仍为 upstream。
- **P5/Tier B**：Tier B 18 样本为 Modrinth 下载 9 + 本地 9；方案 §8.3 原始 8 个目标仅 `jei` 在 Modrinth 有 Forge 1.21.1 渠道（缺依赖 `MezzConfig` 构造失败），其余以可得的 1.21.1 样本替换；服务端 `Done (` 不代表客户端可用，客户端专属 5 个被跳过；`PlayerXpEvent$PickupXp` 缺口进入 shim 补齐清单；旧 shim 未删除。

## 5. 仍未完成（后续波次）

- 阶段 D 切默认并做 6 模组/Tier B 回归；阶段 E 对象创建钩子、序列化与真实 dispatcher 生命周期。
- 阶段 F 跨端真实连接（客户端↔服务端）、payload 分侧派发；阶段 G ResourceManager 资源包/数据包重载与 CLIENT/SERVER 配置档。
- P5 旧 shim/`compat.*` 实际退役（按 `docs/P5_CLEANUP_PLAN.md` 门槛）与 `PlayerXpEvent` 等 Tier B 暴露缺口。
- P3 自研注入器如要继续保留需补齐真实注入能力（当前默认 upstream，自研仅实验）。