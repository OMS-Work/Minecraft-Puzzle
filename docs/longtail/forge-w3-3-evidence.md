# Forge w3-3 — CoordinatesDisplay / BoxLib dedicated-server收口 evidence

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

Branch: `longtail/forge-w3-3`
Base integration commit: `6b38d8b5f935eb6593e624b19f6fa2128e3c78bb`
Scope: round11 Tier B 中两个专用服务端失败样本的收口 —— 纯客户端模组 CoordinatesDisplay（未声明 `clientSideOnly`）在专用服务端的归类跳过，以及带 BoxLib 场景下 `ClientUtils.getClient() is null` 的服务端安全降级。
Status: 本轮两个场景均可安全进世界，无样本级异常失败；残余限制见文末。

## 1. 基线（round11，改动前）

矩阵报告：`E:\Minecraft-Puzzle-wt\forge-integration-3\conformance\matrix-report.json` 的 `tier_b_round11_forge`：23 样本，entered_world 22/23，success 16，skipped 5，failed 2。

两个失败样本与日志：

- **CoordinatesDisplay-forge-13.2.0**（side 标 BOTH，实为纯客户端模组）
  - 基线日志：`E:\Minecraft-Puzzle-wt\forge-integration-3\conformance\build\tier-b-run-forge-int3\CoordinatesDisplay-forge-13.2.0\server.log`
  - 链路：`ConfigScreen` 因超类链在专用服务端无法链接（`net/minecraft/client/gui/screens/Screen` absent）→ 降级为 `ClassNotFoundException` → 入口反射构造抛出 `NoClassDefFoundError: dev/boxadactle/coordinatesdisplay/screen/ConfigScreen` → 被 `ModLoaderImpl.dispatch` 记为 `[Puzzle] mod coordinatesdisplay failed in ...`。服务端本身到达 `Done`，但矩阵因记录到 mod 失败行而判 failed。
- **Bookshelf-forge-1.21.1-21.1.60**：entered=False，失败在 `Services.CONTENT_PROVIDERS`，与本轮 CoordinatesDisplay/BoxLib 收口无关，列为残余、不在本轮处理。

w3-2 已落地的机制（工作树内既有）：`ClientOnlyClassGuard` 内核判定 + `GameClassLoader` 降级挂点 + `ForgeLoaderSupport` 入口跳过；见 `docs/longtail/forge-w3-2-evidence.md`。

## 2. 解包与定位（只读，产物在 scratch）

样本 jar（只读）：

- `E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\CoordinatesDisplay-forge-13.2.0.jar`
- `E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\Boxlib-forge-14.4.2.jar`

解包目录：

- `E:\_puzzle-scratch\w3-3\cdx-unpack\`
- `E:\_puzzle-scratch\w3-3\boxlib-unpack\`

定位结果：

- 入口类 `dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge`：无 `clientSideOnly` 声明；自身字段仅 `deltaError:Z`；`lambda$new$0` 描述符引用 `net/minecraft/client/Minecraft` 与 `net/minecraft/client/gui/screens/Screen`，`lambda$new$1` 返回 Forge 客户端 `ConfigScreenHandler$ConfigScreenFactory`。构造体调用 `CoordinatesDisplay.init()` 注册 BoxLib 配置。
- BoxLib `dev.boxadactle.boxlib.util.ClientUtils`：`getConfigFolder()` 直接读 `getClient().gameDirectory.getAbsolutePath() + "config"`；专用服务端 `Minecraft.getInstance()` 为 `null`，字段读取出 NPE。
  - NPE 基线（w3-2 scratch，带 BoxLib）：`E:\_puzzle-scratch\w3-2\run\CoordinatesDisplay-forge-13.2.0\server.log`
    - `[Puzzle] mod coordinatesdisplay failed in ...: java.lang.reflect.InvocationTargetException`
    - `Caused by: java.lang.NullPointerException: Cannot read field "gameDirectory" because the return value of "dev.boxadactle.boxlib.util.ClientUtils.getClient()" is null`
    - `at ...ClientUtils.getConfigFolder(ClientUtils.java:262)` → `BConfigHandler.getPath(29)` → `BConfigHandler.registerConfig(57)`

### 2.1 为什么 w3-2 入口守卫没有在构造前跳过

专用服务端运行时加载的是完整 mojmap game jar，`Screen`/`Minecraft` 经 `GameClassLoader` 的 game jar URL 可解析；w3-2 守卫只把「本侧缺失的客户端类型」记为 root。因此 `CoordinatesDisplayForge` 的静态描述符扫描不判 client-only，缺失信号只在深层 `ConfigScreen` 链接失败时才出现。探针确认：入口原始字节可读（2583 字节），但 `clientOnly=false roots=[]`。

## 3. 方案评估与取舍

### 3.1 候选规则与误伤校准

在全部 tier-b jar 上用 ASM 扫描 `@Mod` 主类的字段/方法描述符/throws 列表中对 `net/minecraft/client/**` 的引用：

| 样本 | @Mod 主类 | 描述符引用客户端类型 | round11 状态 |
| --- | --- | --- | --- |
| CoordinatesDisplay | `CoordinatesDisplayForge` | Minecraft, Screen | failed（本轮收口目标） |
| dynamic-fps | `DynamicFPSForgeMod` | Minecraft, Screen | **success（混合模组，不可误伤）** |
| shulkerboxtooltip | `ShulkerBoxTooltipImpl`（common） | 无；`ShulkerBoxTooltipClientImpl` 另列 | success |
| 其余 16 个 success 样本 | — | 无描述符客户端引用 | success |

结论：**仅凭描述符到达客户端类型就跳过会误伤 `dynamic-fps` 这类混合模组**。因此本轮不采用静态「引用即跳过」，改用「失败后归因」的保守规则：

1. 保留 w3-2 的构造前守卫（超类链/描述符到达本侧缺失的客户端类型即跳过）。
2. 新增失败链归因：入口在 `Class.forName` 或构造体中抛出的异常，沿 cause 链识别是否为客户端专属链接失败（NCDFE/CNFE 指向 `net.minecraft.client.**`，或 InvocationTargetException 包裹该类异常）。命中则记为专用服务端跳过；其余异常原样抛出，真实服务端缺陷仍被上报。
3. BoxLib 侧单独做最小服务端安全降级（配置目录回退），不构造完整客户端实例。

### 3.2 判定边界（避免误伤）

- 只有异常链中出现 `net.minecraft.client.**` 类型才归类 client-only；纯 NPE（如 `getClient() is null`）不被判为客户端专属，交给 BoxLib 配置目录回退处理。
- 混合模组在服务端正常构造、不触发客户端类型链接失败时，路径完全不变。
- 未改动任何顶层文档（README/CHANGELOG/FORGE_COMPAT/HANDOVER/ROADMAP）。

## 4. 改动清单

### 4.1 共享内核挂点（单列，最小化）

| 文件 | 性质 | 改动 |
| --- | --- | --- |
| `src/main/java/dev/puzzle/kernel/ClientOnlyClassGuard.java` | 共享内核（kernel） | 新增 `clientOnlyFailureReason(Throwable)`：沿 cause 链识别客户端专属链接失败，返回简短原因；私有 `clientOnlyTypeName` 从异常类名/消息提取 `net.minecraft.client.**` 类型名。不引入新的类加载触发，纯只读归因。 |
| `src/main/java/dev/puzzle/boot/GameClassLoader.java` | 共享引导（boot） | `findClass` 链接失败分支：当缺失类型被守卫识别为客户端专属时，跳过 compat/post 转换归因转储（`reportTransformFailure`），只保留 degrade 行；非客户端失败的归因转储行为不变。 |
| `src/main/java/dev/puzzle/compat/CompatPatches.java` | 共享兼容管线 | 注册新增 `BoxLibClientCompat` 阶段。 |
| `src/main/java/dev/puzzle/compat/BoxLibClientCompat.java`（新增） | 共享兼容补丁 | 对 BoxLib `ClientUtils.getConfigFolder()` 做方法体替换：专用服务端解析到 Puzzle 游戏目录下的 `config` 文件夹（复用 `GlitchCoreBridge.configPath()`），不再读取可能为 `null` 的客户端实例。 |

> 说明：BoxLib 真实 jar 在运行时由 `GameClassLoader` 以 mod 类优先加载，同 FQN 的 shim 会被遮蔽；因此配置目录回退以兼容补丁方式在类定义前改写，而不是放置同包 shim 类。

### 4.2 Forge-only 改动

| 文件 | 改动 |
| --- | --- |
| `forge-shim/src/net/minecraftforge/impl/ForgeLoaderSupport.java` | `instantiate` 包裹 `Class.forName` + 构造体；失败经 `ClientOnlyClassGuard.clientOnlyFailureReason` 归因，命中客户端专属则登记容器并返回 `null`，输出可被矩阵识别的跳过行；否则按 Exception/Error 原样抛出。抽出 `registerContainer` 复用。 |

### 4.3 自测扩展（已接入 `tools/kernel_gate.sh`）

| 文件 | 改动 |
| --- | --- |
| `tools/kernel_selftest/ClientOnlyClassGuardSelfTest.java` | 新增失败链归因用例：NCDFE 指向客户端类型 → 命中；InvocationTargetException 包裹客户端 CNFE → 命中；纯 NPE（`getClient() is null`）→ 不命中。守卫自测用例由 11 增至 14。 |

## 5. 门禁输出（worktree `E:\Minecraft-Puzzle-wt\forge-w3-3`）

环境：`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`，`PUZZLE_META=/e/_puzzle-scratch/mcmeta`，`PUZZLE_VERSION_JSON=.../1.21.1-NeoForge_21.1.268.json`，`GOROOT=/e/_puzzle-scratch/go/go`。

- `./build.sh`：**EXIT 0**，`built build/puzzle.jar`。
- `./tools/kernel_gate.sh`：**EXIT 0，795 checks / 0 failed**。分项：
  - kernel-pipeline 36 / patch-rules 35 / kernel-mapping 44 / family 169 / at-srg 34 / registry 108 / attachment 122 / network 44 / payload-channel 18 / config 33 / reload-listeners 4 / fluid-item 106 / eventbus-semantics 28 / client-only-guard 14。
  - 日志：`E:\_puzzle-scratch\w3-3\kernel_gate.log`
- conformance（端口 27433）：`build=0`、`run=0`、`report=0`；`verify: pass=8 skip=0 fail=0 total=8`（probe-linkage / probe-at / probe-mixin / probe-lifecycle / probe-registry / probe-capability / probe-network / probe-resource 全 PASS）。
  - 刷新产物：`conformance/report.json`
- `./pdt issues --fail-on P0`：**EXIT 0**，`counts: P0=0 P1=0 P2=0`，`No issues matched`。
- `./pdt audit`：**EXIT 0**，`tools checked: 86`，`java files scanned: 1159`，`compat classes: 221`，`problems: 0`。

## 6. 两种场景 before → after

### 6.1 场景 A：仅 CoordinatesDisplay（无 BoxLib）

- 运行脚本：`E:\_puzzle-scratch\w3-3\run_samples.py nobox`（端口 27841，独立目录）
- After 日志：`E:\_puzzle-scratch\w3-3\run\CoordinatesDisplay-forge-13.2.0-nobox\server.log`

Before（round11 基线）关键行：

```
[Puzzle] degrade client-only class ...ConfigScreen on dedicated server: net/minecraft/client/gui/screens/Screen is absent
[Puzzle] mod coordinatesdisplay failed in ...CoordinatesDisplayForge: java.lang.NoClassDefFoundError: dev/boxadactle/coordinatesdisplay/screen/ConfigScreen
Caused by: java.lang.NoClassDefFoundError: net/minecraft/client/gui/screens/Screen
```

After 关键行（日志 405–407、523）：

```
[Puzzle] degrade client-only class dev.boxadactle.coordinatesdisplay.screen.ConfigScreen on dedicated server: net/minecraft/client/gui/screens/Screen is absent
[Puzzle] forge mod coordinatesdisplay client-only entrypoint dev.boxadactle.coordinatesdisplay.forge.CoordinatesDisplayForge skipped on dedicated server: client-only type net/minecraft/client/gui/screens/Screen
[Puzzle] initialised coordinatesdisplay
...
[Server thread/INFO]: Done (8.662s)! For help, type "help"
```

归类：`entered_world=true`；无 `mod coordinatesdisplay failed in` 行；无 NCDFE/CNFE/异常堆栈进入失败清单；记录到客户端专属跳过行。

### 6.2 场景 B：CoordinatesDisplay + BoxLib

- 运行脚本：`E:\_puzzle-scratch\w3-3\run_samples.py boxlib`（端口 27842，独立目录）
- After 日志：`E:\_puzzle-scratch\w3-3\run\CoordinatesDisplay-forge-13.2.0\server.log`

Before（w3-2 scratch）关键行：

```
[Puzzle] mod coordinatesdisplay failed in ...CoordinatesDisplayForge: java.lang.reflect.InvocationTargetException
Caused by: java.lang.NullPointerException: Cannot read field "gameDirectory" because the return value of "dev.boxadactle.boxlib.util.ClientUtils.getClient()" is null
	at ...ClientUtils.getConfigFolder(ClientUtils.java:262)
	at ...BConfigHandler.getPath(BConfigHandler.java:29)
	at ...BConfigHandler.registerConfig(BConfigHandler.java:57)
```

After 关键行（日志 407、413–421、525）：

```
[Puzzle] compat: BoxLib ClientUtils.getConfigFolder resolves to the server config dir
[BoxLib]: Initialized BoxLib v14.2.2
[Puzzle] initialised boxlib
[BoxLib]: Could not find file coordinatesdisplay.json so creating it
[BoxLib]: Successfully saved config for class ModConfig
[Puzzle] initialised coordinatesdisplay
...
[Server thread/INFO]: Done (5.660s)! For help, type "help"
```

归类：`entered_world=true`；无 NPE、无 mod 失败行；BoxLib 配置目录回退到服务端 `config` 文件夹，配置写入成功。

### 6.3 附带回归：仅 BoxLib

- 运行脚本：`E:\_puzzle-scratch\w3-3\run_samples.py boxlib-only`（端口 27843）
- 日志：`E:\_puzzle-scratch\w3-3\run\Boxlib-forge-14.4.2\server.log`
- 结果：`entered_world=true`，`mod_fail_lines=[]`，`err_lines=[]`，success；BoxLib 自身不调用 `getConfigFolder`，补丁对其无副作用。

## 7. 残余缺口与诚实限制

1. **CoordinatesDisplay 在场景 B 未被显式标记为 client-only 跳过**：场景 B 中配置目录回退后构造体未触发客户端类型链接失败，入口因此继续走到「初始化完成」。客户端 HUD/渲染代码在专用服务端不会被执行；但严格按真实 Forge 语义，纯客户端模组本不应在服务端构造。静态「引用即跳过」会误伤 `dynamic-fps` 等混合模组，本轮未采用。后续可考虑基于事件订阅隔离/客户端代理判定的更细规则。
2. **`ClientUtils.getClient()` 语义未真实提供**：本轮只把配置目录读取降级为非空服务端路径；`getClient()` 仍返回 `null`，其余依赖客户端实例的 BoxLib 访问器（窗口、键盘、当前屏幕等）在专用服务端仍不可用。FORGE_COMPAT §7.6 的其余 BoxLib 服务端限制未在本轮解除。
3. **Bookshelf 失败未处理**：round11 另一 failed 样本 `Bookshelf-forge-1.21.1-21.1.60`（entered=False，`Services.CONTENT_PROVIDERS`）与本轮链路无关，保持原状。
4. **降级诊断行保留**：场景 A 仍保留一条 `degrade client-only class ... Screen is absent` 记录；这是有意保留的归因线索，不计为样本失败。
5. 样本级矩阵由集成侧 harness 聚合；本轮交付的是本工作树 conformance 8/8 门禁与两场景独立目录日志证据，未改动主检出或其它 worktree。

## 8. 复现与 scratch 布局

- 脚本（不入库）：`E:\_puzzle-scratch\w3-3\run_samples.py`（`nobox` / `boxlib` / `boxlib-only`）。
- 解包：`E:\_puzzle-scratch\w3-3\cdx-unpack\`、`E:\_puzzle-scratch\w3-3\boxlib-unpack\`。
- 运行日志：`E:\_puzzle-scratch\w3-3\run\<slug>\server.log`。
- 门禁日志：`E:\_puzzle-scratch\w3-3\build.log`、`kernel_gate.log`。
