# Round 6 · P3 Mixin 真实注入差分与 probe-mixin 修复

- 分支：`p3/mixin-diff`（基于 `forge-compat-p4-stage-bch` `440e676`）
- 工作目录：`E:\Minecraft-Puzzle-wt\p3-mixin`
- 日期：2026-12-19
- 范围：任务 A（修复 `probe-mixin` 注入失败）+ 任务 B（G4 从合成目标 passthrough 推进到真实目标字节码双引擎结构差分）

## 1. 任务 A：probe-mixin 注入冲突修复

### 1.1 根因

上游 Mixin 0.8.7 下 `InvalidInjectionException` / `SugarApplicationException` 的根因逐条核对 1.21.1 Mojmap 游戏字节码后确认：

| # | 原探针写法 | 根因（字节码核对结果） |
|---|---|---|
| 1 | `@ModifyExpressionValue` 目标 `Scoreboard.getScoreForName` 挂在 `Player#getScore()` | `getScore()` 读取的是 `SynchedEntityData`，字节码里根本没有 `Scoreboard.getScoreForName` 调用，注入点不存在 |
| 2 | `@Overwrite` 覆写 `getScore()` 与同方法上的 `@ModifyConstant` 共存 | `@Overwrite` 整体替换方法体，原指令被抹掉，常量注入器失去绑定目标 |
| 3 | `@Accessor("score")` | `Player` 不存在 `score` 字段（分数走 `SynchedEntityData` / `DATA_SCORE_ID`） |
| 4 | `@Invoker("drop")` 签名 `ItemEntity drop(boolean)` | 实际重载为 `drop(ItemStack, boolean)` 与 `drop(ItemStack, boolean, boolean)`，无 `drop(boolean)` |
| 5 | `@Redirect` / `@WrapOperation` 指向 `tick` 内 `isShiftKeyDown()` | `Player.tick()` 字节码不调用 `isShiftKeyDown()`；且两个注入器争用同一调用点 |
| 6 | `@ModifyArg` 目标 `ItemEntity.setDefaultPickUpDelay` | 实际调用的是 `ItemEntity.setPickUpDelay(I)V` |
| 7 | `@Share("probe-state") Object shared` | MixinExtras 要求 `@Share` 参数类型必须是 `LocalRef` 变体（`@Share parameter must be some variation of LocalRef`），`Object` 直接抛 `SugarApplicationException` |
| 8 | 初始化器类 `ProbeMixinMod` 放在 mixin 配置归属包内 | Mixin 将 `dev.puzzle.conformance.mixin.*` 保留为 mixin 包，包内类被直接引用触发 `IllegalClassLoadError: ... cannot be referenced directly` |

### 1.2 修复后的注入点映射（注解族全覆盖，均落在真实存在的指令上）

| 注解族 | 目标类 / 方法 | 注入点 |
|---|---|---|
| `@Accessor` | `Player` | 真实字段 `inventory: Inventory` |
| `@Invoker` | `Player` | 真实受保护方法 `dropEquipment()` |
| `@Redirect` | `Player#tick` | `Player.isSleeping()Z`（字节码内真实调用点） |
| `@ModifyArg` | `Player#drop(ItemStack,ZZ)` | `ItemEntity.setPickUpDelay(I)V`，参数 index 0 |
| `@ModifyVariable` | `Player#drop(ItemStack,ZZ)` | HEAD，第 0 个参数 `ItemStack` |
| `@ModifyConstant` | `Player#drop(ItemStack,ZZ)` | 常量 `40`（拾取延迟 bipush） |
| `@Overwrite` | `Player#shouldShowName()` | 无其他注入器共存的独立方法 |
| `@WrapOperation` | `Player#tick` | `FoodData.tick(Player)V`（与 Redirect 不同调用点） |
| `@ModifyExpressionValue` + `@Local` + `@Share` | `Player#drop(ItemStack,ZZ)` | `RandomSource.nextFloat()F`；`@Local ItemEntity`（局部槽 6）；`@Share LocalRef<Object>` |
| `@Inject` + `@Shadow` | `MinecraftServer#tickServer` | HEAD；`@Shadow nextTickTimeNanos`（真实私有字段） |

初始化器移到兄弟包 `dev.puzzle.conformance.mixinmod`，`puzzle.mod.json` 入口同步更新；`tickServer` 钩子在首 tick 与每 100 tick 各打印一次运行期证据，避免短启动观察不到。

## 2. 任务 B：G4 真实目标差分 harness

### 2.1 相对旧版的推进

旧版 G4 对 ASM 现场合成的空壳类做 passthrough，注解族结论来自静态矩阵、不经过真实目标字节码。本轮推进为：

1. **真实目标字节码**：从反混淆游戏 jar（`run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar`，可由 `PUZZLE_GAME_JAR` / `-Dpuzzle.gameJar` 覆盖）读取真实原版类字节码：
   - `net.minecraft.util.Mth`：21 860 字节，101 方法，24 字段，2 780 条指令；
   - `net.minecraft.world.level.block.state.BlockState`：2 843 字节，3 方法，1 字段，25 条指令。
2. **双引擎实际应用**：同一真实字节码分别经上游适配器（`UpstreamMixinEngine`）与自研适配器（`SelfMixinEngine`）的 `transformClassBytes` 实际处理，记录输入/输出 SHA-256、字节长度、changed 标志。
3. **结构等价比较**：ASM 解析输入/输出字节码，输出类签名摘要（access、父类、接口、方法签名集合、字段签名集合、指令计数）；差分摘要给出方法/字段集合是否一致、新增/移除方法与字段、指令数差值。
4. **逐注解族真实结果**：11 个注解族（inject / redirect / modifyArg / modifyVariable / modifyConstant / overwrite / shadow / accessor / invoker / wrapOperation / modifyExpressionValue）各自记录注解类可加载性、真实目标摘要、变换状态与结构差分。

### 2.2 诚实记录的现状（不得解读为注入成功）

- 离线探针未绑定 `GameClassLoader`，**没有注册任何 mod mixin 配置**，因此注入器匹配（injector binding）无法在离线 harness 内 exercise；本轮所有真实目标上的变换状态均为 `passthrough`（输出字节 == 输入字节，结构差分指令数差值 0）。真实 mod 集合的注入覆盖由游戏内 conformance 探针（`probe-mixin`）承担，已在本轮通过。
- `self` 适配器在离线探针中解析到的 legacy `dev.puzzle.mixin` transformer 槽位持有的是**同一个 vendored 上游 transformer 实例**，因此 self 侧字节与上游镜像；**自研自有原生注入器尚未实现**，报告中按 unsupported 记录，未伪造通过。
- 默认引擎路线未改动：缺省仍为 `upstream`；`self/legacy/experimental/puzzle` 仅为实验回退。

### 2.3 报告与日志

- 合并报告：`tools/mixin_gate/g4-diff-report.json`（逐引擎片段 + `comparison` 结构差分 + `summary` 计数）。
- JVM 原始输出保留：`tools/mixin_gate/g4-diff.log`（被 `*.log` 忽略规则排除在版本库外，仅作本地证据留存）。
- 上游初始化探针报告：`tools/mixin_gate/gate-report.json`。

## 3. 验证记录

环境：JDK 21.0.9（`D:\forge\runtime\jdk-21.0.9+10`），Windows，Git Bash。

| 步骤 | 命令 | 退出码 | 关键结果 |
|---|---|---|---|
| 主构建 | `./build.sh` | 0 | `built build/puzzle.jar`；4 个 demo/loader jar 产出 |
| 探针编译 | `python tools/conformance.py build --probe probe-mixin` | 0 | `probe-mixin: compiled`，无 missing 符号 |
| 探针运行 | `python tools/conformance.py run --timeout 75 --port 25931` | 0 | `run: pass (ok)`；`failureLines: []` |
| 探针报告 | `python tools/conformance.py report` | 0 | `run.status=pass`；probeLines 含 `[probe-mixin] initialised`、`[probe-mixin] tickServer hook reached 1, nextTickTimeNanos=7007222214900` |
| 内核门禁 | `./tools/kernel_gate.sh` | 0 | 边界 violations=0（advisories=13，既有）；pipeline 36/0；patch-rules 35/0；mapping 44/0；platform-forge-family 160/0 |
| 上游初始化门 | `python tools/mixin_gate/run_gate.py` | 0 | 27 上游类 / 10 Extras 类全可加载；Puzzle-service 引导 ok，环境版本 0.8.7 |
| G4 差分 | `python tools/mixin_gate/diff_harness.py` | 0 | total=11，consistent=11，diff=0，skip=0，failed=0；双引擎 available=true / enabled=true / transformerBound=true |
| 服务端烟测 | `./puzzle --target server --game-dir run-test --mods run-test/mods-rebase -- --nogui --port 25932` | 124（timeout 收尾） | `Done (1.380s)!`；字面 `ERROR` 计数 0；见 §5 已知项 |

## 4. 与 WS-G（conformance 脚本）的交集与合并注意点

- 本轮**未改动** `tools/conformance.py`、`kernel_gate.sh`、`check_boundaries.py` 等共享脚本；probe 侧改动全部在 `conformance/tier-a/probe-mixin/**` 与 `tools/mixin_gate/**`。
- 交集文件：`conformance/report.json`（由 `conformance.py report` 重新生成，包含所有探针，非仅 probe-mixin）；合并时以 WS-G 最新生成版本为准，避免覆盖其对其他探针的断言结论。
- `conformance/build/`、`run-test/`、`build_verify_*` 为本地构建/运行产物，不入库。
- 若 WS-G 后续调整 probe 编译 classpath 或 mixin 配置发现逻辑，需确认 `probe-mixin.mixins.json` 包前缀 `dev.puzzle.conformance.mixin` 与新入口包 `dev.puzzle.conformance.mixinmod` 不再互相归属。

## 5. 诚实限制与遗留

1. G4 离线 harness 尚未注册真实 mod mixin 配置，注入器匹配成功率/失败隔离只能在游戏内门禁度量；下一步应把 conformance 已通过的 `probe-mixin` 配置接入差分链路，产出上游 vs 自研在真实注入下的字节码/行为对比。
2. `self` 适配器当前镜像上游 transformer；自研原生注入、自有访问器/调用器生成、自有局部变量糖处理均未独立实现，矩阵中对应能力保持「部分/无」标注。
3. 服务端烟测中 `coordinatesdisplay` 在专用服务端初始化抛 `InvocationTargetException`（`ClientUtils.getClient()` 为 null，客户端侧模组触碰客户端工具类）；该失败在 Round-5 基线日志中已存在，属既有隔离记录，非本轮回归。
4. `gate-report.json` 中 bare bootstrap NPE 与 MixinExtras init NPE 为离线探针未绑定容器/transformer 的既有限制；G4 片段在 transformer 绑定后 Extras 初始化为 ok。
