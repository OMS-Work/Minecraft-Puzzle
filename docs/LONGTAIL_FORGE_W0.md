<!-- Minecraft Puzzle — Copyright (C) 2026 OMS Work! — Apache-2.0 (see LICENSE). WIP / incomplete. -->

# Longtail Forge W0-5：Forge-only 基线矩阵复测（round10）

> **2026-12-20 最终状态注记**：本文档是 round10 基线记录（`longtail/forge-matrix` @ `2719738`），现作为 `docs/LONGTAIL_FORGE_W0.md` 随最终收尾文档提交入库；round11（集成树 `forge-integration-3` @ `6b38d8b`）与 round12（合入上游前的 `forge-integration-4` @ `cc7d4a4`）为历史快照；**最终证据**是 PR 分支 `longtail/forge`（`693e7c1` + `upstream/main` @ `266b771`，合并树门禁 1011 checks / 9/9 conformance / 92 tools·1242 java·218 compat）上复跑的 `tier_b_round12_forge`，见 §9.3、`docs/FORGE_COMPAT.md` §7.6 与 `conformance/matrix-report.json`。§7.1「工作区未提交」仅描述 round10 当时状态；文中 8/8、86 tools 等为分支阶段历史数据；Forge 长尾文件头已统一 Apache-2.0。
>
> 范围：工作树 `E:\Minecraft-Puzzle-wt\forge-matrix`，分支 `longtail/forge-matrix`，HEAD `2719738`（Forge-only 基线）。
> 本轮只复跑 Tier B 18 个真实 Forge 模组 + 第二批 5 个样本的**专用服务端**结果，记录三级指标并刷新 [FORGE_COMPAT.md](FORGE_COMPAT.md) §7。

## 1. 背景与口径

- 样本 jar **只读**，不复制进 git；runner 启动时把单个样本暂存到隔离 game-dir 的 `mods/`。
- 样本来源（r9 既有缓存，未重新下载）：
  - Tier B 18：`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\`（排除 `fabdemo` / `forgedemo` / `neodemo` / `mixindemo` / `demo` 前缀）。
  - 第二批 5：`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods-r9\`（`asteorbar`、`Bookshelf`、`BuildGuide`、`outerjardemo`、`wthit`）。
- 三级指标定义：
  - **L1 构造**：`recognized`（modId/描述符被识别并出现在日志）→ `instantiated`（入口点被构造）→ `lifecycle`（构造/注册/初始化标记命中：`subscribers` / `entrypoint` / `construct` / `register` / `initialised`）。
  - **L2 进世界**：服务端输出 `Done (...)!` 且样本 `entered_world=true`；`status` 沿用 r9 口径 `success` / `skipped` / `failed`。
  - **L3 探针**：系统级探针 = kernel_gate 全绿 + conformance 8/8 PASS；**样本级探针本轮为 N/A**（本 harness 未挂样本级探针，不编造通过项）。
- 状态口径备注：`skipped` 指专用服务端 `clientSideOnly`，入口点/mixin 被清空并记 warning，不代表模组损坏。

## 2. 环境与命令

环境变量（runner 注入子进程；Git Bash 内 `unset _JAVA_OPTIONS`）：

| 变量 | 值 |
|---|---|
| `PUZZLE_JAVA_HOME` | `D:\forge\runtime\jdk-21.0.9+10` |
| `PUZZLE_META` | `E:\_puzzle-scratch\mcmeta`（指向中文整合包 `.minecraft` 的 ASCII junction，避免 classpath/argfile 中文截断） |
| `PUZZLE_VERSION_JSON` | `E:\_puzzle-scratch\mcmeta\versions\1.21.1-NeoForge_21.1.268\1.21.1-NeoForge_21.1.268.json` |

门禁命令（均在 `forge-matrix` 树内）：

```bash
# 1. 构建
./build.sh                                   # EXIT 0

# 2. kernel gate
./tools/kernel_gate.sh                        # EXIT 0

# 3. conformance：build -> run（端口 27195）-> verify
py -3 tools/conformance.py build
py -3 tools/conformance.py run --timeout 180 --port 27195
py -3 tools/conformance.py verify             # 8/8 PASS

# 4. PDT（GOROOT=E:\_puzzle-scratch\go\go）
./pdt issues --fail-on P0                     # EXIT 0（无样本日志喂入，0 P0）
./pdt audit                                   # 0 problems
```

Tier B runner（build 输出目录，**不入库**）：

- 脚本：`conformance/build/tier_b_run_forge_w0.py`
- 追加脚本：`conformance/build/append_round10_report.py`
- 隔离目录：`conformance/build/tier-b-run-forge-w0/<slug>/`（每样本独立 `server.log`、独立端口 27700+、进程树 `taskkill /T /F`、孤儿按命令行 sweep）
- 结果：`conformance/build/tier-b-run-forge-w0/_results.json`
- 端口：样本 27700 起；conformance 27195；单样本超时 120s；串行跑，样本间停顿 2.0s；瞬时早退出最多重试 1 次并记录 `attempts`。

## 3. 门禁实测结果

| 门禁 | 结果 |
|---|---|
| `./build.sh` | EXIT 0（仅既有 Unsafe/deprecation 告警，非错误） |
| `./tools/kernel_gate.sh` | EXIT 0；kernel-pipeline 36 / patch-rules 35 / kernel-mapping 44 / platform-forge-family 169 / registry 108 / attachment 100 / network 42 / config 22，**0 failures** |
| conformance `build` | 8 probes compiled（linkage / at / mixin / lifecycle / registry / capability / network / resource） |
| conformance `run` | pass (ok) |
| conformance `verify` | **pass=8 skip=0 fail=0 total=8** |
| `./pdt issues --fail-on P0` | EXIT 0（未喂入样本日志；0 P0） |
| `./pdt audit` | **0 problems**（86 tools / 1109 java / 219 compat） |

## 4. 23 样本三级指标表（r9 基线 → round10）

> `r9` 列取自 r9 矩阵报告 `tier_b_round9`（success 11 / skipped 5 / failed 7 / entered_world 21）。`L1` 为 `recognized / instantiated`，`L2` 为 `entered_world`。`—` 表示无样本级失败链。
>
> 重试口径：瞬时早退出（rc=-1、未进世界、无样本失败链）最多重试 1 次并记入 `attempts`。本轮 5 个样本首轮早退出触发重试：`Controlling`、`Searchables`、`BuildGuide`、`outerjardemo` 重试成功；`wthit` 重试后进世界但仍缺 `ForgeTier`，判 failed。`macrokeybinds` 首轮即成功（attempts=1）。

| # | 样本 | r9 状态 | r10 状态 | L1 recognized | L1 instantiated | L2 world | 失败归因 / 缺失符号（取自本轮日志） |
|---|---|---|---|---|---|---|---|
| 1 | `1.21.1-macrokeybinds-1.3.1` | failed（早退出，未进世界） | **success** | ✅ | ✅ | ✅ | 无失败链；本轮一次构造成功（r9 第二轮重试后成功） |
| 2 | `BetterF3-11.0.3-Forge-1.21.1` | success | success | ✅ | ✅ | ✅ | — |
| 3 | `Boxlib-forge-14.4.2` | success | success | ✅ | ✅ | ✅ | — |
| 4 | `cloth-config-15.0.166-forge` | success | success | ✅ | ✅ | ✅ | — |
| 5 | `Clumps-forge-1.21.1-19.0.0.1` | success | success | ✅ | ✅ | ✅ | 样本 accessor mixin 报 `IllegalClassLoadError`（非致命，不阻塞 `Done`） |
| 6 | `Controlling-forge-1.21.1-19.0.7` | skipped | skipped | ✅ | ❌ | ✅ | 专用服务端 `clientSideOnly` 跳过 |
| 7 | `CoordinatesDisplay-forge-13.2.0` | failed | failed | ✅ | ❌ | ✅ | `NoClassDefFoundError: dev/boxadactle/boxlib/gui/config/BOptionScreen`（BoxLib GUI 类）；`ClassNotFoundException: dev.boxadactle.boxlib.gui.config.BOptionScreen` |
| 8 | `DayCount-1.6.2-Forge-mc1.21` | skipped | skipped | ✅ | ✅ | ✅ | 专用服务端 `clientSideOnly` 跳过 |
| 9 | `dynamic-fps-3.11.4+minecraft-1.21.0-forge` | success | success | ✅ | ✅ | ✅ | — |
| 10 | `enchdesc-forge-1.21.1-21.1.11` | failed | failed | ✅ | ❌ | ✅ | `NoClassDefFoundError: net/darkhax/bookshelf/common/api/service/Services`（Bookshelf Services）；`ClassNotFoundException: net.darkhax.bookshelf.common.api.service.Services` |
| 11 | `entityculling-forge-1.12.3-mc1.21.1` | skipped | skipped | ✅ | ❌ | ✅ | 专用服务端 `clientSideOnly` 跳过 |
| 12 | `guiscalekeys-forge-1.21.1-1.0.0.1` | success | success | ✅ | ✅ | ✅ | — |
| 13 | `jei-1.21.1-forge-19.76.1.484` | failed | failed | ✅ | ✅ | ✅ | `NoClassDefFoundError: net/mezzdev/config/api/Configs`（MezzConfig API）；`ClassNotFoundException: net.mezzdev.config.api.Configs` |
| 14 | `MouseTweaks-forge-mc1.21-2.26` | skipped | skipped | ✅ | ❌ | ✅ | 专用服务端 `clientSideOnly` 跳过 |
| 15 | `NoChatReports-FORGE-1.21.1-v2.9.1` | success | success | ✅ | ✅ | ✅ | — |
| 16 | `Searchables-forge-1.21.1-1.0.2` | success | success | ✅ | ✅ | ✅ | — |
| 17 | `shulkerboxtooltip-forge-5.1.9+1.21.1` | success | success | ✅ | ✅ | ✅ | — |
| 18 | `tagtooltips-forge-1.21.1-1.2.0` | skipped | skipped | ✅ | ❌ | ✅ | 专用服务端 `clientSideOnly` 跳过 |
| 19 | `asteorbar-forge-1.21.1-1.5.3` | failed | failed | ✅ | ❌ | ✅ | `NoClassDefFoundError: net/minecraftforge/network/ChannelBuilder`（Forge 网络频道构造）；`ClassNotFoundException: net.minecraftforge.network.ChannelBuilder` |
| 20 | `Bookshelf-forge-1.21.1-21.1.60` | failed（未进世界） | failed（未进世界） | ✅ | ❌ | ❌ | `NoClassDefFoundError: net/minecraftforge/event/village/VillagerTradesEvent`（Forge 村民交易事件）；`ClassNotFoundException: net.minecraftforge.event.village.VillagerTradesEvent`；另有 Bookshelf 自身 accessor mixin `IllegalClassLoadError` 链（次要） |
| 21 | `BuildGuide-1.21-0.4.9` | success | success | ✅ | ❌ | ✅ | 本 harness 识别为 **Fabric 重映射**样本；进世界但未由生命周期标记确认入口点构造（见 §6 限制） |
| 22 | `outerjardemo.jar` | success | success | ✅ | ❌ | ✅ | outer-jar / JarJar 探针样本；`constructed=false`，计入 success 仅表示服务端 `Done` 且无样本失败链 |
| 23 | `wthit-1.21.1-forge-12.11.0` | failed | failed | ✅ | ❌ | ✅ | `ClassNotFoundException: net/minecraftforge/common/ForgeTier`（Forge 品级）；附带 wthit 自身 accessor mixin `IllegalClassLoadError` 链（次要） |

### 4.1 汇总（r9 → round10）

| 口径 | r9 基线 | round10 | 变化 |
|---|---|---|---|
| 样本总数 | 23 | 23 | — |
| entered_world | 21 | 22 | +1 |
| success | 11 | 12 | +1 |
| skipped（clientSideOnly） | 5 | 5 | — |
| failed | 7 | 6 | -1 |

**唯一状态差**：`macrokeybinds` 在 r9 记录为早退出/未进世界（r9 第二轮重试后成功），本轮一次跑通并进世界。其余 22 个样本状态与 r9 矩阵报告基线一致，**未观测到回归**。

## 5. 失败归因明细（6 个 failed）

1. **CoordinatesDisplay** — 依赖外置库 BoxLib 的配置屏类 `dev.boxadactle.boxlib.gui.config.BOptionScreen`，样本未随附 BoxLib；专用服务端构造期 `NoClassDefFoundError`。
2. **enchdesc** — 依赖 Bookshelf 服务接口 `net.darkhax.bookshelf.common.api.service.Services`；缺 Bookshelf 前置。
3. **jei** — 依赖 MezzConfig API `net.mezzdev.config.api.Configs`；缺独立前置。
4. **asteorbar** — 引用 Forge 网络频道 `net.minecraftforge.network.ChannelBuilder`；Forge 网络频道构造面未桥接（对应 [FORGE_COMPAT.md](FORGE_COMPAT.md) §7.4 网络侧缺口）。
5. **Bookshelf** — 引用 Forge 村民交易事件 `net.minecraftforge.event.village.VillagerTradesEvent`；该服务端玩法事件形状未补。
6. **wthit** — 引用 Forge 品级 `net.minecraftforge.common.ForgeTier`；缺失类。

> 以上归因均来自本轮 `server.log` 的 `NoClassDefFoundError` / `ClassNotFoundException` 链；本轮**未补任何外置前置库**，也未改动 shim 去补这些缺失符号。

## 6. 诚实限制

- **无头专用服务端**：矩阵只跑专用服务端、无玩家进服交互；§7.1 的玩家 Tick / 实体交互 / 右键 / 放置等进服后事件场景本轮**未覆盖**，结论不外推到客户端渲染与真实联机。
- **样本级探针 N/A**：本 harness 未挂样本级行为探针；L3 只记录系统级 kernel_gate + conformance 8/8。`success` 不等于客户端功能、交互或渲染已验证。
- **Fabric 重映射样本**：`BuildGuide-1.21-0.4.9` 在本 harness 内被识别为 Fabric 重映射 jar，进世界但入口点构造未由生命周期标记确认；`outerjardemo` 为 outer-jar 探针样本，同样 `constructed=false`。两者计入 success 仅表示服务端 `Done` 且无样本失败链。
- **文档与报告口径差异**：r9 早期文档（round6/§4 表）曾把 `Searchables` 标为失败，但 r9 矩阵报告 `tier_b_round9` 记录为 success；本轮以矩阵报告基线为准复测，`Searchables` 复现 success。
- **前置未补齐**：本轮只复跑与记录，未随附 BoxLib / Bookshelf / MezzConfig 等缺失前置；对应失败不能解读为 Puzzle 已承载这些 API。
- **环境依赖**：`PUZZLE_META` 走 ASCII junction（`E:\_puzzle-scratch\mcmeta`）直连中文整合包；若直传中文路径，长 classpath 在 Windows argfile/cygpath 处会截断并触发 `MalformedInputException`（既有环境坑，见 §2）。
- **样本 jar 未改动**：全程只读样本 jar；未改任何 mod jar，未改主 checkout `E:\Minecraft-Puzzle`，未动并行工作树 `forge-w0` / `forge-render`。

## 7. 纯 Forge / 最小共享改动分栏

### 7.1 纯 Forge 改动（本轮）

- `conformance/matrix-report.json`：新增顶层键 `tier_b_round10_forge`（meta / summary / 23 样本三级指标 + r9 对比）；既有键与结构保持原样，diff 为纯追加。
- `docs/FORGE_COMPAT.md`：§7 顶部 round10 注记、§7.4 复测锚点、§7.6 失败/跳过/成功样本与口径备注（**工作区未提交**）。
- `docs/LONGTAIL_FORGE_W0.md`：本文档（**工作区未提交**）。
- runner / 追加脚本：`conformance/build/tier_b_run_forge_w0.py`、`conformance/build/append_round10_report.py`（build 输出，gitignore，不入库）。

### 7.2 最小共享改动（跨 Forge/NeoForge/Fabric/主线）

- **无**。本轮未改动 `src/main/java`、`forge-shim`、`fabric-api-shim`、`neoforge-shim`、客户端主线或共享工具脚本；缺失 API 仅记录归因，未在代码层补齐。

## 8. 产物与证据锚点

- 矩阵报告：`conformance/matrix-report.json` → `tier_b_round10_forge`
- 逐样本日志：`conformance/build/tier-b-run-forge-w0/<slug>/server.log`
- 结果汇总：`conformance/build/tier-b-run-forge-w0/_results.json`
- 系统探针日志：`conformance/build/game/`（conformance run）、`conformance/run.log`
- r9 基线对照：`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\matrix-report.json` → `tier_b_round9`

## 9. 最终收尾记录（round11 → round12，2026-12-20）

### 9.1 round11（`tier_b_round11_forge`，集成树 `longtail/forge-integration-3` @ `f0c9889`）

- 合入 W2-13 / W3-2 / W2-9b 后，门禁 792 checks / 0 failed、conformance 8/8、pdt 0；矩阵：`entered_world` 22/23，success 16 / skipped 5 / failed 2。
- 相比 round10：`enchdesc`、`jei`、`asteorbar`、`wthit` 由 failed 转 success；余 `CoordinatesDisplay`（still failed：degrade 后仍 `mod coordinatesdisplay failed ... NoClassDefFoundError ConfigScreen`）、`Bookshelf`（`NoSuchFieldError: Services ... CachedSupplier CONTENT_PROVIDERS`）。

### 9.2 round12（`tier_b_round12_forge`，最终集成树 `longtail/forge-integration-4` @ `cc7d4a4`）

- 合入上一轮 5 条分支全部提交（W2-2 / W2-13b / W2-15 / W3-3 / W2-16），最终门禁 **961 checks / 0 failed**、conformance **8/8 PASS**（端口 27404）、`pdt issues` P0=0、`pdt audit` 0 problems（86 tools / 1223 java / 221 compat）。
- **矩阵最终实测**：样本 23，**`entered_world` 23/23**，**success 17**，**skipped 6**，**failed 0**。
  - success 17：`1.21.1-macrokeybinds-1.3.1`、`BetterF3-11.0.3-Forge-1.21.1`、`Boxlib-forge-14.4.2`、`cloth-config-15.0.166-forge`、`Clumps-forge-1.21.1-19.0.0.1`、`dynamic-fps-3.11.4+minecraft-1.21.0-forge`、`enchdesc-forge-1.21.1-21.1.11`、`guiscalekeys-forge-1.21.1-1.0.0.1`、`jei-1.21.1-forge-19.76.1.484`、`NoChatReports-FORGE-1.21.1-v2.9.1`、`Searchables-forge-1.21.1-1.0.2`、`shulkerboxtooltip-forge-5.1.9+1.21.1`、`asteorbar-forge-1.21.1-1.5.3`、`Bookshelf-forge-1.21.1-21.1.60`、`BuildGuide-1.21-0.4.9`、`outerjardemo`、`wthit-1.21.1-forge-12.11.0`。
  - skipped 6：`Controlling-forge-1.21.1-19.0.7`、`DayCount-1.6.2-Forge-mc1.21`、`entityculling-forge-1.12.3-mc1.21.1`、`MouseTweaks-forge-mc1.21-2.26`、`tagtooltips-forge-1.21.1-1.2.0`（专用服务端 `clientSideOnly`）；`CoordinatesDisplay-forge-13.2.0`（harness 按 skip 行归类，`constructed=true`、`entered_world=true`、无 mod failed；日志保留 client-only degrade/entrypoint skipped 行）。
  - failed 0：无样本级失败链。
  - round11→round12：`CoordinatesDisplay` failed→skipped、`Bookshelf` failed→success；其余 21 个不变。
- 实施证据：`docs/longtail/forge-w2-2-evidence.md`、`forge-w2-13b-evidence.md`、`forge-w2-15-evidence.md`、`forge-w3-3-evidence.md`、`forge-w2-16-evidence.md`；逐样本矩阵数据在 `conformance/matrix-report.json` 的 `tier_b_round12_forge`。
- 诚实限制：只跑专用服务端、无玩家进服交互；样本级探针 N/A；`success` 不代表客户端功能/渲染已验证；Bookshelf 仍有自身 mixin 告警（quarantine/accessor `IllegalClassLoadError`），CoordinatesDisplay 的 `ClientUtils.getClient()` 真实实例未提供；runner 首轮将 sponge `[mixin/FATAL]` 横幅误判为 fatal 导致 Bookshelf 假阴性，修正后完整重跑 23 样本得到上述结果。完整残余缺口见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24.4。

### 9.3 最终合并树复跑（PR 分支 `longtail/forge` = `693e7c1` + `upstream/main` @ `266b771`）

- 代码状态：合并提交 `4ff1c27`（后续提交仅文档/矩阵报告）；worktree `E:\Minecraft-Puzzle-wt\forge-pr`；runner `E:\_puzzle-scratch\forge-pr\tier_b_run_forge_pr.py`（端口 28200+，日志 `E:\_puzzle-scratch\forge-pr\matrix_final.log`）。
- 合并树最终门禁：`./build.sh` EXIT 0；`./tools/kernel_gate.sh` **1011 checks / 0 failed**（在 961 基础上增加上游 `EventBridgeRuleSelfTest` 40 与 `StubTrackerSelfTest` 10）；conformance `build` compiled=9 → `run --port 27416` pass → `verify` **9/9 PASS**（含 `probe-eventbridge`）；`./pdt issues --fail-on P0` EXIT 0；`./pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）。
- 最终矩阵（`tier_b_round12_forge`）：样本 23，**`entered_world` 23/23**，**success 17**，**skipped 6**，**failed 0**，`level1_constructed` 16/23（`BuildGuide` / `outerjardemo` / `wthit` 3 个 success 样本 `constructed=false`）；success 17：`1.21.1-macrokeybinds-1.3.1`、`BetterF3-11.0.3-Forge-1.21.1`、`Boxlib-forge-14.4.2`、`cloth-config-15.0.166-forge`、`Clumps-forge-1.21.1-19.0.0.1`、`dynamic-fps-3.11.4+minecraft-1.21.0-forge`、`enchdesc-forge-1.21.1-21.1.11`、`guiscalekeys-forge-1.21.1-1.0.0.1`、`jei-1.21.1-forge-19.76.1.484`、`NoChatReports-FORGE-1.21.1-v2.9.1`、`Searchables-forge-1.21.1-1.0.2`、`shulkerboxtooltip-forge-5.1.9+1.21.1`、`asteorbar-forge-1.21.1-1.5.3`、`Bookshelf-forge-1.21.1-21.1.60`、`BuildGuide-1.21-0.4.9`、`outerjardemo`、`wthit-1.21.1-forge-12.11.0`；skipped 6：`Controlling-forge-1.21.1-19.0.7`、`DayCount-1.6.2-Forge-mc1.21`、`entityculling-forge-1.12.3-mc1.21.1`、`MouseTweaks-forge-mc1.21-2.26`、`tagtooltips-forge-1.21.1-1.2.0`（专用服务端 `clientSideOnly`）、`CoordinatesDisplay-forge-13.2.0`（客户端专属入口在专用服务端跳过、`constructed=true`、`entered_world=true`、无样本失败链）；failed 0。
- 限制：仅专用服务端、无玩家进服交互；样本级探针 N/A；`success` 不代表客户端功能/渲染已验证；上游同步后 4 个旧 compat 类已删并由 `EventBridgeRules` 规则取代，详见 `docs/FORGE_COMPAT.md` §7。
