# Forge W3-2 客户端专属类专用服务端跳过/降级证据（分支 longtail/forge-w3-2）

> **最终收尾注记（2026-12-20，PR 分支 `longtail/forge`）**：本文为分支阶段证据，保留当时实测数据（如 8/8 conformance、961 checks、86 tools 等历史快照）；合并 `upstream/main` @ `266b771` 后最终门禁为 `./build.sh` EXIT 0、`kernel_gate` **1011 checks / 0 failed**（含上游 event-bridge 40、stub-tracker 10）、conformance **9/9 PASS**（含 `probe-eventbridge`）、`pdt audit` **0 problems**（92 tools / 1242 java / 218 compat）、Tier B round12 合并树复跑 `entered_world` 23/23 / success 17 / skipped 6 / failed 0；Forge delta 文件头已统一 Apache-2.0。最终缺口与样本名单见 `docs/FORGE_COMPAT.md` §7 与 `docs/HANDOVER.md` §24。

范围：上一轮样本复测中 `CoordinatesDisplay-forge-13.2.0.jar`（依赖 BoxLib，w2-4b 已补
`BOptionScreen` 等回退形状）在专用服务端从进入世界前进到失败于
`java.lang.NoClassDefFoundError: net/minecraft/client/gui/screens/Screen`，transform attribution
指向 `class=ConfigScreen pipeline=compat/post`。本轮落地最小机制：专用服务端遇到客户端专属类
（`net.minecraft.client.**` 缺失类型）时跳过/降级记录，而不是让 transform/加载以裸 linkage 错误崩溃。

## 现状与根因（before 日志）

- before 日志：`E:\Minecraft-Puzzle-wt\forge-w2-4\conformance\build\tier-b-run-forge-w24b\CoordinatesDisplay-forge-13.2.0\server.log`
- 样本 jar（只读）：`E:\Minecraft-Puzzle-wt\r9-tierb\conformance\build\tier-b-mods\CoordinatesDisplay-forge-13.2.0.jar`；
  BoxLib 依赖 `Boxlib-forge-14.4.2.jar`。
- 类继承链（解包 `E:\_puzzle-scratch\w3-2\cdx-unpack` / `boxlib-unpack`，javap 确认）：
  `ConfigScreen` → `dev.boxadactle.boxlib.gui.config.BOptionScreen` →
  `net.minecraft.client.gui.screens.Screen`。
- 异常链（before 日志 398–442 行）：
  - `[Puzzle] transform attribution … class=dev.boxadactle.coordinatesdisplay.screen.ConfigScreen
    pipeline=compat … failure=java.lang.NoClassDefFoundError: net/minecraft/client/gui/screens/Screen`
  - 同条 attribution 复现于 `pipeline=post`；`(no transformer modified this class)`。
  - `java.lang.NoClassDefFoundError: net/minecraft/client/gui/screens/Screen`，
    `Caused by: java.lang.ClassNotFoundException: net.minecraft.client.gui.screens.Screen`。
  - 栈：`ForgeLoaderSupport.instantiate` → `Class.forName` → `GameClassLoader.findClass` →
    `defineClass1` 链接超类链时解析到缺失的 `Screen`。
- 现状：专用服务端 JVM 没有客户端实例；BoxLib 回退形状（`BOptionScreen`）由 Puzzle 自身 jar
  提供，其父类 `Screen` 在该加载链上不可解析，mod 主类构造中途抛出裸 `NoClassDefFoundError`。

## 方案（最小、Forge 优先、不动客户端路径）

未大而全地造客户端类桩。机制分两层，全部只在 `TransformSide.DEDICATED_SERVER` 激活：

1. **内核分类器（纯 ASM，不触发递归类加载）**：`dev.puzzle.kernel.ClientOnlyClassGuard`
   - 解析超类/接口链与字段/方法描述符、throws 列表中的 `net/minecraft/client/**` 引用；
   - 祖先字节由调用方注入的 `bytesOf` 查询，存在性由 `present` 探针判定；
   - 只有“本侧不可解析”的客户端类型才记为缺失根；客户端侧探针全 true，不判定客户端专属。
2. **加载器降级挂点**：`GameClassLoader.findClass`
   - 变换前：分类为客户端专属的 mod 类，记录 `skip client-only class …` 并以带原因的
     `ClassNotFoundException` 跳过 compat/post 变换；
   - `defineClass` 链接失败时：若缺失类型是不可解析的 `net.minecraft.client.**` 客户端类型，
     记录 `degrade client-only class …` 并把裸 `NoClassDefFoundError` 转成带原因的
     `ClassNotFoundException`（保留原异常为 cause），不再把原始 linkage 错误抛过 bootstrap。
   - 排除项：`net.minecraft.**`、`dev.puzzle.**`、Forge/NeoForge/Fabric/Architectury 平台与 shim
     类不参与降级，避免误伤游戏类与 Puzzle 自身桥接类。
3. **Forge 入口跳过挂点**：`ForgeLoaderSupport.instantiate`（forge-shim，Forge-only）
   - 反射构造主类前，只读主类字节并跑同一分类器；判定为客户端专属时记录
     `forge mod <id> entrypoint <class> skipped on dedicated server: <reason>`，注册空容器后
     跳过构造，对应真实 Forge 在专用服务端不构造客户端专属 mod 的行为。

## 改动文件与共享内核挂点单列

### 共享内核（`src/main/**`，独立提交）

| 文件 | 性质 | 理由 |
|---|---|---|
| `src/main/java/dev/puzzle/kernel/ClientOnlyClassGuard.java` | 新增纯内核分类器 | 与加载器/平台无关的 ASM 分类逻辑，供 boot 加载器与 Forge 入口复用；不直接触碰类加载。 |

### 共享 boot 挂点（`src/main/**`，独立提交）

| 文件 | 性质 | 理由 |
|---|---|---|
| `src/main/java/dev/puzzle/boot/GameClassLoader.java` | 修改既有加载器 | 在专用服务端对 mod 类做变换前分类与 `defineClass` 链接失败降级；排除游戏/平台/Puzzle 自身类。这是把裸 linkage 错误转为记录式降级的安全网。 |

### Forge-only（`forge-shim/**`，独立提交）

| 文件 | 性质 | 理由 |
|---|---|---|
| `forge-shim/src/net/minecraftforge/impl/ForgeLoaderSupport.java` | 修改既有 Forge 入口 | 专用服务端反射构造前按分类器跳过客户端专属入口；复用 `ClientOnlyClassGuard`，未在内核新增 Forge 依赖。 |

### 工具与自测

| 文件 | 性质 |
|---|---|
| `tools/kernel_selftest/ClientOnlyClassGuardSelfTest.java` | 新增内核自测（11 项断言） |
| `tools/kernel_gate.sh` | 接入上述自测 |

### 刷新产物

- `conformance/report.json`：conformance run/verify 后由工具刷新。

### 自测断言覆盖（`ClientOnlyClassGuardSelfTest`，11 checks / 0 failed）

- 普通服务端类（extends Object、仅服务端描述符）不判客户端专属；
- 直接继承缺失 `Screen` 的类判客户端专属，根名正确；
- 仅方法描述符引用缺失 `Screen` 的类判客户端专属，根名正确；
- 经 mod 超类（`BOptionScreen`）链走到缺失 `Screen` 的类判客户端专属；
- 客户端侧（探针全 present）不把 `Screen` 子类判为客户端专属；
- `isClientOnlyType` 判定：`Screen` 是、服务端 `MinecraftServer` 不是、`Object` 不是；
- 损坏字节不被误判为客户端专属。

## 门禁输出（2026-12-20，worktree `forge-w3-2`）

- `./build.sh` → **EXIT 0**（`built build/puzzle.jar`，演示 mod 打包完成）。
- `./tools/kernel_gate.sh` → **EXIT 0**；总 checks **746**，**0 failed**。
  分项：kernel-pipeline 36、patch-rules 35、kernel-mapping 44、platform-forge-family 169、
  platform-forge-family-at-srg 34、platform-forge-family-registry 108、
  platform-forge-family-attachment 122、platform-forge-family-network 44、
  platform-forge-family-config 33、platform-forge-reload-listeners 4、
  platform-forge-fluid-item-handler 106、client-only-guard 11。
- `python tools/conformance.py build && python tools/conformance.py run --timeout 180 --port 27432 && python tools/conformance.py verify`
  → **8/8 PASS**（`verify: pass=8 skip=0 fail=0 total=8`）。
- `./pdt issues --fail-on P0` → **EXIT 0**（`P0=0 P1=0 P2=0`，No issues matched）。
- `./pdt audit` → **EXIT 0**（`problems: 0`，86 tools / 1148 java files / 220 compat classes）。

## CoordinatesDisplay before → after

### 场景 A：隔离运行目录，仅 CoordinatesDisplay jar（复现 w2-4b 崩溃条件）

| 阶段 | 状态 | 关键异常 / 日志 |
|---|---|---|
| before（w2-4b 基线） | failed，进入世界前抛出裸 linkage | `NoClassDefFoundError: net/minecraft/client/gui/screens/Screen`，attribution `ConfigScreen` compat/post，`Caused by: ClassNotFoundException: Screen` |
| after（w3-2，无 BoxLib） | failed，但记录式降级；`entered_world=true`，服务端仍启动到 `Done` | `[Puzzle] degrade client-only class dev.boxadactle.coordinatesdisplay.screen.ConfigScreen on dedicated server: net/minecraft/client/gui/screens/Screen is absent`；
  顶层 `NoClassDefFoundError: …/ConfigScreen`，`Caused by: ClassNotFoundException: ConfigScreen (client-only on dedicated server: Screen absent)`，原始 `Screen` NCDFE 保留在 cause 链。 |

- after 日志：`E:\_puzzle-scratch\w3-2\run\CoordinatesDisplay-forge-13.2.0-nobox\server.log`
- 结果 JSON：`E:\_puzzle-scratch\w3-2\run\_results_nobox.json`

### 场景 B：隔离运行目录，CoordinatesDisplay + BoxLib（真实依赖场景）

| 阶段 | 状态 | 关键异常 / 日志 |
|---|---|---|
| after（w3-2，含 BoxLib） | failed，`entered_world=true`；无客户端专属类降级触发 | `[Puzzle] mod coordinatesdisplay failed in …CoordinatesDisplayForge: InvocationTargetException`；`Caused by: NullPointerException: ClientUtils.getClient() is null`（`getConfigFolder` 读取 `gameDirectory`）。 |

- after 日志：`E:\_puzzle-scratch\w3-2\run\CoordinatesDisplay-forge-13.2.0\server.log`
- 结果 JSON：`E:\_puzzle-scratch\w3-2\run\_results.json`
- 说明：此场景下 `Screen` 可经游戏 jar 解析，未触发客户端专属判定；残留 NPE 属于
  `docs/FORGE_COMPAT.md` §7.6 已记录的 BoxLib `ClientUtils.getClient()` 服务端空实例问题，
  与本轮链路崩溃不是同一 blocker。

## 残余缺口 / 诚实限制

- 入口主类 `CoordinatesDisplayForge` 自身并不继承 `Screen`，仅在 lambda/方法描述符里引用
  客户端类型；专用服务端构造仍会先进入构造器，在 BoxLib 配置注册处失败（场景 B 的 NPE）。
  本轮未实现“按引用扫描把整条客户端入口链整体跳过”的更激进策略，避免误伤混合 mod。
- 降级只把裸 `NoClassDefFoundError` 转为带原因的 `ClassNotFoundException` 并记录原因；
  不合成客户端类桩，也不保证该 mod 在专用服务端可用。
- 场景 A 的原始 `Screen` NCDFE 仍保留在 cause 链中（用于归因）；顶层失败类型已变为记录式降级。
- BoxLib 客户端控件、配置界面、`ClientUtils.getClient()` 服务端返回真实实例等 §7.6 缺口未处理。
- 客户端路径（`TransformSide.CLIENT`）未改动；分类器在客户端侧不判定客户端专属。
- 本轮仅在 CoordinatesDisplay 样本上验证服务端跳过/降级；其它 Tier B 样本由 conformance 8/8
  与 kernel_gate 全量回归兜底，未逐一 boot。
