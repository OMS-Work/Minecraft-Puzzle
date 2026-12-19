# Round8：P4 阶段 E/F/G 遗留缺口 + Tier B 缺口与工具链 + FORGE_COMPAT §7 事件/形状桩 + P3 自研注入器

> 基线：`1922352`（round7 整合 `p4/round7-tierb`，即 `forge-compat-p4-round6` 当前 HEAD）。
> 本轮六条独立工作流各从 `1922352` 在独立 worktree/分支推进，未 push、未合主线、未建/改 PR，主检出 `E:\Minecraft-Puzzle` 未由本任务写入。
> 各工作流细节见：`e-capability.md`、`f-network.md`、`g-config.md`、`forge-events.md`、`tier-b.md`、`p5-p3.md`；上一轮见 [round7/README.md](../round7/README.md)。

## 1. 工作流与提交

| 工作流 | 分支 | 核心提交 | 基线 | 交付 |
|---|---|---|---|---|
| WS-E2 阶段 E 遗留 | `p4/r8-e-capability` | `78ddfb4` | `1922352` | `AttachmentSerializer` + `AttachmentService.export/importExport`；`INBTSerializable` / `ICapabilitySerializable` 契约；`AttachmentSyncMessage` + `AttachmentSyncService`（`puzzle:attachment` loopback 同步）；`CapabilityMethodCompat` 为 Entity/BlockEntity/ItemStack/Level graft `getCapability(Capability, Direction)`；`CapabilityDetachHookCompat`（`Entity#remove` / `BlockEntity#setRemoved` / `Level#close`）+ `LazyOptional` invalidate 监听器；`EventBus` 泛型监听过滤；attachment 自测 62→**100**；`docs/round8/e-capability.md` |
| WS-F2 阶段 F 跨端 | `p4/r8-f-network` | `670f0af` | `1922352` | `NetworkTransport` 抽象 + `LoopbackTransport` + `SocketTransport`（JDK socket，varint 帧）；`LogicalSide` 分侧派发（错误方向拒绝计数）；`ProtocolVersion` 握手（精确/`*`）；`MessageContext.side/handled`；两进程往返工具 `tools/kernel_selftest/NetworkSocketRoundTrip.java` + `tools/network_transport_check.sh`；network 自测 20→**32**；`docs/round8/f-network.md` |
| WS-G2 阶段 G 重载/配置 | `p4/r8-g-config` | `b60c899` | `1922352` | `AddReloadListenerEvent` + `ForgeReloadListeners` + `ForgeReloadManagerCompat`；`ForgeConfigRegistry` 支持 COMMON/CLIENT/SERVER 三档独立加载/纠偏/落盘/回读与 `ModConfigEvent.Loading/Reloading`、专用服务端跳过 CLIENT 档；`ProbeResource` 改经真实 `ResourceManager` 按 `probe-resource:probe.json` 回读；`JarPackResources`/`PuzzleModPacks` 暴露 SERVER_DATA（`-Dpuzzle.packs.data.disabled=true` 关闭）；新自测 `PlatformForgeFamilyConfigSelfTest` 22 项（已接入 kernel_gate）；`docs/round8/g-config.md` |
| WS-EV FORGE_COMPAT §7 | `p4/r8-forge-events` | `60d4ac8` | `1922352` | `ForgePlayBlockPlaceCompat`（BlockItem 放置入口 `EntityPlaceEvent`/`EntityMultiPlaceEvent` 触发，取消即 `FAIL`）；`ClientPacketListenerMixin` shadow 字段修复（改用 `Minecraft.getInstance()`，`getConnection()` 保留方法 shadow）；`ForgeScreenOpenMixin` `@ModifyVariable(index=1)` 实现 `ScreenEvent.Opening#setNewScreen` 替换回写 + 关屏 null 守卫；`GatherComponents` 右侧 `TooltipComponent` 保留可读回；`Event.getResult`/`@HasResult` 语义（末写覆盖、不跨监听器合并）+ `FMLClientSetupEvent.enqueueWork` 语义自测（family 160→**169**）；forge-demo 新探针证据；`docs/round8/forge-events.md` |
| WS-TB Tier B 缺口/工具链 | `p4/r8-tierb` | `a695047` | `1922352` | `net.minecraftforge.event.entity.player.PlayerXpEvent`（`PickupXp`/`LevelChange`/`XpChange`，按 Forge 52.1.21 javap 形状）+ `ForgeXpEventCompat` 拾取经验触发点 → **clumps 由失败转构造成功**；Tier B 18 样本默认参数重跑（进世界 18/18；ok **10** / skip 5 / failed 3）与 `-Dpuzzle.platform.family.registry=false` 回退路径完整重跑（结果逐样本一致）；5+1 客户端专属样本离屏客户端回归；第二批模组抽样结论；Go 1.27.5 便携链到位并重建 `pdt`（`pdt audit` 0 problems、`issues --fail-on P0` exit 0）；`conformance/matrix-report.json` 追加 `tier_b_round8` / `tier_b_round8_legacy`；`docs/round8/tier-b.md` |
| WS-P3 自研注入器 + P5 评估 | `p3/r8-injector` | `8e02435` | `1922352` | 自研原生注入器 `kernel/mixin/self/*`（`SelfNativeInjector` / `SelfMixinScanner` / `SelfMixinRegistry` 等），`SelfMixinEngine` 接入；HEAD 真实注入 + @Shadow/@Accessor/@Invoker，RETURN/TAIL/INVOKE 已接线；`tools/mixin_gate/self_injector_test.py` 4/4 断言；`DiffHarness`/`diff_harness.py` 记录 `self-applied`；P5 退役门槛评估 `docs/round8/p5-p3.md`（G1–G3 PASS；§2.1 判 NO-GO 维持并存的结论） |
| 整合 | `p4/round8-integration` | merge 六个分支 → 本文档提交 | `1922352` | 解决 `CompatPatches.java` 一行级冲突（并存 `ForgePlayBlockPlaceCompat` 与 `ForgeXpEventCompat`）；`tools/kernel_gate.sh` 接入 `PlatformForgeFamilyConfigSelfTest`；统一更新 `docs/round8/README.md`、`HANDOVER.md`、`FORGE_COMPAT.md`、`COMPAT_SWITCHES.md`；最终验证见 §2 |

> 六个工作流分支文件无实质交叠（仅 `CompatPatches.java` 追加行冲突，`conformance/report.json` 生成物冲突）；前端 `platform/**`、`forge-shim/**` 各域互不覆盖。

## 2. 整合后实测（本机，2026-12-19）

环境：Windows + Git Bash (`E:\Git\bin\bash.exe`)；`PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10`；`PUZZLE_META` / `PUZZLE_VERSION_JSON` 指向本机 1.21.1-NeoForge 21.1.268；`unset _JAVA_OPTIONS`；conformance 用 `py -3`。

| 项 | 结果 |
|---|---|
| `./build.sh` | **EXIT=0**（`build_round8_final.log`） |
| `./tools/kernel_gate.sh` | **EXIT=0**：边界 `PASS (I1/I2)`（files=43 packages=7 violations=0 advisories=13）；kernel-pipeline 36/0；patch-rules 35/0；kernel-mapping 44/0；platform-forge-family **169**/0；registry 111/0；attachment **100**/0；network **32**/0；config **22**/0 → 合计 **549 checks / 0 failed**（round7 基线 468，无退化） |
| `py -3 tools/conformance.py build` | **EXIT=0** `compiled=8 skipped=0` |
| `py -3 tools/conformance.py run --timeout 150 --port 27191` | **EXIT=0** `run: pass (ok)` |
| `py -3 tools/conformance.py verify` | **EXIT=0** `pass=8 skip=0 fail=0 total=8`（8/8 PASS） |
| `bash tools/network_transport_check.sh 27197` | **EXIT=0**：`server received ping seq=1 direction=CLIENT_TO_SERVER origin=socket` / `client received pong seq=1 direction=SERVER_TO_CLIENT origin=socket` / `PASS: C2S ping and S2C pong round-tripped over real TCP` |
| `py -3 tools/mixin_gate/run_gate.py` | **EXIT=0**：上游 27 类 + extras 10 类 missing=none |
| `py -3 tools/mixin_gate/diff_harness.py` | **EXIT=0**：`features: total=11 consistent=10 diff=0 skip=0 failed=0` + `SELF-APPLIED inject: self-owned native injector applied a real bytecode injection`（`self-applied=1`） |
| `py -3 tools/mixin_gate/self_injector_test.py` | **EXIT=0**：`transformed bytes differ from input` / `HEAD hook fired exactly once` / `generated accessor returns shadowed field` / `generated invoker calls private method`（4/4） |
| Tier B（WS-TB，独立树实测） | 默认参数：18/18 进世界，**ok 10 / 客户端跳过 5 / 失败 3**；`-Dpuzzle.platform.family.registry=false` 完整 18 样本：**逐样本一致（10/5/3）**；较 round7（9/5/4）唯一净变化为 clumps 修复（`PlayerXpEvent$PickupXp`）；失败项：jei（缺 MezzConfig `Configs`）、enchdesc（缺 Bookshelf `Services`）、coordinatesdisplay（缺 BoxLib `BOptionScreen`） |
| 离屏客户端（WS-TB） | entityculling / Controlling / DayCount / MouseTweaks / tagtooltips / dynamic-fps 六样本：生命周期与 Forge late 事件均到达，DayCount / tagtooltips KeyMapping 注册成功；隔离全新目录超时窗口内未命中 TitleScreen tick（预热复用目录二次启动可达 tick 41）；dynamic-fps 另缺 `LoadingModList` shim、Controlling 4 个 mixin accessor `IllegalClassLoadError` |
| `pdt` / Go（WS-TB） | PATH 无 Go；下载便携 Go 1.27.5 至 `E:\_puzzle-scratch\go\go`（SHA-256 校验，未入库）后 `go build` 产出 `build/pdt/pdt-windows-amd64.exe`；`pdt audit`：82 tools / 1076 Java 文件 / 214 compat 类 / 76 未用 import / **0 problems**（`tools/pdt-go/audit.go` 的 forge-shim/src 扫描生效）；`pdt issues --fail-on P0`：P0=0，exit 0 |
| 第二批模组抽样（WS-TB） | Controlling 已有本地 Forge 1.21.1-19.0.7；AppleSkin / Jade / Patchouli / FerriteCore 在 Modrinth 的 1.21.1 仅 fabric/neoforge/quilt，无 Forge 渠道 → 未取包未运行（如实记录） |

### 关键探针证据行（整合树 `conformance/run.log`）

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
```

## 3. 整合改动文件规模（相对 `1922352`）

- 整合后（不含本 README 与索引更新）**79 文件，+8290 / −315**：src 29（+2760/−39）、shims 20（+886/−82）、tools 16（+2107/−81）、conformance 8（+1469/−113）、docs 6（+1068/−0，另加本 README 与索引更新）。

## 4. 诚实限制（各工作流汇总，明细见各自文档）

- **E（能力）**：附件同步仅同 JVM loopback 队列（跨进程真实连接由 F 流做到 TCP 层）；NBT 存档读写未接（`INBTSerializable`/`ICapabilitySerializable` 仅类型契约）；已缓存的 `LazyOptional` 不会被追溯 invalidate；`RegisterCapabilitiesEvent` 未独立成阶段/并行派发/迟来容器二次投递；Level 卸载仅钩 `close()`；探针样本实体为 `ItemEntity`、方块实体为 chest/spawner/brushable 等有限类型。
- **F（网络）**：**真实 MC 客户端↔服务端 Netty 连接仍未桥接**（`ClientPacketListener` / `ServerGamePacketListenerImpl`）；当前跨端证据为**跨进程 localhost TCP 字节往返** + 同 JVM loopback；处理器运行在套接字读取线程（未切回主线程）；收件人路由为预留桩；版本范围为精确相等/`*`。
- **G（资源/配置）**：SERVER→CLIENT 配置同步未实现；专用服务端 vanilla 引导使用 `MultiPackResourceManager`（无 `ReloadableResourceManager` 包装），重载监听由 `ServerStartedEvent` 桥接程序化安装并回调一次，**非 vanilla reload 管线自动调用**；`/reload` 命令式重载未程序化触发；CLIENT_RESOURCES 仅注册监听器，无真实客户端回归；`PuzzleModPacks`/`JarPackResources` 改为暴露 SERVER_DATA（回退开关 `-Dpuzzle.packs=false`、`-Dpuzzle.packs.data.disabled=true`），合入真实整合包前建议复核。
- **EV（事件）**：未做真实进服/联机环境验证——PlayerTick 逐 tick、放置事件运行期实证、进服后标签页二次刷新、Chat HUD 偏移、Opening 真实屏替换、enqueueWork 非渲染线程队列排空均无运行期证据（仅补丁注册/自测/离线证据）；`RegisterClientCommandsEvent` 仍为形状桩（未找到干净挂点）；`GatherComponents` 右侧 `TooltipComponent` 仅保留可读回，未真正进入渲染列表；`EntityMultiPlaceEvent` 快照表为单条占位；`cancellationResult` 三态按既有决策不接。
- **TB（Tier B/工具链）**：客户端标题阶段未在隔离全新目录闭环（根因定位到资源重载/离屏 GL 衔接，本轮未改客户端补丁）；`PickupXp` 监听取消尚未否决原版经验值施加，`LevelChange`/`XpChange` 未接注入点；jei/enchdesc/coordinatesdisplay 第三方依赖未补齐（Modrinth 无 Forge 渠道的四个第二批样本未取包）；JarJar 嵌套分发缺口仍在；betterf3/guiscalekeys 批跑首跑有 JVM 早终止抖动、单样本复跑稳定 ok；Go 便携链在 worktree 外（`E:\_puzzle-scratch\go`），未入库。
- **P3/P5**：自研注入器仅 HEAD 在真实 vanilla 字节完成离线变换 + 合成 JVM 行为断言；RETURN/TAIL/INVOKE 已接线未做行为断言；`@Redirect`/`@Modify*`/`@Overwrite`/MixinExtras 等未支持；无 mixin 方法体合并（回调挂 mixin 持有类，跨类需非 public）；帧重算仅 `COMPUTE_MAXS`；描述符由探针注册，未接 MixinConfig 发现链路。P5 评估：G1–G3 PASS、G4 未本轮复测、§2.1 自研 Mixin 编排层 **NO-GO**（维持并存）。
- **本轮未做**：P5 旧 shim/`compat.*` 的实际删除由主检出上的并发会话在 `p5/round8-cleanup` 分支进行，本整合分支不含删除改动；未 push、未合主线、未建/改 PR（留待缺口完成后的统一落地下一步）。

## 5. 复现命令（Git Bash，整合 worktree）

```bash
export PUZZLE_JAVA_HOME=/d/forge/runtime/jdk-21.0.9+10
export PUZZLE_META="/e/我的世界整合包/最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)/.minecraft"
export PUZZLE_VERSION_JSON="$PUZZLE_META/versions/1.21.1-NeoForge_21.1.268/1.21.1-NeoForge_21.1.268.json"
unset _JAVA_OPTIONS
./build.sh && ./tools/kernel_gate.sh
py -3 tools/conformance.py build && py -3 tools/conformance.py run --timeout 150 --port 27191 && py -3 tools/conformance.py verify
bash tools/network_transport_check.sh 27197
py -3 tools/mixin_gate/run_gate.py && py -3 tools/mixin_gate/diff_harness.py && py -3 tools/mixin_gate/self_injector_test.py
```