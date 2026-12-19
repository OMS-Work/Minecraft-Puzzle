# Round8：P5 清理第一批 + P4 阶段 E/F/G 遗留缺口 + Tier B 缺口与工具链 + FORGE_COMPAT §7 事件/形状桩 + P3 自研注入器

> 基线：`1922352`（round7 整合 `p4/round7-tierb`，`forge-compat-p4-round6` 上一 HEAD）。
> 本轮由两批工作合成：**P5 清理第一批**（`p5/round8-cleanup`，提交 `e33d2e2`，删除阶段 D 旧注册表回退路径）与 **缺口补齐六工作流**（从 `1922352` 各开独立 worktree/分支并行推进，整合于 `p4/round8-integration` `b299933`），最终合并为 PR #7 当前 head。
> 各工作流细节见：`e-capability.md`、`f-network.md`、`g-config.md`、`forge-events.md`、`tier-b.md`、`p5-p3.md`；上一轮见 [round7/README.md](../round7/README.md)，P5 门槛见 [P5_CLEANUP_PLAN.md](../P5_CLEANUP_PLAN.md) §5。

---

## 第一部分：P5 清理第一批 —— 删除阶段 D 旧注册表直写回退路径（`e33d2e2`）

### 1. 为什么现在可以删

round7 已把 `platform-forge-family` `RegistryService` 委托切为**默认启用**，`RegisterEvent.getForgeRegistry()` 已有最小真实视图，默认参数下 Tier B 18 样本 18/18 到 `Done (`（9 构造/注册成功、4 构造失败、5 客户端专属跳过，逐样本与 round6 一致、无回归），且 6 模组 + BoxLib 默认服务端烟测 `ERROR` 0。据此满足 ADR-0006 / COMPAT_SWITCHES 对旧注册表回退路径的退役条件，执行**第一批删除**：移除阶段 D 的旧 opt-in 开关与 NeoForge Pending / 直写原版注册表分支。

### 2. 删除内容

| 文件 | 删除 / 变更 |
|---|---|
| `forge-shim/.../registries/ForgeRegistryBridge.java` | 删除 `ENABLED_PROPERTY`、`enabled()` 与 `=false` 语义；类说明改为 family STAGED→land→freeze 为唯一路径；`service()/landRegistry()/freeze()/frozen()/stagedCount()/landedCount()/snapshotSize()/resetForTests()` 保留 |
| `forge-shim/.../registries/DeferredRegister.java` | 删除 NeoForge `DeferredRegister` 委托字段、`pending` 队列、`registerHolder()`、`onRegisterEvent()` 旧直写分支；`register(name, supplier)` 始终 `stage` 到 `RegistryService` 并绑定 NeoForge `DeferredHolder`（仍不入 Pending 队列）；`register(IEventBus)` 保留为空实现（源码兼容，不再挂 per-bus 监听） |
| `forge-shim/.../registries/RegistryObject.java` | 删除 supplier 回退字段/构造器；`get()/isPresent()` 始终经共享 `RegistryService`；`getHolder()` 保留绑定 holder |
| `forge-shim/.../registries/RegisterEvent.java` | 删除 `Helper.register` 与 `BridgeRegistry` 的旧直写原版注册表分支、`enabled()` 判空；`getForgeRegistry()` 始终返回 `BridgeRegistry`（经 family service 读写，冻结后写入由 service 抛 `IllegalStateException`） |
| `forge-shim/.../impl/ForgeRegisterEventDriver.java` | 删除 `delegation disabled` 分支与条件判断；`fire()/deliver()` 始终 STAGED 暂存→按注册表 `landRegistry()`→整轮 `freeze()` |
| `conformance/tier-a/probe-registry/.../ProbeRegistry.java` | 删除 `ForgeRegistryBridge.enabled()` 条件分支；始终验证 first-wins、打印 `family delegation=enabled`、验证冻结后注册被拒 `postFreezeRejected=true`；`probe.json` 契约期望不变 |
| `tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java` | H 组由 5 条开关语义断言改为 2 条桥接服务断言；自测 111→**108** checks |
| `docs/*` | `COMPAT_SWITCHES.md` 删除 `puzzle.platform.family.registry` 行；`adr/0006` 追加 §7；`P5_CLEANUP_PLAN.md` 增 §5；`HANDOVER.md`、`round7/README.md` 指向本篇 |

### 3. 本轮未删除（继续按 P5 门槛保留）

- 阶段 E/F/G 旧 shim/桥接（round8 缺口补齐后仍未满足退役门槛，见第二部分与 `P5_CLEANUP_PLAN.md` §2.6）；
- 阶段 B/C 旧 AW/EventBus；`SelfMixinEngine` / `MixinInterfaceInjection` / `MutableFieldStage` / `plus` / `FabricLoaderShim` 宽松模式等 §2.1–2.3 候选项；
- `compat.*` PatchRules 包装中 5 条非空壳委托规则与调试期 PatchTransformer。

---

## 第二部分：缺口补齐六工作流（`p4/round8-integration`）

| 工作流 | 分支 | 核心提交 | 基线 | 交付 |
|---|---|---|---|---|
| WS-E2 阶段 E 遗留 | `p4/r8-e-capability` | `78ddfb4` | `1922352` | `AttachmentSerializer` + `AttachmentService.export/importExport`；`INBTSerializable` / `ICapabilitySerializable` 契约；`AttachmentSyncMessage` + `AttachmentSyncService`（`puzzle:attachment` loopback 同步）；`CapabilityMethodCompat` 为 Entity/BlockEntity/ItemStack/Level graft `getCapability(Capability, Direction)`；`CapabilityDetachHookCompat`（`Entity#remove` / `BlockEntity#setRemoved` / `Level#close`）+ `LazyOptional` invalidate 监听；`EventBus` 泛型监听过滤；attachment 自测 62→**100**；`docs/round8/e-capability.md` |
| WS-F2 阶段 F 跨端 | `p4/r8-f-network` | `670f0af` | `1922352` | `NetworkTransport` 抽象 + `LoopbackTransport` + `SocketTransport`（JDK socket，varint 帧）；`LogicalSide` 分侧派发（错误方向拒绝计数）；`ProtocolVersion` 握手（精确/`*`）；`MessageContext.side/handled`；两进程往返工具 `tools/kernel_selftest/NetworkSocketRoundTrip.java` + `tools/network_transport_check.sh`；network 自测 20→**32**；`docs/round8/f-network.md` |
| WS-G2 阶段 G 重载/配置 | `p4/r8-g-config` | `b60c899` | `1922352` | `AddReloadListenerEvent` + `ForgeReloadListeners` + `ForgeReloadManagerCompat`；`ForgeConfigRegistry` 支持 COMMON/CLIENT/SERVER 三档独立加载/纠偏/落盘/回读与 `ModConfigEvent.Loading/Reloading`、专用服务端跳过 CLIENT 档；`ProbeResource` 改经真实 `ResourceManager` 按 `probe-resource:probe.json` 回读；`JarPackResources`/`PuzzleModPacks` 暴露 SERVER_DATA（`-Dpuzzle.packs.data.disabled=true` 关闭）；新自测 `PlatformForgeFamilyConfigSelfTest` 22 项（已接入 kernel_gate）；`docs/round8/g-config.md` |
| WS-EV FORGE_COMPAT §7 | `p4/r8-forge-events` | `60d4ac8` | `1922352` | `ForgePlayBlockPlaceCompat`（BlockItem 放置入口 `EntityPlaceEvent`/`EntityMultiPlaceEvent` 触发，取消即 `FAIL`）；`ClientPacketListenerMixin` shadow 字段修复（改用 `Minecraft.getInstance()`，`getConnection()` 保留方法 shadow）；`ForgeScreenOpenMixin` `@ModifyVariable(index=1)` 实现 `ScreenEvent.Opening#setNewScreen` 替换回写 + 关屏 null 守卫；`GatherComponents` 右侧 `TooltipComponent` 保留可读回；`Event.getResult`/`@HasResult` 语义（末写覆盖、不跨监听器合并）+ `FMLClientSetupEvent.enqueueWork` 语义自测（family 160→**169**）；forge-demo 新探针证据；`docs/round8/forge-events.md` |
| WS-TB Tier B 缺口/工具链 | `p4/r8-tierb` | `a695047` | `1922352` | `net.minecraftforge.event.entity.player.PlayerXpEvent`（`PickupXp`/`LevelChange`/`XpChange`，按 Forge 52.1.21 javap 形状）+ `ForgeXpEventCompat` 拾取经验触发点 → **clumps 由失败转构造成功**；Tier B 18 样本默认参数重跑（进世界 18/18；ok **10** / skip 5 / failed 3）；5+1 客户端专属样本离屏客户端回归；第二批模组抽样结论；Go 1.27.5 便携链到位并重建 `pdt`（`pdt audit` 0 problems、`issues --fail-on P0` exit 0）；`conformance/matrix-report.json` 追加 `tier_b_round8`；`docs/round8/tier-b.md` |
| WS-P3 自研注入器 + P5 评估 | `p3/r8-injector` | `8e02435` | `1922352` | 自研原生注入器 `kernel/mixin/self/*`（`SelfNativeInjector` / `SelfMixinScanner` / `SelfMixinRegistry` 等），`SelfMixinEngine` 接入；HEAD 真实注入 + @Shadow/@Accessor/@Invoker，RETURN/TAIL/INVOKE 已接线；`tools/mixin_gate/self_injector_test.py` 4/4 断言；`DiffHarness`/`diff_harness.py` 记录 `self-applied`；P5 退役门槛评估 `docs/round8/p5-p3.md`（G1–G3 PASS；§2.1 判 NO-GO 维持并存） |

### 整合与语义收尾

- 合并 `e33d2e2` 与 `b299933`：冲突 3 个文件——`conformance/report.json`（生成物，最终重跑覆盖）、`docs/FORGE_COMPAT.md`（合成一段 round8 更新）、`docs/round8/README.md`（add/add，合成本篇）。
- 语义清理（以 P5 删除为准）：`puzzle.platform.family.registry` 开关及 `=false` 回退路径已不存在；`conformance/matrix-report.json` 移除 `tier_b_round8_legacy`（仅保留 `tier_b_round8`）；`docs/round8/tier-b.md` §4 改为「历史对照记录」，去掉 `--legacy` 复现命令；`COMPAT_SWITCHES.md`、`HANDOVER.md`、`FORGE_COMPAT.md`、`P5_CLEANUP_PLAN.md` §2.6/§5 同步为 P5 删除后的现状（registry 自测 108，round8 开发期 `=false` 对照仅作历史说明）。
- 冲突处理：`CompatPatches.java` 并存 `ForgePlayBlockPlaceCompat` 与 `ForgeXpEventCompat`；`PlatformForgeFamilyConfigSelfTest` 接入 `tools/kernel_gate.sh`。
- 新提交作者身份按协作者要求改为 `Xmfjuejing-1145 <361875636+Xmfjuejing-1145@users.noreply.github.com>`（不改写既有历史）。

---

## 第三部分：最终验证数据（合并树，2026-12-19）

环境：Windows + Git Bash (`E:\Git\bin\bash.exe`)；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`；`PUZZLE_META` / `PUZZLE_VERSION_JSON` 指向本机 1.21.1-NeoForge 21.1.268；`unset _JAVA_OPTIONS`；conformance 用 `py -3`。

| 项 | 结果 |
|---|---|
| `./build.sh` | **EXIT=0** |
| `./tools/kernel_gate.sh` | **EXIT=0**：边界 `PASS (I1/I2)`（violations=0 advisories=13）；kernel-pipeline 36/0；patch-rules 35/0；kernel-mapping 44/0；family **169**/0；registry **108**/0；attachment **100**/0；network **32**/0；config **22**/0 → 合计 **546 checks / 0 failed**（round7 基线 468，无退化） |
| `py -3 tools/conformance.py build` | **EXIT=0** `compiled=8 skipped=0` |
| `py -3 tools/conformance.py run --timeout 150 --port 27192` | **EXIT=0** `run: pass (ok)` |
| `py -3 tools/conformance.py verify` | **EXIT=0** `pass=8 skip=0 fail=0 total=8`（8/8 PASS） |
| `bash tools/network_transport_check.sh 27198` | **EXIT=0**：`server received ping seq=1 direction=CLIENT_TO_SERVER origin=socket` / `client received pong seq=1 direction=SERVER_TO_CLIENT origin=socket` / `PASS` |
| `py -3 tools/mixin_gate/run_gate.py` | **EXIT=0**：上游 27 类 + extras 10 类 missing=none |
| `py -3 tools/mixin_gate/diff_harness.py` | **EXIT=0**：`features: total=11 consistent=10 diff=0 skip=0 failed=0` + `SELF-APPLIED inject`（`self-applied=1`） |
| `py -3 tools/mixin_gate/self_injector_test.py` | **EXIT=0**：4/4 断言（transformed bytes differ / HEAD hook fired once / accessor / invoker） |
| Tier B 默认参数（合并树重跑，`conformance/build/tier-b-run-r8-final/_results.json`） | 进世界 18/18；**ok 10 / 客户端跳过 5 / 失败 3**（与分支实测一致）；较 round7（9/5/4）唯一净变化为 clumps 修复（`PlayerXpEvent$PickupXp`）；失败项：jei（缺 MezzConfig `Configs`）、enchdesc（缺 Bookshelf `Services`）、coordinatesdisplay（缺 BoxLib `BOptionScreen`）；跳过项：entityculling、Controlling、DayCount、MouseTweaks、tagtooltips。`=false` 回退路径已随 P5 清理删除（round8 开发期对照为历史记录，见 `tier-b.md` §4） |
| 6 模组 + BoxLib 服务端烟测（合并树） | `ERROR` 0、`Done (5.079s)!`、日志含 `registry delegation: staging through RegistryService (STAGED)`（`smoke_final_r8.log`；`CoordinatesDisplay` 既有客户端专属无头 NPE 不计 ERROR） |
| 离屏客户端回归（WS-TB 分支实测） | entityculling / Controlling / DayCount / MouseTweaks / tagtooltips / dynamic-fps：生命周期与 Forge late 事件到达，DayCount / tagtooltips KeyMapping 注册成功；隔离全新目录超时窗口内未命中 TitleScreen tick（预热复用目录二次启动可达 tick 41）；dynamic-fps 缺 `LoadingModList` shim、Controlling 4 个 mixin accessor `IllegalClassLoadError` |
| `pdt` / Go（合并树重建并实测） | 便携 Go 1.27.5（`E:\_puzzle-scratch\go\go`，未入库）重建 `build/pdt/pdt-windows-amd64.exe`；`pdt audit` 86 tools / 1102 Java / 218 compat / 77 未用 import / **0 problems**；`pdt issues --fail-on P0` P0=0（默认 `logs/latest.log` 1 行），exit 0（`build/pdt` 不入库，复现需重建） |
| 第二批模组抽样 | Controlling 本地 Forge 1.21.1-19.0.7；AppleSkin / Jade / Patchouli / FerriteCore 在 Modrinth 1.21.1 仅 fabric/neoforge/quilt，无 Forge 渠道 → 未取包未运行 |

### 关键探针证据行（合并树 `conformance/run.log`）

```
[probe-capability] graft getCapability present=true type=ItemStack / ServerLevel / BrushableBlockEntity
[probe-capability] real-attach type=ItemStack resolve present=true instance=ProbeImpl[probe]
[probe-capability] serialization roundtrip present=true instance=ProbeImpl[probe]
[probe-capability] attachment-sync roundtrip key=probe-capability:probe … direction=CLIENT_TO_SERVER applied=true
[probe-network] side-aware channel side=SERVER version=1
[probe-network] handshake accepted remote=1 -> true
[probe-network] handshake rejected remote=2 -> false
[probe-network] socket C2S ping received seq=1 direction=CLIENT_TO_SERVER origin=socket
[probe-network] socket S2C pong received seq=1 direction=SERVER_TO_CLIENT origin=socket
[probe-resource] config event=Loading type=SERVER mod=probe-resource file=probe-resource-server.toml
[probe-resource] config client showOverlay=true clientVolume=0.5
[probe-resource] config event=Reloading type=SERVER … reloadTriggered=true
[probe-resource] manager reload #1 probe=probe-resource bytes=200 path=data/probe-resource/probe.json packType=SERVER_DATA source=ResourceManager
[probe-registry] family delegation=enabled … postFreezeRejected=true
```

---

## 第四部分：诚实限制（合并汇总）

- **P5 清理第一批**：移除回滚开关早于计划建议的"保留一个版本周期"（按负责人要求执行；`-Dpuzzle.platform.family.registry=false` 已不可用，后续若默认路径暴露新问题只能 revert）；`BridgeRegistry` 仍是最小 `IForgeRegistry` 视图；`DeferredRegister.register(IEventBus)` 为空实现；未做客户端回归。
- **E（能力）**：附件同步仅同 JVM loopback；NBT 存档读写未接（`INBTSerializable`/`ICapabilitySerializable` 仅类型契约）；已缓存的 `LazyOptional` 不会被追溯 invalidate；`RegisterCapabilitiesEvent` 未独立成阶段/并行派发/迟来容器二次投递；Level 卸载仅钩 `close()`；探针样本实体为 `ItemEntity`、方块实体为 chest/spawner/brushable 等有限类型。
- **F（网络）**：**真实 MC 客户端↔服务端 Netty 连接仍未桥接**；当前跨端证据为**跨进程 localhost TCP 字节往返** + 同 JVM loopback；处理器运行在套接字读取线程（未切回主线程）；收件人路由为预留桩；版本范围为精确相等/`*`。
- **G（资源/配置）**：SERVER→CLIENT 配置同步未实现；专用服务端 vanilla 引导使用 `MultiPackResourceManager`，重载监听由 `ServerStartedEvent` 桥接程序化安装并回调一次，**非 vanilla reload 管线自动调用**；`/reload` 命令式重载未程序化触发；CLIENT_RESOURCES 仅注册监听器，无真实客户端回归；`PuzzleModPacks`/`JarPackResources` 改为暴露 SERVER_DATA（回退开关 `-Dpuzzle.packs=false`、`-Dpuzzle.packs.data.disabled=true`）。
- **EV（事件）**：未做真实进服/联机环境验证——PlayerTick 逐 tick、放置事件运行期实证、进服后标签页二次刷新、Chat HUD 偏移、Opening 真实屏替换、enqueueWork 非渲染线程队列排空均无运行期证据（仅补丁注册/自测/离线证据）；`RegisterClientCommandsEvent` 仍为形状桩；`GatherComponents` 右侧 `TooltipComponent` 仅保留可读回，未真正进入渲染列表；`EntityMultiPlaceEvent` 快照表为单条占位；`cancellationResult` 三态按既有决策不接。
- **TB（Tier B/工具链）**：客户端标题阶段未在隔离全新目录闭环（根因定位到资源重载/离屏 GL 衔接）；`PickupXp` 监听取消尚未否决原版经验值施加，`LevelChange`/`XpChange` 未接注入点；jei/enchdesc/coordinatesdisplay 第三方依赖未补齐（Modrinth 无 Forge 渠道的四个第二批样本未取包）；JarJar 嵌套分发缺口仍在；betterf3/guiscalekeys 批跑首跑有 JVM 早终止抖动、单样本复跑稳定 ok；Go 便携链在 worktree 外，未入库。
- **P3/P5 评估**：自研注入器仅 HEAD 在真实 vanilla 字节完成离线变换 + 合成 JVM 行为断言；RETURN/TAIL/INVOKE 已接线未做行为断言；`@Redirect`/`@Modify*`/`@Overwrite`/MixinExtras 等未支持；无 mixin 方法体合并（回调挂 mixin 持有类，跨类需非 public）；帧重算仅 `COMPUTE_MAXS`；描述符由探针注册，未接 MixinConfig 发现链路。P5 评估：G1–G3 PASS、G4 本轮已随合并树 Tier B 重跑补齐（10/5/3）、§2.1 自研 Mixin 编排层 **NO-GO**（维持并存）。
- **旧 shim 退役**：E/F/G 旧 shim、阶段 B/C 旧路径与 §2.1–2.5 候选项继续按 P5 门槛保留；本轮只删阶段 D 旧注册表回退路径。

## 第五部分：复现命令（Git Bash）

```bash
export PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10
export PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"
export PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"
unset _JAVA_OPTIONS
./build.sh && ./tools/kernel_gate.sh
py -3 tools/conformance.py build && py -3 tools/conformance.py run --timeout 150 --port 27191 && py -3 tools/conformance.py verify
bash tools/network_transport_check.sh 27197
py -3 tools/mixin_gate/run_gate.py && py -3 tools/mixin_gate/diff_harness.py && py -3 tools/mixin_gate/self_injector_test.py
# pdt（Go 在 worktree 外）：GOROOT=E:\_puzzle-scratch\go\go go build -o build/pdt/pdt-windows-amd64.exe .（在 tools/pdt-go 下）
```