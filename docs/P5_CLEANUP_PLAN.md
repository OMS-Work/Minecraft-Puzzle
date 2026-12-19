# P5 旧 shim / 兼容旁路退役清单与门槛

> 依据：《Forge 块路线纠正与重构方案》§5 P5；[ADR-0001](adr/0001-kernel-invariants.md) I1–I6；[ADR-0002](adr/0002-mixin-engine.md)；[ADR-0004](adr/0004-forge-family-dispatch-and-access.md) §5 遗留清单。
> 本清单**只规划退役顺序与门槛**，不在本轮删除活跃旧代码、不翻默认开关。每个候选项标注：现状（对应 family 阶段 A–H）、处置分类、回滚开关、go/no-go 门槛。
> **更新（round8）**：第一批已执行——阶段 D 旧注册表直写回退路径与 `puzzle.platform.family.registry` 开关已删除（见 §5 与 [round8/README.md](round8/README.md)）；其余候选项仍按下表门槛保留。

## 1. family 阶段 A–H 覆盖对照（截至本轮）

| 阶段 | 内容 | 当前状态（ADR-0004 §5） | 旧路径是否并存 |
|---|---|---|---|
| A | 合成成员注入 / PatchRule 数据化 | 部分：5 条 PatchRule 已覆盖链接审计 8 项；旧 `compat.*` 单类未退役，`Entity#getCapability` 类接口注入未做 | 并存 |
| B | AT → ACCESS 阶段 | 已落地（opt-in）：`AccessChangeTable` / `AccessChangeTransformer` / 家族 AT 接线；未默认替换 `AccessWidener.parseAt` | 并存 |
| C | 双总线反射事件分发 | 已落地（库内）：`DualBus` / `EventBus` / `EventPriority` / `Event` / `Subscribe`；未替换 `forge-shim` 的 `EventBus` 与 `@Mod.EventBusSubscriber` 扫描 | 并存 |
| D | 注册表委托（`DeferredRegister`/`RegistryObject`/`RegisterEvent` → `RegistryService`） | **已落地并清退旧路径**（round7 默认启用；round8 删除 NeoForge Pending/直写回退与 `=false` 开关） | 委托路径唯一（最小 `IForgeRegistry` 视图边界见 ADR-0006） |
| E | capability / AttachmentService | **部分落地**（round6 AttachmentService/capability shim；round7 Entity/BlockEntity/ItemStack/Level 创建钩子） | 旧 capability 桥接仍保底（`getCapability` 类接口/序列化未接） |
| F | 网络 ChannelService / payload registrar | **部分落地**（round6 ChannelService + SimpleChannel loopback 往返；无真实跨端/分侧派发） | 旧网络 shim 仍默认在役 |
| G | 资源包 / 配置装配 | **部分落地**（round6 探针资源/配置证据 + Tier A CI；ResourceManager 重载与 CLIENT/SERVER 配置档未接） | 旧资源/配置兼容仍默认在役 |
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

阶段 D 的旧注册表直写/Pending 回退路径已在 round8 删除（见 §5）；**E/F/G 的旧 shim/桥接仍是在役代码，不得提前删除**。round8 缺口补齐已部分推进 E/F/G，但均未满足退役门槛：E（capability/AttachmentService，ADR-0007）已补对象创建钩子、原版根类 `getCapability(Capability, Direction)` graft、`AttachmentSerializer` 契约与 loopback 附件同步、对象摘除/invalidate 监听与事件总线泛型过滤，但无 NBT 存档持久化、跨端同步仅 loopback、能力事件阶段未完全对齐；F（网络 ChannelService，ADR-0008）已补跨进程 TCP 传输、分侧派发与版本握手，但**真实 MC 客户端/服务端 Netty 连接仍未桥接**，处理器线程/收件人路由仍为最小实现；G（配置/资源包证据，ADR-0009）已补 `ResourceManager` 数据包回读、`AddReloadListenerEvent` 与 COMMON/CLIENT/SERVER 配置档，但 SERVER→CLIENT 同步未实现、专用服务端无 `ReloadableResourceManager` 自动管线、`/reload` 未程序化触发。阶段 B/C 旧 AW/EventBus 与 §2.1–2.5 候选项同样按各自门槛保留。明细见 `docs/round8/README.md` 与各工作流文档。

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

## 5. Round8 第一批执行记录（2026-12-19）

- **已删除**：阶段 D 旧注册表回退路径——`puzzle.platform.family.registry` 开关及 `ForgeRegistryBridge.enabled()/ENABLED_PROPERTY`；`DeferredRegister` 的 NeoForge `delegate`/`pending`/`registerHolder()`/`onRegisterEvent()` 旧分支；`RegistryObject` 的 supplier 回退构造器；`RegisterEvent.Helper`/`BridgeRegistry` 的旧直写原版注册表分支；`ForgeRegisterEventDriver` 的 `delegation disabled` 分支与条件判断；`probe-registry` 的 `enabled()` 条件分支。`DeferredRegister.register(IEventBus)` 保留为空实现以维持源码兼容。
- **依据**：round7 默认参数 Tier B 18 样本 18/18 到 `Done (`、9/4/5 与 round6 逐样本一致无回归；默认 6 模组+BoxLib 服务端烟测 0 ERROR。本轮删除后复跑 `build` EXIT 0、`kernel_gate` 465 checks / 0 failed（registry 111→108，删 5 条旧开关断言换 2 条桥接服务断言）、conformance 8/8 PASS（`Done (5.818s)`）、默认烟测 0 ERROR（`Done (1.572s)`）。
- **门槛勾选**：G1 边界 0 violations；G2 门禁全绿；G3 Tier A 8/8 PASS；G4 删除后在合并树（P5 清理 + round8 缺口补齐）重跑默认参数 Tier B 18 样本：进世界 18/18、ok 10 / 客户端跳过 5 / 失败 3（clumps 因补齐 `PlayerXpEvent` 转 ok；jei/enchdesc/coordinatesdisplay 归因第三方依赖），无回归；G5 链接审计/边界未回退。`=false` 回退路径已删除，round8 开发期做过的对照结果仅作历史记录（`docs/round8/tier-b.md` §4），最终 `conformance/matrix-report.json` 仅保留 `tier_b_round8`。
- **偏差说明**：§3.6 原建议"回滚开关保留至少一个版本周期"；本批按项目负责人明确要求（"D 切默认 + Tier B 回归 + E 对象创建钩子"完成后"开始删"）提前移除 switch，旧实现仅能通过 revert 恢复，不能运行时回退。E/F/G 与 §2.1–2.5 其余候选项未动（round8 缺口补齐只补功能缺口，不删旧 shim）。
