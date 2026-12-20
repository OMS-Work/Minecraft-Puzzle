# 非 Forge 产出隔离清单（范围收窄后归档）

> 时间：2026-12-19（用户最新口径：**非 Forge 部分越少越好**——上游可能已实现或持续更新，非 Forge 改动会与上游冲突 / 重复劳动）。
>
> 本文件仅作归档记录，**旧非 Forge 归档分支不合入 Forge 交付**；2026-12-20 最终收尾时已随 9 份待提交文档一起审阅并提交到 `forge-compat-p4-round6`（§5.5），随后在 PR 分支 `longtail/forge` 合并 `upstream/main` 时保留上游已合并的 PR #15 内容（§5.6）。注意：PR #15（原 `longtail/non-forge`）已合入 `upstream/main`（merge `9afa5fd`），其 L0/L3/L1 改动现在是上游主线的一部分，不是从旧归档分支合入的。

## 1. 口径

- 停止并隔离：L0 缺口账本主线、L3 的 Fabric/NeoForge/通用生成与事件桥、L1 的 Fabric/NeoForge 及通用网络主线、L2 客户端主线与 Fabric rendering。
- 只继续 `@Forge` 范围：W0-2/W0-1 的 Forge 侧、W0-5 Forge 部分，以及 §0.7 中 `@Forge` 主责项；改动限于 `forge-shim/`、Forge 兼容层 / Forge 探针 / 文档，最小共享挂点单列。
- 已产出的非 Forge 分支全部原样留在各自分支/工作树，不删不改、不并入 Forge 交付；Forge-only 交付从 `longtail/forge-w0`（基线 `26c91ab` + 仅 Forge 子集，commit `2719738`）演进到 `forge-compat-p4-round6` @ `693e7c1`，最终 PR 分支 `longtail/forge` 合并 `upstream/main` @ `266b771`（PR #15 已在上游，不是本分支合入旧非 Forge 分支）。

## 2. 非 Forge 分支 / 提交 / 文件清单

| 分支（提交） | 工作树 | 规模 | 主要内容（不合入 Forge 交付） |
|---|---|---|---|
| `longtail/l0-ledger`（`36b0658`） | `E:\Minecraft-Puzzle-wt\l0-ledger` | 4 文件 | `tools/api_ledger.py`、`tools/build_longtail_manifest.py`、`conformance/tier-b/manifest-longtail.json`（117 样本清单）、`docs/LONGTAIL_L0.md` |
| `longtail/l3-gen`（`edb071f`） | `E:\Minecraft-Puzzle-wt\l3-gen` | 278 文件 | `tools/gen_shims.py`、`tools/GenShims.java`、`forge-shim/src-gen/` + `neoforge-shim/src-gen/` + `fabric-api-shim/src-gen/`（246 类）、`src/main/resources/META-INF/puzzle-stubs.json`、`src/main/java/dev/puzzle/stub/{PuzzleStub,StubTracker}.java`、`src/main/java/dev/puzzle/kernel/patch/eventbridge/*`（EventBridgeRule 声明式层 5 规则）、删除 4 个 compat 样板、`conformance/tier-a/probe-eventbridge/**`、`conformance/tier-a/manifest.json`、`tools/conformance.py`、`tools/kernel_selftest/{EventBridgeRuleSelfTest,StubTrackerSelfTest}.java`、`tools/pdt-go/{issues.go,pdt_test.go}`、`tools/kernel_gate.sh`、`build.sh`、`tools/shell/portable.sh`、`docs/LONGTAIL_L3.md`（另带入 L0 的 `api_ledger.py` / `manifest-longtail.json`） |
| `longtail/l1-network`（`6f24782`、`3b736ff`） | `E:\Minecraft-Puzzle-wt\l1-network` | 23 文件 | 通用网络主线与 Fabric/Neo 部分：`fabric-demo/*`、`neoforge-demo/*`、`neoforge-shim/.../registration/NeoForgePayloads.java`、`forge-shim/.../impl/ForgeEvents.java`（Neo 登录扇出）、以及 Forge 侧资产（已选择性移植到 `longtail/forge-w0`）。被终止的第三轮未提交半成品（`ConfigPhaseCompat.java`、`CompatPatches.java` +2 行、`ChannelHandshake.java`/`ForgePayloadBridge.java` 追加）属 Forge 握手方向，已连同工作树文件复制到 `forge-w0` 继续，原工作树保持未动 |
| `longtail/integration`（`72c531c` / `6f346bd` 等合并） | `E:\Minecraft-Puzzle-wt\longtail-integration` | 合并 L0+L3+L1 | 仅作历史归档工作树，**不合入主 checkout / Forge 交付**；该树上 L0+L3+L1 组合 build/gate 曾实测通过（606 checks） |
| `longtail/l2-world`（无提交，`26c91ab` + 未提交改动） | `E:\Minecraft-Puzzle-wt\l2-world` | 9 个已改文件 + 若干未跟踪目录 | 客户端主线：`tools/reference_check.py`（world 场景）、`reference/reference.json`、`reference/images/world.png`、`neoforge-shim/.../DevKitDriver.java`、`fabric-demo/.../FabDemoClient.java`、`fabric-api-shim/.../api/client/rendering/` 与 `api/client/screen/`、`fabric-api-shim/.../impl/rendering/`、`ForgeScreenInitMixin`/`ForgeScreenRenderMixin` 的 Fabric 挂钩、`src/main/resources/puzzle.mixins.json`（Forge 渲染 mixin 条目，已由 Forge 侧移植重做）、`forge-demo/.../worldprobe/WorldProbe.java` 与 `ForgeClientEvents.java`（Forge 渲染事件素材，已由 Forge 侧选择性移植重做）。该工作树为半成品，不合入 |

### 2.1 可复现查看

```powershell
git -C E:\Minecraft-Puzzle diff --name-status 26c91ab longtail/l0-ledger
git -C E:\Minecraft-Puzzle diff --name-status 26c91ab longtail/l3-gen
git -C E:\Minecraft-Puzzle diff --name-status 26c91ab longtail/l1-network
git -C E:\Minecraft-Puzzle-wt\l2-world status --short
```

## 3. 已从 Forge 交付中撤回 / 裁剪的非 Forge 内容

从 `longtail/l1-network` 选择性移植到 `longtail/forge-w0`（commit `2719738`）时做了如下裁剪：

- **撤回（不移植）**：`fabric-demo/src/dev/puzzle/fabdemo/FabDemo.java`、`FabDemoClient.java`；`neoforge-demo/src/net/neodemo/NeoDemo.java`、`NeoDemoPayload.java`；`neoforge-shim/.../registration/NeoForgePayloads.java`（主线程包装）；`forge-shim/.../impl/ForgeEvents.java` 的 NeoForge 登录扇出；`reference/reference.json` 中的 `[FabDemo]` / `[NeoDemo]` 断言行与 `tools/reference_check.py` PATTERNS 中对应两条。
- **从 L2 半成品撤回（不移植）**：`fabric-api-shim/.../api/client/rendering/`、`api/client/screen/`、`impl/rendering/`、`ForgeScreenInitMixin`/`ForgeScreenRenderMixin` 的 Fabric 挂钩、`DevKitDriver` 改动、`FabDemoClient` 改动、L2 的 `world` 场景脚本与 `reference/images/world.png`。
- **L3 整体不移植**：`src-gen/` 三生态生成物、`@PuzzleStub`/`StubTracker`、`EventBridgeRule` 与 4 个 compat 样板删除、`probe-eventbridge`、`pdt-go` P2 规则、`build.sh`/`conformance.py`/`kernel_gate.sh` 改动等全部留在 `longtail/l3-gen`。
- **L0 整体不移植**：账本工具与 117 样本清单留在 `longtail/l0-ledger`。

> 口径更新（2026-12-20）：以上第 3 节是 Forge-only 分支阶段的裁剪记录。PR #15 合并进 `upstream/main`（`9afa5fd`）后，合并 `upstream/main` 的 `longtail/forge` 会自动带上这些上游改动（`gen_shims.py` / `src-gen` / `StubTracker` / `EventBridgeRules` / `probe-eventbridge` / `world` 场景等）；它们来源是上游 `main`，不是旧 `longtail/non-forge` 归档分支。

## 4. Forge 交付保留的「最小共享改动」（单独列明）

- `fabric-api-shim/src/net/fabricmc/fabric/impl/networking/ClientPayloadBridge.java`：+7 行 Forge 入站 fall-through（Forge 入站必经的现有唯一客户端 custom payload 入口）。
- `neoforge-shim/src/net/neoforged/neoforge/network/ServerPayloadBridge.java`：+4 行 Forge 入站 fall-through（现有唯一服务端 custom payload 入口）。
- `src/main/java/dev/puzzle/compat/ConfigPhaseCompat.java`（新增）+ `CompatPatches.java` +2 行注册：Forge `ChannelHandshake` 的配置阶段握手注入点（归 Forge 网络握手验收）。
- `tools/reference_check.py`：`_version_json_args()`（本机只有 NeoForge 版本 json 的启动转发）、`MODS` 加入 `forgedemo.jar`、`run_network_version()` 场景 runner。
- `reference/reference.json`：`network` 的 Forge 断言行与 `network-version` 条目。
- `fabric-api-shim/src/net/fabricmc/fabric/impl/mixin/ForgeGuiRenderMixin.java`、`ForgeLevelRenderMixin.java`（新增，仅 Forge 事件注入）+ `src/main/resources/puzzle.mixins.json` +2 条目：Forge 渲染事件去桩所需的最小 Mixin 挂点（位于上游既有 mixin 包内，故单列）。

除以上最小挂点外，Forge 交付的其余改动均落在 `forge-shim/`、`forge-demo/`、`src/main/java/dev/puzzle/platform/forge/family/network/`（Forge 家族网络内核）与 `docs/FORGE_COMPAT.md`。
## 5. 最终状态（2026-12-20 收尾，非 Forge PR 与 Forge 交付彻底分离）

### 5.1 非 Forge 独立 PR（已合入 upstream/main）

- 分支：fork `Xmfjuejing-1145/Minecraft-Puzzle` 分支 `longtail/non-forge`（已把 `upstream/main` `385e71f` 合并进来；head `b2b4b23`；相对 `upstream/main` 的 diff 190 files，+17665/−479，无 Forge-only 文件）
  - 原始三个功能提交（经合并保留在历史中）：L0 `d7569d8bd6b8e153a6f27831eeaf90b0aece4ab7` — feat(longtail): L0 API gap ledger + 117-sample long-tail matrix；L3 `47dd38b5f6e0cf5af4f4b084e8bf289df2d60010` — feat(longtail): L3 gen_shims shape stubs + declarative EventBridgeRule + probe-eventbridge；L1 `672236760494a6d284b4692b3f3b8a725a20eb4a` — feat(network): real-connection dispatch, main-thread queue, version expressions, Fabric/NeoForge live round trip
  - 合并后追加：`52ab73e` Merge upstream/main (385e71f) into longtail/non-forge（冲突：旧谱系无关文件取 main、保留 L0/L3/L1、删除被 EventBridgeRules 取代的 4 个 compat 类、PR 新增文件改 Apache-2.0 头）；`4b70614` fix(transform): import TransformStage in ModAsmTransformers（上游编译修复）；`b2b4b23` chore(conformance): refresh report.json after merge（9/9）
- PR：**https://github.com/SodiumMC/Minecraft-Puzzle/pull/15**（head `Xmfjuejing-1145:longtail/non-forge` → base `main`）**已合并进 `upstream/main`**（merge commit `9afa5fd Merge pull request #15 from Xmfjuejing-1145/longtail/non-forge`）；其后 upstream 还有 `8e75ffb`、`8447e1c`、`0e97808`、`b8f65af`、`466efb3`、`8c6cb00`、`6566346`、`266b771` 等提交。
- 门禁（合并后 HEAD `b2b4b23`，`E:\Minecraft-Puzzle-wt\pr15-merge` 实跑，全绿）：`./build.sh` EXIT 0；`kernel_gate.sh` 606 checks / 0 failures（36+35+40+10+44+169+108+100+42+22）；conformance `build` compiled=9 → `run --port 27196` pass → `verify` 9/9（含 probe-eventbridge）；`pdt audit` 0 problems（92 tools / 1123 java / 215 compat）；`go vet` EXIT 0、`go test` ok（puzzle/pdt 0.019s）；`git diff --name-status upstream/main...longtail/non-forge` 无 Forge-only 路径；`git merge-base --is-ancestor upstream/main HEAD` 成立。
- PR 描述曾更新为合并后口径（标题加「已合入 upstream/main 385e71f」；正文含合并提交表、合并后验证证据、诚实限制、按需取舍与 Forge-only 排除清单）；PR 现已合并，不再为 open。
- 说明：L2（`l2-world` 半成品）未纳入本 PR，仍在原工作树未提交保留。

### 5.2 Forge 交付（主 checkout `E:\Minecraft-Puzzle`，分支 `forge-compat-p4-round6`）— round10/11 历史快照（已合入上游前的记录）

> 以下为 2026-12-20 mid-round 快照（当时 `kernel_gate` 556 checks、9 份文档仍 dirty）；最终收尾状态以 §5.5 为准。

在 `26c91ab` 之上依次 cherry-pick 6 个 Forge-only 提交（无任何非 Forge 内容）：

| 主 checkout 提交 | 来源分支（提交） | 内容 |
|---|---|---|
| `df6606c` | `longtail/forge-w0`（`2719738`） | forge-w0 基线：Forge-only L1 子集（SimpleChannel 真连接桥、家族网络 dispatch/version、ForgeDemoPayload、握手配置阶段 compat；最小共享挂点单列） |
| `1b7777a` | `longtail/forge-w0`（`d81e1dc`） | W0-2 Forge：配置阶段用原始 Connection 拒绝版本不匹配 |
| `e3438d2` | `longtail/forge-w0`（`0ebb331`） | 锁定 network-version 拒绝断言标记、刷新 conformance 证据 |
| `3dfa861` | `longtail/forge-w0`（`334bc93`） | 刷新 conformance 8/8 报告 |
| `8a83e82` | `longtail/forge-render`（`1c7cd5f`） | W0-1 Forge：RenderGuiOverlayEvent/RenderLevelStageEvent 去桩 + ForgeGuiRenderMixin/ForgeLevelRenderMixin + WorldProbe 与 7 条断言（含 bounded wait） |
| `c115c88` | `longtail/forge-matrix`（`1d48881`） | W0-5 Forge：Tier B round10 23 样本矩阵（`tier_b_round10_forge`）与报告 |

- 文档保留工作区未提交：`README.md`、`docs/CHANGELOG.md`、`docs/FORGE_COMPAT.md`（已把 forge-matrix 的 round10 注记/§7.4 锚点/§7.6 样本表 3-way 合入原有未提交改动，两方内容均保留）、`docs/HANDOVER.md`、`docs/ROADMAP.md`；未跟踪保留 `docs/LOADER_FEATURES.md`、`docs/LONGTAIL_FORGE_W0.md`、`docs/LONGTAIL_NONFORGE_ISOLATION.md`、`docs/LONGTAIL_PLAN.md`。
- 主 checkout 最终验证（2026-12-20）：`./build.sh` EXIT 0；`kernel_gate.sh` 556 checks / 0 failed；conformance `build` 8 probes → `run --port 27197` pass → `verify` 8/8；`reference_check.py --only network` PASS（47× render-gui-overlay / render-level-stage / chat-overlay；S2C mainThread=Render thread、C2S mainThread=Server thread）；`--only network-version` PASS（`handshake rejected (client): protocol version mismatch: local=2, remote=1, accepted=2`；服务端 `lost connection: Disconnected`；无 joined the game）；`pdt audit` 0 problems（86 tools / 1111 java / 219 compat）。
- 观察：离屏客户端偶发在 DataFixer bootstrap 阶段挂起（约一半概率），同二进制重试可 PASS；属本机启动偶发，非代码回归，`run_main_ref.sh` 带重试。

### 5.3 最小共享改动补记（W0-1 新增）

- `tools/reference_check.py`：`run_network` 客户端补 `--assets-dir`（取 `PUZZLE_META` 下 assets）与 `-Dpuzzle.offscreen=true`，并在场景 expect 含 `world-probe render-level-stage` 时按 30s 上限等待渲染探针标记（首个 payload 早于世界帧渲染到达）。

### 5.4 余力项 W2-4（Forge 缺类补齐：ChannelBuilder / 村民交易事件 / ForgeTier）

- 来源：`longtail/forge-w2-4` @`69bc7c05`，已 cherry-pick 进主 checkout 为 `87009ff`（基于 `efa29c6`，只新增 `forge-shim/src/` 5 个文件，+431 行，**纯 Forge，无最小共享改动**）：`network/ChannelBuilder.java`、`network/Channel.java`（含 `VersionTest` / `Status`）、`event/village/VillagerTradesEvent.java`、`event/village/WandererTradesEvent.java`、`common/ForgeTier.java`。
- 主 checkout 合并后复跑：`./build.sh` EXIT 0；`kernel_gate.sh` 556 checks / 0 failed；`pdt audit` 0 problems（86 tools / 1116 java / 219 compat）。
- 三样本 before → after（round10 r9 → w24，日志在 `E:\Minecraft-Puzzle-wt\forge-w2-4\conformance\build\` 下，gitignored）：
  - `wthit` 12.11.0：ForgeTier CNFE 消失，进世界、`status=success`（仅剩既有 accessor `IllegalClassLoadError` 警告）。
  - `Bookshelf` 21.1.60：`initialised bookshelf`、constructed=True，两个交易事件 CNFE 消失；仍 `status=failed`、未进世界，剩余为既有 mixin 缺口 `patch.loot.MixinLootPool @Shadow field CONDITIONAL_CODEC was not located in LootPool`。
  - `asteorbar` 1.5.3：ChannelBuilder 缺类消失、进世界；仍 `status=failed`，下一 blocker 为范围外缺类 `net/minecraftforge/event/network/CustomPayloadEvent$Context`（`NetworkHandler.init:41`）。
- 限制：三类按形状补齐，握手版本协商/交易事件派发/ForgeTier 在配方中的实际行为未端到端验证；`VillagerTradesEvent` 的 `@Cancelable` 为任务口径标注（上游 1.21.1 未标可取消）。

### 5.5 最终收尾（2026-12-20，Forge 长尾块 round10–round12；`693e7c1` 历史快照）

- **分支/工作树**：`forge-compat-p4-round6`（主 checkout `E:\Minecraft-Puzzle`），最终收尾提交基于 `6b38d8b`；集成分支 `longtail/forge-integration-4` 由主检出经 `--ff-only` 合入（无合并提交）。
- **集成内容**：
  - 上一轮集成（`longtail/forge-integration-3`，已合入 `6b38d8b`）：`forge-w2-13`（`2d2d58c` → `717d330`）、`forge-w3-2`（`464e6e5` 及实现提交 `ef2a3e0`/`bd17690`/`88150c5` → `655ab9c`/`247bb86`/`56a0046`/`36da5ea`）、`forge-w2-9b`（`90c0b91` → `489ca40`），门禁 792 checks。
  - 本轮最终集成（`longtail/forge-integration-4`）：依次 cherry-pick 上一轮 5 条分支全部提交——`forge-w2-2`（`c176d08`）、`forge-w2-13b`（`21f791a`）、`forge-w2-15`（`533c6a2`+`ed56a19`）、`forge-w3-3`（`64b21fb`+`7f8e939`+`c620ac0`+`58c0acd`+`8b97b9c`+`31700a0`）、`forge-w2-16`（`a8f1219`+`3e21962`）。冲突仅 `conformance/report.json`（逐次取被合入分支版本，最终重跑 conformance 刷新并提交）；`tools/kernel_gate.sh` 两次自动合并，最终 17 个自测全部登记（新增 architectury-support、bookshelf-shim、config-socket）。
- **最终门禁**：`./build.sh` EXIT 0；`./tools/kernel_gate.sh` **961 checks / 0 failed**；conformance `build` compiled=8 → `run --port 27404` pass → `verify` **8/8 PASS**；`./pdt issues --fail-on P0` EXIT 0（P0=0 P1=0 P2=0）；`./pdt audit` **0 problems**（86 tools / 1223 java / 221 compat）。
- **最终矩阵**：`conformance/matrix-report.json` → `tier_b_round12_forge`（23 样本专用服务端）：`entered_world` 23/23、success 17、skipped 6、failed 0；round11 → round12 变化仅 `CoordinatesDisplay` failed→skipped、`Bookshelf` failed→success（样本 jar 只读，未改任何 mod jar；只跑专用服务端、无玩家进服交互）。
- **最终文档**：主检出工作区此前 5 个 M（`README.md`、`docs/CHANGELOG.md`、`docs/FORGE_COMPAT.md`、`docs/HANDOVER.md`、`docs/ROADMAP.md`）+ 4 个 ??（`docs/LOADER_FEATURES.md`、`docs/LONGTAIL_FORGE_W0.md`、`docs/LONGTAIL_NONFORGE_ISOLATION.md`、`docs/LONGTAIL_PLAN.md`）已审阅更新到与最终集成一致，并连同 `docs/longtail/` 9 份证据文档一起提交；最终主检出工作区 clean。
- **推送**：最终完整收尾状态正常 push（非 force）到 fork `origin/forge-compat-p4-round6`，可从 `origin/forge-compat-p4-round6` 旧 tip `26c91ab` fast-forward。
- **最小共享挂点（本轮新增）**：`src/main/java/dev/puzzle/kernel/ClientOnlyClassGuard.java`、`src/main/java/dev/puzzle/boot/GameClassLoader.java`、`src/main/java/dev/puzzle/compat/CompatPatches.java`、`src/main/java/dev/puzzle/compat/BoxLibClientCompat.java`、`src/main/java/dev/puzzle/platform/forge/family/config/ConfigSyncService.java`（均在各自分支证据文档单列并做全量回归）。

### 5.6 Forge 上游 PR 分支最终状态（2026-12-20，`longtail/forge`）

- **位置 / 分支**：worktree `E:\Minecraft-Puzzle-wt\forge-pr`，分支 `longtail/forge`；从主检出 `forge-compat-p4-round6` @ `693e7c1` 起步，合并 `upstream/main` @ `266b77125596e2bf03bf36cc351d890e89eed0d2`，合并提交 `4ff1c27`；后续提交为收尾文档 + 最终矩阵报告。主检出 `E:\Minecraft-Puzzle` 保持 `forge-compat-p4-round6` @ `693e7c1` clean，未修改；`origin/forge-compat-p4-round6` 未动。
- **合并范围**：`git diff --name-only upstream/main..HEAD` 仅 191 个 Forge 长尾块相关文件，无旧谱系噪声；保留上游 PR #15 的非 Forge L0/L3/L1、`EventBridgeRules`、加载器扩展、跨平台入口与 Apache-2.0 许可；删除被 PR #15 取代的 4 个旧 compat 类（`ForgePlayInteractCompat` / `ForgePlayLeftClickCompat` / `ForgePlayRightClickEmptyCompat` / `ForgeXpEventCompat`），事件触发由 `EventBridgeRules` 5 条规则承载；Forge delta 内 169 个旧头文件改写 Apache-2.0，diff 内无旧许可证头残留（上游既有历史说明文件保留）。
- **最终门禁（合并树实测）**：`./build.sh` EXIT 0；`./tools/kernel_gate.sh` **1011 checks / 0 failed**；conformance `build` compiled=9 → `run --port 27416` pass → `verify` **9/9 PASS**（含 `probe-eventbridge`）；`./pdt issues --fail-on P0` EXIT 0；`./pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）。
- **最终矩阵（合并树复跑，`tier_b_round12_forge`）**：样本 23，`entered_world` 23/23，success 17，skipped 6，failed 0（仅专用服务端，无玩家进服交互；样本名单见 `docs/FORGE_COMPAT.md` §7.6）。
- **收尾文档**：主检出 5 个 M（`README.md`、`docs/CHANGELOG.md`、`docs/FORGE_COMPAT.md`、`docs/HANDOVER.md`、`docs/ROADMAP.md`）+ 4 个 ??（`docs/LOADER_FEATURES.md`、`docs/LONGTAIL_FORGE_W0.md`、`docs/LONGTAIL_NONFORGE_ISOLATION.md`、`docs/LONGTAIL_PLAN.md`）+ `docs/longtail/` 9 份证据均已审阅更新并随 `longtail/forge` 提交；`LOADER_FEATURES` 按合并后代码重判为 12 已有/等价、4 半有、1 没有（不建议 1:1）。
- **推送**：正常 push（非 force）到 fork `origin/longtail/forge`；不修改 `origin/forge-compat-p4-round6`；不自行创建 GitHub PR（由用户创建）。残余缺口与诚实限制见 `docs/FORGE_COMPAT.md` §7、`docs/HANDOVER.md` §24.4 与 `docs/LOADER_FEATURES.md` §3。
