# P4 阶段 D：注册表委托（RegistryService / DeferredRegister / RegistryObject / RegisterEvent）

- 分支：`p4/d-registry`（worktree `E:\Minecraft-Puzzle-wt\d-registry`）
- 依据：《Forge 块路线纠正与重构方案》§3.3 / §4.1 阶段 D；`docs/adr/0003-platform-forge-family.md`；[ADR-0006](../adr/0006-forge-family-registry.md)
- 结论：family 侧 `RegistryService` 补齐 STAGED 窗口/延迟暂存/批量落地回调/冻结快照/失败记录/按 registryKey 视图 API；
  forge-shim 侧新增 `ForgeRegistryBridge`，`DeferredRegister` / `RegistryObject` / `RegisterEvent` /
  `ForgeRegisterEventDriver` 在 opt-in 系统属性 `-Dpuzzle.platform.family.registry=true` 下真正委托
  `RegistryService`。默认（属性未设置）行为与旧路径完全一致，已用默认服务端烟测与探针自证。

## 1. 设计

### 1.1 family `RegistryService<T>`（`src/main/java/dev/puzzle/platform/forge/family/registry/RegistryService.java`）

保持零 `net.minecraft.*` / `net.minecraftforge.*` / `net.neoforged.*` 编译期 import（仅 `dev.puzzle.kernel.spi.RegistryMode` 与 JDK 类型），
不调用 `defineClass`。既有方法签名全部保留并兼容（原 160 checks 自测不回归），新增/强化的语义：

| API | 语义 |
|---|---|
| `register(registryKey, id, value)` | 暂存已构造值；窗口关闭/冻结后抛 `IllegalStateException`；重复 key **first-wins** |
| `stage(registryKey, id, Supplier<? extends T>)` | 暂存延迟工厂（STAGED）；工厂只在落地/冻结兜底落地时求值一次并缓存；重复 key 返回 `false`（first-wins）；窗口外/冻结后抛 `IllegalStateException` |
| `closeWindow()` / `isWindowOpen()` / `isWindowClosed()` | 注册窗口状态机：open → closed → frozen；close 不冻结，冻结后窗口必然关闭 |
| `setLandingHandler(LandingHandler<T>)` | 可选平台落地回调 `(registryKey, id, value) -> acceptedValue`；由 shim/adapter 注入，family 内不出现平台类型；回调返回值覆盖为平台实际接受值（平台侧 first-wins） |
| `land(registryKey)` / `landAll()` | 事件驱动的批量落地；按声明顺序处理未落地条目；**冻结后调用抛 `IllegalStateException`** |
| `freeze()` | 关窗 → 尽力落地剩余条目 → 生成不可变快照（仅包含已落地且有解析值的条目）；幂等（二次调用不重新落地、不重复触发 listener） |
| `setFreezeListener(Runnable)` | 可选冻结回调（用于日志/证据）；回调异常记录为 failure 但不中断冻结 |
| `lookup` / `value` / `isPresent` / `isStaged` / `isLanded` | 解析视图：直接 `register` 的值立即可见；延迟 `stage` 的条目只有在落地后才可见（`RegistryObject.get/isPresent` 因此反映真实落地状态） |
| `view(registryKey)` / `registryKeys()` / `size(registryKey)` / `resolvedCount()` / `landedCount()` / `failures()` | 按 registryKey 的不可变视图、声明顺序、计数与失败诊断（`Failure(registryKey,id,stage,cause)`，stage = resolve/land） |
| 失败与重试 | 工厂抛错/返回 null 或落地回调抛错时：记录 failure、不标记已落地、不进入快照，其余条目继续；再次 `land`/`freeze` 可重试并清除 failure |
| 线程安全 | 所有公开方法 `synchronized` |

### 1.2 forge-shim 桥（`forge-shim/src/net/minecraftforge/registries/ForgeRegistryBridge.java`）

- 持有共享 `RegistryService<Object>`（`RegistryMode.STAGED`），静态安装
  `LandingHandler`：把条目写入原版注册表（`BuiltInRegistries.REGISTRY` 查找，回退 `NeoForgeRegistries.byId`；
  解包 registry proxy 到可写注册表；`containsKey` 时返回已有值保持平台侧 first-wins；写入后调用
  `RegistryCallbackCompat.notifyAdd`），以及 `FreezeListener` 打印冻结证据行。
- `enabled()` 读取 `Boolean.getBoolean("puzzle.platform.family.registry")`（**默认 false**）。
- `landRegistry(ResourceKey)`：冻结后直接返回 0（晚到总线 pass 不重复落地）；否则调用 `service.land(registryKeyString)`。
- `freeze()` / 自省方法 `frozen()/stagedCount()/landedCount()/snapshotSize()`（探针与日志用）；
  `resetForTests()` 供测试替换服务实例。

### 1.3 委托接入点

| 文件 | 默认（属性未开） | 开启 `puzzle.platform.family.registry=true` 后 |
|---|---|---|
| `forge-shim/.../registries/DeferredRegister.java` | 不变：NeoForge `DeferredHolder` + 共享 `Pending` 队列 + `flushAll()` 兜底 | `register(name, supplier)` 调用 `service.stage("minecraft:item" 等 registry location, "modid:name", supplier)`（first-wins，冻结后抛 ISE），返回绑定 service 的 `RegistryObject`；`onRegisterEvent` 直接返回（条目已在暂存，批量落地由 driver 完成）；不再进入 NeoForge 队列 |
| `forge-shim/.../registries/RegistryObject.java` | 不变：委托 `DeferredHolder`/supplier | `get()`/`isPresent()` 经 `RegistryService.value/isPresent` 解析（未落地返回 null/false；冻结后解析到落地值） |
| `forge-shim/.../registries/RegisterEvent.java` | 不变：`Helper.register` 直接 `Registry.register(vanilla)` | `Helper.register` 调 `service.register(registryKey, id, value)` 暂存（first-wins，冻结后抛 ISE） |
| `forge-shim/.../impl/ForgeRegisterEventDriver.java` | 不变 | 启动时打印 `platform-forge-family registry delegation enabled ...`；每个注册表事件派发完所有 mod bus 后 `landRegistry(key)` 批量落地并打印 `family registry landed N entry/ies for <registry>`；整轮结束后 `freeze()` 打印 `platform-forge-family registry frozen: staged=.. resolved=.. landed=.. snapshot=.. failures=..` |
| `conformance/tier-a/probe-registry/.../ProbeRegistry.java` | 原有 `[probe-registry] item present=true resolved=probe-registry:probe_item` 行保持 | 额外打印 `family delegation=enabled frozen=true staged=1 landed=1 snapshot=1`、`postFreezeRejected=true`；构造期重复注册同名物品验证 first-wins（staged 仍为 1） |

写入生命线：`DeferredRegister.register(name, supplier)` / `RegisterEvent.register(...)`（窗口内，staged）
→ `ForgeRegisterEventDriver` 在每个注册表事件后 `service.land(registryKey)`（批量落地到原版注册表）
→ 全部事件结束 `service.freeze()`（关窗 + 不可变快照）→ `FMLCommonSetupEvent` 等生命周期里
`RegistryObject.get()/isPresent()` 经 service 解析；冻结后任何写入尝试（包括 `DeferredRegister.register`、
`RegisterEvent.register`、`service.land`）抛 `IllegalStateException`。

## 2. opt-in 属性与启动方式

- 属性：`-Dpuzzle.platform.family.registry=true`（`ForgeRegistryBridge.ENABLED_PROPERTY`）。默认未设置 = 旧路径。
- 注意：`./puzzle` 的 `PUZZLE_JAVA_OPTS` 只作用于 Stage-1 启动器 JVM；Stage-1 `Launch` 只把 `--jvm-args "..."`
  透传给游戏 JVM。因此真实服务端开启方式：
  `./puzzle --target server --game-dir ... --mods ... --jvm-args "-Dpuzzle.platform.family.registry=true" -- --nogui`
  （`tools/conformance.py run` 当前不透传 `--jvm-args`，故 opt-in 探针直接用上面的 `./puzzle` 命令跑，
  `conformance/build/mods/probe-registry.jar` 由 `python tools/conformance.py build --probe probe-registry` 生成）。

## 3. 验证命令与关键输出（本 worktree 实测）

环境：Windows 10 + Git Bash `E:\Git\bin\bash.exe`，`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`，
`PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"`，
`PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"`，`unset _JAVA_OPTIONS`。

1. 构建 `./build.sh` → **EXIT=0**（仅既有 shim 警告；`built build/puzzle.jar` / `built run-test/mods/forgedemo.jar` 等）。
2. 门禁 `./tools/kernel_gate.sh` → **EXIT=0**
   - `[boundaries] kernel files=34 packages=6 violations=0 advisories=13` / `PASS (I1/I2)`
   - `[patch-rules] 35 passed, 0 failed`
   - `[platform-forge-family] 160 passed, 0 failed`（旧 160 checks 无回归）
3. 新增自测（单文件源码模式，同现有风格；未改共享 selftest 与 `tools/kernel_gate.sh`）
   `java -cp 'build/classes;libs/*' tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java`
   → **EXIT=0**，`[platform-forge-family-registry] 106 passed, 0 failed`
   （覆盖：旧契约兼容、窗口 open→closed→frozen 与窗口外/冻结后 ISE、延迟工厂只求值一次、按注册表批量落地、
   first-wins、resolve/land 失败记录与重试、null 返回、冻结 listener 异常隔离、按 registryKey 视图/计数/不可变、
   handler 接受值覆盖、并发暂存/并发重复 key 唯一胜者）。
4. conformance `probe-registry`（默认关闭属性）：`python tools/conformance.py build --probe probe-registry` → EXIT=0
   （`probe-registry: compiled`）；`python tools/conformance.py run --timeout 75 --port 26841` → EXIT=0，
   `[conformance] run: pass (ok)`，`Done (7.835s)`，ERROR 计数 0，关键行：
   ```
   [probe-registry] constructed
   [probe-registry] item present=true resolved=probe-registry:probe_item
   [probe-registry] family delegation=disabled frozen=false staged=0 landed=0 snapshot=0
   ```
5. conformance `probe-registry`（开启委托属性，同一 `conformance/build/mods/probe-registry.jar`，直接 `./puzzle` + `--jvm-args`）：
   EXIT=124/0（到 Done 后由 timeout 结束），`Done (5.751s)`，ERROR 计数 0，关键行：
   ```
   [Puzzle] platform-forge-family registry delegation enabled (puzzle.platform.family.registry=true); staging through RegistryService (STAGED)
   [Puzzle] family registry landed 1 entry for minecraft:item
   [Puzzle] platform-forge-family registry frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0
   [probe-registry] item present=true resolved=probe-registry:probe_item
   [probe-registry] family delegation=enabled frozen=true staged=1 landed=1 snapshot=1
   [probe-registry] postFreezeRejected=true
   ```
   （`staged=1` 同时证明构造期重复注册同名 `probe_item` 未覆盖、first-wins 生效；`postFreezeRejected=true`
   证明冻结后 `DeferredRegister.register` 抛 `IllegalStateException`；`snapshot=1` 为不可变快照条目数。）
6. 默认服务端烟测（6 模组 + BoxLib，`--mods run-test/mods-rebase --game-dir run-test`，不开启属性）：
   `SERVER_EXIT=124`（timeout 预期），`ERROR_COUNT=0`，`Done (1.823s)`，日志中无 `family registry` 行（默认路径未触发委托）。

## 4. 诚实限制

1. **默认关闭**：委托路径由 `-Dpuzzle.platform.family.registry=true` opt-in。真实的 6 模组 + BoxLib 烟测只有
   **默认关闭**配置实测（Done/0 ERROR）；**开启属性的真实模组烟测未跑**（风险：部分模组在生命周期阶段晚注册，
   冻结后会按契约直接抛 ISE），因此默认启动链路不变，开启后目前仅用 `probe-registry` 专用服务端实测通过。
2. **晚到 Forge mod bus（客户端 `fireForLateBuses`）**：开启属性时主 pass 已 freeze；晚构造模组的
   `DeferredRegister.register(...)` 按契约抛 `IllegalStateException`，`ForgeRegisterEventDriver` 的
   `landRegistry` 在冻结后直接 no-op（不会二次落地/二次冻结）。客户端场景未验证。
3. `RegisterEvent.getForgeRegistry()` 仍返回 null（真实 ForgeRegistry 包装未建模，与旧 shim 注释一致，未在本波次扩大范围）。
4. 开启属性后 `DeferredRegister` 不再把条目镜像进 NeoForge `Pending` 队列（也不创建 `DeferredHolder`），
   因此依赖 NeoForge `entries` 字段/registrate `lateBindRegistrate` 的机制对 Forge `DeferredRegister` 不适用；
   跨注册表写入（在 A 注册表事件中注册 B 注册表条目）若 B 已先落地，会留到 `freeze()` 兜底落地，而不是即时写入原版注册表。
5. 新增自测 `PlatformForgeFamilyRegistrySelfTest` 只覆盖纯 family 层（gate 的 `-cp build/classes:libs/*` 不含
   `net.minecraft.*`），shim 层委托集成由真实服务端 `probe-registry`（开启/关闭两种配置）验证；未修改 `tools/kernel_gate.sh`，
   主代理合并后需把新自测接入门禁。
6. family 包未接 `PlatformAdapters` / `dev.puzzle.adapter.forge`，旧路径仍是默认启动链路的唯一路径。
7. 原生（非回归）差异：旧 shim 路径下 `RegisterEvent.Helper` 直接写原版注册表不通知 `RegistryCallbackCompat`；
   委托路径落地时对新写入条目调用 `notifyAdd`（与 NeoForge `flushAll` 的 `registerOnce` 行为一致）。只影响开启属性后的行为。

## 5. 集成注意（主代理合并）

- 可能冲突文件：
  - `src/main/java/dev/puzzle/platform/forge/family/registry/RegistryService.java`（其他工作流若也扩展 family 包需人工合并）；
  - `forge-shim/src/net/minecraftforge/registries/{DeferredRegister,RegistryObject,RegisterEvent}.java` 与
    `forge-shim/src/net/minecraftforge/impl/ForgeRegisterEventDriver.java`（WS-E/WS-F 若碰同文件需复核）；
  - `conformance/tier-a/probe-registry/src/dev/puzzle/conformance/registry/ProbeRegistry.java`（只增不改原有输出行）；
  - `conformance/report.json` 已在提交前还原，不携带本工作流的探针运行记录（避免覆盖 WS-G/其他流的报告）。
- 新增文件：`forge-shim/src/net/minecraftforge/registries/ForgeRegistryBridge.java`、
  `tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java`、`docs/round6/d-registry.md`、
  `docs/adr/0006-forge-family-registry.md`。
- 合并后建议在 `tools/kernel_gate.sh` 追加：
  `"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java`。
- 运行 conformance 探针时注意端口冲突：`tools/conformance.py run` 默认端口 25831，多 worktree 并行时用 `--port` 指定不同端口；
  全新 game-dir 首次会触发去混淆耗时较长，建议复用已有 `conformance/build/game`。