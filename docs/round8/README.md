# Round8：P5 清理第一批 —— 删除阶段 D 旧注册表直写回退路径

> 基线：`forge-compat-p4-round6` HEAD `1922352`（已含 round7：D 切默认 + E 对象创建钩子 + 默认参数 Tier B 18 样本无回归；PR #7）。
> 分支：`p5/round8-cleanup`（`E:\Minecraft-Puzzle` 主检出；不改旧 worktree、不触碰 `stash@{0}`）。
> 依据：[ADR-0006](../adr/0006-forge-family-registry.md) 的退役条件、[P5_CLEANUP_PLAN.md](../P5_CLEANUP_PLAN.md) §3 门槛、[round7 README](../round7/README.md)、[COMPAT_SWITCHES.md](../COMPAT_SWITCHES.md)。

## 1. 为什么现在可以删

round7 已把 `platform-forge-family` `RegistryService` 委托切为**默认启用**，`RegisterEvent.getForgeRegistry()` 已有最小真实视图，默认参数下 Tier B 18 样本 18/18 到 `Done (`（9 构造/注册成功、4 构造失败、5 客户端专属跳过，逐样本与 round6 一致、无回归），且 6 模组 + BoxLib 默认服务端烟测 `ERROR` 0。据此满足 ADR-0006/COMPAT_SWITCHES 对旧注册表回退路径的退役条件，本轮执行**第一批删除**：移除阶段 D 的旧 opt-in 开关与 NeoForge Pending / 直写原版注册表分支。

## 2. 删除内容

| 文件 | 删除 / 变更 |
|---|---|
| `forge-shim/.../registries/ForgeRegistryBridge.java` | 删除 `ENABLED_PROPERTY`、`enabled()` 与 `=false` 语义；类说明改为 family STAGED→land→freeze 为唯一路径；`service()/landRegistry()/freeze()/frozen()/stagedCount()/landedCount()/snapshotSize()/resetForTests()` 保留 |
| `forge-shim/.../registries/DeferredRegister.java` | 删除 NeoForge `DeferredRegister` 委托字段、`pending` 队列、`registerHolder()`、`onRegisterEvent()` 旧直写分支；`register(name, supplier)` 始终 `stage` 到 `RegistryService` 并绑定 NeoForge `DeferredHolder`（仍不入 Pending 队列）；`register(IEventBus)` 保留为空实现（源码兼容，不再挂 per-bus 监听） |
| `forge-shim/.../registries/RegistryObject.java` | 删除 supplier 回退字段/构造器；`get()/isPresent()` 始终经共享 `RegistryService`；`getHolder()` 保留绑定 holder |
| `forge-shim/.../registries/RegisterEvent.java` | 删除 `Helper.register` 与 `BridgeRegistry` 的旧直写原版注册表分支、`enabled()` 判空；`getForgeRegistry()` 始终返回 `BridgeRegistry`（经 family service 读写，冻结后写入由 service 抛 `IllegalStateException`） |
| `forge-shim/.../impl/ForgeRegisterEventDriver.java` | 删除 `delegation disabled` 分支与条件判断；`fire()/deliver()` 始终 STAGED 暂存→按注册表 `landRegistry()`→整轮 `freeze()`，启动日志改为 `registry delegation: staging through RegistryService (STAGED)` |
| `conformance/tier-a/probe-registry/.../ProbeRegistry.java` | 删除 `ForgeRegistryBridge.enabled()` 条件分支；始终重复注册同名物品验证 first-wins、打印 `family delegation=enabled`、验证冻结后注册被拒并打印 `postFreezeRejected=true`；`probe.json` 契约期望保持不变 |
| `tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java` | H 组由 5 条开关语义断言改为 2 条桥接服务断言（`service()` 非空、模式 STAGED）；自测 111→108 checks（净 -3 为被删的旧开关语义断言，其余 106 条契约不变） |
| `docs/COMPAT_SWITCHES.md` | 删除 `puzzle.platform.family.registry` 行；§3 标题与说明改为 registry 委托为唯一路径（无开关） |
| `docs/adr/0006-forge-family-registry.md` | 追加 round8 删除记录与保留的最小 `IForgeRegistry` 视图边界 |
| `docs/P5_CLEANUP_PLAN.md` | §1 阶段 D 状态与 §2.6 更新；新增 §5 记录本批已执行内容与门槛结果 |
| `docs/HANDOVER.md`、`docs/round7/README.md` | 顶部索引/后续进展指向本篇 |
| `conformance/report.json` | 重跑 `conformance.py run` 后刷新运行快照（`run.seconds=32.5`，8/8 PASS，探针输出随之更新） |

## 3. 验证结果（本机整合树实测）

环境同 round7（Windows + Git Bash；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`；`PUZZLE_META`/`PUZZLE_VERSION_JSON` 指向本机 1.21.1-NeoForge 21.1.268；`unset _JAVA_OPTIONS`）。

| 命令 | EXIT | 结果 / 关键证据 |
|---|---|---|
| `./build.sh` | 0 | 构建通过（`r8_build.log`；仅既有 unchecked/Unsafe 告警） |
| `./tools/kernel_gate.sh` | 0 | 边界 `kernel files=34 violations=0 advisories=13` PASS；pipeline 36/0、patch-rules 35/0、kernel-mapping 44/0、family 160/0、**registry 108/0**、attachment 62/0、network 20/0 → 合计 **465 checks / 0 failed**（round7 为 468；差值来自删除的 5 条旧开关断言换成 2 条桥接断言） |
| `python tools/conformance.py build` | 0 | `compiled=8 skipped=0`（`r8_conf_build.log`） |
| `python tools/conformance.py run --timeout 90 --port 26931` | 0 | `run: pass (ok)`；`Done (5.818s)!`（`conformance/run.log`） |
| `python tools/conformance.py verify` | 0 | **`pass=8 skip=0 fail=0 total=8`（8/8 PASS）**（`r8_conf_verify.log`）；`probe-registry` 通过 |
| 默认参数服务端烟测（6 模组 + BoxLib，`--port 26932`） | 124（timeout 预期） | `ERROR_COUNT=0`、`Done (1.572s)!`；日志含 `registry delegation: staging through RegistryService (STAGED)`、`family registry landed 1 entry for minecraft:item`、`registry frozen: staged=1 resolved=1 landed=1 snapshot=1 failures=0`；`CoordinatesDisplayForge` 既有构造期 NPE 同位置复现（`r8_smoke.log`） |

## 4. 本轮未删除（继续按 P5 门槛保留）

- **阶段 E 旧能力路径**：`compat/AttachmentInterfaceCompat`、`CapabilityExtensionCompat`、`ItemStackCapabilityCompat` 及 capability shim 旧表面仍承担 `getCapability` 类接口/对象方法兼容；round7 只落了对象创建钩子与 `CapabilityAttachBridge.resolve`，未 graft 原版根类 `getCapability(Capability, Direction)`，不满足退役门槛。
- **阶段 F 网络**：`forge-shim/.../network/SimpleChannel`、`NetworkRegistry` 等仍是默认网络路径；`ChannelService` 仅同 JVM loopback，无真实跨端/分侧派发，不得删。
- **阶段 G 配置/资源包**：`ForgeConfigSpec`/资源装配旧路径仍默认承担；`ChannelService`/资源包证据仅探针面，ResourceManager 重载与 CLIENT/SERVER 配置档未接。
- **阶段 B/C 旧路径**：旧 AW `AccessWidener.parseAt`（家族 AT 仍 opt-in `puzzle.platform.family.access`）、旧 `forge-shim` EventBus/订阅扫描仍默认在役；`SelfMixinEngine` / `MixinInterfaceInjection` / `MutableFieldStage` / `plus` / `FabricLoaderShim` 宽松模式等 §2.1–2.3 候选项未达到各自门槛。
- **`compat.*` PatchRules 包装**：5 条 PatchRule 仍委托 `compat/*Compat` 实现（`KeyMappingCompat`、`BucketItemFluidCompat`、`EntityTypeGetTagsCompat`、`CommandSourceStackCompat`、`GuiGraphicsDrawStringCompat`），非空壳，不能删；调试期 `puzzle.debug.commands` 门控阶段随调试需求保留。
- 未触碰 `stash@{0}`、历史 worktree、P5 其他门槛文档；未改 `puzzle.platform.family.access/at.file/profiles` 默认值。

## 5. 诚实限制 / 风险

1. **移除回滚开关早于计划建议的"保留一个版本周期"**：本轮按项目负责人要求（D 切默认 + Tier B 回归 + E 钩子完成后立即开始删除）执行；`-Dpuzzle.platform.family.registry=false` 已不再是运行时回退口子，后续若默认路径暴露新问题，只能 revert 本提交恢复旧实现，不能靠属性退回。依据是 round7 默认参数 Tier B 18 样本逐样本无回归 + 6 模组/BoxLib 默认烟测 0 ERROR；未做客户端回归。
2. **`BridgeRegistry` 仍是最小 `IForgeRegistry` 视图**：不含 Forge 注册表生命周期回调/快照/委托持有者/标签管理器；`getKeys()/getValues()/getEntries()` 仍以原版注册表迭代为准，未合并暂存条目（`containsKey/getValue` 已合并），沿用 ADR-0006 边界。
3. **`DeferredRegister.register(IEventBus)` 现为空实现**：仅保持调用兼容；真实模组若依赖 `DeferredRegister` 监听器在特定总线顺序中执行注册，依赖的是 driver 的统一批量落地时机（round7 已验证现有样本）。
4. **Tier B 未在删除后重跑完整 18 样本**：本批删除的是旧回退路径，默认路径行为不变（仅日志文案/内部去分支），按 round7 默认回归基线评估；如维护者要求，可在合并前追加一次默认参数 Tier B 复查。
5. `docs/round7/*.md` 中保留的 `=false` 回退验证记录是 round7 历史事实，不代表当前仍可使用该开关；以本文与 `COMPAT_SWITCHES.md` 为准。