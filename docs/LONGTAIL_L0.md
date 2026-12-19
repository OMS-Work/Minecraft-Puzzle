<!-- Minecraft Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete. -->
# 长尾兼容 L0：API 缺口账本 + 首批样本矩阵

> 对应方案稿 `docs/LONGTAIL_PLAN.md` §2.1（缺口账本）与 §2.4（长尾样本矩阵）的 **L0 里程碑**。
> 基线提交 `26c91ab`，工作树分支 `longtail/l0-ledger`。本文档只记录本工作树内新增的工具、清单与报告；未改动主 checkout 的任何文件，未修改任何 mod jar。

## 1. 交付物一览

| 交付物 | 路径 | 说明 |
|---|---|---|
| 缺口账本工具 | `tools/api_ledger.py` | 离线常量池扫描 + 吸收 `pdt missing --json`；无第三方依赖，Python 3 标准库 |
| 样本清单生成器 | `tools/build_longtail_manifest.py` | 汇总本地池 + Modrinth 补足，按 modId/文件名去重，算 sha256，推断 loader/side/前置依赖/下载分层 |
| 样本矩阵清单 | `conformance/tier-b/manifest-longtail.json` | 117 个 1.21.1 样本（jar 只引用路径，不复制进 git） |
| 账本报告（自动刷新） | `build/reports/api-ledger.md` / `api-ledger.json` | Top 20 + 全量账目、分类、状态、probe、归因预测 |
| 本报告 | `docs/LONGTAIL_L0.md` | 口径、统计、验证记录与诚实限制 |

`build/` 为构建产物目录，可随时刷新；样本 jar 不入库（`.gitignore` 已排除 `build/`、`matrix/`、`run-test/`、`libs/*.jar`）。

## 2. 一键刷新账本

```powershell
# 1)（可选）重建样本清单：本地池优先，Modrinth 补足三生态；--offline 只复用本地与已缓存分层
python tools/build_longtail_manifest.py --offline

# 2) 扫描清单样本，刷新 build/reports/api-ledger.{md,json}
python tools/api_ledger.py --refresh --top 20
```

`api_ledger.py` CLI：

| 参数 | 作用 |
|---|---|
| `--refresh` | 扫描默认清单 `conformance/tier-b/manifest-longtail.json` |
| `--samples <manifest.json>` | 指定其它样本清单 |
| `--out <dir>` | 输出目录（默认 `build/reports`） |
| `--json` | 同时把账本 JSON 打到 stdout |
| `--top N` | Top N 条目（默认 20） |
| `--no-pdt` | 跳过 `pdt missing --json` 吸收，纯离线扫描 |

判定「已有」的基线集合：`build/puzzle.jar`、`plus-shim.jar`、`build/classes`、四个 shim 源码树（`forge-shim/src`、`neoforge-shim/src`、`fabric-api-shim/src`、`plus-shim/src`）、`run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar`、`libs/*.jar`。

## 3. 样本矩阵统计（本次刷新）

| 维度 | 分布 |
|---|---|
| 样本总数 | **117**（不可读 0） |
| 按加载器 | forge 34 · fabric 32 · neoforge 49 · unknown 2 |
| 按侧 | client 41 · both 65 · unknown 11 |
| 按来源 | tier-b-cache 20 · local-pool 52 · modrinth 45 |
| 按下载分层 | high 23 · low 1 · unknown 93 |
| 缺口符号总数 | **6245** |
| 按分类 | ①纯形状 946 · ②要一点语义 2256 · ③要行为桥 935 · ④要渲染 2108 |
| 按状态 | 缺失 5280 · 已有手写 shim 397 · 形状桩 568 |
| 归因预测 | 缺类 55 · 缺方法/字段 32 · 语义不符 0 · 客户端 0 · 版本/未判定 30 |

> 归因预测口径：一个样本先按「缺类 → 缺方法/字段 → 语义不符 → 客户端 → 版本/未判定」定级。本次样本里命中形状桩的样本同时也有缺失成员，故归入「缺方法/字段」；纯桩样本未出现，「语义不符」为 0。

### 样本字段

每个样本记录：`mod_id`、`file`、`path`（绝对路径，jar 不入库）、`sha256`、`loader`、`mc_version=1.21.1`、`side`（client/server/both/unknown）、`third_party_deps`（非 minecraft/forge/neoforge/fabricloader/fabric-api 的前置）、`embedded_deps`（JarJar 内嵌 jar 名）、`downloads_tier`（high/mid/low/unknown）、`source`、`demo`、`is_prereq`。

去重口径：先按 modId（小写），缺失再按规范化文件名；优先级 tier-b-cache → local-pool → modrinth。同 modId 的 Fabric/Forge 变体只保留一份。

## 4. Top 20 缺口（score = 命中样本数 × 调用点数）

| # | score | 样本 | 调用点 | 分类 | 状态 | 符号 | probe |
|---|------:|-----:|-------:|------|------|------|-------|
| 1 | 1416 | 8 | 177 | ③要行为桥 | 缺失 | `dev/architectury/networking/NetworkManager` | probe-network |
| 2 | 1032 | 6 | 103 | ①纯形状 | 已有手写 shim | `neoforged/registries/DeferredItem#get` | probe-registry |
| 3 | 945 | 9 | 48 | ②要一点语义 | 形状桩 | `neoforged/event/tick/PlayerTickEvent$Post#getEntity` | probe-lifecycle |
| 4 | 918 | 17 | 54 | ②要一点语义 | 形状桩 | `neoforged/common/ModConfigSpec$BooleanValue#get` | probe-lifecycle |
| 5 | 824 | 8 | 103 | ③要行为桥 | 缺失 | `architectury/networking/NetworkManager$PacketContext` | probe-network |
| 6 | 759 | 33 | 23 | ①纯形状 | 缺失 | `fabricmc/fabric/api/util/TriState` | probe-linkage |
| 7 | 595 | 35 | 17 | ①纯形状 | 缺失 | `minecraftforge/forgespi/language/IModInfo` | probe-linkage |
| 8 | 416 | 16 | 26 | ④要渲染 | 缺失 | `fabricmc/fabric/api/renderer/v1/mesh/QuadView` | （无渲染 probe） |
| 9 | 384 | 8 | 48 | ②要一点语义 | 缺失 | `architectury/event/EventFactory` | probe-linkage |
| 10 | 360 | 8 | 45 | ②要一点语义 | 缺失 | `architectury/event/Event` | probe-linkage |
| 11 | 348 | 12 | 29 | ②要一点语义 | 形状桩 | `neoforged/common/ModConfigSpec$IntValue#get` | probe-lifecycle |
| 12 | 332 | 4 | 12 | ③要行为桥 | 缺失 | `architectury/networking/NetworkManager$PacketContext#queue` | probe-network |
| 13 | 315 | 21 | 15 | ④要渲染 | 缺失 | `fabricmc/fabric/api/client/event/lifecycle/v1/ClientTickEvents` | （无渲染 probe） |
| 14 | 315 | 15 | 21 | ④要渲染 | 缺失 | `fabricmc/fabric/api/renderer/v1/render/RenderContext` | （无渲染 probe） |
| 15 | 280 | 8 | 35 | ②要一点语义 | 形状桩 | `neoforged/common/ModConfigSpec$DoubleValue#get` | probe-lifecycle |
| 16 | 260 | 13 | 20 | ②要一点语义 | 形状桩 | `neoforged/event/entity/player/PlayerEvent$PlayerLoggedInEvent#getEntity` | probe-lifecycle |
| 17 | 240 | 15 | 16 | ④要渲染 | 缺失 | `fabricmc/fabric/api/renderer/v1/mesh/QuadEmitter` | （无渲染 probe） |
| 18 | 225 | 15 | 15 | ④要渲染 | 缺失 | `fabricmc/fabric/api/renderer/v1/material/RenderMaterial` | （无渲染 probe） |
| 19 | 225 | 15 | 15 | ④要渲染 | 缺失 | `fabricmc/fabric/api/renderer/v1/mesh/MutableQuadView` | （无渲染 probe） |
| 20 | 216 | 6 | 36 | ②要一点语义 | 缺失 | `architectury/registry/registries/RegistrySupplier` | probe-registry |

受影响样本（Top 条目示例，完整名单见 `api-ledger.json` 各条 `samples` 字段）：

- **Architectury 网络/事件/注册面**（#1/#5/#9/#10/#12/#20）：FTB Teams、FTB Quests、aaa_particles、结构指南针、ultraman_mod、collective 等。
- **NeoForge 配置/事件桩**（#3/#4/#11/#15/#16）：powerful_dummy、PlayerRevive、asteorbar、ExplorersCompass、sophisticatedbackpacks、server_expansion、Jade 等。
- **Fabric 渲染 API 面**（#8/#13/#14/#17/#18/#19）：sodium、continuity、Jade、lambdynamiclights、architectury-fabric 等；`fabric-api-shim` 目前只有 keybinding/networking，`rendering-v1` 模块尚未建。

## 5. 分类判定规则

判定顺序：**④渲染 → ③行为桥 → ②语义 → ①形状**；关键词对 owner/name/descriptor 做小写子串匹配。

- **①纯形状**：数据类 / 枚举 / 常量 / 空接口，未命中下面任何关键词。
- **②要一点语义**：注册表（registry/DeferredRegister/RegistryObject）、事件总线（event/EventBus/subscribe）、配置（config/ConfigSpec/ModConfig）、标签（tag）、模组容器（ModContainer/FML/ModList/LoadingModList）、配方/战利品/资源重载（recipe/loot/reloadlistener/resource）。
- **③要行为桥**：能力（capabilit）、数据组件（DataComponent/ComponentType）、流体（fluid）、网络（channel/payload/packet/distributor/network）、物品处理（ItemHandler/ItemStackHandler/ItemHandlerHelper）、附件（attachment）、能量（energy）、存储/传输（storage/transfer）。对照 `docs/FORGE_COMPAT.md` §7.4。
- **④要渲染**：client、render、gui、screen、overlay、hud、texture、sprite、model、particle、shader、font、colorhandler、keybind/keymapping、mouse、input。

## 6. 状态口径

- **缺失**：owner 类不在 Puzzle 基线提供集合内。
- **已有手写 shim**：owner 类来自四个 shim 源码树之一。
- **形状桩**：owner 类由基线产物（jar/classes）提供，但引用的成员在提供符号索引中缺失——即「形状在、行为未接」。

probe 映射（按关键词优先匹配 `conformance/tier-a/probe-*`）：

| probe | 命中关键词 |
|---|---|
| probe-capability | capabilit / attachment / token |
| probe-network | channel / payload / packet / network / distributor |
| probe-registry | registry / deferred / registryobject / tagkey |
| probe-lifecycle | fml / modcontainer / modlist / loadingmodlist / config / configspec / modconfig |
| probe-resource | resource / resourcepack / recipe / loot / reloadlistener / pack |
| probe-mixin | mixin / accessor / invoker / /aw/ / /at |
| （空） | render / client / gui / screen / overlay / hud / particle / model / texture / keybind / mouse |
| probe-linkage | 兜底 |

## 7. 失败/缺口自动归因规则

构造阶段预计失败原因按样本逐条定级：

- **缺类**：样本引用的 owner 类整体缺失（基线提供集合内不存在）。
- **缺方法/字段**：类已提供，但引用的成员缺失（含形状桩上的未接成员）。
- **语义不符**：命中形状桩——类在基线里，但行为未接（纯桩样本定级此项）。
- **客户端**：缺口落在渲染/客户端面。
- **版本/未判定**：离线常量池无法归因；版本面（仅支持 1.21.1）不在本里程碑范围。

## 8. 验证记录

以下命令均在工作树 `E:\Minecraft-Puzzle-wt\l0-ledger` 实际执行：

| 命令 | 结果 |
|---|---|
| `python -m py_compile tools/api_ledger.py tools/build_longtail_manifest.py` | 通过（无语法错误） |
| `python tools/check_boundaries.py` | `kernel files=43 packages=7 violations=0 advisories=13`，**PASS (I1/I2)**；advisory 为既有内核层提示，本次未改内核 |
| `./pdt audit`（Go 便携链 `GOROOT=E:\_puzzle-scratch\go\go`） | `tools checked: 90 · java files scanned: 1102 · compat classes: 218 · unused imports (heuristic): 77 · problems: 0`，**0 problems** |
| `python tools/api_ledger.py --refresh --top 20` | 产出非空 `build/reports/api-ledger.md` + `api-ledger.json`；`samples=117 missing_symbols=6245`；可重复执行 |
| `python tools/build_longtail_manifest.py --offline` | `samples=117`；JSON 可解析；sha256 全部 64 位且与磁盘文件复核一致；无重复 modId；无缺失文件、无 0 字节 jar |
| `./pdt missing --json`（被账本吸收） | `attempted=True available=True — absorbed pdt missing --json`；嵌套 JarJar（`META-INF/jars`、`META-INF/jarjar`）已扫描并入账 |

## 9. 诚实限制与未达成项

- **未跑运行期**：本次 L0 只做离线常量池扫描与清单统计，**没有**对样本做真实服务端/客户端构造或进世界验证；账本里的「预计失败原因」是静态推断，不等于运行期结论。L1/L2 再补真连接、真进世界的三级指标。
- **下载分层不全**：本地池 72 个样本未走 Modrinth 查询，分层记 `unknown`；Modrinth 查询有 21 个超时未命中，同样记 `unknown`。high 23 / low 1 仅覆盖成功查到的部分。
- **side 推断不全**：Forge/NeoForge 的 `mods.toml` 常缺 `side` 字段，记 `unknown`（11 个）；Fabric 按 `environment` 与 entrypoints 推断。
- **分类/probe 是关键词启发式**：边界包名（如 Architectury 事件、Fabric 客户端生命周期）可能归类偏差；后续按真实模组报错校准规则表。
- **第三方前置库本身未提供**：Architectury、Balm、cloth-config、geckolib、ftb-library、kotlinforforge 等前置不在 Puzzle 基线内；样本脱离前置库单独构造时，相关类会报「缺失」，这属于前置依赖缺口，不计入 Puzzle 自有 API 未覆盖。
- **Fabric 渲染模块尚未建**：`fabric-api-shim` 的 `client/rendering/v1` 目前只有 keybinding/networking 周边，渲染类缺口（QuadView/RenderContext/QuadEmitter/RenderMaterial 等）集中且量大，是 L2 的重点。
- **版本面不在范围**：非 1.21.1 的引用、版本区间表达式兼容性未判定。
- **嵌套 jar 计数**：JarJar 内嵌模块（如 sodium 内的 fabric-renderer-api）的引用折叠进宿主样本的调用点数，未单独立账。
