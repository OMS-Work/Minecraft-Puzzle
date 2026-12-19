# Round7 · P4 阶段 D：注册表委托切默认（d-default）

- 分支：`p4/d-default`（worktree `E:\Minecraft-Puzzle-wt\d-default`，基线 `b632183`）
- 依据：《Forge 块路线纠正与重构方案》§3.3 / §4.1 阶段 D；[ADR-0006](../adr/0006-forge-family-registry.md)；[round6/d-registry.md](../round6/d-registry.md)
- 结论：family `RegistryService` 委托路径由 opt-in 翻为**默认启用**；显式 `-Dpuzzle.platform.family.registry=false` 保留为临时退回旧路径（NeoForge Pending 队列 + 直写原版注册表）的口子。`RegisterEvent.getForgeRegistry()` 由 null 改为最小真实 `IForgeRegistry` 视图；family 路径仍构造绑定 NeoForge `DeferredHolder`，但不镜像进 NeoForge Pending 队列。

## 1. 开关语义与默认值

| 取值 | 语义 |
|---|---|
| 属性未设置（缺省） | **走 family 委托**：`DeferredRegister`/`RegistryObject`/`RegisterEvent` 经 `RegistryService` STAGED→事件批量落地→freeze 快照 |
| `-Dpuzzle.platform.family.registry=false`（字面量，大小写不敏感） | **退回旧路径**：NeoForge Pending 队列 + `flushAll()` 兜底 + `RegisterEvent.Helper` 直写原版注册表 |
| 其他任意值（`true` / `0` / 空串 / 拼写错误） | 视为启用（family 委托）；只有字面量 `false` 关闭 |

- 开关读取点：`forge-shim/.../registries/ForgeRegistryBridge.enabled()`。
- 启动证据：启用时打印 `platform-forge-family registry delegation enabled (... default-on; =false falls back to legacy path); staging through RegistryService (STAGED)`；退回时打印 `platform-forge-family registry delegation disabled (... =false); legacy NeoForge Pending queue + direct registration`。

## 2. 代码改动点

| 文件 | 改动 |
|---|---|
| `forge-shim/.../registries/ForgeRegistryBridge.java` | `enabled()` 改为 default-on 语义；类注释/日志同步更新（缺省委托，`=false` 退回） |
| `forge-shim/.../registries/DeferredRegister.java` | family 分支：`stage` 入 `RegistryService`；构造绑定 NeoForge `DeferredHolder`（holder/API 对齐）；**不**加入 NeoForge Pending 队列；javadoc 说明 supplier 只在 family 落地时求值一次 |
| `forge-shim/.../registries/RegistryObject.java` | 新增 holder 字段与 family 构造重载；`getHolder()` 返回绑定 holder（旧路径仍为 null） |
| `forge-shim/.../registries/RegisterEvent.java` | `getForgeRegistry()` 不再返回 null：新增最小 `BridgeRegistry<V>` 视图；读取经原版注册表并合并 family 暂存/落地条目；写入在委托启用时进 family service（冻结后写入抛 `IllegalStateException`），旧路径直写原版注册表 |
| `forge-shim/.../impl/ForgeRegisterEventDriver.java` | 启动日志补禁用分支证据行；落地/freeze 逻辑不变 |
| `tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java` | 新增 H 组开关语义断言：缺省启用、`=false` 关闭、`=true` 启用、未识别值启用、空串启用（原有 106 checks 不降低） |
| `conformance/tier-a/probe-registry/.../ProbeRegistry.java` | 新增 `RegisterEvent` 监听，打印 `forgeRegistry=non-null/null`；保留原有 `item present=...` 与 `family delegation=...` 行 |
| `conformance/tier-a/probe-registry/probe.json` | 契约期望补 `family delegation=enabled`、`postFreezeRejected=true`、`forgeRegistry=non-null`（原有 `item present=true` 保留） |
| `docs/COMPAT_SWITCHES.md`、`docs/adr/0006-...md` | 开关默认值/语义/退役条件更新；ADR 追加 round7 状态注记（不重写历史） |

## 3. 缺口处理结论

### 3.1 `RegisterEvent.getForgeRegistry()`（round6 遗留 null）

- **已实现最小真实视图** `BridgeRegistry<V>`（`IForgeRegistry` 子集）：
  - 读取：原版注册表为准，合并 family service 中已暂存/落地条目（`containsKey`/`getValue` 双查）；
  - 写入：委托启用 → `service.register(registryKey, id, value)`（窗口关闭/冻结后由 service 抛 `IllegalStateException`）；旧路径 → `Registry.register(vanilla, id, value)`；
  - 迭代/键集/条目集：回原版注册表。
- **诚实边界**：真实 Forge `ForgeRegistry` 的条目生命周期回调（add/bake/clear/validate/create）、注册表快照、委托持有者与标签管理器仍未建模；依赖这些 Forge 专属簿记面的模组不在本视图覆盖范围内（见 `RegisterEvent` 类注释）。

### 3.2 NeoForge `DeferredHolder` 镜像（round6 遗留缺口）

- **结论：部分补齐，不镜像进 Pending 队列。**
  - family 路径仍 `DeferredHolder.create(key, id)` 构造一个绑定条目的 holder，由 `RegistryObject.getHolder()` 暴露，供 holder/API 对齐；
  - **有意不**把条目加入 NeoForge Pending 队列：中心 `flushAll()` 兜底不覆盖 family 暂存条目，延迟工厂只在 family 落地时求值一次，避免 flushAll 二次求值 supplier；
  - 仍不适用：依赖 NeoForge `entries` 字段、registrate `lateBindRegistrate` 的机制对 Forge `DeferredRegister` 不生效。

### 3.3 其他默认开启后排查项

- **冻结后晚注册**：默认烟测与探针日志中未见 `IllegalStateException` 晚到写入、`frozen; skipping late landing` 或 `registration failed` 记录；`ForgeRegisterEventDriver.fireForLateBuses` 晚到 pass 在本轮服务端实测未抛错（客户端晚构造场景未验证，沿用 round6 限制）。
- **跨注册表写入时序**：未在本轮消除；A 注册表事件中注册 B 注册表条目且 B 已先落地时，留到 `freeze()` 兜底落地，而非即时写入原版注册表。
- **既有模组失败（非本轮回归）**：默认烟测与 `=false` 旧路径烟测**同一位置**复现 `CoordinatesDisplayForge` 构造期 NPE（`BoxLib ClientUtils.getClient()` 在专用服务端为 null，读取 `gameDirectory` 字段失败）。两条路径均为 Done、ERROR=0，该失败为既有问题，与注册表委托切换无关。

## 4. 验证命令与关键输出（本机实测）

环境：Windows + Git Bash `E:\Git\bin\bash.exe`；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`；
`PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"`；
`PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"`；`unset _JAVA_OPTIONS`。

### 4.1 构建 `./build.sh`

- **EXIT=0**；仅既有 Unsafe/deprecation/unchecked 警告；产物 `build/puzzle.jar`、各 demo jar 正常落地。

### 4.2 内核门禁 `./tools/kernel_gate.sh`

- **EXIT=0**，合计 **464 checks / 0 failed**（基线 459，未退化；registry 106→111，+5 开关语义断言）：

| 自检 | 结果 |
|---|---|
| boundaries (I1/I2) | `files=34 packages=6 violations=0 advisories=13` PASS |
| kernel-pipeline | `checks=36 failures=0` |
| patch-rules | `35 passed, 0 failed` |
| kernel-mapping | `checks=44 failures=0` |
| platform-forge-family | `160 passed, 0 failed` |
| platform-forge-family-registry | `111 passed, 0 failed`（含缺省启用 / `=false` 关闭 / `=true` / 未识别值 / 空串 5 条开关断言） |
| platform-forge-family-attachment | `58 passed, 0 failed` |
| platform-forge-family-network | `20 passed, 0 failed` |

### 4.3 conformance 探针

- `python tools/conformance.py build` → **EXIT=0**，`compiled=8 skipped=0`。
- `python tools/conformance.py run --timeout 75 --port 26901` → **EXIT=0**，`run: pass (ok)`；`Done (5.013s)`。
- 探针关键行（默认不传 property，委托启用）：
  ```
  [Puzzle] platform-forge-family registry delegation enabled (... default-on; =false falls back to legacy path); staging through RegistryService (STAGED)
  [probe-registry] forgeRegistry=non-null
  [Puzzle] family registry landed 1 entry for minecraft:item
  [Puzzle] platform-forge-family registry frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0
  [probe-registry] item present=true resolved=probe-registry:probe_item
  [probe-registry] family delegation=enabled frozen=true staged=1 landed=1 snapshot=1
  [probe-registry] postFreezeRejected=true
  ```
- `python tools/conformance.py verify` → **EXIT=0**，`pass=8 skip=0 fail=0 total=8`（8/8 PASS）。
- `python tools/conformance.py report` → **EXIT=0**，Tier A `compiled=8 skipped=0`，结构兼容。

### 4.4 默认参数服务端烟测（6 模组 + BoxLib，不传任何 property）

- 命令：`timeout 45 ./puzzle --target server --game-dir run-test --mods run-test/mods-rebase --version-json "$PUZZLE_VERSION_JSON" --libraries-dir "$PUZZLE_META/libraries"`
- **SERVER_EXIT=124**（timeout 预期）；**ERROR_COUNT=0**；`Done (1.207s)`。
- 委托证据行：
  ```
  [Puzzle] platform-forge-family registry delegation enabled (... default-on; =false falls back to legacy path); staging through RegistryService (STAGED)
  [Puzzle] family registry landed 1 entry for minecraft:item
  [Puzzle] platform-forge-family registry frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0
  ```
- 唯一 caught 模组失败：`CoordinatesDisplayForge` 构造期 NPE（见 §3.3，`=false` 旧路径同位置复现，非本轮回归）。

### 4.5 显式 `-Dpuzzle.platform.family.registry=false` 回退验证

- 探针（`--mods conformance/build/mods --jvm-args "-Dpuzzle.platform.family.registry=false"`）：**EXIT=124**（timeout 预期），**ERROR=0**，`Done (5.067s)`，关键行：
  ```
  [Puzzle] platform-forge-family registry delegation disabled (... =false); legacy NeoForge Pending queue + direct registration
  [probe-registry] item present=true resolved=probe-registry:probe_item
  [probe-registry] family delegation=disabled frozen=false staged=0 landed=0 snapshot=0
  ```
- 旧路径烟测（`--mods run-test/mods-rebase --jvm-args "-Dpuzzle.platform.family.registry=false"`）：**EXIT=124**，**ERROR_COUNT=0**，`Done (1.351s)`；同一 `CoordinatesDisplayForge` NPE 复现（既有问题）。

## 5. 诚实限制

1. **客户端晚构造 Forge mod**：`fireForLateBuses` 晚到 pass 未在客户端验证；晚到模组在冻结后 `DeferredRegister.register(...)` 按契约抛 `IllegalStateException`，服务端本轮实测未触发。
2. **跨注册表写入时序**：见 §3.3；跨表条目依赖 `freeze()` 兜底落地。
3. **`BridgeRegistry` 视图边界**：不含 Forge 生命周期回调/快照/委托持有者/标签管理（§3.1）。
4. **family 包尚未接 `PlatformAdapters` / `dev.puzzle.adapter.forge`**；旧直写路径仍作为 `=false` 回退口子保留。
5. 探针契约断言（`family delegation=enabled` 等）以默认启用配置为准；`tools/conformance.py run` 不透传 `--jvm-args`，`=false` 回退由直接 `./puzzle --jvm-args` 命令验证。
6. 本轮未跑完整 Tier B 真实模组矩阵；默认开启后的广模组兼容性仍需后续回归确认。

## 6. 集成注意

- 可能冲突文件：`forge-shim/.../registries/{ForgeRegistryBridge,DeferredRegister,RegistryObject,RegisterEvent}.java`、`forge-shim/.../impl/ForgeRegisterEventDriver.java`、`tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java`、`conformance/tier-a/probe-registry/**`（WS-E/WS-F 若碰同文件需复核）。
- 提交前已还原 `conformance/report.json`（不携带本轮探针运行记录）；`conformance/run.log`、`conformance/build/`、`build/`、`run-test/` 为 gitignore 产物，未入库。
- 本轮**未**动 P5 旧 shim 删除事项；`=false` 旧路径与旧直写接口的退役门槛见 `docs/COMPAT_SWITCHES.md` §3。
- 日志位置（未入库）：本 worktree 之外的 agent scratch 目录 `.../agents/s_000bSqvM6oa/scratch/`（`default_smoke_r7.log`、`false_probe_r7.log`、`false_smoke_r7.log`）。
