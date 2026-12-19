# P5 清理文档 + Tier B 真实 mod 回归汇总（第六轮）

- 分支：`p5/cleanup-tierb`（基于 `forge-compat-p4-stage-bch` 440e676）
- 范围：方案 §5 P5（文档/退役规划/开关台账）+ §8.3 Tier B 首批真实 1.21.1 Forge mod 回归
- 边界：未修改任何活跃旧代码、未翻改兼容开关默认值；未改动 `tools/kernel_gate.sh`、共享自测、`tools/conformance.py`、`HANDOVER.md`、既有落地报告。

## 1. 交付文档清单

| 文件 | 内容 |
|---|---|
| `docs/adr/0005-platform-semantics-and-version-following.md` | 六条不变量（引用 ADR-0001 I1–I6）、Fabric/Forge/NeoForge 平台语义差异表、版本跟随策略（MC 锁线 1.21.1、上游 Mixin/Extras 跟随、G1–G5 门槛） |
| `docs/COMPAT_SWITCHES.md` | 源码核实的全部 `-Dpuzzle.*` 系统属性：属性名、默认值、作用、涉及类、退役条件；分运行身份 / Mixin 与兼容旁路 / 家族 opt-in / 调试开关四组 |
| `CONTRIBUTING.md` | 环境、构建、门禁、探针与 Tier B 命令、文件头规范、边界不变量、受保护文件（含 `tools/pdt-go/audit.go`）、开关登记与提交规范 |
| `docs/P5_CLEANUP_PLAN.md` | 旧 shim / 兼容旁路退役清单：对照 family 阶段 A–H 覆盖，标注可退役 / 保留一版本周期 / 回滚开关，附 go/no-go 通用门槛 |
| `docs/FORGE_COMPAT.md` | 顶部现状段追加第六轮更新（与本轮实测一致）；原有 §1–§1.3 内容未改写 |
| `docs/round6/tier-b-report.md` | Tier B 逐模组明细：版本 / 来源 URL / 许可 / SHA-256 / 侧 / 状态 / 进世界 / 耗时 / 归因与关键日志 |
| `conformance/matrix-report.json` | 向后兼容扩展：保留原 `network`/`entries`，新增 `tier_b_round6` 结构化结果块 |

## 2. Tier B 回归结果概要

- 队列：18 个样本（9 个 Modrinth 下载的真实 Forge 1.21.1 mod + 9 个本地仓既有样本）。
- 结果分布：**构造/注册成功 9**，**构造失败 4**，**客户端专属·服务端跳过 5**；18/18 隔离服务端均到达 `Done (`。
- 成功（9）：dynamic-fps、betterf3、searchables、shulkerboxtooltip、cloth-config、macrokeybinds、boxlib、guiscalekeys、nochatreports。
- 失败（4）及归因：
  - `jei`：缺 `net.mezzdev.config.api.Configs`（MezzConfig API 依赖未随包提供）。
  - `clumps`：缺 Forge 事件载荷 `net.minecraftforge.event.entity.player.PlayerXpEvent$PickupXp`；另有访问器 Mixin 非法类加载告警。
  - `enchdesc`：缺 `net.darkhax.bookshelf.common.api.service.Services`（Bookshelf 库依赖未随包提供）。
  - `coordinatesdisplay`：缺 `dev.boxadactle.boxlib.gui.config.BOptionScreen`（BoxLib GUI 类；单模组隔离运行时依赖组合不完整）。
- 客户端专属跳过（5）：entityculling、controlling、daycount、mousetweaks、tagtooltips（服务端按 `clientSideOnly` 跳过，不计失败）。

### 2.1 方案 §8.3 原始目标可得性

| Slug | Modrinth 1.21.1 标签 | 结论 |
|---|---|---|
| jei | forge | 已下载（构造失败，缺 MezzConfig API） |
| create | neoforge | 无 Forge 渠道 |
| architectury-api | fabric, neoforge | 无 Forge 渠道 |
| curios | neoforge | 无 Forge 渠道 |
| jade | fabric, neoforge, quilt | 无 Forge 渠道 |
| appleskin | fabric, neoforge | 无 Forge 渠道 |
| patchouli | fabric, neoforge, quilt | 无 Forge 渠道 |
| farmers-delight | neoforge | 无 Forge 渠道 |

Forge 构建通常发布在 CurseForge；本轮无 CurseForge API 凭据，未伪造下载记录。按方案以同渠道可下载的真实 Forge 1.21.1 mod 合理替换，元数据/哈希/许可见 `tier-b-report.md`。

## 3. 验证记录（本轮本机实测）

| 命令 | 退出码 | 结果 |
|---|---|---|
| `./build.sh` | 0 | 构建成功（JDK 21 + `PUZZLE_META`/`PUZZLE_VERSION_JSON`） |
| `./tools/kernel_gate.sh` | 0 | 边界 I1/I2 PASS（kernel files=34, violations=0, advisories=13 未新增）；`KernelPipelineSelfTest` 36/0；`PatchRulesSelfTest` 35/0；`KernelMappingSelfTest` 44/0；`PlatformForgeFamilySelfTest` 160/0 |

## 4. 诚实限制与合并注意点

1. **口径限制**：服务端 `Done (` 只证明隔离服务端启动并进入世界；客户端专属 mod 的真实界面/交互表现本轮未做离屏客户端回归，服务端跳过结论不能代表客户端可用。
2. **失败归因边界**：4 个失败中 2 个为缺第三方依赖库（MezzConfig、Bookshelf），1 个为依赖组合不完整（BoxLib GUI 类），1 个为缺 Forge 事件载荷；均不等于 Puzzle 内核缺陷，但事件载荷缺口（`PlayerXpEvent`）应记入后续 shim 补齐清单。
3. **family 阶段进展（整合后更新）**：阶段 D（注册表委托 `DeferredRegister`/`RegistryObject`/`RegisterEvent` → `RegistryService`，ADR-0006）、E（capability/AttachmentService，ADR-0007）、F（网络 ChannelService，ADR-0008）、G（配置/资源包证据 + Tier A CI，ADR-0009）已在 round6 集成分支落地（D 走 opt-in `-Dpuzzle.platform.family.registry=true`，E/F/G 为 shim/family 契约层）；旧 shim 仍是默认路径，属在役代码，**不得**按 P5 清单提前退役（见 `P5_CLEANUP_PLAN.md` §2.6）。
4. **矩阵报告兼容**：`matrix-report.json` 原有 `entries`（历史 skip 清单）原样保留；本轮结果只追加在 `tier_b_round6` 块，下游读取旧字段不受影响。
5. **与既有文档的交集**：
   - `FORGE_COMPAT.md` §1.3 的 6-mod 离屏客户端基线仍为客户端侧证据；本轮 Tier B 为服务端隔离矩阵，两者口径不同，未互相覆盖。
   - `ADR-0004` §5 遗留清单中“P5 清理 + 贡献指南 / Tier B 矩阵”两项，由本轮文档与报告部分回应；阶段 D/E/F/G 与 P3 真实注入差分已在 round6 其他并行工作流落地（ADR-0006–0010），P5 旧 shim 退役仍按 `P5_CLEANUP_PLAN.md` 门槛推进。
   - `PROGRESS.md` 混合实例最终状态（c2me/lithium/owo/REI 等外部不兼容判定）未在本轮改动。
6. **忽略区**：下载 jar、逐模组日志、`_results.json`/`_fetch.json` 均在 `conformance/build/`（git 忽略区），不入库；入库的只有报告、台账、ADR、贡献指南与矩阵 JSON。
7. **未 push**：提交仅落在本地 `p5/cleanup-tierb` 分支，未推送远端。
