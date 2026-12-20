# LONGTAIL L3 — 形状桩生成器 / 声明式事件桥 / 缺口清理

> 里程碑：`docs/LONGTAIL_PLAN.md` §2.2（gen_shims 形状桩生成器）+ §2.3（语义层声明式 `EventBridgeRule`）+ probe 覆盖 / Top 50 缺口清理。
> 分支：`longtail/l3-gen`（基线 `26c91ab`）。本文所有数字均来自本工作树实跑，未做美化。
>
> **本非 Forge PR 的裁剪说明**：本次提交不含 `forge-shim/src-gen/` 生成桩，`puzzle-stubs.json` 中 `net/minecraftforge/` 前缀条目已剔除；§1.3 的 Forge 生成统计属于完整 L3 谱系记录，非本 PR 产物。保留 `neoforge-shim/src-gen/` 与 `fabric-api-shim/src-gen/` 生成物。

## 1. gen_shims 形状桩生成器（§2.2）

### 1.1 工具结构

- `tools/gen_shims.py` — Python 驱动：参数解析、包白名单、手写类/已存在类跳过、产物写入、桩清单资源、统计报告。
- `tools/GenShims.java` — 单文件 ASM 辅助（`libs/asm-9.8.jar` 的 `ClassReader`），读取官方签名 jar 的 classfile 签名并输出 JSON；自动解包 Fabric fat jar 内嵌的 `META-INF/jars/*.jar`。
- 产物目录（生成物，提交进 git）：
  - `forge-shim/src-gen/`、`neoforge-shim/src-gen/`、`fabric-api-shim/src-gen/`
  - 合并桩清单：`src/main/resources/META-INF/puzzle-stubs.json`（由 `build.sh` 拷入 `build/classes` 并打进 `build/puzzle.jar`）。
- 手写语义类留在各 shim 的 `src/`，与生成物分离：生成器遇到 `src/` 已有同名源文件、基线 `build/puzzle.jar`/`build/classes` 已提供该类时直接跳过，不覆盖。

### 1.2 命令行

```
python tools/gen_shims.py [--eco forge,neoforge,fabric] [--packages <前缀,>]
                          [--only-missing] [--dry-run] [--report] [--json]
```

- `--eco`：选择生态；`--packages`：覆盖默认包白名单前缀；`--only-missing`：基线已提供即跳过（默认行为）；`--dry-run`：只出报告不写源码；`--report`：写 `build/reports/gen-shims-report.json`。

默认第一批包白名单（非渲染 API 缺口）：

| 生态 | 前缀 |
|------|------|
| Forge | `net/minecraftforge/common/`、`event/`、`registries/`、`utility/`、`forgespi/` |
| NeoForge | `net/neoforged/neoforge/common/`、`event/`、`registries/` |
| Fabric | `net/fabricmc/fabric/api/event/`、`resource/`、`object/`、`entity/`、`command/`、`util/`、`client/event/lifecycle/` |

### 1.3 生成统计（本工作树实跑，`--report`）

| 生态 | 生成类 | 生成方法 | 手写跳过 | 已提供跳过 | 整类跳过 |
|------|-------:|---------:|---------:|-----------:|---------:|
| Forge | 103 | 1165 | 39 | 0 | 494 |
| NeoForge | 82 | 480 | 217 | 0 | 423 |
| Fabric | 61 | 303 | 13 | 0 | 88 |
| 合计 | 246 个源文件 + 清单 | 1948 方法条目 | 269 | 0 | — |

- 清单登记桩条目：**2194**（类条目 + 方法条目）。
- 幂等性：连续两轮生成，247 个文件（246 源码 + 清单）SHA256 逐字节一致（`build/hash-run1.txt` / `build/hash-run2.txt`，位于 gitignored `build/`）。

### 1.4 跳过与安全约束（诚实记录）

- 嵌套类（名含 `$`）、`package-info`/`module-info`、注解类型、Record 子类、契约型父类/接口（super 非 `Object` 且非 JDK 内置，或实现了未解析接口）整体延后跳过。
- 构造器 / `<clinit>` / native / synthetic / bridge / lambda 方法跳过；接口内 private/protected 方法跳过；不可见（private/protected）类型跳过其成员。
- 描述符无法解析到基线类型的成员跳过；`long` 常量补 `L` 后缀；内部类描述符 `$` 在源码里改写为 `.`；`float` 默认 `0.0f`。
- 生成物头部带 `AUTO-GENERATED` 标记与 Apache-2.0/WIP 头注释；类与方法标注 `@PuzzleStub`，方法体先调 `StubTracker.hit(...)` 再返回类型默认值。

### 1.5 构建接入

`build.sh` 的 shim 源码收集 `find` 行已加入三处 `*-shim/src-gen/`，生成物随 shim 一起编译进 `build/puzzle.jar`；`src` 先于 shim 编译，公共注解/打点类位于 `src/main/java/dev/puzzle/stub/`，生成物可直接引用。

## 2. @PuzzleStub 打点与 pdt P2 规则

### 2.1 运行时打点

- `src/main/java/dev/puzzle/stub/PuzzleStub.java`：RUNTIME 保留注解，属性 `source` / `owner` / `member` / `desc` / `note`。
- `src/main/java/dev/puzzle/stub/StubTracker.java`：
  - stub 方法体首次被调时打点：`[Puzzle] stub hit: mod=<mod|unknown> stub=<owner#member><desc> calls=N`；
  - 按 `owner#member#desc` 计数，去重限流（同一桩不刷屏），支持开关 `puzzle.stub.off` / `puzzle.stub.trace` / `puzzle.stub.every`；
  - 启动时读 `META-INF/puzzle-stubs.json` 登记已知桩；查询 API：`setCurrentMod` / `clearCurrentMod` / `reset` / `snapshot` / `registered` / `count`。
- 自测：`tools/kernel_selftest/StubTrackerSelfTest.java`（10 checks：计数、分键、快照、清单注册非空、注解运行时保留、mod 绑定、reset），已接入 `tools/kernel_gate.sh`。

### 2.2 pdt-go P2 规则

- `tools/pdt-go/issues.go`：新增 `reStubHit = [Puzzle]\s+stub\s+hit:\s+mod=(\S+)\s+stub=(\S+)`；`interestingKeywords` 加入 `"stub hit"`；`analyzeLines` 新增 P2 类 `StubHit`（`mod=unknown` 时 mod 置空，五参签名进 detail）。
- `tools/pdt-go/pdt_test.go`：`TestAnalyzeLinesBroadRules` 补两条 stub 样本，期望 `StubHit=2`。
- 门禁：`go vet ./...` clean；`go test ./...` ok（`puzzle/pdt`）；`./pdt audit` **0 problems**（tools checked 90、java files 1105、compat classes 214）。
- 说明：pdt-go 目录为既有 CRLF 行尾，`gofmt -l` 会列出全部文件（基线既有现象）；本次未做整目录 LF 转换，避免无关大 diff。有效门禁为 `go vet` / `go test` / `pdt audit`。

## 3. 语义层声明式化（§2.3）

### 3.1 新包 `dev.puzzle.kernel.patch.eventbridge`

| 文件 | 职责 |
|------|------|
| `EventBridgeRule.java` | 规则模型：`id` / `version` / `mcVersion` / `description`、`targetOwners`（多目标）、`targetMethod` / `targetDesc`、`bridgeOwner` / `bridgeMethod` / `bridgeDesc`、`args`、`cancelable`、`cancel`；工厂 `post(...)`（非取消 HEAD 投递）与 `cancelable(...)`（桥返回 `Z`，取消→固定返回）；`coordinate()` = `id@version`。 |
| `ArgMapping.java` | 参数映射：`Source` 枚举 `THIS/ARG/FIELD/CONST`；工厂 `thisRef()` / `arg(i)` / `field(name,desc)` / `constant(value)`。 |
| `CancelAction.java` | 取消动作：`Kind` 枚举 `RETURN_VOID/RETURN_FALSE/RETURN_NULL/RETURN_STATIC_FIELD`；工厂 `returnVoid` / `returnFalse` / `returnNull` / `returnStaticField(owner,name,desc)`（desc 必须是 `L...;` 描述符）。 |
| `EventBridgeEngine.java` | 字节码引擎：`appliesTo` 匹配任一目标 owner；`transform` 在目标方法 HEAD 注入静态桥调用；`ClassWriter(0)` + 显式 `F_SAME` 帧（沿用已验证 interact/right-click 包络，不分配新局部，不用 `COMPUTE_FRAMES`）；取消分支 `IFEQ` → 取消返回；`alreadyBridged` 防重复注入（幂等）；读取 classfile 时保留既有 stackmap frame（`accept(node, 0)`，不用 `SKIP_FRAMES`）。 |
| `EventBridgeRules.java` | 注册表：单例 `PatchRuleSet`（`puzzle-event-bridge` v1.0.0）；`rules()` / `transformers()`；5 条规则经 `PatchTransformer` + `PatchRule.of(...)` 包进既有 PatchRuleSet 体系（owner=`patch:<id>@<version>`）。 |

### 3.2 已迁移规则（5 条，从 4 个手写 compat 类重构）

| 规则 id | 类型 | 注入点（vanilla） | 桥目标 | 参数映射 | 取消动作 |
|--------|------|-------------------|--------|----------|----------|
| `forge-xp-pickup` | post / void | `net.minecraft.world.entity.ExperienceOrb#playerTouch(LPlayer;)V` | `ForgeEvents#playerPickupXp(LExperienceOrb;LPlayer;)V` | THIS, ARG0 | — |
| `forge-right-click-empty` | post / void | `net.minecraft.client.Minecraft#startUseItem()V` | `ForgeClientEvents#rightClickEmpty(LMinecraft;)V` | THIS | — |
| `forge-left-click-block` | cancelable | `net.minecraft.server.level.ServerPlayerGameMode#handleBlockBreakAction(LBlockPos;LServerboundPlayerActionPacket$Action;LDirection;II)V` | `ForgeEvents#leftClickBlock(LServerPlayerGameMode;LServerPlayer;LBlockPos;LDirection;LAction;)Z` | THIS, FIELD(`player`,`LServerPlayer;`), ARG0(BlockPos), ARG2(Direction), ARG1(Action) | `RETURN_VOID` |
| `forge-entity-interact` | cancelable | `net.minecraft.world.entity.player.Player#interactOn(LEntity;LInteractionHand;)LInteractionResult;` | `ForgeEvents#entityInteract(LPlayer;LEntity;LInteractionHand;)Z` | THIS, ARG0, ARG1 | `RETURN_STATIC_FIELD` `InteractionResult.FAIL` |
| `forge-entity-interact-specific` | cancelable | owners `net.minecraft.world.entity.Entity` + `net.minecraft.world.entity.decoration.ArmorStand`；`interactAt(LPlayer;LVec3;LInteractionHand;)LInteractionResult;` | `ForgeEvents#entityInteractSpecific(LEntity;LPlayer;LVec3;LInteractionHand;)Z` | THIS, ARG0, ARG1, ARG2 | `RETURN_STATIC_FIELD` `InteractionResult.FAIL` |

### 3.3 迁移对照（删除的手写样板）

| 删除的 compat 类 | 由哪条规则替代 |
|------------------|----------------|
| `ForgeXpEventCompat.java` | `forge-xp-pickup` |
| `ForgePlayRightClickEmptyCompat.java` | `forge-right-click-empty` |
| `ForgePlayLeftClickCompat.java` | `forge-left-click-block` |
| `ForgePlayInteractCompat.java` | `forge-entity-interact` + `forge-entity-interact-specific` |

- `CompatPatches.stages` 移除上述 4 个注册行，新增 `stages.addAll(EventBridgeRules.transformers())`（紧邻既有 `PatchRules.transformers()`）。
- `ForgePlayBlockPlaceCompat.java`：javadoc 链接引用改为 EventBridgeEngine 文本（行为未迁，保留为手写 compat）。
- 既有 5 条 PatchRules 成员注入规则（`keymapping-forge-api`、`bucketitem-get-fluid`、`entitytype-get-tags`、`commandsourcestack-get-unsided-level`、`guigraphics-drawstring-float`）与 `PatchRulesSelfTest` 断言未破坏。

### 3.4 自测

- `tools/kernel_selftest/EventBridgeRuleSelfTest.java`（40 checks）：规则元数据/归因、5 规则、命中/不命中、合成类上桥调用注入、取消分支/取消返回类型（void / FAIL `GETSTATIC`+`ARETURN`）、参数映射槽位/字段断言、幂等字节一致、ASM `CheckClassAdapter` 校验、类加载校验、多 owner 覆盖、非目标类透传。
- 覆盖边界：规则命中/不命中、HEAD 取消注入字节码正确性（ASM 校验 + 类加载校验）、RETURN 替换回写、参数映射、优先级/不可取消语义边界。

## 4. Conformance probe 覆盖

### 4.1 探针清单（Tier A，9/9 PASS）

| 探针 | 状态 | 断言 |
|------|------|------|
| `probe-linkage` | PASS | 既有（未回归） |
| `probe-at` | PASS | 既有（未回归） |
| `probe-mixin` | PASS | 既有（未回归） |
| `probe-lifecycle` | PASS | 既有（未回归） |
| `probe-registry` | PASS | 既有（未回归） |
| `probe-capability` | PASS | 既有（未回归） |
| `probe-network` | PASS | 既有（未回归） |
| `probe-resource` | PASS | 既有（未回归） |
| `probe-eventbridge` | PASS（新增） | 编译期：5 个事件类型（`PlayerXpEvent.PickupXp`、`PlayerInteractEvent.RightClickEmpty/LeftClickBlock/EntityInteract/EntityInteractSpecific`）形状对打包 shim 可解析；运行期：在 Forge 事件总线为每个事件注册监听器并打印注册/命中标记。 |

- 新探针目录：`conformance/tier-a/probe-eventbridge/`（`probe.json`、`resources/META-INF/mods.toml`、`src/.../ProbeEventBridge.java`）。
- 登记：`conformance/tier-a/manifest.json` probes 数组；`tools/conformance.py` `PROBE_IDS`（第 9 个）。
- 运行期说明：探针构造与监听器注册在服务端启动时断言；真实桥接触发需要对应交互动作，健康启动运行日志已见注册标记。

## 5. Top 50 缺口对比（L0 账本 → L3）

### 5.1 数据来源

- 基线（before）：L0 工作树 `E:\Minecraft-Puzzle-wt\l0-ledger`，`build/reports/api-ledger.{json,md}`（commit `36b0658`，117 样本 / 6245 缺口符号）。
- 本次复制进本工作树：`tools/api_ledger.py`、`conformance/tier-b/manifest-longtail.json`（**来自 L0，整合阶段由上游处理**）。
- 本次刷新（after）：`python tools/api_ledger.py --refresh --no-pdt --top 50`，基线 `build/puzzle.jar` + `build/classes` + shim sources + mojmap jar + libs。
  - 本次刷新关闭 pdt 吸收（`--no-pdt`）；L0 报告含 pdt 来源，两侧在 pdt 补入的类上不是严格同口径（见 §7 限制）。

### 5.2 总量对比

| 指标 | L0 before | L3 after | 变化 |
|------|----------:|---------:|-----:|
| 缺口符号总数 | 6245 | 4511 | −1734 |
| 缺失（缺失） | 5280 | 3441 | −1839 |
| 已有手写 shim | 397 | 397 | 0 |
| 形状桩（owner 已提供、成员未解析） | 568 | 673 | +105 |

### 5.3 Top 50 对比

- 提供后从账本消失（cleared/absent）：**2**
- 仍在账本但非「缺失」（形状桩 / 手写）：**8**
- 仍为「缺失」：**40**

**已清空（absent）**

| 命中分 | 分类 | 符号 |
|-------:|------|------|
| 759 | ①纯形状 | `net/fabricmc/fabric/api/util/TriState#` |
| 315 | ④渲染 | `net/fabricmc/fabric/api/client/event/lifecycle/v1/ClientTickEvents#` |

**仍缺失 40 项的原因归类**

| 归类 | 数量 | 说明 |
|------|-----:|------|
| render-client（Fabric 渲染/客户端面） | 19 | 渲染层级，归属 L2 客户端渲染工作，本次不生成 |
| third-party-prereq（`dev/architectury/...`） | 12 | 第三方前置库，不在三生态前缀（forge/neoforge/fabricmc）内，非 shim 目标 |
| behavior-bridge（网络/载荷行为桥） | 4 | `CustomPayloadEvent`/`ChannelBuilder`/`ClientPlayConnectionEvents` 等，归属 L1 网络行为桥 |
| fabric-internal（`/impl/` 内部实现包） | 3 | 非公开 API，不纳入公开形状桩 |
| source-jar-missing（`forgespi`） | 2 | `IModInfo` 未打包进可用的 Forge 52.1.21 universal jar，缺源 jar，无法读签名 |

完整逐项清单：`build/reports/ledger-compare.txt`（gitignored，本次实跑输出）。

## 6. 验证记录（实跑命令与结果）

| 门禁 | 命令 | 结果 |
|------|------|------|
| 全量编译 | `./build.sh` | **EXIT 0**，`built build/puzzle.jar` |
| 内核门禁 | `./tools/kernel_gate.sh` | **0 failed**；总 checks **596**（pipeline 36 / patch-rules 35 / event-bridge 40 / stub-tracker 10 / mapping 44 / forge-family 169 / registry 108 / attachment 100 / network 32 / config 22） |
| Conformance build | `python tools/conformance.py build` | compiled=9 skipped=0 |
| Conformance run | `python tools/conformance.py run --timeout 180 --port 27142` | pass (ok) |
| Conformance verify | `python tools/conformance.py verify` | **pass=9 skip=0 fail=0 total=9** |
| pdt audit | `./pdt audit` | **problems: 0**（tools 90 / java 1105 / compat 214） |
| Go 测试 | `go vet ./...`；`go test ./...` | vet clean；`ok puzzle/pdt` |
| 生成器幂等 | `python tools/gen_shims.py --report` 两轮 | 247 文件 SHA256 逐字节一致 |
| 边界门禁 | `python tools/check_boundaries.py` | **PASS (I1/I2)**，violations=0（advisories 13 为基线既有） |

## 7. 诚实限制与未完成项

1. **形状桩 ≠ 行为实现**：生成物类/方法仅提供可解析形状，方法体打点后返回类型默认值；事件/回调/注册/注册表写入等语义行为尚未接线，需后续语义桥 + conformance probe。
2. **契约型类型延后**：接口（含含方法的功能接口）、抽象契约类、Record 子类、嵌套类、跨未解析父类/接口的类型本次整体跳过；`forgespi` 因源 jar 未提供而无法读取。
3. **Top 50 仍缺 40 项**：19 渲染面归 L2、12 architectury 第三方前置、4 网络行为桥归 L1、3 Fabric 内部实现、2 缺源 jar；本次不生成、不虚报清空。
4. **账本口径**：本次刷新关闭 pdt 吸收；与 L0 报告在 pdt 补入类上存在口径差。`tools/api_ledger.py`、`conformance/tier-b/manifest-longtail.json` 来自 L0 工作树，最终整合时由上游归并。
5. **运行期探针**：`probe-eventbridge` 断言构造与监听器注册；端到端桥接命中需要真实玩家交互，健康启动运行已见注册标记，未在本环境模拟具体交互事件。
6. **未改动范围**：未修改主 checkout `E:\Minecraft-Puzzle`、其它 worktree、任何 mod jar；避开 L1/L2 并行改动（payload/network compat、shim network 包、ForgeScreen/ForgeChat/tooltip mixin、`tools/reference_check.py`、`reference/`）。
7. `build.sh` / `kernel_gate.sh` / `portable.sh` 改动均为局部追加（shim find 行三处 `src-gen`、两个自测调用行、路径列表逐条目 `cygpath`），未做结构性重构。
