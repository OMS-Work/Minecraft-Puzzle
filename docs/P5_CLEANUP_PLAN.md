# P5 旧 shim / 兼容旁路退役清单与门槛

> 依据：《Forge 块路线纠正与重构方案》§5 P5；[ADR-0001](adr/0001-kernel-invariants.md) I1–I6；[ADR-0002](adr/0002-mixin-engine.md)；[ADR-0004](adr/0004-forge-family-dispatch-and-access.md) §5 遗留清单。
> 本清单**只规划退役顺序与门槛**，不在本轮删除活跃旧代码、不翻默认开关。每个候选项标注：现状（对应 family 阶段 A–H）、处置分类、回滚开关、go/no-go 门槛。

## 1. family 阶段 A–H 覆盖对照（截至本轮）

| 阶段 | 内容 | 当前状态（ADR-0004 §5） | 旧路径是否并存 |
|---|---|---|---|
| A | 合成成员注入 / PatchRule 数据化 | 部分：5 条 PatchRule 已覆盖链接审计 8 项；旧 `compat.*` 单类未退役，`Entity#getCapability` 类接口注入未做 | 并存 |
| B | AT → ACCESS 阶段 | 已落地（opt-in）：`AccessChangeTable` / `AccessChangeTransformer` / 家族 AT 接线；未默认替换 `AccessWidener.parseAt` | 并存 |
| C | 双总线反射事件分发 | 已落地（库内）：`DualBus` / `EventBus` / `EventPriority` / `Event` / `Subscribe`；未替换 `forge-shim` 的 `EventBus` 与 `@Mod.EventBusSubscriber` 扫描 | 并存 |
| D | 注册表委托（`DeferredRegister`/`RegistryObject`/`RegisterEvent` → `RegistryService`） | **未做** | 旧 shim 注册路径承担现状 |
| E | capability / AttachmentService | **未做** | 旧 capability 桥接承担现状 |
| F | 网络 ChannelService / payload registrar | **未做** | 旧网络 shim 承担现状 |
| G | 资源包 / 配置装配 | **未做** | 旧资源/配置兼容承担现状 |
| H | 平台配置档（Forge/NeoForge profile） | 已落地（描述符 + opt-in 装配）；未驱动真实生命周期 | 并存 |

## 2. 退役候选项清单

分类口径：
- **可退役**：新路径已承接、门槛通过后即可删除；
- **保留一版本周期**：新路径未完全承接或 G4 差分未过，先并存，下一版本周期再评估；
- **回滚开关**：对应 `puzzle.*` 属性（见 [COMPAT_SWITCHES.md](COMPAT_SWITCHES.md)），用于在回归出问题时恢复旧旁路。

### 2.1 自研 Mixin 编排层（`dev.puzzle.mixin`）

| 项 | 涉及类 | 阶段 | 分类 | 回滚开关 | 退役门槛 |
|---|---|---|---|---|---|
| 自研引擎引导 / 配置隔离 / 帧重算 | `mixin/MixinEngine.java`、`mixin/PuzzleMixinService.java`、`mixin/MixinSettings.java`、`mixin/LocalSugarCompat.java`、`mixin/LocalTableSynthesis.java` | A/B | 保留一版本周期 | `puzzle.mixins.engine=self`（自研回退适配器）；`puzzle.mixins.apply=false`（总关） | G4 差分测试通过（上游 vs 自研逐类字节/行为对比）；Tier B 真实模组注入成功率不回退；上游 0.8.7 在 1.21.1 类版本上无大面积校验失败（ADR-0002 §5.3） |
| 引擎选择旁路 | `kernel/mixin/MixinEngines.java`、`kernel/mixin/SelfMixinEngine.java` | B | 保留一版本周期 | 同上 | 自研适配器迁出后，选择器只留上游 |
| 过滤/隔离调试旁路 | `puzzle.mixins.skip/only/strip/level/skipFabricApi/bypass/rewriteExtras` | A | 保留一版本周期 | 各属性本身 | 差分确认无需逐配置隔离后移除 |

### 2.2 遗留 graft 注入旁路（compat 接口/访问器/字段放宽）

| 项 | 涉及类 | 阶段 | 分类 | 回滚开关 | 退役门槛 |
|---|---|---|---|---|---|
| 接口 graft 注入 | `compat/MixinInterfaceInjection.java`、`compat/MixinInterfaceRegistry.java`、`kernel/transform/MixinInterfaceStage.java` | A | 保留一版本周期 | `puzzle.mixininterface.off`；`puzzle.mixininterface.nocopy` | 上游 Mixin 接口合并成为唯一路径；访问器/调用器由上游生成；Tier A 探针 + Tier B 回归通过 |
| 访问器 graft 补发 | `compat/MixinAccessorInjection.java`、`compat/MixinAccessorRegistry.java` | A | 保留一版本周期 | 引擎开关（2.1） | 同上 |
| final 字段放宽 | `kernel/transform/MutableFieldStage.java` | A | 保留一版本周期 | `puzzle.mutablefield.off` | final 放宽由内核规则/上游统一承接 |
| 默认方法兼容 | `kernel/transform/AbstractDefaultMethodCompat.java` | A | 保留一版本周期 | 无独立开关（随引擎） | 上游变换覆盖后移除 |

### 2.3 旧版兼容 stub 合成（plus 层）

| 项 | 涉及类 | 阶段 | 分类 | 回滚开关 | 退役门槛 |
|---|---|---|---|---|---|
| `class_*` 移除类 stub 合成 | `boot/GameClassLoader.java`（`stubRemovedClass`）、`compat/GeneratedClasses.java`、`plus-shim/`、`plus/PuzzlePlus.java` | A | 保留一版本周期 | `puzzle.plus=false`；`puzzle.plus.mixins`；`puzzle.plus.handlers` | 链接审计确认无真实模组引用 stub；plus 混合修复不再被任何 Tier B 样本需要 |
| Fabric loader 宽松/嵌套发现 | `shim/FabricLoaderShim.java`（nested/lenient） | F | 保留一版本周期 | `puzzle.fabricloader.nested=false`；`puzzle.fabricloader.lenient=false` | 严格依赖校验与正式嵌套发现语义补齐后关闭 |

### 2.4 旧 AW / 旧总线路径（被家族新路径替换前并存）

| 项 | 涉及类 | 阶段 | 分类 | 回滚开关 | 退役门槛 |
|---|---|---|---|---|---|
| 旧 AW 解析路径 | `aw/AccessWidener.java`（`parseAt`）、`aw/FabricMappingIndex.java` | B | 保留一版本周期 | 家族 AT opt-in 关闭即回旧路径 | 家族 AT transformer 默认承接；真实模组回归确认访问放宽语义等价 |
| 旧 Forge 事件总线 / 订阅扫描 | `forge-shim/.../eventbus/EventBus.java`、`forge-shim/.../ModLoadingContext.java`、`forge-shim/.../fml/event/lifecycle/ForgeLifecycleDriver.java`、`@Mod.EventBusSubscriber` 扫描路径 | C | 保留一版本周期 | 家族总线 opt-in 关闭即回旧路径 | 双总线分发替换旧路径；优先级/取消/返回值/异常隔离语义在 Tier A 探针断言通过 |

### 2.5 逐类 `compat.*` PatchRule（约 200 条，`CompatPatches.stages`）

| 分组 | 处置 | 门槛 |
|---|---|---|
| 已由 kernel-patch `PatchRules` 数据化的规则（keymapping-forge-api、bucketitem-get-fluid、entitytype-get-tags、commandsourcestack-get-unsided-level、guigraphics-drawstring-float 等） | 单类 PatchTransformer 包装可退役，规则保留在 `PatchRules` | 链接审计覆盖率不回退；G2 自测全绿 |
| 仍由单类 compat 承担、且 Tier B 样本命中的规则 | 保留一版本周期；按链接审计逐项补成 PatchRule 后再退役 | 对应规则被 PatchRule 覆盖 + 回归通过 |
| 仅服务于已判定外部不兼容模组（c2me/lithium/owo/REI 等，见 PROGRESS.md §混合实例最终状态）的规则 | 列入可退役候选；移除前先确认无其他样本依赖 | 链接审计无命中；Tier B 无回归 |
| 调试期 PatchTransformer（`puzzle.debug.commands` 门控的 BufferDebug/IdDispatchDebug 等） | 随调试开关退役 | 探针/归因需求关闭后移除 |

### 2.6 尚未落地、不得提前退役的路径

阶段 D（注册表委托，ADR-0006，opt-in `puzzle.platform.family.registry`）、E（capability/AttachmentService，ADR-0007）、F（网络 ChannelService，ADR-0008）、G（配置/资源包证据，ADR-0009）的**新契约已实现并自测通过**，但默认启动链路仍走旧 shim/桥接（在役代码，**不得**提前删除）：D 需经 opt-in 属性启用，E/F/G 仅覆盖各自契约面（能力挂载对象钩子、真实跨端网络、ResourceManager/配置全档位未接）。退役旧路径的前提是上述新路径切为默认并通过 §3 门槛与 Tier B 回归，而非旧代码"看起来冗余"。

## 3. Go / No-Go 通用门槛

退役任一候选项前，必须同时满足：

1. **G1 边界**：`python tools/check_boundaries.py` 零违规（I1/I2）。
2. **G2 内核自测**：`./tools/kernel_gate.sh` 四套件全绿（管线 / 补丁规则 / 映射 / 家族 profile）。
3. **G3 Tier A 探针**：对应探针（AT / 能力 / 生命周期 / 注册 / 资源 / 链接 / Mixin / 网络）构造与钩子断言通过。
4. **G4 Tier B 真实模组**：本轮矩阵样本（`docs/round6/tier-b-report.md`）在移除旁路后启动并进世界的比例不低于本轮基线；失败项归因到外部不兼容或已登记缺口。
5. **G5 链接审计**：`LinkageAuditor` 产出的缺失引用覆盖率不得较上一版本回退。
6. **可回滚**：每个退役批次保留对应回滚开关至少一个版本周期；开关移除本身要再过一次门槛。

**No-Go 信号**：任一真实模组在移除旁路后崩溃、注入失败、覆盖率下降，或 G2/G3/G4 任一不过 → 回滚该批次，旧旁路保留至下一周期。

## 4. 本轮（P5）边界

- 本轮**不删除**活跃旧代码、**不翻**兼容开关默认值；只产出本清单、开关台账（COMPAT_SWITCHES.md）、平台语义与版本跟随 ADR（0005）、贡献指南与 Tier B 回归报告。
- 旧 shim 退役顺序按 §2.1 → §2.2 → §2.3 → §2.4 → §2.5 推进；阶段 D/E/F/G 新路径落地后再纳入对应退役项。
- 任何退役结论以真实 mod 启动回归 + 链接审计为准（I6），不以"API 类都在"为通过依据。
