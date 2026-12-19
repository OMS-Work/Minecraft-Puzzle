# ADR-0001：内核不变量与平台语义边界

- 状态：已接受（2026-12-18）
- 适用范围：`src/main/java/dev/puzzle/kernel/**`（及后续 `kernel-*` 模块）、`dev.puzzle.adapter.*` 适配器、`dev.puzzle.diag.*` 诊断
- 依据：《Forge 块路线纠正与重构方案》§2 / §3.5 / §6

## 背景

Puzzle 此前的结构是"Fabric 式内核 + 三套 API 薄壳"：`GameClassLoader.findClass` 直接硬编码
`CompatPatches → AccessWidener → Mixin → PostStage` 链，`dev.puzzle.compat` 里有 207 个类按类名
做字节码改写，Forge/NeoForge 适配只提供 API 类而不携带运行时规则。重构方向是
**内核原语（映射 + 字节码变换 + 类加载 + 生命周期/注册表）+ 平台适配器（API 壳 + 运行时规则双件套）**，
并且按 Strangler 方式逐层替换、每步可回归。

## 决策：六条不变量（架构宪法）

| # | 不变量 | 守卫方式（本仓库） |
|---|---|---|
| I1 | 内核模块不含任何平台/原版类型（`net.minecraft.*`、`net.minecraftforge.*`、`net.neoforged.*`、`net.fabricmc.*`、`dev.architectury.*`） | `python tools/check_boundaries.py`（接入 `check.sh`，CI 门禁；G1）；`kernel` 内对 `dev.puzzle.compat/boot/mixin/aw/adapter` 的引用仅作 advisory 报告，逐步清零 |
| I2 | 对原版类的任何修改只允许发生在 `TransformPipeline` 内；`defineClass` 只允许在 `dev.puzzle.boot.GameClassLoader` 调用 | 同一脚本扫描 `defineClass(` 调用点（G1） |
| I3 | 映射逻辑只存在于 `kernel-mapping`；适配器只声明命名空间与重映射规则 | 目前重映射仍在 `adapter/fabric/FabricRemapper`；门禁脚本已预留 kernel 根扫描，迁出后自动纳入 |
| I4 | 内核只发内核生命周期事件；平台事件总线由适配器自行实现，禁止一元总线硬映射 | 由 `PlatformAdapter` SPI 声明 `registryMode()` / `pipelineStages()`；事件契约测试待 P4 补齐 |
| I5 | 同一输入两次变换字节一致、可重放、可 dump | `tools/kernel_selftest/KernelPipelineSelfTest.java`（G2，36 项检查：阶段/优先级排序、冲突检测、归因、失败报告、dump、幂等、可选缓存、上下文传递） |
| I6 | 兼容性结论只认真实 mod 启动回归 + 链接审计，不认"API 类都在" | `dev.puzzle.diag.LinkageAuditor` 产出 `linkage-report.json`（G5）；Tier B 真实 mod 回归矩阵（G4） |

## 决策：变换阶段契约

```
RAW → REMAP → PATCH → ACCESS → MIXIN → DIST → FRAMES → POST → DEFINE
```

- `TransformStage` 枚举声明顺序即契约；`ClassTransformer` 以默认方法提供 `stage()` / `priority()` /
  `owner()` / `name()`，旧实现（仅 `appliesTo` + `transform`）无需改动，默认落入 `PATCH/0/kernel`。
- 兼容补丁经 `PatchTransformer` 接入，默认 stage=`PATCH`、priority=`0`、owner=`compat:<name>`。
  priority 0 是"注册顺序层"，因此 200+ 兼容补丁不互相报冲突；非 0 且同阶段同优先级跨 owner 视为冲突，
  以及同阶段重名视为冲突，均由 `TransformPipeline.conflicts()` 报告。
- `GameClassLoader` 现有两条管线按阶段归类后与旧顺序逐项一致：
  - `compat`：全部 `PATCH`（按注册顺序）；
  - `post`：`AccessWidenerTransformer=ACCESS` → `MixinTransformer=MIXIN` → `BlockPostStage` /
    `BlockEntityTypePostStage` / `DimensionDataStoragePostStage` / `MixinInterfaceStage` /
    `MutableFieldStage` / `AbstractDefaultMethodCompat` 均为 `POST`（按注册顺序）。
- 归因：`TransformPipeline` 为每次 apply 记录**发生字节变化**的步骤（stage/owner/name/前后长度/SHA-256）；
  `-Dpuzzle.debug.transform=true` 时连未变化步骤一并记录；`-Dpuzzle.dump.transform=<dir>` 将每步
  before/after 字节码落盘；`GameClassLoader.defineClass` 捕获 `VerifyError`/`ClassFormatError`/
  `IllegalAccessError`/`NoClassDefFoundError` 时打印两条管线的归因报告并落盘最终字节。
- 缓存：`-Dpuzzle.transform.cache=true` 打开，键 = `(类名, 逻辑侧, 平台, 管线快照哈希, 输入哈希)`，默认关闭以保证行为零变化。

## 决策：平台适配器 SPI

`dev.puzzle.kernel.spi.PlatformAdapter` 是内核可见的平台视图（不依赖任何平台类型）：

- `id()` / `displayName()`：`fabric` / `forge` / `neoforge` / `puzzle`；
- `registryMode()`：Forge / NeoForge = `STAGED`（DeferredRegister 暂存、事件批量落地、冻结），
  Fabric / Native = `EAGER`（入口点内即时注册）；
- `pipelineStages()`：平台期望的阶段顺序；
- `defaultTransformers()`：平台默认 transformer（只能使用内核/ASM 类型）。

四个适配器同时实现 `ModAdapter` 与 `PlatformAdapter`，`AdapterRegistry` 静态注册进
`dev.puzzle.kernel.spi.PlatformAdapters`；`Bootstrap` 在完成模组发现后把活跃平台集合（混合包用 `+`
连接）写入 `puzzle.platform`，供 `TransformContext` 与流水线缓存键使用。

## 平台语义差异（分开建模，不做硬映射）

| 语义 | 内核 | Forge / NeoForge | Fabric |
|---|---|---|---|
| 启动生命周期 | 状态机 + 内核阶段事件 | FML 阶段 → mod bus 生命周期事件 | 入口点按序调用（main / client / server） |
| 玩法/交互事件 | 不发 | game bus：优先级、可取消、有返回值 | Fabric API 回调：各回调独立语义 |
| 注册 | RegistryService 窗口 + 冻结 | RegisterEvent / DeferredRegister / RegistryObject | 入口点内即时注册（窗口内） |
| 能力/附件 | AttachmentService 抽象 | Capability + RegisterCapabilitiesEvent | Component / Attachment（Fabric API 若实现） |
| 网络 | ChannelService | SimpleChannel / payload registrar | Networking API |

## 模块映射（现状 → 目标，Strangler 进行中）

| 目标模块 | 当前落点 | 状态 |
|---|---|---|
| kernel-api / kernel-transform | `dev.puzzle.kernel`（`ClassTransformer`、`TransformPipeline`、`TransformStage`、`TransformContext`、`TransformSide`、`HierarchyResolver`、`TransformException`、`Diag`）+ `kernel.transform` | ✅ P1 已落地 |
| platform-spi | `dev.puzzle.kernel.spi`（`PlatformAdapter`、`PlatformAdapters`、`RegistryMode`） | ✅ P1 已落地（薄层） |
| kernel-diag | `dev.puzzle.diag`（`LinkageAuditor` / `LinkageReport` / `LinkageAuditMain`） | ✅ P2 已落地 |
| kernel-mapping | `adapter/fabric/FabricRemapper`（待迁出） | ⏳ P2 后续 |
| kernel-patch | `dev.puzzle.compat`（207 类，经 `CompatPatches.stages` 注册为 `PatchTransformer`） | ⏳ 按审计清单逐个数据化 |
| kernel-mixin | `dev.puzzle.mixin` + `kernel.transform.MixinTransformer`；上游 Mixin + MixinExtras 已 vendored（`libs/sponge-mixin-0.8.7.jar`、`libs/mixinextras-fabric-0.4.1.jar`） | ⏳ P3 决策门 |
| kernel-classloader | `dev.puzzle.boot.GameClassLoader` | ⏳ 行为不变，已接管线原语 |
| kernel-lifecycle / RegistryService | `dev.puzzle.compat` 的注册桥 + shim 的 DeferredRegister | ⏳ P4 |
| platform-forge-family / platform-forge / platform-neoforge / platform-fabric | `forge-shim/`、`neoforge-shim/`、`fabric-api-shim/` + `dev.puzzle.adapter.*` | ⏳ P4 |
| conformance | `tools/kernel_selftest`（G2）；Tier A/B 探针集待建（G3/G4） | ⏳ P0 部分 |

## 后果

- 任何新的字节码改写都必须实现 `ClassTransformer` 并声明 `stage/priority/owner`，否则无法进入管线。
- `check.sh` 会先跑 `tools/kernel_gate.sh`（I1/I2 边界 + G2 自测），违反即构建失败。
- 未完成项（映射迁出、RegistrService/双总线/能力、Tier A/B 探针、P3 Mixin 决策门、P4 Forge 适配器重建）
  按《重构方案》§5 的 P2–P5 继续推进，均不得回退上述不变量。