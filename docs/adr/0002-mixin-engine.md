# ADR-0002：Mixin 引擎决策门（上游 Mixin + MixinExtras vs 自研编排层）

- 状态：已接受（2026-12-18，P3 决策门首轮）
- 适用范围：`src/main/java/dev/puzzle/kernel/mixin/**`（内核 Mixin SPI 隔离层）、`tools/mixin_gate/**`（决策门探针与评估脚本）；不改动 `dev.puzzle.mixin` 生产路径、`kernel.transform.MixinTransformer` 既有接线
- 依据：《Forge 块路线纠正与重构方案》§4.2 / §5 P3；`docs/KERNEL_REWRITE.md` §9.3、`docs/HANDOVER.md` §14
- 关联：[ADR-0001](0001-kernel-invariants.md) 六条不变量（I1 内核零平台/原版类型依赖）

## 1. 背景

仓库当前 Mixin 相关由两层组成：

- **自研编排层** `dev.puzzle.mixin`：`MixinEngine`（引导、配置注册、单配置失败隔离、环境/相位提升、局部变量表合成触发）、`PuzzleMixinService`（实现上游 `IMixinService` 等服务接口，把游戏/模组类字节交给上游 transformer）、`MixinSettings`、`LocalSugarCompat`、`LocalTableSynthesis`；另有 `dev.puzzle.compat` 的 `MixinAccessorRegistry/Injection`、`MixinInterfaceRegistry/Injection` 作为引擎关闭/配置被隔离时的遗留旁路。
- **vendored 上游库**：`libs/sponge-mixin-0.8.7.jar`（Manifest `Implementation-Version: 0.17.3+mixin.0.8.7`，Fabric staging jar，JDK 21 构建，`CompatibilityLevel` 覆盖到 JAVA_25）、`libs/mixinextras-fabric-0.4.1.jar`。

注解解析、注入点匹配、访问器/调用器生成、优先级排序等核心语义实际由上游 Mixin 提供；自研层的自有增量集中在配置隔离、局部变量补全、接口/访问器 graft 旁路与运行时选择器改写。

P3 决策门需要回答：默认引擎走上游还是继续自研；若坚持自研必须过四道门——**G1 上游测试套件、G2 特性探针集、G3 MixinExtras 兼容、G4 差分测试**。

## 2. 决策结论

**推荐默认引擎切换为上游 Mixin（vendored sponge-mixin 0.8.7 + MixinExtras 0.4.1）；自研编排层退出兼容性关键路径，仅保留为实验回退。**

依据（来自本轮探针实测，证据见 §5 与 `tools/mixin_gate/gate-report.json`）：

1. 上游 0.8.7 在本仓 JDK 21.0.9 / ASM 9.8 下可以初始化：27 个上游关键类、10 个 MixinExtras 类全部可加载；按生产方式显式选择 Puzzle bootstrap/service 后 `MixinEnvironment` 初始化成功，环境版本 `0.8.7`。
2. 自研层不持有上游缺失的注解能力：`@ModifyArg/@ModifyArgs/@ModifyVariable/@ModifyConstant/@Overwrite/@Shadow/@Accessor/@Invoker` 等语义全部来自上游；自研自有部分是旁路容错，继续把自研留在关键路径上等于长期维护一套重复的隔离/合成逻辑。
3. 四道门当前只部分通过（§4），其中 **G4 差分测试尚未建立**；在差分测试补齐前，生产接线维持现状（`MixinEngine.start` → `PuzzleMixinService` → 上游 transformer），本 ADR 落地的 SPI 层只做可编译、可测试的适配隔离，不强行替换现有生产调用点，避免行为回归。

> 若后续实测证明 0.8.7 无法兼容 1.21.1 / ASM 9.8（注入点大面积失效、类版本校验失败），下一步是**升级上游 Mixin 版本**，而不是扩展自研引擎；本轮探针未观察到这种不兼容（详见 §5）。

## 3. 接口隔离设计

新增包 `dev.puzzle.kernel.mixin`，内核流水线经此 SPI 选择引擎，不再直接感知 legacy `dev.puzzle.mixin` 类型。

### 3.1 `IMixinEngine`（最小 SPI）

| 方法 | 语义 |
|---|---|
| `name()` | 引擎标识：`upstream` / `self` |
| `version()` | 运行环境 Mixin 版本，取不到返回 `unknown` |
| `available()` | 引擎类可加载且存在活动 transformer；false 时流水线跳过 Mixin 处理 |
| `isEnabled()` | 总开关，对齐 `puzzle.mixins.apply`；disabled 不得变换任何类 |
| `transformClassBytes(name, bytes)` | 变换目标类字节；内部任何失败降级为原始字节，不向流水线抛 `Throwable` |
| `generateClass(name)` | 产出生成/重映射的 mixin 副本类字节；无则 `null`，流水线继续走其他类源 |

### 3.2 适配实现

- **`UpstreamMixinEngine`**：包装上游 `IMixinTransformer`（经 `Supplier` 延迟绑定，适配器自身不引导 Mixin 环境）。`available()` 探测 `MixinEnvironment` 类可加载且 transformer 非空；`transformClassBytes` 委托 `transformer.transformClassBytes(name, name, bytes)`；`generateClass` 委托 `transformer.generateClass(env, name)`；异常一律回退原始字节。
- **`SelfMixinEngine`**：自研编排层的实验回退适配器。**反射**访问 legacy `dev.puzzle.mixin.MixinEngine.currentTransformer()` 与 `dev.puzzle.mixin.MixinSettings.enabled()`，内核源码不保留对 legacy 包的编译期依赖（类名仅出现在字符串常量中，边界扫描会剥离）。反射不可达时 `available()=false`，变换失败回退原始字节。

### 3.3 `MixinEngines` 选择器与回退开关

- 系统属性 `puzzle.mixin.engine`：
  - 缺省 / 其他值 → `UpstreamMixinEngine`（默认上游）；
  - `self` / `legacy` / `experimental` / `puzzle` → `SelfMixinEngine`（自研/实验回退）。
- `bindTransformer(Supplier<IMixinTransformer>)`：未来 boot 接线可注入专用上游 transformer；更换绑定会清缓存并在下一次选择时重建适配器。
- `resetForTesting()`：测试清缓存用。
- **不替换现有生产路径**：当前 `kernel.transform.MixinTransformer` 仍走原 `MixinEngine` 接线；SPI 层先就位，差分测试通过后再由 boot 侧切换到 `MixinEngines.engine()`。

### 3.4 边界合规（I1）

`kernel.mixin` 源码只 import `org.spongepowered.asm.*`、`org.objectweb.asm.*` 与 `java.util.function`；未引用 `net.minecraft.*`、`net.minecraftforge.*`、`net.neoforged.*`、`net.fabricmc.*`、`dev.architectury.*`。legacy 包名仅以字符串常量出现，`tools/check_boundaries.py` 剥离注释/字符串后扫描：**violations=0，PASS（I1/I2）**；新包未产生新的 advisory（既有 advisory 均来自 `kernel.transform` / `kernel.patch` 旧接线）。

## 4. 四道门现状

| 门 | 内容 | 现状 | 证据 |
|---|---|---|---|
| **G1 上游测试套件** | 上游 Mixin 服务/环境在本仓 JVM 21 / ASM 9.8 下初始化 | **部分通过** | `gate-report.json` → `initProbe.puzzleServiceBootstrap`：按生产方式显式选择 Puzzle bootstrap/service，`MixinEnvironment` 初始化 ok，版本 `0.8.7`；`initProbe.bareBootstrap`：裸 JVM 未显式选择服务，在 Puzzle 服务容器 URI 未绑定处 NPE（`ContainerHandleURI.hashCode`，harness 未接线，非上游不兼容）。27 个上游类全部可加载 |
| **G2 特性探针集** | 注解/配置覆盖清单（自研 vs 上游） | **已建，首轮覆盖** | `tools/mixin_gate/feature_matrix.json`：18 项特性，逐项标注自研/上游状态（完整/部分/无）与代码位置；探针 `ProbeUpstreamInit.java` 自动核对上游与 MixinExtras 注解类是否存在 |
| **G3 MixinExtras 兼容** | MixinExtras 0.4.1 与 Mixin 0.8.7 协同 | **部分通过** | 10 个 MixinExtras 类全部可加载；jar 内含 `MixinVersionImpl_v0_8_7`（版本对应 0.8.7）。`extrasProbe`：bootstrap take-control 在 transformer 为 null 时 NPE（探针未创建/绑定 transformer）；生产顺序为 transformer 创建→绑定→`MixinExtrasBootstrap.init()`（HANDOVER §14，MATRIX.md 496–501）。**遗留**：sugar 跨类加载器 `LocalRefImpl` 接口不匹配问题未根治（MATRIX.md 501–515） |
| **G4 差分测试** | 上游 vs 自研逐类字节/行为对比（同一模组集两侧 transform 结果、隔离清单、注入成功率） | **未通过 / 未建** | 尚无差分测试 harness；`tools/kernel_selftest` 只覆盖内核管线阶段/优先级/归因，不含引擎对比 |

## 5. 上游可用性实测记录

环境：Windows，Temurin JDK 21.0.9（`D:\forge\runtime\jdk-21.0.9+10`），ASM 9.8（`libs/asm-9.8.jar`）。

### 5.1 类清单核对（javap / jar 条目）

- 上游 sponge-mixin 0.8.7：`MixinEnvironment`、`Mixins`、`MixinBootstrap`、`IMixinTransformer`、`IMixinTransformerFactory`、`transformer.ext.Extensions`；注入注解 `Inject/Redirect/ModifyArg/ModifyArgs/ModifyVariable/ModifyConstant/At/Slice/Coerce/Group/Surrogate`；成员注解 `Overwrite/Shadow/Final/Mutable/Unique/Pseudo`；生成注解 `gen.Accessor/gen.Invoker`；服务接口 `IMixinService/IMixinServiceBootstrap` —— **全部存在**。
- MixinExtras 0.4.1：`MixinExtrasBootstrap`、糖 `Local/Share/Cancellable`；注入 `wrapoperation.WrapOperation`、`ModifyExpressionValue/ModifyReceiver/ModifyReturnValue`、`v2.WrapWithCondition`、`wrapmethod.WrapMethod` —— **全部存在**。
- ASM：sponge-mixin 自带重打包 ASM（`org.spongepowered.asm.lib`）；仓内另提供 `org.objectweb.asm:9.8`。探针确认 `org.objectweb.asm.Opcodes` 可加载，`ASM9` 常量可读。

### 5.2 初始化结果（`gate-report.json`）

| 探针 | 状态 | 关键信息 |
|---|---|---|
| `initProbe.bareBootstrap` | error | `java.lang.NullPointerException: Cannot invoke "java.net.URI.hashCode()" because "this.uri" is null`，帧：`ContainerHandleURI.hashCode:116 → MixinPlatformManager.addContainer:136`。原因：探针未调用 `PuzzleMixinService.bind(loader, container, side)`，服务主容器 URI 为空；属 harness 接线缺口 |
| `initProbe.puzzleServiceBootstrap` | **ok** | `MixinEnvironment` 初始化成功，`environmentVersion=0.8.7`（显式设置 `mixin.bootstrapService` / `mixin.service` 为 Puzzle 实现后） |
| `extrasProbe` | error | `java.lang.NullPointerException: Cannot invoke "IMixinTransformer.getExtensions()" because "transformer" is null`，帧：`MixinInternals.getExtensions:74 → registerExtension:82 → MixinExtrasServiceImpl.lambda$takeControlFrom$0:71`。原因：探针无活动 transformer；非版本不兼容 |
| `kernelEngineSelection` | ok | 选择 `upstream`，版本 `0.8.7`，`available=false`（未绑定 transformer），`enabled=true` |
| 服务审计 | — | `IMixinService` 候选：`dev.puzzle.mixin.PuzzleMixinService` 可加载、`valid=true`；jar 注册的 LaunchWrapper/ModLauncher 服务因宿主类缺失无法实例化（`ServiceConfigurationError: Unable to get public no-arg constructor`） |

### 5.3 缺口与风险

1. **0.8.7 年代较早**：对 class file 65+ 新语言特性（records、sealed、模式匹配 switch、文本块等）的字节码支持需在 G4 差分测试中逐模组覆盖；当前探针只验证环境可启动，不覆盖变换正确性。
2. **MixinExtras 类加载器分裂**：sugar 生成的 `LocalRefImpl` 与父/子加载器接口不匹配，历史上迫使临时禁用 extras 初始化；jar 保留但运行时兼容未根治。
3. **refmap 运行时管线未走**：Puzzle 跑 Mojmap 命名，关闭运行时 refmap（`mixin.env.disableRefMap=true`），缺失/模板化 refmap 在配置读取时剥离，选择器由 `FabricMixinSupport` 静态改写替代；未使用上游完整 refmap 机制。
4. **服务适配面**：0.8.7 的 `IMixinService` 无 `getPlugin()` 钩子（KERNEL_REWRITE 记录）；插件由 `PluginHandle` 经 class provider 自行实例化，自研层不得依赖不存在的服务方法。

## 6. 特性矩阵（摘要）

完整 18 项见 `tools/mixin_gate/feature_matrix.json`（含代码位置证据）。状态：完整 / 部分 / 无。

| 特性 | 自研编排层 | 上游 0.8.7 | 说明 |
|---|---|---|---|
| `@Inject` 多注入点（HEAD/TAIL/RETURN/@At） | 部分 | 完整 | 匹配由上游完成；自研做配置准备/失败隔离/帧重算 |
| `@Inject` 局部变量捕获 | 部分 | 完整 | `LocalTableSynthesis` 重建 LVT；`LocalSugarCompat` 对原版目标去名称过滤；mod 目标 LVT 名称缺口未补 |
| `@Redirect` | 部分 | 完整 | 上游提供重定向；自研做冲突配置隔离降级 |
| `@ModifyArg` / `@ModifyArgs` | 无 | 完整 | 自研无自有参数改写 |
| `@ModifyVariable` | 无 | 完整 | 依赖上游注入器 |
| `@ModifyConstant` | 无 | 完整 | 依赖上游注入器 |
| `@Overwrite` | 无 | 完整 | 覆写语义由上游校验 |
| `@Shadow` + `@Final`/`@Mutable` | 部分 | 完整 | 上游解析；旁路在 graft 跳过 `@Shadow` 成员，`MutableFieldStage` 处理 final 放宽 |
| `@Accessor` / `@Invoker` | 部分 | 完整 | 引擎开时上游生成；遗留 eager 路径由 Registry 解析、Injection 补发转发；`MixinTransformer` 跳过 *Accessor/*Invoker 避免双写 |
| 接口 Mixin | 部分 | 完整 | 上游合并接口；遗留 graft 拷贝接口/字段/方法并回放构造器初始化 |
| 优先级排序 | 部分 | 完整 | 优先级语义上游排序；自研仅注册序排序，未按注解 priority 重排 |
| refmap | 部分 | 部分 | 运行时 refmap 关闭；静态选择器改写替代 |
| 多配置文件（注册/侧过滤/skip-only） | 完整 | 完整 | `LaunchPlan.mixinConfigs` 逐个注册，支持 skip/only/strip 过滤 |
| Extras `@WrapOperation` | 部分 | 完整 | 糖语义由 MixinExtras；自研负责 bootstrap 绑定与历史修复覆盖 |
| Extras `@ModifyExpressionValue` | 无 | 完整 | 依赖 MixinExtras |
| Extras `@Local` | 部分 | 完整 | 同 `@Inject` 局部捕获旁路 |
| Extras `@Share` | 无 | 完整 | 糖应用器由 MixinExtras 提供 |
| Extras 其余（`@WrapWithCondition`/`@ModifyReceiver`/`@ModifyReturnValue`/`@WrapMethod`/`@Cancellable`） | 无 | 完整 | 注解类在 0.4.1 jar 内均存在；自研无专门适配 |

## 7. 编译与门禁验证

- 编译（输出到私有目录 `build_verify_mixin/classes`，不写 `build/`）：

  ```
  D:\forge\runtime\jdk-21.0.9+10\bin\javac.exe -encoding UTF-8 -Xlint:all \
    -cp "build\classes;libs\*;libs\sponge-mixin-0.8.7.jar;libs\mixinextras-fabric-0.4.1.jar" \
    -d build_verify_mixin\classes \
    src\main\java\dev\puzzle\kernel\mixin\*.java
  ```

  结果：**EXIT=0**（仅 sponge-mixin 注解处理器的既有提示；探针编译以 `-proc:none` 关闭处理器）。
- 边界门禁：

  ```
  python tools/check_boundaries.py
  ```

  结果：**PASS（I1/I2）**，`kernel files=34 violations=0`；新 `kernel/mixin` 包无新增 advisory。
- 决策门探针：

  ```
  python tools/mixin_gate/run_gate.py
  ```

  编译并运行 `ProbeUpstreamInit.java`，合并 `feature_matrix.json` 产出 `tools/mixin_gate/gate-report.json`；退出码 0 表示探针跑完（上游阶段若为 error，确切异常以 JSON 证据为准）。

## 8. 遗留项与下一步

1. **G4 差分测试**：建上游 vs 自研逐类对比 harness（同一模组集两侧 transform 字节、隔离清单、注入成功率、崩溃归因），这是默认切上游前必须补齐的门。
2. **G3 收尾**：验证 MixinExtras 0.4.1 在真实模组集上的 sugar 运行时兼容；解决 `LocalRefImpl` 跨类加载器接口不匹配，或明确禁用 extras 的边界条件。
3. **G2 扩面**：把特性探针集接入 `check.sh` / CI，注解类缺失即门禁失败；补齐 `@ModifyArgs`、`@WrapMethod` 等仓内暂无用例的实测样例。
4. **版本升级预案**：若 1.21.1 模组在 0.8.7 上注入点大面积失败或 class file 65+ 特性校验出错，按 §2 结论升级上游 Mixin 版本（对齐 NeoForge/Fabric 现行分支），不回退到自研引擎扩张。
5. **生产切换顺序**：差分测试通过后，由 boot 侧把 `kernel.transform.MixinTransformer` 的 transformer 来源切到 `MixinEngines.engine()`；legacy `dev.puzzle.mixin` 与 compat graft 旁路按审计清单逐个迁出内核关键路径（沿用 ADR-0001 Strangler 节奏）。
